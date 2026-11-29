package io.casehub.template.registry;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface ClassificationCacheStore {

    void saveClassification(String namespace, String input,
                            String templateName, Map<String, String> fields,
                            double confidence, String suggestedVariation,
                            Instant insertedAt);

    void saveClassificationNegative(String namespace, String input,
                                    Instant insertedAt);

    void saveEmbedding(String namespace, String input,
                       String templateName, int patternIndex,
                       Map<String, String> fields, double similarity,
                       Instant insertedAt);

    void saveEmbeddingNegative(String namespace, String input,
                               Instant insertedAt);

    List<CachedEntry> loadAll(String namespace);

    void deleteExpired(Instant cutoff);

    void deleteAll(String namespace);

    sealed interface CachedEntry {
        String namespace();
        String input();
        Instant insertedAt();

        record Classification(String namespace, String input,
                              String templateName, Map<String, String> fields,
                              double confidence, String suggestedVariation,
                              Instant insertedAt) implements CachedEntry {}

        record ClassificationNegative(String namespace, String input,
                                      Instant insertedAt) implements CachedEntry {}

        record Embedding(String namespace, String input,
                         String templateName, int patternIndex,
                         Map<String, String> fields, double similarity,
                         Instant insertedAt) implements CachedEntry {}

        record EmbeddingNegative(String namespace, String input,
                                 Instant insertedAt) implements CachedEntry {}
    }

    static ClassificationCacheStore noOp() {
        return NoOpClassificationCacheStore.INSTANCE;
    }
}
