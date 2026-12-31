package io.casehub.platform.nlp.intent;

import java.util.Objects;

public record Guard(int dependsOnClause, String guardText) {
    public Guard {
        if (dependsOnClause < 0)
            throw new IllegalArgumentException("dependsOnClause must be >= 0");
        Objects.requireNonNull(guardText, "guardText");
    }
}
