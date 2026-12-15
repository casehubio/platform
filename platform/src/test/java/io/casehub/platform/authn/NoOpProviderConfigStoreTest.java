package io.casehub.platform.authn;

import org.junit.jupiter.api.Test;

import io.casehub.platform.api.authn.ProviderCredentials;

import static org.assertj.core.api.Assertions.assertThat;

class NoOpProviderConfigStoreTest {

    @Test
    void get_returns_empty() {
        var store = new NoOpProviderConfigStore();
        assertThat(store.get("google")).isEmpty();
    }

    @Test
    void all_returns_empty_map() {
        var store = new NoOpProviderConfigStore();
        assertThat(store.all()).isEmpty();
    }

    @Test
    void isConfigured_returns_false() {
        var store = new NoOpProviderConfigStore();
        assertThat(store.isConfigured("google")).isFalse();
    }

    @Test
    void store_is_noop() {
        var store = new NoOpProviderConfigStore();
        store.store("google", new ProviderCredentials("cid", "csec", "redir"));
        assertThat(store.get("google")).isEmpty();
    }

    @Test
    void remove_is_noop() {
        var store = new NoOpProviderConfigStore();
        store.remove("google");
        assertThat(store.isConfigured("google")).isFalse();
    }
}
