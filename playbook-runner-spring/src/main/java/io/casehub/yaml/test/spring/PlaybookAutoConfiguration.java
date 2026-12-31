package io.casehub.yaml.test.spring;

import io.casehub.platform.simulation.SimulationRuntime;
import io.casehub.yaml.plugin.api.PluginRegistry;
import io.casehub.yaml.plugin.api.ServiceRegistry;
import io.casehub.yaml.step.runner.PlaybookApi;
import io.casehub.yaml.step.runner.PlaybookService;
import io.casehub.yaml.step.runner.SimulationActivator;
import io.casehub.yaml.step.runner.UserInputProvider;
import io.casehub.yaml.test.SimulationRuntimeActivator;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import java.nio.file.Path;

@AutoConfiguration
@ConditionalOnBean(PluginRegistry.class)
public class PlaybookAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(PlaybookApi.class)
    public PlaybookApi playbookApi(PluginRegistry pluginRegistry,
                                   ServiceRegistry serviceRegistry,
                                   ObjectProvider<SimulationRuntime> simulationRuntimeProvider,
                                   ObjectProvider<UserInputProvider> userInputProviderProvider) {
        SimulationRuntime runtime = simulationRuntimeProvider.getIfAvailable();
        SimulationActivator activator = runtime != null
                                        ? new SimulationRuntimeActivator(runtime, Path.of(".")) : null;
        UserInputProvider inputProvider = userInputProviderProvider.getIfAvailable();
        return new PlaybookService(pluginRegistry, serviceRegistry,
                                   activator, inputProvider);
    }
}
