package io.casehub.plugin.manifest;

import java.util.Map;

public record PluginManifest(
    PluginIdentity identity,
    PluginCapabilities capabilities,
    PluginDiscoverability discoverability,
    PluginContent content,
    PluginLifecycle lifecycle,
    Map<String, Map<String, Object>> extensions
) {
    public PluginManifest {
        if (identity == null) { throw new IllegalArgumentException("identity must not be null"); }
        if (capabilities == null) { capabilities = PluginCapabilities.NONE; }
        if (lifecycle == null) { lifecycle = new PluginLifecycle(LifecycleStatus.ACTIVE, null); }
        if (extensions == null) { extensions = Map.of(); }
    }

    public PluginManifest(PluginIdentity identity, PluginCapabilities capabilities,
                          PluginDiscoverability discoverability, PluginContent content,
                          PluginLifecycle lifecycle) {
        this(identity, capabilities, discoverability, content, lifecycle, Map.of());
    }
}
