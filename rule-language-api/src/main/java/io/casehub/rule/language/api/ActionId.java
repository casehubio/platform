package io.casehub.rule.language.api;

import java.util.Objects;

public record ActionId(String id) {
    public ActionId { Objects.requireNonNull(id, "id"); }
}
