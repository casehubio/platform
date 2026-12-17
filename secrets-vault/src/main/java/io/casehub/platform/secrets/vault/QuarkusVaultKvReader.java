package io.casehub.platform.secrets.vault;

import io.quarkus.vault.VaultKVSecretEngine;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Map;

@ApplicationScoped
class QuarkusVaultKvReader implements VaultKvReader {

    @Inject
    VaultKVSecretEngine kvSecretEngine;

    @Override
    public Map<String, String> readSecret(String path) {
        return kvSecretEngine.readSecret(path);
    }
}
