package io.casehub.rule.language.api.tree;

public sealed interface RepeatSpec {
    record AtLeast(int n) implements RepeatSpec {}
    record Range(int from, int to) implements RepeatSpec {}
    record Exactly(int n) implements RepeatSpec {}
    enum Optional implements RepeatSpec { INSTANCE }
}
