package io.casehub.platform.secrets.vault;

import io.casehub.platform.api.expression.SecretNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class VaultSecretManagerCoreTest {

    @Test
    void secret_resolves_flat_properties() {
        var reader = stubReader("secret/openai",
                Map.of("apiKey", "sk-test", "orgId", "org-123"));
        var mgr = new VaultSecretManagerCore(reader, "secret");

        Map<String, Object> result = mgr.secret("openai");

        assertThat(result)
                .containsEntry("apiKey", "sk-test")
                .containsEntry("orgId", "org-123");
    }

    @Test
    void secret_builds_nested_map_from_dotted_keys() {
        var reader = stubReader("secret/openai",
                Map.of("model.name", "gpt-4o", "model.temperature", "0.7"));
        var mgr = new VaultSecretManagerCore(reader, "secret");

        Map<String, Object> result = mgr.secret("openai");

        assertThat(result).containsKey("model");
        @SuppressWarnings("unchecked")
        Map<String, Object> model = (Map<String, Object>) result.get("model");
        assertThat(model)
                .containsEntry("name", "gpt-4o")
                .containsEntry("temperature", "0.7");
    }

    @Test
    void secret_throws_when_reader_returns_null() {
        VaultKvReader reader = path -> null;
        var mgr = new VaultSecretManagerCore(reader, "secret");

        assertThatThrownBy(() -> mgr.secret("missing"))
                .isInstanceOf(SecretNotFoundException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void secret_throws_when_reader_returns_empty() {
        VaultKvReader reader = path -> Map.of();
        var mgr = new VaultSecretManagerCore(reader, "secret");

        assertThatThrownBy(() -> mgr.secret("empty"))
                .isInstanceOf(SecretNotFoundException.class);
    }

    @Test
    void secret_uses_configured_mount_in_path() {
        var reader = new CapturingReader(Map.of("apiKey", "sk-test"));
        var mgr = new VaultSecretManagerCore(reader, "kv");

        mgr.secret("myservice");

        assertThat(reader.lastPath).isEqualTo("kv/myservice");
    }

    private static VaultKvReader stubReader(String expectedPath,
                                            Map<String, String> result) {
        return path -> path.equals(expectedPath) ? result : null;
    }

    private static class CapturingReader implements VaultKvReader {
        String lastPath;
        private final Map<String, String> result;

        CapturingReader(Map<String, String> result) {
            this.result = result;
        }

        @Override
        public Map<String, String> readSecret(String path) {
            this.lastPath = path;
            return result;
        }
    }
}
