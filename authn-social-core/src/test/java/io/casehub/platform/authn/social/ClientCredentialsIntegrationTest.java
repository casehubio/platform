package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.ProviderConfigStore;
import io.casehub.platform.api.authn.ProviderCredentials;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ClientCredentialsIntegrationTest {

    @Test
    void endToEndAppTokenAcquisitionWithTenantPlaceholder() {
        var configStore = new ProviderConfigStore() {
            @Override
            public Optional<ProviderCredentials> get(String provider) { return Optional.empty(); }
            @Override
            public Optional<ProviderCredentials> get(String provider, String tenancyId) {
                if ("microsoft".equals(provider) && "tenant1".equals(tenancyId)) {
                    return Optional.of(new ProviderCredentials("cid", "secret", "https://r", "azure-tenant-id"));
                }
                return Optional.empty();
            }
            @Override
            public void store(String provider, ProviderCredentials credentials) {}
            @Override
            public void remove(String provider) {}
            @Override
            public Map<String, ProviderCredentials> all() { return Map.of(); }
            @Override
            public boolean isConfigured(String provider) { return true; }
        };

        var httpClient = new OAuthHttpClient() {
            @Override
            public OAuthTokenResponse exchangeCode(String endpoint, Map<String, String> params) {
                assertTrue(endpoint.contains("azure-tenant-id"),
                    "Token endpoint should contain resolved tenantId, got: " + endpoint);
                assertEquals("client_credentials", params.get("grant_type"));
                assertEquals("cid", params.get("client_id"));
                assertEquals("secret", params.get("client_secret"));
                return new OAuthTokenResponse("integration-token", null, null, 3600, "Bearer", null);
            }
            @Override
            public Map<String, Object> fetchUserInfo(String e, String t) {
                throw new UnsupportedOperationException();
            }
        };

        var descriptors = List.of(new OAuthProviderDefinitionLoader.ProviderDescriptor(
            "microsoft", "Microsoft", null, null, null, null, null, null, null, null, null, null,
            "general", null,
            Set.of("authorization_code", "client_credentials"),
            new ClientCredentialsDescriptor(
                "https://login.microsoftonline.com/${tenantId}/oauth2/v2.0/token",
                Set.of("https://graph.microsoft.com/.default")
            ),
            null, null
        ));

        var tokenManager = new ClientCredentialsTokenManager(httpClient, configStore, descriptors);

        var token = tokenManager.getAppToken("microsoft", "tenant1");
        assertTrue(token.isPresent());
        assertEquals("integration-token", token.get().accessToken());

        var available = tokenManager.listAvailable("tenant1");
        assertEquals(1, available.size());
        assertEquals("microsoft", available.get(0).provider());
        assertEquals("app", available.get(0).name());
        assertEquals("client_credentials", available.get(0).credentialType());

        tokenManager.invalidate("microsoft", "tenant1");
        var secondToken = tokenManager.getAppToken("microsoft", "tenant1");
        assertTrue(secondToken.isPresent());
        assertEquals("integration-token", secondToken.get().accessToken());
    }

    @Test
    void backwardCompatibilityProviderWithoutClientCredentials() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
            Thread.currentThread().getContextClassLoader());

        var github = descriptors.stream()
            .filter(d -> "github".equals(d.method()))
            .findFirst()
            .orElseThrow();

        assertNull(github.clientCredentials());

        var microsoft = descriptors.stream()
            .filter(d -> "microsoft".equals(d.method()))
            .findFirst()
            .orElseThrow();

        assertNotNull(microsoft.clientCredentials());
        assertTrue(microsoft.grantTypes().contains("client_credentials"));
    }
}
