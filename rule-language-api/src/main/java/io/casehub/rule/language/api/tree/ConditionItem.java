package io.casehub.rule.language.api.tree;

public sealed interface ConditionItem {
    record Intro(Introduction introduction) implements ConditionItem {}
    record Line(Clause clause) implements ConditionItem {}
    record Nested(ConditionGroup group) implements ConditionItem {}

    record Sequence(EventSequence sequence) implements ConditionItem {}
}
