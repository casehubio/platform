package io.casehub.rule.language.api.tree;

import java.time.Duration;

/**
 * A time window on a count or existence clause.
 *
 * @param duration the window duration
 * @param anchor   the anchor value (another date/time), or null for "now"
 * @param relation how the window relates to the anchor
 */
public record Window(
        Duration duration,
        Value anchor,
        WindowRelation relation
) {
    public enum WindowRelation {
        /** Counted back from now: "in 90 days", "in the last 30 days". */
        LAST,
        /** Before an anchor: "in the 10 minutes before the withdrawal". */
        BEFORE_ANCHOR,
        /** Within of an anchor (inclusive): "within 60 seconds of the withdrawal". */
        WITHIN_OF_ANCHOR
    }
}
