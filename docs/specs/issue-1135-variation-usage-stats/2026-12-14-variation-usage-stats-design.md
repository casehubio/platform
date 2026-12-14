# Variation Usage Stats — Design

**Issue:** casehubio/platform#1135
**Branch:** issue-1135-variation-usage-stats
**Epic:** Adaptive Intent Pipeline (casehubio/platform#1122)

## Problem

As the variation corpus grows through the learning loop and pre-generation,
operators need visibility into which variations are working and which are dead
weight. Without per-variation hit tracking, there is no data to drive pruning
decisions, assess corpus coverage, or measure learning-loop effectiveness.

## Design

### Three-layer stats model

Stats operate at three granularity levels, each serving different operator decisions:

| Level | What it tracks | Operator decision |
|-------|---------------|-------------------|
| **Per surface form** | hitCount, lastHitAt, registeredAt | Stale variation detection — prune entries unused after N days |
| **Per canonical** | Aggregate of its surface forms | Dead intent detection — canonical with zero hits across all variations |
| **Per namespace** | corpusHits, structuralHits, ambiguous, unresolved | Miss rate, ambiguity rate, corpus coverage |

### Corpus as fast-path resolver

The `VariationCorpus` becomes a fast-path exact-match layer in the resolution
pipeline. `TemplateBackedIntentNormaliser.resolve()` tries corpus `lookup()`
before falling through to structural template matching.

Resolution path:

```
resolve(text, namespace)
  │
  ├─ corpusRegistry.resolve(namespace) → present?
  │   NO  → skip corpus lookup, fall through to structural
  │   YES → corpus.lookup(text) → hit?
  │          YES → Resolved(canonical, confidence=1.0, params={})
  │                record corpusHit(namespace)
  │          NO  → fall through
  │
  ├─ registry.matchWithTrace(namespace, text) → result?
  │   Matched → resolveMatched() → result type?
  │     Resolved  → record structuralHit(namespace)
  │     Ambiguous → record ambiguous(namespace)
  │   NearMiss → Unresolved
  │              record unresolved(namespace)
  │   Unmatched → OutOfScope
  │               record unresolved(namespace)
```

When no corpus is registered for the namespace (`Optional.empty()` from
`VariationCorpusRegistry.resolve()`), the corpus step is skipped entirely —
the normaliser degrades to its current structural-only behaviour. This is the
default when running with `NoOpVariationCorpusRegistry`.

Corpus hits produce `IntentResolution.Resolved` with:
- Intent name = canonical form from corpus
- Confidence = 1.0 (exact match is definitionally certain)
- Parameters = empty (corpus maps whole surface forms, not templates with slots)

**Updated constructor:**

```java
@Inject
public TemplateBackedIntentNormaliser(
        UnifiedTemplateRegistry registry,
        CalibrationStore calibrationStore,
        VariationCorpusRegistry corpusRegistry,
        IntentMetrics metrics,
        Instance<PolitenessTextNormaliser> politeness) { ... }
```

Package-private test constructors omit `corpusRegistry` and `metrics` —
defaulting to `NoOpVariationCorpusRegistry` and a fresh `IntentMetrics()`.

### Per-entry stats in the corpus

Stats live inside the corpus alongside the entry data (not in a separate store).

**New type in `platform-api`:**

```java
package io.casehub.platform.api.nlp;

public record VariationHitStats(
    String surfaceForm,
    String canonical,
    long hitCount,
    Instant lastHitAt,
    Instant registeredAt
) {}
```

**New default method on `ManagedVariationCorpus`:**

```java
default List<VariationHitStats> hitStats(String canonical) {
    return List.of();
}
```

The `default` return of `List.of()` avoids forcing implementations that don't
track stats (test fixtures, future JPA implementations before stats columns
are added) to provide a stub.

**Implementation in `InMemoryManagedVariationCorpus`:**

Constructor takes `java.time.Clock` (defaults to `Clock.systemUTC()` in
production) for deterministic testing of time-based queries.

Each surface form entry gains a `HitRecord`:

```java
private record HitRecord(AtomicLong hitCount, AtomicReference<Instant> lastHitAt,
                          Instant registeredAt) {}
```

A maintained `AtomicLong totalHits` counter on the corpus is incremented in
`lookup()` alongside the per-entry count, avoiding O(n) aggregation in
`corpusStats()`.

- `lookup()` increments hitCount and updates lastHitAt on hit. These are
  individually atomic operations; under concurrent load, lastHitAt may
  not reflect the absolute last hit (acceptable for analytics)
- `register()` sets registeredAt to `clock.instant()` for new entries,
  preserves existing registeredAt on merge
- `remove()` / `removeCanonical()` removes stats with the entry and
  decrements totalHits by the removed entry's hitCount — no orphaned stats

### IntentMetrics rework

Replace unused `mechanicalResolves` and `llmFallthroughs` counters with
four-outcome model:

```java
// Resolution outcomes (mutually exclusive per query)
void recordCorpusHit(String namespace);
void recordStructuralHit(String namespace);
void recordAmbiguous(String namespace);
void recordUnresolved(String namespace);

// Feedback loop (unchanged)
void recordPromotion(String namespace);
void recordRejection(String namespace);
```

**Derived metrics** (computed at query time, not stored):

| Metric | Formula | Meaning |
|--------|---------|---------|
| totalQueries | corpusHits + structuralHits + ambiguous + unresolved | Total queries for namespace |
| missRate | unresolved / totalQueries | Fraction that nothing could resolve |
| ambiguousRate | ambiguous / totalQueries | Fraction with multiple candidates (deferred decision) |
| corpusCoverage | corpusHits / (corpusHits + structuralHits) | Learning-loop effectiveness — trends toward 1.0 as corpus learns |

When the denominator is zero (idle namespace), derived rates return 0.0.

### Surfacing

**1. Domain report (`IntentNormaliserReportProvider`):**

The existing report surfaces `IntentMetrics` snapshots per namespace. The
snapshot shape changes to reflect the new counters plus derived metrics:

```json
{
  "banking": {
    "corpusHits": 142,
    "structuralHits": 38,
    "ambiguous": 4,
    "unresolved": 12,
    "promotions": 5,
    "rejections": 1,
    "missRate": 0.0612,
    "ambiguousRate": 0.0204,
    "corpusCoverage": 0.7889
  }
}
```

**2. Variation corpus management API (`VariationCorpusApi`):**

Extended `CorpusStats`:

```java
public record CorpusStats(String name, int size, int canonicalCount,
                          int totalVariationCount, Instant lastUpdated,
                          long totalHits) {}
```

New methods:

```java
@PlatformQuery("Per-variation hit statistics for a canonical entry")
List<VariationHitStats> hitStats(String corpus, String canonical);

@PlatformQuery("List variations unused after threshold days")
List<VariationHitStats> staleVariations(String corpus, int thresholdDays);
```

`staleVariations()` returns entries where:
- `lastHitAt == null && registeredAt + threshold < now` (never hit since
  registration), OR
- `lastHitAt != null && lastHitAt + threshold < now` (used then abandoned)

This covers both "dead" (never matched) and "stale" (matched historically
but no longer). The threshold is a query parameter — the caller decides
what "stale" means.

## Known limitations

**Stats are volatile.** Hit counts and timestamps live in JVM heap and
reset on restart. Stale variation detection is reliable within a process
run but resets on deploy. This is consistent with `IntentMetrics` (also
volatile). Persistence lands with #1010 — stats become durable as
additional columns on the same table.

## Module changes

| Module | Changes |
|--------|---------|
| `platform-api` | New `VariationHitStats` record. `ManagedVariationCorpus` gains `hitStats()` as `default` method. `CorpusStats` gains `totalHits`. |
| `variation-corpus` | `InMemoryManagedVariationCorpus` gains `Clock` parameter, stores `HitRecord` per entry, maintains `totalHits` counter, records hits in `lookup()`, implements `hitStats()` and `staleVariations()` logic. `VariationCorpusService` implements new API methods. |
| `intent-normaliser` | `TemplateBackedIntentNormaliser` gains `VariationCorpusRegistry` and `IntentMetrics` injection, corpus fast-path in `resolve()`. `IntentMetrics` reworked to four-outcome model. `IntentNormaliserReportProvider` snapshot includes derived metrics. |

## Acceptance criteria mapping

| Criterion | Implementation |
|-----------|---------------|
| Per-variation hit counter incremented on match | `InMemoryManagedVariationCorpus.lookup()` increments `HitRecord.hitCount` |
| Last-hit timestamp recorded | `InMemoryManagedVariationCorpus.lookup()` updates `HitRecord.lastHitAt` |
| Per-intent miss rate tracked | `IntentMetrics.recordUnresolved()` + derived `missRate` in snapshot |
| Dead variation report | `VariationCorpusApi.staleVariations(corpus, thresholdDays)` — covers both never-hit and abandoned entries |
| Per-intent coverage score | Derived `corpusCoverage` in snapshot |
| Stats surfaced via domain report and management API | `IntentNormaliserReportProvider` + `VariationCorpusApi` extensions |

## Zero-dependency constraints

`VariationHitStats` goes in `platform-api` — it's a pure Java record with no
external dependencies. `ManagedVariationCorpus.hitStats()` returns
`List<VariationHitStats>` — also pure Java. `java.time.Clock` is JDK standard.
No constraint violations.

## References

- `TemplateBackedIntentNormaliser.java` — resolution path being modified
- `IntentMetrics.java` — counter model being reworked
- `IntentNormaliserReportProvider.java` — domain report surfacing
- `InMemoryManagedVariationCorpus.java` — corpus implementation gaining stats
- `VariationCorpusService.java` — management API implementation
- `VariationCorpusApi.java` — management API interface
- `CorpusStats.java` — stats record being extended
- `ManagedVariationCorpus.java` — SPI gaining hitStats()
- casehubio/platform#1122 — parent epic (Adaptive Intent Pipeline)
- casehubio/platform#1010 — Persistent VariationCorpus (stats persist as same-table columns)
- casehubio/platform#1124 — Promotion metrics (complementary reporting)
- casehubio/platform#1136 — Variation quality scoring (precursor, added VariationSource)
- casehubio/platform#1133 — Pre-generate variations on registration (precursor, added seeding)
