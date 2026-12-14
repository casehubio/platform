# Variation Corpus Management API — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use
> subagent-driven-development (recommended) or executing-plans to
> implement this plan task-by-task. Each task follows TDD
> (test-driven-development) and uses ide-tooling for structural
> editing. Steps use checkbox (`- [ ]`) syntax for tracking.

**Spec:** `docs/specs/issue-1134-variation-corpus-mgmt-api/2026-12-14-variation-corpus-management-api-design.md`
**Focal issue:** #1134 — Variation-corpus-management-API
**Issue group:** #1134

**Goal:** Extend the variation corpus management surface with provenance
metadata, template management, bulk import, and a pluggable approval SPI.

**Architecture:** New zero-dependency types in platform-api (enum, records,
SPI interface). `@DefaultBean` no-op handler in platform-core. Enriched
in-memory corpus and service implementation in variation-corpus. Approval
routing in template-registry-llm registration paths.

**Tech Stack:** Java 21, Quarkus 3.39.3, CDI

## Global Constraints

- platform-api must remain zero-dependency — no Quarkus, no JPA, no
  casehubio imports. Pure Java only.
- All new default methods on existing interfaces must have no-op default
  bodies for backward compatibility.
- `NamespaceMatchConfig` is a record in template-registry-api — adding a
  field requires updating all construction sites and tests.

---

## Batch 1: Platform-API Types

New types and SPI extensions in platform-api. After this batch, all
interfaces and records exist, the project compiles, and downstream
batches can code against them.

### Task 1: VariationSource enum and VariationDetail record

**Files:**
- Create: `platform-api/src/main/java/io/casehub/platform/api/nlp/VariationSource.java`
- Create: `platform-api/src/main/java/io/casehub/platform/api/nlp/VariationDetail.java`
- Test: `platform-api/src/test/java/io/casehub/platform/api/nlp/VariationDetailTest.java`

**Interfaces:**
- Produces: `VariationSource` enum with 5 values; `VariationDetail(String surfaceForm, VariationSource source, Instant createdAt, String origin)` record

- [ ] **Step 1: Write failing test for VariationDetail**

