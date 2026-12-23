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
import io.casehub.platform.agent.AgentSession;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class ChatMemorySession implements AgentSession {

    private final ChatModel model;
    private final List<ChatMessage> messages;

    public ChatMemorySession(ChatModel model, String systemPrompt) {
        this.model = model;
        this.messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(SystemMessage.from(systemPrompt));
        }
    }

    @Override
    public Multi<AgentEvent> query(String prompt) {
        var userMessage     = UserMessage.from(prompt);
        var requestMessages = new ArrayList<>(messages);
        requestMessages.add(userMessage);

        long start = System.nanoTime();
        ChatResponse response = model.chat(ChatRequest.builder()
                                                      .messages(requestMessages)
                                                      .build());
        long durationMs = (System.nanoTime() - start) / 1_000_000;

        AiMessage aiMessage = response.aiMessage();
        messages.add(userMessage);
        messages.add(aiMessage);

        TokenUsage usage        = response.tokenUsage();
        int        inputTokens  = usage != null && usage.inputTokenCount() != null ? usage.inputTokenCount() : 0;
        int        outputTokens = usage != null && usage.outputTokenCount() != null ? usage.outputTokenCount() : 0;

        var events = new ArrayList<AgentEvent>();
        if (aiMessage.text() != null) {
            events.add(new AgentEvent.TextDelta(aiMessage.text()));
        }
        events.add(new AgentEvent.InvocationComplete(
                inputTokens, outputTokens, 0,
                0, 0, null,
                durationMs, durationMs, null, messages.size() / 2,
                false, null, null));

        return Multi.createFrom().iterable(events);
    }

    @Override
    public void clear() {
        ChatMessage systemMsg = !messages.isEmpty() && messages.get(0) instanceof SystemMessage
                ? messages.get(0) : null;
        messages.clear();
        if (systemMsg != null) {
            messages.add(systemMsg);
        }
    }

    @Override
    public void close(Duration maxWait) {
        messages.clear();
    }

    @Override
    public Uni<Void> interrupt() {
        return Uni.createFrom().voidItem();
    }
}
