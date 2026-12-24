# ChatModel Timeout Strategy

**Issue:** casehubio/platform#1207
**Branch:** issue-1207-chatmodel-timeout-strategy
**Date:** 2026-12-24

## Problem

During the LangChain4j alignment (#1205), explicit timeouts were removed from the
invocation path:

- `AgentText.TIMEOUT` (120s) in engine-adapter-core
- `LlmAgentBase.INVOCATION_TIMEOUT` (3min) in devtown
- `AgentSessionConfig.timeout` — not carried through to new ChatModel API

`ChatModel.chat()` is a blocking call. The Anthropic SDK's default timeout is 10
minutes. Without enforcement, LLM calls can hang for up to 10 minutes before the
vendor's own timeout fires — far longer than the original 2-3 minute safety nets.

There are 22 production call sites across 11 repos, all bare
`chatModel.chat(request)` with no timeout handling.

## Design

### TimeoutChatModel decorator

A new `TimeoutChatModel` implements `ChatModel` and wraps a delegate. On every
`chat()` call, it submits the delegate call to a virtual thread and waits with a
deadline via `Future.get(timeout, unit)`.

```java
public class TimeoutChatModel implements ChatModel {

    private final ChatModel delegate;
    private final Duration timeout;

    @Override
    public ChatResponse chat(ChatRequest request) {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            return executor.submit(() -> delegate.chat(request))
                    .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new RuntimeException(
                    "ChatModel call timed out after " + timeout, e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException re) throw re;
            throw new RuntimeException(e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("ChatModel call interrupted", e);
        }
    }
}
```

This sits in the decorator chain alongside `ObservingChatModel`. The wrapping
order is: `TimeoutChatModel` → `ObservingChatModel` → vendor ChatModel. Timeout
wraps outermost so the timing recorded by ObservingChatModel reflects the actual
API duration, not the timeout ceiling.

### @ChatTimeout annotation

A qualifier-style annotation on CDI injection points:

```java
@Retention(RUNTIME)
@Target({FIELD, PARAMETER, METHOD})
public @interface ChatTimeout {
    String value();  // ISO-8601 duration, e.g. "PT30S"
}
```

The platform ChatModel CDI producer (in `RouterBeans` for Quarkus,
`ChatModelRouterManualConfig` for Spring) wraps every ChatModel with the config
default timeout. Since the producer is `@ApplicationScoped`, it cannot read
`InjectionPoint` metadata (CDI restriction). App developers who need per-component
timeout override construct `new TimeoutChatModel(chatModel, customDuration)` directly
or define a `@Dependent`-scoped producer. The `@ChatTimeout` annotation serves as
both documentation and a marker for explicit wiring.

### Default timeout

The existing config property `casehub.platform.agent.anthropic.default-timeout`
(currently PT2M, dead code in `AnthropicChatModelConfig`) becomes the platform-wide
default. Rename to a vendor-neutral path:

```
casehub.platform.agent.chat-timeout=PT2M
```

Every ChatModel injection without `@ChatTimeout` gets wrapped with this default.
Components with legitimately longer-running calls (e.g., multi-tool reasoning,
review agents) must use `@ChatTimeout` to override — the default will not silently
accommodate them.

### Exception behaviour

On timeout, `TimeoutChatModel` throws `RuntimeException` wrapping
`java.util.concurrent.TimeoutException`. No custom exception type — none of the
22 call sites currently catch timeouts specifically. When a concrete
catch-and-handle pattern emerges, introduce a named type then.

### Resource lifecycle on timeout

When the timeout fires, the virtual thread running the delegate call is
interrupted. The underlying HTTP connection may not respond to interruption —
vendor SDK clients typically use their own thread pools and I/O. The abandoned
call continues until the vendor's own timeout fires (10 minutes for Anthropic SDK
default).

This is bounded and acceptable:
- The calling thread is unblocked immediately
- The abandoned HTTP call consumes a connection but no application thread
- The vendor timeout eventually cleans up the connection
- In practice, most LLM calls complete or fail within seconds — the timeout is a
  safety net for the rare hang, not a routine control path

## Scope

### In scope

- `TimeoutChatModel` decorator in platform agent-router-core (alongside ObservingChatModel)
- `@ChatTimeout` annotation in platform-api (zero-dependency)
- CDI producer changes in `RouterBeans` (Quarkus) and `ChatModelRouterManualConfig` (Spring)
- Promote `default-timeout` config to vendor-neutral path
- Wire the existing dead config value to actual enforcement
- Unit tests for TimeoutChatModel (timeout fires, normal call passes through,
  exception propagation)

### Out of scope

- Vendor-native HTTP timeouts (can be layered later as an optimisation)
- Per-call override utility (can be added when a use case emerges)
- Retry-on-timeout logic (no current consumer)
- StreamingChatModel timeout (separate concern, deferred to #1210)
- Changes to any of the 22 call sites (they get timeout protection for free via
  the decorator)

## Testing

- `TimeoutChatModel` unit tests:
  - Delegate completes within timeout → response returned
  - Delegate exceeds timeout → RuntimeException with TimeoutException cause
  - Delegate throws exception → exception propagated unchanged
  - Delegate interrupted → InterruptedException handling
- Integration test: `@ChatTimeout` annotation produces a correctly-wrapped
  ChatModel via CDI
- Verify default config value is applied when no annotation present

## References

- `VendorChatModelFactory.java` — current ChatModel construction, no timeout config
- `ObservingChatModel.java` — existing decorator, timing instrumentation
- `AnthropicNativeChatModel.java` — dead `defaultTimeout` field
- `AnthropicChatModelConfig.java` — existing `default-timeout = PT2M` config
- `RouterBeans.java` — Quarkus ChatModel CDI producer
- `ChatModelRouterManualConfig.java` — Spring ChatModel configuration
- casehubio/platform#1205 — LangChain4j alignment (parent migration)
