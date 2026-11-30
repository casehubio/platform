package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.EnumValueId;

import java.util.List;

public record Filter(List<EnumValueId> values) {
    public static final Filter NONE = new Filter(List.of());
    public Filter { values = List.copyOf(values); }
    public boolean isEmpty() { return values.isEmpty(); }
}
