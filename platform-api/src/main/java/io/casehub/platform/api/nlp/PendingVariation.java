package io.casehub.platform.api.nlp;

import java.time.Instant;
import java.util.Objects;

public record PendingVariation(
    String corpus,
    String canonical,
    String surfaceForm,
    VariationSource source,
    String origin,
    Instant submittedAt
) {
    public PendingVariation {
        Objects.requireNonNull(corpus);
        Objects.requireNonNull(canonical);
        Objects.requireNonNull(surfaceForm);
        Objects.requireNonNull(source);
        Objects.requireNonNull(submittedAt);
    }
}
