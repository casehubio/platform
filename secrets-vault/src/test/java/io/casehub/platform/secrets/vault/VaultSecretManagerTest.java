package io.casehub.platform.secrets.vault;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.api.expression.SecretNotFoundException;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.InjectMock;
import io.quarkus.vault.VaultKVSecretEngine;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@QuarkusTest
class VaultSecretManagerTest {

    @Inject
    SecretManager secretManager;

    @InjectMock
    VaultKVSecretEngine kvSecretEngine;

    @Test
    void bean_is_vault_secret_manager() {
        assertThat(secretManager).isInstanceOf(VaultSecretManager.class);
    }

    @Test
    void resolves_secret_from_vault() {
        when(kvSecretEngine.readSecret("secret/openai"))
                .thenReturn(Map.of("apiKey", "sk-test-from-vault"));

        Map<String, Object> secret = secretManager.secret("openai");

        assertThat(secret).containsEntry("apiKey", "sk-test-from-vault");
    }

    @Test
    void builds_nested_map() {
        when(kvSecretEngine.readSecret("secret/testservice"))
                .thenReturn(Map.of(
                        "apiKey", "test-key",
                        "config.timeout", "30",
                        "config.retries", "3"));

        Map<String, Object> secret = secretManager.secret("testservice");

        assertThat(secret).containsEntry("apiKey", "test-key");
        assertThat(secret).containsKey("config");
        @SuppressWarnings("unchecked")
        Map<String, Object> config = (Map<String, Object>) secret.get("config");
        assertThat(config).containsEntry("timeout", "30");
    }

    @Test
    void throws_for_missing_secret() {
        when(kvSecretEngine.readSecret("secret/nonexistent"))
                .thenReturn(null);

        assertThatThrownBy(() -> secretManager.secret("nonexistent"))
                .isInstanceOf(SecretNotFoundException.class);
    }
}
