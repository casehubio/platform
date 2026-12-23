package io.casehub.platform.agent;

import dev.langchain4j.model.output.TokenUsage;

public class CasehubTokenUsage extends TokenUsage {

    private final Integer thinkingTokens;
    private final Long apiDurationMs;

    public CasehubTokenUsage(Integer inputTokenCount, Integer outputTokenCount,
                             Integer thinkingTokens, Long apiDurationMs) {
        super(inputTokenCount, outputTokenCount);
        this.thinkingTokens = thinkingTokens;
        this.apiDurationMs = apiDurationMs;
    }

    public static CasehubTokenUsage from(TokenUsage base, Integer thinkingTokens, Long apiDurationMs) {
        return new CasehubTokenUsage(
                base.inputTokenCount(), base.outputTokenCount(),
                thinkingTokens, apiDurationMs);
    }

    public Integer thinkingTokens() {
        return thinkingTokens;
    }

    public Long apiDurationMs() {
        return apiDurationMs;
    }

    @Override
    public TokenUsage add(TokenUsage that) {
        if (that == null) {
            return this;
        }
        if (that instanceof CasehubTokenUsage other) {
            return new CasehubTokenUsage(
                    sum(this.inputTokenCount(), other.inputTokenCount()),
                    sum(this.outputTokenCount(), other.outputTokenCount()),
                    sum(this.thinkingTokens, other.thinkingTokens),
                    sumLong(this.apiDurationMs, other.apiDurationMs));
        }
        return new CasehubTokenUsage(
                sum(this.inputTokenCount(), that.inputTokenCount()),
                sum(this.outputTokenCount(), that.outputTokenCount()),
                this.thinkingTokens, this.apiDurationMs);
    }

    private static Long sumLong(Long first, Long second) {
        if (first == null && second == null) return null;
        return (first != null ? first : 0L) + (second != null ? second : 0L);
    }
}
