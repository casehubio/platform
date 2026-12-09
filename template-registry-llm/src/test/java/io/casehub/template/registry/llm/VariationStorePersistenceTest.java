package io.casehub.template.registry.llm;

import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.template.registry.AdaptiveFallbackMatcher;
import io.casehub.template.registry.ClassificationResult;
import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.NlpTokenizerFactory;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizerFactory;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class VariationStorePersistenceTest {

    private NlpTokenizerFactory tokenizerFactory;
    private LanguageFamilyRegistry familyRegistry;
    private Map<String, MatchingStrategy> strategies;
    private RecordingCorpusRegistry corpusRegistry;

    @BeforeEach
    void setUp() {
        tokenizerFactory = new OpenNlpTokenizerFactory();
        familyRegistry = new LanguageFamilyRegistry();
        familyRegistry.register("en", "svo");
        strategies = Map.of("svo", new SvoMatchingStrategy());
        corpusRegistry = new RecordingCorpusRegistry();
    }

    private ClassificationCache newCache() {
        return new ClassificationCache(
                Duration.ofMinutes(30), Duration.ofMinutes(5), 1000);
    }

    private TemplateNamespace reviewNamespace() {
        return new TemplateNamespace("protocol:review", Map.of("vote",
                TemplateDefinition.builder("vote")
                        .pattern("I ${decision} this ${subject}")
                        .variable("decision", VariableConstraint.enumOf("approve", "reject"))
                        .variable("subject", VariableConstraint.string())
                        .build()));
    }

    @Test
    void tryRegisterVariation_savesToCorpus() {
        corpusRegistry.getOrCreate("protocol:review");
        var fallback = stubFallback(new ClassificationResult.Matched(
                "vote", Map.of("decision", "approve", "subject", "design"),
                "I totally ${decision} the ${subject}", 0.95));

        var registry = new AdaptiveTemplateRegistry(
                tokenizerFactory, familyRegistry, strategies, 0.5,
                fallback, 0.8, newCache(), null, 0.5, null, corpusRegistry, null);
        registry.register(reviewNamespace());

        registry.match("protocol:review", "I totally approve the design");

        var corpus = corpusRegistry.resolve("protocol:review");
        assertThat(corpus).isPresent();
        assertThat(corpus.get().variationsOf("vote"))
                .contains("I totally ${decision} the ${subject}");
    }

    @Test
    void register_loadsPersistedVariations() {
        var corpus = corpusRegistry.getOrCreate("protocol:review");
        corpus.register("vote", Set.of("I ${decision} the ${subject}"));

        var fallback = stubFallback(new ClassificationResult.Unmatched());
        var registry = new AdaptiveTemplateRegistry(
                tokenizerFactory, familyRegistry, strategies, 0.5,
                fallback, 0.8, newCache(), null, 0.5, null, corpusRegistry, null);
        registry.register(reviewNamespace());

        var result = registry.match("protocol:review",
                "I approve the proposal");
        assertThat(result).isInstanceOf(TemplateMatch.Matched.class);
    }

    @Test
    void deregister_removesCorpus() {
        var fallback = stubFallback(new ClassificationResult.Unmatched());
        var registry = new AdaptiveTemplateRegistry(
                tokenizerFactory, familyRegistry, strategies, 0.5,
                fallback, 0.8, newCache(), null, 0.5, null, corpusRegistry, null);
        registry.register(reviewNamespace());
        registry.deregister("protocol:review");

        assertThat(corpusRegistry.deregistered).contains("protocol:review");
    }

    @Test
    void replaceOrRegister_clearsCorpusContents() {
        var corpus = corpusRegistry.getOrCreate("protocol:review");
        corpus.register("vote", Set.of("some learned pattern"));

        var fallback = stubFallback(new ClassificationResult.Unmatched());
        var registry = new AdaptiveTemplateRegistry(
                tokenizerFactory, familyRegistry, strategies, 0.5,
                fallback, 0.8, newCache(), null, 0.5, null, corpusRegistry, null);
        registry.register(reviewNamespace());
        registry.replaceOrRegister(reviewNamespace());

        assertThat(corpusRegistry.resolve("protocol:review")).isPresent();
        assertThat(corpus.allCanonicals()).isEmpty();
    }

    private static AdaptiveFallbackMatcher stubFallback(ClassificationResult result) {
        return (input, candidates, language) -> result;
    }

    static class RecordingCorpusRegistry implements VariationCorpusRegistry {
        final CopyOnWriteArrayList<String> deregistered = new CopyOnWriteArrayList<>();
        private final ConcurrentHashMap<String, InlineCorpus> corpuses = new ConcurrentHashMap<>();

        InlineCorpus getOrCreate(String name) {
            return corpuses.computeIfAbsent(name, k -> new InlineCorpus());
        }

        @Override
        public void register(String name, ManagedVariationCorpus corpus) {
            if (corpus instanceof InlineCorpus ic) {
                corpuses.put(name, ic);
            }
        }

        @Override
        public Optional<ManagedVariationCorpus> resolve(String name) {
            return Optional.ofNullable(corpuses.get(name));
        }

        @Override
        public Map<String, ManagedVariationCorpus> discover() {
            return Map.copyOf(corpuses);
        }

        @Override
        public boolean deregister(String name) {
            deregistered.add(name);
            return corpuses.remove(name) != null;
        }
    }

    static class InlineCorpus implements ManagedVariationCorpus {
        private final ConcurrentHashMap<String, Set<String>> data = new ConcurrentHashMap<>();

        @Override
        public Optional<String> lookup(String surfaceForm) {
            for (var entry : data.entrySet()) {
                if (entry.getKey().equals(surfaceForm) || entry.getValue().contains(surfaceForm)) {
                    return Optional.of(entry.getKey());
                }
            }
            return Optional.empty();
        }

        @Override
        public void register(String canonical, Set<String> variations) {
            data.computeIfAbsent(canonical, k -> ConcurrentHashMap.newKeySet())
                .addAll(variations);
        }

        @Override
        public Set<String> variationsOf(String canonical) {
            return data.getOrDefault(canonical, Set.of());
        }

        @Override
        public int size() {
            return data.size();
        }

        @Override
        public boolean remove(String canonical, String surfaceForm) {
            var set = data.get(canonical);
            return set != null && set.remove(surfaceForm);
        }

        @Override
        public boolean removeCanonical(String canonical) {
            return data.remove(canonical) != null;
        }

        @Override
        public Set<String> allCanonicals() {
            return Set.copyOf(data.keySet());
        }

        @Override
        public Set<String> search(String query) {
            return Set.of();
        }

        @Override
        public Instant lastUpdated() {
            return Instant.now();
        }
    }
}
