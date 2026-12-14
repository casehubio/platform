# Variation Usage Stats

**Issue:** casehubio/platform#1135
**Epic:** casehubio/platform#1052 (IntentNormaliser)
**Status:** Design
**Date:** 2026-12-14

## 1. Problem

The variation corpus grows through confirmation feedback, LLM generation,
cross-namespace transfer, and manual import. Operators have no visibility
into which variations are working (matched frequently) and which are dead
weight (never matched). There is no per-variation hit tracking, no miss
rate per intent, and no way to identify dead variations for cleanup.

## 2. Design

### 2.1 Layering

| Module | Concern |
|--------|---------|
| `platform-api` | Extend `VariationDetail` with `hitCount` and `lastHitAt`. Add `deadVariations()` to `VariationCorpusApi`. |
| `variation-corpus` | Per-variation hit tracking in `InMemoryManagedVariationCorpus`. `VariationCorpusService` implements `deadVariations()`. `VariationUsageReportProvider` for DomainReport. |
| `intent-normaliser` | `IntentMetrics` gains per-intent miss tracking. `TemplateBackedIntentNormaliser` records misses. |

### 2.2 VariationDetail Extension (platform-api)

Add two fields to the existing `VariationDetail` record:

```java
public record VariationDetail(
    String surfaceForm,
    VariationSource source,
    Instant createdAt,
    String origin,
    long hitCount,
    Instant lastHitAt
) {
    public VariationDetail {
        Objects.requireNonNull(surfaceForm);
        Objects.requireNonNull(source);
        Objects.requireNonNull(createdAt);
    }
}
```

`lastHitAt` is nullable — null means never matched. All existing
construction sites must be updated to pass the two new fields (0 and
null for newly registered variations).

### 2.3 Per-Variation Hit Tracking (variation-corpus)

`InMemoryManagedVariationCorpus` gains two new maps:

```java
private final ConcurrentHashMap<String, AtomicLong> surfaceHitCount = new ConcurrentHashMap<>();
private final ConcurrentHashMap<String, Instant> surfaceLastHit = new ConcurrentHashMap<>();
```

**In `lookup()`:** After finding a match (returning a non-empty Optional),
increment the hit counter and update last-hit:

```java
surfaceHitCount.computeIfAbsent(surfaceForm, k -> new AtomicLong()).incrementAndGet();
surfaceLastHit.put(surfaceForm, Instant.now());
```

**In `lookupWithTemplates()`:** After finding a literal or template match,
track the hit on the matched surface form (for literals) or the template
pattern (for template matches). For template matches, the hit is tracked
on the `rawPattern` string of the matched `ParsedTemplate`, since the
input text varies but the template is the reusable unit.

**On `remove()` / `removeCanonical()`:** Clean up the hit maps alongside
`surfaceToDetail`.

**In `variationDetailsOf()`:** Populate `hitCount` and `lastHitAt` from
the tracking maps when building `VariationDetail` records:

```java
long hits = surfaceHitCount.getOrDefault(v, new AtomicLong()).get();
Instant lastHit = surfaceLastHit.get(v);
return new VariationDetail(v, detail.source(), detail.createdAt(),
        detail.origin(), hits, lastHit);
```

### 2.4 Per-Intent Miss Tracking (intent-normaliser)

`IntentMetrics` gains:

```java
private final ConcurrentHashMap<String, ConcurrentHashMap<String, AtomicLong>>
    missCounters = new ConcurrentHashMap<>();

public void recordMiss(String namespace) {
    missCounters.computeIfAbsent(namespace, k -> new ConcurrentHashMap<>())
        .computeIfAbsent("_total", k -> new AtomicLong())
        .incrementAndGet();
}
```

Miss tracking is at the namespace level (not per-intent) because at the
point of a miss, the system doesn't know which intent was intended —
the query matched nothing. The `_total` key tracks total misses for the
namespace.

**Coverage score per namespace:** derivable from existing counters:

```
coverage = mechanicalResolves / (mechanicalResolves + llmFallthroughs + misses)
```

Where `mechanicalResolves` already includes template variation matches
(tracked via `recordTemplateMatch`). This is exposed via a new method:

```java
public double coverageScore(String namespace) {
    NamespaceCounters nc = counters.get(namespace);
    if (nc == null) return 0.0;
    long mechanical = nc.mechanicalResolves.get() + nc.templateMatches.get();
    long total = mechanical + nc.llmFallthroughs.get() + missCount(namespace);
    return total == 0 ? 1.0 : (double) mechanical / total;
}

public long missCount(String namespace) {
    var ns = missCounters.get(namespace);
    if (ns == null) return 0;
    AtomicLong total = ns.get("_total");
    return total == null ? 0 : total.get();
}
```

**Recording misses in `TemplateBackedIntentNormaliser.resolve()`:**

In the `Unmatched` and `NearMiss` branches, after `attemptTemplateLookup`
returns null (no template variation match either):

