package io.casehub.plugin.manifest;

public record PluginLifecycle(LifecycleStatus status, PluginIdentity supersededBy) {
    public PluginLifecycle {
        if (status == null) { status = LifecycleStatus.ACTIVE; }
    }
}
