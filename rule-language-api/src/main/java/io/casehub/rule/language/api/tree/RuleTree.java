package io.casehub.rule.language.api.tree;

import java.util.List;

public record RuleTree(String name, ConditionGroup conditions, List<Action> actions, String sourceText) {
    public RuleTree { actions = List.copyOf(actions); }
}
