package io.casehub.platform.api.nlp;

import io.casehub.platform.api.nlp.ConfidenceScore.ConfidenceBand;

public interface CalibrationStore {

    void recordOutcome(String namespace, ConfidenceBand band, boolean correct);

    CalibrationState current(String namespace);

    default void recordOutcome(String namespace, String principalId,
                               ConfidenceBand band, boolean correct) {
        recordOutcome(namespace, band, correct);
    }

    default CalibrationState current(String namespace, String principalId) {
        return current(namespace);
    }


}
