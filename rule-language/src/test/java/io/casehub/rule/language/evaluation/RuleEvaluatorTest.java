package io.casehub.rule.language.evaluation;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.RuleParser;
import io.casehub.rule.language.RuleParseResult;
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

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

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
        var invoiceId = new BindingId(0);
        var invoice = FactObject.builder(INVOICE_T)
                .prop(TOTAL, new BigDecimal("10001"))
                .build();
        var world = new EvalWorld(Map.of(invoiceId, invoice));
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
        var invoiceId = new BindingId(0);
        var invoice = FactObject.builder(INVOICE_T)
                .prop(TOTAL, new BigDecimal("10000"))
                .build();
        var world = new EvalWorld(Map.of(invoiceId, invoice));
        assertTrue(evaluator.evaluate(tree, world).doesNotFire());
    }

    @Test
    void all_of_requires_all_conditions() {
        var tree = parse("""
                Rule: overdue high value
                When all of the following hold:
                - the invoice total is over $10,000
                - the invoice is overdue
                then:
                - flag
                """);
        var invoiceId = new BindingId(0);
        // total satisfied, but status is not overdue
        var invoice = FactObject.builder(INVOICE_T)
                .prop(TOTAL, new BigDecimal("10001"))
                .prop(STATUS, new EnumValueId(STATUS, "PENDING"))
                .build();
        var world = new EvalWorld(Map.of(invoiceId, invoice));
        assertTrue(evaluator.evaluate(tree, world).doesNotFire());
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
