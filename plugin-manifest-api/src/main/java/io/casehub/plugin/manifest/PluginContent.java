package io.casehub.plugin.manifest;

public record PluginContent(ContentMode mode, String format, String location) {
    public PluginContent {
        if (mode == null) { throw new IllegalArgumentException("Content mode must not be null"); }
        if (format == null || format.isBlank()) {
            throw new IllegalArgumentException("Content format must not be null or blank");
        }
    }
}
