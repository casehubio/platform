package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.ActionId;

import java.util.Map;

public record Action(ActionId id, Map<String, ActionArg> args) {
    public Action { args = Map.copyOf(args); }
}
