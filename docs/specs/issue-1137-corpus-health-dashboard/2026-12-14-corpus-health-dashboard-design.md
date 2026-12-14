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
intent-normaliser because it needs both `IntentMetrics` (local) and
`VariationCorpusRegistry` (from platform-api).

### Report structure

```json
{
  "domain": "corpus-health",
  "status": "AVAILABLE",
  "metadata": {
    "corpora": {
      "<corpus-name>": {
        "size": 150,
        "canonicalCount": 30,
        "totalHits": 4500,
        "sourceDistribution": {"MANUAL": 20, "CONFIRMED": 80, "GENERATED": 50},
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
        "rejections": 1
      }
    },
    "snapshots": [
      {
        "timestamp": "2026-12-14T10:00:00Z",
        "totalVariations": 100,
        "canonicalCount": 25,
        "corpusCoverage": 0.72,
        "promotions": 3,
        "staleCount": 8
      }
    ],
    "promotionVelocity": 2.5
  }
}
```

Three top-level sections in metadata:

- **corpora** — per-corpus health: size, canonical count, total hits, source
  distribution, gaps (under-covered canonicals), staleness count
- **resolution** — per-namespace resolution metrics from `IntentMetrics.snapshot()`
- **snapshots** — historical ring buffer of periodic state captures
- **promotionVelocity** — promotions per hour, derived from snapshot history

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

### Snapshot mechanism

A new `CorpusHealthSnapshotter` `@ApplicationScoped` bean in
intent-normaliser:

- Holds a `LinkedList<HealthSnapshot>` bounded to 168 entries (7 days hourly)
- `@Scheduled(every = "1h")` captures current state
- `snapshots()` returns an unmodifiable copy for the report provider
- Constructor takes `Clock` for deterministic testing

`HealthSnapshot` record:

```java
record HealthSnapshot(
    Instant timestamp,
    int totalVariations,
    int canonicalCount,
    double corpusCoverage,
    long promotions,
    int staleCount
) {}
```

Snapshots aggregate across all corpora and namespaces — the dashboard
shows system-wide health trends.

### Gap detection

A canonical with fewer than N variations is "under-covered." The gap
threshold defaults to 3. Computed by iterating `allCanonicals()` and
checking `variationsOf(canonical).size()`. Returned as a list sorted by
variation count ascending, capped at 20 entries.

### Promotion velocity

Derived from the snapshot ring buffer:
`(currentPromotions - oldestSnapshotPromotions) / hoursBetween`

Returns 0.0 when fewer than 2 snapshots exist.

### Stale count

Calls `staleVariations(corpus, 30)` for each corpus (30-day default
threshold). Returns the total count per corpus. The threshold is
hardcoded in the report — operators who want custom thresholds use
`VariationCorpusApi.staleVariations()` directly.

## Known limitations

**Stats and snapshots are volatile.** Everything resets on restart.
Consistent with `IntentMetrics` and `VariationHitStats` from #1135.
Persistence lands with #1010.

**Source tracking is opt-in.** Existing `register()` callers (auto-promotion
in `TemplateBackedIntentFeedback`, management API in `VariationCorpusService`)
need updating to pass the source string. Until updated, entries register as
`"UNKNOWN"`. This issue updates the callers it touches; external callers in
other repos update on their own schedule.

## Module changes

| Module | Changes |
|--------|---------|
| `platform-api` | `VariationHitStats` gains `String source`. `ManagedVariationCorpus` gains `register(canonical, variations, source)` default overload. |
| `variation-corpus` | `InMemoryManagedVariationCorpus` stores source in `HitRecord`, overrides new `register()` overload. |
| `intent-normaliser` | New `CorpusHealthSnapshotter` (scheduled snapshots). New `CorpusHealthReportProvider` (DomainReportProvider). Update `TemplateBackedIntentFeedback` to pass `"CONFIRMED"` source. |

## Acceptance criteria mapping

| Criterion | Implementation |
|-----------|---------------|
| CorpusHealthReport via DomainReportProvider | `CorpusHealthReportProvider` with `@McpDomain("corpus-health")` |
| Growth tracking | Snapshot ring buffer with totalVariations and canonicalCount per snapshot |
| Coverage | `resolution` section from `IntentMetrics.snapshot()` — `corpusCoverage`, `missRate` |
| Gaps | Per-corpus `gaps` list: canonicals with < 3 variations, sorted ascending |
| Staleness | Per-corpus `staleCount` via `staleVariations(corpus, 30)` |
| Promotion velocity | `promotionVelocity` derived from snapshot history |
| Quality distribution | Per-corpus `sourceDistribution` map from `VariationHitStats.source()` |
| MCP-accessible | Via `DomainReportProvider` — same MCP surface as all domain reports |
| Historical snapshots | `CorpusHealthSnapshotter` ring buffer, 168 entries, hourly |

## Zero-dependency constraints

`VariationHitStats.source` is `String` — no new imports. `ManagedVariationCorpus`
overload uses `String` — no constraint violation.

## References

- `IntentMetrics.java` — resolution counters consumed by report
- `IntentNormaliserReportProvider.java` — existing DomainReportProvider pattern
- `InMemoryManagedVariationCorpus.java` — corpus implementation gaining source tracking
- `VariationCorpusService.java` — management API (staleVariations for stale count)
- `VariationHitStats.java` — record gaining source field
- `ManagedVariationCorpus.java` — SPI gaining register overload
- `TemplateBackedIntentFeedback.java` — auto-promotion caller, needs source="CONFIRMED"
- casehubio/platform#1122 — parent epic
- casehubio/platform#1135 — variation usage stats (prerequisite, provides stats infrastructure)
- casehubio/platform#1010 — persistent corpus (future, makes snapshots durable)
- casehubio/platform#1136 — variation quality scoring (VariationSource enum)
