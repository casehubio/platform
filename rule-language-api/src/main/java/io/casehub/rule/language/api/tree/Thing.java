package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.RelationId;

public sealed interface Thing {

    record Bound(BindingId binding) implements Thing {}

    record Nav(Thing from, RelationId relation) implements Thing {}

    record Select(Thing owner, RelationId relation, Filter filter, Order order) implements Thing {}
}
