package io.casehub.rule.language.api;

import java.util.Objects;

public record MemberId(TypeId owner, String name) {

    public MemberId {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
    }
}
