package io.casehub.template.registry.llm;

import io.casehub.template.registry.AdaptiveFallbackMatcher;
import io.casehub.template.registry.ClassificationResult;
import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.NlpTokenizerFactory;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.VariationStore;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizerFactory;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class VariationStorePersistenceTest {

    private NlpTokenizerFactory tokenizerFactory;
    private LanguageFamilyRegistry familyRegistry;
    private Map<String, MatchingStrategy> strategies;
    private RecordingVariationStore store;

    @BeforeEach
    void setUp() {
        tokenizerFactory = new OpenNlpTokenizerFactory();
        familyRegistry = new LanguageFamilyRegistry();
        familyRegistry.register("en", "svo");
        strategies = Map.of("svo", new SvoMatchingStrategy());
        store = new RecordingVariationStore();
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
    void tryRegisterVariation_savesToStore() {
        var fallback = stubFallback(new ClassificationResult.Matched(
                "vote", Map.of("decision", "approve", "subject", "design"),
                "I totally ${decision} the ${subject}", 0.95));

        var registry = new AdaptiveTemplateRegistry(
                tokenizerFactory, familyRegistry, strategies, 0.5,
                fallback, 0.8, newCache(), null, 0.5, null, store, null);
        registry.register(reviewNamespace());

        registry.match("protocol:review", "I totally approve the design");

        assertThat(store.saved).hasSize(1);
        assertThat(store.saved.get(0).namespace()).isEqualTo("protocol:review");
        assertThat(store.saved.get(0).templateName()).isEqualTo("vote");
        assertThat(store.saved.get(0).pattern())
                .isEqualTo("I totally ${decision} the ${subject}");
    }

    @Test
    void register_loadsPersistedVariations() {
        store.preload("protocol:review",
                new VariationStore.LearnedVariation(
                        "protocol:review", "vote",
                        "I ${decision} the ${subject}",
                        Instant.now()));

        var fallback = stubFallback(new ClassificationResult.Unmatched());
        var registry = new AdaptiveTemplateRegistry(
                tokenizerFactory, familyRegistry, strategies, 0.5,
                fallback, 0.8, newCache(), null, 0.5, null, store, null);
        registry.register(reviewNamespace());

        var result = registry.match("protocol:review",
                "I approve the proposal");
        assertThat(result).isInstanceOf(TemplateMatch.Matched.class);
    }

    @Test
    void deregister_deletesAllFromStore() {
        var fallback = stubFallback(new ClassificationResult.Unmatched());
        var registry = new AdaptiveTemplateRegistry(
                tokenizerFactory, familyRegistry, strategies, 0.5,
                fallback, 0.8, newCache(), null, 0.5, null, store, null);
        registry.register(reviewNamespace());
        registry.deregister("protocol:review");

        assertThat(store.deletedNamespaces).contains("protocol:review");
    }

    @Test
    void replaceOrRegister_deletesAllFromStore() {
        var fallback = stubFallback(new ClassificationResult.Unmatched());
        var registry = new AdaptiveTemplateRegistry(
                tokenizerFactory, familyRegistry, strategies, 0.5,
                fallback, 0.8, newCache(), null, 0.5, null, store, null);
        registry.register(reviewNamespace());
        registry.replaceOrRegister(reviewNamespace());

        assertThat(store.deletedNamespaces).contains("protocol:review");
    }

    private static AdaptiveFallbackMatcher stubFallback(ClassificationResult result) {
        return (input, candidates, language) -> result;
    }

    static class RecordingVariationStore implements VariationStore {
        final CopyOnWriteArrayList<LearnedVariation> saved = new CopyOnWriteArrayList<>();
        final CopyOnWriteArrayList<String> deletedNamespaces = new CopyOnWriteArrayList<>();
        private final ConcurrentHashMap<String, List<LearnedVariation>> preloaded = new ConcurrentHashMap<>();

        void preload(String namespace, LearnedVariation... variations) {
            preloaded.computeIfAbsent(namespace, k -> new ArrayList<>())
                    .addAll(List.of(variations));
        }

        @Override
        public void save(String namespace, String templateName, String pattern) {
            saved.add(new LearnedVariation(namespace, templateName, pattern, Instant.now()));
        }

        @Override
        public List<LearnedVariation> loadAll(String namespace) {
            return preloaded.getOrDefault(namespace, List.of());
        }

        @Override
        public void delete(String namespace, String templateName, String pattern) {}

        @Override
        public void deleteAll(String namespace) {
            deletedNamespaces.add(namespace);
        }
    }
}
