package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.ManagedVariationCorpus;

import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryManagedVariationCorpus implements ManagedVariationCorpus {

    private final ConcurrentHashMap<String, Set<String>> canonicalToVariations = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> surfaceToCanonical = new ConcurrentHashMap<>();
    private volatile Instant lastUpdated;
    private final    ConcurrentHashMap<String, java.util.concurrent.CopyOnWriteArrayList<ParsedTemplate>> canonicalToTemplates = new ConcurrentHashMap<>();
    private final    ConcurrentHashMap<String, io.casehub.platform.api.nlp.VariationDetail>               surfaceToDetail      = new ConcurrentHashMap<>();
    private final    ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicLong>                    surfaceHitCount      = new ConcurrentHashMap<>();
    private final    ConcurrentHashMap<String, Instant>                                                   surfaceLastHit       = new ConcurrentHashMap<>();


    @Override
    public Optional<String> lookup(String surfaceForm) {
        String canonical = surfaceToCanonical.get(surfaceForm);
        if (canonical != null) {
            surfaceHitCount.computeIfAbsent(surfaceForm, k -> new java.util.concurrent.atomic.AtomicLong()).incrementAndGet();
            surfaceLastHit.put(surfaceForm, Instant.now());
            return Optional.of(canonical);
        }
        if (canonicalToVariations.containsKey(surfaceForm)) {
            surfaceHitCount.computeIfAbsent(surfaceForm, k -> new java.util.concurrent.atomic.AtomicLong()).incrementAndGet();
            surfaceLastHit.put(surfaceForm, Instant.now());
            return Optional.of(surfaceForm);
        }
        return Optional.empty();
    }

    @Override
    public void register(String canonical, Set<String> variations) {
        canonicalToVariations.merge(canonical, new HashSet<>(variations), (existing, incoming) -> {
            synchronized (existing) {
                existing.addAll(incoming);
            }
            return existing;
        });
        surfaceToCanonical.put(canonical, canonical);
        Instant now = Instant.now();
        for (String v : variations) {
            surfaceToCanonical.put(v, canonical);
            surfaceToDetail.putIfAbsent(v, new io.casehub.platform.api.nlp.VariationDetail(
                    v, io.casehub.platform.api.nlp.VariationSource.MANUAL, now, null));
        }
        lastUpdated = Instant.now();
    }

    @Override
    public void register(String canonical, java.util.Set<String> variations,
                         io.casehub.platform.api.nlp.VariationSource source, String origin) {
        canonicalToVariations.merge(canonical, new HashSet<>(variations), (existing, incoming) -> {
            synchronized (existing) {
                existing.addAll(incoming);
            }
            return existing;
        });
        surfaceToCanonical.put(canonical, canonical);
        Instant now = Instant.now();
        for (String v : variations) {
            surfaceToCanonical.put(v, canonical);
            surfaceToDetail.putIfAbsent(v, new io.casehub.platform.api.nlp.VariationDetail(v, source, now, origin));
        }
        lastUpdated = Instant.now();
    }

    @Override
    public java.util.List<io.casehub.platform.api.nlp.VariationDetail> variationDetailsOf(String canonical) {
        Set<String> vars = canonicalToVariations.get(canonical);
        if (vars == null) {return java.util.List.of();}
        synchronized (vars) {
            return vars.stream()
                       .map(v -> {
                           var base = surfaceToDetail.getOrDefault(v,
                                                                   new io.casehub.platform.api.nlp.VariationDetail(v, io.casehub.platform.api.nlp.VariationSource.MANUAL, Instant.EPOCH, null));
                           var counter = surfaceHitCount.get(v);
                           long    hits    = counter != null ? counter.get() : 0;
                           Instant lastHit = surfaceLastHit.get(v);
                           return new io.casehub.platform.api.nlp.VariationDetail(v, base.source(), base.createdAt(),
                                                                                  base.origin(), hits, lastHit);
                       })
                       .sorted(java.util.Comparator.comparing(io.casehub.platform.api.nlp.VariationDetail::createdAt))
                       .toList();
        }
    }


    @Override
    public Set<String> variationsOf(String canonical) {
        Set<String> vars = canonicalToVariations.get(canonical);
        if (vars == null) return Set.of();
        synchronized (vars) {
            return Set.copyOf(vars);
        }
    }

    @Override
    public int size() {
        return canonicalToVariations.size();
    }

    @Override
    public boolean remove(String canonical, String surfaceForm) {
        Set<String> vars = canonicalToVariations.get(canonical);
        if (vars == null) {return false;}
        boolean removed;
        synchronized (vars) {
            removed = vars.remove(surfaceForm);
        }
        if (removed) {
            surfaceToCanonical.remove(surfaceForm);
            surfaceToDetail.remove(surfaceForm);
            surfaceHitCount.remove(surfaceForm);
            surfaceLastHit.remove(surfaceForm);
            lastUpdated = Instant.now();
        }
        return removed;
    }

    @Override
    public boolean removeCanonical(String canonical) {
        Set<String> vars = canonicalToVariations.remove(canonical);
        if (vars == null) {return false;}
        surfaceToCanonical.remove(canonical);
        synchronized (vars) {
            for (String v : vars) {
                surfaceToCanonical.remove(v);
                surfaceToDetail.remove(v);
                surfaceHitCount.remove(v);
                surfaceLastHit.remove(v);
            }
        }
        lastUpdated = Instant.now();
        return true;
    }

    @Override
    public Set<String> allCanonicals() {
        return Set.copyOf(canonicalToVariations.keySet());
    }

    @Override
    public Set<String> search(String query) {
        String lowerQuery = query.toLowerCase();
        Set<String> results = new HashSet<>();
        for (String canonical : canonicalToVariations.keySet()) {
            if (canonical.toLowerCase().contains(lowerQuery)) {
                results.add(canonical);
            }
        }
        for (var entry : surfaceToCanonical.entrySet()) {
            if (entry.getKey().toLowerCase().contains(lowerQuery)) {
                results.add(entry.getKey());
            }
        }
        return results;
    }

    @Override
    public Instant lastUpdated() {
        return lastUpdated;
    }

    @Override
    public void registerTemplate(String canonical, String templatePattern,
                                 java.util.Map<String, String> fieldTypes) {
        var templates = canonicalToTemplates.computeIfAbsent(canonical,
                                                             k -> new java.util.concurrent.CopyOnWriteArrayList<>());
        boolean exists = templates.stream().anyMatch(t -> t.rawPattern().equals(templatePattern));
        if (exists) {return;}
        ParsedTemplate parsed = TemplatePatternParser.parse(canonical, templatePattern, fieldTypes);
        templates.add(parsed);
        canonicalToVariations.computeIfAbsent(canonical, k -> new java.util.HashSet<>());
        lastUpdated = java.time.Instant.now();
    }

    @Override
    public java.util.Optional<io.casehub.platform.api.nlp.VariationLookupResult> lookupWithTemplates(String input) {
        java.util.Optional<String> literal = lookup(input);
        if (literal.isPresent()) {
            return java.util.Optional.of(new io.casehub.platform.api.nlp.VariationLookupResult.LiteralMatch(literal.get()));
        }
        ParsedTemplate                bestTemplate     = null;
        java.util.Map<String, String> bestFields       = null;
        int                           bestLiteralCount = -1;

        for (var entry : canonicalToTemplates.entrySet()) {
            for (ParsedTemplate template : entry.getValue()) {
                java.util.Optional<java.util.Map<String, String>> result = TemplateMatcher.match(input, template);
                if (result.isPresent()) {
                    int literalCount = TemplatePatternParser.countFixedWords(template.elements());
                    if (literalCount > bestLiteralCount) {
                        bestTemplate     = template;
                        bestFields       = result.get();
                        bestLiteralCount = literalCount;
                    }
                }
            }
        }
        if (bestTemplate != null) {
            surfaceHitCount.computeIfAbsent(bestTemplate.rawPattern(), k -> new java.util.concurrent.atomic.AtomicLong()).incrementAndGet();
            surfaceLastHit.put(bestTemplate.rawPattern(), Instant.now());
            return java.util.Optional.of(new io.casehub.platform.api.nlp.VariationLookupResult.TemplateMatch(
                    bestTemplate.canonical(), bestFields));
        }
        return java.util.Optional.empty();
    }

    @Override
    public java.util.Set<String> allTemplates(String canonical) {
        var templates = canonicalToTemplates.get(canonical);
        if (templates == null) {return java.util.Set.of();}
        return templates.stream().map(ParsedTemplate::rawPattern).collect(java.util.stream.Collectors.toSet());
    }

    @Override
    public java.util.List<io.casehub.platform.api.nlp.TemplateDetail> templateDetailsOf(String canonical) {
        var templates = canonicalToTemplates.get(canonical);
        if (templates == null) {return java.util.List.of();}
        return templates.stream()
                        .map(t -> {
                            var fieldTypes = t.elements().stream()
                                              .filter(e -> e instanceof io.casehub.rule.language.api.variation.PatternElement.Slot)
                                              .map(e -> (io.casehub.rule.language.api.variation.PatternElement.Slot) e)
                                              .collect(java.util.stream.Collectors.toMap(
                                                      io.casehub.rule.language.api.variation.PatternElement.Slot::name,
                                                      s -> s.type().name()));
                            return new io.casehub.platform.api.nlp.TemplateDetail(canonical, t.rawPattern(), fieldTypes);
                        })
                        .toList();
    }


    @Override
    public boolean removeTemplate(String canonical, String templatePattern) {
        var templates = canonicalToTemplates.get(canonical);
        if (templates == null) {return false;}
        boolean removed = templates.removeIf(t -> t.rawPattern().equals(templatePattern));
        if (removed) {lastUpdated = java.time.Instant.now();}
        return removed;
    }

}
