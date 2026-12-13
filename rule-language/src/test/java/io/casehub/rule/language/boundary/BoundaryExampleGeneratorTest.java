package io.casehub.rule.language.boundary;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.RuleParseResult;
import io.casehub.rule.language.RuleParser;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.evaluation.RuleEvaluator;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoundaryExampleGeneratorTest {

    static ModelDescriptor billing;
    static RuleParser parser;
    static BoundaryExampleGenerator generator;

    @BeforeAll
    static void setup() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        parser = new RuleParser(billing);
        generator = new BoundaryExampleGenerator(billing, new RuleEvaluator());
    }

    @Test
    void typical_case_fires_for_simple_comparison() {
        var tree = parse("""
                Rule: high value
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - flag
                """);
        var examples = generator.generate(tree);
        assertEquals("high value", examples.ruleName());
        assertNotNull(examples.typicalCase());
        // The typical case must fire
        var outcome = new RuleEvaluator().evaluate(tree, examples.typicalCase().world());
        assertTrue(outcome.fires());
    }

    @Test
    void boundary_row_generated_for_comparison() {
        var tree = parse("""
                Rule: high value
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - flag
                """);
        var examples = generator.generate(tree);
        assertEquals(1, examples.rows().size());
        var row = examples.rows().get(0);
        // Non-firing cell must not fire, firing cell must fire
        var evaluator = new RuleEvaluator();
        assertTrue(evaluator.evaluate(tree, row.nonFiringWorld()).doesNotFire());
        assertTrue(evaluator.evaluate(tree, row.firingWorld()).fires());
    }

    @Test
    void boundary_row_text_shows_both_sides() {
        var tree = parse("""
                Rule: high value
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - flag
                """);
        var examples = generator.generate(tree);
        var row = examples.rows().get(0);
        assertTrue(row.nonFiringText().contains("does not fire"));
        assertTrue(row.firingText().contains("fires"));
    }

    private RuleTree parse(String text) {
        var r = parser.parseRule(text);
        if (r instanceof RuleParseResult.Rejected x) throw new AssertionError("Rejected: " + x.diagnostics());
        return ((RuleParseResult.Accepted) r).tree();
    }

    @Test
    void diagnostic_print_tree_and_world() {    // Root cause diagnostic — kept as documentation of the fix
        // The failing test typical_case_fires_for_simple_comparison captures the regression
        var tree = parse("""
                         Rule: has overdue invoice
                         When all of the following hold:
                         - the customer has an overdue invoice
                         then:
                         - flag
                         """);
        // The rule navigates customer → invoices → Invoice
        // BindingId(0) is Customer; the invoice is accessed via Nav
        // collectRootBinding must put Customer at BindingId(0), not Invoice
        var examples = generator.generate(tree);
        var world    = examples.typicalCase().world();
        var outcome  = new io.casehub.rule.language.evaluation.RuleEvaluator().evaluate(tree, world);
        assertTrue(outcome.fires(), "Exists clause navigation world should fire");
    }
}
