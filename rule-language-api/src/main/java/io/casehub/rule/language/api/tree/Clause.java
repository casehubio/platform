package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.RelationDescriptor;

import java.time.Duration;

/**
 * A clause in a rule: the top-level tree node. Each clause is about one root thing.
 * <p>
 * Sealed with eight permitted types covering all clause kinds in schema v2.1.
 */
public sealed interface Clause {

    /**
     * Property comparison: {@code the invoice total is over $10,000}.
     */
    record Compare(Value left, Op op, Value right) implements Clause {}

    /**
     * Between comparison (inclusive): {@code the invoice total is between $1,000 and $5,000}.
     */
    record Between(Value value, Value low, Value high) implements Clause {}

    /**
     * State or enum value: {@code the invoice is overdue} / {@code the invoice is not paid}.
     */
    record State(Thing thing, MemberId property, String value, boolean negated) implements Clause {}

    /**
     * Existence or count: {@code the customer has an overdue invoice} /
     * {@code the customer has at least 3 overdue invoices}.
     *
     * @param owner    the owning thing
     * @param relation the relation to the counted things
     * @param filter   optional state/value filter
     * @param window   optional time window
     * @param quantity how many (SOME, NONE, AtLeast, AtMost, Exactly)
     */
    record Exists(Thing owner, RelationDescriptor relation, Filter filter,
                  Window window, Quantity quantity) implements Clause {}

    /**
     * Same or different thing: {@code the product of order A is the product of order B}.
     */
    record SameThing(Thing a, Thing b, boolean negated) implements Clause {}

    /**
     * Date/time relation: {@code the due date is more than 30 days ago}.
     * When {@code other} is null, the comparison is against now.
     */
    record DateRelation(Value date, DateOp op, Duration duration, Value other) implements Clause {}

    /**
     * Change clause: {@code the invoice becomes paid} /
     * {@code the customer's credit score drops below 500}.
     * Tree only in sub-project 1 (no filter form).
     */
    record Change(Thing thing, MemberId property, ChangeKind kind, Value limit) implements Clause {}

    /**
     * Negation: {@code not: <clause>} on the same line.
     */
    record Not(Clause clause) implements Clause {}
}
