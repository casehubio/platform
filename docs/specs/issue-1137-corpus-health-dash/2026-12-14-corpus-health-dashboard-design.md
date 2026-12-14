# Corpus Health Dashboard Design

**Issue:** casehubio/platform#1137
**Date:** 2026-12-14

## Overview

A `CorpusHealthReportProvider` that surfaces six health metrics for the
variation corpus: growth, coverage, gaps, staleness, promotion velocity,
and quality distribution. Delivered as a `DomainReportProvider` under
`@McpDomain("corpus-health")`, MCP-accessible via the existing domain
report infrastructure.

## Decisions

- **D1 — Historical data:** Derive history from timestamped data
  (`VariationDetail.createdAt`, `lastHitAt`) rather than introducing a
  persistent snapshot store. Growth curves and staleness are computed from
  existing timestamps. Promotion velocity uses `IntentMetrics` counters
  as point-in-time values.

- **D2 — Provider structure:** New `CorpusHealthReportProvider` with its
  own `@McpDomain("corpus-health")` in the `intent-normaliser` module.
  Keeps health metrics separate from the existing usage report
  (`VariationUsageReportProvider`) and normaliser report
  (`IntentNormaliserReportProvider`).

## Architecture

### New class

`CorpusHealthReportProvider` in `intent-normaliser` module:

```
intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/CorpusHealthReportProvider.java
```

- `@McpDomain("corpus-health")`
- `@ApplicationScoped`
- Implements `DomainReportProvider`
- Injects `VariationCorpusRegistry` and `IntentMetrics`

### Dependencies

- `VariationCorpusRegistry` — discovers all corpora, iterates canonicals
  and variation details
- `IntentMetrics` — coverage scores, promotion/rejection counters,
  namespace enumeration

No new SPIs, no new storage, no new modules.

## Report structure

`report("corpus-health")` returns a `DomainReport` with:

- **`providers`** — one `ProviderReport` per corpus (from
  `VariationCorpusRegistry.discover()`), each carrying per-corpus summary
  stats (size, totalHits, deadCount).

- **`metadata`** — the six health metric sections below.

### 1. Growth

Per-corpus map of daily variation counts. Computed by iterating all
canonicals, collecting `VariationDetail.createdAt()`, and grouping by
`LocalDate` (UTC).

```json
{
  "growth": {
    "household": {
      "daily": {"2026-12-01": 5, "2026-12-02": 3, ...},
      "newLast7d": 12,
      "newLast30d": 45
    }
  }
}
```

### 2. Coverage

Per-namespace mechanical resolution rate from
`IntentMetrics.coverageScore()`, with raw counts from
`IntentMetrics.snapshot()`.

```json
{
  "coverage": {
    "household": {
      "score": 0.85,
      "mechanicalResolves": 170,
      "llmFallthroughs": 20,
      "misses": 10
    }
  }
}
```

### 3. Gaps

Per-corpus list of canonicals with fewer than 3 variations
(under-covered intents).

```json
{
  "gaps": {
    "household": [
      {"canonical": "turn-off-lights", "variationCount": 1},
      {"canonical": "set-alarm", "variationCount": 2}
    ]
  }
}
```

The threshold (3) is a constant in the provider. If it needs to become
configurable later, it can be extracted to a config property.

### 4. Staleness

Per-corpus list of canonicals where all variations have `lastHitAt`
older than 30 days or null (never hit).

```json
{
  "staleness": {
    "household": [
      {"canonical": "open-garage", "variationCount": 4, "lastHitAt": "2026-11-01T..."},
      {"canonical": "water-plants", "variationCount": 2, "lastHitAt": null}
    ]
  }
}
```

The threshold (30 days) is a constant in the provider.

### 5. Promotion velocity

Per-namespace promotion and rejection counts from
`IntentMetrics.snapshot()`. Point-in-time counters since JVM startup.

```json
{
  "promotionVelocity": {
    "household": {
      "promotions": 42,
      "rejections": 5
    }
  }
}
```

### 6. Quality distribution

Per-corpus breakdown of variations by `VariationSource` enum.

```json
{
  "qualityDistribution": {
    "household": {
      "MANUAL": 20,
      "CONFIRMED": 35,
      "GENERATED": 50,
      "TRANSFERRED": 10,
      "IMPORTED": 5,
      "total": 120
    }
  }
}
```

## Testing

Unit test: `CorpusHealthReportProviderTest` in `intent-normaliser`
module's test sources.

- Create `InMemoryManagedVariationCorpus` with known data:
  - Variations at specific `createdAt` dates across multiple days
  - Mix of `VariationSource` values
  - Variations with and without hits, some with old `lastHitAt`
  - Some canonicals with few variations (gap detection)
- Stub `IntentMetrics` with recorded events for coverage and promotions
- Assert each section of the returned `DomainReport.metadata()`:
  - Growth daily counts and roll-ups
  - Coverage scores match expected ratios
  - Gap list contains only under-covered canonicals
  - Staleness list contains only stale canonicals
  - Promotion velocity matches recorded events
  - Quality distribution counts match source breakdown

## References

- `DomainReportProvider.java` — SPI interface
- `DomainReport.java` — return type (record: domain, status, providers, metadata)
- `VariationUsageReportProvider.java` — existing pattern to follow
- `IntentNormaliserReportProvider.java` — existing pattern to follow
- `IntentMetrics.java` — coverage and promotion counters
- `VariationDetail.java` — createdAt, source, hitCount, lastHitAt
- `VariationSource.java` — enum: MANUAL, CONFIRMED, GENERATED, TRANSFERRED, IMPORTED
- `ManagedVariationCorpus.java` — allCanonicals(), variationDetailsOf()
- `VariationCorpusRegistry.java` — discover() for corpus enumeration
- casehubio/platform#1137 — issue
- casehubio/platform#1124 — promotion metrics (dependency, already landed)
- casehubio/platform#1135 — variation usage stats (dependency, already landed)
