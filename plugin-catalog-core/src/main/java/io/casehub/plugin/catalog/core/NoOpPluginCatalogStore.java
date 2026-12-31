package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
@DefaultBean
public class NoOpPluginCatalogStore implements PluginCatalogStore {
    @Override public void save(PluginManifest manifest) {}
    @Override public void saveAll(Collection<PluginManifest> manifests) {}
    @Override public Optional<PluginManifest> load(String name, String version) { return Optional.empty(); }
    @Override public List<PluginManifest> loadAll() { return List.of(); }
    @Override public void remove(PluginIdentity identity) {}
}
