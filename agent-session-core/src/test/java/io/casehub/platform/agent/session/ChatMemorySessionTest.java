package io.casehub.platform.agent.session;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import io.casehub.platform.agent.AgentEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatMemorySessionTest {

    private ChatModel stubModel(String reply) {
        var model = mock(ChatModel.class);
        when(model.chat(any(ChatRequest.class))).thenReturn(
                ChatResponse.builder()
                        .aiMessage(AiMessage.from(reply))
                        .tokenUsage(new TokenUsage(10, 5))
                        .build());
        return model;
    }

    @Test
    void queryReturnsTextDeltaAndInvocationComplete() {
        var model = stubModel("hello");
        var session = new ChatMemorySession(model, "You are helpful.");

        List<AgentEvent> events = new ArrayList<>();
        session.query("hi").subscribe().with(events::add);

        assertThat(events).hasSize(2);
        assertThat(events.get(0)).isInstanceOf(AgentEvent.TextDelta.class);
        assertThat(((AgentEvent.TextDelta) events.get(0)).text()).isEqualTo("hello");
        assertThat(events.get(1)).isInstanceOf(AgentEvent.InvocationComplete.class);
        var complete = (AgentEvent.InvocationComplete) events.get(1);
        assertThat(complete.inputTokens()).isEqualTo(10);
        assertThat(complete.outputTokens()).isEqualTo(5);
    }

    @Test
    void queryAccumulatesConversationHistory() {
        var model  = mock(ChatModel.class);
        var captor = ArgumentCaptor.forClass(ChatRequest.class);
        when(model.chat(any(ChatRequest.class))).thenReturn(
                ChatResponse.builder()
                            .aiMessage(AiMessage.from("1"))
                            .tokenUsage(new TokenUsage(10, 5))
                            .build());

        var session = new ChatMemorySession(model, "counter");
        session.query("first").subscribe().with(e -> {});

        when(model.chat(captor.capture())).thenReturn(
                ChatResponse.builder()
                            .aiMessage(AiMessage.from("2"))
                            .tokenUsage(new TokenUsage(20, 10))
                            .build());
        session.query("second").subscribe().with(e -> {});

        List<ChatMessage> messages = captor.getValue().messages();
        assertThat(messages).hasSize(4);
        assertThat(messages.get(0)).isInstanceOf(SystemMessage.class);
        assertThat(messages.get(1)).isInstanceOf(UserMessage.class);
        assertThat(messages.get(2)).isInstanceOf(AiMessage.class);
        assertThat(messages.get(3)).isInstanceOf(UserMessage.class);
    }

    @Test
    void clearResetsToSystemPromptOnly() {
        var model = mock(ChatModel.class);
        var captor = ArgumentCaptor.forClass(ChatRequest.class);
        when(model.chat(any(ChatRequest.class))).thenReturn(
                ChatResponse.builder()
                        .aiMessage(AiMessage.from("1"))
                        .tokenUsage(new TokenUsage(10, 5))
                        .build());

        var session = new ChatMemorySession(model, "counter");
        session.query("first").subscribe().with(e -> {});
        session.clear();

        when(model.chat(captor.capture())).thenReturn(
                ChatResponse.builder()
                        .aiMessage(AiMessage.from("1"))
                        .tokenUsage(new TokenUsage(10, 5))
                        .build());
        session.query("after clear").subscribe().with(e -> {});

        List<ChatMessage> messages = captor.getValue().messages();
        assertThat(messages).hasSize(2);
        assertThat(messages.get(0)).isInstanceOf(SystemMessage.class);
        assertThat(messages.get(1)).isInstanceOf(UserMessage.class);
    }

    @Test
    void noSystemPromptWhenNull() {
        var model = mock(ChatModel.class);
        var captor = ArgumentCaptor.forClass(ChatRequest.class);
        when(model.chat(captor.capture())).thenReturn(
                ChatResponse.builder()
                        .aiMessage(AiMessage.from("ok"))
                        .tokenUsage(new TokenUsage(5, 3))
                        .build());

        var session = new ChatMemorySession(model, null);
        session.query("hello").subscribe().with(e -> {});

        List<ChatMessage> messages = captor.getValue().messages();
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0)).isInstanceOf(UserMessage.class);
    }

    @Test
    void closeIsIdempotent() {
        var model = stubModel("ok");
        var session = new ChatMemorySession(model, null);
        session.close();
        session.close();
    }
}
