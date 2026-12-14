package io.casehub.platform.api.nlp;

import java.util.List;
import java.util.Objects;

public record ManagedVariationEntry(
    String canonical,
    List<VariationDetail> variations
) {
    public ManagedVariationEntry {
        Objects.requireNonNull(canonical);
        variations = List.copyOf(variations);
    }
}
