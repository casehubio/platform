package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.tree.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Demonstrates rendering a clause tree back to canonical English.
 * <p>
 * The key property is the <b>round trip</b>: for any accepted clause,
 * rendering its tree and re-checking the result must produce the same tree.
 * This guarantees that the canonical text is itself a valid clause.
 * <p>
 * Uses the billing model: Customer, Invoice (total, status, dueDate),
 * Payment (amount, date).
 */
class ClauseRendererTest {

    static ModelDescriptor billing;
    static Lexicon lexicon;
    static ClauseChecker checker;
    static ClauseRenderer renderer;

    @BeforeAll
    static void setup() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        lexicon = LexiconBuilder.build(billing);
        checker = ClauseChecker.forModel(billing);
        renderer = new ClauseRenderer(billing, lexicon);
    }

    // ── Round trip: render(tree) re-checks to the same tree ────

    @Nested
    class RoundTrip {

        /**
         * The core property: check a clause, render its tree, re-check the
         * rendered text, and verify the trees are equal.
         */
        void assertRoundTrips(String input, String rootTypeName) {
            var rootType = billing.type(rootTypeName);
            var result = checker.check(input, rootType);
            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "Input should be accepted: " + input + " → " + result);
            var accepted = (ClauseResult.Accepted) result;

            // Use the two-arg render so the root word matches the root type
            String rendered = renderer.render(accepted.tree(), rootType);
            assertNotNull(rendered, "Rendered text should not be null");
            assertFalse(rendered.isBlank(), "Rendered text should not be blank");

            var recheck = checker.check(rendered, rootType);
            assertInstanceOf(ClauseResult.Accepted.class, recheck,
                    "Rendered text should be accepted: '" + rendered + "' → " + recheck);
            var rechecked = (ClauseResult.Accepted) recheck;

            assertEquals(accepted.tree(), rechecked.tree(),
                    "Round trip should produce the same tree.\n" +
                    "  Original: " + input + "\n" +
                    "  Rendered: " + rendered);
        }

        @Test
        void comparisonRoundTrips() {
            assertRoundTrips("the invoice total is over $10,000", "Invoice");
        }

        @Test
        void stateClauseRoundTrips() {
            assertRoundTrips("the invoice is overdue", "Invoice");
        }

        @Test
        void negatedStateRoundTrips() {
            assertRoundTrips("the invoice is not paid", "Invoice");
        }

        @Test
        void possessionRoundTrips() {
            assertRoundTrips("the customer has an overdue invoice", "Customer");
        }

        @Test
        void possessionCountRoundTrips() {
            assertRoundTrips("the customer has at least 3 overdue invoices", "Customer");
        }

        @Test
        void noPossessionRoundTrips() {
            assertRoundTrips("the customer has no pending invoices", "Customer");
        }
    }

    // ── Specific rendering format ───────────────────────────────

    @Nested
    class Rendering {

        @Test
        void stateClauseRendersWithIsAndValue() {
            var statusMember = new MemberId(new TypeId("billing", "Invoice"), "status");
            var tree = new Clause.State(new Thing.Bound(new BindingId(0)),
                    statusMember, new EnumValueId(statusMember, "OVERDUE"), false);
            String text = renderer.render(tree);
            assertTrue(text.contains("is overdue"), "Should contain 'is overdue': " + text);
        }

        @Test
        void negatedStateRendersWithIsNot() {
            var statusMember = new MemberId(new TypeId("billing", "Invoice"), "status");
            var tree = new Clause.State(new Thing.Bound(new BindingId(0)),
                    statusMember, new EnumValueId(statusMember, "PAID"), true);
            String text = renderer.render(tree);
            assertTrue(text.contains("is not paid"), "Should contain 'is not paid': " + text);
        }

        @Test
        void comparisonRendersOperatorAsWords() {
            var prop = new Value.Prop(new Thing.Bound(new BindingId(0)),
                    new MemberId(new TypeId("billing", "Invoice"), "total"));
            var lit = new Value.Literal(new java.math.BigDecimal("10000"), "$10,000", "USD");

            assertEquals(renderer.render(new Clause.Compare(prop, Op.GT, lit)).contains("is over"), true);
            assertEquals(renderer.render(new Clause.Compare(prop, Op.LT, lit)).contains("is under"), true);
            assertEquals(renderer.render(new Clause.Compare(prop, Op.GE, lit)).contains("is at least"), true);
            assertEquals(renderer.render(new Clause.Compare(prop, Op.LE, lit)).contains("is at most"), true);
        }

        @Test
        void betweenRendersWithAnd() {
            var prop = new Value.Prop(new Thing.Bound(new BindingId(0)),
                    new MemberId(new TypeId("billing", "Invoice"), "total"));
            var tree = new Clause.Between(prop,
                    new Value.Literal(1000, "$1,000", null),
                    new Value.Literal(5000, "$5,000", null));
            String text = renderer.render(tree);
            assertTrue(text.contains("is between"), "Should contain 'is between': " + text);
            assertTrue(text.contains("and"), "Should contain 'and': " + text);
        }

        @Test
        void notClauseRendersWithPrefix() {
            var statusMember = new MemberId(new TypeId("billing", "Invoice"), "status");
            var inner = new Clause.State(new Thing.Bound(new BindingId(0)),
                    statusMember, new EnumValueId(statusMember, "OVERDUE"), false);
            String text = renderer.render(new Clause.Not(inner));
            assertTrue(text.startsWith("not: "), "Should start with 'not: ': " + text);
        }

        @Test
        void dateAgainstNowRendersReadably() {
            var date = new Value.Prop(new Thing.Bound(new BindingId(0)),
                    new MemberId(new TypeId("billing", "Invoice"), "dueDate"));
            var tree = new Clause.DateRelation(date, DateOp.MORE_THAN_AGO,
                    java.time.Duration.ofDays(30), null);
            String text = renderer.render(tree);
            assertTrue(text.contains("more than"), "Should contain 'more than': " + text);
            assertTrue(text.contains("30 days"), "Should contain '30 days': " + text);
            assertTrue(text.contains("ago"), "Should contain 'ago': " + text);
        }
    }
}
