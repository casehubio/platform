# Investigation: Agent Infrastructure × LangChain4j Alignment

## Context

Issue #1201 asked for a direct Claude Messages API backend. During brainstorming,
we discovered the question is bigger: **how should CaseHub's agent infrastructure
relate to LangChain4j?**

## What This Session Uncovered

### 1. Our custom vendor backends duplicate LangChain4j

CaseHub built custom SDK integrations for OpenAI, Anthropic, Gemini, Ollama —
calling vendor SDKs directly. LangChain4j already provides these with MORE
features:

- **Caching**: LangChain4j's `AnthropicChatRequestParameters` has
  `cacheSystemMessages`, `cacheTools`, `cacheAutomatically`, `cacheTtl`,
  `returnCacheDiagnostics`, `previousMessageId`. Our `CachePolicy` enum
  (`NONE`, `SYSTEM_AND_TOOLS`, `ALL_STATIC`) is a subset.
- **Thinking**: LangChain4j has `thinkingType`, `thinkingBudgetTokens`,
  `thinkingDisplay`, `sendThinking`, `returnThinking`, streaming
  `onPartialThinking()`. Ours is less complete.
- **Vertex**: `langchain4j-vertex-ai-anthropic` module exists with
  `VertexAiAnthropicChatModel` and `VertexAiAnthropicStreamingChatModel`.
- **Token accounting**: `AnthropicTokenUsage` has `cacheCreationInputTokens`
  and `cacheReadInputTokens`. MISSING: `thinkingTokens` (gap to contribute).

Timeline: LangChain4j had Anthropic cache support from June 2026.
CaseHub started its custom `AnthropicNativeChatModel` on 2026-10-19.

### 2. Our ReAct is a subset of LangChain4j's AiServices

CaseHub's `ToolUseLoop` (120 lines in `agent-react-core`) replicates the core
of LangChain4j's `ToolService` (4,770 lines). Missing from ours: tool approval
(human-in-the-loop), guardrails, compensation, dynamic tool sets,
async/streaming, chat memory integration, RAG, return type parsing.

The ReAct was built partly because we used custom SDK backends that didn't work
with LangChain4j's AiServices. That constraint goes away if we adopt LangChain4j.

### 3. Our unified model (AgentBackend SPI) may not be needed

If the model interaction layer is LangChain4j's `ChatModel`/`StreamingChatModel`:
- `ChatModel` is always stateless — "stateful" is just `ChatMemory` wrapping it
- Our `invoke()` vs `openSession()` distinction collapses
- `AgentBackend` as an SPI becomes a wrapper around `ChatModel`, not a primitive

What our infrastructure genuinely adds (beyond LangChain4j):
- **Routing**: aliases, chains, tiers, model queries
- **Session pooling**: pre-warming, clearing policies, lifecycle
- **Admission control**: sliding window, token bucket, concurrency
- **Observability**: Micrometer metrics, detailed token accounting
- **Playbooks/pipelines**: orchestration over sessions

These could be decorators/infrastructure around `ChatModel` rather than a
separate SPI.

### 4. The skeptic's valid concerns

A devil's advocate investigation found:
- `thinkingTokens` missing from LangChain4j's TokenUsage (blocking for
  downstream accounting in agency-core's `StructuredAgentInvoker`)
- `reasoningTokens` (OpenAI) also missing
- LangChain4j's reactive-streaming module < 6 months old, still being patched
- 3-week release cadence, streaming handler changed 4x in 6 months
- Concurrency control code (semaphore, timeouts) survives any migration
- `agent-langchain4j-core` module already exists with bidirectional bridges

### 5. Key architectural finding

An `agent-langchain4j-core` module already exists providing:
- `ChatModelAgentProvider`: wraps LangChain4j ChatModel as an AgentBackend
- `AgentProviderChatModel`: wraps AgentProvider as a LangChain4j ChatModel

The hybrid architecture is partially built. The question is: should this be
the primary path, or should we go further?

## What This Investigation Must Answer

### A. Usage patterns (agency, neocortex, engine, examples)

1. How is `AgentProvider.invoke()` used? What `AgentEvent` types do consumers
   pattern-match on? Do they depend on `ThinkingDelta`, `ToolCallDelta`?
2. How is `AgentProvider.openSession()` used? Do consumers depend on session
   internals beyond message replay?
3. How is `ChatModel` used directly (not through AgentProvider)?
4. How is `ToolUseLoop` / ReAct used? Could it be replaced by AiServices?
5. What `InvocationComplete` fields are consumed? (thinkingTokens,
   cacheReadTokens, cacheWriteTokens, totalCostUsd, apiDurationMs)
6. How are session pools configured and used? What clearing policies?
7. How does the playbook/pipeline layer interact with sessions?

### B. LangChain4j capability coverage

For EACH usage pattern found in A, determine:
1. Can LangChain4j serve this use case directly?
2. What's missing? Is it contributable upstream?
3. What CaseHub infrastructure (routing, pooling, admission) is needed ON TOP?

### C. Architecture options to evaluate

