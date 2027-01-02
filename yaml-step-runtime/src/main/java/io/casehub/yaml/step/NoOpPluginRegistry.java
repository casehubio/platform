package io.casehub.yaml.step;

import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.PluginRegistry;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Optional;
import java.util.Set;

@DefaultBean
@ApplicationScoped
public class NoOpPluginRegistry implements PluginRegistry {

    @Override
    public void register(Definition definition) {}

    @Override
    public Optional<Definition> unregister(String actionName) {
        return Optional.empty();
    }

    @Override
    public Optional<Definition> resolve(String actionName) {
        return Optional.empty();
    }

    @Override
    public Set<String> availableActions() {
        return Set.of();
    }
}
