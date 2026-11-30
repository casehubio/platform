package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.tree.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Demonstrates how to use the {@link ClauseChecker} to check schema-like English
 * against a data model.
 * <p>
 * This is the main API: build a checker once from a model descriptor, then
 * check individual clause lines. Each check returns one of three outcomes:
 * <ul>
 *   <li><b>Accepted</b> — exactly one reading; carries the tree and canonical text</li>
 *   <li><b>Rejected</b> — no reading; carries a diagnostic explaining why</li>
 *   <li><b>Ambiguous</b> — two or more readings; carries all of them</li>
 * </ul>
 * <p>
 * The billing model used here: Customer has invoices (each with total, status,
 * dueDate) and payments (each with amount, date). Invoice status can be
 * pending, overdue or paid.
 */
class ClauseCheckerTest {

    static ModelDescriptor billing;
    static ClauseChecker checker;

    @BeforeAll
    static void buildCheckerFromBillingModel() {
        // Build the model descriptor from Java classes — the reflection
        // provider discovers types, properties, relations and enum values.
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        // Build the checker — this creates the lexicon and clause shapes once.
        checker = ClauseChecker.forModel(billing);
    }

    // ── Basic comparisons ───────────────────────────────────────
    // "the invoice total is over $10,000"
    // These are the simplest clause kind: a property compared to a value.

    @Nested
    class BasicComparisons {

        @Test
        void invoiceTotalIsOverTenThousand() {
            var result = checker.check(
                    "the invoice total is over $10,000",
                    billing.type("Invoice"));

            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "A simple comparison should be accepted");
            var accepted = (ClauseResult.Accepted) result;
            assertInstanceOf(Clause.Compare.class, accepted.tree());
            var cmp = (Clause.Compare) accepted.tree();
            assertEquals(Op.GT, cmp.op());
        }

        @Test
        void creditScoreIsUnderFiveHundred() {
            var result = checker.check(
                    "the credit score is under 500",
                    billing.type("Customer"));

            assertInstanceOf(ClauseResult.Accepted.class, result);
            var cmp = (Clause.Compare) ((ClauseResult.Accepted) result).tree();
            // The normaliser converts "under 500" (LT 500) to "at most 499" (LE 499)
            // for whole numbers — this is the normal form (spec §7, rule 5)
            assertEquals(Op.LE, cmp.op());
        }

        @Test
        void invoiceTotalIsAtLeastOneThousand() {
            var result = checker.check(
                    "the invoice total is at least $1,000",
                    billing.type("Invoice"));

            assertInstanceOf(ClauseResult.Accepted.class, result);
            var cmp = (Clause.Compare) ((ClauseResult.Accepted) result).tree();
            assertEquals(Op.GE, cmp.op());
        }

