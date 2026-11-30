package io.casehub.rule.language.api;

import java.util.Objects;

/**
 * Stable identity of a member (property or relation) in a model descriptor.
 * Two members are the same if they have the same namespace and name.
 *
 * @param namespace the model namespace (e.g. "billing")
 * @param name      the member name within the namespace (e.g. "total")
 */
public record MemberId(String namespace, String name) {

    public MemberId {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(name, "name");
        if (namespace.isBlank()) throw new IllegalArgumentException("namespace must not be blank");
        if (name.isBlank()) throw new IllegalArgumentException("name must not be blank");
    }
}
