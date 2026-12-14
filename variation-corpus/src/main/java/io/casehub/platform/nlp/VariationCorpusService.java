package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.CorpusDescriptor;
import io.casehub.platform.api.nlp.CorpusStats;
import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.NormalisationChain;
import io.casehub.platform.api.nlp.NormalisedText;
import io.casehub.platform.api.nlp.TextNormaliser;
import io.casehub.platform.api.nlp.TextNormaliserDescriptor;
import io.casehub.platform.api.nlp.VariationCorpusApi;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.platform.api.nlp.VariationEntry;
import io.casehub.platform.api.nlp.VariationHitStats;
import io.quarkus.arc.All;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@ApplicationScoped
public class VariationCorpusService implements VariationCorpusApi {

    private final VariationCorpusRegistry registry;
    private final List<TextNormaliser> normalisers;

    @Inject
    public VariationCorpusService(VariationCorpusRegistry registry,
                                   @All List<TextNormaliser> normalisers) {
        this.registry = registry;
        this.normalisers = normalisers;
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
        c.register(canonical, Set.of(surfaceForm), "MANUAL");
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
        long totalHits = c.allCanonicals().stream()
                          .flatMap(can -> c.hitStats(can).stream())
                          .mapToLong(VariationHitStats::hitCount)
                          .sum();
        return new CorpusStats(corpus, c.size(), c.allCanonicals().size(),
                               totalVariations, c.lastUpdated(), totalHits);
    }

    @Override
    public List<VariationHitStats> hitStats(String corpus, String canonical) {
        return resolveOrThrow(corpus).hitStats(canonical);
    }

    @Override
    public List<VariationHitStats> staleVariations(String corpus, int thresholdDays) {
        ManagedVariationCorpus c = resolveOrThrow(corpus);
        java.time.Instant threshold = java.time.Instant.now().minus(java.time.Duration.ofDays(thresholdDays));
        return c.allCanonicals().stream()
                .flatMap(can -> c.hitStats(can).stream())
                .filter(s -> {
                    if (s.lastHitAt() == null) {
                        return s.registeredAt().isBefore(threshold);
                    }
                    return s.lastHitAt().isBefore(threshold);
                })
                .toList();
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

    private ManagedVariationCorpus resolveOrThrow(String corpus) {
        return registry.resolve(corpus)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown corpus: " + corpus));
    }

    private static String toKebabCase(String input) {
        return input.replaceAll("([a-z])([A-Z])", "$1-$2").toLowerCase();
    }
}