```java
case TemplateMatch.Unmatched u -> {
    var templateResult = attemptTemplateLookup(text, namespace, state);
    if (templateResult != null) yield templateResult;
    metrics.recordMiss(namespace);
    yield new IntentResolution.OutOfScope(text, ...);
}
case TemplateMatch.NearMiss n -> {
    var templateResult = attemptTemplateLookup(text, namespace, state);
    if (templateResult != null) yield templateResult;
    metrics.recordMiss(namespace);
    yield new IntentResolution.Unresolved(text);
}
```

### 2.5 Dead Variation API (platform-api + variation-corpus)

New default method on `VariationCorpusApi`:

```java
@PlatformQuery("List dead variations with zero hits past threshold")
default List<VariationDetail> deadVariations(String corpus,
        Optional<Integer> thresholdDays) {
    return List.of();
}
```

Implementation in `VariationCorpusService`:

```java
@Override
public List<VariationDetail> deadVariations(String corpus,
        Optional<Integer> thresholdDays) {
    ManagedVariationCorpus c = resolveOrThrow(corpus);
    int threshold = thresholdDays.orElse(30);
    Instant cutoff = Instant.now().minus(threshold, java.time.temporal.ChronoUnit.DAYS);
    return c.allCanonicals().stream()
        .flatMap(can -> c.variationDetailsOf(can).stream())
        .filter(d -> d.hitCount() == 0 && d.createdAt().isBefore(cutoff))
        .sorted(Comparator.comparing(VariationDetail::createdAt))
        .toList();
}
```

Default threshold: 30 days. Variations created less than N days ago are
too young to judge.

### 2.6 DomainReport Provider (variation-corpus)

`VariationUsageReportProvider` implements `DomainReportProvider` for
the `"variation-corpus"` domain:

```java
@ApplicationScoped
public class VariationUsageReportProvider implements DomainReportProvider {
    @Inject VariationCorpusRegistry registry;
    @Inject IntentMetrics metrics;

    @Override
    public DomainReport report(String domain) {
        // Aggregate per-namespace: total variations, total hits,
        // dead count (zero hits, older than 30 days), coverage score
    }
}
```

The report includes per-namespace stats as `ProviderReport` entries
within the `DomainReport.providers` map.

## 3. API Changes Summary

### platform-api — modified types

| Type | Change |
|------|--------|
| `VariationDetail` | +2 fields: `long hitCount`, `Instant lastHitAt` |
| `VariationCorpusApi` | +1 default method: `deadVariations(String, Optional<Integer>)` |

### variation-corpus — modified types

| Type | Change |
|------|--------|
| `InMemoryManagedVariationCorpus` | +surfaceHitCount, +surfaceLastHit maps; lookup/lookupWithTemplates increment on match; variationDetailsOf populates usage fields |
| `VariationCorpusService` | implements `deadVariations()` |

### variation-corpus — new types

| Type | Kind |
|------|------|
| `VariationUsageReportProvider` | `@ApplicationScoped` `DomainReportProvider` |

### intent-normaliser — modified types

| Type | Change |
|------|--------|
| `IntentMetrics` | +missCounters map, +recordMiss(), +missCount(), +coverageScore() |
| `TemplateBackedIntentNormaliser` | records miss on Unmatched/NearMiss with no template fallback |

## 4. What This Issue Does NOT Do

- **Persistent usage stats** — hit counts and last-hit timestamps live
  in memory. Persistence requires a JPA-backed `ManagedVariationCorpus`
  implementation, which is a separate concern.
- **Auto-removal of dead variations** — the report identifies them;
  operators remove via the management API (#1134).
- **Per-intent miss breakdown** — misses are tracked at namespace level
  because the system doesn't know which intent was intended when nothing
  matches.

## 5. Testing

- Unit tests for `InMemoryManagedVariationCorpus` hit tracking — verify
  hit count increments on literal and template matches, last-hit updates,
  cleanup on remove
- Unit tests for `IntentMetrics.recordMiss()` and `coverageScore()`
- Unit test for `VariationCorpusService.deadVariations()` — verify
  threshold filtering, age cutoff
- Unit test for `TemplateBackedIntentNormaliser` — verify miss recording
  on Unmatched/NearMiss outcomes
- Unit test for `VariationUsageReportProvider` — verify DomainReport
  aggregation

## References

- D1–D5 in `docs/specs/issue-1135-variation-usage-stats/decisions.md`
- `InMemoryManagedVariationCorpus.java` — lookup hot path
- `IntentMetrics.java` — existing AtomicLong counter pattern
- `VariationDetail.java` — record from #1134
- `VariationCorpusApi.java` — extended in #1134
- `DomainReportProvider.java` — MCP reporting SPI
- `TemplateBackedIntentNormaliser.java:60-78` — resolve switch
- #1134 — variation corpus management API (prerequisite)
- #1124 — promotion metrics (complementary reporting)
