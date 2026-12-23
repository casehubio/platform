# Design: Agent Infrastructure Alignment with LangChain4j

**Issue:** casehubio/platform#1205
**Date:** 2026-12-23
**Decisions:** D1–D12 in `decisions.md`

## Summary

Replace CaseHub's per-vendor agent backends with LangChain4j ChatModel as the
model layer. Delete ~3,300 lines of vendor SDK integration. Keep session
infrastructure (pool, clearing, AIMD admission) as production lifecycle over
ChatModel + ChatMemory. Force-migrate all consumers — no backward compatibility.

## Context

CaseHub built per-vendor agent backends (Anthropic SDK, OpenAI SDK, Gemini SDK,
Claude CLI subprocess) on the false premise that LangChain4j didn't support
Anthropic prompt caching. LangChain4j has had cache support since 1.17.0 (June
2026). CaseHub's custom backends duplicate LangChain4j with fewer features.

Benchmark validation (50 concurrent agents, Haiku 4.5 on Vertex):
- ChatModel + cache: 3.2s wall, 590ms avg/turn, no saturation
- CLI sticky subprocess: 40.6s wall, 6919ms avg/turn, process degradation
- ChatModel is 4.5× faster and scales linearly

## Architecture — Before and After

### Before

```
Consumer → AgentProvider → RoutingAgentProvider → AgentBackend (per-vendor)
                                                      ↓
Consumer → RoutingChatModel → ChatModelBackend → NativeChatModel (per-vendor)
```

Two parallel routing systems. Each vendor has both an AgentBackend impl and a
NativeChatModel impl. CLI backends spawn subprocesses. ~3,300 lines of vendor
SDK wrapping code.

### After

```
Consumer → RoutingChatModel (implements ChatModel) → LangChain4j vendor models
                ↓                                         ↑
         ObservingChatModel                        vendor→builder mapping
           (timing, CasehubTokenUsage)             from agent-config.yaml
                ↓
Consumer → SessionPipeline → ChatMemorySession → same RoutingChatModel
              (pool, AIMD, clearing policies)
```

One routing system. One generic builder module. No per-vendor code. Consumers
use standard LangChain4j `ChatModel.chat()` for stateless calls and
`SessionPipeline.openSession()` for stateful sessions.

## Components

### RoutingChatModel (exists, refactored)

Implements `ChatModel` and `StreamingChatModel`. Holds a `Map<String, ChatModel>`
resolved from `ModelRegistry`. Routes `chat(ChatRequest)` to the right vendor
model based on model name, alias, chain, or tier resolution.

**Changes:** Currently holds `Map<String, ChatModelBackend>`. Refactored to hold
`Map<String, ChatModel>` directly. `ChatModelBackend` and `SimpleChatModelBackend`
are deleted — ChatModel IS the backend.

### ObservingChatModel (new, ~80 lines)

`ChatModel` decorator wrapping the routing model. Adds:
- API call timing (`apiDurationMs`)
- Thinking token estimation from response content (`thinkingTokens`)
- Returns `CasehubTokenUsage extends TokenUsage` with extra fields

Consumers who need enriched metrics cast `tokenUsage()`. Consumers who don't
see standard `TokenUsage`. Flows through `Result<T>` in AiServices if used.

Swapped for the real value when LangChain4j adds `thinkingTokens` upstream.

### CasehubTokenUsage (new, ~30 lines)

```java
public class CasehubTokenUsage extends TokenUsage {
    private final Integer thinkingTokens;
    private final Long apiDurationMs;
    // constructor, getters
}
```

### ChatMemorySession (new, ~50 lines)

Implements `AgentSession`. Holds a `ChatMemory` + `ChatModel` reference.

```java
class ChatMemorySession implements AgentSession {
    private final ChatMemory memory;
    private final ChatModel model;
    private final StreamingChatModel streamingModel; // nullable

    Multi<AgentEvent> query(String prompt) {
        memory.add(UserMessage.from(prompt));
        // streaming: bridge StreamingChatResponseHandler → Multi<AgentEvent>
        // blocking fallback: model.chat(messages) → emit TextDelta + InvocationComplete
    }

    void clear() { memory.clear(); }
    void close() { /* no-op — no process to kill */ }
}
```

