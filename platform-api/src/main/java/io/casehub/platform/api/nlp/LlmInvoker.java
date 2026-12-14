package io.casehub.platform.api.nlp;

import java.time.Duration;

@FunctionalInterface
public interface LlmInvoker {
    String invoke(String systemPrompt, String userPrompt, Duration timeout);
}
