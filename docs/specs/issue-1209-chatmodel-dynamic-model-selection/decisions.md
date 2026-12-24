# Decisions — ChatModel Dynamic Model Selection

## D1: Per-call model selection mechanism

**Choice:** Use existing ChatRequest.parameters().modelName() — no new infrastructure
**Alternatives:**
- Per-model ChatModel beans via CDI — over-engineered, creates bean explosion for every model variant
- Custom RoutingChatModel enhancement — unnecessary, it already reads modelName from ChatRequest
**Rationale:** RoutingChatModel and AnthropicNativeChatModel already read modelName from ChatRequest.parameters() and route/call accordingly. The gap is purely that consumers don't pass .modelName() when building ChatRequest. Mechanical wiring fix.
**Trade-offs:** None — this is the intended LangChain4j pattern.
**Sources:** RoutingChatModel.java:33-40, AnthropicNativeChatModel.java:39-41, ChatRequest.Builder.modelName()
**Exploration:** quick
**Status:** captured
