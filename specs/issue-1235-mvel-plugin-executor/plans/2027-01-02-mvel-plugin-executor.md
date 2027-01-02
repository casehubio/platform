# MvelPluginExecutor Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use
> subagent-driven-development (recommended) or executing-plans to
> implement this plan task-by-task. Each task follows TDD
> (test-driven-development) and uses ide-tooling for structural
> editing. Steps use checkbox (`- [ ]`) syntax for tracking.

**Spec:** `docs/specs/issue-1235-mvel-plugin-executor/2027-01-02-mvel-plugin-executor-design.md`
**Focal issue:** #1235 — Implement MvelPluginExecutor for LLM-authored playbooks
**Issue group:** #1235

**Goal:** Enable LLM-authored MVEL playbooks to be callable as MCP tools by implementing a PluginExecutor that loads, compiles, and executes stored MVEL scripts.

**Architecture:** A single `MvelPluginExecutor` class in `plugin-catalog-mcp` implements the `PluginExecutor` SPI for `ContentMode.STORED` + format `mvel`. It loads scripts from `PlaybookStore`, compiles them via MVEL3 block API, caches compiled evaluators in Caffeine, and executes against incoming parameters.

**Tech Stack:** Java 21, Quarkus 3.39.3, MVEL3 3.0.0-alpha2, Caffeine (Quarkus BOM)

## Global Constraints

- `mvel3` version managed by casehub-parent BOM (3.0.0-alpha2) — no version tag in module POM
- `caffeine` version managed by Quarkus BOM — no version tag in module POM
- Follow `StepPluginExecutor` pattern: `@ApplicationScoped`, constructor injection, no `@Alternative`/`@Priority`
- `PluginIdentity` is semantically immutable (name + version) — safe cache key
- MVEL3 requires `System.setProperty("mvel3.compiler.lambda.persistence", "false")` (see `MvelExpressionEngine` static init)

---

## Batch 1: MvelPluginExecutor — core implementation and unit tests

### Task 1: Add dependencies and implement MvelPluginExecutor with full unit tests

**Files:**
- Modify: `plugin-catalog-mcp/pom.xml` (add mvel3 and caffeine dependencies)
- Create: `plugin-catalog-mcp/src/main/java/io/casehub/plugin/catalog/mcp/MvelPluginExecutor.java`
- Create: `plugin-catalog-mcp/src/test/java/io/casehub/plugin/catalog/mcp/MvelPluginExecutorTest.java`

**Interfaces:**
- Consumes: `PluginExecutor` SPI (from `plugin-manifest-api`), `PlaybookStore` SPI (from `plugin-manifest-api`)
- Produces: `MvelPluginExecutor` — `@ApplicationScoped` bean implementing `PluginExecutor`
- Discovery: CDI `@ApplicationScoped` — discovered via `Instance<PluginExecutor>` injection in `McpCatalogProjection`

**Test cases:**
1. supports returns true for STORED mode with mvel format — happy path
2. supports returns false for REFERENCED mode with mvel format — boundary
3. supports returns false for STORED mode with java format — boundary
4. execute loads script and returns computed result — happy path
5. execute throws IllegalStateException when script not in store — error
6. execute throws RuntimeException on malformed MVEL script — error
7. execute throws RuntimeException on script runtime error — error
8. execute caches compiled evaluator across calls — caching

- [ ] **Step 1: Add mvel3 and caffeine dependencies to plugin-catalog-mcp pom.xml**

Add to `plugin-catalog-mcp/pom.xml` `<dependencies>` section:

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

- [ ] **Step 2: Write failing tests for supports() (cases 1-3)**