        @Test
        void totalIsBetweenTwoValues() {
            var result = checker.check(
                    "the total is between $1,000 and $5,000",
                    billing.type("Invoice"));

            assertInstanceOf(ClauseResult.Accepted.class, result);
            assertInstanceOf(Clause.Between.class, ((ClauseResult.Accepted) result).tree());
        }
    }

    // ── State and enum values ───────────────────────────────────
    // "the invoice is overdue" — checks the status property against a known value.

    @Nested
    class StateAndEnumValues {

        @Test
        void invoiceIsOverdue() {
            var result = checker.check(
                    "the invoice is overdue",
                    billing.type("Invoice"));

            assertInstanceOf(ClauseResult.Accepted.class, result);
            var state = (Clause.State) ((ClauseResult.Accepted) result).tree();
            assertEquals("OVERDUE", state.value().constant());
            assertFalse(state.negated());
        }

        @Test
        void invoiceIsNotPaid() {
            var result = checker.check(
                    "the invoice is not paid",
                    billing.type("Invoice"));

            assertInstanceOf(ClauseResult.Accepted.class, result);
            var state = (Clause.State) ((ClauseResult.Accepted) result).tree();
            assertEquals("PAID", state.value().constant());
            assertTrue(state.negated());
        }
    }

    // ── Possession and counts ───────────────────────────────────
    // "the customer has an overdue invoice" — existential check on a relation.

    @Nested
    class PossessionAndCounts {

        @Test
        void customerHasAnOverdueInvoice() {
            var result = checker.check(
                    "the customer has an overdue invoice",
                    billing.type("Customer"));

            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "Should accept 'has an overdue invoice': " + result);
            var exists = (Clause.Exists) ((ClauseResult.Accepted) result).tree();
            assertEquals(Quantity.SOME, exists.quantity());
            assertNotNull(exists.filter(), "Should have a state filter for 'overdue'");
        }

        @Test
        void customerHasNoPendingInvoices() {
            var result = checker.check(
                    "the customer has no pending invoices",
                    billing.type("Customer"));

            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "Should accept 'has no pending invoices': " + result);
            var exists = (Clause.Exists) ((ClauseResult.Accepted) result).tree();
            assertEquals(Quantity.NONE, exists.quantity());
        }

        @Test
        void customerHasAtLeastThreeOverdueInvoices() {
            var result = checker.check(
                    "the customer has at least 3 overdue invoices",
                    billing.type("Customer"));

            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "Should accept 'has at least 3 overdue invoices': " + result);
            var exists = (Clause.Exists) ((ClauseResult.Accepted) result).tree();
            assertInstanceOf(Quantity.AtLeast.class, exists.quantity());
            assertEquals(3, ((Quantity.AtLeast) exists.quantity()).n());
        }
    }

    // ── Word-class equivalences ─────────────────────────────────
    // "more than" and "over" produce the same tree.

    @Nested
    class WordClassEquivalences {

        @Test
        void moreThanAndOverProduceSameTree() {
            var r1 = checker.check("the total is over $10,000", billing.type("Invoice"));
            var r2 = checker.check("the total is more than $10,000", billing.type("Invoice"));

            assertInstanceOf(ClauseResult.Accepted.class, r1);
            assertInstanceOf(ClauseResult.Accepted.class, r2);

            // Both should produce the same normalised tree
            var tree1 = ((ClauseResult.Accepted) r1).tree();
            var tree2 = ((ClauseResult.Accepted) r2).tree();
            assertEquals(TreeNormaliser.normalise(tree1), TreeNormaliser.normalise(tree2),
                    "'over' and 'more than' should produce the same normalised tree");
        }

        @Test
        void contractionIsAccepted() {
            // "isn't paid" should be accepted just like "is not paid"
            var result = checker.check("the invoice isn't paid", billing.type("Invoice"));
            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "Contraction 'isn't' should be expanded to 'is not': " + result);
        }
    }

    // ── Rejections ──────────────────────────────────────────────
    // The checker rejects input it cannot understand and says why.

    @Nested
    class Rejections {

        @Test
        void unknownWordIsRejectedWithDiagnostic() {
            var result = checker.check(
                    "the invoice foobar is overdue",
                    billing.type("Invoice"));

            assertInstanceOf(ClauseResult.Rejected.class, result);
            var diag = ((ClauseResult.Rejected) result).diagnostic();
            // The diagnostic should identify the problematic area
            assertNotNull(diag.reason());
        }

        @Test
        void emptyInputIsRejected() {
            var result = checker.check("", billing.type("Invoice"));
            assertInstanceOf(ClauseResult.Rejected.class, result);
        }
    }

    // ── Windowed possession ─────────────────────────────────────
    // "the customer has had no payment in 90 days"

    @Nested
    class WindowedPossession {

        @Test
        void customerHasHadNoPaymentInNinetyDays() {
            var result = checker.check(
                    "the customer has had no payment in 90 days",
                    billing.type("Customer"));

            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "Should accept windowed possession: " + result);
            var exists = (Clause.Exists) ((ClauseResult.Accepted) result).tree();
            assertEquals(Quantity.NONE, exists.quantity());
            assertNotNull(exists.window(), "Should have a time window");
        }
    }

    // ── Date comparisons ────────────────────────────────────────
    // "the due date is more than 30 days ago"

    @Nested
    class DateComparisons {

        @Test
        void dueDateIsMoreThanThirtyDaysAgo() {
            var result = checker.check(
                    "the due date is more than 30 days ago",
                    billing.type("Invoice"));

            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "Should accept date comparison: " + result);
            assertInstanceOf(Clause.DateRelation.class, ((ClauseResult.Accepted) result).tree());
        }
    }
}
