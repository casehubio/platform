package io.casehub.rule.language.api;

import java.util.Objects;

public record DefinitionId(String id) {
    public DefinitionId { Objects.requireNonNull(id, "id"); }
}
