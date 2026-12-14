package io.casehub.platform.authn;

public record ProviderConfigChangedEvent(String provider, ChangeType type) {
    public enum ChangeType { ADDED, UPDATED, REMOVED }
}
