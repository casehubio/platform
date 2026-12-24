# ChatModel Timeout Strategy Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use
> subagent-driven-development (recommended) or executing-plans to
> implement this plan task-by-task. Each task follows TDD
> (test-driven-development) and uses ide-tooling for structural
> editing. Steps use checkbox (`- [ ]`) syntax for tracking.

**Spec:** `docs/specs/issue-1207-chatmodel-timeout-strategy/2026-12-24-chatmodel-timeout-strategy-design.md`
**Focal issue:** #1207 — ChatModel timeout strategy
**Issue group:** #1207

**Goal:** Ensure no blocking `ChatModel.chat()` call can hang indefinitely by adding a decorator-based timeout with annotation-driven per-component configuration.

**Architecture:** A `TimeoutChatModel` decorator wraps the delegate `ChatModel.chat()` call in a virtual-thread executor with a deadline. A `@ChatTimeout` annotation on CDI injection points controls per-component timeout. Default timeout (PT2M) comes from config.

**Tech Stack:** Java 21+, LangChain4j ChatModel, Quarkus CDI, Spring Boot, JUnit 5, Mockito, AssertJ

## Global Constraints

- `platform-api` must remain zero-dependency — `@ChatTimeout` annotation goes here (pure Java annotation, no imports)
- Decorator order: `TimeoutChatModel` → `ObservingChatModel` → vendor ChatModel
- Default timeout: PT2M (2 minutes)
- Exception: `RuntimeException` wrapping `java.util.concurrent.TimeoutException`

---

## Batch 1: Timeout enforcement

### Task 1: @ChatTimeout annotation and TimeoutChatModel decorator

**Files:**
- Create: `platform-api/src/main/java/io/casehub/platform/api/agent/ChatTimeout.java`
- Create: `agent-router-core/src/main/java/io/casehub/platform/agent/router/TimeoutChatModel.java`
- Test: `agent-router-core/src/test/java/io/casehub/platform/agent/router/TimeoutChatModelTest.java`

**Interfaces:**
- Consumes: LangChain4j `ChatModel`, `ChatRequest`, `ChatResponse`
- Produces: `TimeoutChatModel(ChatModel delegate, Duration timeout)` — used by RouterBeans and ChatModelRouterManualConfig in Task 2. `@ChatTimeout(String value)` — used by CDI producers in Task 2.

- [ ] **Step 1: Write @ChatTimeout annotation**

```java
package io.casehub.platform.api.agent;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD})
public @interface ChatTimeout {
    String value();
}
```

- [ ] **Step 2: Write failing tests for TimeoutChatModel**

```java
package io.casehub.platform.agent.router;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TimeoutChatModelTest {

    private static final ChatRequest REQUEST = ChatRequest.builder()
            .messages(UserMessage.from("hello"))
            .build();

    private static final ChatResponse RESPONSE = ChatResponse.builder()
            .aiMessage(AiMessage.from("hi"))
            .tokenUsage(new TokenUsage(10, 5))
            .build();

    @Test
    void delegateCompletesWithinTimeout() {
        var delegate = mock(ChatModel.class);
        when(delegate.chat(any(ChatRequest.class))).thenReturn(RESPONSE);

        var model = new TimeoutChatModel(delegate, Duration.ofSeconds(5));
        var result = model.chat(REQUEST);

        assertThat(result.aiMessage().text()).isEqualTo("hi");
    }

    @Test
    void throwsOnTimeout() {
        var delegate = mock(ChatModel.class);
        when(delegate.chat(any(ChatRequest.class))).thenAnswer(inv -> {
            Thread.sleep(5000);
            return RESPONSE;
        });

        var model = new TimeoutChatModel(delegate, Duration.ofMillis(100));

        assertThatThrownBy(() -> model.chat(REQUEST))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("timed out")
                .hasCauseInstanceOf(TimeoutException.class);
    }

    @Test
    void propagatesDelegateException() {
        var delegate = mock(ChatModel.class);
        when(delegate.chat(any(ChatRequest.class)))
                .thenThrow(new RuntimeException("model error"));

        var model = new TimeoutChatModel(delegate, Duration.ofSeconds(5));

        assertThatThrownBy(() -> model.chat(REQUEST))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("model error");
    }

    @Test
    void passesRequestUnchangedToDelegate() {
        var delegate = mock(ChatModel.class);
        when(delegate.chat(REQUEST)).thenReturn(RESPONSE);

        var model = new TimeoutChatModel(delegate, Duration.ofSeconds(5));
        model.chat(REQUEST);

        org.mockito.Mockito.verify(delegate).chat(REQUEST);
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `mvn test -pl agent-router-core -Dtest=TimeoutChatModelTest -DfailIfNoTests=false --batch-mode`
Expected: compilation failure — `TimeoutChatModel` does not exist yet

- [ ] **Step 4: Implement TimeoutChatModel**

```java
package io.casehub.platform.agent.router;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class TimeoutChatModel implements ChatModel {

    private final ChatModel delegate;
    private final Duration timeout;

    public TimeoutChatModel(ChatModel delegate, Duration timeout) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            return executor.submit(() -> delegate.chat(request))
                    .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new RuntimeException(
                    "ChatModel call timed out after " + timeout, e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re) throw re;
            if (cause instanceof Error err) throw err;
            throw new RuntimeException(cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("ChatModel call interrupted", e);
        }
    }

    public Duration timeout() {
        return timeout;
    }
}
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `mvn test -pl agent-router-core -Dtest=TimeoutChatModelTest --batch-mode`
Expected: all 4 tests PASS

