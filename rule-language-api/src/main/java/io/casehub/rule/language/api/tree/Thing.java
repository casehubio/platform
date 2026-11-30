package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.RelationDescriptor;

/**
 * A thing in a clause tree: the root thing, a thing reached by navigation,
 * or a thing reached by selection (most recent, highest, etc.).
 */
public sealed interface Thing {

    /** The single root thing of the clause. */
    Thing ROOT = Root.INSTANCE;

    enum Root implements Thing { INSTANCE }

    /**
     * A thing reached by navigating a relation from another thing.
     *
     * @param from     the thing navigated from
     * @param relation the relation followed
     */
    record Nav(Thing from, RelationDescriptor relation) implements Thing {}

    /**
     * A thing selected from a collection: "the most recent payment of the customer".
     *
     * @param owner    the thing that owns the collection
     * @param relation the relation to the collection
     * @param filter   optional state filter on the collection
     * @param order    the ordering used for selection
     */
    record Select(Thing owner, RelationDescriptor relation, Filter filter, Order order) implements Thing {}
}
