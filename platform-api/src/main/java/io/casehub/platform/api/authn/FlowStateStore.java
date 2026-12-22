package io.casehub.platform.api.authn;

import java.time.Instant;
import java.util.Optional;

public interface FlowStateStore {
    void store(FlowRecord record);
    Optional<FlowRecord> load(String flowId);
    void complete(String flowId);
    int purgeExpired(Instant cutoff);
}
