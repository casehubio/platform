# Persistent Store for Learned Template Variations

**Issue:** #1010
**Date:** 2026-11-29
**Status:** Draft

## Problem

The adaptive template matching tier (`AdaptiveTemplateRegistry` in `template-registry-llm`) learns paraphrases at runtime via `tryRegisterVariation()`. Learned variations and LLM classification cache entries are stored in JVM heap only (`AtomicReference<Snapshot>` and `ConcurrentHashMap` respectively). On restart, all learned knowledge is lost — the LLM must re-classify the same paraphrases, paying latency and token cost again.

## Solution Overview

Two persistence SPIs in `template-registry-api`, constructor-injected into `AdaptiveTemplateRegistry` and `ClassificationCache`. No-op implementations serve as defaults when persistence is disabled. A new `template-registry-jpa` module provides JPA-backed production implementations.

## Architecture

### SPI Interfaces (template-registry-api)

#### VariationStore

```java
package io.casehub.template.registry;

import java.util.List;

public interface VariationStore {
    void save(String namespace, String templateName, String pattern);
    List<LearnedVariation> loadAll(String namespace);
    void delete(String namespace, String templateName, String pattern);
    void deleteAll(String namespace);

    record LearnedVariation(String namespace, String templateName,
                            String pattern, java.time.Instant learnedAt) {}

    static VariationStore noOp() {
        return NoOpVariationStore.INSTANCE;
    }
}
```

`LearnedVariation` captures the namespace, template name, and the regex pattern string (the same string that goes into `TemplateDefinition.patterns()`). The `learnedAt` timestamp is metadata for diagnostics — not used by the matching engine.

#### ClassificationCacheStore

```java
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
```

The sealed `CachedEntry` hierarchy maps directly to the four states in the existing `ClassificationCache` (positive/negative classification, positive/negative embedding). The `insertedAt` timestamp is preserved from the original cache entry for TTL evaluation on reload.

### No-Op Implementations (template-registry-api)

Package-private singletons exposed via the `noOp()` static factory methods on each SPI interface.

- `NoOpVariationStore` — `save()` does nothing, `loadAll()` returns `List.of()`, `delete()`/`deleteAll()` do nothing.
- `NoOpClassificationCacheStore` — all save methods do nothing, `loadAll()` returns `List.of()`, `deleteExpired()`/`deleteAll()` do nothing.

### Integration into AdaptiveTemplateRegistry

`AdaptiveTemplateRegistry` gains a new constructor parameter: `VariationStore variationStore`. Existing constructors default to `VariationStore.noOp()`.

**On `register(namespace)`:** After the parent `super.register()` and local `compileAndStore()` / `computeTemplateEmbeddings()`, call `variationStore.loadAll(namespace.name())`. For each loaded variation, call `registerLearnedVariation()` to merge it into the snapshot — the same code path used for runtime learning. This ensures collision detection and variable preservation checks still run on reload.

**On `tryRegisterVariation()` success:** After `registerLearnedVariation()` succeeds, fire an async `variationStore.save(namespace, templateName, pattern)`.

**On `deregister(namespace)`:** After the parent `super.deregister()`, fire an async `variationStore.deleteAll(namespace)`.

**On `replaceOrRegister(namespace)`:** The existing code already calls `classificationCache.invalidateNamespace()`. Add an async `variationStore.deleteAll(namespace)` alongside it.

### Integration into ClassificationCache

`ClassificationCache` gains a new constructor parameter: `ClassificationCacheStore cacheStore`. Existing constructor defaults to `ClassificationCacheStore.noOp()`.

**Lazy loading:** The cache is not namespace-scoped at construction time, so loading happens lazily. The first `get()` call for a namespace triggers a one-time `cacheStore.loadAll(namespace)`, populating the in-memory maps with entries whose TTL has not expired. A `ConcurrentHashMap.newKeySet()` tracks which namespaces have been loaded. The check is `loadedNamespaces.add(namespace)` — returns `true` on first access, `false` on subsequent. Thread-safe without additional synchronization.

**On `putPositive()` / `putNegative()`:** After the in-memory write, fire an async `cacheStore.saveClassification()` or `cacheStore.saveClassificationNegative()`.

**On `putEmbeddingPositive()` / `putEmbeddingNegative()`:** Same pattern — async `cacheStore.saveEmbedding()` or `cacheStore.saveEmbeddingNegative()`.

**On `invalidateNamespace()`:** After clearing in-memory maps, fire an async `cacheStore.deleteAll(namespace)`.

### Async Write Mechanism

Both `AdaptiveTemplateRegistry` and `ClassificationCache` are pure Java (no CDI, no Quarkus). The async write uses a shared `ExecutorService` passed at construction time. When no executor is provided (e.g., testing), writes fall back to synchronous execution on the calling thread.

```java
private void asyncStore(Runnable task) {
    if (executor != null) {
        executor.execute(task);
    } else {
        task.run();
    }
}
```

Callers (CDI producers, Spring config) pass `Executors.newVirtualThreadPerTaskExecutor()` for production use.

### JPA Module: template-registry-jpa

