package io.casehub.platform.api.nlp;

import java.util.Objects;

public record ClauseResolution(String clauseText, IntentResolution resolution) {
    public ClauseResolution {
        Objects.requireNonNull(clauseText, "clauseText");
        Objects.requireNonNull(resolution, "resolution");
        if (resolution instanceof IntentResolution.Composed)
            throw new IllegalArgumentException("Composed cannot nest inside ClauseResolution");
    }
}
