package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CalibrationState;
import io.casehub.platform.api.nlp.ConfidenceScore.ConfidenceBand;
import io.casehub.platform.nlp.InMemoryCalibrationCounterStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdaptiveCalibrationStoreTest {

    private AdaptiveCalibrationStore store;

    @BeforeEach
    void setUp() {
        store = new AdaptiveCalibrationStore(new InMemoryCalibrationCounterStore());
    }

    @Test
    void returnsDefaultsWhenNoDataRecorded() {
        CalibrationState state = store.current("banking");
        assertThat(state).isEqualTo(CalibrationState.defaults());
    }

    @Test
    void thresholdsUnchangedWhenPrecisionIsHigh() {
        for (int i = 0; i < 20; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, true);
        }

        CalibrationState state = store.current("banking");
        assertThat(state.autoThreshold()).isEqualTo(0.95);
        assertThat(state.confirmThreshold()).isEqualTo(0.80);
    }

    @Test
    void autoThresholdRaisesWhenAutoExecutePrecisionDrops() {
        for (int i = 0; i < 60; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, true);
        }
        for (int i = 0; i < 40; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, false);
        }

        CalibrationState state = store.current("banking");
        assertThat(state.autoThreshold()).isGreaterThan(0.95);
    }

    @Test
    void confirmThresholdRaisesWhenConfirmPrecisionDrops() {
        for (int i = 0; i < 50; i++) {
            store.recordOutcome("banking", ConfidenceBand.CONFIRM, true);
        }
        for (int i = 0; i < 50; i++) {
            store.recordOutcome("banking", ConfidenceBand.CONFIRM, false);
        }

        CalibrationState state = store.current("banking");
        assertThat(state.confirmThreshold()).isGreaterThan(0.80);
    }

    @Test
    void namespacesAreIsolated() {
        for (int i = 0; i < 50; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, false);
        }
        for (int i = 0; i < 50; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, true);
        }

        CalibrationState banking = store.current("banking");
        CalibrationState retail = store.current("retail");

        assertThat(banking.autoThreshold()).isGreaterThan(0.95);
        assertThat(retail).isEqualTo(CalibrationState.defaults());
    }

    @Test
    void thresholdsStayWithinBounds() {
        for (int i = 0; i < 100; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, false);
            store.recordOutcome("banking", ConfidenceBand.CONFIRM, false);
        }

        CalibrationState state = store.current("banking");
        assertThat(state.autoThreshold()).isLessThanOrEqualTo(1.0);
        assertThat(state.confirmThreshold()).isLessThanOrEqualTo(1.0);
        assertThat(state.autoThreshold()).isGreaterThanOrEqualTo(state.confirmThreshold());
    }

    @Test
    void thresholdDoesNotDropBelowDefault() {
        for (int i = 0; i < 100; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, true);
            store.recordOutcome("banking", ConfidenceBand.CONFIRM, true);
        }

        CalibrationState state = store.current("banking");
        assertThat(state.autoThreshold()).isGreaterThanOrEqualTo(0.95);
        assertThat(state.confirmThreshold()).isGreaterThanOrEqualTo(0.80);
    }

    @Test
    void escalateOutcomesDoNotPolluteConfirmCounters() {
        for (int i = 0; i < 50; i++) {
            store.recordOutcome("banking", ConfidenceBand.ESCALATE, false);
        }

        CalibrationState state = store.current("banking");
        assertThat(state).isEqualTo(CalibrationState.defaults());
    }

    @Test
    void insufficientDataReturnsDefaults() {
        for (int i = 0; i < 3; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, true);
        }
        for (int i = 0; i < 2; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, false);
        }

        CalibrationState state = store.current("banking");
        assertThat(state.autoThreshold()).isEqualTo(0.95);
    }

    @Test
    void perPrincipalReturnsNamespaceDefaultWhenNoPrincipalData() {
        for (int i = 0; i < 50; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, false);
        }
        for (int i = 0; i < 50; i++) {
            store.recordOutcome("banking", ConfidenceBand.AUTO_EXECUTE, true);
        }

        CalibrationState nsState        = store.current("banking");
        CalibrationState principalState = store.current("banking", "user-1");

        assertThat(principalState).isEqualTo(nsState);
    }

    @Test
    void perPrincipalThresholdsAdjustIndependently() {
        for (int i = 0; i < 60; i++) {
            store.recordOutcome("banking", "user-1", ConfidenceBand.AUTO_EXECUTE, false);
        }
        for (int i = 0; i < 40; i++) {
            store.recordOutcome("banking", "user-1", ConfidenceBand.AUTO_EXECUTE, true);
        }

        CalibrationState nsState    = store.current("banking");
        CalibrationState user1State = store.current("banking", "user-1");

        assertThat(nsState).isEqualTo(CalibrationState.defaults());
        assertThat(user1State.autoThreshold()).isGreaterThan(0.95);
    }

    @Test
    void perPrincipalRecordOutcomeDoesNotAffectNamespace() {
        for (int i = 0; i < 100; i++) {
            store.recordOutcome("banking", "user-1", ConfidenceBand.AUTO_EXECUTE, false);
        }

        CalibrationState nsState = store.current("banking");
        assertThat(nsState).isEqualTo(CalibrationState.defaults());
    }

    @Test
    void differentPrincipalsAreIsolated() {
        for (int i = 0; i < 100; i++) {
            store.recordOutcome("banking", "user-1", ConfidenceBand.AUTO_EXECUTE, false);
        }
        for (int i = 0; i < 100; i++) {
            store.recordOutcome("banking", "user-2", ConfidenceBand.AUTO_EXECUTE, true);
        }

        CalibrationState user1 = store.current("banking", "user-1");
        CalibrationState user2 = store.current("banking", "user-2");

        assertThat(user1.autoThreshold()).isGreaterThan(0.95);
        assertThat(user2).isEqualTo(CalibrationState.defaults());
    }

    @Test
    void perPrincipalEscalateOutcomesAreIgnored() {
        for (int i = 0; i < 100; i++) {
            store.recordOutcome("banking", "user-1", ConfidenceBand.ESCALATE, false);
        }

        CalibrationState state = store.current("banking", "user-1");
        assertThat(state).isEqualTo(CalibrationState.defaults());
    }


}
