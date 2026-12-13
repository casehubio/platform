package io.casehub.platform.api.nlp;

import java.util.List;

public interface ConfirmationHistoryStore {

    void record(ConfirmationRecord record);

    long confirmationCount(String principalId, String intentName, String namespace);

    long rejectionCount(String principalId, String intentName, String namespace);

    List<ConfirmationRecord> lastDecisions(String principalId, String intentName, String namespace, int count);
}