### AgentEvent bridge utility (new, ~30 lines)

Translates `StreamingChatResponseHandler` callbacks to `Multi<AgentEvent>`:
- `onPartialResponse` → `TextDelta`
- `onPartialThinking` → `ThinkingDelta`
- `onPartialToolCall` → `ToolCallDelta`
- `onCompleteToolCall` → `ToolCallComplete`
- `onCompleteResponse` → `InvocationComplete` (with CasehubTokenUsage)

### Builder mapping module (new, ~100 lines)

Reads `vendor:` + properties from agent-config.yaml, constructs LangChain4j
`ChatModel` / `StreamingChatModel`:

```
vendor: anthropic → AnthropicChatModel.builder()
                     .apiKey(credential)
                     .cacheSystemMessages(true)
                     .thinkingType(...)
                     .build()

vendor: vertex    → VertexAiAnthropicChatModel.builder()
                     .project(project).location(region)
                     .enablePromptCaching(true)
                     .build()

vendor: openai    → OpenAiChatModel.builder().apiKey(credential).build()
vendor: ollama    → OllamaChatModel.builder().baseUrl(host).build()
vendor: gemini    → GoogleAiGeminiChatModel.builder().apiKey(credential).build()
```

### SessionPool (unchanged)

Constructor changes from `AgentBackend` to a session factory:
`Function<AgentSessionInit, AgentSession>`. The factory creates
`ChatMemorySession` instances. Everything else — warm queue, pre-warming,
idle eviction, metrics — stays identical.

### ManagedSession (unchanged)

No changes. Wraps any `AgentSession` with clearing policies and turn counting.
Doesn't know or care what's inside the delegate.

### SessionPipeline (unchanged)

No changes. AIMD admission, named sessions, batch execution, idle eviction all
work the same. Capacity error detection (429/rate limit) works with API rate
limits the same way it worked with subprocess limits.

### StructuredAgentInvoker (migrated)

Currently calls `AgentProvider.invoke()`. Migrated to call `ChatModel.chat()`.
Same JSON extraction, fence-stripping, typed deserialization. Same sealed result
type (Success/ParseError/AgentError). Same InvocationMetadata — sourced from
`CasehubTokenUsage` instead of `InvocationComplete`.

### ToolUseLoop (unchanged)

Already uses `ChatModel` directly. Works unchanged with RoutingChatModel.

## What's Deleted

| Module | Lines | Reason |
|--------|-------|--------|
| agent-claude-core | 955 | CLI unused, API duplicates LangChain4j |
| agent-openai-core | 691 | Duplicates LangChain4j |
| agent-gemini-core | 548 | Duplicates LangChain4j |
| agent-ollama-core | 106 | Duplicates LangChain4j |
| agent-codex-core | 180 | Dead code, zero consumers |
| agent-claude (CDI) | ~80 | Follows core |
| agent-openai (CDI) | ~80 | Follows core |
| agent-gemini (CDI) | ~80 | Follows core |
| agent-gemini-cli-core | ~60 | CLI, unused |
| agent-gemini-cli (CDI) | ~40 | Follows core |
| agent-ollama (CDI) | ~40 | Follows core |
| agent-codex (CDI) | ~40 | Follows core |
| AgentBackend (interface) | 28 | Replaced by ChatModel |
| AgentProvider (interface) | 77 | Dissolves into RoutingChatModel + SessionPipeline |
| AgentSessionConfig | ~60 | Used by invoke(), which is deleted |
| ChatModelBackend | 11 | Replaced by ChatModel directly |
| SimpleChatModelBackend | ~15 | Follows ChatModelBackend |
| CachePolicy | ~20 | Subset of LangChain4j caching |
| BackendInstanceRegistry | ~40 | Replaced by ChatModel map in routing |
| **Total** | **~3,300** | |

## What's Kept

