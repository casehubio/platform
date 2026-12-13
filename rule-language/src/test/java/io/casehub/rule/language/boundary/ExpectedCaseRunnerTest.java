package io.casehub.rule.language.boundary;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.RuleParser;
import io.casehub.rule.language.RuleParseResult;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.evaluation.EvalWorld;
import io.casehub.rule.language.evaluation.FactObject;
import io.casehub.rule.language.evaluation.RuleEvaluator;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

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
        var firingWorld = new EvalWorld(Map.of(new BindingId(0),
                FactObject.builder(INVOICE_T).prop(TOTAL, new BigDecimal("10001")).build()));
        var cases = List.of(new ExpectedCase(firingWorld, true, "fires above threshold"));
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
        var nonFiringWorld = new EvalWorld(Map.of(new BindingId(0),
                FactObject.builder(INVOICE_T).prop(TOTAL, new BigDecimal("5000")).build()));
        // Expect fires, but it won't
        var cases = List.of(new ExpectedCase(nonFiringWorld, true, "expected to fire but won't"));
        assertEquals(1, runner.run(tree, cases).size());
    }

    private RuleTree parse(String text) {
        var r = parser.parseRule(text);
        if (r instanceof RuleParseResult.Rejected x) throw new AssertionError(x.diagnostics().toString());
        return ((RuleParseResult.Accepted) r).tree();
    }
}
