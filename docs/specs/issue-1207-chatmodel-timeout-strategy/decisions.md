# Decisions — ChatModel Timeout Strategy

## D1: Timeout enforcement mechanism

**Choice:** Decorator with annotation-driven per-component configuration
**Alternatives:**
- Vendor-native timeouts only — clean HTTP cancellation for Anthropic but Vertex has no timeout builder param; per-call variation requires a ChatModel factory per timeout value
- Per-call utility (ThreadLocal) — imperative, not discoverable, magic at a distance
**Rationale:** A `TimeoutChatModel` decorator enforces timeouts uniformly across all vendors (including Vertex which lacks builder-level timeout support). `@ChatTimeout("PT30S")` on the CDI injection point tells the ChatModel producer to wrap the delegate with that duration. No annotation → default timeout. Declarative, discoverable, fits existing CDI patterns, zero changes to call sites.
**Trade-offs:** Thread-based timeout can't cancel an in-flight HTTP request — it abandons the thread while the vendor's own timeout (10min for Anthropic SDK) eventually cleans up the connection. This is bounded but not instant.
**Sources:** VendorChatModelFactory.java, ObservingChatModel.java, AnthropicNativeChatModel.java, RouterBeans.java, platform#1207
**Exploration:** quick
**Status:** captured

## D2: Default timeout value

**Choice:** 2 minutes (PT2M)
**Alternatives:**
- 120 seconds (old AgentText.TIMEOUT) — effectively the same, the original engine value
- 3 minutes (old LlmAgentBase.INVOCATION_TIMEOUT) — devtown's review agents used this for heavier work, but too generous as a universal default
- 10 minutes (Anthropic SDK default) — far too long to serve as a safety net
**Rationale:** Matches the existing (dead) config default in AnthropicChatModelConfig. Long enough for most LLM calls including complex reasoning. Short enough to catch genuine hangs. App developers who need longer annotate @ChatTimeout("PT5M").
**Trade-offs:** Some complex multi-tool reasoning calls may legitimately exceed 2 minutes. Those components must use @ChatTimeout — the default won't silently accommodate them.
**Depends on:** D1 (decorator reads default from config)
**Sources:** AgentText.TIMEOUT (removed), LlmAgentBase.INVOCATION_TIMEOUT (removed), AnthropicChatModelConfig.java
**Exploration:** quick
**Status:** captured

## D3: Timeout exception type

**Choice:** RuntimeException wrapping java.util.concurrent.TimeoutException — no custom type
**Alternatives:**
- Custom ChatModelTimeoutException — a CaseHub-specific unchecked exception carrying model name, timeout duration, etc.
- LangChain4j exception type — LangChain4j doesn't define a timeout-specific exception
**Rationale:** No caller currently catches timeouts specifically. All 22 call sites let exceptions propagate. Introducing a named exception type is designing for a consumer that doesn't exist — YAGNI. Future.get(timeout, unit) naturally throws TimeoutException; wrapping in RuntimeException with a descriptive message preserves the cause chain for any caller that later needs to distinguish timeouts from model errors. When a concrete catch-and-handle pattern emerges across multiple callers, introduce a named type then.
**Trade-offs:** Callers who want to catch timeouts specifically must check cause instanceof TimeoutException rather than catching a named type. Acceptable friction until multiple callers demonstrate the need.
**Depends on:** D1 (decorator is the enforcement point)
**Sources:** java.util.concurrent.TimeoutException, ChatModel.chat() contract
**Exploration:** quick
**Status:** captured
