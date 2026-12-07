package io.casehub.rule.language.verification;

import java.util.Optional;

public record Interval(Comparable<?> lower, boolean lowerOpen,
                        Comparable<?> upper, boolean upperOpen) {

    public boolean isEmpty() {
        if (lower == null || upper == null) return false;
        @SuppressWarnings("unchecked")
        int cmp = ((Comparable<Object>) lower).compareTo(upper);
        if (cmp > 0) return true;
        if (cmp == 0) return lowerOpen || upperOpen;
        return false;
    }

    public Optional<Interval> intersect(Interval other) {
        Comparable<?> newLower; boolean newLowerOpen;
        Comparable<?> newUpper; boolean newUpperOpen;

        if (compareLower(this.lower, this.lowerOpen, other.lower, other.lowerOpen) >= 0) {
            newLower = this.lower; newLowerOpen = this.lowerOpen;
        } else {
            newLower = other.lower; newLowerOpen = other.lowerOpen;
        }

        if (compareUpper(this.upper, this.upperOpen, other.upper, other.upperOpen) <= 0) {
            newUpper = this.upper; newUpperOpen = this.upperOpen;
        } else {
            newUpper = other.upper; newUpperOpen = other.upperOpen;
        }

        var result = new Interval(newLower, newLowerOpen, newUpper, newUpperOpen);
        return result.isEmpty() ? Optional.empty() : Optional.of(result);
    }

    public boolean contains(Interval other) {
        return compareLower(this.lower, this.lowerOpen, other.lower, other.lowerOpen) <= 0
               && compareUpper(this.upper, this.upperOpen, other.upper, other.upperOpen) >= 0;
    }

    public static Interval unbounded() {
        return new Interval(null, true, null, true);
    }

    public static Interval atLeast(Comparable<?> value, boolean open) {
        return new Interval(value, open, null, true);
    }

    public static Interval atMost(Comparable<?> value, boolean open) {
        return new Interval(null, true, value, open);
    }

    public static Interval point(Comparable<?> value) {
        return new Interval(value, false, value, false);
    }

    public static Interval closed(Comparable<?> low, Comparable<?> high) {
        return new Interval(low, false, high, false);
    }

    @SuppressWarnings("unchecked")
    static int compareBounds(Comparable<?> a, Comparable<?> b) {
        if (a == null && b == null) return 0;
        if (a == null) return -1;
        if (b == null) return 1;
        return ((Comparable<Object>) a).compareTo(b);
    }

    static int compareLower(Comparable<?> a, boolean aOpen, Comparable<?> b, boolean bOpen) {
        if (a == null && b == null) return 0;
        if (a == null) return -1;
        if (b == null) return 1;
        int cmp = compareBounds(a, b);
        if (cmp != 0) return cmp;
        if (aOpen && !bOpen) return 1;
        if (!aOpen && bOpen) return -1;
        return 0;
    }

    static int compareUpper(Comparable<?> a, boolean aOpen, Comparable<?> b, boolean bOpen) {
        if (a == null && b == null) return 0;
        if (a == null) return 1;
        if (b == null) return -1;
        int cmp = compareBounds(a, b);
        if (cmp != 0) return cmp;
        if (aOpen && !bOpen) return -1;
        if (!aOpen && bOpen) return 1;
        return 0;
    }
}
