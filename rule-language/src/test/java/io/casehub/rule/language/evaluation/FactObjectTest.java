package io.casehub.rule.language.evaluation;

import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FactObjectTest {
    static final TypeId INVOICE = new TypeId("test", "Invoice");
    static final TypeId CUSTOMER = new TypeId("test", "Customer");
    static final MemberId TOTAL = new MemberId(INVOICE, "total");
    static final RelationId INVOICES = new RelationId(CUSTOMER, "invoices");
    static final BindingId B0 = new BindingId(0);

    @Test
    void builder_setsProperties() {
        var fact = FactObject.builder(INVOICE)
                .prop(TOTAL, new BigDecimal("10001"))
                .build();
        assertEquals(INVOICE, fact.type());
        assertEquals(new BigDecimal("10001"), fact.props().get(TOTAL));
    }

    @Test
    void builder_setsRelations() {
        var invoice = FactObject.builder(INVOICE).prop(TOTAL, new BigDecimal("5000")).build();
        var customer = FactObject.builder(CUSTOMER)
                .relation(INVOICES, invoice)
                .build();
        assertEquals(List.of(invoice), customer.relations().get(INVOICES));
    }

    @Test
    void evalWorld_resolvesByBindingId() {
        var fact = FactObject.builder(INVOICE).build();
        var world = new EvalWorld(Map.of(B0, fact));
        assertSame(fact, world.resolve(B0));
    }

    @Test
    void evalOutcome_fires_returnsTrueForFires() {
        assertTrue(EvalOutcome.Fires.INSTANCE.fires());
        assertFalse(EvalOutcome.DoesNotFire.INSTANCE.fires());
        assertFalse(new EvalOutcome.Unsupported("x").fires());
    }
}
