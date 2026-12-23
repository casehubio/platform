package io.casehub.platform.agent.router;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.FinishReason;
import dev.langchain4j.model.output.TokenUsage;
import io.casehub.platform.agent.CasehubTokenUsage;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ObservingChatModelTest {

    @Test
    void enrichesTokenUsageWithDuration() {
        var delegate = mock(ChatModel.class);
        when(delegate.chat(any(ChatRequest.class))).thenReturn(
                ChatResponse.builder()
                        .aiMessage(AiMessage.from("hello"))
                        .tokenUsage(new TokenUsage(10, 5))
                        .finishReason(FinishReason.STOP)
                        .build());

        var model = new ObservingChatModel(delegate);
        var response = model.chat(ChatRequest.builder()
                .messages(UserMessage.from("hi"))
                .build());

        assertThat(response.tokenUsage()).isInstanceOf(CasehubTokenUsage.class);
        var usage = (CasehubTokenUsage) response.tokenUsage();
        assertThat(usage.apiDurationMs()).isGreaterThanOrEqualTo(0);
        assertThat(usage.inputTokenCount()).isEqualTo(10);
        assertThat(usage.outputTokenCount()).isEqualTo(5);
    }

    @Test
    void preservesFinishReasonAndAiMessage() {
        var delegate = mock(ChatModel.class);
        when(delegate.chat(any(ChatRequest.class))).thenReturn(
                ChatResponse.builder()
                        .aiMessage(AiMessage.from("world"))
                        .tokenUsage(new TokenUsage(20, 10))
                        .finishReason(FinishReason.TOOL_EXECUTION)
                        .build());

        var model = new ObservingChatModel(delegate);
        var response = model.chat(ChatRequest.builder()
                .messages(UserMessage.from("hi"))
                .build());

        assertThat(response.aiMessage().text()).isEqualTo("world");
        assertThat(response.finishReason()).isEqualTo(FinishReason.TOOL_EXECUTION);
    }

    @Test
    void handlesNullTokenUsage() {
        var delegate = mock(ChatModel.class);
        when(delegate.chat(any(ChatRequest.class))).thenReturn(
                ChatResponse.builder()
                        .aiMessage(AiMessage.from("ok"))
                        .build());

        var model = new ObservingChatModel(delegate);
        var response = model.chat(ChatRequest.builder()
                .messages(UserMessage.from("hi"))
                .build());

        assertThat(response.tokenUsage()).isInstanceOf(CasehubTokenUsage.class);
        var usage = (CasehubTokenUsage) response.tokenUsage();
        assertThat(usage.inputTokenCount()).isNull();
        assertThat(usage.apiDurationMs()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void delegatesRequestUnchanged() {
        var delegate = mock(ChatModel.class);
        var request = ChatRequest.builder()
                .messages(UserMessage.from("test"))
                .build();
        when(delegate.chat(request)).thenReturn(
                ChatResponse.builder()
                        .aiMessage(AiMessage.from("reply"))
                        .tokenUsage(new TokenUsage(1, 1))
                        .build());

        var model = new ObservingChatModel(delegate);
        model.chat(request);

        org.mockito.Mockito.verify(delegate).chat(request);
    }
}
