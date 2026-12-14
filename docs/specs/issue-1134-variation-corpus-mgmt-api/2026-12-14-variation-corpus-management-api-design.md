# Variation Corpus Management API

**Issue:** casehubio/platform#1134
**Epic:** casehubio/platform#1052 (IntentNormaliser)
**Status:** Design
**Date:** 2026-12-14

## 1. Problem

The `VariationCorpusApi` has 8 operations covering basic CRUD and search, but
operators managing a growing corpus lack:

- **Provenance metadata** — `VariationEntry` is `(canonical, Set<String>)`.
  There is no record of where a variation came from (manual, confirmed,
  generated, transferred), when it was added, or by whom.
- **Approval workflow** — LLM-generated (#1133), cross-namespace-transferred
  (#1132), and bulk-imported variations go straight into the active corpus.
  There is no way to review them before they start matching user input.
- **Template management** — #1141 added parameterised variation templates to
  the SPI (`registerTemplate`, `allTemplates`, `removeTemplate` on
  `ManagedVariationCorpus`) but deferred the management API surface.
- **Bulk import** — no way to import variations from files or other namespaces
  in batch.
- **Pagination** — `listVariations` has a limit but no offset/cursor.

## 2. Design

### 2.1 Layering

Four modules are touched, each with a distinct concern:

| Module | Concern |
|--------|---------|
| `platform-api` | New types: `VariationSource`, `VariationDetail`, `ManagedVariationEntry`, `TemplateDetail`, `PendingVariation`, `PendingVariationHandler`, `BulkImportResult`. Extended `VariationCorpusApi`. |
| `platform-core` | `@DefaultBean` no-op `PendingVariationHandler` (auto-approves) |
| `variation-corpus` | Enriched `InMemoryManagedVariationCorpus` metadata tracking, `VariationCorpusService` gains new operations, bulk import logic |
| `template-registry-llm` | Approval routing in `TemplateBackedIntentFeedback`, `CrossNamespaceTransferObserver`, `VariationSeedingService` |

**Unchanged:** The core `VariationCorpus` read-path SPI. `lookup()`,
`lookupWithTemplates()`, `register()`, `variationsOf()`, `size()` are
untouched. The hot matching path has zero new overhead.

### 2.2 New Types (platform-api)

All types are zero-dependency records/enums in platform-api.

#### VariationSource

```java
public enum VariationSource {
    MANUAL,       // operator adds via management API
    CONFIRMED,    // user confirmation via IntentFeedback.confirm()
    GENERATED,    // LLM-seeded via VariationSeedingService
    TRANSFERRED,  // cross-namespace transfer via CrossNamespaceTransferObserver
    IMPORTED      // bulk import from file or another namespace
}
```

#### VariationDetail

Per-variation provenance record for management API responses:

```java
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

`origin` is contextual: principalId for CONFIRMED, source namespace for
TRANSFERRED, filename for IMPORTED, null for MANUAL and GENERATED. Nullable
because not all sources have a meaningful origin identifier.

#### ManagedVariationEntry

Replaces `VariationEntry` in management API responses:

```java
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

Uses `List` (not `Set`) to support ordering by creation time in API responses.

#### TemplateDetail

For template management operations:

```java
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

#### PendingVariation

Submitted to the approval handler:

```java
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

#### PendingVariationHandler (SPI)

The approval queue SPI. Platform submits; a downstream module (casehub-work
adapter) handles the queue and calls back through `VariationCorpusApi` on
approval.

```java
public interface PendingVariationHandler {
    void submit(PendingVariation variation);

    default void submitBatch(List<PendingVariation> variations) {
        variations.forEach(this::submit);
    }
}
```

Intentionally one-directional. The handler receives pending variations.
Approval/rejection is the downstream module's concern — it calls back to
`VariationCorpusApi.registerVariation()` when approved.

The `@DefaultBean` no-op in platform-core auto-approves by registering
the variation directly via `VariationCorpusRegistry`, preserving the
source metadata. This avoids a circular CDI injection between the handler
and `VariationCorpusService`.

#### BulkImportResult

```java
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

### 2.3 Extended VariationCorpusApi

New operations on the existing `@McpDomain("variation-corpus")` interface.
The existing 8 operations are unchanged.

```java
@PlatformQuery("List variations with provenance metadata")
List<ManagedVariationEntry> listManagedVariations(
    String corpus,
    Optional<String> canonical,
    Optional<VariationSource> sourceFilter,
    Optional<Integer> offset,
    Optional<Integer> limit);

@PlatformQuery("List parameterised templates for a canonical entry")
List<TemplateDetail> listTemplates(String corpus, String canonical);

@PlatformMutation("Register a parameterised template")
TemplateDetail registerTemplate(String corpus, String canonical,
    String pattern, Map<String, String> fieldTypes);

@PlatformMutation("Remove a parameterised template")
boolean removeTemplate(String corpus, String canonical, String pattern);

@PlatformMutation("Import variations from structured data")
BulkImportResult importVariations(String corpus, List<VariationEntry> entries,
    VariationSource source, Optional<Boolean> force);
```

**`listManagedVariations`** — returns `ManagedVariationEntry` with full
provenance per variation. Supports pagination via offset/limit and filtering
by source type. When `canonical` is provided, returns that single entry;
when absent, returns all entries in the corpus (default limit: 100 when
none provided). Ordered by canonical name, variations within each entry
ordered by `createdAt` ascending.

**`listTemplates`** — delegates to `ManagedVariationCorpus.allTemplates()`.
Returns `TemplateDetail` records with the pattern string and field type map.
Requires resolving field types from the stored template — the internal
`ParsedTemplate` has this via its `PatternElement.Slot` entries.

**`registerTemplate`** — delegates to
`ManagedVariationCorpus.registerTemplate()`. Returns the registered
`TemplateDetail`. Validation (adjacent slot guard, over-generalisation guard)
is handled by the existing `TemplatePatternParser` logic.

**`removeTemplate`** — delegates to
`ManagedVariationCorpus.removeTemplate()`.

**`importVariations`** — iterates `entries`, registers each variation.
When the namespace has `approvalRequired = true` and `force` is not true,
routes through `PendingVariationHandler.submitBatch()`. Deduplicates against
existing corpus contents. Returns a summary of what happened.

### 2.4 ManagedVariationCorpus SPI Extension

New default method on `ManagedVariationCorpus`:

```java
default List<VariationDetail> variationDetailsOf(String canonical) {
    return List.of();
}
```

Returns provenance metadata for all variations of a canonical entry.
Default returns empty — implementations that track metadata override this.
Sits on the management SPI alongside `allCanonicals()`, `search()`, etc.

New overload for source-aware registration:

```java
default void register(String canonical, Set<String> variations,
                      VariationSource source, String origin) {
    register(canonical, variations);
}
```

Default delegates to the existing `register()` for backward compatibility.
`InMemoryManagedVariationCorpus` overrides to capture metadata.

### 2.5 Internal Metadata Storage

`InMemoryManagedVariationCorpus` gains:

```java
ConcurrentHashMap<String, VariationDetail> surfaceToDetail;
```

Keyed by surface form (same key space as `surfaceToCanonical`). Populated
on every registration. The existing `register(canonical, Set<String>)`
defaults to `VariationSource.MANUAL` with `Instant.now()` and null origin.
The source-aware overload captures the provided metadata.

`variationDetailsOf(canonical)` builds its result from `canonicalToVariations`
(for the canonical→surfaceForm mapping) joined with `surfaceToDetail` (for
the metadata per surface form).

### 2.6 Approval Routing

`NamespaceMatchConfig` gains:

```java
boolean approvalRequired()  // default false
```

Sits alongside the existing `governance()` flag. The two are independent:
- `governance = true` — prevents auto-registration entirely (existing)
- `approvalRequired = true` — allows registration but routes through the
  approval handler first (new)

When `approvalRequired = true` and a `PendingVariationHandler` is available:

| Registration path | Behaviour |
|-------------------|-----------|
| `TemplateBackedIntentFeedback.confirm()` | Creates `PendingVariation(CONFIRMED)`, submits to handler instead of calling `corpus.register()` |
| `CrossNamespaceTransferObserver` | Creates `PendingVariation(TRANSFERRED)`, submits instead of `registerLearnedVariationAndPersist()` |
| `VariationSeedingService.seedAndRegister()` | Creates `PendingVariation(GENERATED)`, submits instead of registering directly |
| `VariationCorpusService.importVariations()` | Unless `force=true`, creates `PendingVariation(IMPORTED)`, submits batch |

When `approvalRequired = false` (default) or the `@DefaultBean` no-op
handler is active, all paths register immediately — current behaviour
preserved.

The `@DefaultBean` no-op handler in platform-core injects
`VariationCorpusRegistry` (not `VariationCorpusApi`) to avoid a circular
CDI dependency and to preserve source metadata:

```java
@DefaultBean
@ApplicationScoped
public class NoOpPendingVariationHandler implements PendingVariationHandler {
    @Inject VariationCorpusRegistry registry;

    @Override
    public void submit(PendingVariation v) {
        registry.resolve(v.corpus()).ifPresent(corpus ->
            corpus.register(v.canonical(), Set.of(v.surfaceForm()),
                v.source(), v.origin()));
    }
}
```

### 2.7 Bulk Import

The import operation accepts `List<VariationEntry>` — the same shape
`listVariations` returns, making round-trip export→import natural. Each
entry maps `canonical → Set<String>` variations.

Import from another namespace is a two-step user operation:
1. `listVariations(sourceCorpus)` → get entries
2. `importVariations(targetCorpus, entries, IMPORTED)` → register in target

CSV/YAML parsing is a client concern (MCP tool, CLI, dashboard). The API
accepts structured data.

Import logic in `VariationCorpusService`:
1. For each `VariationEntry`, for each surface form:
   a. Check if already in corpus → count as duplicate, skip
   b. If `approvalRequired` and not `force` → submit to handler, count as pending
   c. Otherwise → register with `VariationSource.IMPORTED`, count as registered
2. Return `BulkImportResult` summary

### 2.8 Template Management

Exposes the template operations that #1141 added to `ManagedVariationCorpus`
through the management API.

`VariationCorpusService` delegates:
- `listTemplates(corpus, canonical)` → resolves corpus from registry,
  calls `allTemplates(canonical)`, wraps each pattern string into
  `TemplateDetail` by parsing field types from the stored `ParsedTemplate`
- `registerTemplate(corpus, canonical, pattern, fieldTypes)` → delegates
  to `corpus.registerTemplate()`, returns `TemplateDetail`
- `removeTemplate(corpus, canonical, pattern)` → delegates to
  `corpus.removeTemplate()`

Template operations are not subject to the approval queue. Templates are
structural patterns, not learned surface forms — they require deliberate
operator action to create and are always registered immediately.

## 3. API Changes Summary

### platform-api — new types

| Type | Kind |
|------|------|
| `VariationSource` | enum (5 values) |
| `VariationDetail` | record |
| `ManagedVariationEntry` | record |
| `TemplateDetail` | record |
| `PendingVariation` | record |
| `PendingVariationHandler` | interface (SPI) |
| `BulkImportResult` | record |

### platform-api — modified types

| Type | Change |
|------|--------|
| `VariationCorpusApi` | +5 operations (listManagedVariations, listTemplates, registerTemplate, removeTemplate, importVariations) |
| `ManagedVariationCorpus` | +2 default methods (variationDetailsOf, source-aware register overload) |
| `NamespaceMatchConfig` | +1 field (approvalRequired) |

### platform-core — new types

| Type | Kind |
|------|------|
| `NoOpPendingVariationHandler` | `@DefaultBean` implementation |

### variation-corpus — modified types

| Type | Change |
|------|--------|
| `InMemoryManagedVariationCorpus` | +surfaceToDetail map, overrides variationDetailsOf and source-aware register |
| `VariationCorpusService` | +5 operations matching new VariationCorpusApi methods |

### template-registry-llm — modified types

| Type | Change |
|------|--------|
| `TemplateBackedIntentFeedback` | Approval routing in confirm() |
| `CrossNamespaceTransferObserver` | Approval routing in transfer path |
| `VariationSeedingService` | Approval routing in seedAndRegister() |

## 4. What This Issue Does NOT Do

- **Usage tracking** (hit counts, last matched) — deferred to #1135
- **Approval queue implementation** — platform defines the SPI; the adapter
  module in casehub-work (`casehub-work-nlpvariationqueue`) provides the
  real implementation
- **Persistent metadata storage** — `InMemoryManagedVariationCorpus` tracks
  metadata in memory. JPA persistence for variation metadata is a separate
  concern (the deprecated `JpaVariationStore` / `LearnedVariationEntity`
  only stores namespace, templateName, pattern, learnedAt — no source or
  origin)
- **Dashboard UI** — deferred to #1137 (Corpus-health-dashboard)
- **CSV/YAML parsing** — client-side concern, API accepts structured data

## 5. Testing

- Unit tests for `VariationCorpusService` new operations — mock registry,
  verify delegation and metadata capture
- Unit tests for `InMemoryManagedVariationCorpus` metadata tracking —
  verify `variationDetailsOf` returns correct provenance after registration
  via different sources
- Unit tests for approval routing — verify `PendingVariationHandler.submit()`
  is called when `approvalRequired = true`, and direct registration when false
- Unit tests for bulk import — deduplication, approval routing, force flag,
  result accounting
- Integration test for the `@DefaultBean` no-op handler — verify
  auto-approval path works end-to-end

## References

- D1–D7 in `docs/specs/issue-1134-variation-corpus-mgmt-api/decisions.md`
- `VariationCorpusApi.java` — existing 8-operation MCP domain interface
- `InMemoryManagedVariationCorpus.java` — in-memory corpus with template support
- `VariationCorpusService.java` — `@ApplicationScoped` API implementation
- `TemplateBackedIntentFeedback.java` — confirmation feedback loop
- `CrossNamespaceTransferObserver.java` — cross-namespace transfer (#1132)
- `VariationSeedingService.java` — LLM variation generation (#1133)
- #1141 design — parameterised variation templates (deferred template mgmt)
- #1132 design — cross-namespace variation sharing
- #1135 — variation usage stats (deferred hit count tracking)
- #1137 — corpus health dashboard (deferred UI)
- `@DefaultBean` displacement pattern — contributor-guide §@DefaultBean
