package io.casehub.platform.agent.claude;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import io.casehub.platform.agent.CachePolicy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LangChain4jAnthropicMapperTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void toAnthropicMessages_noCachePolicy_noCacheControl() throws Exception {
        var messages = List.<ChatMessage>of(
                UserMessage.from("hello"),
                AiMessage.from("hi"),
                UserMessage.from("bye"));

        var result = LangChain4jAnthropicMapper.toAnthropicMessages(messages);

        assertThat(result).hasSize(3);
        for (var msg : result) {
            assertThat(JSON.writeValueAsString(msg)).doesNotContain("cache_control");
        }
    }

    @Test
    void toAnthropicMessages_systemAndTools_noCacheControlOnMessages() throws Exception {
        var messages = List.<ChatMessage>of(
                SystemMessage.from("system prompt"),
                UserMessage.from("hello"),
                AiMessage.from("hi"),
                UserMessage.from("bye"));

        var result = LangChain4jAnthropicMapper.toAnthropicMessages(messages, CachePolicy.SYSTEM_AND_TOOLS);

        assertThat(result).hasSize(3);
        for (var msg : result) {
            assertThat(JSON.writeValueAsString(msg)).doesNotContain("cache_control");
        }
    }

    @Test
    void toAnthropicMessages_allStatic_addsCacheControlToPenultimate() throws Exception {
        var messages = List.<ChatMessage>of(
                UserMessage.from("hello"),
                AiMessage.from("hi there"),
                UserMessage.from("how are you"));

        var result = LangChain4jAnthropicMapper.toAnthropicMessages(messages, CachePolicy.ALL_STATIC);

        assertThat(result).hasSize(3);
        assertThat(JSON.writeValueAsString(result.get(1))).contains("cache_control");
        assertThat(JSON.writeValueAsString(result.get(0))).doesNotContain("cache_control");
        assertThat(JSON.writeValueAsString(result.get(2))).doesNotContain("cache_control");
    }

    @Test
    void toAnthropicMessages_allStatic_singleMessage_noCacheControl() throws Exception {
        var messages = List.<ChatMessage>of(UserMessage.from("hello"));

        var result = LangChain4jAnthropicMapper.toAnthropicMessages(messages, CachePolicy.ALL_STATIC);

        assertThat(result).hasSize(1);
        assertThat(JSON.writeValueAsString(result.get(0))).doesNotContain("cache_control");
    }

    @Test
    void toAnthropicMessages_allStatic_withSystemMessage_excludesSystemFromCount() throws Exception {
        var messages = List.<ChatMessage>of(
                SystemMessage.from("system"),
                UserMessage.from("hello"),
                AiMessage.from("hi"),
                UserMessage.from("bye"));

        var result = LangChain4jAnthropicMapper.toAnthropicMessages(messages, CachePolicy.ALL_STATIC);

        assertThat(result).hasSize(3);
        assertThat(JSON.writeValueAsString(result.get(1))).contains("cache_control");
        assertThat(JSON.writeValueAsString(result.get(0))).doesNotContain("cache_control");
        assertThat(JSON.writeValueAsString(result.get(2))).doesNotContain("cache_control");
    }

    @Test
    void toAnthropicMessages_allStatic_longerConversation_cachesOnlyPenultimate() throws Exception {
        var messages = List.<ChatMessage>of(
                UserMessage.from("first"),
                AiMessage.from("response1"),
                UserMessage.from("second"),
                AiMessage.from("response2"),
                UserMessage.from("third"));

        var result = LangChain4jAnthropicMapper.toAnthropicMessages(messages, CachePolicy.ALL_STATIC);

        assertThat(result).hasSize(5);
        assertThat(JSON.writeValueAsString(result.get(3))).contains("cache_control");
        for (int i = 0; i < 5; i++) {
            if (i != 3) {
                assertThat(JSON.writeValueAsString(result.get(i))).doesNotContain("cache_control");
            }
        }
    }
}
