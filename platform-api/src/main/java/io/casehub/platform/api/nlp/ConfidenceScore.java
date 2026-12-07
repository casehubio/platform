package io.casehub.platform.api.nlp;

import java.util.Objects;

/**
 * A normalised confidence score with a 3-tier execution band.
 *
 * <p>The band classifies the score into an action tier:
 * <ul>
 *   <li>{@link ConfidenceBand#AUTO_EXECUTE} — high confidence, proceed without review
 *   <li>{@link ConfidenceBand#CONFIRM} — moderate confidence, present for confirmation
 *   <li>{@link ConfidenceBand#ESCALATE} — low confidence, escalate to a higher-capability model
 * </ul>
 *
 * <p>Default thresholds: 0.95+ auto-execute, 0.80+ confirm, below 0.80 escalate.
 *
 * @param score value in [0.0, 1.0] where 1.0 is highest confidence
 * @param band  the execution tier for this score
 */
public record ConfidenceScore(double score, ConfidenceBand band) {

    public enum ConfidenceBand { AUTO_EXECUTE, CONFIRM, ESCALATE }

    private static final double DEFAULT_AUTO_THRESHOLD = 0.95;
    private static final double DEFAULT_CONFIRM_THRESHOLD = 0.80;

    public ConfidenceScore {
        if (score < 0.0 || score > 1.0)
            throw new IllegalArgumentException("score must be in [0.0, 1.0]");
        Objects.requireNonNull(band);
    }

    public static ConfidenceScore of(double score) {
        return of(score, DEFAULT_AUTO_THRESHOLD, DEFAULT_CONFIRM_THRESHOLD);
    }

    public static ConfidenceScore of(double score, double autoThreshold, double confirmThreshold) {
        if (autoThreshold < 0.0 || autoThreshold > 1.0)
            throw new IllegalArgumentException("autoThreshold must be in [0.0, 1.0]");
        if (confirmThreshold < 0.0 || confirmThreshold > 1.0)
            throw new IllegalArgumentException("confirmThreshold must be in [0.0, 1.0]");
        if (autoThreshold < confirmThreshold)
            throw new IllegalArgumentException("autoThreshold must be >= confirmThreshold");

        ConfidenceBand band;
        if (score >= autoThreshold) {
            band = ConfidenceBand.AUTO_EXECUTE;
        } else if (score >= confirmThreshold) {
            band = ConfidenceBand.CONFIRM;
        } else {
            band = ConfidenceBand.ESCALATE;
        }
        return new ConfidenceScore(score, band);
    }
}
