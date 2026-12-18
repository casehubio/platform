package io.casehub.platform.api.credentials;

public record CredentialAvailability(String provider, String credentialType,
                                     String name, boolean isDefault) {

    public CredentialAvailability(String provider, String credentialType) {
        this(provider, credentialType, "default", true);
    }
}
