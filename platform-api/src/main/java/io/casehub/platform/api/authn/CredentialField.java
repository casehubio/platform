package io.casehub.platform.api.authn;

public record CredentialField(
        String name,
        String label,
        String type,
        boolean required) {
}
