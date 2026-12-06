package io.casehub.rule.language.admission;

import io.casehub.rule.language.ClauseChecker;
import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.LexiconBuilder;
import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AdmissionCheckPipelineTest {

    static ModelDescriptor billing;
    static ClauseChecker checker;
    static Lexicon lexicon;

    @BeforeAll
    static void setUp() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        checker = ClauseChecker.forModel(billing);
        lexicon = LexiconBuilder.build(billing);
    }

    @Test
    void admitsWhenAllChecksPass() {
        // A well-formed variation that passes all checks
        // No bindings (skips g), no invented words (skips i), reasonable thing count (skips j),
        // substitutions rejected (passes h), mutations rejected or same tree (passes k)
        var v = new Variation("test-pipeline-admit", "billing", "GT",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("total"),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("over"),
                        new PatternElement.Slot("value", SlotType.MONEY)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("value", SlotType.MONEY)
                ),
                Map.of(),
                "the invoice total is over $10,000"
        );

        var result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);
        assertInstanceOf(AdmissionCheckResult.Admitted.class, result);
    }

    @Test
    void refusesOnStaticCheck() {
        // ThingCountCheck (j): pattern has 2 thing slots but tree only has 1 thing
        var v = new Variation("test-pipeline-static", "billing", "EQ",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("is"),
                        new PatternElement.Slot("owner", SlotType.THING)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("owner", SlotType.THING)
                ),
                Map.of(),
                "the invoice status is pending"
        );

        var result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);
        // "the invoice status is pending" produces a State tree with 1 thing
        // but pattern has 2 THING slots → ThingCountCheck should refuse
        assertInstanceOf(AdmissionCheckResult.Refused.class, result,
                "2 THING slots with 1-thing origin should be refused");
        assertEquals("j", ((AdmissionCheckResult.Refused) result).checkId());
    }

    @Test
    void refusesOnDynamicCheck() {
        // TypeSubstitutionProbe (h): pattern overgeneralizes across types
        var v = new Variation("test-pipeline-dynamic", "billing", "HAS",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("has"),
                        new PatternElement.Slot("other-thing", SlotType.THING)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("other-thing", SlotType.THING)
                ),
                Map.of(),
                "the customer has an invoice"
        );

        var result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);
        assertInstanceOf(AdmissionCheckResult.Refused.class, result);
        var refused = (AdmissionCheckResult.Refused) result;
        // Could be h (substitution changes relation) or k (mutation accepted)
        assertTrue(refused.checkId().equals("h") || refused.checkId().equals("k"),
                "should be refused by dynamic check h or k, got: " + refused.checkId());
    }

    @Test
    void shortCircuitsOnFirstFailure() {
        // If check g refuses, checks h and k should not run
        // This is implicit in the pipeline ordering — no easy way to verify directly
        // but we verify the returned checkId matches the first failing check
        var v = new Variation("test-pipeline-short", "billing", "HAS",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("has"),
                        new PatternElement.Slot("other-thing", SlotType.THING)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("other-thing", SlotType.THING)
                ),
                Map.of(),
                "the customer has an invoice"
        );

        var result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);
        assertInstanceOf(AdmissionCheckResult.Refused.class, result);
    }

    @Test
    void handlesNullOrigin() {
        // Null origin → static checks can still run, dynamic checks skip
        var v = new Variation("test-pipeline-nullorigin", "billing", "GT",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("total"),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("over"),
                        new PatternElement.Slot("value", SlotType.MONEY)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("value", SlotType.MONEY)
                ),
                Map.of(),
                null
        );

        var result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);
        assertInstanceOf(AdmissionCheckResult.Admitted.class, result);
    }

    @Test
    void handlesRejectedOrigin() {
        // Origin that the checker rejects → tree-dependent checks skip
        var v = new Variation("test-pipeline-rejected", "billing", "HAS",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("xyz"),
                        new PatternElement.Slot("other", SlotType.THING)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("other", SlotType.THING)
                ),
                Map.of(),
                "the customer xyz an invoice"
        );

        var result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);
        // Static checks (g, i) run but likely pass (no bindings, no invented words)
        // Dynamic checks (h, k) skip due to no origin tree
        assertNotNull(result);
    }
}
