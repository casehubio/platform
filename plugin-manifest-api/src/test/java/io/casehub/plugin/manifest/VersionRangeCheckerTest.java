package io.casehub.plugin.manifest;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class VersionRangeCheckerTest {

    @Test
    void nullRange_throwsNPE() {
        assertThatThrownBy(() -> VersionRangeChecker.contains(null, "1.0"))
            .isInstanceOf(NullPointerException.class);
    }

    @Test
    void blankRange_throwsIAE() {
        assertThatThrownBy(() -> VersionRangeChecker.contains("", "1.0"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void exactRange_satisfiedByMatchingVersion() {
        assertThat(VersionRangeChecker.contains("[1.0]", "1.0")).isTrue();
    }

    @Test
    void exactRange_notSatisfiedByDifferentVersion() {
        assertThat(VersionRangeChecker.contains("[1.0]", "2.0")).isFalse();
    }

    @Test
    void closedOpenRange_includesLowerBound() {
        assertThat(VersionRangeChecker.contains("[1.0,2.0)", "1.0")).isTrue();
    }

    @Test
    void closedOpenRange_excludesUpperBound() {
        assertThat(VersionRangeChecker.contains("[1.0,2.0)", "2.0")).isFalse();
    }

    @Test
    void closedOpenRange_includesMiddleVersion() {
        assertThat(VersionRangeChecker.contains("[1.0,2.0)", "1.5")).isTrue();
    }

    @Test
    void openEndedRange_includesLowerBound() {
        assertThat(VersionRangeChecker.contains("[1.0,)", "1.0")).isTrue();
    }

    @Test
    void openEndedRange_includesHighVersion() {
        assertThat(VersionRangeChecker.contains("[1.0,)", "999.0")).isTrue();
    }

    @Test
    void snapshotVersion_strippedForComparison() {
        assertThat(VersionRangeChecker.contains("[1.0,2.0)", "1.0-SNAPSHOT")).isTrue();
    }

    @Test
    void malformedRange_throwsIAE() {
        assertThatThrownBy(() -> VersionRangeChecker.contains("not-a-range", "1.0"))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
