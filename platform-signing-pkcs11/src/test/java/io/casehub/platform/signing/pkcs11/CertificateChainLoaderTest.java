package io.casehub.platform.signing.pkcs11;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.openssl.jcajce.JcaPEMWriter;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileOutputStream;
import java.io.FileWriter;
import java.math.BigInteger;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CertificateChainLoaderTest {

    @TempDir Path tempDir;

    @Test
    void load_pkcs12_extractsCertChain() throws Exception {
        Path ks = createTestKeystore();
        var certs = CertificateChainLoader.load(ks.toString(), "PKCS12", "changeit");
        assertThat(certs).hasSize(1);
        assertThat(certs.getFirst().getSubjectX500Principal().getName())
                .contains("CN=Test Seal");
    }

    @Test
    void load_pem_extractsCert() throws Exception {
        X509Certificate cert = createSelfSignedCert();
        Path pemPath = tempDir.resolve("chain.pem");
        try (var writer = new JcaPEMWriter(new FileWriter(pemPath.toFile()))) {
            writer.writeObject(cert);
        }
        var certs = CertificateChainLoader.load(pemPath.toString(), null, null);
        assertThat(certs).hasSize(1);
    }

    @Test
    void load_crtExtension_treatedAsPem() throws Exception {
        X509Certificate cert = createSelfSignedCert();
        Path crtPath = tempDir.resolve("chain.crt");
        try (var writer = new JcaPEMWriter(new FileWriter(crtPath.toFile()))) {
            writer.writeObject(cert);
        }
        var certs = CertificateChainLoader.load(crtPath.toString(), null, null);
        assertThat(certs).hasSize(1);
    }

    @Test
    void load_nullPath_returnsEmpty() {
        assertThat(CertificateChainLoader.load(null, null, null)).isEmpty();
    }

    @Test
    void load_blankPath_returnsEmpty() {
        assertThat(CertificateChainLoader.load("  ", null, null)).isEmpty();
    }

    @Test
    void load_missingFile_throws() {
        assertThatThrownBy(() ->
                CertificateChainLoader.load("/nonexistent.p12", "PKCS12", "pw"))
                .isInstanceOf(IllegalStateException.class);
    }

    private Path createTestKeystore() throws Exception {
        var kp = createKeyPair();
        X509Certificate cert = createCert(kp);

        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, "changeit".toCharArray());
        ks.setKeyEntry("test-seal", kp.getPrivate(), "changeit".toCharArray(),
                new X509Certificate[]{cert});

        Path keystorePath = tempDir.resolve("test.p12");
        try (var fos = new FileOutputStream(keystorePath.toFile())) {
            ks.store(fos, "changeit".toCharArray());
        }
        return keystorePath;
    }

    private X509Certificate createSelfSignedCert() throws Exception {
        return createCert(createKeyPair());
    }

    private java.security.KeyPair createKeyPair() throws Exception {
        var kpg = KeyPairGenerator.getInstance("EC");
        kpg.initialize(256);
        return kpg.generateKeyPair();
    }

    private X509Certificate createCert(java.security.KeyPair kp) throws Exception {
        var dn = new X500Name("CN=Test Seal, O=CaseHub, C=IE");
        var signer = new JcaContentSignerBuilder("SHA256withECDSA").build(kp.getPrivate());
        X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                dn, BigInteger.ONE,
                Date.from(Instant.now().minusSeconds(3600)),
                Date.from(Instant.now().plusSeconds(86400L * 365)),
                dn, kp.getPublic());
        return new JcaX509CertificateConverter().getCertificate(builder.build(signer));
    }
}
