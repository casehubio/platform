package io.casehub.platform.api.authn;

public record ProviderCredentials(String clientId, String clientSecret, String redirectUri, String tenantId) {
    public ProviderCredentials(String clientId, String clientSecret, String redirectUri) {
        this(clientId, clientSecret, redirectUri, null);
    }
}
