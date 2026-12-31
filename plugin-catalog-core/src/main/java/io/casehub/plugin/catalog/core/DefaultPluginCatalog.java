package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class DefaultPluginCatalog implements PluginCatalog {

    private final ConcurrentHashMap<String, PluginManifest> entries = new ConcurrentHashMap<>();
    private final PluginCatalogStore store;

    @Inject
    public DefaultPluginCatalog(PluginCatalogStore store) {
        this.store = store;
    }

    public DefaultPluginCatalog() {
        this(new NoOpPluginCatalogStore());
    }

    @Override
    public void register(PluginManifest manifest) {
        String key = key(manifest.identity());
        entries.put(key, manifest);
        store.save(manifest);
    }

    @Override
    public void registerAll(Collection<PluginManifest> manifests) {
        manifests.forEach(this::register);
    }

    @Override
    public Optional<PluginManifest> resolve(String name, String version) {
        return Optional.ofNullable(entries.get(name + ":" + version));
    }

    @Override
    public List<PluginManifest> providing(String namespace, String name) {
        return entries.values().stream()
            .filter(m -> m.capabilities().provides().stream()
                .anyMatch(c -> c.namespace().equals(namespace) && c.name().equals(name)))
            .toList();
    }

    @Override
    public List<PluginManifest> all() {
        return List.copyOf(entries.values());
    }

    @Override
    public List<PluginManifest> dependencyOrder() {
        return DependencyResolver.resolve(entries.values());
    }

    @Override
    public List<Conflict> conflicts() {
        return ConflictDetector.detect(entries.values());
    }

    private static String key(PluginIdentity id) {
        return id.name() + ":" + id.version();
    }
}
