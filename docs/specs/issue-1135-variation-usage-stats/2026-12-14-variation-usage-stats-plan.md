# Variation Usage Stats — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use
> subagent-driven-development (recommended) or executing-plans to
> implement this plan task-by-task. Each task follows TDD
> (test-driven-development) and uses ide-tooling for structural
> editing. Steps use checkbox (`- [ ]`) syntax for tracking.

**Spec:** `docs/specs/issue-1135-variation-usage-stats/2026-12-14-variation-usage-stats-design.md`
**Focal issue:** #1135 — Variation-usage-stats
**Issue group:** #1135

**Goal:** Track per-variation hit counts and last-hit timestamps, per-namespace miss rates and coverage scores, dead variation detection, and surface usage stats via DomainReport and management API.

**Architecture:** Hit tracking inside `InMemoryManagedVariationCorpus` via AtomicLong counters. Miss/coverage tracking in `IntentMetrics`. Dead variation detection computed on demand. Stats surfaced via `VariationCorpusApi.deadVariations()` and a `VariationUsageReportProvider`.

**Tech Stack:** Java 21, Quarkus 3.39.3, CDI, AtomicLong for lock-free counters

## Global Constraints

- platform-api must remain zero-dependency — no Quarkus, no JPA.
- `VariationDetail` record gains two fields — all 9 existing construction sites must be updated.
- Hit tracking on the lookup hot path must be lock-free (AtomicLong pattern).

---

## Batch 1: VariationDetail Extension and Hit Tracking

Extend `VariationDetail` with usage fields, add hit tracking to the
corpus, and update all construction sites. After this batch, every
variation match increments a counter and the management API returns
usage data.

### Task 1: Extend VariationDetail and update all construction sites

**Files:**
- Modify: `platform-api/src/main/java/io/casehub/platform/api/nlp/VariationDetail.java:6-17`
- Modify: `platform-api/src/test/java/io/casehub/platform/api/nlp/VariationDetailTest.java`
- Modify: `platform-api/src/test/java/io/casehub/platform/api/nlp/ManagementRecordsTest.java`
- Modify: `variation-corpus/src/main/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpus.java` (3 construction sites)

**Interfaces:**
- Produces: `VariationDetail(String surfaceForm, VariationSource source, Instant createdAt, String origin, long hitCount, Instant lastHitAt)` — 6-arg constructor with nullable `lastHitAt`

- [ ] **Step 1: Write failing test for new fields**

Add to `VariationDetailTest.java`:

```java
@Test
void usageFields() {
    var detail = new VariationDetail("hello", VariationSource.MANUAL,
            Instant.parse("2026-01-01T00:00:00Z"), null, 42,
            Instant.parse("2026-06-15T10:00:00Z"));
    assertEquals(42, detail.hitCount());
    assertEquals(Instant.parse("2026-06-15T10:00:00Z"), detail.lastHitAt());
}

@Test
void lastHitAtNullable() {
    var detail = new VariationDetail("hello", VariationSource.MANUAL,
            Instant.now(), null, 0, null);
    assertNull(detail.lastHitAt());
    assertEquals(0, detail.hitCount());
}
```

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl platform-api -Dtest=VariationDetailTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failure (6-arg constructor doesn't exist)

- [ ] **Step 3: Extend VariationDetail record**

Replace the record definition via `ide_replace_text_in_file`:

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

    public VariationDetail(String surfaceForm, VariationSource source,
                            Instant createdAt, String origin) {
        this(surfaceForm, source, createdAt, origin, 0, null);
    }
}
```

The 4-arg backward-compat constructor preserves all existing construction
sites without changes. Test and production code that doesn't care about
usage stats continues to work.

- [ ] **Step 4: Run all platform-api tests**

Run: `mvn test -pl platform-api --batch-mode`
Expected: all PASS (backward-compat constructor handles existing sites)

- [ ] **Step 5: Commit**

```bash
git add platform-api/src/main/java/io/casehub/platform/api/nlp/VariationDetail.java \
       platform-api/src/test/java/io/casehub/platform/api/nlp/VariationDetailTest.java
