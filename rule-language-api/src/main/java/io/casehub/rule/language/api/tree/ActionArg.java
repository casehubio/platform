package io.casehub.rule.language.api.tree;

public sealed interface ActionArg {
    record ThingRef(Thing thing) implements ActionArg {}
    record Literal(Value.Literal value) implements ActionArg {}
}
