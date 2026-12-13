package io.casehub.platform.api.nlp;

public record BandAdjustmentConfig(int promotionThreshold, int escalationThreshold) {

    public static final BandAdjustmentConfig DEFAULT = new BandAdjustmentConfig(5, 3);

    public BandAdjustmentConfig {
        if (promotionThreshold < 1)
            throw new IllegalArgumentException("promotionThreshold must be >= 1");
        if (escalationThreshold < 1)
            throw new IllegalArgumentException("escalationThreshold must be >= 1");
    }
}