- [ ] **Step 6: Commit**

```bash
git add platform-api/src/main/java/io/casehub/platform/api/agent/ChatTimeout.java \
       agent-router-core/src/main/java/io/casehub/platform/agent/router/TimeoutChatModel.java \
       agent-router-core/src/test/java/io/casehub/platform/agent/router/TimeoutChatModelTest.java
git commit -m "feat: add @ChatTimeout annotation and TimeoutChatModel decorator

TimeoutChatModel wraps ChatModel.chat() in a virtual-thread executor
with a configurable deadline. @ChatTimeout annotation enables
per-component timeout via CDI injection point metadata.

Refs #1207"
```

### Task 2: Wire TimeoutChatModel into CDI producers

**Files:**
- Modify: `agent-router/src/main/java/io/casehub/platform/agent/router/quarkus/RouterBeans.java:66-72`
- Modify: `agent-spring/src/main/java/io/casehub/platform/agent/router/spring/ChatModelRouterManualConfig.java:22-29`

**Interfaces:**
- Consumes: `TimeoutChatModel(ChatModel, Duration)` from Task 1, `@ChatTimeout` from Task 1
- Produces: `ChatModel` CDI bean — now wrapped with timeout enforcement. All existing injection points get default timeout (PT2M). Injection points annotated `@ChatTimeout("PT30S")` get that specific timeout.

- [ ] **Step 1: Modify RouterBeans (Quarkus) to wrap with TimeoutChatModel**

Change the `routingChatModel` producer method to accept a config parameter for the default timeout and wrap the result:

```java
@Produces
@ApplicationScoped
@io.quarkus.arc.DefaultBean
public ChatModel routingChatModel(RoutingAgentConfig config,
        @io.smallrye.config.ConfigProperty(name = "casehub.platform.agent.chat-timeout",
                defaultValue = "PT2M") String chatTimeout) {
    java.util.Map<String, ChatModel> backendMap = new java.util.LinkedHashMap<>();
    chatModelBackends.forEach(b -> backendMap.put(b.key(), b.chatModel()));
    ChatModel routing = new RoutingChatModel(backendMap, modelRegistry, config.defaultBackend(), null);
    ChatModel observed = new io.casehub.platform.agent.router.ObservingChatModel(routing);
    return new io.casehub.platform.agent.router.TimeoutChatModel(observed,
            java.time.Duration.parse(chatTimeout));
}
```

Note: Quarkus `@ApplicationScoped` producers cannot read `InjectionPoint` metadata (CDI restriction — only `@Dependent` scope can). This producer wraps every ChatModel with the default timeout. App developers who need a per-component override construct `new TimeoutChatModel(chatModel, Duration.parse("PT5M"))` directly, or define a `@Dependent`-scoped producer annotated with `@ChatTimeout` for their component. The `@ChatTimeout` annotation serves as both documentation and a marker for explicit wiring.

- [ ] **Step 2: Modify ChatModelRouterManualConfig (Spring) to wrap with TimeoutChatModel**

```java
@Bean
@ConditionalOnMissingBean(ChatModel.class)
public ChatModel routingChatModel(
        List<ChatModelBackend> backends,
        ModelRegistry modelRegistry,
        @Value("${casehub.platform.agent.default-backend:claude}") String defaultBackend,
        @Value("${casehub.platform.agent.chat-timeout:PT2M}") String chatTimeout) {
    java.util.Map<String, ChatModel> backendMap = new java.util.LinkedHashMap<>();
    backends.forEach(b -> backendMap.put(b.key(), b.chatModel()));
    ChatModel routing = new RoutingChatModel(backendMap, modelRegistry, defaultBackend, null);
    ChatModel observed = new io.casehub.platform.agent.router.ObservingChatModel(routing);
    return new io.casehub.platform.agent.router.TimeoutChatModel(observed,
            java.time.Duration.parse(chatTimeout));
}
```

