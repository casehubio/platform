package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.ProviderCredentials;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FileProviderConfigStoreTest {

    @Test
    void store_persists_to_file_and_get_reads_back(@TempDir Path tempDir) {
        Path file = tempDir.resolve("providers.json");
        var store = new FileProviderConfigStore(file);
        store.store("google", new ProviderCredentials("cid", "csec", "redir"));

        var store2 = new FileProviderConfigStore(file);
        assertThat(store2.get("google")).isPresent();
        assertThat(store2.get("google").orElseThrow().clientId()).isEqualTo("cid");
    }

    @Test
    void remove_persists_deletion(@TempDir Path tempDir) {
        Path file = tempDir.resolve("providers.json");
        var store = new FileProviderConfigStore(file);
        store.store("google", new ProviderCredentials("cid", "csec", "redir"));
        store.remove("google");

        var store2 = new FileProviderConfigStore(file);
        assertThat(store2.get("google")).isEmpty();
    }

    @Test
    void missing_file_returns_empty(@TempDir Path tempDir) {
        Path file = tempDir.resolve("nonexistent.json");
        var store = new FileProviderConfigStore(file);
        assertThat(store.all()).isEmpty();
    }

    @Test
    void all_returns_stored_entries(@TempDir Path tempDir) {
        Path file = tempDir.resolve("providers.json");
        var store = new FileProviderConfigStore(file);
        store.store("google", new ProviderCredentials("g-id", "g-sec", "g-redir"));
        store.store("slack", new ProviderCredentials("s-id", "s-sec", "s-redir"));
        assertThat(store.all()).hasSize(2);
    }

    @Test
    void isConfigured_reflects_state(@TempDir Path tempDir) {
        Path file = tempDir.resolve("providers.json");
        var store = new FileProviderConfigStore(file);
        assertThat(store.isConfigured("google")).isFalse();
        store.store("google", new ProviderCredentials("cid", "csec", "redir"));
        assertThat(store.isConfigured("google")).isTrue();
    }
}
