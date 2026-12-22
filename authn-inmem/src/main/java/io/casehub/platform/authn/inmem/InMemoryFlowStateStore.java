package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.FlowRecord;
import io.casehub.platform.api.authn.FlowStateStore;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryFlowStateStore implements FlowStateStore {

    private final ConcurrentHashMap<String, FlowRecord> flows = new ConcurrentHashMap<>();

    @Override
    public void store(FlowRecord record) {
        flows.put(record.flowId(), record);
    }

    @Override
    public Optional<FlowRecord> load(String flowId) {
        return Optional.ofNullable(flows.get(flowId));
    }

    @Override
    public void complete(String flowId) {
        flows.remove(flowId);
    }

    @Override
    public int purgeExpired(Instant cutoff) {
        int[] count = {0};
        flows.entrySet().removeIf(e -> {
            if (e.getValue().expiresAt().isBefore(cutoff)) {
                count[0]++;
                return true;
            }
            return false;
        });
        return count[0];
    }

    public int size() {
        return flows.size();
    }
}