**Option 1: LangChain4j as the model layer, CaseHub as the infrastructure layer**
- `AgentProvider` implements `ChatModel` + `StreamingChatModel`
- Internally routes to LangChain4j vendor models
- Adds pooling, admission, observability as decorators
- `AgentBackend` SPI goes away — replaced by LangChain4j's model abstractions
- ReAct → AiServices

**Option 2: Keep AgentBackend SPI, one generic LangChain4j implementation**
- `LangChain4jAgentBackend` wraps `ChatModel`/`StreamingChatModel`
- AgentProvider, routing, pooling, sessions stay as designed
- Event mapping in one place (LangChain4j callbacks → AgentEvent)
- ReAct migration separate

**Option 3: Hybrid — keep what works, adopt what's better**
- Use `agent-langchain4j-core` bridges (already exist)
- Keep AgentBackend for cases that need streaming events / session control
- Use ChatModel directly for cases that don't
- Migrate ReAct to AiServices where features are needed
- Keep ToolUseLoop for simple cases

**Option 4: Full LangChain4j adoption**
- `AgentProvider` becomes a routing + infrastructure decorator around ChatModel
- No AgentBackend SPI
- ChatMemory replaces AgentSession
- AiServices replaces ReAct
- CaseHub adds routing, pooling, admission, playbooks as LangChain4j extensions

### D. What to recommend

For each option: what changes, what's deleted, what's kept, what's the
migration path, what's the risk. Recommend one with reasoning.

## LangChain4j Architecture Reference

Source at `/Users/mdproctor/claude/langchain4j`. Key modules to examine:

| Module | What it provides |
|--------|-----------------|
| `langchain4j-core` | `ChatModel`, `StreamingChatModel`, `ChatMemory`, `ToolSpecification`, `TokenUsage` |
| `langchain4j` | `AiServices`, `ToolService` (4,770 lines), declarative agent proxy |
| `langchain4j-anthropic` | `AnthropicChatModel`, `AnthropicStreamingChatModel`, `AnthropicChatRequestParameters` (caching, thinking), `AnthropicTokenUsage` |
| `langchain4j-open-ai` | `OpenAiChatModel`, `OpenAiStreamingChatModel` |
| `langchain4j-vertex-ai-anthropic` | `VertexAiAnthropicChatModel`, `VertexAiAnthropicStreamingChatModel` |
| `langchain4j-ollama` | `OllamaChatModel`, `OllamaStreamingChatModel` |
| `langchain4j-reactive-streaming` | `TubeBackedStreamingChatResponseHandler` — reactive bridge (< 6 months old) |
| `langchain4j-agentic-mcp` | MCP support |

Key LangChain4j interfaces:
- `ChatModel.chat(ChatRequest) → ChatResponse` — synchronous
- `StreamingChatModel.chat(ChatRequest, StreamingChatResponseHandler)` — callback streaming
- `StreamingChatResponseHandler`: `onPartialResponse()`, `onPartialThinking()`,
  `onPartialToolCall()`, `onCompleteToolCall()`, `onCompleteResponse()`, `onError()`
- `ChatMemory` / `MessageWindowChatMemory` — conversation state management
- `AiServices.builder(Interface.class).chatModel(m).tools(t).build()` — declarative agent

## CaseHub Repos to Examine

**Infrastructure:**
- `/Users/mdproctor/claude/casehub/platform` — agent infrastructure (AgentBackend,
  AgentProvider, SessionPool, RoutingChatModel, agent-react-core, agent-langchain4j-core)
- Playbook examples in platform: `playbooks/src/main/playbooks/agent-interaction-patterns/`

**Orchestration / middleware:**
- `/Users/mdproctor/claude/casehub/agency` — agent orchestration, StructuredAgentInvoker,
  InvocationMetadata, production consumers of AgentProvider
- `/Users/mdproctor/claude/casehub/neocortex` — cognitive TCK, evaluation framework,
  direct model access consumer
- `/Users/mdproctor/claude/casehub/engine` — engine-support-core,
  ReActWorkerFunctionHandler, worker execution model

**Applications (end consumers of LLM APIs):**
- `/Users/mdproctor/claude/casehub/fsitrading` — financial services trading
- `/Users/mdproctor/claude/casehub/aml` — anti-money laundering
- `/Users/mdproctor/claude/casehub/clinical` — clinical decision support
- `/Users/mdproctor/claude/casehub/soc` — security operations centre
- `/Users/mdproctor/claude/casehub/life` — life insurance
- `/Users/mdproctor/claude/casehub/devtown` — developer tools
- `/Users/mdproctor/claude/casehub/drafthouse` — content/documentation
- `/Users/mdproctor/claude/casehub/quarkmind` — AI assistant

Check each app for: how it uses AgentProvider, ChatModel, AgentSession,
SessionPool, ToolUseLoop. What interaction patterns do the apps actually need?
Are they using the full agent infrastructure or just ChatModel?

## Decisions From This Session (may be revised)

See `decisions.md` in this directory. D1-D10 were designed assuming custom SDK
backends. The LangChain4j discovery may revise some or all of them. The
investigation should evaluate which decisions hold, which need revision, and
what new decisions are needed.
