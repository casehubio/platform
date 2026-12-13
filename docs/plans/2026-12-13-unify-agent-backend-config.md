# Unify Agent Backend Config — Manifest-First for Claude, OpenAI, Gemini

> **For agentic workers:** REQUIRED SUB-SKILL: Use
> subagent-driven-development (recommended) or executing-plans to
> implement this plan task-by-task. Each task follows TDD
> (test-driven-development) and uses ide-tooling for structural
> editing. Steps use checkbox (`- [ ]`) syntax for tracking.

**Spec:** `docs/specs/issue-1003-unify-agent-backend-config/2026-12-13-unify-agent-backend-config-design.md`
**Focal issue:** #1003 — Unify agent backend configuration — agent-config.yaml as single source

**Goal:** Make `ClaudeBeans`, `OpenAiBeans`, and `GeminiBeans` read backend properties (model, timeout, concurrency, etc.) from `AgentManifestResult` first, with `@ConfigMapping` values as fallback — matching the pattern already in `OllamaBeans`.

**Architecture:** Each `*Beans` class gains a package-private static `resolve*Properties()` helper that takes a `Map<String, String>` from the manifest and the config interface. The producer methods call this helper after extracting manifest props via a shared `manifestProps(Instance<AgentManifestResult>, String vendor)` helper. Tests exercise the helper directly without CDI wiring.

**Tech Stack:** Java 21, Quarkus 3.39.3, CDI (`Instance<AgentManifestResult>`), JUnit 5, AssertJ, Mockito, `jakarta.enterprise.inject.Instance`

## Global Constraints

- `apiKey()` / `Optional<String> apiKey()` always delegates to `config.apiKey()` — credentials are handled upstream by `AgentManifestProcessor` → `LlmCredentialStore`
- `maxConcurrentSessions()` returns 0 when `AgentConcurrencyGate.isActive()`, regardless of manifest or config
- When `Instance<AgentManifestResult>` is not resolvable, all values fall back to `@ConfigMapping` — zero behaviour change without a manifest
- Vendor keys: CLI Claude → `"claude"`, Anthropic HTTP API → `"anthropic"`, OpenAI → `"openai"`, Gemini → `"gemini"`
- No `@ConfigMapping` interface is modified — existing `application.properties` deployments are unaffected

---

## Batch 1: ClaudeBeans — manifest-first for CLI client and Anthropic HTTP API

### Task 1: Add manifest-first to ClaudeBeans

**Files:**
- Modify: `agent-claude/src/main/java/io/casehub/platform/agent/claude/quarkus/ClaudeBeans.java`
- Create: `agent-claude/src/test/java/io/casehub/platform/agent/claude/quarkus/ClaudeBeansManifestTest.java`

**Interfaces:**
- Consumes: `AgentManifestResult`, `ProviderDeclaration`, `AgentConcurrencyGate`, `ClaudeAgentConfig`, `AnthropicChatModelConfig`
- Produces: two new package-private static helpers on `ClaudeBeans`:
  - `static ClaudeAgentProperties resolveClaudeCliProperties(Map<String, String> mp, ClaudeAgentConfig config, AgentConcurrencyGate gate)`
  - `static AnthropicChatModelProperties resolveAnthropicProperties(Map<String, String> mp, AnthropicChatModelConfig config)`
  - `static Map<String, String> manifestProps(Instance<AgentManifestResult> manifest, String vendor)`

- [ ] **Step 1: Write the failing test**

Create `ClaudeBeansManifestTest.java`:

