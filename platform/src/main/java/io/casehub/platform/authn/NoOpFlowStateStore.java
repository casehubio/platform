package io.casehub.platform.authn;

import io.casehub.platform.api.authn.FlowRecord;
import io.casehub.platform.api.authn.FlowStateStore;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Instant;
import java.util.Optional;

@DefaultBean
@ApplicationScoped
public class NoOpFlowStateStore implements FlowStateStore {

    @Override
    public void store(FlowRecord record) {}

    @Override
    public Optional<FlowRecord> load(String flowId) {
        return Optional.empty();
    }

    @Override
    public void complete(String flowId) {}

    @Override
    public int purgeExpired(Instant cutoff) {
        return 0;
    }
}
