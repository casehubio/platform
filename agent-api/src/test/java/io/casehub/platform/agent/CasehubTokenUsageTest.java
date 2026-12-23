package io.casehub.platform.agent;

import dev.langchain4j.model.output.TokenUsage;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CasehubTokenUsageTest {

    @Test
    void extendsTokenUsageWithThinkingAndDuration() {
        var usage = new CasehubTokenUsage(100, 50, 20, 500L);
        assertThat(usage.inputTokenCount()).isEqualTo(100);
        assertThat(usage.outputTokenCount()).isEqualTo(50);
        assertThat(usage.thinkingTokens()).isEqualTo(20);
        assertThat(usage.apiDurationMs()).isEqualTo(500L);
        assertThat(usage).isInstanceOf(TokenUsage.class);
    }

    @Test
    void fromBaseTokenUsageWithEnrichment() {
        var base = new TokenUsage(100, 50);
        var enriched = CasehubTokenUsage.from(base, 20, 500L);
        assertThat(enriched.inputTokenCount()).isEqualTo(100);
        assertThat(enriched.outputTokenCount()).isEqualTo(50);
        assertThat(enriched.thinkingTokens()).isEqualTo(20);
        assertThat(enriched.apiDurationMs()).isEqualTo(500L);
    }

    @Test
    void totalTokenCountIsComputedFromInputAndOutput() {
        var usage = new CasehubTokenUsage(100, 50, 20, 500L);
        assertThat(usage.totalTokenCount()).isEqualTo(150);
    }

    @Test
    void addPreservesSubclassFields() {
        var first = new CasehubTokenUsage(100, 50, 10, 300L);
        var second = new CasehubTokenUsage(200, 100, 20, 400L);
        var sum = first.add(second);
        assertThat(sum).isInstanceOf(CasehubTokenUsage.class);
        var result = (CasehubTokenUsage) sum;
        assertThat(result.inputTokenCount()).isEqualTo(300);
        assertThat(result.outputTokenCount()).isEqualTo(150);
        assertThat(result.thinkingTokens()).isEqualTo(30);
        assertThat(result.apiDurationMs()).isEqualTo(700L);
    }

    @Test
    void addWithBaseTokenUsagePreservesSubclass() {
        var casehub = new CasehubTokenUsage(100, 50, 10, 300L);
        var base = new TokenUsage(200, 100);
        var sum = base.add(casehub);
        assertThat(sum).isInstanceOf(CasehubTokenUsage.class);
        var result = (CasehubTokenUsage) sum;
        assertThat(result.inputTokenCount()).isEqualTo(300);
        assertThat(result.thinkingTokens()).isEqualTo(10);
    }

    @Test
    void nullFieldsHandledGracefully() {
        var usage = new CasehubTokenUsage(null, null, null, null);
        assertThat(usage.inputTokenCount()).isNull();
        assertThat(usage.thinkingTokens()).isNull();
        assertThat(usage.apiDurationMs()).isNull();
    }
}
