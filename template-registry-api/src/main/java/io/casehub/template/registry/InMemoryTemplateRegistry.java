package io.casehub.template.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

public class InMemoryTemplateRegistry implements UnifiedTemplateRegistry {

    static final int DEFAULT_MAX_RETAINED_VERSIONS = 3;

    private final AtomicReference<Snapshot> snapshot =
        new AtomicReference<>(Snapshot.EMPTY);
    private final int maxRetainedVersions;

    public InMemoryTemplateRegistry() {
        this(DEFAULT_MAX_RETAINED_VERSIONS);
    }

    public InMemoryTemplateRegistry(int maxRetainedVersions) {
        if (maxRetainedVersions < 0) {
            throw new IllegalArgumentException("maxRetainedVersions must be >= 0");
        }
        this.maxRetainedVersions = maxRetainedVersions;
    }

    @Override
    public void register(TemplateNamespace namespace) {
        Objects.requireNonNull(namespace, "namespace");
        while (true) {
            Snapshot current = snapshot.get();
            if (current.namespaces.containsKey(namespace.name())) {
                throw new IllegalArgumentException(
                    "Namespace already registered: " + namespace.name());
            }
            Snapshot next = current.withNamespace(namespace, maxRetainedVersions);
            if (snapshot.compareAndSet(current, next)) {
                return;
            }
        }
    }

    @Override
    public void deregister(String namespaceName) {
        Objects.requireNonNull(namespaceName, "namespaceName");
        while (true) {
            Snapshot current = snapshot.get();
            Snapshot next = current.withoutNamespace(namespaceName);
            if (snapshot.compareAndSet(current, next)) {
                return;
            }
        }
    }

    @Override
    public void replaceOrRegister(TemplateNamespace namespace) {
        Objects.requireNonNull(namespace, "namespace");
        while (true) {
            Snapshot current = snapshot.get();
            Snapshot next = current.withNamespace(namespace, maxRetainedVersions);
            if (snapshot.compareAndSet(current, next)) {
                return;
            }
        }
    }

    protected Snapshot currentSnapshot() {
        return snapshot.get();
    }

    protected boolean compareAndSetSnapshot(Snapshot expected, Snapshot next) {
        return snapshot.compareAndSet(expected, next);
    }

    protected TemplateNamespace getNamespaceFromSnapshot(String namespaceName) {
        return snapshot.get().namespaces.get(namespaceName);
    }

    protected boolean snapshotReplaceNamespace(String namespaceName,
                                               TemplateNamespace expandedNs) {
        while (true) {
            Snapshot current = snapshot.get();
            if (!current.namespaces.containsKey(namespaceName)) {return false;}
            Snapshot next = current.withNamespace(expandedNs, maxRetainedVersions);
            if (snapshot.compareAndSet(current, next)) {
                return true;
            }
        }
    }


    @Override
    public TemplateMatch match(String input) {
        Objects.requireNonNull(input, "input");
        Snapshot snap = snapshot.get();
        for (var nsEntry : snap.namespaces.entrySet()) {
            TemplateMatch result = matchInNamespace(
                nsEntry.getKey(), nsEntry.getValue(), input, snap);
            if (result instanceof TemplateMatch.Matched) {
                return result;
            }
        }
        return new TemplateMatch.Unmatched(input);
    }

    @Override
    public TemplateMatch match(String namespaceName, String input) {
        Objects.requireNonNull(namespaceName, "namespaceName");
        Objects.requireNonNull(input, "input");
        Snapshot snap = snapshot.get();
        TemplateNamespace ns = snap.namespaces.get(namespaceName);
        if (ns == null) {
            throw new IllegalArgumentException(
                "Unknown namespace: " + namespaceName);
        }
        return matchInNamespace(namespaceName, ns, input, snap);
    }

    @Override
    public TemplateMatch match(String namespaceName, String input, long version) {
        Objects.requireNonNull(namespaceName, "namespaceName");
        Objects.requireNonNull(input, "input");
        Snapshot          snap      = snapshot.get();
        TemplateNamespace currentNs = snap.namespaces.get(namespaceName);
        if (currentNs == null) {
            throw new IllegalArgumentException("Unknown namespace: " + namespaceName);
        }
        if (currentNs.version() == version) {
            return matchInNamespace(namespaceName, currentNs, input, snap);
        }
        List<VersionedEntry> ring = snap.history.getOrDefault(namespaceName, List.of());
        for (VersionedEntry entry : ring) {
            if (entry.version() == version) {
                var historicalSnap = new Snapshot(
                        Map.of(namespaceName, entry.namespace()),
                        entry.compiled(),
                        snap.versionCounters, snap.history);
                return matchInNamespace(namespaceName, entry.namespace(), input, historicalSnap);
            }
        }
        throw new NamespaceVersionNotFoundException(namespaceName, version, currentNs.version());
    }


