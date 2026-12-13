package io.casehub.platform.api.nlp;

import io.casehub.platform.api.nlp.ConfidenceScore.ConfidenceBand;

@FunctionalInterface
public interface BandAdjuster {

    ConfidenceBand adjust(ConfidenceBand baseBand, String principalId,
                          String intentName, String namespace);

    static BandAdjuster identity() {
        return (band, principalId, intentName, namespace) -> band;
    }
}
