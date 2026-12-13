package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.ConfirmationDecision;
import io.casehub.platform.api.nlp.ConfirmationHistoryStore;
import io.casehub.platform.api.nlp.ConfirmationRecord;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@ApplicationScoped
public class InMemoryConfirmationHistoryStore implements ConfirmationHistoryStore {

    private record Key(String principalId, String intentName, String namespace) {
        Key {
            Objects.requireNonNull(principalId, "principalId");
            Objects.requireNonNull(intentName, "intentName");
            Objects.requireNonNull(namespace, "namespace");
        }
    }

    private final ConcurrentHashMap<Key, CopyOnWriteArrayList<ConfirmationRecord>> history = new ConcurrentHashMap<>();

    @Override
    public void record(ConfirmationRecord record) {
        Objects.requireNonNull(record, "record");
        Key key = new Key(record.principalId(), record.intentName(), record.namespace());
        history.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>()).add(record);
    }

    @Override
    public long confirmationCount(String principalId, String intentName, String namespace) {
        return countByDecision(principalId, intentName, namespace, ConfirmationDecision.CONFIRMED);
    }

    @Override
    public long rejectionCount(String principalId, String intentName, String namespace) {
        return countByDecision(principalId, intentName, namespace, ConfirmationDecision.REJECTED);
    }

    @Override
    public List<ConfirmationRecord> lastDecisions(String principalId, String intentName, String namespace, int count) {
        if (count < 0) {throw new IllegalArgumentException("count must be non-negative");}
        List<ConfirmationRecord> records = history.get(new Key(principalId, intentName, namespace));
        if (records == null || records.isEmpty()) {return List.of();}
        List<ConfirmationRecord> snapshot = List.copyOf(records);
        int                      size     = snapshot.size();
        int                      from     = Math.max(0, size - count);
        return snapshot.subList(from, size);
    }

    private long countByDecision(String principalId, String intentName, String namespace, ConfirmationDecision decision) {
        List<ConfirmationRecord> records = history.get(new Key(principalId, intentName, namespace));
        if (records == null) return 0;
        return records.stream().filter(r -> r.decision() == decision).count();
    }
}
