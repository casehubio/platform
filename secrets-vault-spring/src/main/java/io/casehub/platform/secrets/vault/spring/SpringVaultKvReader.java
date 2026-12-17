package io.casehub.platform.secrets.vault.spring;

import io.casehub.platform.secrets.vault.VaultKvReader;
import org.springframework.vault.core.VaultKeyValueOperations;
import org.springframework.vault.support.VaultResponse;

import java.util.HashMap;
import java.util.Map;

class SpringVaultKvReader implements VaultKvReader {

    private final VaultKeyValueOperations kvOperations;

    SpringVaultKvReader(VaultKeyValueOperations kvOperations) {
        this.kvOperations = kvOperations;
    }

    @Override
    public Map<String, String> readSecret(String path) {
        String secretName = path.contains("/")
                ? path.substring(path.indexOf('/') + 1)
                : path;
        VaultResponse response = kvOperations.get(secretName);
        if (response == null || response.getData() == null) {
            return null;
        }
        Map<String, String> result = new HashMap<>();
        response.getData().forEach(
                (k, v) -> result.put(k, v != null ? v.toString() : null));
        return result;
    }
}
