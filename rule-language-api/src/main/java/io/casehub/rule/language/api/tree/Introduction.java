package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;

public record Introduction(BindingId id, TypeId type, String label, Origin origin) {

    public sealed interface Origin {
        record Free(Filter filter) implements Origin {}
        record Related(BindingId from, RelationId relation, Filter filter) implements Origin {}
    }
}
