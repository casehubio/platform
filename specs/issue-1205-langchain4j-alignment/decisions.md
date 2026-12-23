## D1: LangChain4j ChatModel as the model layer

**Choice:** LangChain4j `ChatModel` / `StreamingChatModel` replaces all per-vendor SDK integration. CaseHub calls LangChain4j, LangChain4j calls vendor SDKs. No CaseHub code touches vendor APIs directly.
**Alternatives:**
- Keep per-vendor backends, add LangChain4j as one more backend — duplicates code, two abstraction layers
- Build a single CaseHub abstraction over vendor SDKs (what we had) — reinvents LangChain4j with fewer features
**Rationale:** The per-vendor backends were built on a false premise (LangChain4j didn't support caching). LangChain4j 1.19.0 has had caching since 1.17.0 (June 2026), thinking since 1.17.0, and streaming since 1.19.0. Benchmark: ChatModel + cache is 4.5× faster than CLI sticky and scales to 50+ concurrent agents with no saturation.
**Trade-offs:** Dependency on LangChain4j's release cycle and API stability. Vertex module is permanently beta (1.19.0-beta29). thinkingTokens missing from AnthropicTokenUsage — shimmed until upstream catches up.
**Sources:** Benchmark results (50 agents: 3.2s wall vs 40.6s CLI), langchain4j-anthropic source analysis, investigation-brief.md
**Exploration:** deep-analysis
**Status:** captured

## D2: Delete AgentBackend SPI

**Choice:** `AgentBackend` interface is deleted. No vendor-implementor SPI. The session infrastructure creates sessions backed by ChatModel + ChatMemory directly.
**Alternatives:**
- Keep AgentBackend with one generic LangChain4j implementation — extra indirection for no consumer (YAGNI)
- Keep AgentBackend for future non-ChatModel backends — none exist, none planned, CLI backends are dead
**Rationale:** Zero consumers use AgentBackend directly. All app-layer access goes through AgentProvider or ChatModel. The SPI existed to abstract over vendor SDKs — LangChain4j now fills that role.
**Trade-offs:** If a future backend can't be expressed as ChatModel, we'd need to design a new abstraction. Pre-release, that's acceptable — design for the actual need when it arrives.
**Sources:** Consumer usage map (no direct AgentBackend consumers), CLI backend usage analysis (zero production consumers)
**Exploration:** deep-analysis
**Depends on:** D1 (ChatModel as model layer)
**Status:** captured

## D3: Standard ChatModel consumer API — no CaseHub-specific invoke/query

**Choice:** Consumers use standard LangChain4j `ChatModel.chat()` and `StreamingChatModel.chat()`. No CaseHub-specific `invoke()`, `invokeBlocking()`, or `query()` on the stateless path. The stateful path uses sessions with `chat()` / `stream()` methods that follow LangChain4j's conventions.
**Alternatives:**
- Keep AgentProvider with invoke/invokeBlocking — ceremony over ChatModel, doesn't add value
- Wrapper return type (AgentResponse) — most metadata CaseHub needs is already in ChatResponse.tokenUsage() via vendor subclasses
**Rationale:** invoke() was just calling the backend and translating. With ChatModel as the primitive, that translation disappears. The only CaseHub additions (thinkingTokens estimate, timing) are handled by an ObservingChatModel decorator that returns enriched TokenUsage — standard API, no wrapper.
**Trade-offs:** Consumers importing CaseHub agent types (AgentProvider, AgentEvent, etc.) must migrate to LangChain4j types. Pre-release, force-fail on old APIs to prevent carrying technical debt.
**Sources:** LLM interaction pattern catalog (all 6 patterns are text-in/text-out via ChatModel), AiServices analysis
**Exploration:** deep-analysis
**Depends on:** D1 (ChatModel as model layer), D2 (no AgentBackend)
**Status:** captured

## D4: Pool infrastructure stays — backed by ChatMemory + ChatModel

**Choice:** SessionPool, ManagedSession, SessionPipeline, PooledSession, ClearingPolicy, AIMD admission — all stay. The pool manages `ChatMemorySession` instances instead of subprocess-backed AgentSessions. `ChatMemorySession` (~50 lines) holds a ChatMemory + ChatModel reference and implements `AgentSession`.
**Alternatives:**
- Replace with LangChain4j ChatMemory directly — loses pool lifecycle (checkout/release, pre-warming, idle eviction, clearing policies, AIMD admission, turn counting, batch execution)
- Delete pool, use raw ChatModel — loses all production lifecycle management
**Rationale:** Pool infrastructure verified against neocortex (10+ concurrent cognitive phases), life (per-user sessions), engine (Wacky Manor batch execution). Clearing policies, AIMD admission, and elastic scaling are genuine CaseHub value-add. Maps 1:1 — operations become lighter (instant create/clear/close vs process spawn/IPC/kill).
**Trade-offs:** Pool is overbuilt for the API world (pre-warming adds no value when creation is instant). Not harmful — just lighter.
**Sources:** SessionPool.java, ManagedSession.java, SessionPipeline.java source analysis, session deep-dive investigation
**Exploration:** deep-analysis
**Depends on:** D1 (ChatModel as model layer)
**Status:** captured

## D5: One generic builder module — vendor→LangChain4j mapping from agent-config.yaml

**Choice:** A single module reads `vendor:` from agent-config.yaml and constructs the right LangChain4j `ChatModel` builder. `vendor: anthropic` → `AnthropicChatModel.builder()`, `vendor: openai` → `OpenAiChatModel.builder()`, etc. All vendor SDK dependencies in one place. The agent-config.yaml format is unchanged.
**Alternatives:**
- Keep per-vendor modules with just builder code — scattered dependencies, N modules for N vendors
- No configuration layer, construct ChatModel directly — loses CaseHub's unified configuration model
**Rationale:** The per-vendor modules (~3,300 lines) collapse into a configuration mapping table. CaseHub's unified agent-config.yaml model (aliases, chains, tiers, ModelRegistry) stays intact. Consumer experience unchanged.
**Trade-offs:** One module with all vendor SDK dependencies. Acceptable — vendor SDKs are transitive through LangChain4j anyway.
**Sources:** agent-config.yaml examples, per-vendor module analysis (agent-claude-core 955L, agent-openai-core 691L, agent-gemini-core 548L, agent-ollama-core 106L, agent-codex-core 180L)
**Exploration:** quick
**Depends on:** D1 (ChatModel as model layer)
**Status:** captured

## D6: Delete all per-vendor backend modules and CLI backends

**Choice:** Delete agent-claude-core, agent-openai-core, agent-gemini-core, agent-ollama-core, agent-codex-core, and all their CDI wiring modules. Delete CLI/subprocess backends (ClaudeAgentProvider, CodexAgentBackend). ~3,300 lines removed. Force-fail on old APIs — no backward compatibility shims.
**Alternatives:**
- Keep CLI backends as a carve-out — contradicts deleting backends, creates architectural inconsistency
- Deprecate gradually — carries technical debt, delays migration, pre-release discipline says no
**Rationale:** CLI backends have zero production consumers (verified). Per-vendor API backends duplicate LangChain4j with fewer features. Pre-release: fail fast to force migration. Don't carry over old designs.
**Trade-offs:** Breaking change across all consumer repos. Pre-release, this is the right thing — clean migration now vs indefinite compatibility burden.
**Sources:** CLI backend usage analysis (zero consumers), consumer usage map
**Exploration:** deep-analysis
**Depends on:** D1 (ChatModel), D2 (no AgentBackend), D5 (builder module)
**Status:** captured

## D7: thinkingTokens shim via ObservingChatModel decorator

**Choice:** An `ObservingChatModel` decorator wraps the routing ChatModel. It extracts thinking text from the response, estimates token count (chars÷4), measures API duration, and returns a `CasehubTokenUsage extends TokenUsage` with the extra fields. Standard API — consumers who care cast, consumers who don't see regular TokenUsage.
**Alternatives:**
- Wait for upstream — blocks demos and dev work
- Side-channel (thread-local) — invisible, error-prone
- Wrapper return type — non-standard API, doesn't compose with AiServices
**Rationale:** Keeps thinkingTokens working in dashboards and cost accounting. One-line swap when LangChain4j adds the field upstream. Decorator pattern means the enrichment is invisible to consumers who don't need it.
**Trade-offs:** Token estimate is approximate (chars÷4). Acceptable for demos — production will use the real value when upstream catches up.
**Sources:** AnthropicTokenUsage source analysis (thinkingTokens confirmed absent in all versions)
**Exploration:** quick
**Depends on:** D1 (ChatModel), D3 (standard API)
**Status:** captured

## D8: Caching configured at model build time

**Choice:** Caching is enabled via LangChain4j builder settings (`cacheSystemMessages(true)`, `cacheTools(true)`, `enablePromptCaching(true)` for Vertex). Set once at model construction from agent-config.yaml properties. No per-request cache configuration needed.
**Alternatives:**
- Per-request cache control (CaseHub's CachePolicy enum) — more granular but unnecessary complexity. The builder settings cover all current use cases.
- No caching configuration — relies on defaults. Wasteful.
**Rationale:** Benchmark showed caching works at model level — 50 agents, flat latency despite growing conversation. The old CachePolicy enum (NONE, SYSTEM_AND_TOOLS, ALL_STATIC) is a strict subset of LangChain4j's caching. Delete it.
**Trade-offs:** Less granular than per-request control. If a consumer needs different caching per request, they'd need to construct a separate ChatModel. No current consumer needs this.
**Sources:** LangChain4j AnthropicChatModel builder analysis, Vertex enablePromptCaching analysis, benchmark results
**Exploration:** quick
**Depends on:** D1 (ChatModel), D5 (builder module)
**Status:** captured

## D9: Two interaction models — turn-based batch + async

**Choice:** SessionPipeline supports both models via existing API: `executeBatch()` for synchronized turn-based work (Wacky Manor), `executeSingle()`/`executeSinglePriority()` for async agents. No changes needed — both work with ChatModel-backed sessions.
**Alternatives:**
- Separate abstractions for turn-based vs async — unnecessary, the pipeline already handles both
**Rationale:** Both interaction models verified against existing code. Turn-based: engine's TickExecutor uses executeBatch() with virtual threads. Async: individual agent calls go through executeSingle(). AIMD admission controls both.
**Trade-offs:** None.
**Sources:** SessionPipeline.java source analysis, engine Wacky Manor investigation
**Exploration:** quick
**Depends on:** D4 (pool stays)
**Status:** captured

## D10: Force migration — no backward compatibility

**Choice:** Delete old APIs entirely. No deprecation annotations, no shims, no adapters. Consumer repos that import AgentProvider, AgentBackend, invoke(), AgentEvent, InvocationComplete will fail to compile. Each consumer migrates to ChatModel + sessions.
**Alternatives:**
- Gradual deprecation with adapters — carries two abstractions, delays cleanup
- Adapter layer that maps old API to new — technical debt, hides migration issues
**Rationale:** Pre-release discipline. Every consumer repo is under CaseHub's control. Compile failures surface migration work immediately. The migration is straightforward — most consumers just call ChatModel.chat() where they called invoke(). Carrying old designs forward means they never get cleaned up.
**Trade-offs:** All consumer repos need migration work in the same window. Pre-release with 12 repos, this is manageable. Post-release it would not be.
**Sources:** Consumer usage map (12 repos, 6 LLM interaction patterns), user directive
**Exploration:** quick
**Status:** captured

## D11: ToolUseLoop and StructuredAgentInvoker stay for now

**Choice:** Keep ToolUseLoop (119 lines, 1 consumer) and StructuredAgentInvoker (175 lines, used by agency/soc/devtown). Both work with ChatModel directly. Migrate to AiServices/ToolService independently when a use case warrants it — not as part of this restructuring.
**Alternatives:**
- Migrate to AiServices now — no current pattern benefits from it (investigated). Adds complexity for no gain.
- Delete and force migration to AiServices — risky, AiServices DSL doesn't match CaseHub's patterns (all text-in/text-out with custom domain parsing)
**Rationale:** ToolUseLoop uses ChatModel (not AgentBackend) — it works unchanged. StructuredAgentInvoker is simpler and more robust than AiServices for CaseHub's JSON extraction patterns (handles markdown fences, preamble text). AiServices is available for free via ChatModel if a future pattern warrants it.
**Trade-offs:** Two utility classes that partially overlap with LangChain4j features. Acceptable — they're small, they work, and they're better fit for current patterns.
**Sources:** LLM interaction pattern catalog, AiServices deep analysis
**Exploration:** deep-analysis
**Status:** captured

## D12: AgentEvent stays for streaming consumers

**Choice:** `AgentEvent` sealed hierarchy stays. A bridge utility translates `StreamingChatResponseHandler` callbacks to `Multi<AgentEvent>` for Quarkus consumers that need reactive streaming (life's AvatarEventMapper). The bridge is a utility function, not a fundamental API layer.
**Alternatives:**
- Delete AgentEvent, use StreamingChatResponseHandler callbacks directly — forces life to rewrite its reactive streaming to callback-based
- Replace with a new streaming type — unnecessary work, AgentEvent already maps 1:1 to LangChain4j's callbacks
**Rationale:** Life is the only consumer doing a sealed switch over all 7 event types. The bridge is ~30 lines. AgentEvent is architecturally correct for Quarkus (Mutiny Multi). The mapping is mechanical: onPartialResponse→TextDelta, onPartialThinking→ThinkingDelta, onPartialToolCall→ToolCallDelta, etc.
**Trade-offs:** Keeping a CaseHub-specific streaming type alongside LangChain4j's callbacks. The bridge is thin enough that this isn't a maintenance burden.
**Sources:** Consumer usage map (life is the only exhaustive event consumer), AgentEvent source analysis
**Exploration:** quick
**Depends on:** D3 (standard API — AgentEvent is for streaming, not the primary API)
**Status:** captured
