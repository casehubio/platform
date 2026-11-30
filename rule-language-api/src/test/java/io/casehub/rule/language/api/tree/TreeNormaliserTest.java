package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.EnumValueId;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.TypeId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class TreeNormaliserTest {

    static final TypeId INVOICE_TYPE = new TypeId("billing", "Invoice");
    static final TypeId CUSTOMER_TYPE = new TypeId("billing", "Customer");
    static final MemberId TOTAL = new MemberId(INVOICE_TYPE, "total");
    static final MemberId SCORE = new MemberId(CUSTOMER_TYPE, "creditScore");
    static final Thing SUBJECT = new Thing.Bound(new BindingId(0));

    @Test
    void converseComparisonIsFlipped() {
        // $10,000 is over the total → the total is under $10,000 (property on left)
        // Use money (BigDecimal) so rule 5 does not fire after the flip
        var literal = new Value.Literal(new BigDecimal("10000"), "$10,000", "USD");
        var prop = new Value.Prop(SUBJECT, TOTAL);
        var original = new Clause.Compare(literal, Op.LT, prop);
        var normalised = TreeNormaliser.normalise(original);
        assertInstanceOf(Clause.Compare.class, normalised);
        var c = (Clause.Compare) normalised;
        assertInstanceOf(Value.Prop.class, c.left());
        assertEquals(Op.GT, c.op());
        assertSame(literal, c.right());
    }

    @Test
    void propertyOnLeftStaysUnchanged() {
        var prop = new Value.Prop(SUBJECT, TOTAL);
        // Use money so rule 5 does not apply
        var literal = new Value.Literal(new BigDecimal("10000"), "$10,000", "USD");
        var original = new Clause.Compare(prop, Op.GT, literal);
        var normalised = TreeNormaliser.normalise(original);
        assertSame(prop, ((Clause.Compare) normalised).left());
        assertEquals(Op.GT, ((Clause.Compare) normalised).op());
    }

    @Test
    void overNIsAtLeastNPlusOneForWholeNumbers() {
        var prop = new Value.Prop(SUBJECT, SCORE);
        var a = TreeNormaliser.normalise(new Clause.Compare(prop, Op.GT, new Value.Literal(500, "500", null)));
        var b = TreeNormaliser.normalise(new Clause.Compare(prop, Op.GE, new Value.Literal(501, "501", null)));
        assertEquals(a, b);
    }

    @Test
    void overMoneyNotConvertedToAtLeast() {
        var prop = new Value.Prop(SUBJECT, TOTAL);
        var a = TreeNormaliser.normalise(new Clause.Compare(prop, Op.GT,
                new Value.Literal(new BigDecimal("500"), "$500", "USD")));
        var b = TreeNormaliser.normalise(new Clause.Compare(prop, Op.GE,
                new Value.Literal(new BigDecimal("501"), "$501", "USD")));
        assertNotEquals(a, b);
    }

    @Test
    void underNIsAtMostNMinusOneForWholeNumbers() {
        var prop = new Value.Prop(SUBJECT, SCORE);
        var a = TreeNormaliser.normalise(new Clause.Compare(prop, Op.LT, new Value.Literal(500, "500", null)));
        var b = TreeNormaliser.normalise(new Clause.Compare(prop, Op.LE, new Value.Literal(499, "499", null)));
        assertEquals(a, b);
    }

    @Test
    void countZeroEqualsNone() {
        var exists = new Clause.Exists(SUBJECT, null, null, null, Quantity.exactly(0));
        var none = new Clause.Exists(SUBJECT, null, null, null, Quantity.NONE);
        assertEquals(TreeNormaliser.normalise(exists), TreeNormaliser.normalise(none));
    }

    @Test
    void countOneDoesNotBecomeNone() {
        var exists = new Clause.Exists(SUBJECT, null, null, null, Quantity.exactly(1));
        var normalised = TreeNormaliser.normalise(exists);
        assertInstanceOf(Clause.Exists.class, normalised);
        assertEquals(Quantity.exactly(1), ((Clause.Exists) normalised).quantity());
    }

    @Test
    void notClausePreserved() {
        var inner = new Clause.State(SUBJECT, TOTAL, new EnumValueId(TOTAL, "PAID"), false);
        var not = new Clause.Not(inner);
        var normalised = TreeNormaliser.normalise(not);
        assertInstanceOf(Clause.Not.class, normalised);
        assertEquals(inner, ((Clause.Not) normalised).clause());
    }

    @Test
    void betweenPassesThrough() {
        var prop = new Value.Prop(SUBJECT, TOTAL);
        var low = new Value.Literal(100, "100", null);
        var high = new Value.Literal(200, "200", null);
        var b = new Clause.Between(prop, low, high);
        assertSame(b, TreeNormaliser.normalise(b));
    }

    @Test
    void statePassesThrough() {
        var s = new Clause.State(SUBJECT, TOTAL, new EnumValueId(TOTAL, "OVERDUE"), false);
        assertSame(s, TreeNormaliser.normalise(s));
    }

    @Test
    void propVsPropNotFlipped() {
        // Both sides are Prop — left stays left
        var left = new Value.Prop(SUBJECT, TOTAL);
        var right = new Value.Prop(SUBJECT, SCORE);
        var c = new Clause.Compare(left, Op.GT, right);
        var normalised = TreeNormaliser.normalise(c);
        assertSame(left, ((Clause.Compare) normalised).left());
    }
}
