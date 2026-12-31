package io.casehub.platform.nlp.intent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ClauseGuardDetectorTest {

    private ClauseGuardDetector detector;

    @BeforeEach
    void setUp() {
        detector = new ClauseGuardDetector(List.of(new EnglishGuardVocabulary()));
    }

    @Test
    void detectsIfPatternAndStripsPrefix() {
        var result = detector.detect("transfer $500 if balance >= 500", "en");
        assertThat(result).isPresent();
        assertThat(result.get().strippedText()).isEqualTo("transfer $500");
        assertThat(result.get().conditionText()).isEqualTo("balance >= 500");
    }

    @Test
    void detectsOnlyWhenPattern() {
        var result = detector.detect("transfer $500 only when balance >= 500", "en");
        assertThat(result).isPresent();
        assertThat(result.get().strippedText()).isEqualTo("transfer $500");
        assertThat(result.get().conditionText()).isEqualTo("balance >= 500");
    }

    @Test
    void detectsProvidedThatPattern() {
        var result = detector.detect("transfer $500 provided that balance >= 500", "en");
        assertThat(result).isPresent();
        assertThat(result.get().strippedText()).isEqualTo("transfer $500");
        assertThat(result.get().conditionText()).isEqualTo("balance >= 500");
    }

    @Test
    void noGuardPatternReturnsEmpty() {
        var result = detector.detect("check my balance", "en");
        assertThat(result).isEmpty();
    }

    @Test
    void guardAtStartOfClauseReturnsEmpty() {
        var result = detector.detect("if balance >= 500", "en");
        assertThat(result).isEmpty();
    }

    @Test
    void noVocabulariesReturnsEmpty() {
        var empty = new ClauseGuardDetector(List.of());
        var result = empty.detect("transfer $500 if balance >= 500", "en");
        assertThat(result).isEmpty();
    }

    @Test
    void unknownLanguageReturnsEmpty() {
        var result = detector.detect("transfer $500 if balance >= 500", "fr");
        assertThat(result).isEmpty();
    }

    @Test
    void implicitConditionWithoutOperatorReturnsEmpty() {
        var result = detector.detect("transfer $500 if balance sufficient", "en");
        assertThat(result).isEmpty();
    }

    @Test
    void explicitComparisonOperatorPreserved() {
        var result = detector.detect("send email if count > 0", "en");
        assertThat(result).isPresent();
        assertThat(result.get().conditionText()).isEqualTo("count > 0");
    }
}