```java
package io.casehub.plugin.catalog.mcp;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

class MvelPluginExecutorTest {

    private InlinePlaybookStore store;
    private MvelPluginExecutor executor;

    @BeforeEach
    void setUp() {
        store = new InlinePlaybookStore();
        executor = new MvelPluginExecutor(store);
    }

    @Test
    void supportsStoredMvelManifests() {
        var manifest = manifest("my-playbook", ContentMode.STORED, "mvel");
        assertThat(executor.supports(manifest)).isTrue();
    }

    @Test
    void doesNotSupportReferencedManifests() {
        var manifest = manifest("my-playbook", ContentMode.REFERENCED, "mvel");
        assertThat(executor.supports(manifest)).isFalse();
    }

    @Test
    void doesNotSupportNonMvelFormat() {
        var manifest = manifest("my-playbook", ContentMode.STORED, "java");
        assertThat(executor.supports(manifest)).isFalse();
    }

    private static PluginManifest manifest(String name, ContentMode mode, String format) {
        var cap = new Capability("playbook", name, "1");
        return new PluginManifest(
            new PluginIdentity(name, "1", null),
            new PluginCapabilities(List.of(cap), List.of()),
            new PluginDiscoverability("desc", List.of(), List.of(), null, null),
            new PluginContent(mode, format, null),
            new PluginLifecycle(LifecycleStatus.ACTIVE, null));
    }

    private static class InlinePlaybookStore implements PlaybookStore {
        private final Map<String, String> scripts = new java.util.concurrent.ConcurrentHashMap<>();

        void put(String name, String version, String script) {
            scripts.put(name + ":" + version, script);
        }

        @Override
        public void store(PluginIdentity identity, String content) {
            scripts.put(identity.name() + ":" + identity.version(), content);
        }

        @Override
        public Optional<String> load(PluginIdentity identity) {
            return Optional.ofNullable(scripts.get(identity.name() + ":" + identity.version()));
        }

        @Override
        public void remove(PluginIdentity identity) {
            scripts.remove(identity.name() + ":" + identity.version());
        }

        @Override
        public List<PluginIdentity> list() {
            return List.of();
        }
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `mvn --batch-mode test -pl plugin-catalog-mcp -Dtest=MvelPluginExecutorTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: compilation failure (MvelPluginExecutor does not exist yet)

- [ ] **Step 4: Write MvelPluginExecutor implementation**

```java
package io.casehub.plugin.catalog.mcp;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.casehub.plugin.manifest.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.mvel3.Evaluator;
import org.mvel3.MVEL;
import org.mvel3.Type;
import org.mvel3.transpiler.context.Declaration;

import java.time.Duration;
import java.util.Map;

@ApplicationScoped
public class MvelPluginExecutor implements PluginExecutor {

    static {
        System.setProperty("mvel3.compiler.lambda.persistence", "false");
    }

    private final PlaybookStore store;
    private final Cache<PluginIdentity, Evaluator<Map<String, Object>, Void, Object>> cache;

    @Inject
    public MvelPluginExecutor(PlaybookStore store) {
        this.store = store;
        this.cache = Caffeine.newBuilder()
            .maximumSize(256)
            .expireAfterAccess(Duration.ofHours(1))
            .build();
    }

    @Override
    public boolean supports(PluginManifest manifest) {
        return manifest.content().mode() == ContentMode.STORED
            && "mvel".equals(manifest.content().format());
    }

    @Override
    public Object execute(PluginManifest manifest, Map<String, Object> params) {
        PluginIdentity identity = manifest.identity();

        String script = store.load(identity)
            .orElseThrow(() -> new IllegalStateException(
                "No script stored for playbook: " + identity.name() + ":" + identity.version()));

        Evaluator<Map<String, Object>, Void, Object> evaluator = cache.get(identity,
            id -> compile(script, params, identity));

        try {
            return evaluator.eval(params);
        } catch (Exception e) {
            throw new RuntimeException(
                "MVEL playbook execution failed: " + identity.name(), e);
        }
    }

    private Evaluator<Map<String, Object>, Void, Object> compile(
            String script, Map<String, Object> params, PluginIdentity identity) {
        try {
            Map<String, Type<?>> types = MVEL.getTypeMap(params);
            return MVEL.<Object>map(Declaration.from(types))
                .<Object>out(Object.class)
                .block(script)
                .compile();
        } catch (Exception e) {
            throw new RuntimeException(
                "Failed to compile MVEL playbook: " + identity.name(), e);
        }
    }
}
```

- [ ] **Step 5: Run supports() tests to verify they pass**

Run: `mvn --batch-mode test -pl plugin-catalog-mcp -Dtest=MvelPluginExecutorTest#supportsStoredMvelManifests+doesNotSupportReferencedManifests+doesNotSupportNonMvelFormat`
Expected: 3 PASSED

- [ ] **Step 6: Write failing tests for execute() (cases 4-8)**

Add to `MvelPluginExecutorTest`:

