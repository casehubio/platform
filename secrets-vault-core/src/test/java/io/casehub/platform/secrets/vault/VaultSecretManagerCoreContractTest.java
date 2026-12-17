package io.casehub.platform.secrets.vault;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.api.expression.SecretManagerContractTest;

import java.util.Map;

class VaultSecretManagerCoreContractTest extends SecretManagerContractTest {

    @Override
    protected SecretManager secretManager() {
        Map<String, String> testData = Map.of(
                "apiKey", "test-key",
                "endpoint", "https://api.example.com",
                "config.timeout", "30",
                "config.retries", "3");
        VaultKvReader reader = path -> path.endsWith("/testservice") ? testData : null;
        return new VaultSecretManagerCore(reader, "secret");
    }
}
