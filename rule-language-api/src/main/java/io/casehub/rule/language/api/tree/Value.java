package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.RelationId;

public sealed interface Value {

    record Literal(Object value, String text, String unit) implements Value {}

    record Prop(Thing thing, MemberId property) implements Value {}

    record Aggregate(
            AggregateKind kind,
            Thing owner,
            RelationId relation,
            MemberId property,
            Filter filter,
            Window window
    ) implements Value {}

    record Times(int n, Value operand) implements Value {}
}
