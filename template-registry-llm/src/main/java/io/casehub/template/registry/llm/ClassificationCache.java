package io.casehub.template.registry.llm;

import io.casehub.template.registry.ClassificationCacheStore;
import io.casehub.template.registry.ClassificationResult;
import io.casehub.template.registry.TemplateMatch;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

public class ClassificationCache {

    public record CacheKey(String namespace, String input) {
        public CacheKey {
            Objects.requireNonNull(namespace, "namespace");
            Objects.requireNonNull(input, "input");
        }
    }

    public record Entry(ClassificationResult.Matched matched, Instant insertedAt) {
        public boolean isPositive() {
            return matched != null;
        }

        public TemplateMatch toTemplateMatch(String namespace) {
            if (matched != null) {
                return new TemplateMatch.Matched(
                    namespace, matched.templateName(), -1,
                    matched.fields(), matched.confidence(), 0);
            }
            return null;
        }
    }

    public record EmbeddingEntry(String templateName, int patternIndex,
                                 Map<String, String> fields, double similarity,
                                 Instant insertedAt) {
        public boolean isPositive() {
            return templateName != null;
        }
    }


    private final Duration positiveTtl;
    private final Duration negativeTtl;
    private final int maxEntries;
    private final ConcurrentHashMap<CacheKey, Entry> cache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<CacheKey, EmbeddingEntry> embeddingCache = new ConcurrentHashMap<>();
    private final ClassificationCacheStore cacheStore;
    private final ExecutorService executor;
    private final Set<String> loadedNamespaces = ConcurrentHashMap.newKeySet();

    public ClassificationCache(Duration positiveTtl, Duration negativeTtl, int maxEntries) {
        this(positiveTtl, negativeTtl, maxEntries, ClassificationCacheStore.noOp(), null);
    }

    public ClassificationCache(Duration positiveTtl, Duration negativeTtl, int maxEntries,
                                ClassificationCacheStore cacheStore,
                                ExecutorService executor) {
        this.positiveTtl = Objects.requireNonNull(positiveTtl, "positiveTtl");
        this.negativeTtl = Objects.requireNonNull(negativeTtl, "negativeTtl");
        this.maxEntries = maxEntries;
        this.cacheStore = cacheStore != null ? cacheStore : ClassificationCacheStore.noOp();
        this.executor = executor;
    }

    private void asyncStore(Runnable task) {
        if (executor != null) {
            executor.execute(task);
        } else {
            task.run();
        }
    }

    private void loadNamespaceIfNeeded(String namespace) {
        if (loadedNamespaces.add(namespace)) {
            Instant now = Instant.now();
            for (ClassificationCacheStore.CachedEntry entry : cacheStore.loadAll(namespace)) {
                CacheKey key = new CacheKey(entry.namespace(), entry.input());
                switch (entry) {
                    case ClassificationCacheStore.CachedEntry.Classification c -> {
                        Duration ttl = positiveTtl;
                        if (!now.isAfter(c.insertedAt().plus(ttl))) {
                            cache.put(key, new Entry(
                                    new ClassificationResult.Matched(
                                            c.templateName(), c.fields(),
                                            c.suggestedVariation(), c.confidence()),
                                    c.insertedAt()));
                        }
                    }
                    case ClassificationCacheStore.CachedEntry.ClassificationNegative cn -> {
                        Duration ttl = negativeTtl;
                        if (!now.isAfter(cn.insertedAt().plus(ttl))) {
                            cache.put(key, new Entry(null, cn.insertedAt()));
                        }
                    }
                    case ClassificationCacheStore.CachedEntry.Embedding e -> {
                        Duration ttl = positiveTtl;
                        if (!now.isAfter(e.insertedAt().plus(ttl))) {
                            embeddingCache.put(key, new EmbeddingEntry(
                                    e.templateName(), e.patternIndex(),
                                    e.fields(), e.similarity(), e.insertedAt()));
                        }
                    }
                    case ClassificationCacheStore.CachedEntry.EmbeddingNegative en -> {
                        Duration ttl = negativeTtl;
                        if (!now.isAfter(en.insertedAt().plus(ttl))) {
                            embeddingCache.put(key, new EmbeddingEntry(
                                    null, -1, Map.of(), -1.0, en.insertedAt()));
                        }
                    }
                }
            }
        }
    }

