package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.RelationDescriptor;

/**
 * A value in a clause tree: a literal, a property access, an aggregate, or N times a value.
 */
public sealed interface Value {

    /**
     * A literal value: a number, money amount, duration, date, quoted text, or percentage.
     *
     * @param value the parsed value (Integer, Long, BigDecimal, Duration, String, etc.)
     * @param text  the original text (e.g. "$10,000")
     * @param unit  for money the currency code, for durations null; null otherwise
     */
    record Literal(Object value, String text, String unit) implements Value {}

    /**
     * A property of a thing.
     *
     * @param thing    the thing the property belongs to
     * @param property the property's member id
     */
    record Prop(Thing thing, MemberId property) implements Value {}

    /**
     * An aggregate over a collection.
     *
     * @param kind     the aggregate function (COUNT, SUM, HIGHEST, LOWEST, AVERAGE)
     * @param owner    the thing that owns the collection
     * @param relation the relation to the collection
     * @param property the property being aggregated (null for COUNT)
     * @param filter   optional filter on the collection
     * @param window   optional time window
     */
    record Aggregate(
            AggregateKind kind,
            Thing owner,
            RelationDescriptor relation,
            MemberId property,
            Filter filter,
            Window window
    ) implements Value {}

    /**
     * N times a value: {@code <number> times <property>}.
     *
     * @param n       the multiplier
     * @param operand the value being multiplied
     */
    record Times(int n, Value operand) implements Value {}
}