```java
@Test
void executesScriptAndReturnsResult() {
    store.put("greet", "1", "var greeting = 'Hello ' + name; greeting;");
    var manifest = manifest("greet", ContentMode.STORED, "mvel");
    var result = executor.execute(manifest, Map.of("name", "World"));
    assertThat(result).isEqualTo("Hello World");
}

@Test
void executesScriptWithMapResult() {
    store.put("compute", "1",
        "var result = new java.util.HashMap(); result.put('sum', a + b); result;");
    var manifest = manifest("compute", ContentMode.STORED, "mvel");
    @SuppressWarnings("unchecked")
    var result = (Map<String, Object>) executor.execute(manifest, Map.of("a", 2, "b", 3));
    assertThat(result).containsEntry("sum", 5);
}

@Test
void throwsWhenScriptNotInStore() {
    var manifest = manifest("missing", ContentMode.STORED, "mvel");
    assertThatThrownBy(() -> executor.execute(manifest, Map.of()))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("missing:1");
}

@Test
void throwsOnCompilationError() {
    store.put("bad-syntax", "1", "this is not valid mvel {{{");
    var manifest = manifest("bad-syntax", ContentMode.STORED, "mvel");
    assertThatThrownBy(() -> executor.execute(manifest, Map.of()))
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("Failed to compile");
}

@Test
void throwsOnRuntimeError() {
    store.put("null-deref", "1", "var x = null; x.toString();");
    var manifest = manifest("null-deref", ContentMode.STORED, "mvel");
    assertThatThrownBy(() -> executor.execute(manifest, Map.of()))
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("execution failed");
}

@Test
void cachesCompiledEvaluator() {
    store.put("cached", "1", "'result';");
    var manifest = manifest("cached", ContentMode.STORED, "mvel");
    executor.execute(manifest, Map.of());
    store.put("cached", "1", "'different';");
    var result = executor.execute(manifest, Map.of());
    assertThat(result).isEqualTo("result");
}
```

- [ ] **Step 7: Run all tests to verify execute() tests pass**

Run: `mvn --batch-mode test -pl plugin-catalog-mcp -Dtest=MvelPluginExecutorTest`
Expected: 9 PASSED (3 supports + 6 execute)

- [ ] **Step 8: Commit**

```bash
git add plugin-catalog-mcp/pom.xml
git add plugin-catalog-mcp/src/main/java/io/casehub/plugin/catalog/mcp/MvelPluginExecutor.java
git add plugin-catalog-mcp/src/test/java/io/casehub/plugin/catalog/mcp/MvelPluginExecutorTest.java
git commit -m "feat: implement MvelPluginExecutor for MVEL playbooks

Implement PluginExecutor for ContentMode.STORED + mvel format.
Loads scripts from PlaybookStore, compiles via MVEL3 block API,
caches compiled evaluators in Caffeine.

Refs #1235
Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

## Batch 2: Integration test — end-to-end playbook invocation

### Task 2: Add MVEL playbook integration test to McpCatalogProjectionIntegrationTest

**Files:**
- Modify: `plugin-catalog-mcp/src/test/java/io/casehub/plugin/catalog/mcp/McpCatalogProjectionIntegrationTest.java`

**Interfaces:**
- Consumes: `MvelPluginExecutor` (from Task 1), `StubPluginCatalog`, `StubToolManager`, `InMemoryPlaybookStore` (existing test helpers)
- Produces: Integration test verifying full lifecycle (create playbook → project → invoke → result)
- Discovery: Not applicable

**Test cases:**
1. Full lifecycle: store MVEL script, register manifest, project as tool, invoke via tool manager, verify result — end-to-end happy path
2. Error propagation: store bad script, register, invoke, verify error response — end-to-end error

- [ ] **Step 1: Write integration test for MVEL playbook lifecycle**

Add to `McpCatalogProjectionIntegrationTest`. The setUp needs to include both the `StepPluginExecutor` and the new `MvelPluginExecutor`, and the `projectedNamespaces` list needs to include `"playbook"`:

```java
@Test
void mvelPlaybook_fullLifecycle() {
    var playbookStore = new io.casehub.plugin.catalog.core.InMemoryPlaybookStore();
    var mvelExecutor = new MvelPluginExecutor(playbookStore);
    var serviceRegistry = new MapServiceRegistry();
    var stepExecutor = new StepPluginExecutor(stepRegistry, serviceRegistry);

    var projectionWithPlaybooks = new McpCatalogProjection(
        catalog, domainModelRegistry, toolManager,
        List.of(stepExecutor, mvelExecutor),
        List.of("step.primitive", "playbook"));

    var identity = new PluginIdentity("greet-user", "1", null);
    playbookStore.store(identity, "var greeting = 'Hello ' + name; greeting;");

    var cap = new Capability("playbook", "greet-user", "1");
    var manifest = new PluginManifest(
        identity,
        new PluginCapabilities(List.of(cap), List.of()),
        new PluginDiscoverability("Greets a user", List.of(), List.of(), null, null),
        new PluginContent(ContentMode.STORED, "mvel", null),
        new PluginLifecycle(LifecycleStatus.ACTIVE, null));

    catalog.add(manifest);
    projectionWithPlaybooks.onCatalogStartupComplete(new CatalogStartupComplete(1));

    assertThat(projectionWithPlaybooks.projectedToolNames())
        .containsExactly("step_greet_user");

    var response = toolManager.invoke("step_greet_user", Map.of("name", "Alice"));
    assertThat(response.isError()).isFalse();
    assertThat(response.firstContent().asText().text()).contains("Hello Alice");
}

