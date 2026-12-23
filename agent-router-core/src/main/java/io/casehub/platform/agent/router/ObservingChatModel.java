package io.casehub.platform.agent.router;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import io.casehub.platform.agent.CasehubTokenUsage;

public class ObservingChatModel implements ChatModel {

    private final ChatModel delegate;

    public ObservingChatModel(ChatModel delegate) {
        this.delegate = delegate;
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        long start = System.nanoTime();
        ChatResponse response = delegate.chat(request);
        long durationMs = (System.nanoTime() - start) / 1_000_000;

        TokenUsage base = response.tokenUsage();
        int thinkingTokens = 0;
        CasehubTokenUsage enriched = base != null
                ? CasehubTokenUsage.from(base, thinkingTokens, durationMs)
                : new CasehubTokenUsage(null, null, thinkingTokens, durationMs);

        return ChatResponse.builder()
                .aiMessage(response.aiMessage())
                .metadata(response.metadata().toBuilder()
                        .tokenUsage(enriched)
                        .build())
                .build();
    }
}
