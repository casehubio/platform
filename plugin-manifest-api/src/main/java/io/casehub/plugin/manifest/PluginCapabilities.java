package io.casehub.plugin.manifest;

import java.util.List;

public record PluginCapabilities(List<Capability> provides, List<Capability> requires) {
    public static final PluginCapabilities NONE = new PluginCapabilities(List.of(), List.of());

    public PluginCapabilities {
        if (provides == null) { provides = List.of(); }
        if (requires == null) { requires = List.of(); }
    }
}