```java
package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class VariationDetailTest {

    @Test
    void recordFields() {
        var detail = new VariationDetail("hello world", VariationSource.MANUAL,
                Instant.parse("2026-01-01T00:00:00Z"), null);
        assertEquals("hello world", detail.surfaceForm());
        assertEquals(VariationSource.MANUAL, detail.source());
        assertNull(detail.origin());
    }

    @Test
    void nullSurfaceFormThrows() {
        assertThrows(NullPointerException.class, () ->
            new VariationDetail(null, VariationSource.MANUAL, Instant.now(), null));
    }

    @Test
    void nullSourceThrows() {
        assertThrows(NullPointerException.class, () ->
            new VariationDetail("hello", null, Instant.now(), null));
    }

    @Test
    void nullCreatedAtThrows() {
        assertThrows(NullPointerException.class, () ->
            new VariationDetail("hello", VariationSource.MANUAL, null, null));
    }

    @Test
    void allSourceValues() {
        assertEquals(5, VariationSource.values().length);
        assertNotNull(VariationSource.valueOf("CONFIRMED"));
        assertNotNull(VariationSource.valueOf("GENERATED"));
        assertNotNull(VariationSource.valueOf("TRANSFERRED"));
        assertNotNull(VariationSource.valueOf("IMPORTED"));
    }
}
```

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl platform-api -Dtest=VariationDetailTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failure (types don't exist yet)

- [ ] **Step 3: Create VariationSource enum**

```java
package io.casehub.platform.api.nlp;

public enum VariationSource {
    MANUAL,
    CONFIRMED,
    GENERATED,
    TRANSFERRED,
    IMPORTED
}
```

- [ ] **Step 4: Create VariationDetail record**

```java
package io.casehub.platform.api.nlp;

import java.time.Instant;
import java.util.Objects;

public record VariationDetail(
    String surfaceForm,
    VariationSource source,
    Instant createdAt,
    String origin
) {
    public VariationDetail {
        Objects.requireNonNull(surfaceForm);
        Objects.requireNonNull(source);
        Objects.requireNonNull(createdAt);
    }
}
```

- [ ] **Step 5: Run test — verify it passes**

Run: `mvn test -pl platform-api -Dtest=VariationDetailTest --batch-mode`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add platform-api/src/main/java/io/casehub/platform/api/nlp/VariationSource.java \
       platform-api/src/main/java/io/casehub/platform/api/nlp/VariationDetail.java \
       platform-api/src/test/java/io/casehub/platform/api/nlp/VariationDetailTest.java
git commit -m "feat: add VariationSource enum and VariationDetail record Refs #1134"
```

### Task 2: ManagedVariationEntry, TemplateDetail, BulkImportResult, PendingVariation records

**Files:**
- Create: `platform-api/src/main/java/io/casehub/platform/api/nlp/ManagedVariationEntry.java`
- Create: `platform-api/src/main/java/io/casehub/platform/api/nlp/TemplateDetail.java`
- Create: `platform-api/src/main/java/io/casehub/platform/api/nlp/BulkImportResult.java`
- Create: `platform-api/src/main/java/io/casehub/platform/api/nlp/PendingVariation.java`
- Test: `platform-api/src/test/java/io/casehub/platform/api/nlp/ManagementRecordsTest.java`

**Interfaces:**
- Consumes: `VariationSource`, `VariationDetail` from Task 1
- Produces: `ManagedVariationEntry(String canonical, List<VariationDetail> variations)`, `TemplateDetail(String canonical, String pattern, Map<String, String> fieldTypes)`, `BulkImportResult(int total, int registered, int pending, int duplicates, int errors, List<String> errorDetails)`, `PendingVariation(String corpus, String canonical, String surfaceForm, VariationSource source, String origin, Instant submittedAt)`

- [ ] **Step 1: Write failing test**

```java
package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ManagementRecordsTest {

    @Test
    void managedVariationEntryDefensiveCopy() {
        var details = new java.util.ArrayList<>(List.of(
            new VariationDetail("hi", VariationSource.MANUAL, Instant.now(), null)));
        var entry = new ManagedVariationEntry("greet", details);
        details.add(new VariationDetail("hello", VariationSource.GENERATED, Instant.now(), null));
        assertEquals(1, entry.variations().size());
    }

    @Test
    void templateDetailDefensiveCopy() {
        var types = new java.util.HashMap<>(Map.of("amount", "MONEY"));
        var td = new TemplateDetail("transfer", "Transfer {amount}", types);
        types.put("extra", "TEXT");
        assertFalse(td.fieldTypes().containsKey("extra"));
    }

    @Test
    void bulkImportResultDefensiveCopy() {
        var errors = new java.util.ArrayList<>(List.of("line 3: bad format"));
        var result = new BulkImportResult(10, 7, 1, 1, 1, errors);
        errors.add("extra");
        assertEquals(1, result.errorDetails().size());
    }

    @Test
    void pendingVariationNullChecks() {
        assertThrows(NullPointerException.class, () ->
            new PendingVariation(null, "greet", "hi", VariationSource.MANUAL, null, Instant.now()));
        assertThrows(NullPointerException.class, () ->
            new PendingVariation("corpus", null, "hi", VariationSource.MANUAL, null, Instant.now()));
        assertThrows(NullPointerException.class, () ->
            new PendingVariation("corpus", "greet", null, VariationSource.MANUAL, null, Instant.now()));
        assertThrows(NullPointerException.class, () ->
            new PendingVariation("corpus", "greet", "hi", null, null, Instant.now()));
        assertThrows(NullPointerException.class, () ->
            new PendingVariation("corpus", "greet", "hi", VariationSource.MANUAL, null, null));
    }
}
```

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl platform-api -Dtest=ManagementRecordsTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failure

- [ ] **Step 3: Create ManagedVariationEntry**

```java
package io.casehub.platform.api.nlp;

import java.util.List;
import java.util.Objects;

public record ManagedVariationEntry(
    String canonical,
    List<VariationDetail> variations
) {
    public ManagedVariationEntry {
        Objects.requireNonNull(canonical);
        variations = List.copyOf(variations);
    }
}
```

- [ ] **Step 4: Create TemplateDetail**

```java
package io.casehub.platform.api.nlp;

import java.util.Map;
import java.util.Objects;

public record TemplateDetail(
    String canonical,
    String pattern,
    Map<String, String> fieldTypes
) {
    public TemplateDetail {
        Objects.requireNonNull(canonical);
        Objects.requireNonNull(pattern);
        fieldTypes = Map.copyOf(fieldTypes);
    }
}
```

- [ ] **Step 5: Create BulkImportResult**

```java
package io.casehub.platform.api.nlp;

import java.util.List;

public record BulkImportResult(
    int total,
    int registered,
    int pending,
    int duplicates,
    int errors,
    List<String> errorDetails
) {
    public BulkImportResult {
        errorDetails = List.copyOf(errorDetails);
    }
}
```

- [ ] **Step 6: Create PendingVariation**

```java
package io.casehub.platform.api.nlp;

import java.time.Instant;
import java.util.Objects;

public record PendingVariation(
    String corpus,
    String canonical,
    String surfaceForm,
    VariationSource source,
    String origin,
    Instant submittedAt
) {
    public PendingVariation {
        Objects.requireNonNull(corpus);
        Objects.requireNonNull(canonical);
        Objects.requireNonNull(surfaceForm);
        Objects.requireNonNull(source);
        Objects.requireNonNull(submittedAt);
    }
}
```

- [ ] **Step 7: Run test — verify it passes**

Run: `mvn test -pl platform-api -Dtest=ManagementRecordsTest --batch-mode`
Expected: PASS

- [ ] **Step 8: Commit**

```bash
git add platform-api/src/main/java/io/casehub/platform/api/nlp/ManagedVariationEntry.java \
       platform-api/src/main/java/io/casehub/platform/api/nlp/TemplateDetail.java \
       platform-api/src/main/java/io/casehub/platform/api/nlp/BulkImportResult.java \
       platform-api/src/main/java/io/casehub/platform/api/nlp/PendingVariation.java \
       platform-api/src/test/java/io/casehub/platform/api/nlp/ManagementRecordsTest.java
git commit -m "feat: add management API records — ManagedVariationEntry, TemplateDetail, BulkImportResult, PendingVariation Refs #1134"
```

### Task 3: PendingVariationHandler SPI and ManagedVariationCorpus extensions

**Files:**
- Create: `platform-api/src/main/java/io/casehub/platform/api/nlp/PendingVariationHandler.java`
- Modify: `platform-api/src/main/java/io/casehub/platform/api/nlp/ManagedVariationCorpus.java:6-22`
- Test: `platform-api/src/test/java/io/casehub/platform/api/nlp/PendingVariationHandlerTest.java`

**Interfaces:**
- Consumes: `PendingVariation`, `VariationSource`, `VariationDetail` from Tasks 1-2
- Produces: `PendingVariationHandler` SPI interface; `ManagedVariationCorpus.variationDetailsOf(String)` and `ManagedVariationCorpus.register(String, Set<String>, VariationSource, String)` default methods

- [ ] **Step 1: Write failing test for PendingVariationHandler**

```java
package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PendingVariationHandlerTest {

    @Test
    void submitBatchDelegatesToSubmit() {
        List<PendingVariation> received = new ArrayList<>();
        PendingVariationHandler handler = received::add;

        var v1 = new PendingVariation("c", "greet", "hi", VariationSource.MANUAL, null, Instant.now());
        var v2 = new PendingVariation("c", "greet", "hello", VariationSource.GENERATED, null, Instant.now());
        handler.submitBatch(List.of(v1, v2));

        assertEquals(2, received.size());
        assertEquals("hi", received.get(0).surfaceForm());
        assertEquals("hello", received.get(1).surfaceForm());
    }
}
```

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl platform-api -Dtest=PendingVariationHandlerTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failure

- [ ] **Step 3: Create PendingVariationHandler**

```java
package io.casehub.platform.api.nlp;

import java.util.List;

public interface PendingVariationHandler {
    void submit(PendingVariation variation);

    default void submitBatch(List<PendingVariation> variations) {
        variations.forEach(this::submit);
    }
}
```

- [ ] **Step 4: Add default methods to ManagedVariationCorpus**

Add after line 20 in `ManagedVariationCorpus.java`:

```java
default java.util.List<VariationDetail> variationDetailsOf(String canonical) {
    return java.util.List.of();
}

default void register(String canonical, java.util.Set<String> variations,
                      VariationSource source, String origin) {
    register(canonical, variations);
}
```

- [ ] **Step 5: Run test — verify it passes**

Run: `mvn test -pl platform-api -Dtest=PendingVariationHandlerTest --batch-mode`
Expected: PASS

- [ ] **Step 6: Run full platform-api tests**

Run: `mvn test -pl platform-api --batch-mode`
Expected: all tests PASS (new default methods are backward compatible)

- [ ] **Step 7: Commit**

```bash
git add platform-api/src/main/java/io/casehub/platform/api/nlp/PendingVariationHandler.java \
       platform-api/src/main/java/io/casehub/platform/api/nlp/ManagedVariationCorpus.java \
       platform-api/src/test/java/io/casehub/platform/api/nlp/PendingVariationHandlerTest.java
git commit -m "feat: add PendingVariationHandler SPI and ManagedVariationCorpus metadata extensions Refs #1134"
```

---

## Batch 2: Extended VariationCorpusApi and NoOp Handler

Add the 5 new operations to `VariationCorpusApi`, extend
`NamespaceMatchConfig` with `approvalRequired`, and create the
`@DefaultBean` no-op handler in platform-core. After this batch, the API
contract is complete and compiles across all modules.

### Task 4: Extend VariationCorpusApi with new operations

**Files:**
- Modify: `platform-api/src/main/java/io/casehub/platform/api/nlp/VariationCorpusApi.java:11-36`
- Test: `platform-api/src/test/java/io/casehub/platform/api/nlp/VariationCorpusApiContractTest.java`

**Interfaces:**
- Consumes: `ManagedVariationEntry`, `TemplateDetail`, `BulkImportResult`, `VariationSource`, `VariationEntry` from Tasks 1-2
- Produces: 5 new methods on `VariationCorpusApi`: `listManagedVariations`, `listTemplates`, `registerTemplate`, `removeTemplate`, `importVariations` — all as `default` methods with stub returns for backward compatibility

- [ ] **Step 1: Write failing test**

```java
package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class VariationCorpusApiContractTest {

    private final VariationCorpusApi stub = new VariationCorpusApi() {
        @Override public List<CorpusDescriptor> listCorpora() { return List.of(); }
        @Override public List<VariationEntry> listVariations(String c, Optional<String> p, Optional<Integer> l) { return List.of(); }
        @Override public List<VariationEntry> searchVariations(String c, String q) { return List.of(); }
        @Override public VariationEntry registerVariation(String c, String can, String sf) { return new VariationEntry(can, java.util.Set.of(sf)); }
        @Override public boolean removeVariation(String c, String can, String sf) { return false; }
        @Override public CorpusStats corpusStats(String c) { return new CorpusStats(c, 0, 0, 0, null); }
        @Override public List<TextNormaliserDescriptor> listNormalisers() { return List.of(); }
        @Override public NormalisedText normalise(String t) { return new NormalisedText(t, java.util.Set.of()); }
    };

    @Test
    void defaultListManagedVariationsReturnsEmpty() {
        assertTrue(stub.listManagedVariations("c", Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty()).isEmpty());
    }

    @Test
    void defaultListTemplatesReturnsEmpty() {
        assertTrue(stub.listTemplates("c", "intent").isEmpty());
    }

    @Test
    void defaultRegisterTemplateReturnsNull() {
        assertNull(stub.registerTemplate("c", "intent", "pattern", Map.of()));
    }

    @Test
    void defaultRemoveTemplateReturnsFalse() {
        assertFalse(stub.removeTemplate("c", "intent", "pattern"));
    }

    @Test
    void defaultImportVariationsReturnsZeroes() {
        var result = stub.importVariations("c", List.of(), VariationSource.IMPORTED, Optional.empty());
        assertEquals(0, result.total());
    }
}
```

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl platform-api -Dtest=VariationCorpusApiContractTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failure (new methods don't exist)

- [ ] **Step 3: Add default methods to VariationCorpusApi**

Add after line 35 (`normalise` method) in `VariationCorpusApi.java`:

```java
@PlatformQuery("List variations with provenance metadata")
default List<ManagedVariationEntry> listManagedVariations(
        String corpus, Optional<String> canonical, Optional<VariationSource> sourceFilter,
        Optional<Integer> offset, Optional<Integer> limit) {
    return List.of();
}

@PlatformQuery("List parameterised templates for a canonical entry")
default List<TemplateDetail> listTemplates(String corpus, String canonical) {
    return List.of();
}

@PlatformMutation("Register a parameterised template")
default TemplateDetail registerTemplate(String corpus, String canonical,
        String pattern, java.util.Map<String, String> fieldTypes) {
    return null;
}

@PlatformMutation("Remove a parameterised template")
default boolean removeTemplate(String corpus, String canonical, String pattern) {
    return false;
}

@PlatformMutation("Import variations from structured data")
default BulkImportResult importVariations(String corpus, List<VariationEntry> entries,
        VariationSource source, Optional<Boolean> force) {
    return new BulkImportResult(0, 0, 0, 0, 0, List.of());
}
```

- [ ] **Step 4: Run test — verify it passes**

Run: `mvn test -pl platform-api -Dtest=VariationCorpusApiContractTest --batch-mode`
Expected: PASS

- [ ] **Step 5: Run full platform-api tests**

Run: `mvn test -pl platform-api --batch-mode`
Expected: all PASS

- [ ] **Step 6: Commit**

```bash
git add platform-api/src/main/java/io/casehub/platform/api/nlp/VariationCorpusApi.java \
       platform-api/src/test/java/io/casehub/platform/api/nlp/VariationCorpusApiContractTest.java
git commit -m "feat: extend VariationCorpusApi with management, template, and import operations Refs #1134"
```

### Task 5: NamespaceMatchConfig approvalRequired field and NoOpPendingVariationHandler

**Files:**
- Modify: `template-registry-api/src/main/java/io/casehub/template/registry/NamespaceMatchConfig.java:3-13`
- Modify: `template-registry-api/src/test/java/io/casehub/template/registry/NamespaceMatchConfigTest.java`
- Create: `platform-core/src/main/java/io/casehub/platform/nlp/NoOpPendingVariationHandler.java`
- Test: `platform-core/src/test/java/io/casehub/platform/nlp/NoOpPendingVariationHandlerTest.java`

**Interfaces:**
- Consumes: `PendingVariationHandler`, `PendingVariation`, `VariationSource`, `VariationCorpusRegistry`, `ManagedVariationCorpus` from Tasks 1-3
- Produces: `NamespaceMatchConfig.approvalRequired()` field (default false); `NoOpPendingVariationHandler` `@DefaultBean`

- [ ] **Step 1: Write failing test for NamespaceMatchConfig**

Add to existing `NamespaceMatchConfigTest.java`:

```java
@Test
void approvalRequiredDefaultsFalse() {
    var config = new NamespaceMatchConfig();
    assertFalse(config.approvalRequired());
}

@Test
void approvalRequiredExplicit() {
    var config = new NamespaceMatchConfig(false, false, NamespaceMatchConfig.LiteralMode.LEMMA, true);
    assertTrue(config.approvalRequired());
}
```

- [ ] **Step 2: Write failing test for NoOpPendingVariationHandler**

```java
package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.PendingVariation;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.platform.api.nlp.VariationSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NoOpPendingVariationHandlerTest {

    @Test
    void submitRegistersDirectly() {
        var corpus = mock(ManagedVariationCorpus.class);
        var registry = mock(VariationCorpusRegistry.class);
        when(registry.resolve("test-corpus")).thenReturn(Optional.of(corpus));

        var handler = new NoOpPendingVariationHandler(registry);
        handler.submit(new PendingVariation("test-corpus", "greet", "hello",
                VariationSource.CONFIRMED, "user-1", Instant.now()));

        verify(corpus).register("greet", Set.of("hello"), VariationSource.CONFIRMED, "user-1");
    }

    @Test
    void submitUnknownCorpusIsNoOp() {
        var registry = mock(VariationCorpusRegistry.class);
        when(registry.resolve("missing")).thenReturn(Optional.empty());

        var handler = new NoOpPendingVariationHandler(registry);
        handler.submit(new PendingVariation("missing", "greet", "hello",
                VariationSource.MANUAL, null, Instant.now()));
        // no exception, no registration
    }
}
```

- [ ] **Step 3: Run tests — verify they fail**

Run: `mvn test -pl template-registry-api -Dtest=NamespaceMatchConfigTest -DfailIfNoTests=false --batch-mode`
Run: `mvn test -pl platform-core -Dtest=NoOpPendingVariationHandlerTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failures

- [ ] **Step 4: Extend NamespaceMatchConfig**

Replace the record definition:

```java
public record NamespaceMatchConfig(
    boolean completeMatchMode,
    boolean governance,
    LiteralMode literalMode,
    boolean approvalRequired
) {
    public enum LiteralMode { LEMMA, SURFACE }

    public NamespaceMatchConfig() {
        this(false, false, LiteralMode.LEMMA, false);
    }

    public NamespaceMatchConfig(boolean completeMatchMode, boolean governance,
                                 LiteralMode literalMode) {
        this(completeMatchMode, governance, literalMode, false);
    }
}
```

The 3-arg constructor preserves backward compatibility for all existing
construction sites.

- [ ] **Step 5: Create NoOpPendingVariationHandler**

```java
package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.PendingVariation;
import io.casehub.platform.api.nlp.PendingVariationHandler;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Set;

@DefaultBean
@ApplicationScoped
public class NoOpPendingVariationHandler implements PendingVariationHandler {

    private final VariationCorpusRegistry registry;

    @Inject
    public NoOpPendingVariationHandler(VariationCorpusRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void submit(PendingVariation v) {
        registry.resolve(v.corpus()).ifPresent(corpus ->
            corpus.register(v.canonical(), Set.of(v.surfaceForm()),
                v.source(), v.origin()));
    }
}
```

- [ ] **Step 6: Fix any existing NamespaceMatchConfig construction sites**

Use `ide_find_references` on `NamespaceMatchConfig` to find all existing
4-arg constructor calls that need updating to include the new
`approvalRequired` parameter. The 3-arg backward-compat constructor
should handle most cases, but explicit 4-arg calls may exist in tests.

- [ ] **Step 7: Run tests — verify they pass**

Run: `mvn test -pl template-registry-api -Dtest=NamespaceMatchConfigTest --batch-mode`
Run: `mvn test -pl platform-core -Dtest=NoOpPendingVariationHandlerTest --batch-mode`
Expected: PASS

- [ ] **Step 8: Commit**

```bash
git add template-registry-api/src/main/java/io/casehub/template/registry/NamespaceMatchConfig.java \
       template-registry-api/src/test/java/io/casehub/template/registry/NamespaceMatchConfigTest.java \
       platform-core/src/main/java/io/casehub/platform/nlp/NoOpPendingVariationHandler.java \
       platform-core/src/test/java/io/casehub/platform/nlp/NoOpPendingVariationHandlerTest.java
git commit -m "feat: add approvalRequired to NamespaceMatchConfig, create NoOpPendingVariationHandler Refs #1134"
```

---

## Batch 3: Corpus Metadata and Service Implementation

Enrich `InMemoryManagedVariationCorpus` with provenance tracking and
implement the 5 new operations in `VariationCorpusService`. After this
batch, the management API is fully functional via MCP and REST.

### Task 6: InMemoryManagedVariationCorpus metadata tracking

**Files:**
- Modify: `variation-corpus/src/main/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpus.java:11-171`
- Test: `variation-corpus/src/test/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpusMetadataTest.java`

**Interfaces:**
- Consumes: `VariationDetail`, `VariationSource`, `ManagedVariationCorpus.variationDetailsOf()`, `ManagedVariationCorpus.register(canonical, variations, source, origin)` from Tasks 1, 3
- Produces: `InMemoryManagedVariationCorpus` overrides for `variationDetailsOf` and source-aware `register`; internal `surfaceToDetail` map

- [ ] **Step 1: Write failing test**

```java
package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.VariationDetail;
import io.casehub.platform.api.nlp.VariationSource;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryManagedVariationCorpusMetadataTest {

    @Test
    void registerWithSourceTracksMetadata() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello", "hi"), VariationSource.GENERATED, null);

        List<VariationDetail> details = corpus.variationDetailsOf("greet");
        assertEquals(2, details.size());
        assertTrue(details.stream().allMatch(d -> d.source() == VariationSource.GENERATED));
        assertTrue(details.stream().allMatch(d -> d.createdAt() != null));
    }

    @Test
    void registerWithoutSourceDefaultsToManual() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));

        List<VariationDetail> details = corpus.variationDetailsOf("greet");
        assertEquals(1, details.size());
        assertEquals(VariationSource.MANUAL, details.get(0).source());
    }

    @Test
    void variationDetailsOfUnknownCanonicalReturnsEmpty() {
        var corpus = new InMemoryManagedVariationCorpus();
        assertTrue(corpus.variationDetailsOf("nonexistent").isEmpty());
    }

    @Test
    void removeVariationClearsMetadata() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"), VariationSource.CONFIRMED, "user-1");
        corpus.remove("greet", "hello");
        assertTrue(corpus.variationDetailsOf("greet").isEmpty());
    }

    @Test
    void removeCanonicalClearsAllMetadata() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello", "hi"), VariationSource.MANUAL, null);
        corpus.removeCanonical("greet");
        assertTrue(corpus.variationDetailsOf("greet").isEmpty());
    }

    @Test
    void metadataPreservesOrigin() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"), VariationSource.TRANSFERRED, "household");
        var detail = corpus.variationDetailsOf("greet").get(0);
        assertEquals("household", detail.origin());
    }
}
```

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl variation-corpus -Dtest=InMemoryManagedVariationCorpusMetadataTest -DfailIfNoTests=false --batch-mode`
Expected: fail (methods not overridden yet)

- [ ] **Step 3: Add surfaceToDetail map and override methods**

In `InMemoryManagedVariationCorpus`, add field:

```java
private final ConcurrentHashMap<String, VariationDetail> surfaceToDetail = new ConcurrentHashMap<>();
```

Override the source-aware register:

```java
@Override
public void register(String canonical, Set<String> variations,
                     VariationSource source, String origin) {
    register(canonical, variations);
    Instant now = Instant.now();
    for (String v : variations) {
        surfaceToDetail.putIfAbsent(v, new VariationDetail(v, source, now, origin));
    }
}
```

Modify existing `register(canonical, Set<String>)` to also populate
metadata with MANUAL default:

```java
@Override
public void register(String canonical, Set<String> variations) {
    // ... existing merge logic unchanged ...
    Instant now = Instant.now();
    for (String v : variations) {
        surfaceToDetail.putIfAbsent(v, new VariationDetail(v, VariationSource.MANUAL, now, null));
    }
}
```

Override `variationDetailsOf`:

```java
@Override
public List<VariationDetail> variationDetailsOf(String canonical) {
    Set<String> vars = canonicalToVariations.get(canonical);
    if (vars == null) return List.of();
    synchronized (vars) {
        return vars.stream()
            .map(v -> surfaceToDetail.getOrDefault(v,
                new VariationDetail(v, VariationSource.MANUAL, Instant.EPOCH, null)))
            .sorted(java.util.Comparator.comparing(VariationDetail::createdAt))
            .toList();
    }
}
```

Update `remove()` to also clean `surfaceToDetail`:

After `surfaceToCanonical.remove(surfaceForm);` add:
```java
surfaceToDetail.remove(surfaceForm);
```

Update `removeCanonical()` to also clean `surfaceToDetail`:

Inside the `synchronized (vars)` block, add:
```java
for (String v : vars) {
    surfaceToDetail.remove(v);
}
```

- [ ] **Step 4: Run test — verify it passes**

Run: `mvn test -pl variation-corpus -Dtest=InMemoryManagedVariationCorpusMetadataTest --batch-mode`
Expected: PASS

- [ ] **Step 5: Run full variation-corpus tests**

Run: `mvn test -pl variation-corpus --batch-mode`
Expected: all PASS

- [ ] **Step 6: Commit**

```bash
git add variation-corpus/src/main/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpus.java \
       variation-corpus/src/test/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpusMetadataTest.java
git commit -m "feat: add provenance metadata tracking to InMemoryManagedVariationCorpus Refs #1134"
```

### Task 7: VariationCorpusService new operations

**Files:**
- Modify: `variation-corpus/src/main/java/io/casehub/platform/nlp/VariationCorpusService.java:23-122`
- Test: `variation-corpus/src/test/java/io/casehub/platform/nlp/VariationCorpusServiceManagementTest.java`

**Interfaces:**
- Consumes: `ManagedVariationEntry`, `TemplateDetail`, `BulkImportResult`, `VariationSource`, `VariationDetail`, `PendingVariationHandler`, `PendingVariation`, `InMemoryManagedVariationCorpus.variationDetailsOf()`, `ManagedVariationCorpus.allTemplates()`, `ManagedVariationCorpus.registerTemplate()`, `ManagedVariationCorpus.removeTemplate()`, `ParsedTemplate`, `TemplatePatternParser`
- Produces: Overrides for `listManagedVariations`, `listTemplates`, `registerTemplate`, `removeTemplate`, `importVariations`

- [ ] **Step 1: Write failing test for listManagedVariations**

```java
package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariationCorpusServiceManagementTest {

    private DefaultVariationCorpusRegistry registry;
    private VariationCorpusService service;

    @BeforeEach
    void setUp() {
        registry = new DefaultVariationCorpusRegistry();
        service = new VariationCorpusService(registry, List.of());

        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello", "hi"), VariationSource.CONFIRMED, "user-1");
        corpus.register("farewell", Set.of("bye"), VariationSource.GENERATED, null);
        registry.register("test", corpus);
    }

    @Test
    void listManagedVariationsReturnsMetadata() {
        List<ManagedVariationEntry> entries = service.listManagedVariations(
            "test", Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
        assertEquals(2, entries.size());
        var greet = entries.stream().filter(e -> e.canonical().equals("greet")).findFirst().orElseThrow();
        assertEquals(2, greet.variations().size());
        assertTrue(greet.variations().stream().allMatch(d -> d.source() == VariationSource.CONFIRMED));
    }

    @Test
    void listManagedVariationsFilterByCanonical() {
        List<ManagedVariationEntry> entries = service.listManagedVariations(
            "test", Optional.of("greet"), Optional.empty(), Optional.empty(), Optional.empty());
        assertEquals(1, entries.size());
        assertEquals("greet", entries.get(0).canonical());
    }

    @Test
    void listManagedVariationsFilterBySource() {
        List<ManagedVariationEntry> entries = service.listManagedVariations(
            "test", Optional.empty(), Optional.of(VariationSource.GENERATED),
            Optional.empty(), Optional.empty());
        assertEquals(1, entries.size());
        assertEquals("farewell", entries.get(0).canonical());
    }

    @Test
    void listManagedVariationsPagination() {
        List<ManagedVariationEntry> entries = service.listManagedVariations(
            "test", Optional.empty(), Optional.empty(), Optional.of(0), Optional.of(1));
        assertEquals(1, entries.size());
    }

    @Test
    void listTemplatesReturnsDetails() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.registerTemplate("transfer", "Transfer {amount} to {target}",
            Map.of("amount", "MONEY", "target", "NAME"));
        registry.register("tmpl-test", corpus);

        List<TemplateDetail> templates = service.listTemplates("tmpl-test", "transfer");
        assertEquals(1, templates.size());
        assertEquals("Transfer {amount} to {target}", templates.get(0).pattern());
        assertEquals("MONEY", templates.get(0).fieldTypes().get("amount"));
    }

    @Test
    void registerTemplateReturnsDetail() {
        var corpus = new InMemoryManagedVariationCorpus();
        registry.register("tmpl-test2", corpus);

        TemplateDetail detail = service.registerTemplate("tmpl-test2", "transfer",
            "Transfer {amount}", Map.of("amount", "MONEY"));
        assertNotNull(detail);
        assertEquals("transfer", detail.canonical());
        assertEquals("Transfer {amount}", detail.pattern());
    }

    @Test
    void removeTemplateDelegate() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.registerTemplate("transfer", "Transfer {amount}", Map.of("amount", "MONEY"));
        registry.register("tmpl-test3", corpus);

        assertTrue(service.removeTemplate("tmpl-test3", "transfer", "Transfer {amount}"));
        assertFalse(service.removeTemplate("tmpl-test3", "transfer", "Transfer {amount}"));
    }

    @Test
    void importVariationsRegistersAll() {
        var corpus = new InMemoryManagedVariationCorpus();
        registry.register("import-test", corpus);

        var entries = List.of(
            new VariationEntry("greet", Set.of("hello", "hi")),
            new VariationEntry("farewell", Set.of("bye")));

        var handler = new NoOpPendingVariationHandler(registry);
        service = new VariationCorpusService(registry, List.of(), handler);

        BulkImportResult result = service.importVariations("import-test", entries,
            VariationSource.IMPORTED, Optional.empty());

        assertEquals(3, result.total());
        assertEquals(3, result.registered());
        assertEquals(0, result.pending());
        assertEquals(0, result.duplicates());
    }

    @Test
    void importVariationsSkipsDuplicates() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        registry.register("import-dup-test", corpus);

        var entries = List.of(new VariationEntry("greet", Set.of("hello", "hi")));

        var handler = new NoOpPendingVariationHandler(registry);
        service = new VariationCorpusService(registry, List.of(), handler);

        BulkImportResult result = service.importVariations("import-dup-test", entries,
            VariationSource.IMPORTED, Optional.empty());

        assertEquals(2, result.total());
        assertEquals(1, result.registered());
        assertEquals(1, result.duplicates());
    }
}
```

- [ ] **Step 2: Run test — verify it fails**

Run: `mvn test -pl variation-corpus -Dtest=VariationCorpusServiceManagementTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failure

