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
