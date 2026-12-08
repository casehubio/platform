package io.casehub.platform.api.nlp;

import java.util.Objects;
import java.util.Set;

public record VariationEntry(String canonical, Set<String> variations) {

    public VariationEntry {
        Objects.requireNonNull(canonical);
        variations = Set.copyOf(variations);
    }
}
