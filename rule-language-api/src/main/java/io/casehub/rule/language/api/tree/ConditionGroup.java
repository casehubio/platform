package io.casehub.rule.language.api.tree;

import java.util.List;

public record ConditionGroup(GroupKind kind, List<ConditionItem> items) {
    public ConditionGroup { items = List.copyOf(items); }
}
