package io.casehub.platform.nlp.intent;

import java.time.Instant;
import java.util.Map;

public record HealthSnapshot(
    Instant timestamp,
    int totalVariations,
    int canonicalCount,
    int staleCount,
    Map<String, NamespaceSnapshot> perNamespace
) {
    public HealthSnapshot {
        perNamespace = Map.copyOf(perNamespace);
    }
}