```java
package io.casehub.platform.agent.claude.quarkus;

import io.casehub.platform.agent.AgentConcurrencyGate;
import io.casehub.platform.agent.CachePolicy;
import io.casehub.platform.agent.claude.AnthropicChatModelProperties;
import io.casehub.platform.agent.claude.ClaudeAgentProperties;
import io.casehub.platform.agent.claude.config.AnthropicChatModelConfig;
import io.casehub.platform.agent.claude.config.ClaudeAgentConfig;
import io.casehub.platform.agent.config.AgentManifestResult;
import jakarta.enterprise.inject.Instance;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClaudeBeansManifestTest {

    // --- CLI helpers ---

    @Test
    void claudeCli_manifestTimeoutOverridesConfig() {
        Map<String, String> mp = Map.of("default-timeout", "PT10M");
        ClaudeAgentProperties props = ClaudeBeans.resolveClaudeCliProperties(mp, cliConfig(), gate(false));
        assertThat(props.defaultTimeout()).isEqualTo(Duration.ofMinutes(10));
    }

    @Test
    void claudeCli_configTimeoutUsedWhenAbsentFromManifest() {
        ClaudeAgentProperties props = ClaudeBeans.resolveClaudeCliProperties(Map.of(), cliConfig(), gate(false));
        assertThat(props.defaultTimeout()).isEqualTo(Duration.ofMinutes(5));
    }

    @Test
    void claudeCli_manifestConcurrencyOverridesConfig() {
        Map<String, String> mp = Map.of("max-concurrent-sessions", "8");
        ClaudeAgentProperties props = ClaudeBeans.resolveClaudeCliProperties(mp, cliConfig(), gate(false));
        assertThat(props.maxConcurrentSessions()).isEqualTo(8);
    }

    @Test
    void claudeCli_gateZeroesConcurrency_regardlessOfManifest() {
        Map<String, String> mp = Map.of("max-concurrent-sessions", "8");
        ClaudeAgentProperties props = ClaudeBeans.resolveClaudeCliProperties(mp, cliConfig(), gate(true));
        assertThat(props.maxConcurrentSessions()).isEqualTo(0);
    }

    @Test
    void claudeCli_binaryPathAlwaysFromConfig() {
        ClaudeAgentProperties props = ClaudeBeans.resolveClaudeCliProperties(Map.of(), cliConfig(), gate(false));
        assertThat(props.binaryPath()).contains("claude");
    }

    // --- Anthropic HTTP API helpers ---

    @Test
    void anthropic_manifestModelOverridesConfig() {
        Map<String, String> mp = Map.of("default-model", "claude-3-haiku");
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(mp, anthropicConfig());
        assertThat(props.defaultModel()).isEqualTo("claude-3-haiku");
    }

    @Test
    void anthropic_configModelUsedWhenAbsentFromManifest() {
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(Map.of(), anthropicConfig());
        assertThat(props.defaultModel()).isEqualTo("claude-sonnet-4-20250514");
    }

    @Test
    void anthropic_manifestTimeoutOverridesConfig() {
        Map<String, String> mp = Map.of("default-timeout", "PT30S");
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(mp, anthropicConfig());
        assertThat(props.defaultTimeout()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void anthropic_manifestMaxTokensOverridesConfig() {
        Map<String, String> mp = Map.of("max-tokens", "4096");
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(mp, anthropicConfig());
        assertThat(props.maxTokens()).isEqualTo(4096);
    }

    @Test
    void anthropic_manifestCachePolicyOverridesConfig() {
        Map<String, String> mp = Map.of("cache-policy", "NONE");
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(mp, anthropicConfig());
        assertThat(props.cachePolicy()).isEqualTo(CachePolicy.NONE);
    }

    @Test
    void anthropic_apiKeyAlwaysFromConfig() {
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(Map.of(), anthropicConfig());
        assertThat(props.apiKey()).contains("sk-test");
    }

    // --- manifestProps helper ---

    @Test
    void manifestProps_returnsEmptyWhenNotResolvable() {
        @SuppressWarnings("unchecked")
        Instance<AgentManifestResult> inst = mock(Instance.class);
        when(inst.isResolvable()).thenReturn(false);
        assertThat(ClaudeBeans.manifestProps(inst, "anthropic")).isEmpty();
    }

    @Test
    void manifestProps_returnsVendorMapWhenResolvable() {
        AgentManifestResult result = new AgentManifestResult(
                Map.of(), null, List.of(),
                Map.of("anthropic", Map.of("default-model", "claude-3-haiku")));
        @SuppressWarnings("unchecked")
        Instance<AgentManifestResult> inst = mock(Instance.class);
        when(inst.isResolvable()).thenReturn(true);
        when(inst.get()).thenReturn(result);
        assertThat(ClaudeBeans.manifestProps(inst, "anthropic"))
                .containsEntry("default-model", "claude-3-haiku");
    }

    // --- stubs ---

    private static ClaudeAgentConfig cliConfig() {
        return new ClaudeAgentConfig() {
            public Optional<String> binaryPath() { return Optional.of("claude"); }
            public Duration defaultTimeout() { return Duration.ofMinutes(5); }
            public int maxConcurrentSessions() { return 4; }
        };
    }

    private static AnthropicChatModelConfig anthropicConfig() {
        return new AnthropicChatModelConfig() {
            public Optional<String> apiKey() { return Optional.of("sk-test"); }
            public String defaultModel() { return "claude-sonnet-4-20250514"; }
            public Duration defaultTimeout() { return Duration.ofMinutes(2); }
            public int maxTokens() { return 8192; }
            public CachePolicy cachePolicy() { return CachePolicy.SYSTEM_AND_TOOLS; }
        };
    }

    private static AgentConcurrencyGate gate(boolean active) {
        return () -> active;
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

```bash
mvn --batch-mode -pl agent-claude test -Dtest=ClaudeBeansManifestTest -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: compilation error — `resolveClaudeCliProperties`, `resolveAnthropicProperties`, `manifestProps` not defined on `ClaudeBeans`.

