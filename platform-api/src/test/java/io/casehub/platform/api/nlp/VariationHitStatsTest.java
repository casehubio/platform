package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VariationHitStatsTest {

    @Test
    void recordFieldsAreAccessible() {
        var now   = Instant.now();
        var stats = new VariationHitStats("running", "run", 5, now, now.minusSeconds(3600), "CONFIRMED");
        assertThat(stats.surfaceForm()).isEqualTo("running");
        assertThat(stats.canonical()).isEqualTo("run");
        assertThat(stats.hitCount()).isEqualTo(5);
        assertThat(stats.lastHitAt()).isEqualTo(now);
        assertThat(stats.registeredAt()).isEqualTo(now.minusSeconds(3600));
        assertThat(stats.source()).isEqualTo("CONFIRMED");
    }

    @Test
    void nullLastHitAtIsAllowed() {
        var stats = new VariationHitStats("running", "run", 0, null, Instant.now(), "UNKNOWN");
        assertThat(stats.lastHitAt()).isNull();
    }

    @Test
    void nullSourceIsAllowed() {
        var stats = new VariationHitStats("running", "run", 0, null, Instant.now(), null);
        assertThat(stats.source()).isNull();
    }

    @Test
    void nullSurfaceFormThrows() {
        assertThatThrownBy(() -> new VariationHitStats(null, "run", 0, null, Instant.now(), "UNKNOWN"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void nullCanonicalThrows() {
        assertThatThrownBy(() -> new VariationHitStats("running", null, 0, null, Instant.now(), "UNKNOWN"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void nullRegisteredAtThrows() {
        assertThatThrownBy(() -> new VariationHitStats("running", "run", 0, null, null, "UNKNOWN"))
                .isInstanceOf(NullPointerException.class);
    }
}
