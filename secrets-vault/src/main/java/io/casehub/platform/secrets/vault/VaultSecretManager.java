package io.casehub.platform.secrets.vault;

import io.casehub.platform.api.expression.SecretManager;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Map;

@ApplicationScoped
public class VaultSecretManager implements SecretManager {

    private final VaultSecretManagerCore delegate;

    @Inject
    public VaultSecretManager(
            QuarkusVaultKvReader reader,
            @ConfigProperty(name = "casehub.secrets.vault.mount",
                            defaultValue = "secret") String mount) {
        this.delegate = new VaultSecretManagerCore(reader, mount);
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        return delegate.secret(secretName);
    }
}
