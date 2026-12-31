package io.casehub.yaml.step.runner;

import io.casehub.yaml.plugin.api.PluginRegistry;
import io.casehub.yaml.plugin.api.ServiceRegistry;

import java.nio.file.Path;
import java.util.List;

public final class PlaybookService implements PlaybookApi {

    private final PluginRegistry pluginRegistry;
    private final ServiceRegistry serviceRegistry;
    private final SimulationActivator simulationActivator;
    private final UserInputProvider userInputProvider;
    private final ModuleLoader moduleLoader;

    public PlaybookService(PluginRegistry pluginRegistry,
                           ServiceRegistry serviceRegistry,
                           SimulationActivator simulationActivator,
                           UserInputProvider userInputProvider) {
        this(pluginRegistry, serviceRegistry, simulationActivator, userInputProvider,
             new FileSystemModuleLoader());
    }

    public PlaybookService(PluginRegistry pluginRegistry,
                           ServiceRegistry serviceRegistry,
                           SimulationActivator simulationActivator,
                           UserInputProvider userInputProvider,
                           ModuleLoader moduleLoader) {
        this.pluginRegistry = pluginRegistry;
        this.serviceRegistry = serviceRegistry;
        this.simulationActivator = simulationActivator;
        this.userInputProvider = userInputProvider;
        this.moduleLoader = moduleLoader;
    }

    @Override
    public PlaybookRunResult run(PlaybookRunRequest request) {
        var config = new PlaybookRunConfig(request.dryRun(), request.vars(),
                                           request.corpusPath(), request.simulationProfile());
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            resolveResourceRoot(), simulationActivator, moduleLoader,
                                            List.of(new UnmetRequirementHandler()),
                                            userInputProvider);
        return runner.run(Path.of(request.playbookPath()), config);
    }

    @Override
    public PlaybookValidationResult validate(String playbookPath) {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            resolveResourceRoot(), null, moduleLoader);
        return runner.validate(Path.of(playbookPath));
    }

    private static Path resolveResourceRoot() {
        Path root = PlaybookRunnerCore.resolveClasspathRoot("playbooks");
        return root != null ? root : Path.of(".");
    }
}
