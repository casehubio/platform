package io.casehub.platform.agent.claude.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(name = "dev.langchain4j.model.anthropic.AnthropicStreamingChatModel")
@EnableConfigurationProperties(AnthropicChatModelSpringProperties.class)
public class AnthropicStreamingChatModelManualConfig {

    @Bean
    public dev.langchain4j.model.chat.StreamingChatModel anthropicStreamingChatModel(
            AnthropicChatModelSpringProperties config) {
        var builder = dev.langchain4j.model.anthropic.AnthropicStreamingChatModel.builder()
                .modelName(config.defaultModel())
                .maxTokens(config.maxTokens());
        config.apiKey().ifPresent(builder::apiKey);
        return builder.build();
    }
}