- [ ] **Step 3: Add PendingVariationHandler injection to VariationCorpusService**

Add field and update constructor:

```java
private final PendingVariationHandler pendingHandler;

@Inject
public VariationCorpusService(VariationCorpusRegistry registry,
                               @All List<TextNormaliser> normalisers,
                               PendingVariationHandler pendingHandler) {
    this.registry = registry;
    this.normalisers = normalisers;
    this.pendingHandler = pendingHandler;
}
```

Add a secondary constructor for backward compatibility in tests that
don't provide a handler:

```java
public VariationCorpusService(VariationCorpusRegistry registry,
                               List<TextNormaliser> normalisers) {
    this(registry, normalisers, v ->
        registry.resolve(v.corpus()).ifPresent(c ->
            c.register(v.canonical(), java.util.Set.of(v.surfaceForm()),
                v.source(), v.origin())));
}
```

- [ ] **Step 4: Implement listManagedVariations**

```java
@Override
public List<ManagedVariationEntry> listManagedVariations(
        String corpus, Optional<String> canonical, Optional<VariationSource> sourceFilter,
        Optional<Integer> offset, Optional<Integer> limit) {
    ManagedVariationCorpus c = resolveOrThrow(corpus);

    var canonicals = canonical
        .map(List::of)
        .orElseGet(() -> c.allCanonicals().stream().sorted().toList());

    return canonicals.stream()
        .skip(offset.orElse(0))
        .limit(limit.orElse(100))
        .map(can -> {
            var details = c.variationDetailsOf(can);
            if (sourceFilter.isPresent()) {
                details = details.stream()
                    .filter(d -> d.source() == sourceFilter.get())
                    .toList();
            }
            return new ManagedVariationEntry(can, details);
        })
        .filter(e -> !e.variations().isEmpty() || sourceFilter.isEmpty())
        .toList();
}
```

