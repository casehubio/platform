package io.casehub.template.registry;

import java.time.Instant;
import java.util.List;
import java.util.Map;

final class NoOpClassificationCacheStore implements ClassificationCacheStore {

    static final NoOpClassificationCacheStore INSTANCE = new NoOpClassificationCacheStore();

    private NoOpClassificationCacheStore() {}

    @Override
    public void saveClassification(String namespace, String input,
                                   String templateName, Map<String, String> fields,
                                   double confidence, String suggestedVariation,
                                   Instant insertedAt) {}

    @Override
    public void saveClassificationNegative(String namespace, String input,
                                           Instant insertedAt) {}

    @Override
    public void saveEmbedding(String namespace, String input,
                              String templateName, int patternIndex,
                              Map<String, String> fields, double similarity,
                              Instant insertedAt) {}

    @Override
    public void saveEmbeddingNegative(String namespace, String input,
                                      Instant insertedAt) {}

    @Override
    public List<CachedEntry> loadAll(String namespace) {
        return List.of();
    }

    @Override
    public void deleteExpired(Instant cutoff) {}

    @Override
    public void deleteAll(String namespace) {}
}
