package io.casehub.plugin.manifest;

public record PluginManifest(
    PluginIdentity identity,
    PluginCapabilities capabilities,
    PluginDiscoverability discoverability,
    PluginContent content,
    PluginLifecycle lifecycle
) {
    public PluginManifest {
        if (identity == null) { throw new IllegalArgumentException("identity must not be null"); }
        if (capabilities == null) { capabilities = PluginCapabilities.NONE; }
        if (lifecycle == null) { lifecycle = new PluginLifecycle(LifecycleStatus.ACTIVE, null); }
    }
}
