package io.casehub.plugin.manifest;

public record Capability(String namespace, String name, String constraint) {
    public Capability {
        if (namespace == null || namespace.isBlank()) {
            throw new IllegalArgumentException("Capability namespace must not be null or blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Capability name must not be null or blank");
        }
    }
}
