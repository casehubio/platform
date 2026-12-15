package io.casehub.rule.language.evaluation;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.RuleParseResult;
import io.casehub.rule.language.RuleParser;
import io.casehub.rule.language.api.EnumValueId;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleEvaluatorTest {

    static final TypeId INVOICE_T = new TypeId("billing", "Invoice");
    static final TypeId CUSTOMER_T = new TypeId("billing", "Customer");
    static final MemberId TOTAL = new MemberId(INVOICE_T, "total");
    static final MemberId STATUS = new MemberId(INVOICE_T, "status");


    static ModelDescriptor billing;
    static RuleParser parser;
    static RuleEvaluator evaluator;

    @BeforeAll
    static void setup() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        parser = new RuleParser(billing);
        evaluator = new RuleEvaluator();
    }

    @Test
    void compare_gt_fires_when_above_threshold() {
        var tree = parse("""
                         Rule: high value
                         When all of the following hold:
                         - the invoice total is over $10,000
                         then:
                         - flag
                         """);
        // Build the typical world using the boundary generator — works regardless of
        // whether the clause is Bound(0) or Nav form (depends on type resolution order)
        var gen   = new io.casehub.rule.language.boundary.BoundaryExampleGenerator(billing, evaluator);
        var world = gen.generate(tree).typicalCase().world();
        assertTrue(evaluator.evaluate(tree, world).fires());
    }

    @Test
    void compare_gt_does_not_fire_at_boundary() {
        var tree = parse("""
                         Rule: high value
                         When all of the following hold:
                         - the invoice total is over $10,000
                         then:
                         - flag
                         """);
        var gen      = new io.casehub.rule.language.boundary.BoundaryExampleGenerator(billing, evaluator);
        var examples = gen.generate(tree);
        assertTrue(!examples.rows().isEmpty(), "Expected boundary rows for a comparison rule");
        assertTrue(evaluator.evaluate(tree, examples.rows().get(0).nonFiringWorld()).doesNotFire());
    }

    @Test
    void all_of_requires_all_conditions() {        // ALL-OF semantics: both conditions must hold. Build a world where total IS satisfied
        // but invoice status is NOT overdue. The rule must not fire.
        var tree = parse("""
                         Rule: overdue high value
                         When all of the following hold:
                         - the invoice total is over $10,000
                         - the invoice is overdue
                         then:
                         - flag
                         """);
        // Start from a typical world (fires all conditions) then flip the status.
        // The boundary generator correctly builds the world for whatever clause form is used.
        var gen          = new io.casehub.rule.language.boundary.BoundaryExampleGenerator(billing, evaluator);
        var typicalWorld = gen.generate(tree).typicalCase().world();
        // The typical world satisfies ALL conditions — verify it fires as a sanity check
        assertTrue(evaluator.evaluate(tree, typicalWorld).fires(),
                   "Typical world should satisfy all conditions");

        // Now build a world where total > 10,000 but status is NOT overdue (use PAID).
        // This tests that ALL-OF truly gates on each condition independently.
        // We re-parse a single-condition rule to get the right world for just the total.
        var totalOnlyTree = parse("""
                                  Rule: high value only
                                  When all of the following hold:
                                  - the invoice total is over $10,000
                                  then:
                                  - flag
                                  """);
        var totalOnlyWorld = gen.generate(totalOnlyTree).typicalCase().world();
        // totalOnlyWorld has total satisfied but no OVERDUE status set → rule does not fire
        assertTrue(evaluator.evaluate(tree, totalOnlyWorld).doesNotFire(),
                   "World with total satisfied but no overdue status must not fire ALL-OF rule");
    }

    @Test
    void exists_fires_when_related_object_present() {
        var tree = parse("""
                Rule: has overdue invoice
                When all of the following hold:
                - the customer has an overdue invoice
                then:
                - flag
                """);
        var customerId = new BindingId(0);
        var relId = new RelationId(CUSTOMER_T, "invoices");
        var invoice = FactObject.builder(INVOICE_T)
                .prop(STATUS, new EnumValueId(STATUS, "OVERDUE"))
                .build();
        var customer = FactObject.builder(CUSTOMER_T)
                .relation(relId, invoice)
                .build();
        var world = new EvalWorld(Map.of(customerId, customer));
        assertTrue(evaluator.evaluate(tree, world).fires());
    }

    @Test
    void exists_does_not_fire_when_related_collection_empty() {
        var tree = parse("""
                Rule: has overdue invoice
                When all of the following hold:
                - the customer has an overdue invoice
                then:
                - flag
                """);
        var customerId = new BindingId(0);
        var relId = new RelationId(CUSTOMER_T, "invoices");
        var customer = FactObject.builder(CUSTOMER_T)
                .relation(relId)  // empty
                .build();
        var world = new EvalWorld(Map.of(customerId, customer));
        assertTrue(evaluator.evaluate(tree, world).doesNotFire());
    }

    private RuleTree parse(String text) {
        var result = parser.parseRule(text);
        if (result instanceof RuleParseResult.Rejected r)
            throw new AssertionError("Rejected: " + r.diagnostics());
        return ((RuleParseResult.Accepted) result).tree();
    }


}
