package io.casehub.platform.api.nlp;

import java.time.Instant;
import java.util.Objects;

public record ConfirmationRecord(
        String principalId,
        String intentName,
        String namespace,
        ConfirmationDecision decision,
        Instant timestamp) {

    public ConfirmationRecord {
        Objects.requireNonNull(principalId, "principalId");
        Objects.requireNonNull(intentName, "intentName");
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(timestamp, "timestamp");
    }
}
