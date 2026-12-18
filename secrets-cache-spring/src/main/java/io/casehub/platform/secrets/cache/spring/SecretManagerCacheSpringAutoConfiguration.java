package io.casehub.platform.secrets.cache.spring;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.secrets.cache.AuditingSecretManagerCore;
import io.casehub.platform.secrets.cache.CachingSecretManagerCore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@AutoConfiguration
@AutoConfigureAfter(name = {
        "io.casehub.platform.expression.spring.ExpressionSpringAutoConfiguration",
        "io.casehub.platform.secrets.vault.spring.VaultSecretManagerSpringAutoConfiguration"
})
@ConditionalOnBean(SecretManager.class)
public class SecretManagerCacheSpringAutoConfiguration {

    @Bean
    @Primary
    public SecretManager auditedCachedSecretManager(
            SecretManager delegate,
            @Value("${casehub.secrets.cache.ttl-seconds:300}") int ttlSeconds,
            @Value("${casehub.secrets.cache.max-size:100}") int maxSize) {
        CachingSecretManagerCore cached = new CachingSecretManagerCore(
                delegate, ttlSeconds, maxSize);
        return new AuditingSecretManagerCore(cached);
    }
}