- [ ] **Step 5: Implement listTemplates**

```java
@Override
public List<TemplateDetail> listTemplates(String corpus, String canonical) {
    ManagedVariationCorpus c = resolveOrThrow(corpus);
    return c.allTemplates(canonical).stream()
        .map(pattern -> {
            var parsed = TemplatePatternParser.parse(canonical, pattern, java.util.Map.of());
            var fieldTypes = parsed.elements().stream()
                .filter(e -> e instanceof io.casehub.rule.language.api.variation.PatternElement.Slot)
                .map(e -> (io.casehub.rule.language.api.variation.PatternElement.Slot) e)
                .collect(java.util.stream.Collectors.toMap(
                    io.casehub.rule.language.api.variation.PatternElement.Slot::name,
                    s -> s.type().name()));
            return new TemplateDetail(canonical, pattern, fieldTypes);
        })
        .toList();
}
```

Note: `listTemplates` re-parses patterns to extract field types. This is
acceptable for a management query (not hot path). An alternative is to
store field types alongside `ParsedTemplate` — but `ParsedTemplate`
already carries `PatternElement.Slot` entries with the type, so parsing
recovers the information.

- [ ] **Step 6: Implement registerTemplate and removeTemplate**

```java
@Override
public TemplateDetail registerTemplate(String corpus, String canonical,
        String pattern, Map<String, String> fieldTypes) {
    ManagedVariationCorpus c = resolveOrThrow(corpus);
    c.registerTemplate(canonical, pattern, fieldTypes);
    return new TemplateDetail(canonical, pattern, fieldTypes);
}

@Override
public boolean removeTemplate(String corpus, String canonical, String pattern) {
    return resolveOrThrow(corpus).removeTemplate(canonical, pattern);
}
```

