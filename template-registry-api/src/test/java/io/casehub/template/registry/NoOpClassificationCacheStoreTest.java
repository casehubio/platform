package io.casehub.template.registry;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class NoOpClassificationCacheStoreTest {

    @Test
    void noOp_loadAll_returnsEmptyList() {
        ClassificationCacheStore store = ClassificationCacheStore.noOp();
        assertThat(store.loadAll("test-ns")).isEmpty();
    }

    @Test
    void noOp_saveClassification_doesNotThrow() {
        ClassificationCacheStore store = ClassificationCacheStore.noOp();
        store.saveClassification("ns", "input", "template1",
                Map.of("k", "v"), 0.95, "variation ${x}", Instant.now());
        assertThat(store.loadAll("ns")).isEmpty();
    }

    @Test
    void noOp_saveClassificationNegative_doesNotThrow() {
        ClassificationCacheStore store = ClassificationCacheStore.noOp();
        store.saveClassificationNegative("ns", "input", Instant.now());
    }

    @Test
    void noOp_saveEmbedding_doesNotThrow() {
        ClassificationCacheStore store = ClassificationCacheStore.noOp();
        store.saveEmbedding("ns", "input", "template1", 0,
                Map.of("k", "v"), 0.85, Instant.now());
    }

    @Test
    void noOp_saveEmbeddingNegative_doesNotThrow() {
        ClassificationCacheStore store = ClassificationCacheStore.noOp();
        store.saveEmbeddingNegative("ns", "input", Instant.now());
    }

    @Test
    void noOp_deleteExpired_doesNotThrow() {
        ClassificationCacheStore store = ClassificationCacheStore.noOp();
        store.deleteExpired(Instant.now());
    }

    @Test
    void noOp_deleteAll_doesNotThrow() {
        ClassificationCacheStore store = ClassificationCacheStore.noOp();
        store.deleteAll("ns");
    }

    @Test
    void noOp_returnsSameInstance() {
        assertThat(ClassificationCacheStore.noOp())
                .isSameAs(ClassificationCacheStore.noOp());
    }
}
