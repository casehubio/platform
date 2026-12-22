package io.casehub.platform.authn.social;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class StaticClientSecretTest {

    @Test
    void resolveReturnsProvidedSecret() {
        var strategy = new StaticClientSecret("my-secret");
        assertThat(strategy.resolve()).isEqualTo("my-secret");
    }

    @Test
    void implementsClientSecretStrategy() {
        ClientSecretStrategy strategy = new StaticClientSecret("s");
        assertThat(strategy.resolve()).isEqualTo("s");
    }
}
