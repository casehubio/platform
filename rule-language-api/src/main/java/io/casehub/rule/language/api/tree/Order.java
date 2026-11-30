package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.MemberId;

/**
 * Ordering for selection: "most recent", "earliest", "highest", "lowest".
 *
 * @param property the property to order by
 * @param direction ascending or descending
 */
public record Order(MemberId property, Direction direction) {
    public enum Direction { ASC, DESC }
}
