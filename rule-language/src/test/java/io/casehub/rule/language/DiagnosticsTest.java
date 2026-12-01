package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DiagnosticsTest {

    static ModelDescriptor billing;
    static Lexicon lexicon;
    static ClauseChecker checker;

    @BeforeAll
    static void setup() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        lexicon = LexiconBuilder.build(billing);
        checker = ClauseChecker.forModel(billing);
    }

    @Test
    void nearest_shape_ranked() {
        var shapes = NearestShapeFinder.find("the customer total is big", lexicon);
        assertFalse(shapes.isEmpty());
        assertTrue(shapes.get(0).shapeKey().equals("GT") || shapes.get(0).shapeKey().equals("EQ"),
                "Should rank comparison shapes first: " + shapes);
    }

    @Test
    void nearest_shape_for_has_pattern() {
        var shapes = NearestShapeFinder.find("the customer has an overdue something", lexicon);
        assertFalse(shapes.isEmpty());
        assertTrue(shapes.stream().anyMatch(s -> s.shapeKey().equals("HAS")),
                "Should find HAS shape: " + shapes);
    }

    @Test
    void example_lines_for_shape() {
        var examples = NearestShapeFinder.examplesWithTypes("GT", billing, lexicon);
        assertFalse(examples.isEmpty());
        for (var example : examples) {
            var result = checker.check(example.line(), example.rootType());
            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "Example should be accepted: '" + example.line() + "' with root " +
                            example.rootType().name() + " → " + result);
        }
    }

    @Test
    void conservation_detects_dropped_not() {
        var violations = ConservationCheck.check(
                "not: the invoice is overdue",
                "the invoice is overdue");
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.contains("not")),
                "Should detect dropped negation: " + violations);
    }

    @Test
    void conservation_passes_when_preserved() {
        var violations = ConservationCheck.check(
                "the invoice is overdue",
                "the invoice is overdue");
        assertTrue(violations.isEmpty());
    }

    @Test
    void conservation_detects_changed_operator() {
        var violations = ConservationCheck.check(
                "the invoice total is over $10,000",
                "the invoice total is under $10,000");
        assertFalse(violations.isEmpty());
    }

    @Test
    void conservation_detects_dropped_word() {
        var violations = ConservationCheck.check(
                "the customer has no overdue invoices",
                "the customer has overdue invoices");
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.contains("no")),
                "Should detect dropped 'no': " + violations);
    }
}
