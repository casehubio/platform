package io.casehub.template.registry.nlp;

import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.NamespaceMatchConfig;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizerFactory;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CompleteMatchRoutingTest {

    private static NlpTemplateRegistry registry;

    @BeforeAll
    static void setup() {
        LanguageFamilyRegistry family = new LanguageFamilyRegistry();
        family.register("en", "svo");
        registry = new NlpTemplateRegistry(new OpenNlpTokenizerFactory(), family,
                Map.of("svo", new SvoMatchingStrategy()), 0.5);

        var config = new NamespaceMatchConfig(true, false, NamespaceMatchConfig.LiteralMode.SURFACE);
        Map<String, TemplateDefinition> templates = new LinkedHashMap<>();
        templates.put("vote", TemplateDefinition.builder("vote")
                .pattern("I ${decision} this ${subject}[ because ${rationale}]")
                .variable("decision", VariableConstraint.enumOf("approve", "reject", "abstain"))
                .variable("subject", VariableConstraint.string())
                .variable("rationale", VariableConstraint.string().optional())
                .build());
        templates.put("escalate", TemplateDefinition.builder("escalate")
                .pattern("Escalating to ${target}[ due to ${reason}]")
                .variable("target", VariableConstraint.string())
                .variable("reason", VariableConstraint.string().optional())
                .build());
        registry.register(new TemplateNamespace("gov", templates, "en", 0, config));
    }

    @Test
    void validInput_matchesComplete() {
        TemplateMatch result = registry.match("gov", "I approve this design");
        assertInstanceOf(TemplateMatch.Matched.class, result);
        var matched = (TemplateMatch.Matched) result;
        assertTrue(matched.complete());
        assertEquals(1.0, matched.score());
        assertEquals("approve", matched.fields().get("decision"));
    }

    @Test
    void conditionalInput_unmatched() {
        TemplateMatch result = registry.match("gov", "I approve this design only if the tests pass");
        assertInstanceOf(TemplateMatch.Unmatched.class, result);
    }

    @Test
    void negationInput_unmatched() {
        TemplateMatch result = registry.match("gov",
                "Escalating to the security team is not needed");
        assertInstanceOf(TemplateMatch.Unmatched.class, result);
    }

    @Test
    void withRationale_matchesComplete() {
        TemplateMatch result = registry.match("gov", "I approve this design because it looks good");
        assertInstanceOf(TemplateMatch.Matched.class, result);
        var matched = (TemplateMatch.Matched) result;
        assertTrue(matched.complete());
        assertEquals("it looks good", matched.fields().get("rationale"));
    }

    @Test
    void truncatedInput_unmatched() {
        TemplateMatch result = registry.match("gov", "I approve this");
        assertInstanceOf(TemplateMatch.Unmatched.class, result);
    }

    @Test
    void escalateValid_matchesComplete() {
        TemplateMatch result = registry.match("gov", "Escalating to the security team");
        assertInstanceOf(TemplateMatch.Matched.class, result);
        var matched = (TemplateMatch.Matched) result;
        assertTrue(matched.complete());
        assertEquals("the security team", matched.fields().get("target"));
    }
}
