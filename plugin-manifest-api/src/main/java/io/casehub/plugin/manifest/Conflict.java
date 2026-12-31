package io.casehub.plugin.manifest;

public record Conflict(
    PluginIdentity provider1,
    PluginIdentity provider2,
    Capability contested,
    ConflictKind kind
) {}
