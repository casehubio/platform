package io.casehub.platform.api.nlp;

public record CalibrationState(double autoThreshold, double confirmThreshold) {

    public CalibrationState {
        if (autoThreshold < 0.0 || autoThreshold > 1.0)
            throw new IllegalArgumentException("autoThreshold must be in [0.0, 1.0]");
        if (confirmThreshold < 0.0 || confirmThreshold > 1.0)
            throw new IllegalArgumentException("confirmThreshold must be in [0.0, 1.0]");
        if (autoThreshold < confirmThreshold)
            throw new IllegalArgumentException("autoThreshold must be >= confirmThreshold");
    }

    private static final double DEFAULT_AUTO = 0.95;
    private static final double DEFAULT_CONFIRM = 0.80;

    public static CalibrationState defaults() {
        return new CalibrationState(DEFAULT_AUTO, DEFAULT_CONFIRM);
    }
}