New module `template-registry-jpa/` with:
- **Artifact:** `casehub-platform-template-registry-jpa`
- **Dependencies:** `template-registry-api`, Hibernate ORM, Flyway
- **No quarkus:build goal** (same pattern as memory-jpa, acl-jpa)

#### Entities

**LearnedVariationEntity:**
- `id` (UUID, generated)
- `namespace` (String, not null)
- `templateName` (String, not null)
- `pattern` (String, not null, text column for long patterns)
- `learnedAt` (Instant, not null)
- Unique constraint: `(namespace, templateName, pattern)`
- Index: `namespace` (for `loadAll` and `deleteAll` queries)

**ClassificationCacheEntity:**
- `id` (UUID, generated)
- `namespace` (String, not null)
- `input` (String, not null, text column)
- `entryType` (enum: `CLASSIFICATION`, `CLASSIFICATION_NEGATIVE`, `EMBEDDING`, `EMBEDDING_NEGATIVE`)
- `templateName` (String, nullable — null for negatives)
- `patternIndex` (int, nullable — only for embedding entries)
- `fields` (String, nullable — JSON-serialized Map)
- `confidence` (Double, nullable — only for classification positives)
- `suggestedVariation` (String, nullable — only for classification positives)
- `similarity` (Double, nullable — only for embedding positives)
- `insertedAt` (Instant, not null)
- Unique constraint: `(namespace, input, entryType)` — a given input has at most one classification and one embedding result per namespace
- Index: `namespace` (for `loadAll` and `deleteAll`)
- Index: `insertedAt` (for `deleteExpired`)

#### Flyway Migrations

Migration prefix: `V8000` (available range, after V5000 for views).
- `V8000__create_learned_variation.sql`
- `V8001__create_classification_cache.sql`

Flyway location: `classpath:db/template-registry/migration`

#### JPA Implementations

- `JpaVariationStore implements VariationStore` — `@Transactional` on mutations, tenant-unaware (template registries are not multi-tenant). `save()` is idempotent: duplicate (namespace, templateName, pattern) inserts are silently ignored via `ON CONFLICT DO NOTHING` or equivalent.
- `JpaClassificationCacheStore implements ClassificationCacheStore` — `@Transactional` on mutations. `deleteExpired()` uses a parameterized `DELETE` query. Save methods upsert on the unique constraint `(namespace, input, entryType)` — a re-classification for the same input replaces the previous entry.

### Configuration

Config property: `casehub.template.variation-store.enabled` (default: `false`)

When `false`, the no-op stores are used. When `true`, the JPA-backed stores are activated. The CDI/Spring wiring in consuming apps checks this flag to decide which store implementation to inject.

This is not wired inside `template-registry-api` or `template-registry-jpa` themselves (they have no CDI). It is consumed by the CDI producer or Spring auto-configuration in the application that constructs the `AdaptiveTemplateRegistry`.

### Module Dependencies

```
template-registry-api          (VariationStore, ClassificationCacheStore SPIs)
  └── template-registry        (NlpTemplateRegistry — no change)
        └── template-registry-llm  (AdaptiveTemplateRegistry — constructor gains VariationStore)
                                   (ClassificationCache — constructor gains ClassificationCacheStore)

template-registry-jpa          (JpaVariationStore, JpaClassificationCacheStore)
  ├── template-registry-api
  ├── hibernate-core
  └── flyway-core
```

## Testing Strategy

1. **Unit tests in template-registry-llm:** Test `AdaptiveTemplateRegistry` with a recording in-memory `VariationStore` (test helper). Verify:
   - `tryRegisterVariation()` calls `store.save()`
   - `register()` calls `store.loadAll()` and merges variations into snapshot
   - `deregister()` calls `store.deleteAll()`
   - `replaceOrRegister()` calls `store.deleteAll()`

2. **Unit tests for ClassificationCache:** Test with a recording in-memory `ClassificationCacheStore`. Verify:
   - `putPositive()`/`putNegative()` call corresponding store save methods
   - Lazy load on first `get()` for a namespace
   - `invalidateNamespace()` calls `store.deleteAll()`

3. **JPA integration tests in template-registry-jpa:** Test with H2 or PostgreSQL. Verify:
   - Save, loadAll, delete, deleteAll for both stores
   - Unique constraint enforcement (duplicate save is idempotent)
   - `deleteExpired()` removes entries past cutoff

4. **No-op store tests:** Verify no-op implementations are truly inert.

## References

- `AdaptiveTemplateRegistry.java:545-570` — `tryRegisterVariation()` and `registerLearnedVariation()`, the registration point
- `ClassificationCache.java` — the in-memory TTL cache with `Entry` and `EmbeddingEntry`
- `InMemoryTemplateRegistry.java:18-19` — `AtomicReference<Snapshot>` state management
- `InMemoryTemplateRegistry.java:85-95` — `snapshotReplaceNamespace()` CAS loop
- `TemplateDefinition.java:12-29` — patterns stored as `List<String>`
- `TemplateNamespace.java:8-44` — namespace record with templates map
- Platform persistence pattern: `CaseMemoryStore` SPI + `memory-jpa`/`memory-inmem` modules
- Platform no-op pattern: `NoOpPreferenceStore`, `NoOpCaseMemoryStore`, `NoOpServiceConnectionProvider`
- Parent epic: #981
