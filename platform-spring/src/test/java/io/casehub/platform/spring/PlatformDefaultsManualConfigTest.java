package io.casehub.platform.spring;

import io.casehub.platform.api.credentials.AppCredentialProvider;
import io.casehub.platform.credentials.NoOpAppCredentialProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformDefaultsManualConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PlatformDefaultsManualConfig.class));

    @Test
    void appCredentialProvider_default_registered() {
        runner.run(ctx -> {
            assertThat(ctx).hasSingleBean(AppCredentialProvider.class);
            assertThat(ctx.getBean(AppCredentialProvider.class)).isInstanceOf(NoOpAppCredentialProvider.class);
        });
    }

    @Test
    void appCredentialProvider_custom_overrides_default() {
        AppCredentialProvider custom = new AppCredentialProvider() {
            @Override
            public Optional<io.casehub.platform.api.authn.ServiceAccessToken> getAppToken(String provider, String tenancyId) {
                return Optional.empty();
            }

            @Override
            public List<io.casehub.platform.api.credentials.CredentialAvailability> listAvailable(String tenancyId) {
                return List.of();
            }
        };
        runner.withBean("customAppCredentialProvider", AppCredentialProvider.class, () -> custom)
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(AppCredentialProvider.class);
                    assertThat(ctx.getBean(AppCredentialProvider.class)).isSameAs(custom);
                });
    }
}
