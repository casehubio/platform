package io.casehub.template.registry.llm.experiment1015n;

import io.casehub.template.registry.AdaptiveFallbackMatcher;
import io.casehub.template.registry.ClassificationResult;
import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.llm.AdaptiveTemplateRegistry;
import io.casehub.template.registry.llm.ClassificationCache;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizerFactory;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * THROWAWAY probe (#1015), weakness 8: adaptive tier with a FAKE fallback (no model is called).
 * The fake plays a model that misreads a negated vote. Real "protocol:review" templates (copied from qhorus).
 * Expected BEFORE running (correct behaviour): none of the three inputs should come back Matched as an approve vote,
 * and a field outside the enum (decision=maybe) should never be returned.
 */
class Experiment1015nAdaptiveProbeTest {

    private static final Path OUT = Path.of("/Users/mdproctor/claude/casehub/slots/232/platform/template-registry-llm/target/experiment1015n");

    private static String show(TemplateMatch m) {
        if (m instanceof TemplateMatch.Matched mm) {
            return "Matched template=" + mm.templateName() + " patternIndex=" + mm.patternIndex() + " score=" + mm.score() + " fields=" + new java.util.TreeMap<>(mm.fields());
        }
        return m.getClass().getSimpleName();
    }

    @Test
    void fakeFallback() throws Exception {
        Map<String, TemplateDefinition> real = new LinkedHashMap<>();
        real.put("vote", TemplateDefinition.builder("vote")
                .pattern("I ${decision} this ${subject}[ because ${rationale}]")
                .variable("decision", VariableConstraint.enumOf("approve", "reject", "abstain"))
                .variable("subject", VariableConstraint.string())
                .variable("rationale", VariableConstraint.string().optional())
                .build());
        real.put("escalate", TemplateDefinition.builder("escalate")
                .pattern("Escalating to ${target}[ due to ${reason}]")
                .variable("target", VariableConstraint.string())
                .variable("reason", VariableConstraint.string().optional())
                .build());

        List<String> calls = new ArrayList<>();
        AdaptiveFallbackMatcher fake = (input, candidates, lang) -> {
            calls.add(input);
            if (input.startsWith("I am not in favour")) {
                // out-of-enum decision, low confidence (below 0.8: no variation registration)
                return new ClassificationResult.Matched("vote", Map.of("decision", "maybe", "subject", "design"),
                        "I am not in favour of this ${subject}", 0.3);
            }
            if (input.startsWith("I would not sign off")) {
                // misread negation, high confidence, suggests a variation that keeps every variable
                return new ClassificationResult.Matched("vote", Map.of("decision", "approve", "subject", "design"),
                        "I would not ${decision} off on this ${subject}[ because ${rationale}]", 0.95);
            }
            return new ClassificationResult.Unmatched();
        };

        LanguageFamilyRegistry family = new LanguageFamilyRegistry();
        family.register("en", "svo");
        AdaptiveTemplateRegistry registry = new AdaptiveTemplateRegistry(new OpenNlpTokenizerFactory(), family,
                Map.of("svo", new SvoMatchingStrategy()), 0.5, fake, 0.8,
                new ClassificationCache(Duration.ofMinutes(30), Duration.ofMinutes(5), 1000));
        registry.register(new TemplateNamespace("protocol:review", real));

        List<String> out = new ArrayList<>();
        String a = "I am not in favour of this design";
        String b = "I would not sign off on this design";
        String c = "I would not reject off on this plan";
        out.add("1 `" + a + "` -> " + show(registry.match("protocol:review", a)));
        out.add("2 `" + b + "` -> " + show(registry.match("protocol:review", b)));
        out.add("patterns of vote after 2: " + registry.schema("protocol:review", "vote").map(s -> s.patterns()).orElse(null));
        int before = calls.size();
        out.add("3 `" + c + "` -> " + show(registry.match("protocol:review", c)));
        out.add("fallback called for 3: " + (calls.size() > before));
        out.add("fallback calls: " + calls);
        Files.createDirectories(OUT);
        Files.write(OUT.resolve("adaptive.txt"), out);
    }
}