- [ ] **Step 3: Add helpers and update ClaudeBeans**

Use `ide_replace_member` to replace the full `ClaudeBeans` class body. The updated class:

```java
package io.casehub.platform.agent.claude.quarkus;

import io.casehub.platform.agent.AgentConcurrencyGate;
import io.casehub.platform.agent.CachePolicy;
import io.casehub.platform.agent.claude.AnthropicChatModelProperties;
import io.casehub.platform.agent.claude.AnthropicNativeChatModel;
import io.casehub.platform.agent.claude.ClaudeAgentClient;
import io.casehub.platform.agent.claude.ClaudeAgentProperties;
import io.casehub.platform.agent.claude.ClaudeAgentProvider;
import io.casehub.platform.agent.claude.config.AnthropicChatModelConfig;
import io.casehub.platform.agent.claude.config.ClaudeAgentConfig;
import io.casehub.platform.agent.config.AgentManifestResult;
import io.casehub.platform.agent.router.ChatModelBackend;
import io.casehub.platform.agent.router.SimpleChatModelBackend;
import io.quarkus.runtime.Startup;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Produces;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@Startup
@ApplicationScoped
public class ClaudeBeans {

    private ClaudeAgentClient client;

    static Map<String, String> manifestProps(Instance<AgentManifestResult> manifest, String vendor) {
        return manifest.isResolvable()
                ? manifest.get().providers().getOrDefault(vendor, Map.of())
                : Map.of();
    }

    static ClaudeAgentProperties resolveClaudeCliProperties(Map<String, String> mp,
                                                             ClaudeAgentConfig config,
                                                             AgentConcurrencyGate gate) {
        return new ClaudeAgentProperties() {
            public Optional<String> binaryPath() { return config.binaryPath(); }
            public Duration defaultTimeout() {
                String val = mp.get("default-timeout");
                return val != null ? Duration.parse(val) : config.defaultTimeout();
            }
            public int maxConcurrentSessions() {
                if (gate.isActive()) return 0;
                String val = mp.get("max-concurrent-sessions");
                return val != null ? Integer.parseInt(val) : config.maxConcurrentSessions();
            }
        };
    }

    static AnthropicChatModelProperties resolveAnthropicProperties(Map<String, String> mp,
                                                                    AnthropicChatModelConfig config) {
        return new AnthropicChatModelProperties() {
            public Optional<String> apiKey() { return config.apiKey(); }
            public String defaultModel() { return mp.getOrDefault("default-model", config.defaultModel()); }
            public Duration defaultTimeout() {
                String val = mp.get("default-timeout");
                return val != null ? Duration.parse(val) : config.defaultTimeout();
            }
            public int maxTokens() {
                String val = mp.get("max-tokens");
                return val != null ? Integer.parseInt(val) : config.maxTokens();
            }
            public CachePolicy cachePolicy() {
                String val = mp.get("cache-policy");
                return val != null ? CachePolicy.valueOf(val) : config.cachePolicy();
            }
        };
    }

    @Produces
    @ApplicationScoped
    public ClaudeAgentClient claudeAgentClient(ClaudeAgentConfig config, AgentConcurrencyGate gate,
                                               Instance<AgentManifestResult> manifest) {
        Map<String, String> mp = manifestProps(manifest, "claude");
        ClaudeAgentProperties props = resolveClaudeCliProperties(mp, config, gate);
        client = new ClaudeAgentClient(props);
        return client;
    }

    @Produces
    @ApplicationScoped
    public ClaudeAgentProvider claudeAgentProvider(ClaudeAgentClient client) {
        return new ClaudeAgentProvider(client);
    }

    @Produces
    @ApplicationScoped
    public ChatModelBackend anthropicChatModelBackend(AnthropicChatModelConfig config,
                                                      Instance<AgentManifestResult> manifest) {
        Map<String, String> mp = manifestProps(manifest, "anthropic");
        AnthropicChatModelProperties props = resolveAnthropicProperties(mp, config);
        var clientBuilder = com.anthropic.client.okhttp.AnthropicOkHttpClient.builder();
        props.apiKey().ifPresent(clientBuilder::apiKey);
        AnthropicNativeChatModel chatModel = new AnthropicNativeChatModel(
                clientBuilder.build(), props.defaultModel(), props.defaultTimeout(),
                props.maxTokens(), props.cachePolicy());
        return new SimpleChatModelBackend("claude", chatModel);
    }

    @PostConstruct
    void validateBinary() {
        if (client != null) {
            client.validateBinary();
        }
    }

    @PreDestroy
    void shutdown() {
        if (client != null) {
            client.shutdown();
        }
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

```bash
mvn --batch-mode -pl agent-claude test -Dtest=ClaudeBeansManifestTest -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: BUILD SUCCESS, all tests pass.

