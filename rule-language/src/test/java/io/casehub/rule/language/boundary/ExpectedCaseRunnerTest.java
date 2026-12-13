package io.casehub.rule.language.boundary;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.RuleParseResult;
import io.casehub.rule.language.RuleParser;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.evaluation.RuleEvaluator;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpectedCaseRunnerTest {

    static final TypeId INVOICE_T = new TypeId("billing", "Invoice");
    static final MemberId TOTAL = new MemberId(INVOICE_T, "total");

    static RuleParser parser;
    static ExpectedCaseRunner runner;

    @BeforeAll
    static void setup() {
        var billing = new ReflectionModelProvider().build("billing", Customer.class);
        parser = new RuleParser(billing);
        runner = new ExpectedCaseRunner(new RuleEvaluator());
    }

    @Test
    void matching_case_produces_no_failures() {
        var tree = parse("""
                         Rule: high value
                         When all of the following hold:
                         - the invoice total is over $10,000
                         then:
                         - flag
                         """);
        // Build the typical world using BoundaryExampleGenerator — works regardless of clause form
        var gen = new BoundaryExampleGenerator(
                new io.casehub.rule.language.ReflectionModelProvider().build("billing", Customer.class),
                new io.casehub.rule.language.evaluation.RuleEvaluator());
        var firingWorld = gen.generate(tree).typicalCase().world();
        var cases       = List.of(new ExpectedCase(firingWorld, true, "fires above threshold"));
        assertTrue(runner.run(tree, cases).isEmpty());
    }

    @Test
    void mismatching_case_produces_failure() {
        var tree = parse("""
                         Rule: high value
                         When all of the following hold:
                         - the invoice total is over $10,000
                         then:
                         - flag
                         """);
        var gen = new BoundaryExampleGenerator(
                new io.casehub.rule.language.ReflectionModelProvider().build("billing", Customer.class),
                new io.casehub.rule.language.evaluation.RuleEvaluator());
        var examples = gen.generate(tree);
        assertTrue(!examples.rows().isEmpty(), "Need boundary rows to build non-firing world");
        var nonFiringWorld = examples.rows().get(0).nonFiringWorld();
        var cases          = List.of(new ExpectedCase(nonFiringWorld, true, "expected to fire but won't"));
        assertEquals(1, runner.run(tree, cases).size());
    }

    private RuleTree parse(String text) {
        var r = parser.parseRule(text);
        if (r instanceof RuleParseResult.Rejected x) throw new AssertionError(x.diagnostics().toString());
        return ((RuleParseResult.Accepted) r).tree();
    }
}