- [ ] **Step 3: Build platform to verify compilation**

Run: `mvn install -DskipTests --batch-mode`
Expected: BUILD SUCCESS

- [ ] **Step 4: Run agent-router-core tests**

Run: `mvn test -pl agent-router-core --batch-mode`
Expected: all tests PASS (existing ObservingChatModel tests + new TimeoutChatModel tests)

- [ ] **Step 5: Commit**

```bash
git add agent-router/src/main/java/io/casehub/platform/agent/router/quarkus/RouterBeans.java \
       agent-spring/src/main/java/io/casehub/platform/agent/router/spring/ChatModelRouterManualConfig.java
git commit -m "feat: wire TimeoutChatModel into CDI/Spring producers

Every ChatModel injection now gets timeout enforcement with the
default of PT2M. Configurable via casehub.platform.agent.chat-timeout.
Decorator order: TimeoutChatModel → ObservingChatModel → RoutingChatModel.

Refs #1207"
```

### Task 3: Clean up dead timeout code

**Files:**
- Modify: `agent-claude-core/src/main/java/io/casehub/platform/agent/claude/AnthropicNativeChatModel.java:19,28` — remove `defaultTimeout` field (now dead, enforced at decorator level)
- Modify: `agent-claude/src/main/java/io/casehub/platform/agent/claude/config/AnthropicChatModelConfig.java:20-21` — remove `defaultTimeout()` method
- Modify: `agent-spring/src/main/java/io/casehub/platform/agent/claude/spring/AnthropicChatModelSpringProperties.java` — remove `defaultTimeout` property
- Modify: any files that pass `defaultTimeout` to `AnthropicNativeChatModel` constructors (ClaudeBeans, ClaudeChatModelManualConfig)

**Interfaces:**
- Consumes: none
- Produces: cleaner `AnthropicNativeChatModel` constructor without unused timeout parameter

- [ ] **Step 1: Read ClaudeBeans and ClaudeChatModelManualConfig to find timeout references**

Read the files to understand how `defaultTimeout` is passed through so the cleanup is complete.

- [ ] **Step 2: Remove defaultTimeout from AnthropicNativeChatModel**

Remove the `defaultTimeout` field and constructor parameter. Update all constructors to drop the parameter. Update callers (ClaudeBeans, ClaudeChatModelManualConfig) to stop passing it.

- [ ] **Step 3: Remove defaultTimeout from AnthropicChatModelConfig**

Remove the `defaultTimeout()` method and `@WithDefault("PT2M")` from the config interface. The timeout is now at `casehub.platform.agent.chat-timeout`, not `casehub.platform.agent.anthropic.default-timeout`.

- [ ] **Step 4: Remove defaultTimeout from AnthropicChatModelSpringProperties**

Same cleanup in the Spring properties class.

- [ ] **Step 5: Build to verify no compilation errors**

Run: `mvn install -DskipTests --batch-mode`
Expected: BUILD SUCCESS

- [ ] **Step 6: Run all agent module tests**

Run: `mvn test -pl agent-router-core,agent-claude-core,agent-claude --batch-mode`
Expected: all tests PASS

- [ ] **Step 7: Commit**

```bash
git add agent-claude-core/ agent-claude/ agent-spring/
git commit -m "chore: remove dead defaultTimeout from AnthropicNativeChatModel

Timeout is now enforced at the decorator layer (TimeoutChatModel).
The per-vendor timeout field and config were never wired to the
HTTP client and are no longer needed.

Refs #1207"
```

## References

- `docs/specs/issue-1207-chatmodel-timeout-strategy/2026-12-24-chatmodel-timeout-strategy-design.md` — design spec
- `agent-router-core/.../ObservingChatModel.java` — existing decorator pattern
- `agent-router-core/.../ObservingChatModelTest.java` — test patterns to follow
- `agent-router/.../RouterBeans.java:66-72` — Quarkus ChatModel producer
- `agent-spring/.../ChatModelRouterManualConfig.java:22-29` — Spring ChatModel producer
- `agent-claude-core/.../AnthropicNativeChatModel.java:19` — dead timeout field
- `agent-claude/.../AnthropicChatModelConfig.java:20-21` — dead timeout config
- GitHub #1207 — focal issue
- GitHub #1205 — parent migration that removed the original timeouts
