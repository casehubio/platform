package io.casehub.rule.language.api.tree;

/**
 * How many things are required in an existence clause.
 */
public sealed interface Quantity {

    Quantity SOME = Some.INSTANCE;
    Quantity NONE = None.INSTANCE;

    static Quantity atLeast(int n) { return new AtLeast(n); }
    static Quantity atMost(int n) { return new AtMost(n); }
    static Quantity exactly(int n) {
        if (n == 0) return NONE;
        return new Exactly(n);
    }

    enum Some implements Quantity { INSTANCE }
    enum None implements Quantity { INSTANCE }
    record AtLeast(int n) implements Quantity {}
    record AtMost(int n) implements Quantity {}
    record Exactly(int n) implements Quantity {}
}
