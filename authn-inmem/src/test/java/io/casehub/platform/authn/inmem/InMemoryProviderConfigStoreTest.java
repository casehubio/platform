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
}
