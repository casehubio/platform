package io.casehub.rule.language.api;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IdentityTypesTest {

    @Test void typeId_equality() {
        var a = new TypeId("billing", "Customer");
        var b = new TypeId("billing", "Customer");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test void typeId_rejects_null_namespace() {
        assertThrows(NullPointerException.class, () -> new TypeId(null, "X"));
    }

    @Test void typeId_rejects_null_name() {
        assertThrows(NullPointerException.class, () -> new TypeId("ns", null));
    }

    @Test void memberId_scoped_by_type() {
        var invoiceStatus = new MemberId(new TypeId("billing", "Invoice"), "status");
        var orderStatus   = new MemberId(new TypeId("billing", "Order"), "status");
        assertNotEquals(invoiceStatus, orderStatus);
    }

    @Test void enumValueId_scoped_by_member() {
        var member = new MemberId(new TypeId("billing", "Invoice"), "status");
        var overdue = new EnumValueId(member, "OVERDUE");
        var paid    = new EnumValueId(member, "PAID");
        assertNotEquals(overdue, paid);
        assertEquals(overdue, new EnumValueId(member, "OVERDUE"));
    }

    @Test void relationId_equality() {
        var rel = new RelationId(new TypeId("billing", "Customer"), "invoices");
        assertEquals(rel, new RelationId(new TypeId("billing", "Customer"), "invoices"));
    }
}
