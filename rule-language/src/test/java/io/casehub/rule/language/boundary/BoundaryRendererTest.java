package io.casehub.rule.language.boundary;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.RuleParser;
import io.casehub.rule.language.RuleParseResult;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.evaluation.RuleEvaluator;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoundaryRendererTest {

    static RuleParser parser;
    static BoundaryExampleGenerator generator;

    @BeforeAll
    static void setup() {
        var billing = new ReflectionModelProvider().build("billing", Customer.class);
        parser = new RuleParser(billing);
        generator = new BoundaryExampleGenerator(billing, new RuleEvaluator());
    }

    @Test
    void render_includes_typical_case_header() {
        var tree = parse("""
                Rule: high value
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - flag
                """);
        var examples = generator.generate(tree);
        var text = new BoundaryRenderer().render(examples);
        assertTrue(text.contains("TYPICAL CASE"));
        assertTrue(text.contains("fires"));
    }

    @Test
    void render_includes_boundary_row_with_both_sides() {
        var tree = parse("""
                Rule: high value
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - flag
                """);
        var examples = generator.generate(tree);
        var text = new BoundaryRenderer().render(examples);
        assertTrue(text.contains("does not fire"));
        assertTrue(text.contains("fires"));
    }

    private RuleTree parse(String text) {
        var r = parser.parseRule(text);
        if (r instanceof RuleParseResult.Rejected x) throw new AssertionError(x.diagnostics().toString());
        return ((RuleParseResult.Accepted) r).tree();
    }
}
