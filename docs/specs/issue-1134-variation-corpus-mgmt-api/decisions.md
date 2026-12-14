## D1: Approval queue — opt-in via namespace config

**Choice:** Approval queue is opt-in per namespace via a config flag (e.g. `approvalRequired` on `NamespaceMatchConfig`)
**Alternatives:**
- Always-on approval — simpler model but adds friction to low-risk namespaces where fast learning is the point
**Rationale:** Fits the existing governance pattern on `NamespaceMatchConfig`. Namespaces that benefit from fast learning aren't forced into manual curation.
**Trade-offs:** Two code paths (queued vs direct registration) instead of one
**Sources:** `NamespaceMatchConfig.governance()` in template-registry-api, #1132 cross-namespace design
**Exploration:** quick
**Status:** captured

## D2: Variation metadata — provenance only, no usage tracking

**Choice:** Track per-variation provenance (source, timestamp, creator) but not usage metrics (hit count, last matched)
**Alternatives:**
- Full metadata including usage — adds contention on the hot lookup path for metrics that aren't operationally critical
**Rationale:** Provenance is captured at registration time with no runtime cost. Usage stats belong in #1135 (Variation-usage-stats) which is already queued.
**Trade-offs:** Management UI can't show "most used" or "never matched" until #1135 lands
**Sources:** `InMemoryManagedVariationCorpus.lookup()`, #1135 in queue
**Exploration:** quick
**Status:** captured

## D3: Bulk import respects approval config

**Choice:** Imported variations respect the namespace's approval queue setting, with a `force` flag to bypass
**Alternatives:**
- Always active on import — bulk import becomes a backdoor around approval gating
- Always pending on import — adds friction for seeding new namespaces from known-good corpora
**Rationale:** Consistent behaviour — the namespace config is the single source of truth for whether variations need review. Force flag covers the legitimate bypass case (seeding).
**Trade-offs:** Operators must remember to use force flag when seeding, or disable approval temporarily
**Sources:** VariationSeedingService, VariationCorpusApi.registerVariation()
**Exploration:** quick
**Status:** captured

## D4: Template management — separate operations from literal variations

**Choice:** Dedicated listTemplates, removeTemplate, registerTemplate operations on VariationCorpusApi, separate from literal variation operations
**Alternatives:**
- Unified operations returning both types distinguished by a type field — bloats response records with optional fields, consumers must type-check every entry
**Rationale:** Templates have fundamentally different structure (slot names, types, pattern elements). Separate operations give clean contracts and match the existing SPI split on ManagedVariationCorpus.
**Trade-offs:** More operations on the API surface
**Sources:** ManagedVariationCorpus.allTemplates(), ManagedVariationCorpus.removeTemplate(), #1141 design
**Exploration:** quick
**Status:** captured

## D5: Approval queue — pluggable SPI, not built into platform

**Choice:** Platform-api defines a `PendingVariationHandler` SPI. `@DefaultBean` no-op auto-approves (preserves current behaviour). Work or any downstream displaces with a real implementation.
**Alternatives:**
- Build approval queue directly in platform — reinvents what casehub-work provides, platform shouldn't own workflow mechanics
- Depend on casehub-work — wrong dependency direction (work is downstream of platform)
**Rationale:** Standard platform displacement pattern. Platform defines the contract, downstream provides the implementation. Namespace config flag controls whether variations route through the handler.
**Trade-offs:** Approval queue doesn't work out-of-the-box until a downstream provides an implementation
**Sources:** @DefaultBean displacement pattern (contributor-guide §@DefaultBean Displacement Pattern), NoOpCaseMemoryStore, NoOpServiceConnectionProvider
**Exploration:** quick
**Depends on:** D1
**Status:** captured
