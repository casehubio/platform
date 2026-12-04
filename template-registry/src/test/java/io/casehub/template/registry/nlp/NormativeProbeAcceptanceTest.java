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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NormativeProbeAcceptanceTest {

    private static NlpTemplateRegistry registry;

    @BeforeAll
    static void setup() {
        LanguageFamilyRegistry family = new LanguageFamilyRegistry();
        family.register("en", "svo");
        registry = new NlpTemplateRegistry(new OpenNlpTokenizerFactory(), family,
                                           Map.of("svo", new SvoMatchingStrategy()), 0.5);

        var config = new NamespaceMatchConfig(true, true, NamespaceMatchConfig.LiteralMode.SURFACE);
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
        registry.register(new TemplateNamespace("protocol:review", templates, "en", 0, config));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "I approve this design only if the tests pass",
            "I approve this design, actually no I reject this design",
            "Escalating to the security team is not needed",
            "I approve this design but only under certain conditions",
            "I approve this",
            "Escalating to",
            "I accept nothing",
            "I approve this design only when reviewed",
            "I approve this design unless there are objections",
            "I approve this design however I have concerns",
            "Escalating to the manager is unnecessary",
            "Escalating to the team although it may not be needed",
            "I approve this design yet I remain skeptical",
            "I approve this design while reserving judgment"
    })
    void shouldNotMatch(String input) {
        TemplateMatch result = registry.match("protocol:review", input);
        assertInstanceOf(TemplateMatch.Unmatched.class, result,
                "Expected Unmatched for: \"" + input + "\" but got: " + result);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "I approve this design",
            "I reject this proposal",
            "I abstain this vote",
            "I approve this design because it looks good",
            "I reject this plan because it is too risky",
            "Escalating to the security team",
            "Escalating to the manager due to urgency",
            "I approve this feature because we need it",
            "Escalating to the board due to compliance concerns"
    })
    void shouldMatch(String input) {
        TemplateMatch result = registry.match("protocol:review", input);
        assertInstanceOf(TemplateMatch.Matched.class, result,
                "Expected Matched for: \"" + input + "\" but got: " + result);
        var matched = (TemplateMatch.Matched) result;
        assertTrue(matched.complete(), "Expected complete=true for: \"" + input + "\"");
        assertEquals(1.0, matched.score(), "Expected score=1.0 for: \"" + input + "\"");
    }
}
