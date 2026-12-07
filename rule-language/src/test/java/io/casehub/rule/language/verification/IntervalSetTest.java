package io.casehub.rule.language.verification;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntervalSetTest {

    // ── Interval ────────────────────────────────────────────────

    @Test
    void pointIntervalNotEmpty() {
        assertFalse(Interval.point(BigDecimal.valueOf(5)).isEmpty());
    }

    @Test
    void invertedBoundsIsEmpty() {
        var i = new Interval(BigDecimal.valueOf(10), false, BigDecimal.valueOf(5), false);
        assertTrue(i.isEmpty());
    }

    @Test
    void openBoundsAtSamePointIsEmpty() {
        var i = new Interval(BigDecimal.valueOf(5), true, BigDecimal.valueOf(5), true);
        assertTrue(i.isEmpty());
    }

    @Test
    void halfOpenAtSamePointIsEmpty() {
        var i = new Interval(BigDecimal.valueOf(5), true, BigDecimal.valueOf(5), false);
        assertTrue(i.isEmpty());
    }

    @Test
    void closedAtSamePointIsNotEmpty() {
        assertFalse(Interval.point(BigDecimal.valueOf(5)).isEmpty());
    }

    @Test
    void unboundedNotEmpty() {
        assertFalse(Interval.unbounded().isEmpty());
    }

    @Test
    void intersectDisjointIsEmpty() {
        var a = Interval.atLeast(BigDecimal.valueOf(100), true);
        var b = Interval.atMost(BigDecimal.valueOf(50), false);
        assertTrue(a.intersect(b).isEmpty());
    }

    @Test
    void intersectOverlapping() {
        var a = Interval.atLeast(BigDecimal.valueOf(30), true);
        var b = Interval.atMost(BigDecimal.valueOf(100), false);
        var result = a.intersect(b);
        assertTrue(result.isPresent());
        assertFalse(result.get().isEmpty());
    }

    @Test
    void containsNarrowerInterval() {
        var wider = Interval.atLeast(BigDecimal.valueOf(30), true);
        var narrower = Interval.atLeast(BigDecimal.valueOf(50), true);
        assertTrue(wider.contains(narrower));
        assertFalse(narrower.contains(wider));
    }

    // ── IntervalSet ─────────────────────────────────────────────

    @Test
    void intersectSetsContradiction() {
        var a = IntervalSet.of(Interval.atLeast(BigDecimal.valueOf(100), true));
        var b = IntervalSet.of(Interval.atMost(BigDecimal.valueOf(50), false));
        assertTrue(a.intersect(b).isEmpty());
    }

    @Test
    void intersectSetsNarrows() {
        var a = IntervalSet.of(Interval.atLeast(BigDecimal.valueOf(30), true));
        var b = IntervalSet.of(Interval.atMost(BigDecimal.valueOf(100), false));
        var result = a.intersect(b);
        assertFalse(result.isEmpty());
    }

    @Test
    void unionProducesDisjointIntervals() {
        var a = IntervalSet.of(Interval.atMost(BigDecimal.valueOf(3), true));
        var b = IntervalSet.of(Interval.atLeast(BigDecimal.valueOf(7), true));
        var result = a.union(b);
        assertFalse(result.isEmpty());
        assertFalse(result.isUnbounded());
        assertEquals(2, result.intervals().size());
    }

    @Test
    void unionMergesOverlapping() {
        var a = IntervalSet.of(Interval.atMost(BigDecimal.valueOf(10), false));
        var b = IntervalSet.of(Interval.atLeast(BigDecimal.valueOf(5), false));
        var result = a.union(b);
        assertTrue(result.isUnbounded());
    }

    @Test
    void unionMergesAdjacentOpenClosedBoundary() {
        var a      = IntervalSet.of(Interval.atMost(BigDecimal.valueOf(50), true));
        var b      = IntervalSet.of(Interval.atLeast(BigDecimal.valueOf(50), false));
        var result = a.union(b);
        assertTrue(result.isUnbounded(), "(-inf, 50) ∪ [50, inf) should merge to (-inf, inf)");
    }


    @Test
    void complementOfBetweenProducesTwoIntervals() {
        var between = IntervalSet.of(Interval.closed(BigDecimal.valueOf(3), BigDecimal.valueOf(7)));
        var comp = between.complement();
        assertFalse(comp.isEmpty());
        assertEquals(2, comp.intervals().size());
    }

    @Test
    void complementOfUnboundedIsEmpty() {
        assertTrue(IntervalSet.unbounded().complement().isEmpty());
    }

    @Test
    void complementOfEmptyIsUnbounded() {
        assertTrue(IntervalSet.empty().complement().isUnbounded());
    }

    @Test
    void containsDetectsSubset() {
        var wider = IntervalSet.of(Interval.atLeast(BigDecimal.valueOf(30), true));
        var narrower = IntervalSet.of(Interval.atLeast(BigDecimal.valueOf(50), true));
        assertTrue(wider.contains(narrower));
        assertFalse(narrower.contains(wider));
    }

    @Test
    void emptyContainedByAnything() {
        assertTrue(IntervalSet.of(Interval.point(BigDecimal.ZERO)).contains(IntervalSet.empty()));
    }
}