- [ ] **Step 5: Commit**

```bash
git -C /Users/mdproctor/claude/casehub/platform add agent-claude/src/main/java/io/casehub/platform/agent/claude/quarkus/ClaudeBeans.java agent-claude/src/test/java/io/casehub/platform/agent/claude/quarkus/ClaudeBeansManifestTest.java
git -C /Users/mdproctor/claude/casehub/platform commit -m "feat(agent-claude): manifest-first config for Claude CLI and Anthropic HTTP backends

Refs #1003

Co-Authored-By: Claude Sonnet 4.6 (1M context) <noreply@anthropic.com>"
```

---

## Batch 2: OpenAiBeans — manifest-first for OpenAI

### Task 2: Add manifest-first to OpenAiBeans

**Files:**
- Modify: `agent-openai/src/main/java/io/casehub/platform/agent/openai/quarkus/OpenAiBeans.java`
- Create: `agent-openai/src/test/java/io/casehub/platform/agent/openai/quarkus/OpenAiBeansManifestTest.java`

**Interfaces:**
- Consumes: `AgentManifestResult`, `OpenAiAgentConfig`, `AgentConcurrencyGate`
- Produces: two new package-private static helpers on `OpenAiBeans`:
  - `static OpenAiAgentProperties resolveOpenAiProperties(Map<String, String> mp, OpenAiAgentConfig config, AgentConcurrencyGate gate)`
  - `static Map<String, String> manifestProps(Instance<AgentManifestResult> manifest, String vendor)` (same pattern as ClaudeBeans)

- [ ] **Step 1: Write the failing test**

Create `OpenAiBeansManifestTest.java`:

```java
package io.casehub.platform.agent.openai.quarkus;

import io.casehub.platform.agent.AgentConcurrencyGate;
import io.casehub.platform.agent.config.AgentManifestResult;
import io.casehub.platform.agent.openai.OpenAiAgentProperties;
import io.casehub.platform.agent.openai.config.OpenAiAgentConfig;
import jakarta.enterprise.inject.Instance;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenAiBeansManifestTest {

    @Test
    void manifestModelOverridesConfig() {
        Map<String, String> mp = Map.of("default-model", "gpt-4o-mini");
        OpenAiAgentProperties props = OpenAiBeans.resolveOpenAiProperties(mp, config(), gate(false));
        assertThat(props.defaultModel()).isEqualTo("gpt-4o-mini");
    }

    @Test
    void configModelUsedWhenAbsentFromManifest() {
        OpenAiAgentProperties props = OpenAiBeans.resolveOpenAiProperties(Map.of(), config(), gate(false));
        assertThat(props.defaultModel()).isEqualTo("gpt-4.1");
    }

    @Test
    void manifestTimeoutOverridesConfig() {
        Map<String, String> mp = Map.of("default-timeout", "PT30S");
        OpenAiAgentProperties props = OpenAiBeans.resolveOpenAiProperties(mp, config(), gate(false));
        assertThat(props.defaultTimeout()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void manifestConcurrencyOverridesConfig() {
        Map<String, String> mp = Map.of("max-concurrent-sessions", "8");
        OpenAiAgentProperties props = OpenAiBeans.resolveOpenAiProperties(mp, config(), gate(false));
        assertThat(props.maxConcurrentSessions()).isEqualTo(8);
    }

    @Test
    void gateZeroesConcurrency_regardlessOfManifest() {
        Map<String, String> mp = Map.of("max-concurrent-sessions", "8");
        OpenAiAgentProperties props = OpenAiBeans.resolveOpenAiProperties(mp, config(), gate(true));
        assertThat(props.maxConcurrentSessions()).isEqualTo(0);
    }

    @Test
    void manifestStoreOverridesConfig() {
        Map<String, String> mp = Map.of("store", "true");
        OpenAiAgentProperties props = OpenAiBeans.resolveOpenAiProperties(mp, config(), gate(false));
        assertThat(props.store()).isTrue();
    }

    @Test
    void apiKeyAlwaysFromConfig() {
        OpenAiAgentProperties props = OpenAiBeans.resolveOpenAiProperties(Map.of(), config(), gate(false));
        assertThat(props.apiKey()).contains("sk-test");
    }

    @Test
    void manifestProps_returnsEmptyWhenNotResolvable() {
        @SuppressWarnings("unchecked")
        Instance<AgentManifestResult> inst = mock(Instance.class);
        when(inst.isResolvable()).thenReturn(false);
        assertThat(OpenAiBeans.manifestProps(inst, "openai")).isEmpty();
    }

    @Test
    void manifestProps_returnsVendorMapWhenResolvable() {
        AgentManifestResult result = new AgentManifestResult(
                Map.of(), null, List.of(),
                Map.of("openai", Map.of("default-model", "gpt-4o-mini")));
        @SuppressWarnings("unchecked")
        Instance<AgentManifestResult> inst = mock(Instance.class);
        when(inst.isResolvable()).thenReturn(true);
        when(inst.get()).thenReturn(result);
        assertThat(OpenAiBeans.manifestProps(inst, "openai"))
                .containsEntry("default-model", "gpt-4o-mini");
    }

    private static OpenAiAgentConfig config() {
        return new OpenAiAgentConfig() {
            public Optional<String> apiKey() { return Optional.of("sk-test"); }
            public String defaultModel() { return "gpt-4.1"; }
            public boolean store() { return false; }
            public Duration defaultTimeout() { return Duration.ofMinutes(5); }
            public int maxConcurrentSessions() { return 4; }
        };
    }

    private static AgentConcurrencyGate gate(boolean active) {
        return () -> active;
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

```bash
mvn --batch-mode -pl agent-openai test -Dtest=OpenAiBeansManifestTest -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: compilation error — `resolveOpenAiProperties`, `manifestProps` not defined on `OpenAiBeans`.

