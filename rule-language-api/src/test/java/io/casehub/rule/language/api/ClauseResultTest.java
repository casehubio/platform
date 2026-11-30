package io.casehub.rule.language.api;

import io.casehub.rule.language.api.tree.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClauseResultTest {

    @Test
    void acceptedCarriesTreeAndText() {
        var tree = new Clause.Compare(
                new Value.Prop(new Thing.Bound(new BindingId(0)), new MemberId(new TypeId("b", "Invoice"), "total")),
                Op.GT, new Value.Literal(10_000, "$10,000", null));
        var r = new ClauseResult.Accepted(tree, "the invoice total is over $10,000");
        assertEquals(tree, r.tree());
        assertEquals("the invoice total is over $10,000", r.canonicalText());
    }

    @Test
    void acceptedRejectsNulls() {
        assertThrows(NullPointerException.class,
                () -> new ClauseResult.Accepted(null, "text"));
        var memberId = new MemberId(new TypeId("b", "T"), "s");
        var tree = new Clause.State(new Thing.Bound(new BindingId(0)), memberId,
                new EnumValueId(memberId, "X"), false);
        assertThrows(NullPointerException.class,
                () -> new ClauseResult.Accepted(tree, null));
    }

    @Test
    void rejectedCarriesDiagnostic() {
        var d = new Diagnostic(Diagnostic.Reason.UNKNOWN_WORD, "foobar", null, null, null);
        var r = new ClauseResult.Rejected(d);
        assertEquals("foobar", r.diagnostic().token());
        assertEquals(Diagnostic.Reason.UNKNOWN_WORD, r.diagnostic().reason());
    }

    @Test
    void rejectedRejectsNull() {
        assertThrows(NullPointerException.class,
                () -> new ClauseResult.Rejected(null));
    }

    @Test
    void ambiguousIsImmutable() {
        var r = new ClauseResult.Ambiguous(List.of(
                new Clause.State(new Thing.Bound(new BindingId(0)), new MemberId(new TypeId("b", "T"), "a"),
                        new EnumValueId(new MemberId(new TypeId("b", "T"), "a"), "X"), false),
                new Clause.State(new Thing.Bound(new BindingId(0)), new MemberId(new TypeId("b", "T"), "b"),
                        new EnumValueId(new MemberId(new TypeId("b", "T"), "b"), "X"), false)),
                List.of("reading 1", "reading 2"));
        assertEquals(2, r.readings().size());
        assertThrows(UnsupportedOperationException.class, () -> r.readings().clear());
        assertThrows(UnsupportedOperationException.class, () -> r.readingTexts().clear());
    }

    @Test
    void ambiguousRejectsNulls() {
        assertThrows(NullPointerException.class,
                () -> new ClauseResult.Ambiguous(null, List.of()));
        assertThrows(NullPointerException.class,
                () -> new ClauseResult.Ambiguous(List.of(), null));
    }

    @Test
    void sealedSwitchExhaustive() {
        ClauseResult r = new ClauseResult.Rejected(
                new Diagnostic(Diagnostic.Reason.NO_SHAPE_MATCHED, "x", null, null, null));
        String msg = switch (r) {
            case ClauseResult.Accepted a -> "ok: " + a.canonicalText();
            case ClauseResult.Rejected x -> "rejected: " + x.diagnostic().reason();
            case ClauseResult.Ambiguous m -> "ambiguous: " + m.readings().size();
        };
        assertEquals("rejected: NO_SHAPE_MATCHED", msg);
    }

    @Test
    void diagnosticReasonCoversAll() {
        assertEquals(6, Diagnostic.Reason.values().length);
    }
}
