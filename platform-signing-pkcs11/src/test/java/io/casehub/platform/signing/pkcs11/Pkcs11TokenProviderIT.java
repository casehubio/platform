package io.casehub.platform.signing.pkcs11;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "SOFTHSM2_MODULE", matches = ".+")
class Pkcs11TokenProviderIT {

    @Test
    void loadKeysFromSoftHsm2() {
        String library = System.getenv("SOFTHSM2_MODULE");
        String pin = System.getenv().getOrDefault("SOFTHSM2_PIN", "1234");

        var provider = new Pkcs11TokenProvider(
                library, 0, pin, null, "PKCS12", null, null);

        assertThat(provider.isAvailable()).isTrue();
        assertThat(provider.getKeys()).isNotEmpty();
        assertThat(provider.resolveKey("tenant")).isNotNull();
    }
}