- [ ] **Step 3: Update OpenAiBeans**

Use `ide_replace_member` to replace the full class body with:

```java
package io.casehub.platform.agent.openai.quarkus;

import io.casehub.platform.agent.AgentConcurrencyGate;
import io.casehub.platform.agent.config.AgentManifestResult;
import io.casehub.platform.agent.openai.OpenAiAgentBackend;
import io.casehub.platform.agent.openai.OpenAiAgentProperties;
import io.casehub.platform.agent.openai.OpenAiNativeChatModel;
import io.casehub.platform.agent.openai.OpenAiNativeEmbeddingModel;
import io.casehub.platform.agent.openai.config.OpenAiAgentConfig;
import io.casehub.platform.agent.router.ChatModelBackend;
import io.casehub.platform.agent.router.SimpleChatModelBackend;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Produces;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class OpenAiBeans {

    private OpenAiAgentBackend backend;

    static Map<String, String> manifestProps(Instance<AgentManifestResult> manifest, String vendor) {
        return manifest.isResolvable()
                ? manifest.get().providers().getOrDefault(vendor, Map.of())
                : Map.of();
    }

    static OpenAiAgentProperties resolveOpenAiProperties(Map<String, String> mp,
                                                         OpenAiAgentConfig config,
                                                         AgentConcurrencyGate gate) {
        return new OpenAiAgentProperties() {
            public Optional<String> apiKey() { return config.apiKey(); }
            public String defaultModel() { return mp.getOrDefault("default-model", config.defaultModel()); }
            public boolean store() {
                String val = mp.get("store");
                return val != null ? Boolean.parseBoolean(val) : config.store();
            }
            public Duration defaultTimeout() {
                String val = mp.get("default-timeout");
                return val != null ? Duration.parse(val) : config.defaultTimeout();
            }
            public int maxConcurrentSessions() {
                if (gate.isActive()) return 0;
                String val = mp.get("max-concurrent-sessions");
                return val != null ? Integer.parseInt(val) : config.maxConcurrentSessions();
            }
        };
    }

    @Produces
    @ApplicationScoped
    public OpenAiAgentBackend openAiAgentBackend(OpenAiAgentConfig config, AgentConcurrencyGate gate,
                                                  Instance<AgentManifestResult> manifest) {
        Map<String, String> mp = manifestProps(manifest, "openai");
        OpenAiAgentProperties props = resolveOpenAiProperties(mp, config, gate);
        backend = new OpenAiAgentBackend(props);
        return backend;
    }

    @Produces
    @ApplicationScoped
    public ChatModelBackend openAiChatModelBackend(OpenAiAgentConfig config,
                                                    Instance<AgentManifestResult> manifest) {
        Map<String, String> mp = manifestProps(manifest, "openai");
        var clientBuilder = com.openai.client.okhttp.OpenAIOkHttpClient.builder();
        config.apiKey().ifPresent(clientBuilder::apiKey);
        String model = mp.getOrDefault("default-model", config.defaultModel());
        String timeoutVal = mp.get("default-timeout");
        Duration timeout = timeoutVal != null ? Duration.parse(timeoutVal) : config.defaultTimeout();
        String storeVal = mp.get("store");
        boolean store = storeVal != null ? Boolean.parseBoolean(storeVal) : config.store();
        OpenAiNativeChatModel chatModel = new OpenAiNativeChatModel(
                clientBuilder.build(), model, timeout, store);
        return new SimpleChatModelBackend("openai", chatModel);
    }

    @Produces
    @ApplicationScoped
    public io.casehub.platform.agent.router.EmbeddingModelBackend openAiEmbeddingModelBackend(OpenAiAgentConfig config) {
        var clientBuilder = com.openai.client.okhttp.OpenAIOkHttpClient.builder();
        config.apiKey().ifPresent(clientBuilder::apiKey);
        OpenAiNativeEmbeddingModel embeddingModel = new OpenAiNativeEmbeddingModel(
                clientBuilder.build(), "text-embedding-3-small", null);
        return new io.casehub.platform.agent.router.SimpleEmbeddingModelBackend("openai", embeddingModel);
    }

    @PreDestroy
    void shutdown() {
        if (backend != null) {
            backend.shutdown();
        }
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

```bash
mvn --batch-mode -pl agent-openai test -Dtest=OpenAiBeansManifestTest -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: BUILD SUCCESS, all tests pass.

