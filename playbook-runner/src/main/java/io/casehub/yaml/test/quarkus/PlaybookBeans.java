package io.casehub.yaml.test.quarkus;

import io.casehub.platform.api.mcp.McpDomain;
import io.casehub.platform.api.mcp.PlatformMutation;
import io.casehub.platform.api.mcp.PlatformQuery;
import io.casehub.platform.simulation.SimulationRuntime;
import io.casehub.yaml.plugin.api.PluginRegistry;
import io.casehub.yaml.plugin.api.ServiceRegistry;
import io.casehub.yaml.step.runner.PlaybookApi;
import io.casehub.yaml.step.runner.PlaybookService;
import io.casehub.yaml.step.runner.PlaybookRunRequest;
import io.casehub.yaml.step.runner.PlaybookRunResult;
import io.casehub.yaml.step.runner.PlaybookValidationResult;
import io.casehub.yaml.step.runner.SimulationActivator;
import io.casehub.yaml.step.runner.UserInputProvider;
import io.casehub.yaml.test.SimulationRuntimeActivator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.nio.file.Path;

@ApplicationScoped
@McpDomain("playbooks")
public class PlaybookBeans implements PlaybookApi {

    private final PlaybookService delegate;

    @Inject
    public PlaybookBeans(PluginRegistry pluginRegistry,
                         ServiceRegistry serviceRegistry,
                         Instance<SimulationRuntime> simulationRuntimeInstance,
                         Instance<UserInputProvider> userInputProviderInstance) {
        SimulationRuntime runtime = simulationRuntimeInstance.isResolvable()
                                    ? simulationRuntimeInstance.get() : null;
        SimulationActivator activator = runtime != null
                                        ? new SimulationRuntimeActivator(runtime, Path.of(".")) : null;
        UserInputProvider inputProvider = userInputProviderInstance.isResolvable()
                                          ? userInputProviderInstance.get() : null;
        this.delegate = new PlaybookService(pluginRegistry, serviceRegistry,
                                            activator, inputProvider);
    }

    @Override
    @PlatformMutation("Run a playbook with optional dry-run simulation")
    public PlaybookRunResult run(PlaybookRunRequest request) {
        return delegate.run(request);
    }

    @Override
    @PlatformQuery("Validate a playbook structure without executing")
    public PlaybookValidationResult validate(String playbookPath) {
        return delegate.validate(playbookPath);
    }
}
