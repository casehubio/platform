# Design: Unify Agent Backend Configuration

**Issue:** casehubio/platform#1003
**Branch:** issue-1003-unify-agent-backend-config
**Date:** 2026-12-13
**Scale:** M / Med

## Problem

The CDI path for backend modules reads configuration exclusively from `@ConfigMapping` interfaces bound to `application.properties`. Backend-specific properties (`default-model`, `default-timeout`, `max-concurrent-sessions`) cannot be expressed in `agent-config.yaml`, forcing applications to maintain dual configuration. The `OllamaBeans` module already implements the manifest-first pattern; the remaining backends (`ClaudeBeans`, `OpenAiBeans`, `GeminiBeans`) do not.

## State at Design Time

Already done (no changes needed):
- `ProviderDeclaration` — has `@JsonAnySetter` / `extraProperties` field
- `AgentManifestProcessor.processAliasesAndDefaults()` — passes `extraProperties` into `AgentManifestResult.providers()`
- `OllamaBeans` — reads manifest-first with `@ConfigMapping` fallback

Remaining: `ClaudeBeans`, `OpenAiBeans`, `GeminiBeans`.

## Design

### Pattern (from OllamaBeans)

Each `*Beans` class adds a private `manifestProps()` helper and injects `Instance<AgentManifestResult>`:

```java
private static Map<String, String> manifestProps(Instance<AgentManifestResult> manifest, String vendor) {
    return manifest.isResolvable()
            ? manifest.get().providers().getOrDefault(vendor, Map.of())
            : Map.of();
}
```

Property resolution order: manifest value → `@ConfigMapping` default.

### ClaudeBeans

Two independent vendor blocks:

**CLI backend (vendor `"claude"`):** `claudeAgentClient()` gains `Instance<AgentManifestResult>` parameter. Manifest-overridable properties:
- `default-timeout` → `defaultTimeout()`
- `max-concurrent-sessions` → `maxConcurrentSessions()` (gated: returns 0 when `AgentConcurrencyGate.isActive()`)

`binary-path` is infra config — not manifest-appropriate, stays in `@ConfigMapping` only.

**Anthropic HTTP API backend (vendor `"anthropic"`):** `anthropicChatModelBackend()` gains `Instance<AgentManifestResult>` parameter. Manifest-overridable properties:
- `default-model` → `defaultModel()`
- `default-timeout` → `defaultTimeout()`
- `max-tokens` → `maxTokens()` (parse int)
- `cache-policy` → `cachePolicy()` (parse `CachePolicy` enum)

`apiKey` stays as `config.apiKey()` — credentials are already handled upstream by `AgentManifestProcessor` → `LlmCredentialStore`.

### OpenAiBeans

Both `openAiAgentBackend()` and `openAiChatModelBackend()` gain `Instance<AgentManifestResult>`. Vendor key: `"openai"`. Manifest-overridable properties:
- `default-model` → `defaultModel()`
- `default-timeout` → `defaultTimeout()`
- `max-concurrent-sessions` → `maxConcurrentSessions()` (agent backend only; gated)
- `store` → `store()` (parse boolean)

`apiKey` stays as `config.apiKey()`.

### GeminiBeans

Both `geminiAgentBackend()` and `geminiChatModelBackend()` gain `Instance<AgentManifestResult>`. Vendor key: `"gemini"`. Manifest-overridable properties:
- `default-model` → `defaultModel()`
- `default-timeout` → `defaultTimeout()`
- `cache-ttl` → `cacheTtl()` (parse Duration)
- `max-concurrent-sessions` → `maxConcurrentSessions()` (agent backend only; gated)

`apiKey` stays as `config.apiKey()`.

### GeminiCliBeans

Out of scope. CLI binary backend — `binaryPath` and `defaultTimeout` are infra concerns not suited to agent-config.yaml.

## Invariants

1. All `maxConcurrentSessions()` overrides respect `AgentConcurrencyGate`: if gate is active, return 0 regardless of manifest or config value.
2. When `AgentManifestResult` is not resolvable (no manifest loaded), all values fall through to `@ConfigMapping` — zero behaviour change for applications that don't use a manifest.
3. No `@ConfigMapping` interface is modified — existing `application.properties` deployments are unaffected.

## Vendor Key Reference

| Backend | Vendor key | Config prefix |
|---------|------------|---------------|
| ClaudeAgentClient (CLI) | `claude` | `casehub.platform.agent.claude` |
| AnthropicNativeChatModel (HTTP) | `anthropic` | `casehub.platform.agent.anthropic` |
| OpenAiAgentBackend / ChatModelBackend | `openai` | `casehub.platform.agent.openai` |
| GeminiAgentBackend / ChatModelBackend | `gemini` | `casehub.platform.agent.gemini` |

## Testing

Each updated `*Beans` class should have a test verifying:
1. Manifest value is used when present
2. Config value is used when manifest is absent (`Instance.isResolvable() == false`)
3. `maxConcurrentSessions()` returns 0 when gate is active, regardless of manifest value

## References

- `agent-claude/src/main/java/io/casehub/platform/agent/claude/quarkus/ClaudeBeans.java`
- `agent-openai/src/main/java/io/casehub/platform/agent/openai/quarkus/OpenAiBeans.java`
- `agent-gemini/src/main/java/io/casehub/platform/agent/gemini/quarkus/GeminiBeans.java`
- `agent-ollama/src/main/java/io/casehub/platform/agent/ollama/quarkus/OllamaBeans.java` — reference implementation
- `agent-config-core/src/main/java/io/casehub/platform/agent/config/AgentManifestResult.java`
- `agent-config-core/src/main/java/io/casehub/platform/agent/config/ProviderDeclaration.java`
- casehubio/platform#1003
