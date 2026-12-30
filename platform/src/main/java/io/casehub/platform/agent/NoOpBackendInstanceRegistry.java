package io.casehub.platform.agent;

import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Optional;

@DefaultBean
@ApplicationScoped
public class NoOpBackendInstanceRegistry implements BackendInstanceRegistry {

    @Override
    public void register(AgentBackend backend) {}

    @Override
    public Optional<AgentBackend> resolve(String key, String instanceId) {
        return Optional.empty();
    }

    @Override
    public List<AgentBackend> resolveByKey(String key) {
        return List.of();
    }
}