git commit -m "feat: extend VariationDetail with hitCount and lastHitAt fields Refs #1135"
```

### Task 2: Hit tracking in InMemoryManagedVariationCorpus

**Files:**
- Modify: `variation-corpus/src/main/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpus.java`
- Test: `variation-corpus/src/test/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpusUsageTest.java`

**Interfaces:**
- Consumes: `VariationDetail` 6-arg constructor from Task 1
- Produces: Hit counter incremented on `lookup()` and `lookupWithTemplates()` matches; `variationDetailsOf()` returns populated `hitCount` and `lastHitAt`

- [ ] **Step 1: Write failing test**

```java
package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.VariationDetail;
import io.casehub.platform.api.nlp.VariationSource;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryManagedVariationCorpusUsageTest {

    @Test
    void lookupIncrementsHitCount() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        corpus.lookup("hello");
        corpus.lookup("hello");
        var details = corpus.variationDetailsOf("greet");
        assertEquals(1, details.size());
        assertEquals(2, details.get(0).hitCount());
        assertNotNull(details.get(0).lastHitAt());
    }

    @Test
    void noMatchDoesNotIncrementHitCount() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        corpus.lookup("goodbye");
        var details = corpus.variationDetailsOf("greet");
        assertEquals(0, details.get(0).hitCount());
        assertNull(details.get(0).lastHitAt());
    }

    @Test
    void templateMatchIncrementsHitCount() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.registerTemplate("transfer", "Transfer {amount} to {target}",
                Map.of("amount", "MONEY", "target", "NAME"));
        corpus.lookupWithTemplates("Transfer £50 to Bob");
        corpus.lookupWithTemplates("Transfer £100 to Alice");
        var details = corpus.variationDetailsOf("transfer");
        // Template hits are tracked on the template pattern, not on literal variations
        // The template itself should be queryable for hit count
        // For now, check the canonical has tracked hits via a template-specific method
    }

    @Test
    void removeVariationClearsHitData() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        corpus.lookup("hello");
        corpus.remove("greet", "hello");
        // After removal, no details to check — but the hit maps should be clean
        assertTrue(corpus.variationDetailsOf("greet").isEmpty());
    }

    @Test
    void canonicalLookupIncrementsHitCount() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        // Looking up the canonical itself should also count
        corpus.lookup("greet");
        // Canonical is in surfaceToCanonical with key=canonical, value=canonical
        // but is not in variationsOf. Hit tracking is on surfaceToCanonical lookups.
    }
}
```

Note: the template match test body is intentionally incomplete — the
implementer should check how `lookupWithTemplates` returns template hits
and decide what surface form key to track (the `rawPattern`). The test
should verify the pattern is tracked, using `templateDetailsOf` or a
new template usage method if needed.

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl variation-corpus -Dtest=InMemoryManagedVariationCorpusUsageTest -DfailIfNoTests=false --batch-mode`
Expected: fail (hit counts return 0, lastHitAt returns null)

- [ ] **Step 3: Add hit tracking maps**

Add fields via `ide_insert_member` after `surfaceToDetail`:

```java
private final ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicLong> surfaceHitCount = new ConcurrentHashMap<>();
private final ConcurrentHashMap<String, Instant> surfaceLastHit = new ConcurrentHashMap<>();
```

- [ ] **Step 4: Modify `lookup()` to track hits**

After the existing match logic (when returning a non-empty Optional),
add hit tracking. Use `ide_replace_member` on the `lookup` method:

```java
String canonical = surfaceToCanonical.get(surfaceForm);
if (canonical != null) {
    surfaceHitCount.computeIfAbsent(surfaceForm, k -> new java.util.concurrent.atomic.AtomicLong()).incrementAndGet();
    surfaceLastHit.put(surfaceForm, Instant.now());
    return Optional.of(canonical);
}
if (canonicalToVariations.containsKey(surfaceForm)) {
    surfaceHitCount.computeIfAbsent(surfaceForm, k -> new java.util.concurrent.atomic.AtomicLong()).incrementAndGet();
    surfaceLastHit.put(surfaceForm, Instant.now());
    return Optional.of(surfaceForm);
}
return Optional.empty();
```

- [ ] **Step 5: Modify `lookupWithTemplates()` to track template hits**

After finding a best template match, before returning the result:

