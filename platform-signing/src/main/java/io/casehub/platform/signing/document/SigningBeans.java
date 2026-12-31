package io.casehub.platform.signing.document;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class SigningBeans {

    @Produces
    @ApplicationScoped
    KeyStoreManager keyStoreManager(DssSigningConfig config) {
        return new KeyStoreManager(
                config.keystorePath().orElse(null),
                config.keystorePassword().orElse(null),
                config.keystoreType(),
                config.keyAlias().orElse(null));
    }

    @Produces
    @ApplicationScoped
    TrustedListManager trustedListManager(DssSigningConfig config) {
        var manager = new TrustedListManager(config.trustedListUrl().orElse(null));
        manager.init();
        return manager;
    }

    @Produces
    @ApplicationScoped
    DssDocumentSigningService signingService(KeyStoreManager keyStoreManager, DssSigningConfig config) {
        return new DssDocumentSigningService(
                keyStoreManager,
                config.padesProfile(),
                config.tsaUrl().orElse(null));
    }

    @Produces
    @ApplicationScoped
    DssDocumentVerificationService verificationService(TrustedListManager trustedListManager) {
        return new DssDocumentVerificationService(trustedListManager);
    }
}
