package io.casehub.platform.secrets.cache.quarkus;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.secrets.cache.AuditingSecretManagerCore;

import jakarta.annotation.Priority;
import jakarta.decorator.Decorator;
import jakarta.decorator.Delegate;
import jakarta.inject.Inject;

import java.util.Map;

@Decorator
@Priority(1800)
public class AuditedSecretManager implements SecretManager {

    private final AuditingSecretManagerCore auditing;

    @Inject
    AuditedSecretManager(@Delegate SecretManager delegate) {
        this.auditing = new AuditingSecretManagerCore(delegate);
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        return auditing.secret(secretName);
    }
}