    public Entry get(CacheKey key) {
        loadNamespaceIfNeeded(key.namespace());
        Entry entry = cache.get(key);
        if (entry == null) return null;

        Duration ttl = entry.isPositive() ? positiveTtl : negativeTtl;
        if (Instant.now().isAfter(entry.insertedAt().plus(ttl))) {
            cache.remove(key);
            return null;
        }
        return entry;
    }

    public void putPositive(CacheKey key, ClassificationResult.Matched matched) {
        evictIfNeeded();
        Instant now = Instant.now();
        cache.put(key, new Entry(matched, now));
        asyncStore(() -> cacheStore.saveClassification(
                key.namespace(), key.input(),
                matched.templateName(), matched.fields(),
                matched.confidence(), matched.suggestedVariation(),
                now));
    }

    public void putNegative(CacheKey key) {
        evictIfNeeded();
        Instant now = Instant.now();
        cache.put(key, new Entry(null, now));
        asyncStore(() -> cacheStore.saveClassificationNegative(
                key.namespace(), key.input(), now));
    }

    public EmbeddingEntry getEmbedding(CacheKey key) {
        loadNamespaceIfNeeded(key.namespace());
        EmbeddingEntry entry = embeddingCache.get(key);
        if (entry == null) {return null;}

        Duration ttl = entry.isPositive() ? positiveTtl : negativeTtl;
        if (Instant.now().isAfter(entry.insertedAt().plus(ttl))) {
            embeddingCache.remove(key);
            return null;
        }
        return entry;
    }

    public void putEmbeddingPositive(CacheKey key, String templateName, int patternIndex,
                                     Map<String, String> fields, double similarity) {
        evictIfNeeded();
        Instant now = Instant.now();
        embeddingCache.put(key, new EmbeddingEntry(templateName, patternIndex, fields, similarity, now));
        asyncStore(() -> cacheStore.saveEmbedding(
                key.namespace(), key.input(),
                templateName, patternIndex, fields, similarity, now));
    }

    public void putEmbeddingNegative(CacheKey key) {
        evictIfNeeded();
        Instant now = Instant.now();
        embeddingCache.put(key, new EmbeddingEntry(null, -1, Map.of(), -1.0, now));
        asyncStore(() -> cacheStore.saveEmbeddingNegative(
                key.namespace(), key.input(), now));
    }


    public void invalidateNamespace(String namespace) {
        cache.keySet().removeIf(k -> k.namespace().equals(namespace));
        embeddingCache.keySet().removeIf(k -> k.namespace().equals(namespace));
        loadedNamespaces.remove(namespace);
        asyncStore(() -> cacheStore.deleteAll(namespace));
    }

    private void evictIfNeeded() {
        int totalSize = cache.size() + embeddingCache.size();
        if (totalSize >= maxEntries) {
            Instant now = Instant.now();
            cache.entrySet().removeIf(e -> {
                Duration ttl = e.getValue().isPositive() ? positiveTtl : negativeTtl;
                return now.isAfter(e.getValue().insertedAt().plus(ttl));
            });
            embeddingCache.entrySet().removeIf(e -> {
                Duration ttl = e.getValue().isPositive() ? positiveTtl : negativeTtl;
                return now.isAfter(e.getValue().insertedAt().plus(ttl));
            });
            totalSize = cache.size() + embeddingCache.size();
            if (totalSize >= maxEntries) {
                cache.entrySet().stream()
                     .min(Map.Entry.comparingByValue(
                             (a, b) -> a.insertedAt().compareTo(b.insertedAt())))
                     .ifPresent(oldest -> cache.remove(oldest.getKey()));
            }
        }
    }
}
