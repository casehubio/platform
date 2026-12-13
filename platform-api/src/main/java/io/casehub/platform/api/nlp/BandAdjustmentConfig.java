package io.casehub.platform.api.nlp;

public record BandAdjustmentConfig(int promotionThreshold, int escalationThreshold, int inactivityDays) {

    public static final BandAdjustmentConfig DEFAULT = new BandAdjustmentConfig(5, 3, 30);

    public BandAdjustmentConfig(int promotionThreshold, int escalationThreshold) {
        this(promotionThreshold, escalationThreshold, 30);
    }

    public BandAdjustmentConfig {
        if (promotionThreshold < 1) {throw new IllegalArgumentException("promotionThreshold must be >= 1");}
        if (escalationThreshold < 1) {throw new IllegalArgumentException("escalationThreshold must be >= 1");}
        if (inactivityDays < 0) {throw new IllegalArgumentException("inactivityDays must be >= 0");}
    }
}