- [ ] **Step 7: Implement importVariations**

```java
@Override
public BulkImportResult importVariations(String corpus, List<VariationEntry> entries,
        VariationSource source, Optional<Boolean> force) {
    ManagedVariationCorpus c = resolveOrThrow(corpus);
    int total = 0, registered = 0, pending = 0, duplicates = 0, errors = 0;
    List<String> errorDetails = new java.util.ArrayList<>();

    for (VariationEntry entry : entries) {
        for (String surfaceForm : entry.variations()) {
            total++;
            if (c.lookup(surfaceForm).isPresent()) {
                duplicates++;
                continue;
            }
            c.register(entry.canonical(), java.util.Set.of(surfaceForm), source, null);
            registered++;
        }
    }
    return new BulkImportResult(total, registered, pending, duplicates, errors, errorDetails);
}
```

Note: approval routing in `importVariations` is deferred to Batch 4 —
this implementation registers directly. Batch 4 adds the conditional
routing through `PendingVariationHandler` based on namespace config.

- [ ] **Step 8: Run tests — verify they pass**

Run: `mvn test -pl variation-corpus -Dtest=VariationCorpusServiceManagementTest --batch-mode`
Expected: PASS

- [ ] **Step 9: Run full variation-corpus tests**

Run: `mvn test -pl variation-corpus --batch-mode`
Expected: all PASS

