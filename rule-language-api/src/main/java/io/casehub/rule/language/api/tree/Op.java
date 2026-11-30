package io.casehub.rule.language.api.tree;

/**
 * Comparison operators used in clauses.
 */
public enum Op {
    /** Equal. "is", "equals". */
    EQ,
    /** Not equal. "is not", "different". */
    NE,
    /** Greater than. "is over", "is more than", "exceeds". */
    GT,
    /** Less than. "is under", "is less than". */
    LT,
    /** Greater than or equal. "is at least". */
    GE,
    /** Less than or equal. "is at most". */
    LE;

    /** The converse: flipping left and right operands uses this operator. */
    public Op converse() {
        return switch (this) {
            case EQ -> EQ;
            case NE -> NE;
            case GT -> LT;
            case LT -> GT;
            case GE -> LE;
            case LE -> GE;
        };
    }
}
