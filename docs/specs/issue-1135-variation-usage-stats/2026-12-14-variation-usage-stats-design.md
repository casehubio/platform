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
| **Per surface form** | hitCount, lastHitAt, registeredAt | Dead variation detection — prune entries with zero hits after N days |
| **Per canonical** | Aggregate of its surface forms | Dead intent detection — canonical with zero hits across all variations |
| **Per namespace** | corpusHits, structuralHits, unresolved | Miss rate, mechanical coverage, corpus coverage |

### Corpus as fast-path resolver

The `VariationCorpus` becomes a fast-path exact-match layer in the resolution
pipeline. `TemplateBackedIntentNormaliser.resolve()` tries corpus `lookup()`
before falling through to structural template matching.

Resolution path:

```
resolve(text, namespace)
  │
  ├─ corpus.lookup(text) → hit?
  │   YES → Resolved(canonical, confidence=1.0, params={})
  │          record corpusHit(namespace)
  │   NO  → fall through
  │
  ├─ registry.matchWithTrace(namespace, text) → result?
  │   Matched → Resolved (existing logic, with politeness adjustment)
  │             record structuralHit(namespace)
  │   NearMiss → Unresolved
  │              record unresolved(namespace)
  │   Unmatched → OutOfScope
  │               record unresolved(namespace)
```

Corpus hits produce `IntentResolution.Resolved` with:
- Intent name = canonical form from corpus
- Confidence = 1.0 (exact match is definitionally certain)
- Parameters = empty (corpus maps whole surface forms, not templates with slots)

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

**New method on `ManagedVariationCorpus`:**

```java
List<VariationHitStats> hitStats(String canonical);
```

**Implementation in `InMemoryManagedVariationCorpus`:**

Each surface form entry gains a `HitRecord`:

```java
private record HitRecord(AtomicLong hitCount, AtomicReference<Instant> lastHitAt,
                          Instant registeredAt) {}
```

- `lookup()` atomically increments hitCount and updates lastHitAt on hit
- `register()` sets registeredAt to `Instant.now()` for new entries, preserves
  existing registeredAt on merge
- `remove()` / `removeCanonical()` removes stats with the entry — no orphaned stats

### IntentMetrics rework

Replace unused `mechanicalResolves` and `llmFallthroughs` counters with
three-outcome model:

```java
// Resolution outcomes (mutually exclusive per query)
void recordCorpusHit(String namespace);
void recordStructuralHit(String namespace);
void recordUnresolved(String namespace);

// Feedback loop (unchanged)
void recordPromotion(String namespace);
void recordRejection(String namespace);
```

**Derived metrics** (computed at query time, not stored):

| Metric | Formula | Meaning |
|--------|---------|---------|
| totalQueries | corpusHits + structuralHits + unresolved | Total queries for namespace |
| missRate | unresolved / totalQueries | Fraction that nothing could resolve |
| mechanicalCoverage | (corpusHits + structuralHits) / totalQueries | Fraction resolved without LLM |
| corpusCoverage | corpusHits / (corpusHits + structuralHits) | Learning-loop effectiveness — trends toward 1.0 as corpus learns |

### Surfacing

**1. Domain report (`IntentNormaliserReportProvider`):**

The existing report surfaces `IntentMetrics` snapshots per namespace. The
snapshot shape changes to reflect the new counters plus derived metrics:

```json
{
  "banking": {
    "corpusHits": 142,
    "structuralHits": 38,
    "unresolved": 12,
    "promotions": 5,
    "rejections": 1,
    "missRate": 0.0625,
    "mechanicalCoverage": 0.9375,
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

@PlatformQuery("List variations with zero hits after threshold")
List<VariationHitStats> deadVariations(String corpus, int thresholdDays);
```

The dead variation threshold is a query parameter — the caller decides what
"dead" means. No config property needed.

## Module changes

| Module | Changes |
|--------|---------|
| `platform-api` | New `VariationHitStats` record. `ManagedVariationCorpus` gains `hitStats()`. `CorpusStats` gains `totalHits`, `deadVariationCount`. |
| `variation-corpus` | `InMemoryManagedVariationCorpus` stores `HitRecord` per entry, records hits in `lookup()`. `VariationCorpusService` implements new API methods. |
| `intent-normaliser` | `TemplateBackedIntentNormaliser` gains corpus fast-path. `IntentMetrics` reworked to three-outcome model. `IntentNormaliserReportProvider` snapshot includes derived metrics. |

## Acceptance criteria mapping

| Criterion | Implementation |
|-----------|---------------|
| Per-variation hit counter incremented on match | `InMemoryManagedVariationCorpus.lookup()` increments `HitRecord.hitCount` |
| Last-hit timestamp recorded | `InMemoryManagedVariationCorpus.lookup()` updates `HitRecord.lastHitAt` |
| Per-intent miss rate tracked | `IntentMetrics.recordUnresolved()` + derived `missRate` in snapshot |
| Dead variation report | `VariationCorpusApi.deadVariations(corpus, thresholdDays)` |
| Per-intent coverage score | Derived `mechanicalCoverage` and `corpusCoverage` in snapshot |
| Stats surfaced via domain report and management API | `IntentNormaliserReportProvider` + `VariationCorpusApi` extensions |

## Zero-dependency constraints

`VariationHitStats` goes in `platform-api` — it's a pure Java record with no
external dependencies. `ManagedVariationCorpus.hitStats()` returns
`List<VariationHitStats>` — also pure Java. No constraint violations.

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