@Test
void mvelPlaybook_runtimeError_returnsErrorResponse() {
    var playbookStore = new io.casehub.plugin.catalog.core.InMemoryPlaybookStore();
    var mvelExecutor = new MvelPluginExecutor(playbookStore);

    var projectionWithPlaybooks = new McpCatalogProjection(
        catalog, domainModelRegistry, toolManager,
        List.of(mvelExecutor),
        List.of("playbook"));

    var identity = new PluginIdentity("bad-playbook", "1", null);
    playbookStore.store(identity, "var x = null; x.toString();");

    var cap = new Capability("playbook", "bad-playbook", "1");
    var manifest = new PluginManifest(
        identity,
        new PluginCapabilities(List.of(cap), List.of()),
        new PluginDiscoverability("A bad playbook", List.of(), List.of(), null, null),
        new PluginContent(ContentMode.STORED, "mvel", null),
        new PluginLifecycle(LifecycleStatus.ACTIVE, null));

    catalog.add(manifest);
    projectionWithPlaybooks.onCatalogStartupComplete(new CatalogStartupComplete(1));

    var response = toolManager.invoke("step_bad_playbook", Map.of());
    assertThat(response.isError()).isTrue();
}
```

- [ ] **Step 2: Add required imports**

Add to the imports section of `McpCatalogProjectionIntegrationTest`:

```java
import io.casehub.plugin.catalog.core.InMemoryPlaybookStore;
```

- [ ] **Step 3: Run integration tests**

Run: `mvn --batch-mode test -pl plugin-catalog-mcp -Dtest=McpCatalogProjectionIntegrationTest`
Expected: all tests PASSED (existing + 2 new)

- [ ] **Step 4: Run full module test suite**

Run: `mvn --batch-mode test -pl plugin-catalog-mcp`
Expected: all tests PASSED

- [ ] **Step 5: Commit**

```bash
git add plugin-catalog-mcp/src/test/java/io/casehub/plugin/catalog/mcp/McpCatalogProjectionIntegrationTest.java
git commit -m "test: add MVEL playbook integration tests

End-to-end test: PlaybookStore → MvelPluginExecutor → McpCatalogProjection
→ tool invocation → result. Covers happy path and error propagation.

Refs #1235
Co-Authored-By: Claude Opus 4.6 (1M context) <noreply@anthropic.com>"
```

### Task 3: System verification — full build

**Files:** None (verification only)

**Interfaces:**
- Consumes: All prior tasks
- Produces: Verified build
- Discovery: Not applicable

**Test cases:**
1. Full Maven build passes — system verification

- [ ] **Step 1: Run full project build**

Run: `mvn --batch-mode install -pl plugin-catalog-mcp -am`
Expected: BUILD SUCCESS

- [ ] **Step 2: Verify no test regressions in dependent modules**

Run: `mvn --batch-mode test -pl plugin-catalog-mcp`
Expected: all tests PASSED, no failures

## References

- `docs/specs/issue-1235-mvel-plugin-executor/2027-01-02-mvel-plugin-executor-design.md` — design spec
- `plugin-manifest-api/.../PluginExecutor.java:5` — SPI contract
- `yaml-step-runtime/.../StepPluginExecutor.java:15` — reference implementation pattern
- `plugin-catalog-core/.../NoOpPluginExecutor.java:12` — @DefaultBean fallback
- `plugin-catalog-mcp/.../McpCatalogProjection.java:24` — executor invocation via Instance<PluginExecutor>
- `plugin-catalog-mcp/.../PlaybookDomain.java:13` — creates STORED + mvel manifests
- `plugin-manifest-api/.../PlaybookStore.java:6` — script storage SPI
- `expression-core/.../MvelExpressionEngine.java:18` — MVEL3 compilation reference
- `plugin-catalog-mcp/.../McpCatalogProjectionIntegrationTest.java:16` — integration test pattern
- `plugin-catalog-core/.../InMemoryPlaybookStore.java:16` — test PlaybookStore impl
- GitHub #1235 — focal issue
- GitHub #1233 — StepPluginExecutor (established pattern)
