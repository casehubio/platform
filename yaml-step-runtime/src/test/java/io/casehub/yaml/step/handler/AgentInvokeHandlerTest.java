package io.casehub.yaml.step.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import io.casehub.yaml.core.step.InvokeBinding;
import io.casehub.yaml.core.step.Declaration;
import io.casehub.yaml.plugin.api.Result;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AgentInvokeHandlerTest {

    private final ObjectMapper mapper = new ObjectMapper();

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

    @Test
    void supportsOnlyAgentBindings() {
        var handler = new AgentInvokeHandler(mapper, null, List.of());
        assertThat(handler.supports(new InvokeBinding.Agent("test", null, null, false))).isTrue();
        assertThat(handler.supports(new InvokeBinding.Mcp("test"))).isFalse();
    }

    @Test
    void invokesChatModelAndCollectsText() {
        var model = chatModelReturning("Hello world", 100, 50);

        var handler = new AgentInvokeHandler(mapper, model, List.of());
        var binding = new InvokeBinding.Agent("analyst", null, "30s", false);
        var def     = new Declaration("test", null, Map.of(), Map.of(), binding);

        var    action = handler.create(def, binding);
        Result result = action.execute(Map.of("input", "data"), null);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsKey("response");
        assertThat((String) result.output().get("response")).isEqualTo("Hello world");
        assertThat(result.executionMetadata()).containsEntry("descriptor", "analyst");
        assertThat(result.executionMetadata()).containsKey("inputTokens");
    }

    @Test
    void resolvesDescriptorFromRegistrar() {
        var model = chatModelReturning("analysis done", 50, 30);

        io.casehub.eidos.api.AgentDescriptor descriptor = io.casehub.eidos.api.AgentDescriptor.builder()
                .agentId("trade-analyst")
                .name("Trade Analyst")
                .slot("worker")
                .tenancyId("test-tenant")
                .briefing("You are a trade analyst")
                .build();

        var handler = new AgentInvokeHandler(mapper, model,
                List.of(() -> List.of(descriptor)));
        var binding = new InvokeBinding.Agent("trade-analyst", null, null, false);
        var def     = new Declaration("test", null, Map.of(), Map.of(), binding);

        var    action = handler.create(def, binding);
        Result result = action.execute(Map.of(), null);

        assertThat(result.isSuccess()).isTrue();
        assertThat((String) result.output().get("response")).isEqualTo("analysis done");
    }

    @Test
    void structuredOutputParsesJson() {
        var model = chatModelReturning("{\"level\":\"HIGH\",\"score\":0.95}", 50, 30);

        var handler = new AgentInvokeHandler(mapper, model, List.of());
        var binding = new InvokeBinding.Agent("analyst", null, null, true);
        var def     = new Declaration("test", null, Map.of(), Map.of(), binding);

        var    action = handler.create(def, binding);
        Result result = action.execute(Map.of(), null);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("level", "HIGH");
        assertThat(result.output()).containsEntry("score", 0.95);
    }

    @Test
    void failsGracefullyWithoutChatModel() {
        var handler = new AgentInvokeHandler(mapper, null, List.of());
        var binding = new InvokeBinding.Agent("analyst", null, null, false);
        var def     = new Declaration("test", null, Map.of(), Map.of(), binding);

        var    action = handler.create(def, binding);
        Result result = action.execute(Map.of(), null);

        assertThat(result.isSuccess()).isFalse();
        assertThat(((Result.Failure) result).message()).contains("ChatModel");
    }
}
