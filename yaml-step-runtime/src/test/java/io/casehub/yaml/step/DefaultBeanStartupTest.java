package io.casehub.yaml.step;

import io.casehub.plugin.manifest.PluginExecutor;
import io.casehub.yaml.plugin.api.PluginRegistry;
import io.casehub.yaml.plugin.api.ServiceRegistry;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class DefaultBeanStartupTest {

    @Inject
    PluginRegistry pluginRegistry;

    @Inject
    ServiceRegistry serviceRegistry;

    @Inject
    PluginExecutor pluginExecutor;

    @Test
    void quarkusStartsWithNoCustomPluginRegistry() {
        assertThat(pluginRegistry).isNotNull();
    }

    @Test
    void quarkusStartsWithNoCustomServiceRegistry() {
        assertThat(serviceRegistry).isNotNull();
    }

    @Test
    void noOpPluginRegistryReturnsEmptyForResolve() {
        assertThat(pluginRegistry.resolve("nonexistent")).isEmpty();
    }

    @Test
    void noOpPluginRegistryReturnsEmptyForAvailableActions() {
        assertThat(pluginRegistry.availableActions()).isEmpty();
    }

    @Test
    void stepPluginExecutorInjectsSuccessfully() {
        assertThat(pluginExecutor).isInstanceOf(StepPluginExecutor.class);
    }
}
