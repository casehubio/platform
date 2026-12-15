package io.casehub.rule.language.boundary;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.RuleParser;
import io.casehub.rule.language.RuleParseResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.evaluation.RuleEvaluator;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RuleLintTest {

    static ModelDescriptor billing;
    static RuleParser parser;
    static RuleEvaluator evaluator;
    static BoundaryExampleGenerator generator;

    @BeforeAll
    static void setup() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        parser = new RuleParser(billing);
        evaluator = new RuleEvaluator();
        generator = new BoundaryExampleGenerator(billing, evaluator);
    }

    @Test
    void clean_rule_has_no_lints() {
        var tree = parse("""
                Rule: high value
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - flag
                """);
        var examples = generator.generate(tree);
        var lints = RuleLints.check(tree, examples, evaluator);
        assertTrue(lints.isEmpty());
    }

    @Test
    void single_condition_rule_has_no_redundant_condition_lint() {
        var tree = parse("""
                Rule: high value
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - flag
                """);
        var examples = generator.generate(tree);
        var lints = RuleLints.check(tree, examples, evaluator);
        assertTrue(lints.stream().noneMatch(l -> l.kind() == LintKind.REDUNDANT_CONDITION));
    }

    private RuleTree parse(String text) {
        var r = parser.parseRule(text);
        if (r instanceof RuleParseResult.Rejected x) throw new AssertionError(x.diagnostics().toString());
        return ((RuleParseResult.Accepted) r).tree();
    }
}
