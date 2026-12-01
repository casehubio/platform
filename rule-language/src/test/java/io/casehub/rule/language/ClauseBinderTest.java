package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.tree.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ClauseBinderTest {

    static ModelDescriptor billing;
    static TypeDescriptor customerType;
    static TypeDescriptor invoiceType;
    static RelationId customerToInvoice;
    static PropertyDescriptor totalProp;

    @BeforeAll
    static void buildModel() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        customerType = billing.type("Customer");
        invoiceType = billing.type("Invoice");
        for (var rel : billing.relationsOf("Customer")) {
            if (rel.targetType().equals("Invoice")) {
                customerToInvoice = new RelationId(rel.memberId().owner(), rel.memberId().name());
                break;
            }
        }
        for (var pd : billing.propertiesOf("Invoice")) {
            if (pd.javaName().equals("total")) {
                totalProp = pd;
                break;
            }
        }
    }

    @Nested
    class AggregateBinding {

        @Test
        void countGtProducesAggregateCompare() {
            var slots = new LinkedHashMap<String, ResolvedPhrase>();
            slots.put("count-things", new ResolvedPhrase.ThingIntro(invoiceType, "overdue", customerToInvoice));
            slots.put("owner", new ResolvedPhrase.ThingRef(customerType, new Thing.Bound(new BindingId(0))));
            slots.put("value", new ResolvedPhrase.LiteralValue(new Value.Literal(BigDecimal.valueOf(5), "5", null)));

            var results = ClauseBinder.bind("COUNT_GT", slots, billing);
            assertEquals(1, results.size());
            assertInstanceOf(Clause.Compare.class, results.get(0));
            var compare = (Clause.Compare) results.get(0);
            assertInstanceOf(Value.Aggregate.class, compare.left());
            var agg = (Value.Aggregate) compare.left();
            assertEquals(AggregateKind.COUNT, agg.kind());
            assertEquals(Op.GT, compare.op());
            assertNotNull(agg.filter());
            assertNull(agg.property());
        }

        @Test
        void highestGtProducesAggregateCompareWithProperty() {
            var nav = new Thing.Nav(new Thing.Bound(new BindingId(0)), customerToInvoice);
            var slots = new LinkedHashMap<String, ResolvedPhrase>();
            slots.put("property", new ResolvedPhrase.PropAccess(nav, totalProp));
            slots.put("owner", new ResolvedPhrase.ThingRef(customerType, new Thing.Bound(new BindingId(0))));
            slots.put("value", new ResolvedPhrase.LiteralValue(new Value.Literal(BigDecimal.valueOf(10000), "$10,000", null)));

            var results = ClauseBinder.bind("HIGHEST_GT", slots, billing);
            assertEquals(1, results.size());
            assertInstanceOf(Clause.Compare.class, results.get(0));
            var compare = (Clause.Compare) results.get(0);
            assertInstanceOf(Value.Aggregate.class, compare.left());
            var agg = (Value.Aggregate) compare.left();
            assertEquals(AggregateKind.HIGHEST, agg.kind());
            assertEquals(Op.GT, compare.op());
            assertNotNull(agg.property());
            assertEquals(customerToInvoice, agg.relation());
        }
    }
}