- [ ] **Step 10: Commit**

```bash
git add variation-corpus/src/main/java/io/casehub/platform/nlp/VariationCorpusService.java \
       variation-corpus/src/test/java/io/casehub/platform/nlp/VariationCorpusServiceManagementTest.java
git commit -m "feat: implement management API operations in VariationCorpusService Refs #1134"
```

---

## Batch 4: Approval Routing

Wire the `PendingVariationHandler` into the registration paths that
create variations automatically. After this batch, namespaces with
`approvalRequired = true` route generated/transferred/imported
variations through the handler.

### Task 8: Approval routing in registration paths

**Files:**
- Modify: `intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/TemplateBackedIntentFeedback.java`
- Modify: `template-registry-llm/src/main/java/io/casehub/template/registry/llm/CrossNamespaceTransferObserver.java`
- Modify: `template-registry-llm/src/main/java/io/casehub/template/registry/llm/VariationSeedingService.java`
- Modify: `variation-corpus/src/main/java/io/casehub/platform/nlp/VariationCorpusService.java` (importVariations approval routing)
- Test: `intent-normaliser/src/test/java/io/casehub/platform/nlp/intent/TemplateBackedIntentFeedbackApprovalTest.java`
- Test: `template-registry-llm/src/test/java/io/casehub/template/registry/llm/ApprovalRoutingTest.java`

