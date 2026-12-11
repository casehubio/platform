package io.casehub.platform.api.credentials;

public sealed interface CredentialResolutionResult {

    record Resolved(ResolvedCredential credential)
            implements CredentialResolutionResult {}

    record NotFound(String provider)
            implements CredentialResolutionResult {}

    record ResolutionFailed(String provider, String reason)
            implements CredentialResolutionResult {}
}
