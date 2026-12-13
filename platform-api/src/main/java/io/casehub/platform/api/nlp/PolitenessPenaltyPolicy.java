package io.casehub.platform.api.nlp;

/**
 * Per-degree score multipliers applied to raw match scores when politeness
 * hedging is detected. DIRECT input is never penalised (multiplier 1.0).
 *
 * <p>Use {@link #defaults()} for conservative defaults, or construct directly
 * to override any tier.
 */
public record PolitenessPenaltyPolicy(
        double direct,
        double polite,
        double deferential,
        double excessive
) {
    public PolitenessPenaltyPolicy {
        validate(direct, "direct");
        validate(polite, "polite");
        validate(deferential, "deferential");
        validate(excessive, "excessive");
    }

    /** Conservative defaults: DIRECT=1.0, POLITE=0.97, DEFERENTIAL=0.88, EXCESSIVE=0.75. */
    public static PolitenessPenaltyPolicy defaults() {
        return new PolitenessPenaltyPolicy(1.0, 0.97, 0.88, 0.75);
    }

    public double multiplierFor(PolitenesDegree degree) {
        return switch (degree) {
            case DIRECT      -> direct;
            case POLITE      -> polite;
            case DEFERENTIAL -> deferential;
            case EXCESSIVE   -> excessive;
        };
    }

    private static void validate(double v, String name) {
        if (v < 0.0 || v > 1.0)
            throw new IllegalArgumentException(name + " multiplier must be in [0.0, 1.0], got " + v);
    }
}
