package io.casehub.platform.signing.pkcs11;

import eu.europa.esig.dss.model.x509.CertificateToken;
import eu.europa.esig.dss.token.DSSPrivateKeyEntry;
import eu.europa.esig.dss.token.Pkcs11SignatureToken;
import eu.europa.esig.dss.token.SignatureTokenConnection;
import io.casehub.platform.signing.document.SignatureTokenProvider;
import jakarta.annotation.Priority;
import jakarta.enterprise.inject.Alternative;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.List;

import static jakarta.interceptor.Interceptor.Priority.APPLICATION;

@Alternative
@Priority(APPLICATION + 1)
@ApplicationScoped
public class Pkcs11TokenProvider implements SignatureTokenProvider {

    private static final Logger LOG = Logger.getLogger(Pkcs11TokenProvider.class);

    private final boolean available;
    private final Pkcs11SignatureToken token;
    private final List<X509Certificate> externalChain;
    private final String keyAlias;

    @Inject
    Pkcs11TokenProvider(Pkcs11SigningConfig config) {
        this(config.libraryPath().orElse(null),
             config.slot(),
             config.pin().orElse(null),
             config.certChainPath().orElse(null),
             config.certChainType(),
             config.certChainPassword().orElse(null),
             config.keyAlias().orElse(null));
    }

    public Pkcs11TokenProvider(String libraryPath, int slot, String pin,
                                String certChainPath, String certChainType,
                                String certChainPassword, String keyAlias) {
        if (libraryPath == null || libraryPath.isBlank()) {
            LOG.warn("No PKCS#11 library path configured — PKCS#11 signing disabled");
            this.available = false;
            this.token = null;
            this.externalChain = List.of();
            this.keyAlias = null;
            return;
        }
        try {
            var protection = pin != null
                    ? new KeyStore.PasswordProtection(pin.toCharArray())
                    : new KeyStore.PasswordProtection(new char[0]);
            this.token = new Pkcs11SignatureToken(libraryPath, protection, slot);
            this.externalChain = CertificateChainLoader.load(
                    certChainPath, certChainType, certChainPassword);
            this.keyAlias = keyAlias;
            var keys = this.token.getKeys();
            if (keys.isEmpty()) {
                throw new IllegalStateException(
                        "PKCS#11 module at " + libraryPath +
                        " (slot " + slot + ") contains no key entries");
            }
            this.available = true;
            LOG.infof("PKCS#11 token loaded: %s (slot %d, %d keys, %d external chain certs)",
                    libraryPath, slot, keys.size(), externalChain.size());
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to initialise PKCS#11 token from " + libraryPath, e);
        }
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public SignatureTokenConnection getToken() {
        return token;
    }

    @Override
    public DSSPrivateKeyEntry resolveKey(String tenancyId) {
        if (!available) return null;
        var keys = token.getKeys();
        if (keys.isEmpty()) return null;

        if (tenancyId != null) {
            String tenantAlias = tenancyId + "-seal";
            for (var key : keys) {
                if (key.getCertificate().getSubject().getPrincipal().getName()
                        .contains("CN=" + tenantAlias)) {
                    return key;
                }
            }
        }

        if (keyAlias != null) {
            for (var key : keys) {
                String cn = key.getCertificate().getSubject()
                        .getPrincipal().getName();
                if (cn.contains(keyAlias)) {
                    return key;
                }
            }
        }

        return keys.getFirst();
    }

    @Override
    public List<DSSPrivateKeyEntry> getKeys() {
        if (!available) return List.of();
        return token.getKeys();
    }

    @Override
    public CertificateToken[] resolveCertificateChain(DSSPrivateKeyEntry key) {
        if (!externalChain.isEmpty()) {
            return externalChain.stream()
                    .map(CertificateToken::new)
                    .toArray(CertificateToken[]::new);
        }
        return key.getCertificateChain();
    }

    public List<X509Certificate> getExternalCertificateChain() {
        return externalChain;
    }

    @jakarta.annotation.PreDestroy
    void close() {
        if (token != null) {
            token.close();
        }
    }

}
