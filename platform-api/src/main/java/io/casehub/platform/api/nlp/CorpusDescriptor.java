package io.casehub.platform.api.nlp;

import java.time.Instant;

public record CorpusDescriptor(String name, int size, int canonicalCount, Instant lastUpdated) {}
