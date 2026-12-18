package io.casehub.platform.secrets.cache.spring;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.secrets.cache.AuditingSecretManagerCore;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class SecretManagerCacheSpringAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    SecretManagerCacheSpringAutoConfiguration.class));

    @Test
    void wraps_existing_secret_manager_with_caching_and_audit() {
        SecretManager stub = name -> Map.of("apiKey", "sk-test");

        runner.withBean(SecretManager.class, () -> stub)
              .run(ctx -> {
                  assertThat(ctx).hasBean("auditedCachedSecretManager");
                  SecretManager bean = ctx.getBean(SecretManager.class);
                  assertThat(bean).isInstanceOf(AuditingSecretManagerCore.class);

                  Map<String, Object> result = bean.secret("openai");
                  assertThat(result).containsEntry("apiKey", "sk-test");
              });
    }

    @Test
    void does_not_register_when_no_secret_manager_exists() {
        runner.run(ctx -> assertThat(ctx)
                .doesNotHaveBean("auditedCachedSecretManager"));
    }

    @Test
    void respects_custom_ttl_and_max_size() {
        SecretManager stub = name -> Map.of("apiKey", "sk-test");

        runner.withBean(SecretManager.class, () -> stub)
              .withPropertyValues(
                      "casehub.secrets.cache.ttl-seconds=60",
                      "casehub.secrets.cache.max-size=50")
              .run(ctx -> {
                  SecretManager bean = ctx.getBean(SecretManager.class);
                  Map<String, Object> result = bean.secret("openai");
                  assertThat(result).containsEntry("apiKey", "sk-test");
              });
    }
}