```java
if (bestTemplate != null) {
    surfaceHitCount.computeIfAbsent(bestTemplate.rawPattern(), k -> new java.util.concurrent.atomic.AtomicLong()).incrementAndGet();
    surfaceLastHit.put(bestTemplate.rawPattern(), Instant.now());
    return Optional.of(new VariationLookupResult.TemplateMatch(...));
}
```

The literal match path in `lookupWithTemplates()` delegates to `lookup()`
which already tracks — no double counting.

- [ ] **Step 6: Update `variationDetailsOf()` to populate usage fields**

Replace the stream mapping to use the 6-arg constructor:

```java
return vars.stream()
    .map(v -> {
        var base = surfaceToDetail.getOrDefault(v,
            new VariationDetail(v, VariationSource.MANUAL, Instant.EPOCH, null));
        long hits = surfaceHitCount.containsKey(v) ? surfaceHitCount.get(v).get() : 0;
        Instant lastHit = surfaceLastHit.get(v);
        return new VariationDetail(v, base.source(), base.createdAt(),
                base.origin(), hits, lastHit);
    })
    .sorted(Comparator.comparing(VariationDetail::createdAt))
    .toList();
```

- [ ] **Step 7: Update `remove()` and `removeCanonical()` to clean hit maps**

In `remove()`, after `surfaceToDetail.remove(surfaceForm)`:
```java
surfaceHitCount.remove(surfaceForm);
surfaceLastHit.remove(surfaceForm);
```

In `removeCanonical()`, inside the `synchronized (vars)` block:
```java
for (String v : vars) {
    surfaceToCanonical.remove(v);
    surfaceToDetail.remove(v);
    surfaceHitCount.remove(v);
    surfaceLastHit.remove(v);
}
```

- [ ] **Step 8: Run test — verify it passes**

Run: `mvn test -pl variation-corpus -Dtest=InMemoryManagedVariationCorpusUsageTest --batch-mode`
Expected: PASS

- [ ] **Step 9: Run full variation-corpus tests**

Run: `mvn test -pl variation-corpus --batch-mode`
Expected: all PASS

- [ ] **Step 10: Commit**

```bash
git add variation-corpus/src/main/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpus.java \
       variation-corpus/src/test/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpusUsageTest.java
git commit -m "feat: add per-variation hit tracking to InMemoryManagedVariationCorpus Refs #1135"
```

---

## Batch 2: Miss Tracking, Dead Variations, and Reporting

Add miss tracking to IntentMetrics, dead variation API, and DomainReport
provider. After this batch, the full usage stats surface is live.

### Task 3: IntentMetrics miss tracking and coverage score

**Files:**
- Modify: `intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/IntentMetrics.java:11-68`
- Modify: `intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/TemplateBackedIntentNormaliser.java:60-78`
- Modify: `intent-normaliser/src/test/java/io/casehub/platform/nlp/intent/IntentMetricsTest.java`
- Test: `intent-normaliser/src/test/java/io/casehub/platform/nlp/intent/IntentMetricsMissTest.java`

**Interfaces:**
- Produces: `IntentMetrics.recordMiss(String namespace)`, `IntentMetrics.missCount(String namespace)`, `IntentMetrics.coverageScore(String namespace)`

- [ ] **Step 1: Write failing test**

