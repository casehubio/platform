package io.casehub.rule.language.boundary;

import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.evaluation.EvalWorld;
import io.casehub.rule.language.evaluation.FactObject;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RebuildAlongPathTest {


    static final TypeId     CUSTOMER_T = new TypeId("test", "Customer");
    static final TypeId     INVOICE_T  = new TypeId("test", "Invoice");
    static final TypeId     PAYMENT_T  = new TypeId("test", "Payment");
    static final RelationId INVOICES   = new RelationId(CUSTOMER_T, "invoices");
    static final RelationId PAYMENTS   = new RelationId(INVOICE_T, "payments");
    static final MemberId   AMOUNT     = new MemberId(PAYMENT_T, "amount");
    static final MemberId   TOTAL      = new MemberId(INVOICE_T, "total");

    @Test
    void single_level_nav_updates_property_on_related_object() {
        var invoice  = FactObject.builder(INVOICE_T).prop(TOTAL, new BigDecimal("100")).build();
        var customer = FactObject.builder(CUSTOMER_T).relation(INVOICES, invoice).build();
        var world    = new EvalWorld(Map.of(new BindingId(0), customer));

        var gen = stubGenerator();
        var updated = gen.rebuildAlongPath(world, new BindingId(0),
                                           List.of(INVOICES), TOTAL, new BigDecimal("200"));

        var updatedInvoice = updated.get(new BindingId(0)).relations().get(INVOICES).get(0);
        assertEquals(new BigDecimal("200"), updatedInvoice.props().get(TOTAL));
        // Original world unchanged
        assertEquals(new BigDecimal("100"), customer.relations().get(INVOICES).get(0).props().get(TOTAL));
    }

    @Test
    void two_level_nav_updates_property_on_deeply_nested_object() {
        var payment  = FactObject.builder(PAYMENT_T).prop(AMOUNT, new BigDecimal("50")).build();
        var invoice  = FactObject.builder(INVOICE_T).relation(PAYMENTS, payment).build();
        var customer = FactObject.builder(CUSTOMER_T).relation(INVOICES, invoice).build();
        var world    = new EvalWorld(Map.of(new BindingId(0), customer));

        var gen = stubGenerator();
        var updated = gen.rebuildAlongPath(world, new BindingId(0),
                                           List.of(INVOICES, PAYMENTS), AMOUNT, new BigDecimal("99"));

        var updatedInvoice = updated.get(new BindingId(0)).relations().get(INVOICES).get(0);
        var updatedPayment = updatedInvoice.relations().get(PAYMENTS).get(0);
        assertEquals(new BigDecimal("99"), updatedPayment.props().get(AMOUNT));
        // Original untouched
        assertEquals(new BigDecimal("50"), payment.props().get(AMOUNT));
    }

    @Test
    void empty_relation_returns_fact_unchanged() {
        var customer = FactObject.builder(CUSTOMER_T).build();
        var world    = new EvalWorld(Map.of(new BindingId(0), customer));

        var gen = stubGenerator();
        var updated = gen.rebuildAlongPath(world, new BindingId(0),
                                           List.of(INVOICES), TOTAL, new BigDecimal("999"));

        assertTrue(updated.get(new BindingId(0)).relations().isEmpty());
    }

    private static BoundaryExampleGenerator stubGenerator() {
        return new BoundaryExampleGenerator(null, null);
    }
}
