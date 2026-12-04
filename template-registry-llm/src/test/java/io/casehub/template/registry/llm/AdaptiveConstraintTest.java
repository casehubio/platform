package io.casehub.template.registry.llm;

import io.casehub.template.registry.AdaptiveFallbackMatcher;
import io.casehub.template.registry.ClassificationResult;
import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.NamespaceMatchConfig;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizerFactory;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AdaptiveConstraintTest {

    private AdaptiveTemplateRegistry createRegistry(AdaptiveFallbackMatcher fallback,
                                                     NamespaceMatchConfig config) {
        LanguageFamilyRegistry family = new LanguageFamilyRegistry();
        family.register("en", "svo");
        var registry = new AdaptiveTemplateRegistry(new OpenNlpTokenizerFactory(), family,
                Map.of("svo", new SvoMatchingStrategy()), 0.5, fallback, 0.8,
                new ClassificationCache(Duration.ofMinutes(30), Duration.ofMinutes(5), 1000));

        Map<String, TemplateDefinition> templates = new LinkedHashMap<>();
        templates.put("vote", TemplateDefinition.builder("vote")
                .pattern("I ${decision} this ${subject}")
                .variable("decision", VariableConstraint.enumOf("approve", "reject", "abstain"))
                .variable("subject", VariableConstraint.string())
                .build());
        registry.register(new TemplateNamespace("test", templates, "en", 0, config));
        return registry;
    }

    @Test
    void outOfEnumValue_rejected() {
        AdaptiveFallbackMatcher fake = (input, candidates, lang) ->
                new ClassificationResult.Matched("vote",
                        Map.of("decision", "maybe", "subject", "design"),
                        "I ${decision} this ${subject}", 0.95);
        var registry = createRegistry(fake, null);
        TemplateMatch result = registry.match("test", "some unknown input");
        assertInstanceOf(TemplateMatch.Unmatched.class, result);
    }

    @Test
    void validEnumValue_accepted() {
        AdaptiveFallbackMatcher fake = (input, candidates, lang) ->
                new ClassificationResult.Matched("vote",
                        Map.of("decision", "approve", "subject", "design"),
                        "I ${decision} this ${subject}", 0.95);
        var registry = createRegistry(fake, null);
        TemplateMatch result = registry.match("test", "some unknown input");
        assertInstanceOf(TemplateMatch.Matched.class, result);
    }

    @Test
    void governanceNamespace_noAutoRegistration() {
        var config = new NamespaceMatchConfig(false, true, NamespaceMatchConfig.LiteralMode.LEMMA);
        AdaptiveFallbackMatcher fake = (input, candidates, lang) ->
                new ClassificationResult.Matched("vote",
                        Map.of("decision", "approve", "subject", "design"),
                        "I ${decision} this ${subject}", 0.95);
        var registry = createRegistry(fake, config);
        registry.match("test", "some unknown input");
        var schema = registry.schema("test", "vote");
        assertTrue(schema.isPresent());
        assertEquals(1, schema.get().patterns().size());
    }
}
