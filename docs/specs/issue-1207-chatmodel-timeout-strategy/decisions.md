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
