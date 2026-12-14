package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.BulkImportResult;
import io.casehub.platform.api.nlp.CorpusDescriptor;
import io.casehub.platform.api.nlp.CorpusStats;
import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.ManagedVariationEntry;
import io.casehub.platform.api.nlp.NormalisationChain;
import io.casehub.platform.api.nlp.NormalisedText;
import io.casehub.platform.api.nlp.PendingVariationHandler;
import io.casehub.platform.api.nlp.TemplateDetail;
import io.casehub.platform.api.nlp.TextNormaliser;
import io.casehub.platform.api.nlp.TextNormaliserDescriptor;
import io.casehub.platform.api.nlp.VariationCorpusApi;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.platform.api.nlp.VariationEntry;
import io.casehub.platform.api.nlp.VariationSource;
import io.quarkus.arc.All;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@ApplicationScoped
public class VariationCorpusService implements VariationCorpusApi {

    private final VariationCorpusRegistry registry;
    private final List<TextNormaliser> normalisers;
    private final PendingVariationHandler pendingHandler;

    @Inject
    public VariationCorpusService(VariationCorpusRegistry registry,
                                   @All List<TextNormaliser> normalisers,
                                   PendingVariationHandler pendingHandler) {
        this.registry = registry;
        this.normalisers = normalisers;
        this.pendingHandler = pendingHandler;
    }

    @Override
    public List<CorpusDescriptor> listCorpora() {
        return registry.discover().entrySet().stream()
                .map(e -> new CorpusDescriptor(e.getKey(), e.getValue().size(),
                        e.getValue().allCanonicals().size(), e.getValue().lastUpdated()))
                .toList();
    }

    @Override
    public List<VariationEntry> listVariations(String corpus, Optional<String> prefix,
                                                Optional<Integer> limit) {
        ManagedVariationCorpus c = resolveOrThrow(corpus);
        var canonicals = c.allCanonicals().stream()
                .filter(can -> prefix.map(p -> can.toLowerCase()
                        .startsWith(p.toLowerCase())).orElse(true))
                .sorted()
                .limit(limit.orElse(100))
                .toList();
        return canonicals.stream()
                .map(can -> new VariationEntry(can, c.variationsOf(can)))
                .toList();
    }

    @Override
    public List<VariationEntry> searchVariations(String corpus, String query) {
        ManagedVariationCorpus c = resolveOrThrow(corpus);
        Set<String> matches = c.search(query);
        return matches.stream()
                .map(match -> c.lookup(match).orElse(match))
                .distinct()
                .map(can -> new VariationEntry(can, c.variationsOf(can)))
                .toList();
    }

    @Override
    public VariationEntry registerVariation(String corpus, String canonical, String surfaceForm) {
        ManagedVariationCorpus c = resolveOrThrow(corpus);
        c.register(canonical, Set.of(surfaceForm));
        return new VariationEntry(canonical, c.variationsOf(canonical));
    }

    @Override
    public boolean removeVariation(String corpus, String canonical, String surfaceForm) {
        return resolveOrThrow(corpus).remove(canonical, surfaceForm);
    }

    @Override
    public CorpusStats corpusStats(String corpus) {
        ManagedVariationCorpus c = resolveOrThrow(corpus);
        int totalVariations = c.allCanonicals().stream()
                .mapToInt(can -> c.variationsOf(can).size())
                .sum();
        return new CorpusStats(corpus, c.size(), c.allCanonicals().size(),
                totalVariations, c.lastUpdated());
    }

    @Override
    public List<TextNormaliserDescriptor> listNormalisers() {
        List<TextNormaliserDescriptor> result = new ArrayList<>();
        for (TextNormaliser n : normalisers) {
            if (n instanceof NormalisationChain) {
                result.add(new TextNormaliserDescriptor("chain",
                        NormalisationChain.class.getSimpleName()));
            } else {
                String className = n.getClass().getSimpleName();
                String name = toKebabCase(className.replace("TextNormaliser", ""));
                result.add(new TextNormaliserDescriptor(name, className));
            }
        }
        return result;
    }

