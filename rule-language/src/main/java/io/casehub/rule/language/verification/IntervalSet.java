package io.casehub.rule.language.verification;

import java.util.ArrayList;
import java.util.List;

public record IntervalSet(List<Interval> intervals) {

    public IntervalSet { intervals = List.copyOf(intervals); }

    public static IntervalSet of(Interval interval) {
        return interval.isEmpty() ? empty() : new IntervalSet(List.of(interval));
    }

    public static IntervalSet empty() {
        return new IntervalSet(List.of());
    }

    public static IntervalSet unbounded() {
        return of(Interval.unbounded());
    }

    public boolean isEmpty() { return intervals.isEmpty(); }

    public boolean isUnbounded() {
        return intervals.size() == 1
               && intervals.getFirst().lower() == null
               && intervals.getFirst().upper() == null;
    }

    public IntervalSet intersect(IntervalSet other) {
        List<Interval> result = new ArrayList<>();
        for (Interval a : this.intervals) {
            for (Interval b : other.intervals) {
                a.intersect(b).ifPresent(result::add);
            }
        }
        return new IntervalSet(result);
    }

    public IntervalSet union(IntervalSet other) {
        List<Interval> all = new ArrayList<>(this.intervals);
        all.addAll(other.intervals);
        return new IntervalSet(mergeOverlapping(all));
    }

    public IntervalSet complement() {
        if (intervals.isEmpty()) return unbounded();
        List<Interval> sorted = new ArrayList<>(intervals);
        sorted.sort((a, b) -> Interval.compareLower(a.lower(), a.lowerOpen(), b.lower(), b.lowerOpen()));
        List<Interval> result = new ArrayList<>();
        Comparable<?> cursor = null;
        boolean cursorOpen = true;
        for (Interval iv : sorted) {
            if (iv.lower() != null) {
                var gap = new Interval(cursor, cursorOpen, iv.lower(), !iv.lowerOpen());
                if (!gap.isEmpty()) result.add(gap);
            }
            cursor = iv.upper();
            cursorOpen = iv.upper() == null ? true : !iv.upperOpen();
        }
        if (cursor != null) {
            result.add(new Interval(cursor, cursorOpen, null, true));
        }
        return new IntervalSet(result);
    }

    public boolean contains(IntervalSet other) {
        for (Interval o : other.intervals) {
            boolean covered = false;
            for (Interval t : this.intervals) {
                if (t.contains(o)) { covered = true; break; }
            }
            if (!covered) return false;
        }
        return true;
    }

    private static List<Interval> mergeOverlapping(List<Interval> raw) {
        if (raw.isEmpty()) return List.of();
        List<Interval> sorted = new ArrayList<>(raw);
        sorted.sort((a, b) -> Interval.compareLower(a.lower(), a.lowerOpen(), b.lower(), b.lowerOpen()));
        List<Interval> merged = new ArrayList<>();
        Interval current = sorted.getFirst();
        for (int i = 1; i < sorted.size(); i++) {
            Interval next = sorted.get(i);
            if (canMerge(current, next)) {
                current = merge(current, next);
            } else {
                merged.add(current);
                current = next;
            }
        }
        merged.add(current);
        return merged;
    }

    private static boolean canMerge(Interval a, Interval b) {
        if (a.upper() == null) return true;
        if (b.lower() == null) return true;
        int cmp = Interval.compareBounds(a.upper(), b.lower());
        if (cmp > 0) return true;
        if (cmp == 0) return !a.upperOpen() || !b.lowerOpen();
        return false;
    }

    private static Interval merge(Interval a, Interval b) {
        int lCmp = Interval.compareLower(a.lower(), a.lowerOpen(), b.lower(), b.lowerOpen());
        Comparable<?> lower = lCmp <= 0 ? a.lower() : b.lower();
        boolean lOpen = lCmp <= 0 ? a.lowerOpen() : b.lowerOpen();
        int uCmp = Interval.compareUpper(a.upper(), a.upperOpen(), b.upper(), b.upperOpen());
        Comparable<?> upper = uCmp >= 0 ? a.upper() : b.upper();
        boolean uOpen = uCmp >= 0 ? a.upperOpen() : b.upperOpen();
        return new Interval(lower, lOpen, upper, uOpen);
    }
}