- [ ] **Step 5: Commit**

```bash
git -C /Users/mdproctor/claude/casehub/platform add agent-openai/src/main/java/io/casehub/platform/agent/openai/quarkus/OpenAiBeans.java agent-openai/src/test/java/io/casehub/platform/agent/openai/quarkus/OpenAiBeansManifestTest.java
git -C /Users/mdproctor/claude/casehub/platform commit -m "feat(agent-openai): manifest-first config for OpenAI backend

Refs #1003

Co-Authored-By: Claude Sonnet 4.6 (1M context) <noreply@anthropic.com>"
```

---

## Batch 3: GeminiBeans — manifest-first for Gemini

### Task 3: Add manifest-first to GeminiBeans

**Files:**
- Modify: `agent-gemini/src/main/java/io/casehub/platform/agent/gemini/quarkus/GeminiBeans.java`
- Create: `agent-gemini/src/test/java/io/casehub/platform/agent/gemini/quarkus/GeminiBeansManifestTest.java`

**Interfaces:**
- Consumes: `AgentManifestResult`, `GeminiAgentConfig`, `AgentConcurrencyGate`
- Produces: two new package-private static helpers on `GeminiBeans`:
  - `static GeminiAgentProperties resolveGeminiProperties(Map<String, String> mp, GeminiAgentConfig config, AgentConcurrencyGate gate)`
  - `static Map<String, String> manifestProps(Instance<AgentManifestResult> manifest, String vendor)`

- [ ] **Step 1: Write the failing test**

Create `GeminiBeansManifestTest.java`:

```java
package io.casehub.platform.agent.gemini.quarkus;

import io.casehub.platform.agent.AgentConcurrencyGate;
import io.casehub.platform.agent.config.AgentManifestResult;
import io.casehub.platform.agent.gemini.GeminiAgentProperties;
import io.casehub.platform.agent.gemini.config.GeminiAgentConfig;
import jakarta.enterprise.inject.Instance;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GeminiBeansManifestTest {

    @Test
    void manifestModelOverridesConfig() {
        Map<String, String> mp = Map.of("default-model", "gemini-2.0-flash");
        GeminiAgentProperties props = GeminiBeans.resolveGeminiProperties(mp, config(), gate(false));
        assertThat(props.defaultModel()).isEqualTo("gemini-2.0-flash");
    }

    @Test
    void configModelUsedWhenAbsentFromManifest() {
        GeminiAgentProperties props = GeminiBeans.resolveGeminiProperties(Map.of(), config(), gate(false));
        assertThat(props.defaultModel()).isEqualTo("gemini-2.5-flash");
    }

    @Test
    void manifestTimeoutOverridesConfig() {
        Map<String, String> mp = Map.of("default-timeout", "PT30S");
        GeminiAgentProperties props = GeminiBeans.resolveGeminiProperties(mp, config(), gate(false));
        assertThat(props.defaultTimeout()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void manifestCacheTtlOverridesConfig() {
        Map<String, String> mp = Map.of("cache-ttl", "PT30M");
        GeminiAgentProperties props = GeminiBeans.resolveGeminiProperties(mp, config(), gate(false));
        assertThat(props.cacheTtl()).isEqualTo(Duration.ofMinutes(30));
    }

    @Test
    void manifestConcurrencyOverridesConfig() {
        Map<String, String> mp = Map.of("max-concurrent-sessions", "8");
        GeminiAgentProperties props = GeminiBeans.resolveGeminiProperties(mp, config(), gate(false));
        assertThat(props.maxConcurrentSessions()).isEqualTo(8);
    }

    @Test
    void gateZeroesConcurrency_regardlessOfManifest() {
        Map<String, String> mp = Map.of("max-concurrent-sessions", "8");
        GeminiAgentProperties props = GeminiBeans.resolveGeminiProperties(mp, config(), gate(true));
        assertThat(props.maxConcurrentSessions()).isEqualTo(0);
    }

    @Test
    void apiKeyAlwaysFromConfig() {
        GeminiAgentProperties props = GeminiBeans.resolveGeminiProperties(Map.of(), config(), gate(false));
        assertThat(props.apiKey()).contains("test-key");
    }

    @Test
    void manifestProps_returnsEmptyWhenNotResolvable() {
        @SuppressWarnings("unchecked")
        Instance<AgentManifestResult> inst = mock(Instance.class);
        when(inst.isResolvable()).thenReturn(false);
        assertThat(GeminiBeans.manifestProps(inst, "gemini")).isEmpty();
    }

    @Test
    void manifestProps_returnsVendorMapWhenResolvable() {
        AgentManifestResult result = new AgentManifestResult(
                Map.of(), null, List.of(),
                Map.of("gemini", Map.of("default-model", "gemini-2.0-flash")));
        @SuppressWarnings("unchecked")
        Instance<AgentManifestResult> inst = mock(Instance.class);
        when(inst.isResolvable()).thenReturn(true);
        when(inst.get()).thenReturn(result);
        assertThat(GeminiBeans.manifestProps(inst, "gemini"))
                .containsEntry("default-model", "gemini-2.0-flash");
    }

    private static GeminiAgentConfig config() {
        return new GeminiAgentConfig() {
            public Optional<String> apiKey() { return Optional.of("test-key"); }
            public String defaultModel() { return "gemini-2.5-flash"; }
            public Duration cacheTtl() { return Duration.ofHours(1); }
            public Duration defaultTimeout() { return Duration.ofMinutes(5); }
            public int maxConcurrentSessions() { return 4; }
        };
    }

    private static AgentConcurrencyGate gate(boolean active) {
        return () -> active;
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

```bash
mvn --batch-mode -pl agent-gemini test -Dtest=GeminiBeansManifestTest -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: compilation error — `resolveGeminiProperties`, `manifestProps` not defined on `GeminiBeans`.

- [ ] **Step 3: Update GeminiBeans**

Use `ide_replace_member` to replace the full class body with:

```java
package io.casehub.platform.agent.gemini.quarkus;

import io.casehub.platform.agent.AgentConcurrencyGate;
import io.casehub.platform.agent.config.AgentManifestResult;
import io.casehub.platform.agent.gemini.GeminiAgentBackend;
import io.casehub.platform.agent.gemini.GeminiAgentProperties;
import io.casehub.platform.agent.gemini.GeminiNativeChatModel;
import io.casehub.platform.agent.gemini.config.GeminiAgentConfig;
import io.casehub.platform.agent.router.ChatModelBackend;
import io.casehub.platform.agent.router.SimpleChatModelBackend;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Produces;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class GeminiBeans {

    private GeminiAgentBackend backend;

    static Map<String, String> manifestProps(Instance<AgentManifestResult> manifest, String vendor) {
        return manifest.isResolvable()
                ? manifest.get().providers().getOrDefault(vendor, Map.of())
                : Map.of();
    }

    static GeminiAgentProperties resolveGeminiProperties(Map<String, String> mp,
                                                          GeminiAgentConfig config,
                                                          AgentConcurrencyGate gate) {
        return new GeminiAgentProperties() {
            public Optional<String> apiKey() { return config.apiKey(); }
            public String defaultModel() { return mp.getOrDefault("default-model", config.defaultModel()); }
            public Duration cacheTtl() {
                String val = mp.get("cache-ttl");
                return val != null ? Duration.parse(val) : config.cacheTtl();
            }
            public Duration defaultTimeout() {
                String val = mp.get("default-timeout");
                return val != null ? Duration.parse(val) : config.defaultTimeout();
            }
            public int maxConcurrentSessions() {
                if (gate.isActive()) return 0;
                String val = mp.get("max-concurrent-sessions");
                return val != null ? Integer.parseInt(val) : config.maxConcurrentSessions();
            }
        };
    }

    @Produces
    @ApplicationScoped
    public GeminiAgentBackend geminiAgentBackend(GeminiAgentConfig config, AgentConcurrencyGate gate,
                                                  Instance<AgentManifestResult> manifest) {
        Map<String, String> mp = manifestProps(manifest, "gemini");
        GeminiAgentProperties props = resolveGeminiProperties(mp, config, gate);
        backend = new GeminiAgentBackend(props);
        return backend;
    }

    @Produces
    @ApplicationScoped
    public ChatModelBackend geminiChatModelBackend(GeminiAgentConfig config,
                                                    Instance<AgentManifestResult> manifest) {
        Map<String, String> mp = manifestProps(manifest, "gemini");
        var clientBuilder = com.google.genai.Client.builder();
        config.apiKey().ifPresent(clientBuilder::apiKey);
        String model = mp.getOrDefault("default-model", config.defaultModel());
        String timeoutVal = mp.get("default-timeout");
        Duration timeout = timeoutVal != null ? Duration.parse(timeoutVal) : config.defaultTimeout();
        GeminiNativeChatModel chatModel = new GeminiNativeChatModel(
                clientBuilder.build(), model, timeout);
        return new SimpleChatModelBackend("gemini", chatModel);
    }

    @Produces
    @ApplicationScoped
    public io.casehub.platform.agent.router.EmbeddingModelBackend geminiEmbeddingModelBackend(GeminiAgentConfig config) {
        var clientBuilder = com.google.genai.Client.builder();
        config.apiKey().ifPresent(clientBuilder::apiKey);
        io.casehub.platform.agent.gemini.GeminiNativeEmbeddingModel embeddingModel =
                new io.casehub.platform.agent.gemini.GeminiNativeEmbeddingModel(
                        clientBuilder.build(), "text-embedding-004", null);
        return new io.casehub.platform.agent.router.SimpleEmbeddingModelBackend("gemini", embeddingModel);
    }

    @PreDestroy
    void shutdown() {
        if (backend != null) {
            backend.shutdown();
        }
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

```bash
mvn --batch-mode -pl agent-gemini test -Dtest=GeminiBeansManifestTest -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: BUILD SUCCESS, all tests pass.

- [ ] **Step 5: Verify full build**

```bash
mvn --batch-mode install -DskipTests
```

Expected: BUILD SUCCESS across all modules.

- [ ] **Step 6: Commit**

```bash
git -C /Users/mdproctor/claude/casehub/platform add agent-gemini/src/main/java/io/casehub/platform/agent/gemini/quarkus/GeminiBeans.java agent-gemini/src/test/java/io/casehub/platform/agent/gemini/quarkus/GeminiBeansManifestTest.java
git -C /Users/mdproctor/claude/casehub/platform commit -m "feat(agent-gemini): manifest-first config for Gemini backend

Closes #1003

Co-Authored-By: Claude Sonnet 4.6 (1M context) <noreply@anthropic.com>"
```

---

## References

- `docs/specs/issue-1003-unify-agent-backend-config/2026-12-13-unify-agent-backend-config-design.md` — design spec
- `agent-ollama/src/main/java/io/casehub/platform/agent/ollama/quarkus/OllamaBeans.java` — reference implementation pattern
- `agent-claude/src/main/java/io/casehub/platform/agent/claude/quarkus/ClaudeBeans.java` — target file (Batch 1)
- `agent-openai/src/main/java/io/casehub/platform/agent/openai/quarkus/OpenAiBeans.java` — target file (Batch 2)
- `agent-gemini/src/main/java/io/casehub/platform/agent/gemini/quarkus/GeminiBeans.java` — target file (Batch 3)
- `agent-config-core/src/main/java/io/casehub/platform/agent/config/AgentManifestResult.java` — manifest result record
- `agent-claude-core/src/main/java/io/casehub/platform/agent/claude/AnthropicChatModelProperties.java` — properties interface
- `agent-openai-core/src/main/java/io/casehub/platform/agent/openai/OpenAiAgentProperties.java` — properties interface
- `agent-gemini-core/src/main/java/io/casehub/platform/agent/gemini/GeminiAgentProperties.java` — properties interface
- `agent-api/src/main/java/io/casehub/platform/agent/AgentConcurrencyGate.java` — gate interface
- casehubio/platform#1003
