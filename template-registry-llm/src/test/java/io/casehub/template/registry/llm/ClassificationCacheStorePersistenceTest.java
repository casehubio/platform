package io.casehub.template.registry.llm;

import io.casehub.template.registry.ClassificationCacheStore;
import io.casehub.template.registry.ClassificationResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ClassificationCacheStorePersistenceTest {

    @Test
    void putPositive_savesToStore() {
        var store = new RecordingCacheStore();
        var cache = new ClassificationCache(
                Duration.ofMinutes(30), Duration.ofMinutes(5), 1000,
                store, null);

        var key = new ClassificationCache.CacheKey("ns", "input text");
        var matched = new ClassificationResult.Matched(
                "template1", Map.of("k", "v"), "variation ${x}", 0.9);
        cache.putPositive(key, matched);

        assertThat(store.savedClassifications).hasSize(1);
        assertThat(store.savedClassifications.get(0).templateName())
                .isEqualTo("template1");
    }

    @Test
    void putNegative_savesToStore() {
        var store = new RecordingCacheStore();
        var cache = new ClassificationCache(
                Duration.ofMinutes(30), Duration.ofMinutes(5), 1000,
                store, null);

        var key = new ClassificationCache.CacheKey("ns", "unrelated");
        cache.putNegative(key);

        assertThat(store.savedNegatives).hasSize(1);
        assertThat(store.savedNegatives.get(0)).isEqualTo("ns");
    }

    @Test
    void get_lazyLoadsFromStoreOnFirstAccess() {
        var store = new RecordingCacheStore();
        store.preload("ns", new ClassificationCacheStore.CachedEntry.Classification(
                "ns", "input text", "template1",
                Map.of("k", "v"), 0.9, "variation ${x}", Instant.now()));

        var cache = new ClassificationCache(
                Duration.ofMinutes(30), Duration.ofMinutes(5), 1000,
                store, null);

        var entry = cache.get(new ClassificationCache.CacheKey("ns", "input text"));
        assertThat(entry).isNotNull();
        assertThat(entry.isPositive()).isTrue();
        assertThat(entry.matched().templateName()).isEqualTo("template1");
    }

    @Test
    void get_loadsOnlyOncePerNamespace() {
        var store = new RecordingCacheStore();
        store.preload("ns", new ClassificationCacheStore.CachedEntry.Classification(
                "ns", "input text", "template1",
                Map.of(), 0.9, "v", Instant.now()));

        var cache = new ClassificationCache(
                Duration.ofMinutes(30), Duration.ofMinutes(5), 1000,
                store, null);

        cache.get(new ClassificationCache.CacheKey("ns", "input text"));
        cache.get(new ClassificationCache.CacheKey("ns", "input text"));

        assertThat(store.loadAllCount.get()).isEqualTo(1);
    }

    @Test
    void invalidateNamespace_deletesFromStore() {
        var store = new RecordingCacheStore();
        var cache = new ClassificationCache(
                Duration.ofMinutes(30), Duration.ofMinutes(5), 1000,
                store, null);

        cache.invalidateNamespace("ns");

        assertThat(store.deletedNamespaces).contains("ns");
    }

    @Test
    void putEmbeddingPositive_savesToStore() {
        var store = new RecordingCacheStore();
        var cache = new ClassificationCache(
                Duration.ofMinutes(30), Duration.ofMinutes(5), 1000,
                store, null);

        var key = new ClassificationCache.CacheKey("ns", "input");
        cache.putEmbeddingPositive(key, "template1", 0, Map.of("k", "v"), 0.85);

        assertThat(store.savedEmbeddings).hasSize(1);
        assertThat(store.savedEmbeddings.get(0)).isEqualTo("template1");
    }

    @Test
    void invalidateNamespace_resetsLazyLoad() {
        var store = new RecordingCacheStore();
        store.preload("ns", new ClassificationCacheStore.CachedEntry.Classification(
                "ns", "input", "t1", Map.of(), 0.9, "v", Instant.now()));

        var cache = new ClassificationCache(
                Duration.ofMinutes(30), Duration.ofMinutes(5), 1000,
                store, null);

        cache.get(new ClassificationCache.CacheKey("ns", "input"));
        assertThat(store.loadAllCount.get()).isEqualTo(1);

        cache.invalidateNamespace("ns");
        cache.get(new ClassificationCache.CacheKey("ns", "other"));
        assertThat(store.loadAllCount.get()).isEqualTo(2);
    }

    static class RecordingCacheStore implements ClassificationCacheStore {
        record SavedClassification(String namespace, String input,
                                   String templateName) {}

        final CopyOnWriteArrayList<SavedClassification> savedClassifications = new CopyOnWriteArrayList<>();
        final CopyOnWriteArrayList<String> savedNegatives = new CopyOnWriteArrayList<>();
        final CopyOnWriteArrayList<String> savedEmbeddings = new CopyOnWriteArrayList<>();
        final CopyOnWriteArrayList<String> deletedNamespaces = new CopyOnWriteArrayList<>();
        final AtomicInteger loadAllCount = new AtomicInteger();
        private final ConcurrentHashMap<String, List<CachedEntry>> preloaded = new ConcurrentHashMap<>();

        void preload(String namespace, CachedEntry... entries) {
            preloaded.computeIfAbsent(namespace, k -> new ArrayList<>())
                    .addAll(List.of(entries));
        }

        @Override
        public void saveClassification(String namespace, String input,
                                       String templateName, Map<String, String> fields,
                                       double confidence, String suggestedVariation,
                                       Instant insertedAt) {
            savedClassifications.add(new SavedClassification(namespace, input, templateName));
        }

        @Override
        public void saveClassificationNegative(String namespace, String input,
                                               Instant insertedAt) {
            savedNegatives.add(namespace);
        }

        @Override
        public void saveEmbedding(String namespace, String input,
                                  String templateName, int patternIndex,
                                  Map<String, String> fields, double similarity,
                                  Instant insertedAt) {
            savedEmbeddings.add(templateName);
        }

        @Override
        public void saveEmbeddingNegative(String namespace, String input,
                                          Instant insertedAt) {}

        @Override
        public List<CachedEntry> loadAll(String namespace) {
            loadAllCount.incrementAndGet();
            return preloaded.getOrDefault(namespace, List.of());
        }

        @Override
        public void deleteExpired(Instant cutoff) {}

        @Override
        public void deleteAll(String namespace) {
            deletedNamespaces.add(namespace);
        }
    }
}