    @Override
    public NormalisedText normalise(String text) {
        NormalisationChain chain = new NormalisationChain(normalisers);
        return chain.normalise(text);
    }


    @Override
    public List<ManagedVariationEntry> listManagedVariations(
            String corpus, Optional<String> canonical, Optional<VariationSource> sourceFilter,
            Optional<Integer> offset, Optional<Integer> limit) {
        ManagedVariationCorpus c = resolveOrThrow(corpus);
        var canonicals = canonical
                                 .map(List::of)
                                 .orElseGet(() -> c.allCanonicals().stream().sorted().toList());
        return canonicals.stream()
                         .skip(offset.orElse(0))
                         .limit(limit.orElse(100))
                         .map(can -> {
                             var details = c.variationDetailsOf(can);
                             if (sourceFilter.isPresent()) {
                                 details = details.stream()
                                                  .filter(d -> d.source() == sourceFilter.get())
                                                  .toList();
                             }
                             return new ManagedVariationEntry(can, details);
                         })
                         .filter(e -> !e.variations().isEmpty() || sourceFilter.isEmpty())
                         .toList();
    }

    @Override
    public List<TemplateDetail> listTemplates(String corpus, String canonical) {
        ManagedVariationCorpus c = resolveOrThrow(corpus);
        return c.templateDetailsOf(canonical);
    }

    @Override
    public TemplateDetail registerTemplate(String corpus, String canonical,
                                           String pattern, Map<String, String> fieldTypes) {
        ManagedVariationCorpus c = resolveOrThrow(corpus);
        c.registerTemplate(canonical, pattern, fieldTypes);
        return new TemplateDetail(canonical, pattern, fieldTypes);
    }

    @Override
    public boolean removeTemplate(String corpus, String canonical, String pattern) {
        return resolveOrThrow(corpus).removeTemplate(canonical, pattern);
    }

    @Override
    public BulkImportResult importVariations(String corpus, List<VariationEntry> entries,
                                             VariationSource source, Optional<Boolean> force) {
        ManagedVariationCorpus c            = resolveOrThrow(corpus);
        int                    total        = 0, registered = 0, pending = 0, duplicates = 0, errors = 0;
        List<String>           errorDetails = new ArrayList<>();
        for (VariationEntry entry : entries) {
            for (String surfaceForm : entry.variations()) {
                total++;
                if (c.variationsOf(entry.canonical()).contains(surfaceForm)) {
                    duplicates++;
                    continue;
                }
                c.register(entry.canonical(), Set.of(surfaceForm), source, null);
                registered++;
            }
        }
        return new BulkImportResult(total, registered, pending, duplicates, errors, errorDetails);
    }


    @Override
    public List<io.casehub.platform.api.nlp.VariationDetail> deadVariations(String corpus,
                                                                            Optional<Integer> thresholdDays) {
        ManagedVariationCorpus c         = resolveOrThrow(corpus);
        int                    threshold = thresholdDays.orElse(30);
        java.time.Instant      cutoff    = java.time.Instant.now().minus(threshold, java.time.temporal.ChronoUnit.DAYS);
        return c.allCanonicals().stream()
                .flatMap(can -> c.variationDetailsOf(can).stream())
                .filter(d -> d.hitCount() == 0 && d.createdAt().isBefore(cutoff))
                .sorted(java.util.Comparator.comparing(io.casehub.platform.api.nlp.VariationDetail::createdAt))
                .toList();
    }

    private ManagedVariationCorpus resolveOrThrow(String corpus) {
        return registry.resolve(corpus)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown corpus: " + corpus));
    }

    private static String toKebabCase(String input) {
        return input.replaceAll("([a-z])([A-Z])", "$1-$2").toLowerCase();
    }
}
