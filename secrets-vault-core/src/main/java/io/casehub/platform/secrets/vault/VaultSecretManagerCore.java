package io.casehub.platform.secrets.vault;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.api.expression.SecretNotFoundException;
import io.casehub.platform.expression.PropertyMapBuilder;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class VaultSecretManagerCore implements SecretManager {

    private final VaultKvReader reader;
    private final String mount;

    public VaultSecretManagerCore(VaultKvReader reader, String mount) {
        this.reader = Objects.requireNonNull(reader);
        this.mount = Objects.requireNonNull(mount);
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        String path = mount + "/" + secretName;
        Map<String, String> raw = reader.readSecret(path);
        if (raw == null || raw.isEmpty()) {
            throw new SecretNotFoundException(secretName);
        }
        Map<String, Object> result = new HashMap<>();
        raw.forEach((k, v) -> PropertyMapBuilder.put(result, k, v));
        return result;
    }
}
