package io.casehub.platform.api.authn;

public record ProviderCredentials(String clientId, String clientSecret, String redirectUri) {}
