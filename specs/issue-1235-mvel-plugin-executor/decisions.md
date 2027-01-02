## D1: Module placement

**Choice:** `plugin-catalog-mcp`
**Alternatives:**
- New `plugin-executor-mvel` module — isolated dependency footprint, but heavy for one class and splits the playbook lifecycle across modules
**Rationale:** PlaybookDomain (creator) and McpCatalogProjection (consumer) already live here. Adding the executor completes the lifecycle in one module.
**Trade-offs:** plugin-catalog-mcp gains mvel3 and caffeine dependencies
**Sources:** plugin-catalog-mcp/pom.xml, PlaybookDomain.java, McpCatalogProjection.java
**Exploration:** quick
**Status:** captured

## D2: MVEL compilation approach

**Choice:** Direct MVEL3 APIs (`MVEL.map(...).block(script).compile()`)
**Alternatives:**
- Reuse `MvelExpressionEngine` — gets caching for free, but it's not a CDI bean, its lazy compilation infers types from first eval context (fragile for varying param shapes), and it adds a dependency on `expression-core`
**Rationale:** MVEL3 block compilation is a few lines, avoids coupling to expression engine internals designed for typed expression evaluation
**Trade-offs:** No shared compilation logic with expression engine; duplication is minimal (one static method)
**Sources:** expression-core MvelExpressionEngine.compileMapEvaluator, StepPluginExecutor pattern
**Exploration:** quick
**Status:** captured

## D3: Caching strategy

**Choice:** Caffeine cache keyed by `PluginIdentity`, with `maximumSize(256)` and `expireAfterAccess(1 hour)`
**Alternatives:**
- `ConcurrentHashMap` — simpler but unbounded; deleted playbooks leak compiled evaluators
- No cache — compile every call; MVEL3 is fast but repeated tool calls pay unnecessary cost
**Rationale:** Caffeine is already on the platform (secrets-cache-core), provides bounded eviction and access-based expiry with no manual invalidation needed
**Trade-offs:** Adds caffeine dependency to plugin-catalog-mcp
**Sources:** secrets-cache-core/pom.xml (existing Caffeine usage)
**Exploration:** quick
**Status:** captured