| Component | Why |
|-----------|-----|
| RoutingChatModel | Routes to LangChain4j vendor models (refactored) |
| ModelRegistry | Aliases, chains, tiers — unchanged |
| agent-config.yaml | Unified configuration — unchanged format |
| SessionPool | Pool lifecycle — constructor arg changes |
| ManagedSession | Clearing policies — unchanged |
| SessionPipeline | AIMD admission, batch execution — unchanged |
| AgentEvent | Streaming for Quarkus consumers — bridge utility |
| AgentSession (interface) | Session contract — implemented by ChatMemorySession |
| ToolUseLoop | 1 consumer, works with ChatModel — unchanged |
| StructuredAgentInvoker | Migrated from AgentProvider to ChatModel |
| agent-gate (admission) | Semaphore gates — unchanged |
| agent-config (manifest) | YAML loading — unchanged |
| agent-session (CDI) | Pool wiring — updated for new factory |

## Consumer Migration

| Repo | Current | Migration |
|------|---------|-----------|
| agency | StructuredAgentInvoker → AgentProvider.invoke() | StructuredAgentInvoker → ChatModel.chat() |
| neocortex | SessionPipeline → openSession → query | Unchanged — session backed by ChatMemorySession |
| engine | ToolUseLoop → ChatModel | Unchanged |
| life | AgentProvider.openSession → AgentEvent stream | Session creation updated, AgentEvent bridge |
| clinical | StructuredAgentInvoker → AgentProvider.invoke() | StructuredAgentInvoker → ChatModel.chat() |
| aml | StructuredAgentInvoker → AgentProvider.invoke() | StructuredAgentInvoker → ChatModel.chat() |
| soc | StructuredAgentInvoker (via agency) | Transitive — agency migration covers it |
| devtown | StructuredAgentInvoker (via agency) | Transitive — agency migration covers it |
| quarkmind | ChatModel directly | Unchanged |
| fsitrading | Wiring only | Update bean wiring |
| drafthouse | invoke() + ChatModel | invoke() → ChatModel |
| life | Per-user AgentSession | Session creation updated |

## Implementation Strategy

All work inline in IntelliJ with the full workspace open (all 12 repos +
langchain4j). IntelliJ refactoring (rename, safe delete, find usages) for
cascading changes. No subagents.

**Order:**
1. Build new components (ChatMemorySession, ObservingChatModel, CasehubTokenUsage, builder mapping, AgentEvent bridge)
2. Migrate StructuredAgentInvoker from AgentProvider to ChatModel
3. Migrate RoutingChatModel from ChatModelBackend to ChatModel map
4. Migrate SessionPool from AgentBackend to session factory
5. Update consumer repos (agency, neocortex, life, clinical, etc.)
6. Delete per-vendor modules and dead types
7. Verify build across all repos

Each step compiles and tests before the next. Fail fast — deleted APIs surface
compile errors in consumers immediately.

## Gaps and Follow-ups

| Gap | Status | Plan |
|-----|--------|------|
| thinkingTokens in AnthropicTokenUsage | Missing in all LangChain4j versions | Shimmed via ObservingChatModel, contribute upstream |
| Vertex module beta | Permanently beta (1.19.0-beta29) | Functional, tracks main releases |
| AiServices adoption | No current use case | Available via ChatModel, evaluate per-pattern |
| ToolService migration | ToolUseLoop works (1 consumer) | Migrate independently if approval/guardrails needed |
| LangChain4j version bump | 1.19.0 sufficient, 1.22.0 adds cacheTtl | Bump when moving to Quarkus 4 |

## References

- Benchmark: `agent-claude-core/src/test/java/.../SessionBenchmark.java`
- Decisions: `specs/issue-1205-langchain4j-alignment/decisions.md`
- Investigation brief: `specs/issue-1205-langchain4j-alignment/investigation-brief.md`
- LangChain4j source: `~/claude/langchain4j` (1.24.0)
- SessionPool: `agent-session-core/src/main/java/.../SessionPool.java`
- SessionPipeline: `agent-session-core/src/main/java/.../SessionPipeline.java`
- ManagedSession: `agent-session-core/src/main/java/.../ManagedSession.java`
- Consumer usage map: investigation fork results (session 1)
- casehubio/platform#1206 — LangChain4j upstream gaps tracking
