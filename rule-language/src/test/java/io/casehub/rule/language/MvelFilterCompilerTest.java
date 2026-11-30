package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.tree.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Demonstrates compiling clause trees to MVEL subscription filter expressions.
 * <p>
 * The filter compiler translates the typed tree into MVEL text that the
 * {@code SubscriptionEngine} can evaluate over event data. It handles
 * comparisons, state checks, possession, dates, and navigation — but
 * throws {@link NotCompilable} for clause kinds that have no filter form
 * (change clauses, reverse navigation, global counts).
 * <p>
 * Uses the billing model: Customer, Invoice (total, status, dueDate),
 * Payment (amount, date).
 */
class MvelFilterCompilerTest {

    static ModelDescriptor billing;
    static ClauseChecker checker;
    static MvelFilterCompiler compiler;

    @BeforeAll
    static void setup() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        checker = ClauseChecker.forModel(billing);
        compiler = new MvelFilterCompiler(billing);
    }

    // ── Compilable clauses produce non-null MVEL ────────────────

    @Nested
    class CompilableClauses {

        @Test
        void comparisonProducesCompareTo() {
            // "the invoice total is over $10,000" → BigDecimal.compareTo > 0
            var tree = checkTree("the invoice total is over $10,000", "Invoice");
            String mvel = compiler.compile(tree, billing.type("Invoice"));
            assertNotNull(mvel);
            assertTrue(mvel.contains("compareTo"), "Money comparison should use compareTo: " + mvel);
            assertTrue(mvel.contains("> 0"), "GT should map to > 0: " + mvel);
        }

        @Test
        void stateClauseProducesEnumComparison() {
            // "the invoice is overdue" → status == InvoiceStatus.OVERDUE
            var tree = checkTree("the invoice is overdue", "Invoice");
            String mvel = compiler.compile(tree, billing.type("Invoice"));
            assertNotNull(mvel);
            assertTrue(mvel.contains("status"), "Should reference the status field: " + mvel);
        }

        @Test
        void negatedStateProducesNotEquals() {
            var tree = checkTree("the invoice is not paid", "Invoice");
            String mvel = compiler.compile(tree, billing.type("Invoice"));
            assertNotNull(mvel);
            assertTrue(mvel.contains("!="), "Negated state should use !=: " + mvel);
        }

        @Test
        void numberComparisonUsesOperator() {
            var tree = checkTree("the customer credit score is under 500", "Customer");
            String mvel = compiler.compile(tree, billing.type("Customer"));
            assertNotNull(mvel);
            assertTrue(mvel.contains("<") || mvel.contains("<="),
                    "Number comparison should use <: " + mvel);
        }
    }

    // ── Not-compilable clauses throw NotCompilable ──────────────

    @Nested
    class NotCompilableClauses {

        @Test
        void changeClauseThrowsWithReason() {
            var tree = new Clause.Change(new Thing.Bound(new BindingId(0)),
                    new MemberId(new TypeId("billing", "Invoice"), "status"), ChangeKind.BECOMES, null);
            var ex = assertThrows(NotCompilable.class,
                    () -> compiler.compile(tree, billing.type("Invoice")));
            assertTrue(ex.reason().contains("current state"),
                    "Should explain why: " + ex.reason());
        }

        @Test
        void reverseNavigationThrowsWithReason() {
            var fakeRelId = new RelationId(new TypeId("billing", "Invoice"), "customer");
            var tree = new Clause.Compare(
                    new Value.Prop(new Thing.Nav(new Thing.Bound(new BindingId(0)), fakeRelId),
                            new MemberId(new TypeId("billing", "Customer"), "creditScore")),
                    Op.GT, new Value.Literal(500, "500", null));
            assertThrows(NotCompilable.class,
                    () -> compiler.compile(tree, billing.type("Invoice")));
        }
    }

    // ── Helper ──────────────────────────────────────────────────

    private static Clause checkTree(String input, String rootType) {
        var result = checker.check(input, billing.type(rootType));
        assertInstanceOf(ClauseResult.Accepted.class, result,
                "Should be accepted: " + input + " → " + result);
        return ((ClauseResult.Accepted) result).tree();
    }
}
