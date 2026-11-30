package io.casehub.rule.language.api;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;


class ModelDescriptorTest {

    @Test
    void valueKindCoversAllTypes() {
        assertEquals(10, ValueKind.values().length);
        assertNotNull(ValueKind.NUMBER);
        assertNotNull(ValueKind.MONEY);
        assertNotNull(ValueKind.DATE);
        assertNotNull(ValueKind.TIME);
        assertNotNull(ValueKind.TEXT);
        assertNotNull(ValueKind.BOOLEAN);
        assertNotNull(ValueKind.ENUM);
        assertNotNull(ValueKind.ENTITY);
        assertNotNull(ValueKind.LIST);
        assertNotNull(ValueKind.DURATION);
    }

    @Test
    void memberIdEquality() {
        var type = new TypeId("billing", "Invoice");
        var a = new MemberId(type, "total");
        var b = new MemberId(type, "total");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, new MemberId(type, "amount"));
    }

    @Test
    void memberIdRejectsNull() {
        var type = new TypeId("billing", "Invoice");
        assertThrows(NullPointerException.class, () -> new MemberId(null, "total"));
        assertThrows(NullPointerException.class, () -> new MemberId(type, null));
    }

    @Test
    void typeDescriptorBasics() {
        var invoiceType = new TypeDescriptor(
                "Invoice", "invoice", "invoices", false,
                List.of(), null, null);
        assertEquals("Invoice", invoiceType.name());
        assertEquals("invoice", invoiceType.word());
        assertEquals("invoices", invoiceType.pluralWord());
        assertFalse(invoiceType.isEvent());
    }

    @Test
    void typeDescriptorEvent() {
        var loginFailure = new TypeDescriptor(
                "LoginFailure", "login failure", "login failures", true,
                List.of("a login fails"), "java.lang.Object", "loginFailure");
        assertTrue(loginFailure.isEvent());
        assertEquals(List.of("a login fails"), loginFailure.eventClauses());
    }

    @Test
    void propertyDescriptor() {
        var totalId = new MemberId(new TypeId("billing", "Invoice"), "total");
        var pd = new PropertyDescriptor(
                totalId, List.of("total"), ValueKind.MONEY,
                null, "USD", true, "total", "java.math.BigDecimal",
                List.of());
        assertEquals(totalId, pd.memberId());
        assertEquals(List.of("total"), pd.words());
        assertEquals(ValueKind.MONEY, pd.valueKind());
        assertTrue(pd.nullable());
        assertEquals("USD", pd.currency());
    }

    @Test
    void enumValueDescriptor() {
        var ev = new EnumValueDescriptor("overdue", List.of("late"), "OVERDUE");
        assertEquals("overdue", ev.word());
        assertEquals(List.of("late"), ev.aliases());
        assertEquals("OVERDUE", ev.javaConstant());
    }

    @Test
    void relationDescriptor() {
        var relId = new MemberId(new TypeId("billing", "Customer"), "invoices");
        var rd = new RelationDescriptor(
                relId, "Customer", "Invoice",
                RelationDescriptor.Direction.FORWARD, "invoices");
        assertEquals("Customer", rd.sourceType());
        assertEquals("Invoice", rd.targetType());
        assertEquals(RelationDescriptor.Direction.FORWARD, rd.direction());
    }

    @Test
    void simpleModelDescriptor() {
        var invoiceType = new TypeDescriptor(
                "Invoice", "invoice", "invoices", false,
                List.of(), null, null);
        var customerType = new TypeDescriptor(
                "Customer", "customer", "customers", false,
                List.of(), null, null);

        var totalId = new MemberId(new TypeId("billing", "Invoice"), "total");
        var totalProp = new PropertyDescriptor(
                totalId, List.of("total"), ValueKind.MONEY,
                null, "USD", true, "total", "java.math.BigDecimal",
                List.of());

        var relId = new MemberId(new TypeId("billing", "Customer"), "invoices");
        var rel = new RelationDescriptor(
                relId, "Customer", "Invoice",
                RelationDescriptor.Direction.FORWARD, "invoices");

        var descriptor = new SimpleModelDescriptor(
                "billing",
                Map.of("Invoice", invoiceType, "Customer", customerType),
                Map.of("Invoice", List.of(totalProp)),
                Map.of("Customer", List.of(rel)));

        assertEquals("billing", descriptor.name());
        assertEquals(invoiceType, descriptor.type("Invoice"));
        assertEquals(invoiceType, descriptor.typeByWord("invoice"));
        assertNull(descriptor.type("NonExistent"));
        assertEquals(List.of(totalProp), descriptor.propertiesOf("Invoice"));
        assertEquals(List.of(rel), descriptor.relationsOf("Customer"));
        assertEquals(2, descriptor.allTypes().size());
    }
}
