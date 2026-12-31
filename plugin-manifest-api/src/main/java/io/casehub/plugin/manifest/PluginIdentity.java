package io.casehub.plugin.manifest;

public record PluginIdentity(String name, String version, PluginCoordinates coordinates) {
    public PluginIdentity {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Plugin name must not be null or blank");
        }
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("Plugin version must not be null or blank");
        }
    }
}
