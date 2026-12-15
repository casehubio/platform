package io.casehub.platform.api.nlp;

import java.time.Instant;

public record CorpusStats(String name, int size, int canonicalCount,
                          int totalVariationCount, Instant lastUpdated,
                          long totalHits) {}
