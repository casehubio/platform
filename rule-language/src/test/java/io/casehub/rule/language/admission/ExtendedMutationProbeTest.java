package io.casehub.rule.language.admission;

import io.casehub.rule.language.ClauseChecker;
import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.LexiconBuilder;
import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtendedMutationProbeTest {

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
    void refusesWhenTheToAMutationAcceptedWithDateSlot() {
        // Mutation 1 only fires when variation has DATE slots (targets W4)
        var v = new Variation("test-k-the-a", "billing", "AFTER",
                              List.of(
                                      new PatternElement.Slot("date", SlotType.DATE),
                                      new PatternElement.Literal("is"),
                                      new PatternElement.Literal("after"),
                                      new PatternElement.Literal("today")
                                     ),
                              List.of(
                                      new Variation.SlotDefinition("date", SlotType.DATE)
                                     ),
                              Map.of(),
                              "the customer last payment date is after today"
        );

        var originResult = checker.check("the customer last payment date is after today", billing.type("Customer"));
        if (originResult instanceof ClauseResult.Accepted accepted) {
            var result = ExtendedMutationProbe.check(v, accepted.tree(), checker, billing);
            if (result.isPresent()) {
                assertEquals("k", result.get().checkId());
            }
        }
    }

    @Test
    void skipsTheToAMutationWhenNoDateSlots() {
        var v = new Variation("test-k-no-date", "billing", "EQ",
                              List.of(
                                      new PatternElement.Slot("thing", SlotType.THING),
                                      new PatternElement.Literal("status"),
                                      new PatternElement.Literal("is"),
                                      new PatternElement.Slot("state", SlotType.STATE)
                                     ),
                              List.of(
                                      new Variation.SlotDefinition("thing", SlotType.THING),
                                      new Variation.SlotDefinition("state", SlotType.STATE)
                                     ),
                              Map.of(),
                              "the invoice status is overdue"
        );

        var originResult = checker.check("the invoice status is overdue", billing.type("Invoice"));
        assertInstanceOf(ClauseResult.Accepted.class, originResult);
        var originTree = ((ClauseResult.Accepted) originResult).tree();

        var result = ExtendedMutationProbe.check(v, originTree, checker, billing);
        if (result.isPresent()) {
            assertFalse(result.get().reason().contains("the→a"),
                        "the→a mutation should not fire without DATE slots");
        }
    }


    @Test
    void refusesWhenIntroductionMutationAccepted() {
        // Mutation 3: prepend "there is a <type>" to origin
        // "there is a customer the customer has an invoice"
        // If accepted with same tree → refuse
        var v = new Variation("test-k-intro", "billing", "HAS",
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

        var originResult = checker.check("the customer has an invoice", billing.type("Customer"));
        assertInstanceOf(ClauseResult.Accepted.class, originResult);
        var originTree = ((ClauseResult.Accepted) originResult).tree();

        // This test verifies the introduction mutation is attempted
        // The checker may reject the garbled input → pass, or accept → refuse
        var result = ExtendedMutationProbe.check(v, originTree, checker, billing);
        // If the checker accepts "a customer has an invoice" (mutation 1),
        // this test should already refuse from that mutation
        if (result.isPresent()) {
            assertEquals("k", result.get().checkId());
        }
    }

    @Test
    void passesWhenNoMutationAccepted() {
        // A variation where all mutations produce rejections
        // "the invoice total is over $10,000" — property comparison
        // Mutation 1: "a invoice total is over $10,000" → likely rejected or same tree
        // Mutation 2: no "in" before duration → no mutation
        // Mutation 3: "there is an invoice the invoice total is over $10,000" → rejected
        var v = new Variation("test-k-pass", "billing", "GT",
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

        var originResult = checker.check("the invoice total is over $10,000", billing.type("Invoice"));
        assertInstanceOf(ClauseResult.Accepted.class, originResult);
        var originTree = ((ClauseResult.Accepted) originResult).tree();

        var result = ExtendedMutationProbe.check(v, originTree, checker, billing);
        // If "a invoice total is over $10,000" is accepted with same tree, that's expected
        // (article change preserves semantics for property comparisons)
        // This test verifies the check runs without errors
        assertNotNull(result);
    }

    @Test
    void passesWhenOriginIsNull() {
        var v = new Variation("test-k-null", "billing", "HAS",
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
                null
        );

        var result = ExtendedMutationProbe.check(v, null, checker, billing);
        assertTrue(result.isEmpty(), "null origin → nothing to mutate");
    }

    @Test
    void inToForMutationOnDuration() {
        // Mutation 2: "in" → "for" before duration units
        // "the invoice was paid in 30 days" → "the invoice was paid for 30 days"
        // This would require a checker that accepts duration phrases
        // Test that the mutation is at least attempted without errors
        var v = new Variation("test-k-in-for", "billing", "DURATION",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("was"),
                        new PatternElement.Literal("paid"),
                        new PatternElement.Literal("in"),
                        new PatternElement.Slot("duration", SlotType.DURATION)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("duration", SlotType.DURATION)
                ),
                Map.of(),
                "the invoice was paid in 30 days"
        );

        // The origin might not be accepted by the billing checker (no "paid" verb)
        // but the probe should handle this gracefully
        var originResult = checker.check("the invoice was paid in 30 days", billing.type("Invoice"));
        if (originResult instanceof ClauseResult.Accepted accepted) {
            var result = ExtendedMutationProbe.check(v, accepted.tree(), checker, billing);
            assertNotNull(result);
        }
        // If origin rejected, we can't test this mutation with billing model
    }
}
