# VariationCorpus Management API — Design Spec

**Issue:** casehubio/platform#1071
**Branch:** issue-561-normalisationchain-governance
**Date:** 2026-12-08

## 1. Summary

Add a management API surface for the VariationCorpus SPI: MCP + REST endpoints for browsing, searching, registering, and removing variations; corpus statistics; normaliser chain introspection; and normalisation preview. No changes to the existing `VariationCorpus` SPI contract.

## 2. Architecture

### 2.1 New types in platform-api (`io.casehub.platform.api.nlp`)

**ManagedVariationCorpus** — extends `VariationCorpus` with management operations:

```java
public interface ManagedVariationCorpus extends VariationCorpus {
    boolean remove(String canonical, String surfaceForm);
    boolean removeCanonical(String canonical);
    Set<String> allCanonicals();
    Set<String> search(String query);
    Instant lastUpdated();
}
```

- `remove(canonical, surfaceForm)` removes a single variation; returns true if it existed.
- `removeCanonical(canonical)` removes the canonical and all its variations; returns true if it existed.
- `allCanonicals()` returns all canonical forms in the corpus.
- `search(query)` returns surface forms matching a case-insensitive substring query across both canonicals and surface forms.
- `lastUpdated()` returns the timestamp of the last mutation (register or remove). Null if never mutated.

**VariationCorpusRegistry** — SPI for named corpus discovery:

```java
public interface VariationCorpusRegistry {
    void register(String name, ManagedVariationCorpus corpus);
    Optional<ManagedVariationCorpus> resolve(String name);
    Map<String, ManagedVariationCorpus> discover();
    boolean deregister(String name);
}
```

**CorpusDescriptor** — read-only snapshot for API responses:

```java
public record CorpusDescriptor(String name, int size, int canonicalCount, Instant lastUpdated) {}
```

**TextNormaliserDescriptor** — describes a stage in the normalisation chain:

```java
public record TextNormaliserDescriptor(String name, String className) {}
```

**VariationCorpusApi** — the management interface:

```java
@McpDomain("variation-corpus")
public interface VariationCorpusApi {

    @PlatformQuery("List all registered variation corpora with stats")
    List<CorpusDescriptor> listCorpora();

    @PlatformQuery("Browse variations in a corpus, optionally filtered by prefix")
    List<VariationEntry> listVariations(String corpus, Optional<String> prefix, Optional<Integer> limit);

    @PlatformQuery("Search for surface forms matching a query across canonical and variation forms")
    List<VariationEntry> searchVariations(String corpus, String query);

    @PlatformMutation("Register a surface form variation for a canonical entry")
    VariationEntry registerVariation(String corpus, String canonical, String surfaceForm);

    @PlatformMutation("Remove a surface form variation from a canonical entry")
    boolean removeVariation(String corpus, String canonical, String surfaceForm);

    @PlatformQuery("Get detailed statistics for a corpus")
    CorpusStats corpusStats(String corpus);

    @PlatformQuery("List active TextNormaliser chain configuration")
    List<TextNormaliserDescriptor> listNormalisers();

    @PlatformQuery("Preview normalisation result for input text")
    NormalisedText normalise(String text);
}
```

**VariationEntry** — represents a canonical form with its variations:

```java
public record VariationEntry(String canonical, Set<String> variations) {}
```

**CorpusStats** — detailed statistics for a corpus:

```java
public record CorpusStats(String name, int size, int canonicalCount,
                          int totalVariationCount, Instant lastUpdated) {}
```

- `size` = number of distinct canonical entries (same as `VariationCorpus.size()`).
- `canonicalCount` = same as size (included for clarity in API responses).
- `totalVariationCount` = sum of all variation sets across all canonicals.

### 2.2 Implementation in platform module

**InMemoryManagedVariationCorpus** — `ConcurrentHashMap<String, Set<String>>` keyed by canonical form, mapping to surface-form sets. Thread-safe. Volatile `lastUpdated` timestamp updated on every mutation.

- `lookup(surfaceForm)` scans all entries for a matching surface form or canonical. For fast lookup, maintains a reverse index `ConcurrentHashMap<String, String>` mapping surface forms to their canonical.
- `register(canonical, variations)` merges variations and updates the reverse index.
- `remove(canonical, surfaceForm)` removes from both maps.
- `search(query)` scans canonicals and the reverse index for case-insensitive substring matches.