    protected TemplateMatch matchInNamespace(String namespaceName,
                                              TemplateNamespace ns,
                                              String input,
                                              Snapshot snap) {
        for (var templateEntry : ns.templates().entrySet()) {
            TemplateDefinition def = templateEntry.getValue();
            List<CompiledTemplate> compiledList =
                snap.compiled.get(namespaceName + ":" + def.name());
            if (compiledList == null) continue;

            for (int i = 0; i < compiledList.size(); i++) {
                CompiledTemplate compiled = compiledList.get(i);
                Optional<Map<String, String>> result =
                    compiled.extract(input, def.variables());
                if (result.isPresent()) {
                    return new TemplateMatch.Matched(
                        namespaceName, def.name(), i,
                        result.get(), 1.0, ns.version());
                }
            }
        }
        return new TemplateMatch.Unmatched(input);
    }

    @Override
    public MatchTraceResult matchWithTrace(String input) {
        Objects.requireNonNull(input, "input");
        Snapshot             snap          = snapshot.get();
        List<CandidateTrace> allCandidates = new ArrayList<>();
        TemplateMatch        matchResult   = new TemplateMatch.Unmatched(input);
        for (var nsEntry : snap.namespaces.entrySet()) {
            List<CandidateTrace> nsCandidates =
                    matchInNamespaceWithTrace(
                            nsEntry.getKey(), nsEntry.getValue(), input, snap);
            allCandidates.addAll(nsCandidates);
            if (matchResult instanceof TemplateMatch.Unmatched) {
                TemplateMatch nsResult = matchInNamespace(
                        nsEntry.getKey(), nsEntry.getValue(), input, snap);
                if (nsResult instanceof TemplateMatch.Matched) {
                    matchResult = nsResult;
                }
            }
        }
        return buildTraceResult(matchResult, allCandidates);
    }

    @Override
    public MatchTraceResult matchWithTrace(String namespaceName, String input) {
        Objects.requireNonNull(namespaceName, "namespaceName");
        Objects.requireNonNull(input, "input");
        Snapshot          snap = snapshot.get();
        TemplateNamespace ns   = snap.namespaces.get(namespaceName);
        if (ns == null) {
            throw new IllegalArgumentException(
                    "Unknown namespace: " + namespaceName);
        }
        List<CandidateTrace> candidates =
                matchInNamespaceWithTrace(namespaceName, ns, input, snap);
        TemplateMatch result = matchInNamespace(namespaceName, ns, input, snap);
        return buildTraceResult(result, candidates);
    }

    protected List<CandidateTrace> matchInNamespaceWithTrace(
            String namespaceName, TemplateNamespace ns,
            String input, Snapshot snap) {
        List<CandidateTrace> candidates = new ArrayList<>();
        for (var templateEntry : ns.templates().entrySet()) {
            TemplateDefinition def = templateEntry.getValue();
            List<CompiledTemplate> compiledList =
                    snap.compiled.get(namespaceName + ":" + def.name());
            if (compiledList == null) {continue;}

            for (int i = 0; i < compiledList.size(); i++) {
                CompiledTemplate compiled = compiledList.get(i);
                Optional<Map<String, String>> result =
                        compiled.extract(input, def.variables());
                if (result.isPresent()) {
                    candidates.add(new CandidateTrace(
                            namespaceName, def.name(), i, -1.0, -1.0, CandidateOutcome.MATCHED, List.of(), 1.0));
                } else {
                    candidates.add(new CandidateTrace(
                            namespaceName, def.name(), i, -1.0, -1.0, CandidateOutcome.REGEX_FAILED, List.of(), 0.0));
                }
            }
        }
        return candidates;
    }

    private MatchTraceResult buildTraceResult(TemplateMatch result,
                                              List<CandidateTrace> candidates) {
        String bestCandidate = null;
        double bestScore     = 0.0;
        for (CandidateTrace c : candidates) {
            if (c.outcome() == CandidateOutcome.MATCHED && c.score() > bestScore) {
                bestScore     = c.score();
                bestCandidate = c.namespace() + ":" + c.templateName();
            }
        }
        return new MatchTraceResult(result,
                                    new MatchTrace(candidates, bestCandidate, bestScore));
    }


    @Override
    public String generate(String namespaceName, String templateName,
                            Map<String, String> values) {
        Objects.requireNonNull(namespaceName, "namespaceName");
        Objects.requireNonNull(templateName, "templateName");
        Objects.requireNonNull(values, "values");

        Snapshot snap = snapshot.get();
        TemplateNamespace ns = snap.namespaces.get(namespaceName);
        if (ns == null) {
            throw new IllegalArgumentException(
                "Unknown namespace: " + namespaceName);
        }
        TemplateDefinition def = ns.templates().get(templateName);
        if (def == null) {
            throw new IllegalArgumentException(
                "Unknown template: " + templateName
                + " in namespace " + namespaceName);
        }
        if (def.messageFormat() != null) {
            throw new IllegalStateException(
                "Template '" + templateName + "' in namespace '" + namespaceName
                + "' declares messageFormat but InMemoryTemplateRegistry does not "
                + "support MF2 generation. Use NlpTemplateRegistry with a "
                + "MessageFormatResolver.");
        }
        return TemplateGenerator.generate(def, values);
    }

