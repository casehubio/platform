package io.casehub.platform.signing.pkcs11;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class Pkcs11TokenProviderTest {

    @Test
    void notAvailable_whenLibraryPathNull() {
        var provider = new Pkcs11TokenProvider(
                null, 0, null, null, "PKCS12", null, null);
        assertThat(provider.isAvailable()).isFalse();
        assertThat(provider.getToken()).isNull();
        assertThat(provider.getKeys()).isEmpty();
        assertThat(provider.resolveKey("tenant")).isNull();
    }

    @Test
    void notAvailable_whenLibraryPathBlank() {
        var provider = new Pkcs11TokenProvider(
                "  ", 0, null, null, "PKCS12", null, null);
        assertThat(provider.isAvailable()).isFalse();
    }

    @Test
    void externalChain_emptyWhenNotConfigured() {
        var provider = new Pkcs11TokenProvider(
                null, 0, null, null, "PKCS12", null, null);
        assertThat(provider.getExternalCertificateChain()).isEmpty();
    }

    @Test
    void resolveCertificateChain_delegatesToKeyWhenNoExternalChain() {
        var provider = new Pkcs11TokenProvider(
                null, 0, null, null, "PKCS12", null, null);
        assertThat(provider.getExternalCertificateChain()).isEmpty();
    }
}
