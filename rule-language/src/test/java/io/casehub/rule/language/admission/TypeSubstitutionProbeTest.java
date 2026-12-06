package io.casehub.rule.language.admission;

import io.casehub.rule.language.ClauseChecker;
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

class TypeSubstitutionProbeTest {

    static ModelDescriptor billing;
    static ClauseChecker checker;

    @BeforeAll
    static void setUp() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        checker = ClauseChecker.forModel(billing);
    }

    @Test
    void refusesWhenSubstitutionChangesRelation() {
        // Pattern: {thing} has {other-thing} — both THING slots
        // Origin: "the customer has an invoice" → Exists(relation=invoices)
        // Substituting "invoice" → "payment": "the customer has a payment" → Exists(relation=payments)
        // "invoices" ≠ "payments" → refuse
        var v = new Variation("test-h-refuse", "billing", "HAS",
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
        assertInstanceOf(ClauseResult.Accepted.class, originResult, "origin must be accepted");
        var originTree = ((ClauseResult.Accepted) originResult).tree();

        var result = TypeSubstitutionProbe.check(v, originTree, checker, billing);
        assertTrue(result.isPresent(), "should refuse: substituting invoice→payment changes relation");
        assertEquals("h", result.get().checkId());
    }

    @Test
    void passesWhenAllSubstitutionsRejected() {
        // Pattern: {thing} total is over {value}
        // Origin: "the invoice total is over $10,000"
        // Substituting "invoice" → "customer": rejected (Customer has no "total" property)
        // Substituting "invoice" → "payment": rejected (Payment has no "total" property)
        var v = new Variation("test-h-pass", "billing", "GT",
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
        assertInstanceOf(ClauseResult.Accepted.class, originResult, "origin must be accepted");
        var originTree = ((ClauseResult.Accepted) originResult).tree();

        var result = TypeSubstitutionProbe.check(v, originTree, checker, billing);
        assertTrue(result.isEmpty(), "should pass: no substitution accepted");
    }

    @Test
    void passesWhenNoThingSlots() {
        var v = new Variation("test-h-noslot", "*", "GT",
                List.of(
                        new PatternElement.Slot("property", SlotType.PROPERTY),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("over"),
                        new PatternElement.Slot("value", SlotType.ANY)
                ),
                List.of(
                        new Variation.SlotDefinition("property", SlotType.PROPERTY),
                        new Variation.SlotDefinition("value", SlotType.ANY)
                ),
                Map.of(),
                null
        );

        var result = TypeSubstitutionProbe.check(v, null, checker, billing);
        assertTrue(result.isEmpty(), "no thing slots → nothing to substitute");
    }

    @Test
    void skipsTypeWordsAppearingAsPatternLiterals() {
        // "invoice" appears as a Literal in the pattern → not a thing filler → skip
        var v = new Variation("test-h-literal", "billing", "HAS",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("has"),
                        new PatternElement.Literal("an"),
                        new PatternElement.Literal("invoice")
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING)
                ),
                Map.of(),
                "the customer has an invoice"
        );

        var originResult = checker.check("the customer has an invoice", billing.type("Customer"));
        assertInstanceOf(ClauseResult.Accepted.class, originResult);
        var originTree = ((ClauseResult.Accepted) originResult).tree();

        // Only "customer" is a filler; "invoice" is a literal.
        // Substituting "customer" → "invoice"/"payment" should be rejected
        // (Invoice/Payment don't have invoices relation)
        var result = TypeSubstitutionProbe.check(v, originTree, checker, billing);
        assertTrue(result.isEmpty(), "type word as literal should not be substituted");
    }

    @Test
    void passesWhenOriginIsNull() {
        var v = new Variation("test-h-null", "billing", "HAS",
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

        var result = TypeSubstitutionProbe.check(v, null, checker, billing);
        assertTrue(result.isEmpty(), "null origin → nothing to substitute");
    }
}
