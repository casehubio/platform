package io.casehub.rule.language.boundary;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.RuleParser;
import io.casehub.rule.language.RuleParseResult;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.ConditionItem;
import io.casehub.rule.language.api.tree.Op;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MutantGeneratorTest {

    static RuleParser parser;
    static MutantGenerator generator;

    @BeforeAll
    static void setup() {
        var billing = new ReflectionModelProvider().build("billing", Customer.class);
        parser = new RuleParser(billing);
        generator = new MutantGenerator();
    }

    @Test
    void thresholdShiftUp_generates_mutant_with_higher_literal() {
        var tree = parse("""
                Rule: high value
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - flag
                """);
        var mutants = generator.generate(tree);
        assertFalse(mutants.isEmpty());
        var shifted = mutants.stream()
                .filter(m -> m.label().contains("threshold-shift-up"))
                .findFirst();
        assertTrue(shifted.isPresent(), "Expected threshold-shift-up mutant");
    }

    @Test
    void operatorBoundary_generates_GE_from_GT() {
        var tree = parse("""
                Rule: high value
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - flag
                """);
        var mutants = generator.generate(tree);
        var opMutant = mutants.stream()
                .filter(m -> m.label().contains("operator-boundary") && m.label().contains("GE"))
                .findFirst();
        assertTrue(opMutant.isPresent(), "Expected operator-boundary GE mutant");
        var condition = firstLine(opMutant.get().mutatedTree());
        assertInstanceOf(Clause.Compare.class, condition);
        assertEquals(Op.GE, ((Clause.Compare) condition).op());
    }

    @Test
    void dropCondition_generates_one_mutant_per_condition() {
        var tree = parse("""
                Rule: two conditions
                When all of the following hold:
                - the invoice total is over $10,000
                - the invoice is overdue
                then:
                - flag
                """);
        var mutants = generator.generate(tree);
        var drops = mutants.stream().filter(m -> m.label().startsWith("drop-condition")).toList();
        assertEquals(2, drops.size());
    }

    private RuleTree parse(String text) {
        var r = parser.parseRule(text);
        if (r instanceof RuleParseResult.Rejected x) throw new AssertionError("Rejected: " + x.diagnostics());
        return ((RuleParseResult.Accepted) r).tree();
    }

    private Clause firstLine(RuleTree tree) {
        for (var item : tree.conditions().items()) {
            if (item instanceof ConditionItem.Line l) return l.clause();
        }
        throw new AssertionError("No line in tree");
    }
}
