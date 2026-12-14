# Corpus Health Dashboard — Design

**Issue:** casehubio/platform#1137
**Branch:** issue-1137-corpus-health-dashboard
**Epic:** Adaptive Intent Pipeline (casehubio/platform#1122)

## Problem

Operators need a single view showing whether the variation corpus is healthy:
growing coverage, shrinking LLM dependency, no stale intents. The stats
infrastructure from #1135 provides per-entry and per-namespace counters, but
no consolidated health view or historical trends.

## Design

### Report provider

A new `CorpusHealthReportProvider` in `intent-normaliser`, annotated
`@McpDomain("corpus-health")`, implementing `DomainReportProvider`. Lives in
intent-normaliser because it needs both `IntentMetrics` (local to
intent-normaliser) and `VariationCorpusRegistry` (from platform-api).
`variation-corpus` cannot depend on `intent-normaliser` (would create a
cycle), so the report must live where both dependencies are reachable.

### Corpus and namespace relationship

Corpora and namespaces are distinct concepts that align by convention:
- A **corpus** is a named collection of surface-form-to-canonical mappings
  (registered via `VariationCorpusRegistry`)
- A **namespace** is a template matching scope (used by
  `UnifiedTemplateRegistry` and `IntentMetrics`)

Operators register a corpus for a namespace (e.g., corpus "banking" for
namespace "banking"). The report keeps them separate: `corpora` for
entry-level health, `resolution` for query-level metrics. Cross-referencing
is by shared name — a corpus named "banking" maps to namespace "banking".

### Report structure

The `corpora` section extends `CorpusStats` (which already provides `size`,
`canonicalCount`, `totalVariationCount`, `lastUpdated`, `totalHits`) with
`sourceDistribution`, `gaps`, and `staleCount`.

```json
{
  "domain": "corpus-health",
  "status": "AVAILABLE",
  "metadata": {
    "corpora": {
      "<corpus-name>": {
        "size": 150,
        "canonicalCount": 30,
        "totalVariationCount": 200,
        "totalHits": 4500,
        "sourceDistribution": {"MANUAL": 20, "CONFIRMED": 80, "GENERATED": 50, "UNKNOWN": 50},
        "gaps": [{"canonical": "wire-transfer", "variationCount": 1}],
        "staleCount": 12
      }
    },
    "resolution": {
      "<namespace>": {
        "corpusHits": 142,
        "structuralHits": 38,
        "ambiguous": 4,
        "unresolved": 12,
        "missRate": 0.061,
        "ambiguousRate": 0.020,
        "corpusCoverage": 0.789,
        "promotions": 5,
        "rejections": 1,
        "promotionVelocity": 2.5
      }
    },
    "snapshots": [
      {
        "timestamp": "2026-12-14T10:00:00Z",
        "totalVariations": 100,
        "canonicalCount": 25,
        "staleCount": 8,
        "perNamespace": {
          "banking": {"corpusCoverage": 0.72, "promotions": 3},
          "retail": {"corpusCoverage": 0.65, "promotions": 1}
        }
      }
    ]
  }
}
```

- **corpora** — per-corpus entry health, built from `CorpusStats` +
  `hitStats()` for source distribution, gap detection, and staleness
- **resolution** — per-namespace resolution metrics, directly from
  `IntentMetrics.snapshot()`, plus per-namespace `promotionVelocity`
  derived from snapshot history
- **snapshots** — historical ring buffer of periodic state captures,
  with per-namespace breakdown for coverage and promotions

### Source tracking

`VariationHitStats` gains a `String source` field (nullable — `null` for
entries registered before source tracking was added).

`ManagedVariationCorpus` gains a default overload:

```java
default void register(String canonical, Set<String> variations, String source) {
    register(canonical, variations);
}
```

`InMemoryManagedVariationCorpus` overrides it — stores `source` in
`HitRecord`. The existing no-source `register()` sets `"UNKNOWN"`.

This keeps `platform-api` zero-dependency (String, not VariationSource enum).
Callers pass `"MANUAL"`, `"CONFIRMED"`, `"GENERATED"`, `"TRANSFERRED"` as
strings matching the `VariationSource` enum names.

**Callers updated in this issue:**
- `TemplateBackedIntentFeedback.confirm()` — passes `"CONFIRMED"`
- `VariationCorpusService.registerVariation()` — passes `"MANUAL"` (operator-initiated)

**Callers in other repos (updated on their own schedule):**
- Variation seeding services — should pass `"GENERATED"`
- Cross-namespace transfer — should pass `"TRANSFERRED"`

### Snapshot mechanism

A new `CorpusHealthSnapshotter` `@ApplicationScoped` bean in
intent-normaliser:

- Holds a snapshot list guarded by `synchronized` (write-rarely from
  scheduled method, read-occasionally from report provider)
- Bounded to 168 entries (7 days at hourly intervals)
- `@Scheduled(every = "1h")` captures current state
- `snapshots()` returns a defensive copy under the lock
- Constructor takes `Clock` for deterministic testing

`HealthSnapshot` record:

```java
record HealthSnapshot(
    Instant timestamp,
    int totalVariations,
    int canonicalCount,
    int staleCount,
    Map<String, NamespaceSnapshot> perNamespace
) {}

record NamespaceSnapshot(
    double corpusCoverage,
    long promotions
) {}
```

**Snapshot aggregation:**
- `totalVariations` — sum of `size()` across all corpora
- `canonicalCount` — sum of `allCanonicals().size()` across all corpora
- `staleCount` — sum of `staleVariations(corpus, 30).size()` across all
  corpora
- `perNamespace.corpusCoverage` — from `IntentMetrics.snapshot(namespace)`
  `corpusCoverage` value for each namespace
- `perNamespace.promotions` — from `IntentMetrics.snapshot(namespace)`
  `promotions` value for each namespace

### Gap detection

A canonical with fewer than 3 variations is "under-covered." Computed by
iterating `allCanonicals()` and checking `variationsOf(canonical).size()`.
Returned as a list sorted by variation count ascending, capped at 20
entries. Computed at report time — O(N) over canonicals, acceptable for a
dashboard endpoint called infrequently.

### Promotion velocity

Per-namespace, derived from the snapshot ring buffer:
`(currentPromotions - oldestSnapshotPromotions) / hoursBetween`

Returns 0.0 when fewer than 2 snapshots exist.

### Stale count

Calls `staleVariations(corpus, 30)` for each corpus (30-day default
threshold). Returns the total count per corpus. Computed at report time.
Operators who want custom thresholds use
`VariationCorpusApi.staleVariations()` directly.

## Known limitations

**Stats and snapshots are volatile.** Everything resets on restart.
Consistent with `IntentMetrics` and `VariationHitStats` from #1135.
Persistence lands with #1010.

**Source tracking is opt-in.** Callers must use the new `register()`
overload to pass the source string. This issue updates
`TemplateBackedIntentFeedback` and `VariationCorpusService`. External
callers in other repos update on their own schedule — until then, their
entries register as `"UNKNOWN"`.

**Gap and stale computations are O(N) at report time.** Acceptable for
a dashboard endpoint. If corpora grow to tens of thousands of entries,
consider caching these in the snapshotter.

## Module changes

| Module | Changes |
|--------|---------|
| `platform-api` | `VariationHitStats` gains `String source` field. `ManagedVariationCorpus` gains `register(canonical, variations, source)` default overload. |
| `variation-corpus` | `InMemoryManagedVariationCorpus` stores source in `HitRecord`, overrides new `register()` overload. `VariationCorpusService.registerVariation()` passes `"MANUAL"` source. |
| `intent-normaliser` | New `HealthSnapshot` and `NamespaceSnapshot` records. New `CorpusHealthSnapshotter` (scheduled snapshots with synchronized access). New `CorpusHealthReportProvider` (DomainReportProvider). Update `TemplateBackedIntentFeedback.confirm()` to pass `"CONFIRMED"` source. |

## Acceptance criteria mapping

| Criterion | Implementation |
|-----------|---------------|
| CorpusHealthReport via DomainReportProvider | `CorpusHealthReportProvider` with `@McpDomain("corpus-health")` |
| Growth tracking | Snapshot ring buffer with totalVariations and canonicalCount per snapshot |
| Coverage | `resolution` section from `IntentMetrics.snapshot()` — `corpusCoverage`, `missRate` |
| Gaps | Per-corpus `gaps` list: canonicals with < 3 variations, sorted ascending |
| Staleness | Per-corpus `staleCount` via `staleVariations(corpus, 30)` |
| Promotion velocity | Per-namespace `promotionVelocity` derived from snapshot history |
| Quality distribution | Per-corpus `sourceDistribution` map aggregated from `VariationHitStats.source()` |
| MCP-accessible | Via `DomainReportProvider` — same MCP surface as all domain reports |
| Historical snapshots | `CorpusHealthSnapshotter` ring buffer, 168 entries, hourly |

## Zero-dependency constraints

`VariationHitStats.source` is `String` — no new imports. `ManagedVariationCorpus`
overload uses `String` — no constraint violation.

## References

- `IntentMetrics.java` — resolution counters consumed by report
- `IntentNormaliserReportProvider.java` — existing DomainReportProvider pattern
- `InMemoryManagedVariationCorpus.java` — corpus implementation gaining source tracking
- `VariationCorpusService.java` — management API, registerVariation gains source
- `VariationHitStats.java` — record gaining source field
- `ManagedVariationCorpus.java` — SPI gaining register overload
- `TemplateBackedIntentFeedback.java` — auto-promotion caller, needs source="CONFIRMED"
- `CorpusStats.java` — existing stats record, corpora section builds on it
- casehubio/platform#1122 — parent epic
- casehubio/platform#1135 — variation usage stats (prerequisite, provides stats infrastructure)
- casehubio/platform#1010 — persistent corpus (future, makes snapshots durable)
- casehubio/platform#1136 — variation quality scoring (VariationSource enum)
