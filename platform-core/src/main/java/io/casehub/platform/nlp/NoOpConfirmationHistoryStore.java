package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.ConfirmationHistoryStore;
import io.casehub.platform.api.nlp.ConfirmationRecord;

import java.util.List;

public class NoOpConfirmationHistoryStore implements ConfirmationHistoryStore {

    @Override
    public void record(ConfirmationRecord record) {}

    @Override
    public long confirmationCount(String principalId, String intentName, String namespace) {
        return 0;
    }

    @Override
    public long rejectionCount(String principalId, String intentName, String namespace) {
        return 0;
    }

    @Override
    public List<ConfirmationRecord> lastDecisions(String principalId, String intentName, String namespace, int count) {
        return List.of();
    }
}
