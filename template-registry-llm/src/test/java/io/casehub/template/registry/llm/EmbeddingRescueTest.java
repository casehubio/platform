package io.casehub.template.registry.llm;

import io.casehub.neocortex.inference.DenseEmbedder;
import io.casehub.template.registry.ClassificationResult;
import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.NlpTokenizerFactory;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizerFactory;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class EmbeddingRescueTest {

    private final NlpTokenizerFactory tokenizerFactory = new OpenNlpTokenizerFactory();
    private final LanguageFamilyRegistry familyRegistry = createFamilyRegistry();
    private final Map<String, MatchingStrategy> strategies = Map.of("svo", new SvoMatchingStrategy());

    private static LanguageFamilyRegistry createFamilyRegistry() {
        var r = new LanguageFamilyRegistry();
        r.register("en", "svo");
        return r;
    }

    @Test
    void trailingKeywordGap_embeddingRescuesPartialMatch() {
        var embeddingModel = stubDenseEmbedder(0.75f);
        var registry       = createRegistry(embeddingModel, 0.5);
        registerTrailingKeywordTemplate(registry);

        TemplateMatch result = registry.match("test-ns", "Handle the report at headquarters");
        assertThat(result).isInstanceOf(TemplateMatch.Matched.class);
        var matched = (TemplateMatch.Matched) result;
        assertThat(matched.templateName()).isEqualTo("action-template");
        assertThat(matched.fields()).containsEntry("action", "Handle");
    }

    @Test
    void noDenseEmbedder_keywordFilteredFallsToLlm() {
        var registry = createRegistry(null, 0.5);
        registerTrailingKeywordTemplate(registry);

        TemplateMatch result = registry.match("test-ns", "Handle the report at headquarters");
        assertThat(result).isInstanceOf(TemplateMatch.Unmatched.class);
    }

    @Test
    void belowThreshold_embeddingDoesNotRescue() {
        var embeddingModel = stubDenseEmbedder(0.3f);
        var registry       = createRegistry(embeddingModel, 0.5);
        registerTrailingKeywordTemplate(registry);

        TemplateMatch result = registry.match("test-ns", "The weather is nice today");
        assertThat(result).isInstanceOf(TemplateMatch.Unmatched.class);
    }

    @Test
    void keywordAffinityPasses_embeddingNotCalled() {
        var callCount = new AtomicInteger(0);
        DenseEmbedder countingModel = new DenseEmbedder() {
            @Override
            public float[] embed(String text) {
                callCount.incrementAndGet();
                return new float[]{1.0f};
            }

            @Override
            public int dimension() {return 1;}
        };
        var registry = createRegistry(countingModel, 0.5);

        var templates = new LinkedHashMap<String, TemplateDefinition>();
        templates.put("cancel", new TemplateDefinition("cancel",
                                                       List.of("Cancel ${item}"), Map.of()));
        registry.register(new TemplateNamespace("test-ns", templates, "en"));

        int callsAfterRegister = callCount.get();
        registry.match("test-ns", "Cancel my subscription");
        assertThat(callCount.get()).isEqualTo(callsAfterRegister);
    }

    @Test
    void embeddingModelThrows_degradesGracefully() {
        DenseEmbedder failingModel = new DenseEmbedder() {
            @Override
            public float[] embed(String text) {
                throw new RuntimeException("API down");
            }

            @Override
            public int dimension() {return 2;}
        };
        var registry = createRegistry(failingModel, 0.5);
        registerTrailingKeywordTemplate(registry);

        TemplateMatch result = registry.match("test-ns", "Handle the report at headquarters");
        assertThat(result).isInstanceOf(TemplateMatch.Unmatched.class);
    }

    @Test
    void replaceOrRegister_clearsEmbeddingsAndSynonyms() {
        var embeddingModel = stubDenseEmbedder(0.75f);
        var registry       = createRegistry(embeddingModel, 0.5);
        registerTrailingKeywordTemplate(registry);

        // First match — embedding rescue should work
        TemplateMatch first = registry.match("test-ns", "Handle the report at headquarters");
        assertThat(first).isInstanceOf(TemplateMatch.Matched.class);

        // Replace namespace with a different template that won't match
        var templates = new LinkedHashMap<String, TemplateDefinition>();
        templates.put("other", new TemplateDefinition("other",
                                                      List.of("Completely different ${thing}"), Map.of()));
        registry.replaceOrRegister(new TemplateNamespace("test-ns", templates, "en"));

        // Old embedding data should be cleared — this input shouldn't match the new template
        TemplateMatch second = registry.match("test-ns", "Handle the report at headquarters");
        assertThat(second).isInstanceOf(TemplateMatch.Unmatched.class);
    }

    private AdaptiveTemplateRegistry createRegistry(DenseEmbedder embeddingModel,
                                                    double embeddingSimilarityThreshold) {
        return new AdaptiveTemplateRegistry(tokenizerFactory, familyRegistry, strategies, 0.5,
                                            (input, candidates, language) -> new ClassificationResult.Unmatched(),
                                            0.8, new ClassificationCache(Duration.ofMinutes(5), Duration.ofMinutes(1), 100),
                                            embeddingModel, embeddingSimilarityThreshold);
    }

    private void registerTrailingKeywordTemplate(AdaptiveTemplateRegistry registry) {
        var templates = new LinkedHashMap<String, TemplateDefinition>();
        templates.put("action-template", new TemplateDefinition("action-template",
                                                                List.of("${action} the ${target} at ${location} promptly"), Map.of()));
        registry.register(new TemplateNamespace("test-ns", templates, "en"));
    }

    private static DenseEmbedder stubDenseEmbedder(float similarity) {
        float   bx          = similarity;
        float   by          = (float) Math.sqrt(1.0 - similarity * similarity);
        float[] templateVec = new float[]{1.0f, 0.0f};
        float[] inputVec    = new float[]{bx, by};
        return new DenseEmbedder() {
            @Override
            public float[] embed(String text) {
                boolean isTemplateKeyword = text.toLowerCase().contains("promptly");
                return isTemplateKeyword ? templateVec : inputVec;
            }

            @Override
            public int dimension() {return 2;}
        };
    }
}