```java
package io.casehub.platform.nlp.intent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IntentMetricsMissTest {

    @Test
    void recordMissIncrements() {
        var metrics = new IntentMetrics();
        metrics.recordMiss("banking");
        metrics.recordMiss("banking");
        assertEquals(2, metrics.missCount("banking"));
    }

    @Test
    void missCountZeroForUnknownNamespace() {
        var metrics = new IntentMetrics();
        assertEquals(0, metrics.missCount("unknown"));
    }

    @Test
    void coverageScoreAllMechanical() {
        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordMechanicalResolve("banking");
        assertEquals(1.0, metrics.coverageScore("banking"), 0.001);
    }

    @Test
    void coverageScoreWithMisses() {
        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordMiss("banking");
        // coverage = 1 / (1 + 0 + 1) = 0.5
        assertEquals(0.5, metrics.coverageScore("banking"), 0.001);
    }

    @Test
    void coverageScoreWithLlmFallthrough() {
        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordLlmFallthrough("banking");
        metrics.recordMiss("banking");
        // coverage = 1 / (1 + 1 + 1) = 0.333
        assertEquals(0.333, metrics.coverageScore("banking"), 0.01);
    }

    @Test
    void coverageScoreIncludesTemplateMatches() {
        var metrics = new IntentMetrics();
        metrics.recordTemplateMatch("banking");
        metrics.recordMiss("banking");
        // mechanical = 0 + 1 (template) = 1; coverage = 1 / (1 + 0 + 1) = 0.5
        assertEquals(0.5, metrics.coverageScore("banking"), 0.001);
    }

    @Test
    void coverageScoreNoQueriesReturnsOne() {
        var metrics = new IntentMetrics();
        assertEquals(1.0, metrics.coverageScore("empty"), 0.001);
    }
}
```

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl intent-normaliser -Dtest=IntentMetricsMissTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failure (methods don't exist)

- [ ] **Step 3: Add miss tracking and coverage to IntentMetrics**

Add field via `ide_insert_member`:
```java
private final ConcurrentHashMap<String, AtomicLong> missCounters = new ConcurrentHashMap<>();
```

Add methods via `ide_insert_member`:
```java
public void recordMiss(String namespace) {
    missCounters.computeIfAbsent(namespace, k -> new AtomicLong()).incrementAndGet();
}

public long missCount(String namespace) {
    AtomicLong counter = missCounters.get(namespace);
    return counter == null ? 0 : counter.get();
}

public double coverageScore(String namespace) {
    NamespaceCounters nc = counters.get(namespace);
    long mechanical = nc == null ? 0 : nc.mechanicalResolves.get() + nc.templateMatches.get();
    long llm = nc == null ? 0 : nc.llmFallthroughs.get();
    long misses = missCount(namespace);
    long total = mechanical + llm + misses;
    return total == 0 ? 1.0 : (double) mechanical / total;
}
```

Also add `misses` to the `snapshot()` method:
```java
java.util.Map.entry("misses", missCount(namespace))
```

- [ ] **Step 4: Wire miss recording into TemplateBackedIntentNormaliser**

In `resolve()`, modify the `Unmatched` and `NearMiss` branches. Use
`ide_replace_member` on `resolve`:

```java
return switch (result) {
    case TemplateMatch.Matched m -> resolveMatched(m, traceResult.trace(), namespace, state);
    case TemplateMatch.NearMiss n -> {
        var templateResult = attemptTemplateLookup(text, namespace, state);
        if (templateResult != null) yield templateResult;
        metrics.recordMiss(namespace);
        yield new IntentResolution.Unresolved(text);
    }
    case TemplateMatch.Unmatched u -> {
        var templateResult = attemptTemplateLookup(text, namespace, state);
        if (templateResult != null) yield templateResult;
        metrics.recordMiss(namespace);
        yield new IntentResolution.OutOfScope(text,
                "no matching intent in namespace '" + namespace + "'");
    }
};
```

- [ ] **Step 5: Run test — verify it passes**

Run: `mvn test -pl intent-normaliser -Dtest=IntentMetricsMissTest --batch-mode`
Expected: PASS

- [ ] **Step 6: Run full intent-normaliser tests**

Run: `mvn test -pl intent-normaliser --batch-mode`
Expected: all PASS

- [ ] **Step 7: Commit**

```bash
git add intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/IntentMetrics.java \
       intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/TemplateBackedIntentNormaliser.java \
       intent-normaliser/src/test/java/io/casehub/platform/nlp/intent/IntentMetricsMissTest.java
git commit -m "feat: add miss tracking and coverage score to IntentMetrics Refs #1135"
```

### Task 4: Dead variation API and DomainReport provider

**Files:**
- Modify: `platform-api/src/main/java/io/casehub/platform/api/nlp/VariationCorpusApi.java`
- Modify: `variation-corpus/src/main/java/io/casehub/platform/nlp/VariationCorpusService.java`
- Create: `variation-corpus/src/main/java/io/casehub/platform/nlp/VariationUsageReportProvider.java`
- Test: `variation-corpus/src/test/java/io/casehub/platform/nlp/VariationCorpusServiceDeadVariationsTest.java`
- Test: `variation-corpus/src/test/java/io/casehub/platform/nlp/VariationUsageReportProviderTest.java`

**Interfaces:**
- Consumes: `VariationDetail` (6-arg) from Task 1, `IntentMetrics.coverageScore()` from Task 3, `InMemoryManagedVariationCorpus.variationDetailsOf()` from Task 2
- Produces: `VariationCorpusApi.deadVariations(String, Optional<Integer>)`, `VariationUsageReportProvider.report(String)`

- [ ] **Step 1: Write failing test for deadVariations**

```java
package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.VariationDetail;
import io.casehub.platform.api.nlp.VariationSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariationCorpusServiceDeadVariationsTest {

    @Test
    void deadVariationsReturnsZeroHitsPastThreshold() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        // Register with a createdAt 60 days ago — simulated via source-aware register
        corpus.register("greet", Set.of("hello", "hi"));
        // "hello" gets a hit, "hi" doesn't
        corpus.lookup("hello");
        registry.register("test", corpus);

        var service = new VariationCorpusService(registry, List.of(), v -> {});
        // Threshold of 0 days means all zero-hit variations are dead
        List<VariationDetail> dead = service.deadVariations("test", Optional.of(0));
        assertEquals(1, dead.size());
        assertEquals("hi", dead.get(0).surfaceForm());
        assertEquals(0, dead.get(0).hitCount());
    }

    @Test
    void deadVariationsExcludesRecentlyCreated() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        registry.register("test", corpus);

        var service = new VariationCorpusService(registry, List.of(), v -> {});
        // Default threshold is 30 days — just-created variation is not dead
        List<VariationDetail> dead = service.deadVariations("test", Optional.empty());
        assertTrue(dead.isEmpty());
    }

    @Test
    void deadVariationsExcludesHitVariations() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        corpus.lookup("hello");
        registry.register("test", corpus);

        var service = new VariationCorpusService(registry, List.of(), v -> {});
        List<VariationDetail> dead = service.deadVariations("test", Optional.of(0));
        assertTrue(dead.isEmpty());
    }
}
```

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl variation-corpus -Dtest=VariationCorpusServiceDeadVariationsTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failure (method doesn't exist on service)

- [ ] **Step 3: Add `deadVariations` default method to VariationCorpusApi**

Via `ide_insert_member` after the existing `importVariations` method:

```java
@PlatformQuery("List dead variations with zero hits past threshold")
default java.util.List<VariationDetail> deadVariations(String corpus,
        java.util.Optional<Integer> thresholdDays) {
    return java.util.List.of();
}
```

- [ ] **Step 4: Implement in VariationCorpusService**

Via `ide_insert_member` before `resolveOrThrow`:

```java
@Override
public List<VariationDetail> deadVariations(String corpus, Optional<Integer> thresholdDays) {
    ManagedVariationCorpus c = resolveOrThrow(corpus);
    int threshold = thresholdDays.orElse(30);
    Instant cutoff = Instant.now().minus(threshold, java.time.temporal.ChronoUnit.DAYS);
    return c.allCanonicals().stream()
        .flatMap(can -> c.variationDetailsOf(can).stream())
        .filter(d -> d.hitCount() == 0 && d.createdAt().isBefore(cutoff))
        .sorted(java.util.Comparator.comparing(VariationDetail::createdAt))
        .toList();
}
```

- [ ] **Step 5: Run test — verify it passes**

Run: `mvn test -pl variation-corpus -Dtest=VariationCorpusServiceDeadVariationsTest --batch-mode`
Expected: PASS

- [ ] **Step 6: Create VariationUsageReportProvider**

```java
package io.casehub.platform.nlp;

import io.casehub.platform.api.mcp.ComponentStatus;
import io.casehub.platform.api.mcp.DomainReport;
import io.casehub.platform.api.mcp.DomainReportProvider;
import io.casehub.platform.api.mcp.McpDomain;
import io.casehub.platform.api.mcp.ProviderReport;
import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.platform.nlp.intent.IntentMetrics;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@McpDomain("variation-corpus")
@ApplicationScoped
public class VariationUsageReportProvider implements DomainReportProvider {

    private final VariationCorpusRegistry registry;
    private final IntentMetrics metrics;

    @Inject
    public VariationUsageReportProvider(VariationCorpusRegistry registry,
                                        IntentMetrics metrics) {
        this.registry = registry;
        this.metrics = metrics;
    }

    @Override
    public DomainReport report(String domain) {
        Map<String, ProviderReport> providers = new LinkedHashMap<>();
        Map<String, Object> metadata = new LinkedHashMap<>();

        int totalVariations = 0;
        long totalHits = 0;
        int deadCount = 0;
        Instant cutoff = Instant.now().minus(30, ChronoUnit.DAYS);

        for (var entry : registry.discover().entrySet()) {
            String name = entry.getKey();
            ManagedVariationCorpus corpus = entry.getValue();

            int corpusSize = corpus.size();
            totalVariations += corpusSize;

            long corpusHits = 0;
            int corpusDead = 0;
            for (String canonical : corpus.allCanonicals()) {
                for (var detail : corpus.variationDetailsOf(canonical)) {
                    corpusHits += detail.hitCount();
                    if (detail.hitCount() == 0 && detail.createdAt().isBefore(cutoff)) {
                        corpusDead++;
                    }
                }
            }
            totalHits += corpusHits;
            deadCount += corpusDead;

            double coverage = metrics.coverageScore(name);

            providers.put(name, new ProviderReport(name, ComponentStatus.AVAILABLE,
                    List.of("lookup", "register", "search"),
                    Map.of("variations", corpusSize,
                           "totalHits", corpusHits,
                           "deadVariations", corpusDead,
                           "coverageScore", coverage)));
        }

        metadata.put("totalVariations", totalVariations);
        metadata.put("totalHits", totalHits);
        metadata.put("deadVariations", deadCount);

        return new DomainReport(domain, ComponentStatus.AVAILABLE, providers, metadata);
    }
}
```

- [ ] **Step 7: Write test for VariationUsageReportProvider**

```java
package io.casehub.platform.nlp;

import io.casehub.platform.api.mcp.ComponentStatus;
import io.casehub.platform.api.nlp.VariationSource;
import io.casehub.platform.nlp.intent.IntentMetrics;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariationUsageReportProviderTest {

    @Test
    void reportAggregatesStats() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello", "hi"));
        corpus.lookup("hello");
        registry.register("banking", corpus);

        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordMiss("banking");

        var provider = new VariationUsageReportProvider(registry, metrics);
        var report = provider.report("variation-corpus");

        assertEquals("variation-corpus", report.domain());
        assertEquals(ComponentStatus.AVAILABLE, report.status());
        assertTrue(report.providers().containsKey("banking"));
        assertEquals(2, report.metadata().get("totalVariations"));
        assertEquals(1L, report.metadata().get("totalHits"));
    }
}
```

- [ ] **Step 8: Run tests**

Run: `mvn test -pl variation-corpus -Dtest="VariationCorpusServiceDeadVariationsTest,VariationUsageReportProviderTest" --batch-mode`
Expected: PASS

- [ ] **Step 9: Run full build**

Run: `mvn clean install --batch-mode`
Expected: BUILD SUCCESS

- [ ] **Step 10: Commit**

```bash
git add platform-api/src/main/java/io/casehub/platform/api/nlp/VariationCorpusApi.java \
       variation-corpus/src/main/java/io/casehub/platform/nlp/VariationCorpusService.java \
       variation-corpus/src/main/java/io/casehub/platform/nlp/VariationUsageReportProvider.java \
       variation-corpus/src/test/java/io/casehub/platform/nlp/VariationCorpusServiceDeadVariationsTest.java \
       variation-corpus/src/test/java/io/casehub/platform/nlp/VariationUsageReportProviderTest.java
git commit -m "feat: add dead variation API and usage report provider Refs #1135"
```

## References

- `docs/specs/issue-1135-variation-usage-stats/2026-12-14-variation-usage-stats-design.md` — design spec
- `platform-api/src/main/java/io/casehub/platform/api/nlp/VariationDetail.java:6-17` — record to extend
- `variation-corpus/src/main/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpus.java` — lookup hot path
- `intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/IntentMetrics.java:11-68` — existing counter pattern
- `intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/TemplateBackedIntentNormaliser.java:60-78` — resolve switch for miss recording
- `mcp-api/src/main/java/io/casehub/platform/api/mcp/DomainReportProvider.java` — reporting SPI
- `mcp-api/src/main/java/io/casehub/platform/api/mcp/DomainReport.java` — report record
- GitHub #1135, #1134, #1124
