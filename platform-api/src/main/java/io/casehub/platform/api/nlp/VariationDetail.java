package io.casehub.platform.api.nlp;

import java.time.Instant;
import java.util.Objects;

public record VariationDetail(
    String surfaceForm,
    VariationSource source,
    Instant createdAt,
    String origin,
    long hitCount,
    Instant lastHitAt
) {
    public VariationDetail {
        Objects.requireNonNull(surfaceForm);
        Objects.requireNonNull(source);
        Objects.requireNonNull(createdAt);
    }

    public VariationDetail(String surfaceForm, VariationSource source,
                            Instant createdAt, String origin) {
        this(surfaceForm, source, createdAt, origin, 0, null);
    }
}
