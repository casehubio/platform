package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.MemberId;

/**
 * A filter on a collection: a state word or a property comparison.
 *
 * @param property the property filtered on
 * @param stateWord a state word (for state filters), or null
 * @param op comparison operator (for property filters), or null
 * @param value the comparison value (for property filters), or null
 */
public record Filter(
        MemberId property,
        String stateWord,
        Op op,
        Value value
) {}
