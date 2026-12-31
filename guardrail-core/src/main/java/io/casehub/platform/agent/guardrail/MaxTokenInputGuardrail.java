package io.casehub.platform.agent.guardrail;

public class MaxTokenInputGuardrail implements InputGuardrail {

    private final int maxTokens;

    public MaxTokenInputGuardrail(int maxTokens) {
        this.maxTokens = maxTokens;
    }

    @Override
    public GuardrailResult validate(GuardrailContext context) {
        int charCount = context.userPrompt().length()
                        + (context.systemPrompt() != null ? context.systemPrompt().length() : 0);
        int estimatedTokens = charCount / 4;
        if (estimatedTokens > maxTokens) {
            return new GuardrailResult.Fail(
                    "Input exceeds maximum token limit: estimated " + estimatedTokens + " > " + maxTokens);
        }
        return new GuardrailResult.Pass();
    }
}
