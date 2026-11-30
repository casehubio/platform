package io.casehub.rule.language.api.tree;

/**
 * Date/time comparison operators.
 */
public enum DateOp {
    BEFORE,
    AFTER,
    ON_OR_BEFORE,
    ON_OR_AFTER,
    SAME_DAY,
    /** Within a duration of another date (either direction, inclusive). */
    WITHIN_OF,
    /** Within a duration after another date. */
    WITHIN_AFTER,
    /** Within a duration before another date. */
    WITHIN_BEFORE,
    /** More than a duration after another date. */
    MORE_THAN_AFTER,
    /** More than a duration before another date. */
    MORE_THAN_BEFORE,
    /** More than a duration ago (from now). */
    MORE_THAN_AGO,
    /** Within the last duration (from now). */
    WITHIN_LAST,
    /** Within the next duration (from now). */
    WITHIN_NEXT,
    /** More than a duration away (from now). */
    MORE_THAN_AWAY
}