**DefaultVariationCorpusRegistry** — `@ApplicationScoped` with `ConcurrentHashMap<String, ManagedVariationCorpus>`. Auto-discovers CDI `ManagedVariationCorpus` beans at `@PostConstruct` via `Instance<ManagedVariationCorpus>`. Beans are registered using `@Named` value as the corpus name. Beans without `@Named` are registered using the simple class name in kebab-case.

**VariationCorpusService** — `@ApplicationScoped` implements `VariationCorpusApi`. Injected dependencies:
- `VariationCorpusRegistry` for corpus operations
- `Instance<TextNormaliser>` for `listNormalisers()` and `normalise(text)`

For `listNormalisers()`: iterates `Instance<TextNormaliser>` and builds descriptors from each bean's class name. For `NormalisationChain` instances, flattens to show individual stages.

For `normalise(text)`: if a `NormalisationChain` bean exists (injected as `Instance<NormalisationChain>`), uses it directly — this is the expected production path where consumers compose their chain via CDI. Otherwise, composes all discovered `TextNormaliser` beans into a chain and runs normalisation. This fallback handles test setups where individual normalisers are registered without an explicit chain.

The registry returns empty results when no corpora are registered — the API handles this gracefully. No separate NoOp bean is needed since the registry lives in `platform/` alongside the API service.

### 2.3 Endpoint generation

The `graphql-generator` APT processes `VariationCorpusApi` to generate:
- JAX-RS `@Path` REST resource
- `@GraphQLApi` resolver

No hand-written REST or GraphQL code needed.

### 2.4 Module placement

| Artifact | Module |
|----------|--------|
| `VariationCorpusApi`, `ManagedVariationCorpus`, records | `platform-api/` |
| `InMemoryManagedVariationCorpus`, `DefaultVariationCorpusRegistry`, `VariationCorpusService`, `NoOpVariationCorpusRegistry` | `platform/` |

No new Maven module. The in-memory implementation lives in `platform/` alongside `InMemoryModelRegistry`. It serves both as the default implementation and as the test-time implementation — consumers construct `InMemoryManagedVariationCorpus` directly in tests without CDI.

## 3. Qhorus integration

When `CorpusApprovalService.approve()` succeeds, it additionally calls `VariationCorpusRegistry.resolve("governance").register(canonical, Set.of(surfaceForm))` to register the approved pattern as a variation. This requires qhorus to inject `VariationCorpusRegistry` (from platform-api, already a dependency).

The deactivation path (`CorpusApprovalService.deactivate()`) calls `removeVariation` on the same corpus.

This is a one-directional integration: qhorus writes to the platform corpus; the management API reads it. No circular dependency.

## 4. Testing strategy

- **Unit tests for InMemoryManagedVariationCorpus**: register, lookup, remove, search, allCanonicals, concurrent access. Pure Java, no CDI.
- **Unit tests for DefaultVariationCorpusRegistry**: register, resolve, discover, deregister. Pure Java with manually constructed corpora.
- **Unit tests for VariationCorpusService**: mock registry, verify delegation and normaliser chain composition.
- **CDI wiring test**: `@QuarkusTest` verifying beans are discovered, `@Named` corpora registered, API endpoints respond.
- Existing platform tests must pass unchanged.

## 5. Scope boundaries

**In scope:**
- All types listed in §2.1
- In-memory implementation in platform/
- Endpoint generation via graphql-generator
- Tests

**Out of scope:**
- JPA-backed persistence (future work)
- Qhorus integration code changes (separate issue)
- Changes to existing `VariationCorpus` SPI contract
- UI for corpus management

## References

- `platform-api/.../nlp/VariationCorpus.java` — existing SPI
- `platform-api/.../nlp/TextNormaliser.java` — normaliser SPI
- `platform-api/.../nlp/NormalisationChain.java` — chain composite
- `platform-api/.../label/LabelApi.java` — @McpDomain pattern reference
- `platform-api/.../model/ModelRegistry.java` — registry pattern reference
- `qhorus/.../governance/CorpusExpansionService.java` — existing corpus workflow
- `qhorus/.../governance/CorpusExpansionMcpService.java` — existing MCP surface
- casehubio/platform#1071 — issue
- casehubio/platform#1065 — VariationCorpus SPI definition
- casehubio/platform#1052 — parent NLP SPI migration
