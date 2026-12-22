package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.ProviderCredentials;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryProviderConfigStoreTest {

    @Test
    void store_and_get() {
        var store = new InMemoryProviderConfigStore();
        var creds = new ProviderCredentials("cid", "csec", "https://redirect");
        store.store("google", creds);
        assertThat(store.get("google")).hasValue(creds);
    }

    @Test
    void all_returns_stored_entries() {
        var store = new InMemoryProviderConfigStore();
        store.store("google", new ProviderCredentials("g-id", "g-sec", "g-redir"));
        store.store("slack", new ProviderCredentials("s-id", "s-sec", "s-redir"));
        assertThat(store.all()).hasSize(2);
    }

    @Test
    void remove_deletes_entry() {
        var store = new InMemoryProviderConfigStore();
        store.store("google", new ProviderCredentials("cid", "csec", "redir"));
        store.remove("google");
        assertThat(store.get("google")).isEmpty();
        assertThat(store.isConfigured("google")).isFalse();
    }

    @Test
    void isConfigured_reflects_store_state() {
        var store = new InMemoryProviderConfigStore();
        assertThat(store.isConfigured("google")).isFalse();
        store.store("google", new ProviderCredentials("cid", "csec", "redir"));
        assertThat(store.isConfigured("google")).isTrue();
    }

    @Test
    void tenantScopedGetReturnsTenantEntryWhenPresent() {
        var store       = new InMemoryProviderConfigStore();
        var tenantCreds = new ProviderCredentials("tenant-cid", "tenant-secret", "https://r", "my-tenant");
        store.store("microsoft", "tenant1", tenantCreds);

        var result = store.get("microsoft", "tenant1");
        assertThat(result).isPresent();
        assertThat(result.get().clientId()).isEqualTo("tenant-cid");
        assertThat(result.get().tenantId()).isEqualTo("my-tenant");
    }

    @Test
    void tenantScopedGetFallsBackToGlobalEntry() {
        var store       = new InMemoryProviderConfigStore();
        var globalCreds = new ProviderCredentials("global-cid", "global-secret", "https://r");
        store.store("microsoft", globalCreds);

        var result = store.get("microsoft", "tenant1");
        assertThat(result).isPresent();
        assertThat(result.get().clientId()).isEqualTo("global-cid");
    }

    @Test
    void tenantScopedGetPrefersSpecificOverGlobal() {
        var store       = new InMemoryProviderConfigStore();
        var globalCreds = new ProviderCredentials("global-cid", "global-secret", "https://r");
        var tenantCreds = new ProviderCredentials("tenant-cid", "tenant-secret", "https://r", "my-tenant");
        store.store("microsoft", globalCreds);
        store.store("microsoft", "tenant1", tenantCreds);

        var result = store.get("microsoft", "tenant1");
        assertThat(result).isPresent();
        assertThat(result.get().clientId()).isEqualTo("tenant-cid");
    }
}
