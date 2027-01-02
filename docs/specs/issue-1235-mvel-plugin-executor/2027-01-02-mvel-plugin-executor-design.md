# MvelPluginExecutor Design

## Context

Phase 3 (#1229) delivered the PluginExecutor SPI and McpCatalogProjection. LLM-authored
playbooks created via PlaybookDomain are registered in the catalog with `ContentMode.STORED`
and format `mvel`, then projected as MCP tools by McpCatalogProjection. Invocation currently
fails because no executor supports this content mode/format combination — the
`NoOpPluginExecutor` fallback throws `UnsupportedOperationException`.

StepPluginExecutor (#1233) established the pattern: an `@ApplicationScoped` bean implementing
`PluginExecutor`, with `supports()` checking content mode + format.

## Design

### MvelPluginExecutor

A single class in `plugin-catalog-mcp` implementing `PluginExecutor`.

**Package:** `io.casehub.plugin.catalog.mcp`

**CDI wiring:** `@ApplicationScoped`. No `@Alternative` or `@Priority` needed —
`NoOpPluginExecutor` is `@DefaultBean` and is excluded by Quarkus CDI whenever any
normal-scoped bean of the same type exists.

**Constructor injection:**
- `PlaybookStore` — retrieves stored MVEL scripts by identity
- (No other dependencies — MVEL compilation is self-contained)

### supports()

```java
public boolean supports(PluginManifest manifest) {
    return manifest.content().mode() == ContentMode.STORED
        && "mvel".equals(manifest.content().format());
}
```

### execute()

1. Load script from `PlaybookStore.load(manifest.identity())`
2. If absent, throw `IllegalStateException` ("Script not found for: " + identity)
3. Look up compiled evaluator in Caffeine cache by `PluginIdentity`
4. On cache miss: compile via MVEL3 block API — `MVEL.map(Declaration.from(types)).out(Object.class).block(script).compile()`
5. Execute the compiled evaluator against the params map
6. Return the result

### Compilation

Uses MVEL3 APIs directly (same pattern as `MvelExpressionEngine.compileMapEvaluator`):

```java
Map<String, Type<?>> types = MVEL.getTypeMap(params);
Evaluator<Map<String, Object>, Void, Object> evaluator =
    MVEL.<Object>map(Declaration.from(types))
        .<Object>out(Object.class)
        .block(script)
        .compile();
```

The compiled evaluator is cached in a Caffeine cache keyed by `PluginIdentity`.

### Caching

```java
Cache<PluginIdentity, Evaluator<Map<String, Object>, Void, Object>> cache =
    Caffeine.newBuilder()
        .maximumSize(256)
        .expireAfterAccess(Duration.ofHours(1))
        .build();
```

- **Key:** `PluginIdentity` (name + version) — semantically immutable
- **Size bound:** 256 entries — well above expected playbook count
- **Expiry:** 1 hour after last access — deleted playbooks evict naturally
- **No manual invalidation:** identity immutability guarantees correctness

Note: the first call for a given playbook compiles with the actual parameter types from
that invocation. Subsequent calls reuse the compiled evaluator. MVEL3's map-based
compilation handles varying parameter values within the same type structure.

### Error handling

Three failure modes, each with distinct exception types:

| Failure | Exception | Message |
|---------|-----------|---------|
| Script not in store | `IllegalStateException` | "No script stored for playbook: {name}:{version}" |
| MVEL compilation error | Wrapped as `RuntimeException` | "Failed to compile MVEL playbook: {name}" + cause |
| Runtime execution error | Wrapped as `RuntimeException` | "MVEL playbook execution failed: {name}" + cause |

### Dependencies

Added to `plugin-catalog-mcp/pom.xml`:

```xml
<dependency>
    <groupId>org.mvel</groupId>
    <artifactId>mvel3</artifactId>
</dependency>
<dependency>
    <groupId>com.github.ben-manes.caffeine</groupId>
    <artifactId>caffeine</artifactId>
</dependency>
```

Both versions are managed by the parent BOM.

## Testing

### Unit tests (MvelPluginExecutorTest)

Follow the StepPluginExecutorTest pattern — plain JUnit 5, no CDI:

1. **supports() positive** — STORED + mvel → true
2. **supports() negative: wrong mode** — REFERENCED + mvel → false
3. **supports() negative: wrong format** — STORED + java → false
4. **execute() happy path** — store a script, execute with params, verify result
5. **execute() script not found** — empty store → IllegalStateException
6. **execute() compilation error** — malformed script → RuntimeException
7. **execute() runtime error** — script that throws → RuntimeException
8. **caching** — execute twice, verify store.load() called once (cache hit on second)

### Integration coverage

Existing `McpCatalogProjectionIntegrationTest` should be extended to verify
end-to-end: PlaybookDomain creates a playbook → McpCatalogProjection projects it →
tool invocation routes to MvelPluginExecutor → result returned.

## References

- `plugin-manifest-api/.../PluginExecutor.java` — SPI contract
- `yaml-step-runtime/.../StepPluginExecutor.java` — pattern to follow (REFERENCED + java)
- `plugin-catalog-core/.../NoOpPluginExecutor.java` — @DefaultBean fallback being displaced
- `plugin-catalog-mcp/.../PlaybookDomain.java` — creates STORED + mvel playbooks
- `plugin-catalog-mcp/.../McpCatalogProjection.java` — iterates executors via Instance<PluginExecutor>
- `plugin-manifest-api/.../PlaybookStore.java` — script storage SPI
- `expression-core/.../MvelExpressionEngine.java` — MVEL3 compilation reference
- casehubio/platform#1233 — StepPluginExecutor (established pattern)
- casehubio/platform#1229 — Phase 3 (PluginExecutor SPI, McpCatalogProjection)
