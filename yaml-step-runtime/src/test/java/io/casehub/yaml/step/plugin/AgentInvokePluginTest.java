package io.casehub.yaml.step.plugin;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.Result;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AgentInvokePluginTest {

    private final AgentInvokePlugin plugin = new AgentInvokePlugin();

    @Test
    void invokesAgentAndCapturesResult() {
        var model = chatModelReturning("Moderate risk: 60% equities.", 10, 50);
        var services = new MapServiceRegistry()
                .register(ChatModel.class, model);

        Result result = plugin.execute(Map.of("prompt", "What's my risk profile?"), services);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output().get("text")).isEqualTo("Moderate risk: 60% equities.");
    }

    @Test
    void failsWithoutChatModel() {
        var services = new MapServiceRegistry();
        Result result = plugin.execute(Map.of("prompt", "hello"), services);
        assertThat(result.isSuccess()).isFalse();
        assertThat(((Result.Failure) result).message()).contains("ChatModel");
    }

    @Test
    void failsWithoutPrompt() {
        var model = chatModelReturning("response", 10, 50);
        var services = new MapServiceRegistry()
                .register(ChatModel.class, model);

        Result result = plugin.execute(Map.of(), services);
        assertThat(result.isSuccess()).isFalse();
        assertThat(((Result.Failure) result).message()).contains("prompt");
    }

    @Test
    void capturesTokensAndDuration() {
        var model = chatModelReturning("response text", 10, 50);
        var services = new MapServiceRegistry()
                .register(ChatModel.class, model);

        Result result = plugin.execute(Map.of("prompt", "test"), services);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsKey("tokens");
        assertThat(result.output()).containsKey("duration");
    }

    private static ChatModel chatModelReturning(String text, int inputTokens, int outputTokens) {
        return new ChatModel() {
            @Override
            public ChatResponse chat(ChatRequest request) {
                return ChatResponse.builder()
                        .aiMessage(AiMessage.from(text))
                        .tokenUsage(new TokenUsage(inputTokens, outputTokens))
                        .build();
            }
        };
    }
}
