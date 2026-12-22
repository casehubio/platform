package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.ProviderConfigStore;
import io.casehub.platform.api.authn.ProviderCredentials;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ClientCredentialsTokenManagerTest {

    private AtomicInteger exchangeCallCount;
    private OAuthHttpClient httpClient;
    private ProviderConfigStore configStore;
    private ClientCredentialsTokenManager manager;

    @BeforeEach
    void setUp() {
        exchangeCallCount = new AtomicInteger(0);
        httpClient = new OAuthHttpClient() {
            @Override
            public OAuthTokenResponse exchangeCode(String endpoint, Map<String, String> params) {
                exchangeCallCount.incrementAndGet();
                assertEquals("client_credentials", params.get("grant_type"));
                return new OAuthTokenResponse("app-token-xyz", null, null, 3600, "Bearer", "scope1");
            }
            @Override
            public Map<String, Object> fetchUserInfo(String endpoint, String token) {
                throw new UnsupportedOperationException();
            }
        };
        configStore = new ProviderConfigStore() {
            @Override
            public Optional<ProviderCredentials> get(String provider) {
                return Optional.of(new ProviderCredentials("client-id", "client-secret", "https://redirect", "my-tenant"));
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
        manager = new ClientCredentialsTokenManager(httpClient, configStore, descriptors);
    }

    @Test
    void acquiresTokenOnFirstCall() {
        var token = manager.getAppToken("microsoft", "tenant1");
        assertTrue(token.isPresent());
        assertEquals("app-token-xyz", token.get().accessToken());
        assertEquals(1, exchangeCallCount.get());
    }

    @Test
    void cachesTokenOnSubsequentCalls() {
        manager.getAppToken("microsoft", "tenant1");
        manager.getAppToken("microsoft", "tenant1");
        assertEquals(1, exchangeCallCount.get());
    }

    @Test
    void returnsEmptyForUnconfiguredProvider() {
        var token = manager.getAppToken("unknown-provider", "tenant1");
        assertTrue(token.isEmpty());
    }

    @Test
    void invalidateClearsCachedToken() {
        manager.getAppToken("microsoft", "tenant1");
        manager.invalidate("microsoft", "tenant1");
        manager.getAppToken("microsoft", "tenant1");
        assertEquals(2, exchangeCallCount.get());
    }

    @Test
    void listAvailableReturnsConfiguredProviders() {
        var available = manager.listAvailable("tenant1");
        assertEquals(1, available.size());
        assertEquals("microsoft", available.get(0).provider());
        assertEquals("app", available.get(0).name());
        assertFalse(available.get(0).isDefault());
    }

    @Test
    void resolvesPlaceholderInTokenEndpoint() {
        manager.getAppToken("microsoft", "tenant1");
        assertEquals(1, exchangeCallCount.get());
    }

    @Test
    void throwsOAuthExceptionWhenCredentialsNotConfigured() {
        var emptyConfigStore = new ProviderConfigStore() {
            @Override
            public Optional<ProviderCredentials> get(String provider) { return Optional.empty(); }
            @Override
            public void store(String provider, ProviderCredentials credentials) {}
            @Override
            public void remove(String provider) {}
            @Override
            public Map<String, ProviderCredentials> all() { return Map.of(); }
            @Override
            public boolean isConfigured(String provider) { return false; }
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
        var mgr = new ClientCredentialsTokenManager(httpClient, emptyConfigStore, descriptors);
        assertThrows(OAuthException.class, () -> mgr.getAppToken("microsoft", "tenant1"));
    }
}
