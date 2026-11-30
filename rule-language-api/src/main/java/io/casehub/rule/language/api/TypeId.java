package io.casehub.rule.language.api;

import java.util.Objects;

public record TypeId(String namespace, String name) {
    public TypeId {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(name, "name");
    }
}
