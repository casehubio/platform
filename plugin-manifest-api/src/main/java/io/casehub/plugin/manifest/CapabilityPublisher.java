package io.casehub.plugin.manifest;

import java.util.List;

public interface CapabilityPublisher {
    List<PluginManifest> discover();
}
