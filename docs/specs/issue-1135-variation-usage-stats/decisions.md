## D1: Hit tracking inside the corpus

**Choice:** Per-variation hit count and last-hit timestamp tracked inside `InMemoryManagedVariationCorpus.lookup()` and `lookupWithTemplates()`
**Alternatives:**
- Track in the caller (TemplateBackedIntentNormaliser) — misses direct corpus lookups, only catches matches through the normaliser
**Rationale:** The corpus is the single point where matches happen. One `AtomicLong.incrementAndGet()` per match — same pattern as IntentMetrics.
**Trade-offs:** Corpus gains usage-tracking responsibility alongside matching
**Sources:** `InMemoryManagedVariationCorpus.lookup()`, `IntentMetrics` AtomicLong pattern
**Exploration:** quick
**Status:** captured

## D2: Split concerns — hits in corpus, misses/coverage in IntentMetrics

**Choice:** Hit count and last-hit live in the corpus (per-variation). Miss rate and coverage score live in `IntentMetrics` (per-intent within namespace).
**Alternatives:**
- All tracking in corpus — requires intent-awareness in the corpus layer, which it doesn't have (lookup takes a surface form, not an intent name)
- All tracking in IntentMetrics — per-variation granularity doesn't belong in a namespace-level counter class
**Rationale:** Separation of concerns. The corpus knows which variation matched but not which intent was queried. IntentMetrics knows the intent context. Coverage score is derivable from existing `mechanicalResolves` and `llmFallthroughs`.
**Trade-offs:** Two data sources for a combined view — reporting joins them
**Sources:** `IntentMetrics.snapshot()`, `InMemoryManagedVariationCorpus.lookup()`
**Exploration:** quick
**Depends on:** D1
**Status:** captured

## D3: Dead variation detection — computed on demand

**Choice:** Dead variation report computed at query time by scanning `hitCount == 0 && createdAt < now - threshold`
**Alternatives:**
- Background sweep with scheduler — adds CDI timer, flagging state, and scheduler complexity for a report that's queried infrequently
**Rationale:** The data is already there (createdAt from #1134, hitCount from D1). Single pass over the corpus is cheap for a management query. No scheduler, no extra state.
**Trade-offs:** Report cost scales with corpus size — acceptable for management queries
**Sources:** `VariationDetail.createdAt`, #1134 provenance metadata
**Exploration:** quick
**Depends on:** D1
**Status:** captured

## D4: Extend VariationDetail with usage fields

**Choice:** Add `long hitCount` and `Instant lastHitAt` to the existing `VariationDetail` record
**Alternatives:**
- Separate `VariationUsageStats` record — consumers must join two data sources for the same variation
**Rationale:** Provenance and usage are facets of the same entity. VariationDetail is management-only (not on the hot path), so extra fields cost nothing. Single record avoids a join.
**Trade-offs:** VariationDetail grows from 4 to 6 fields
**Sources:** `VariationDetail` record from #1134
**Exploration:** quick
**Depends on:** D2
**Status:** captured

## D5: Dual reporting surface — DomainReportProvider + API

**Choice:** `VariationUsageReportProvider` implements `DomainReportProvider` for namespace-level summary stats. `VariationCorpusApi` gains `deadVariations()` for per-variation detail.
**Alternatives:**
- API only — misses the MCP health dashboard integration
- DomainReport only — no per-variation detail for operators
**Rationale:** DomainReport is the standard MCP health surface (summary). The management API provides drill-down. Both consumers are served.
**Trade-offs:** Two integration points to maintain
**Sources:** `DomainReportProvider`, `VariationCorpusApi` from #1134
**Exploration:** quick
**Depends on:** D2, D4
**Status:** captured