    @Override
    public Optional<TemplateSchema> schema(String namespaceName,
                                            String templateName) {
        Objects.requireNonNull(namespaceName, "namespaceName");
        Objects.requireNonNull(templateName, "templateName");
        Snapshot snap = snapshot.get();
        TemplateNamespace ns = snap.namespaces.get(namespaceName);
        if (ns == null) return Optional.empty();
        TemplateDefinition def = ns.templates().get(templateName);
        if (def == null) return Optional.empty();
        return Optional.of(buildSchema(namespaceName, def));
    }

    @Override
    public List<TemplateSchema> schemas(String namespaceName) {
        Objects.requireNonNull(namespaceName, "namespaceName");
        Snapshot snap = snapshot.get();
        TemplateNamespace ns = snap.namespaces.get(namespaceName);
        if (ns == null) return List.of();
        List<TemplateSchema> result = new ArrayList<>();
        for (TemplateDefinition def : ns.templates().values()) {
            result.add(buildSchema(namespaceName, def));
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public Set<String> namespaces() {
        return Collections.unmodifiableSet(
            new LinkedHashSet<>(snapshot.get().namespaces.keySet()));
    }

    protected TemplateSchema buildSchema(String namespaceName,
                                          TemplateDefinition def) {
        return new TemplateSchema(namespaceName, def.name(),
            def.patterns(), def.variables(), List.of());
    }

    record VersionedEntry(long version, TemplateNamespace namespace,
                          Map<String, List<CompiledTemplate>> compiled) {}

    protected static final class Snapshot {
        static final Snapshot EMPTY = new Snapshot(Map.of(), Map.of(), Map.of(), Map.of());

        final Map<String, TemplateNamespace> namespaces;
        final Map<String, List<CompiledTemplate>> compiled;
        final Map<String, Long> versionCounters;
        final Map<String, List<VersionedEntry>> history;

        Snapshot(Map<String, TemplateNamespace> namespaces,
                 Map<String, List<CompiledTemplate>> compiled,
                 Map<String, Long> versionCounters,
                 Map<String, List<VersionedEntry>> history) {
            this.namespaces = namespaces;
            this.compiled = compiled;
            this.versionCounters = versionCounters;
            this.history = history;
        }

        Snapshot withNamespace(TemplateNamespace ns, int maxRetainedVersions) {
            long currentVersion = versionCounters.getOrDefault(ns.name(), 0L);
            long newVersion = currentVersion + 1;

            var versionedNs = new TemplateNamespace(
                ns.name(), ns.templates(), ns.language(), newVersion, ns.config());

            var newHistory = new LinkedHashMap<>(history);
            TemplateNamespace outgoing = namespaces.get(ns.name());
            if (outgoing != null && maxRetainedVersions > 0) {
                var outgoingCompiled = new LinkedHashMap<String, List<CompiledTemplate>>();
                for (String tName : outgoing.templates().keySet()) {
                    String key = ns.name() + ":" + tName;
                    if (compiled.containsKey(key)) {
                        outgoingCompiled.put(key, compiled.get(key));
                    }
                }
                var ring = new ArrayList<>(newHistory.getOrDefault(ns.name(), List.of()));
                ring.add(new VersionedEntry(outgoing.version(), outgoing,
                    Collections.unmodifiableMap(outgoingCompiled)));
                while (ring.size() > maxRetainedVersions) {
                    ring.removeFirst();
                }
                newHistory.put(ns.name(), Collections.unmodifiableList(ring));
            }

            var newCompiled = new LinkedHashMap<>(compiled);
            if (outgoing != null) {
                for (String tName : outgoing.templates().keySet()) {
                    newCompiled.remove(ns.name() + ":" + tName);
                }
            }
            for (TemplateDefinition def : versionedNs.templates().values()) {
                List<CompiledTemplate> templates = new ArrayList<>();
                for (String pattern : def.patterns()) {
                    templates.add(RegexTemplateCompiler.compile(pattern));
                }
                newCompiled.put(versionedNs.name() + ":" + def.name(),
                    Collections.unmodifiableList(templates));
            }

            var newNamespaces = new LinkedHashMap<>(namespaces);
            newNamespaces.put(versionedNs.name(), versionedNs);

            var newCounters = new LinkedHashMap<>(versionCounters);
            newCounters.put(ns.name(), newVersion);

            return new Snapshot(
                Collections.unmodifiableMap(newNamespaces),
                Collections.unmodifiableMap(newCompiled),
                Collections.unmodifiableMap(newCounters),
                Collections.unmodifiableMap(newHistory));
        }

        Snapshot withoutNamespace(String name) {
            var newNamespaces = new LinkedHashMap<>(namespaces);
            TemplateNamespace removed = newNamespaces.remove(name);
            var newCompiled = new LinkedHashMap<>(compiled);
            if (removed != null) {
                for (String templateName : removed.templates().keySet()) {
                    newCompiled.remove(name + ":" + templateName);
                }
            }
            return new Snapshot(
                Collections.unmodifiableMap(newNamespaces),
                Collections.unmodifiableMap(newCompiled),
                versionCounters, history);
        }
    }
}