**Interfaces:**
- Consumes: `PendingVariationHandler`, `PendingVariation`, `VariationSource`, `NamespaceMatchConfig.approvalRequired()`
- Produces: Conditional routing — when `approvalRequired()` is true on the namespace config, variation registration routes through `PendingVariationHandler.submit()` instead of direct registration

This task requires reading the current implementation of each registration
path to understand where the routing check goes. The pattern is the same
in each case:

```java
if (namespaceConfig.approvalRequired()) {
    pendingHandler.submit(new PendingVariation(
        namespaceName, canonical, surfaceForm, source, origin, Instant.now()));
} else {
    // existing registration code
}
```

- [ ] **Step 1: Write failing test for TemplateBackedIntentFeedback approval routing**

```java
package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.*;
import io.casehub.template.registry.NamespaceMatchConfig;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TemplateBackedIntentFeedbackApprovalTest {

    @Test
    void confirmRoutesToHandlerWhenApprovalRequired() {
        // Test setup depends on TemplateBackedIntentFeedback constructor —
        // read the class to build the right mock/stub configuration.
        // The assertion: when namespace config has approvalRequired=true,
        // confirm() calls pendingHandler.submit() with VariationSource.CONFIRMED
        // instead of registering directly.
    }

    @Test
    void confirmRegisterDirectlyWhenApprovalNotRequired() {
        // When approvalRequired=false, existing behaviour unchanged —
        // variation registered directly via corpus.register()
    }
}
```

