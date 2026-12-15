package io.casehub.platform.authn.quarkus;

import io.casehub.platform.api.authn.ProviderCredentials;
import io.casehub.platform.authn.inmem.InMemoryProviderConfigStore;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AuthnBeansProviderConfigTest {

    @Test
    void seeds_config_into_empty_store() {
        var store = new InMemoryProviderConfigStore();
        Map<String, AuthnConfig.SocialProvider> social = Map.of("google", new StubSocialProvider("g-id", "g-sec", "g-redir"));
        AuthnBeans.seedProviderConfig(social, store);
        assertThat(store.isConfigured("google")).isTrue();
        assertThat(store.get("google").orElseThrow().clientId()).isEqualTo("g-id");
    }

    @Test
    void does_not_overwrite_existing_store_entry() {
        var store = new InMemoryProviderConfigStore();
        store.store("google", new ProviderCredentials("existing-id", "existing-sec", "existing-redir"));
        Map<String, AuthnConfig.SocialProvider> social = Map.of("google", new StubSocialProvider("new-id", "new-sec", "new-redir"));
        AuthnBeans.seedProviderConfig(social, store);
        assertThat(store.get("google").orElseThrow().clientId()).isEqualTo("existing-id");
    }

    @Test
    void seeds_multiple_providers() {
        var store = new InMemoryProviderConfigStore();
        Map<String, AuthnConfig.SocialProvider> social = Map.of(
                "google", new StubSocialProvider("g-id", "g-sec", "g-redir"),
                "slack", new StubSocialProvider("s-id", "s-sec", "s-redir"));
        AuthnBeans.seedProviderConfig(social, store);
        assertThat(store.all()).hasSize(2);
    }

    private record StubSocialProvider(
            String clientId, String clientSecret, String redirectUri
    ) implements AuthnConfig.SocialProvider {
        @Override public Optional<Set<String>> scopes() { return Optional.empty(); }
        @Override public Optional<String> teamId() { return Optional.empty(); }
        @Override public Optional<String> keyId() { return Optional.empty(); }
        @Override public Optional<String> privateKey() { return Optional.empty(); }
        @Override public Optional<String> authorizationEndpoint() { return Optional.empty(); }
        @Override public Optional<String> tokenEndpoint() { return Optional.empty(); }
        @Override public Optional<String> identityEndpoint() { return Optional.empty(); }
        @Override public Optional<String> displayName() { return Optional.empty(); }
        @Override public Optional<Boolean> requireVerifiedEmail() { return Optional.empty(); }
        @Override public Optional<AuthnConfig.IdentityMapping> identity() { return Optional.empty(); }
    }
}
