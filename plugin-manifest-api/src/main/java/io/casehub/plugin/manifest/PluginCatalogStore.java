package io.casehub.plugin.manifest;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PluginCatalogStore {
    void save(PluginManifest manifest);
    void saveAll(Collection<PluginManifest> manifests);
    Optional<PluginManifest> load(String name, String version);
    List<PluginManifest> loadAll();
    void remove(PluginIdentity identity);
}
