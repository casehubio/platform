package io.casehub.yaml.step;

import io.casehub.plugin.manifest.ContentMode;
import io.casehub.plugin.manifest.PluginExecutor;
import io.casehub.plugin.manifest.PluginManifest;
import io.casehub.yaml.plugin.api.PluginRegistry;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.plugin.api.ServiceRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Map;

@ApplicationScoped
public class StepPluginExecutor implements PluginExecutor {

    private final PluginRegistry pluginRegistry;
    private final ServiceRegistry serviceRegistry;

    @Inject
    public StepPluginExecutor(PluginRegistry pluginRegistry, ServiceRegistry serviceRegistry) {
        this.pluginRegistry = pluginRegistry;
        this.serviceRegistry = serviceRegistry;
    }

    @Override
    public boolean supports(PluginManifest manifest) {
        return manifest.content().mode() == ContentMode.REFERENCED
            && "java".equals(manifest.content().format());
    }

    @Override
    public Object execute(PluginManifest manifest, Map<String, Object> params) {
        var definition = pluginRegistry.resolve(manifest.identity().name())
            .orElseThrow(() -> new IllegalArgumentException(
                "No step definition for: " + manifest.identity().name()));

        Result result = definition.action().execute(params, serviceRegistry);

        if (result.isSkipped()) {
            return Map.of();
        }
        if (!result.isSuccess()) {
            var failure = (Result.Failure) result;
            throw new RuntimeException("Step failed: " + failure.message());
        }
        return result.output();
    }
}
