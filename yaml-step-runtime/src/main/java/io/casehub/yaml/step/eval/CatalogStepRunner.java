package io.casehub.yaml.step.eval;

import io.casehub.yaml.core.resolver.VariableResolver;
import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.ParameterType;
import io.casehub.yaml.plugin.api.PluginRegistry;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.plugin.api.ServiceRegistry;
import io.casehub.yaml.step.catalog.ResolvedStep;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class CatalogStepRunner implements StepRunner {
    public static final String AUDIT_METADATA_KEY = "casehub.step.audit";


    private final PluginRegistry registry;
    private final ServiceRegistry services;

    public CatalogStepRunner(PluginRegistry registry, ServiceRegistry services) {
        this.registry = Objects.requireNonNull(registry);
        this.services = Objects.requireNonNull(services);
    }

    @Override
    public Result run(ResolvedStep step, VariableResolver resolver) {
        Result result;
        if (step instanceof ResolvedStep.PluginStep ps) {
            var definition = registry.resolve(ps.actionName())
                                     .orElseThrow(() -> new IllegalArgumentException(
                                             "No action registered for '" + ps.actionName() + "'"));

            Map<String, Object> resolved;
            if (hasExpressionParams(definition)) {
                var paramResolver = new TypeAwareParamResolver(resolver, services);
                resolved = paramResolver.resolve(ps.params(), definition.inputs());
            } else {
                resolved = resolver.resolveMap(ps.params(), "step");
            }
            result = definition.action().execute(resolved, services);
        } else if (step instanceof ResolvedStep.InvokeStep) {
            result = Result.failed("'invoke:' steps are not yet supported — use a plugin step instead");
        } else {
            result = Result.failed("Unsupported step type: " + step.getClass().getSimpleName());
        }
        return enrichWithAudit(result, step);
    }

    private static boolean hasExpressionParams(Definition definition) {
        return definition.inputs().values().stream()
                .anyMatch(p -> p.type() == ParameterType.EXPRESSION);
    }

    private static Result enrichWithAudit(Result result, ResolvedStep step) {
        if (!(result instanceof Result.Success success)) {return result;}
        var audit = step.annotations().stream()
                        .filter(a -> "audit".equals(a.name()))
                        .findFirst();
        if (audit.isEmpty()) {return result;}
        String label    = audit.get().stringArg(0);
        var    metadata = new LinkedHashMap<>(success.executionMetadata());
        metadata.put(AUDIT_METADATA_KEY, label != null ? label : "");
        return Result.of(success.output(), metadata);
    }

}
