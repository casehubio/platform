package io.casehub.platform.agent;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

@DefaultBean
@ApplicationScoped
public class NoOpChatModel implements ChatModel {

    private static final Logger LOG = Logger.getLogger(NoOpChatModel.class);

    @Override
    public ChatResponse chat(ChatRequest request) {
        LOG.warn("NoOpChatModel is active — add a real ChatModel provider "
                 + "(agent-claude, agent-langchain4j, or a custom implementation) to the classpath");
        return ChatResponse.builder()
                .aiMessage(AiMessage.from("{}"))
                .build();
    }
}
