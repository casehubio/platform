package io.casehub.platform.api.nlp;

import io.casehub.platform.api.nlp.ConfidenceScore.ConfidenceBand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class ConfidenceScoreTest {

    @Test
    void recordFields() {
        var score = new ConfidenceScore(0.9, ConfidenceBand.CONFIRM);
        assertEquals(0.9, score.score());
        assertEquals(ConfidenceBand.CONFIRM, score.band());
    }

    @Test
    void scoreBelowZeroRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfidenceScore(-0.01, ConfidenceBand.ESCALATE));
    }

    @Test
    void scoreAboveOneRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfidenceScore(1.01, ConfidenceBand.AUTO_EXECUTE));
    }

    @Test
    void boundaryZeroAccepted() {
        var score = new ConfidenceScore(0.0, ConfidenceBand.ESCALATE);
        assertEquals(0.0, score.score());
    }

    @Test
    void boundaryOneAccepted() {
        var score = new ConfidenceScore(1.0, ConfidenceBand.AUTO_EXECUTE);
        assertEquals(1.0, score.score());
    }

    @Test
    void nullBandRejected() {
        assertThrows(NullPointerException.class, () -> new ConfidenceScore(0.5, null));
    }

    @ParameterizedTest
    @CsvSource({
            "1.0,  AUTO_EXECUTE",
            "0.95, AUTO_EXECUTE",
            "0.94, CONFIRM",
            "0.80, CONFIRM",
            "0.79, ESCALATE",
            "0.0,  ESCALATE"
    })
    void defaultThresholds(double score, ConfidenceBand expected) {
        assertEquals(expected, ConfidenceScore.of(score).band());
    }

    @Test
    void defaultFactoryPreservesScore() {
        var cs = ConfidenceScore.of(0.87);
        assertEquals(0.87, cs.score());
    }

    @ParameterizedTest
    @CsvSource({
            "1.0,  0.90, 0.70, AUTO_EXECUTE",
            "0.90, 0.90, 0.70, AUTO_EXECUTE",
            "0.89, 0.90, 0.70, CONFIRM",
            "0.70, 0.90, 0.70, CONFIRM",
            "0.69, 0.90, 0.70, ESCALATE",
            "0.0,  0.90, 0.70, ESCALATE"
    })
    void configurableThresholds(double score, double autoThreshold,
                                 double confirmThreshold, ConfidenceBand expected) {
        assertEquals(expected, ConfidenceScore.of(score, autoThreshold, confirmThreshold).band());
    }

    @Test
    void autoThresholdBelowConfirmRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ConfidenceScore.of(0.5, 0.70, 0.80));
    }

    @Test
    void thresholdsBelowZeroRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ConfidenceScore.of(0.5, -0.1, 0.5));
    }

    @Test
    void thresholdsAboveOneRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ConfidenceScore.of(0.5, 1.1, 0.5));
    }

    @Test
    void equalThresholdsAllowed() {
        var cs = ConfidenceScore.of(0.5, 0.5, 0.5);
        assertEquals(ConfidenceBand.AUTO_EXECUTE, cs.band());
    }
}
