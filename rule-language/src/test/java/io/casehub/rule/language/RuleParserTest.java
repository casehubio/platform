package io.casehub.rule.language;

import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.tree.ConditionGroup;
import io.casehub.rule.language.api.tree.ConditionItem;
import io.casehub.rule.language.api.tree.Introduction;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.fail;

class RuleParserTest {

    static RuleParser parser;

    @BeforeAll
    static void setup() {
        var descriptor = new ReflectionModelProvider().build("billing", Customer.class);
        parser = new RuleParser(descriptor);
    }

    @Test
    void simple_rule_accepted() {
        var result = parser.parseRule("""
                Rule: overdue check
                When all of the following hold:
                - the invoice is overdue
                then:
                - flag the invoice
                """);
        if (result instanceof RuleParseResult.Rejected r) fail("Rejected: " + r.diagnostics());
        var tree = ((RuleParseResult.Accepted) result).tree();
        assertEquals("overdue check", tree.name());
    }

    @Test
    void comparison_rule_accepted() {
        var result = parser.parseRule("""
                Rule: high value invoice
                When all of the following hold:
                - the invoice total is over $10,000
                then:
                - escalate
                """);
        assertInstanceOf(RuleParseResult.Accepted.class, result);
        var tree = ((RuleParseResult.Accepted) result).tree();
        assertEquals("high value invoice", tree.name());
        assertFalse(tree.conditions().items().isEmpty());
    }

    @Test
    void possession_clause_works_standalone() {
        var descriptor = new ReflectionModelProvider().build("billing", Customer.class);
        var checker = ClauseChecker.forModel(descriptor);
        var result = checker.check("the customer has an overdue invoice",
                descriptor.type("Customer"));
        assertInstanceOf(ClauseResult.Accepted.class, result,
                "Direct check should accept: " + result);
    }

    @Test
    void possession_rule_accepted() {
        var result = parser.parseRule("""
                Rule: customer with overdue
                When all of the following hold:
                - the customer has an overdue invoice
                then:
                - notify
                """);
        if (result instanceof RuleParseResult.Rejected r) fail("Rejected: " + r.diagnostics());
        var tree = ((RuleParseResult.Accepted) result).tree();
        assertFalse(tree.conditions().items().isEmpty());
    }

    @Test
    void any_of_group_accepted() {
        var result = parser.parseRule("""
                Rule: multi condition
                When all of the following hold:
                - the invoice total is over $10,000
                - any of:
                  - the invoice is overdue
                  - the invoice is pending
                then:
                - escalate
                """);
        assertInstanceOf(RuleParseResult.Accepted.class, result);
        var tree = ((RuleParseResult.Accepted) result).tree();
        assertEquals(2, tree.conditions().items().size());
    }

    @Test
    void malformed_rule_rejected() {
        var result = parser.parseRule("""
                Rule: bad rule
                When all of the following hold:
                - xyzzy frobnicator blarg
                then:
                - do something
                """);
        assertInstanceOf(RuleParseResult.Rejected.class, result);
    }

    @Test
    void missing_then_rejected() {
        var result = parser.parseRule("""
                Rule: no then
                When all of the following hold:
                - the invoice is overdue
                """);
        assertInstanceOf(RuleParseResult.Rejected.class, result);
    }

    static List<Introduction> collectIntroductions(ConditionGroup group) {
        var result = new ArrayList<Introduction>();
        for (var item : group.items()) {
            switch (item) {
                case ConditionItem.Intro intro -> result.add(intro.introduction());
                case ConditionItem.Nested nested -> result.addAll(collectIntroductions(nested.group()));
                case ConditionItem.Line ignored -> {}
                case ConditionItem.Sequence ignored -> {}
            }
        }
        return result;
    }
}
