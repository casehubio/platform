package io.casehub.platform.api.nlp;

import java.util.Objects;
import java.util.Set;

/**
 * Lightweight intent identity — the canonical name, namespace scope, and declared parameters.
 *
 * @param name       canonical intent identifier (e.g. "check-balance", "transfer-funds")
 * @param namespace  domain scope (e.g. "banking", "household")
 * @param parameters declared field names the intent expects (e.g. {"accountId"})
 */
public record AtomicIntent(String name, String namespace, Set<String> parameters) {

    public AtomicIntent {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(namespace, "namespace");
        parameters = parameters == null ? Set.of() : Set.copyOf(parameters);
    }
}
