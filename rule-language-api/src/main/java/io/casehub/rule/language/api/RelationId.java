package io.casehub.rule.language.api;

import java.util.Objects;

public record RelationId(TypeId owner, String name) {
    public RelationId {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
    }
}
