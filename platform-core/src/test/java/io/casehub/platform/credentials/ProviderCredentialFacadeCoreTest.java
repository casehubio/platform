package io.casehub.platform.credentials;

import io.casehub.platform.api.credentials.CredentialResolver;
import io.casehub.platform.api.credentials.CredentialSource;
import io.casehub.platform.api.credentials.LlmCredentialStore;
import io.casehub.platform.api.credentials.ProviderCredentialFacade;
import io.casehub.platform.api.identity.CurrentPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

class ProviderCredentialFacadeCoreTest {

    private static final String TENANT = "test-tenant";
    private static final String PROVIDER = "openai";

    private StubLlmCredentialStore credentialStore;
    private StubCredentialResolver credentialResolver;
    private ProviderCredentialFacade facade;

    @BeforeEach
    void setUp() {
        credentialStore = new StubLlmCredentialStore();
        credentialResolver = new StubCredentialResolver();
        CurrentPrincipal principal = new StubCurrentPrincipal(TENANT);
        facade = new ProviderCredentialFacadeCore(credentialStore, credentialResolver, principal);
    }

    @Test
    void resolve_returnsFromCredentialStore_whenPresent() {
        credentialStore.store(TENANT, PROVIDER, Map.of("api-key", "sk-123"));

        assertThat(facade.resolve(PROVIDER, "api-key")).contains("sk-123");
    }

    @Test
    void resolve_fallsThrough_toCredentialResolver_whenStoreEmpty() {
        credentialResolver.put(PROVIDER, Map.of("api-key", "config-key"));

        assertThat(facade.resolve(PROVIDER, "api-key")).contains("config-key");
    }

    @Test
    void resolve_returnsEmpty_whenNeitherHasField() {
        assertThat(facade.resolve(PROVIDER, "api-key")).isEmpty();
    }

    @Test
    void resolve_credentialStore_winsOver_credentialResolver() {
        credentialStore.store(TENANT, PROVIDER, Map.of("api-key", "store-key"));
        credentialResolver.put(PROVIDER, Map.of("api-key", "config-key"));

        assertThat(facade.resolve(PROVIDER, "api-key")).contains("store-key");
    }

    @Test
    void resolve_returnsEmpty_forFieldNotInWinningSource() {
        credentialStore.store(TENANT, PROVIDER, Map.of("api-key", "sk-123"));
        credentialResolver.put(PROVIDER, Map.of("user", "admin"));

        assertThat(facade.resolve(PROVIDER, "user")).isEmpty();
    }

    @Test
    void resolveAll_returnsFromCredentialStore_whenPresent() {
        Map<String, String> creds = Map.of("api-key", "sk-123", "user", "admin");
        credentialStore.store(TENANT, PROVIDER, creds);

        assertThat(facade.resolveAll(PROVIDER)).isEqualTo(creds);
    }

    @Test
    void resolveAll_fallsThrough_toCredentialResolver() {
        Map<String, String> creds = Map.of("api-key", "config-key");
        credentialResolver.put(PROVIDER, creds);

        assertThat(facade.resolveAll(PROVIDER)).isEqualTo(creds);
    }

    @Test
    void resolveAll_returnsEmptyMap_whenNothingConfigured() {
        assertThat(facade.resolveAll(PROVIDER)).isEmpty();
    }

    @Test
    void isConfigured_returnsTrue_whenAllFieldsPresent() {
        credentialStore.store(TENANT, PROVIDER, Map.of("api-key", "sk-123", "user", "admin"));

        assertThat(facade.isConfigured(PROVIDER, List.of("api-key", "user"))).isTrue();
    }

    @Test
    void isConfigured_returnsFalse_whenFieldMissing() {
        credentialStore.store(TENANT, PROVIDER, Map.of("api-key", "sk-123"));

        assertThat(facade.isConfigured(PROVIDER, List.of("api-key", "user"))).isFalse();
    }

    @Test
    void isConfigured_returnsFalse_whenNothingConfigured() {
        assertThat(facade.isConfigured(PROVIDER, List.of("api-key"))).isFalse();
    }

    @Test
    void isConfigured_returnsTrue_forEmptyRequiredFields() {
        assertThat(facade.isConfigured(PROVIDER, List.of())).isTrue();
    }

    @Test
    void source_returnsCredentialStore_whenFromStore() {
        credentialStore.store(TENANT, PROVIDER, Map.of("api-key", "sk-123"));

        assertThat(facade.source(PROVIDER, "api-key")).isEqualTo(CredentialSource.CREDENTIAL_STORE);
    }

    @Test
    void source_returnsConfig_whenFromResolver() {
        credentialResolver.put(PROVIDER, Map.of("api-key", "config-key"));

        assertThat(facade.source(PROVIDER, "api-key")).isEqualTo(CredentialSource.CONFIG);
    }

    @Test
    void source_returnsNone_whenNotFound() {
        assertThat(facade.source(PROVIDER, "api-key")).isEqualTo(CredentialSource.NONE);
    }

    @Test
    void resolve_returnsEmpty_forNullProviderId() {
        assertThat(facade.resolve(null, "api-key")).isEmpty();
    }

    @Test
    void resolve_returnsEmpty_forBlankProviderId() {
        assertThat(facade.resolve("  ", "api-key")).isEmpty();
    }

    @Test
    void resolve_returnsEmpty_forNullField() {
        credentialStore.store(TENANT, PROVIDER, Map.of("api-key", "sk-123"));
        assertThat(facade.resolve(PROVIDER, null)).isEmpty();
    }

    // --- Stubs ---

    private static class StubLlmCredentialStore implements LlmCredentialStore {
        private final ConcurrentHashMap<String, Map<String, String>> store = new ConcurrentHashMap<>();

        @Override
        public void store(String tenancyId, String credentialRef, Map<String, String> credentials) {
            store.put(tenancyId + ":" + credentialRef, credentials);
        }

        @Override
        public Map<String, String> resolve(String tenancyId, String credentialRef) {
            return store.getOrDefault(tenancyId + ":" + credentialRef, Map.of());
        }

        @Override
        public void delete(String tenancyId, String credentialRef) {
            store.remove(tenancyId + ":" + credentialRef);
        }

        @Override
        public List<String> listRefs(String tenancyId) {
            return List.of();
        }
    }

    private static class StubCredentialResolver implements CredentialResolver {
        private final ConcurrentHashMap<String, Map<String, String>> store = new ConcurrentHashMap<>();

        void put(String ref, Map<String, String> creds) {
            store.put(ref, creds);
        }

        @Override
        public Map<String, String> resolve(String credentialRef) {
            return store.getOrDefault(credentialRef, Map.of());
        }
    }

    private record StubCurrentPrincipal(String tenancyId) implements CurrentPrincipal {
        @Override public String actorId() { return "system"; }
        @Override public java.util.Set<String> groups() { return java.util.Set.of(); }
        @Override public boolean isCrossTenantAdmin() { return false; }
    }
}
