package io.casehub.platform.secrets.cache;

import io.casehub.platform.api.expression.SecretManager;

import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

public class AuditingSecretManagerCore implements SecretManager {

    private static final Logger LOG = Logger.getLogger(AuditingSecretManagerCore.class.getName());

    private final SecretManager delegate;

    public AuditingSecretManagerCore(SecretManager delegate) {
        this.delegate = Objects.requireNonNull(delegate);
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        LOG.info("secret.access: name=" + secretName);
        return delegate.secret(secretName);
    }
}
