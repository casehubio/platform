package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CompositionValidatorGuardTest {

    @Test
    void validGuardPasses() {
        var guards = Arrays.asList(null, new Guard(0, "{balance} >= 500"));

        ValidationResult result = CompositionValidator.checkGuardSafety(
                guards, 2, CompositionMode.SEQUENTIAL);
        assertThat(result.valid()).isTrue();
    }

    @Test
    void outOfBoundsGuardFails() {
        var guards = Arrays.asList(null, new Guard(5, "{balance} >= 500"));

        ValidationResult result = CompositionValidator.checkGuardSafety(
                guards, 2, CompositionMode.SEQUENTIAL);
        assertThat(result.valid()).isFalse();
        assertThat(result.failures()).anyMatch(f -> f.contains("out of bounds"));
    }

    @Test
    void guardOnUnorderedFails() {
        var guards = Arrays.asList(null, new Guard(0, "{balance} >= 500"));

        ValidationResult result = CompositionValidator.checkGuardSafety(
                guards, 2, CompositionMode.UNORDERED);
        assertThat(result.valid()).isFalse();
        assertThat(result.failures()).anyMatch(f -> f.contains("SEQUENTIAL"));
    }

    @Test
    void noGuardsPasses() {
        var guards = Arrays.<Guard>asList(null, null);

        ValidationResult result = CompositionValidator.checkGuardSafety(
                guards, 2, CompositionMode.SEQUENTIAL);
        assertThat(result.valid()).isTrue();
    }

    @Test
    void selfReferencingGuardFails() {
        var guards = List.of(new Guard(0, "{balance} >= 500"));

        ValidationResult result = CompositionValidator.checkGuardSafety(
                guards, 1, CompositionMode.SEQUENTIAL);
        assertThat(result.valid()).isFalse();
        assertThat(result.failures()).anyMatch(f -> f.contains("must reference an earlier clause"));
    }
}
