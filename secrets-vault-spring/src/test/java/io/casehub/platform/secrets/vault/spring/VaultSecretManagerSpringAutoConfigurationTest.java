package io.casehub.platform.secrets.vault.spring;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.secrets.vault.VaultSecretManagerCore;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.vault.core.VaultKeyValueOperations;
import org.springframework.vault.support.VaultResponse;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class VaultSecretManagerSpringAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    VaultSecretManagerSpringAutoConfiguration.class));

    @Test
    void registers_vault_secret_manager_when_enabled() {
        VaultKeyValueOperations mockOps = mock(VaultKeyValueOperations.class);
        VaultResponse response = new VaultResponse();
        response.setData(Map.of("apiKey", "sk-test"));
        when(mockOps.get("testservice")).thenReturn(response);

        runner.withPropertyValues("casehub.secrets.vault.enabled=true")
              .withBean(VaultKeyValueOperations.class, () -> mockOps)
              .run(ctx -> {
                  assertThat(ctx).hasSingleBean(SecretManager.class);
                  assertThat(ctx.getBean(SecretManager.class))
                          .isInstanceOf(VaultSecretManagerCore.class);

                  Map<String, Object> secret =
                          ctx.getBean(SecretManager.class).secret("testservice");
                  assertThat(secret).containsEntry("apiKey", "sk-test");
              });
    }

    @Test
    void does_not_register_when_disabled() {
        runner.withPropertyValues("casehub.secrets.vault.enabled=false")
              .run(ctx -> assertThat(ctx)
                      .doesNotHaveBean(SecretManager.class));
    }

    @Test
    void does_not_register_when_property_missing() {
        runner.run(ctx -> assertThat(ctx)
                .doesNotHaveBean(SecretManager.class));
    }

    @Test
    void backs_off_when_secret_manager_already_defined() {
        VaultKeyValueOperations mockOps = mock(VaultKeyValueOperations.class);
        SecretManager custom = name -> Map.of("custom", "value");

        runner.withPropertyValues("casehub.secrets.vault.enabled=true")
              .withBean(VaultKeyValueOperations.class, () -> mockOps)
              .withBean(SecretManager.class, () -> custom)
              .run(ctx -> {
                  assertThat(ctx).hasSingleBean(SecretManager.class);
                  assertThat(ctx.getBean(SecretManager.class)).isSameAs(custom);
              });
    }
}