Note: the actual test bodies depend on `TemplateBackedIntentFeedback`'s
constructor and dependency graph. The implementer must read the class
(use `ide_file_structure`) and wire the test accordingly. The above
shows the two key scenarios.

- [ ] **Step 2: Read each registration path's current implementation**

Use `ide_file_structure` on each of the three files to understand the
method signatures and dependencies. Then add `PendingVariationHandler`
as an injected dependency to each class.

- [ ] **Step 3: Add PendingVariationHandler to TemplateBackedIntentFeedback**

Inject `PendingVariationHandler`. In `confirm()`, before the existing
variation registration, check `namespaceConfig.approvalRequired()`. If
true, submit to handler with `VariationSource.CONFIRMED` and return
without registering directly.

- [ ] **Step 4: Add PendingVariationHandler to CrossNamespaceTransferObserver**

Inject `PendingVariationHandler`. In the transfer path (where
`registerLearnedVariationAndPersist` is called), check the target
namespace's `approvalRequired()`. If true, submit to handler with
`VariationSource.TRANSFERRED` and the source namespace as origin.

- [ ] **Step 5: Add PendingVariationHandler to VariationSeedingService**

Inject `PendingVariationHandler`. In `seedAndRegister()`, after collision
detection passes, check `approvalRequired()`. If true, submit to handler
with `VariationSource.GENERATED`.

- [ ] **Step 6: Add approval routing to VariationCorpusService.importVariations**

The current implementation registers directly. Add a parameter to
resolve the namespace config (requires injecting
`UnifiedTemplateRegistry` or passing the config). When
`approvalRequired()` is true and `force` is not true, submit to handler
instead of registering directly, incrementing `pending` instead of
`registered`.

- [ ] **Step 7: Run all tests**

Run: `mvn test -pl intent-normaliser --batch-mode`
Run: `mvn test -pl template-registry-llm --batch-mode`
Run: `mvn test -pl variation-corpus --batch-mode`
Expected: all PASS

- [ ] **Step 8: Commit**

```bash
git add intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/TemplateBackedIntentFeedback.java \
       intent-normaliser/src/test/java/io/casehub/platform/nlp/intent/TemplateBackedIntentFeedbackApprovalTest.java \
       template-registry-llm/src/main/java/io/casehub/template/registry/llm/CrossNamespaceTransferObserver.java \
       template-registry-llm/src/main/java/io/casehub/template/registry/llm/VariationSeedingService.java \
       template-registry-llm/src/test/java/io/casehub/template/registry/llm/ApprovalRoutingTest.java \
       variation-corpus/src/main/java/io/casehub/platform/nlp/VariationCorpusService.java
git commit -m "feat: add approval routing to variation registration paths Refs #1134"
```

---

## Batch 5: Integration Verification

Full build to verify all modules compile and test together.

### Task 9: Full build and integration verification

**Files:**
- No new files

- [ ] **Step 1: Run full project build**

Run: `mvn clean install --batch-mode`
Expected: BUILD SUCCESS

- [ ] **Step 2: Fix any compilation or test failures**

If failures occur, trace them to the specific module and fix. Common
issues:
- Missing imports for new types in modules that transitively depend on
  platform-api
- Generated REST/GraphQL controllers needing regeneration after
  `VariationCorpusApi` changes
- Existing tests constructing `NamespaceMatchConfig` with 3 args that
  now resolve to the backward-compat constructor (should work, but
  verify)

- [ ] **Step 3: Commit any fixes**

```bash
git add -u
git commit -m "fix: resolve build issues from management API additions Refs #1134"
```

## References

- `docs/specs/issue-1134-variation-corpus-mgmt-api/2026-12-14-variation-corpus-management-api-design.md` — design spec
- `platform-api/src/main/java/io/casehub/platform/api/nlp/VariationCorpusApi.java:11-36` — existing API
- `platform-api/src/main/java/io/casehub/platform/api/nlp/ManagedVariationCorpus.java:6-22` — management SPI
- `variation-corpus/src/main/java/io/casehub/platform/nlp/InMemoryManagedVariationCorpus.java:11-171` — in-memory implementation
- `variation-corpus/src/main/java/io/casehub/platform/nlp/VariationCorpusService.java:23-122` — API service
- `template-registry-api/src/main/java/io/casehub/template/registry/NamespaceMatchConfig.java:3-13` — namespace config
- `platform-core/src/main/java/io/casehub/platform/nlp/NoOpVariationCorpusRegistry.java:9-28` — `@DefaultBean` pattern reference
- `variation-corpus/src/main/java/io/casehub/platform/nlp/ParsedTemplate.java` — template record
- `intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/TemplateBackedIntentFeedback.java` — confirmation path
- `template-registry-llm/src/main/java/io/casehub/template/registry/llm/CrossNamespaceTransferObserver.java` — transfer path
- `template-registry-llm/src/main/java/io/casehub/template/registry/llm/VariationSeedingService.java` — seeding path
- GitHub #1134, #1052, #1132, #1141, #1135
