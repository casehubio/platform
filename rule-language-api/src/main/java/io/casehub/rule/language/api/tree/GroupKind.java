package io.casehub.rule.language.api.tree;

public sealed interface GroupKind {

    enum All implements GroupKind { INSTANCE }
    enum Any implements GroupKind { INSTANCE }
    enum None implements GroupKind { INSTANCE }
    enum ExactlyOne implements GroupKind { INSTANCE }
    record AtLeast(int n) implements GroupKind {}
}
