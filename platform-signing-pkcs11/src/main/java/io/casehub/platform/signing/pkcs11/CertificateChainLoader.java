package io.casehub.platform.signing.pkcs11;

import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.openssl.PEMParser;

import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CertificateChainLoader {

    private CertificateChainLoader() {}

    public static List<X509Certificate> load(String path, String type, String password) {
        if (path == null || path.isBlank()) return List.of();
        if (path.endsWith(".pem") || path.endsWith(".crt")) {
            return loadPem(path);
        }
        return loadKeyStore(path, type, password);
    }

    private static List<X509Certificate> loadPem(String path) {
        try (var parser = new PEMParser(new FileReader(path, java.nio.charset.StandardCharsets.UTF_8))) {
            var converter = new JcaX509CertificateConverter();
            List<X509Certificate> certs = new ArrayList<>();
            Object obj;
            while ((obj = parser.readObject()) != null) {
                if (obj instanceof X509CertificateHolder holder) {
                    certs.add(converter.getCertificate(holder));
                }
            }
            return List.copyOf(certs);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to load certificate chain from PEM: " + path, e);
        }
    }

    private static List<X509Certificate> loadKeyStore(String path,
                                                       String type,
                                                       String password) {
        try (var is = Files.newInputStream(Path.of(path))) {
            var ks = KeyStore.getInstance(type != null ? type : "PKCS12");
            ks.load(is, password != null ? password.toCharArray() : null);
            List<X509Certificate> certs = new ArrayList<>();
            for (var alias : Collections.list(ks.aliases())) {
                var chain = ks.getCertificateChain(alias);
                if (chain != null) {
                    for (var cert : chain) {
                        if (cert instanceof X509Certificate x509) {
                            certs.add(x509);
                        }
                    }
                }
            }
            return List.copyOf(certs);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to load certificate chain from keystore: " + path, e);
        }
    }
}
