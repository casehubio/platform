package io.casehub.rule.language.api.tree;

/**
 * Kinds of change clause.
 */
public enum ChangeKind {
    /** State change: "becomes paid". */
    BECOMES,
    /** Drops below a threshold: "drops below 500". */
    DROPS_BELOW,
    /** Rises above a threshold: "rises above 10000". */
    RISES_ABOVE
}
