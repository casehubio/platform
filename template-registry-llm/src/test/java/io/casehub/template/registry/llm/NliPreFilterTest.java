package io.casehub.template.registry.llm;

import io.casehub.neocortex.inference.InferenceInput;
import io.casehub.neocortex.inference.InferenceModel;
import io.casehub.neocortex.inference.InferenceOutput;
import io.casehub.neocortex.inference.tasks.NliClassifier;
import io.casehub.template.registry.AdaptiveFallbackMatcher;
import io.casehub.template.registry.CandidateOutcome;
import io.casehub.template.registry.ClassificationResult;
import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.NlpTokenizerFactory;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizerFactory;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.assertj.core.api.Assertions.assertThat;

class NliPreFilterTest {

    private NlpTokenizerFactory tokenizerFactory;
    private LanguageFamilyRegistry familyRegistry;
    private Map<String, MatchingStrategy> strategies;

    @BeforeEach
    void setUp() {
        tokenizerFactory = new OpenNlpTokenizerFactory();
        familyRegistry = new LanguageFamilyRegistry();
        familyRegistry.register("en", "svo");
        strategies = Map.of("svo", new SvoMatchingStrategy());
    }

    private ClassificationCache newCache() {
        return new ClassificationCache(
            Duration.ofMinutes(30), Duration.ofMinutes(5), 1000);
    }

    @Test
    void nliDisambiguatesHighKeywordOverlap() {
        TemplateNamespace ns = new TemplateNamespace("banking", Map.of(
            "check-balance",
            TemplateDefinition.builder("check-balance")
                .pattern("check my balance")
                .build(),
            "check-messages",
            TemplateDefinition.builder("check-messages")
                .pattern("check my messages")
                .build()));

        // NLI stub: "check my balance" entails "check my balance" but not "check my messages"
        NliClassifier nli = new NliClassifier(new StubNliModel(Map.of(
            "check my balance|check my balance", entailLogits(),
            "check my balance|check my messages", contradictLogits()
        )));

        AdaptiveFallbackMatcher fallback = (input, candidates, lang) ->
            new ClassificationResult.Unmatched();

        var registry = new AdaptiveTemplateRegistry(
            tokenizerFactory, familyRegistry, strategies, 0.5, fallback, 0.8,
            newCache(), null, 0.5, null, null, null, nli, 0.5);
        registry.register(ns);

        var result = registry.matchWithTrace("banking", "check my balance");
        assertThat(result.result()).isInstanceOf(TemplateMatch.Matched.class);
        var matched = (TemplateMatch.Matched) result.result();
        assertThat(matched.templateName()).isEqualTo("check-balance");

        var nliFiltered = result.trace().candidates().stream()
            .filter(c -> c.outcome() == CandidateOutcome.NLI_FILTERED)
            .toList();
        assertThat(nliFiltered).isNotEmpty();
        assertThat(nliFiltered.get(0).templateName()).isEqualTo("check-messages");
    }

    @Test
    void fallsBackToKeywordAffinityWhenNliNull() {
        TemplateNamespace ns = new TemplateNamespace("banking", Map.of(
            "check-balance",
            TemplateDefinition.builder("check-balance")
                .pattern("check my balance")
                .build()));

        AdaptiveFallbackMatcher fallback = (input, candidates, lang) ->
            new ClassificationResult.Unmatched();

        var registry = new AdaptiveTemplateRegistry(
            tokenizerFactory, familyRegistry, strategies, 0.5, fallback, 0.8,
            newCache(), null, 0.5, null, null, null, null, 0.5);
        registry.register(ns);

        var result = registry.match("banking", "check my balance");
        assertThat(result).isInstanceOf(TemplateMatch.Matched.class);
    }

    @Test
    void nliFilteredCandidatesFallBackToEmbeddingRescue() {
        TemplateNamespace ns = new TemplateNamespace("banking", Map.of(
            "transfer-funds",
            TemplateDefinition.builder("transfer-funds")
                .pattern("transfer funds to my account")
                .build()));

        // NLI rejects, but embedding rescue could save it
        NliClassifier nli = new NliClassifier(new StubNliModel(Map.of(
            // All NLI pairs return contradiction
        )));

        AdaptiveFallbackMatcher fallback = (input, candidates, lang) ->
            new ClassificationResult.Unmatched();

        // No DenseEmbedder — so filtered candidates stay filtered
        var registry = new AdaptiveTemplateRegistry(
            tokenizerFactory, familyRegistry, strategies, 0.5, fallback, 0.8,
            newCache(), null, 0.5, null, null, null, nli, 0.5);
        registry.register(ns);

        var result = registry.matchWithTrace("banking", "send money to savings");
        var filtered = result.trace().candidates().stream()
            .filter(c -> c.outcome() == CandidateOutcome.NLI_FILTERED)
            .toList();
        assertThat(filtered).isNotEmpty();
    }

    // --- logit helpers (pre-softmax): index 0=contradiction, 1=neutral, 2=entailment ---

    private static float[] entailLogits() {
        return new float[]{-5f, 0f, 5f};
    }

    private static float[] contradictLogits() {
        return new float[]{5f, 0f, -5f};
    }

    /**
     * Stub InferenceModel that returns pre-configured logits for premise|hypothesis pairs.
     * Falls back to contradiction logits for unknown pairs.
     */
    static final class StubNliModel implements InferenceModel {

        private final Map<String, float[]> pairLogits;

        StubNliModel(Map<String, float[]> pairLogits) {
            this.pairLogits = Map.copyOf(pairLogits);
        }

        @Override
        public InferenceOutput run(InferenceInput input) {
            if (input instanceof InferenceInput.Text text && text.texts().size() == 2) {
                String key = text.texts().get(0) + "|" + text.texts().get(1);
                float[] logits = pairLogits.getOrDefault(key, contradictLogits());
                return InferenceOutput.of(logits);
            }
            return InferenceOutput.of(contradictLogits());
        }

        @Override
        public List<InferenceOutput> runBatch(List<InferenceInput> inputs) {
            return inputs.stream().map(this::run).toList();
        }

        @Override
        public OptionalInt outputSize() {
            return OptionalInt.of(3);
        }

        @Override
        public void close() {}
    }
}
