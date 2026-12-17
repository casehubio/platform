package io.casehub.platform.secrets.vault.spring;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.secrets.vault.VaultSecretManagerCore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.vault.core.VaultKeyValueOperations;

@AutoConfiguration
@ConditionalOnProperty(prefix = "casehub.secrets.vault",
                       name = "enabled", havingValue = "true")
@ConditionalOnClass(VaultKeyValueOperations.class)
public class VaultSecretManagerSpringAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(SecretManager.class)
    public VaultSecretManagerCore vaultSecretManager(
            VaultKeyValueOperations kvOperations,
            @Value("${casehub.secrets.vault.mount:secret}") String mount) {
        return new VaultSecretManagerCore(
                new SpringVaultKvReader(kvOperations), mount);
    }
}
