package io.casehub.platform.api.nlp;

import java.time.Instant;
import java.util.Objects;

public record VariationHitStats(
        String surfaceForm,
        String canonical,
        long hitCount,
        Instant lastHitAt,
        Instant registeredAt,
        String source
) {
    public VariationHitStats {
        Objects.requireNonNull(surfaceForm, "surfaceForm");
        Objects.requireNonNull(canonical, "canonical");
        Objects.requireNonNull(registeredAt, "registeredAt");
    }
}
