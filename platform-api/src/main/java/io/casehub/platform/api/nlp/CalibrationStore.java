package io.casehub.platform.api.nlp;

import io.casehub.platform.api.nlp.ConfidenceScore.ConfidenceBand;

public interface CalibrationStore {

    void recordOutcome(String namespace, ConfidenceBand band, boolean correct);

    CalibrationState current(String namespace);
}
