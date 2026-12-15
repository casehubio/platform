package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class PolitenessPenaltyPolicyTest {

    @Test
    void defaults_has_expected_multipliers() {
        var policy = PolitenessPenaltyPolicy.defaults();
        assertThat(policy.multiplierFor(PolitenesDegree.DIRECT)).isEqualTo(1.0);
        assertThat(policy.multiplierFor(PolitenesDegree.POLITE)).isEqualTo(0.97);
        assertThat(policy.multiplierFor(PolitenesDegree.DEFERENTIAL)).isEqualTo(0.88);
        assertThat(policy.multiplierFor(PolitenesDegree.EXCESSIVE)).isEqualTo(0.75);
    }

    @Test
    void custom_policy_applies_overrides() {
        var policy = new PolitenessPenaltyPolicy(1.0, 0.90, 0.80, 0.60);
        assertThat(policy.multiplierFor(PolitenesDegree.POLITE)).isEqualTo(0.90);
        assertThat(policy.multiplierFor(PolitenesDegree.DEFERENTIAL)).isEqualTo(0.80);
        assertThat(policy.multiplierFor(PolitenesDegree.EXCESSIVE)).isEqualTo(0.60);
    }

    @Test
    void rejects_multiplier_above_one() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PolitenessPenaltyPolicy(1.1, 0.97, 0.88, 0.75))
                .withMessageContaining("direct");
    }

    @Test
    void rejects_negative_multiplier() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PolitenessPenaltyPolicy(1.0, -0.1, 0.88, 0.75))
                .withMessageContaining("polite");
    }
}
