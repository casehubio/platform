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
import static org.mockito.Mockito.verify;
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

        verify(delegate).chat(REQUEST);
    }
}
