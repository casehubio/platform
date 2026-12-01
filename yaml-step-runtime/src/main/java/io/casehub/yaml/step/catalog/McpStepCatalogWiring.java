package io.casehub.yaml.step.catalog;

import io.casehub.platform.api.mcp.GeneratePlugin;
import io.casehub.platform.mcp.DomainModel;
import io.casehub.platform.mcp.DomainModelRegistry;
import io.casehub.platform.mcp.ModelScanComplete;
import io.casehub.platform.mcp.OperationDescriptor;
import io.casehub.platform.mcp.ParameterDescriptor;
import io.casehub.yaml.core.step.Declaration;
import io.casehub.yaml.core.step.InvokeBinding;
import io.casehub.yaml.plugin.api.Parameter;
import io.casehub.yaml.plugin.api.ParameterType;
import io.casehub.yaml.plugin.api.PluginRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@ApplicationScoped
public class McpStepCatalogWiring {

    @Inject
    Instance<DomainModelRegistry> registryInstance;

    @Inject
    Instance<io.casehub.platform.api.mcp.ToolDispatcher> dispatcherInstance;

    @Inject
    Instance<PluginRegistry> pluginRegistryInstance;

    private McpToolSource delegate;

    void onScanComplete(@Observes ModelScanComplete event) {
        if (!registryInstance.isResolvable()) {
            return;
        }

        DomainModelRegistry registry = registryInstance.get();

        Set<String> pluginNameCollisions = detectPluginNameCollisions(registry);

        Map<String, Declaration> declarations  = new LinkedHashMap<>();
        Map<String, String>      actionDomains = new LinkedHashMap<>();
        Map<String, PluginMeta>  pluginMetas   = new LinkedHashMap<>();

        for (DomainModel domain : registry.getDomains()) {
            for (OperationDescriptor op : domain.operations()) {
                if (op.type() == OperationDescriptor.OperationType.STREAM) {continue;}

                PluginMeta meta = buildPluginMeta(domain.name(), op, pluginNameCollisions);
                if (meta != null && meta.exclude()) {continue;}

                String toolName = domain.name() + "_" + op.name();
                declarations.put(toolName, buildDeclaration(toolName, op));
                actionDomains.put(toolName, domain.name());
                if (meta != null) {
                    pluginMetas.put(toolName, meta);
                }
            }
        }

        if (declarations.isEmpty()) {
            return;
        }

        io.casehub.platform.api.mcp.ToolDispatcher dispatcher = resolveDispatcher();
        delegate = new McpToolSource(declarations, actionDomains, pluginMetas, (toolName, params) -> {
            if (dispatcher == null) {
                return Map.of("error", "ToolDispatcher not available");
            }
            try {
                String[] parts  = toolName.split("_", 2);
                Object   result = dispatcher.dispatch(parts[0], parts[1], params);
                if (result instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> map = (Map<String, Object>) result;
                    return map;
                }
                return Map.of("result", result != null ? result : "null");
            } catch (Exception e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                throw new RuntimeException("MCP dispatch failed for " + toolName + ": " + cause.getMessage(), cause);
            }
        });

        if (pluginRegistryInstance.isResolvable()) {
            delegate.populate(pluginRegistryInstance.get());
        }
    }

    private io.casehub.platform.api.mcp.ToolDispatcher resolveDispatcher() {
        return dispatcherInstance.isResolvable() ? dispatcherInstance.get() : null;
    }


    private static Set<String> detectPluginNameCollisions(DomainModelRegistry registry) {
        Map<String, List<String>> nameToDomains = new LinkedHashMap<>();
        for (DomainModel domain : registry.getDomains()) {
            for (OperationDescriptor op : domain.operations()) {
                if (op.type() == OperationDescriptor.OperationType.STREAM) {continue;}
                Method method = op.method();
                if (method == null) {continue;}
                GeneratePlugin ann = method.getAnnotation(GeneratePlugin.class);
                if (ann == null || ann.exclude() || !ann.name().isEmpty()) {continue;}
                String shortName = derivePluginName(domain.name(), op.name());
                nameToDomains.computeIfAbsent(shortName, k -> new ArrayList<>()).add(domain.name());
            }
        }
        Set<String> collisions = new HashSet<>();
        for (var entry : nameToDomains.entrySet()) {
            if (entry.getValue().size() > 1) {
                collisions.add(entry.getKey());
            }
        }
        return collisions;
    }

    private static PluginMeta buildPluginMeta(String domain, OperationDescriptor op, Set<String> collisions) {
        Method method = op.method();
        if (method == null) {return null;}

        GeneratePlugin ann = method.getAnnotation(GeneratePlugin.class);
        if (ann == null) {return null;}

        String name = ann.name().isEmpty()
                      ? derivePluginName(domain, op.name(), collisions)
                      : ann.name();

        return new PluginMeta(
                name,
                ann.description(),
                ann.absorb(),
                ann.subject(),
                ann.capability() != void.class ? ann.capability().getSimpleName() : "",
                ann.exclude(),
                ann.optionalParams(),
                extractOutputs(method));
    }

    static Map<String, Parameter> extractOutputs(Method method) {
        if (method == null) return Map.of();
        try {
            Class<?> returnType = method.getReturnType();
            if (returnType == void.class || returnType == Void.class) {
                return Map.of();
            }
            if (returnType.isRecord()) {
                Map<String, Parameter> outputs = new LinkedHashMap<>();
                for (var component : returnType.getRecordComponents()) {
                    outputs.put(component.getName(),
                            new Parameter(mapType(component.getType().getSimpleName()),
                                    false, null, null, null, null));
                }
                return Collections.unmodifiableMap(outputs);
            }
            if (List.class.isAssignableFrom(returnType)
                    || Collection.class.isAssignableFrom(returnType)) {
                return Map.of("items", new Parameter(ParameterType.ARRAY, false, null, null, null, null));
            }
            if (Optional.class.isAssignableFrom(returnType)) {
                return Map.of("result", new Parameter(ParameterType.OBJECT, false, null, null, null, null));
            }
            if (returnType == String.class) {
                return Map.of("result", new Parameter(ParameterType.STRING, false, null, null, null, null));
            }
            return Map.of("result", new Parameter(mapType(returnType.getSimpleName()), false, null, null, null, null));
        } catch (Exception e) {
            return Map.of();
        }
    }

    static String derivePluginName(String domain, String methodName) {
        String domainSuffix = domain.contains("/")
                ? domain.substring(domain.lastIndexOf('/') + 1)
                : domain;
        return domainSuffix + "-" + toKebabCase(methodName);
    }

    static String derivePluginName(String domain, String methodName, Set<String> collisions) {
        String shortName = derivePluginName(domain, methodName);
        if (collisions.contains(shortName)) {
            return domain.replace('/', '-') + "-" + toKebabCase(methodName);
        }
        return shortName;
    }


    static String toKebabCase(String camelCase) {
        if (camelCase == null || camelCase.isEmpty()) return camelCase;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < camelCase.length(); i++) {
            char c = camelCase.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    char prev = camelCase.charAt(i - 1);
                    if (Character.isLowerCase(prev) || Character.isDigit(prev)) {
                        sb.append('-');
                    } else if (Character.isUpperCase(prev) && i + 1 < camelCase.length()
                               && Character.isLowerCase(camelCase.charAt(i + 1))) {
                        sb.append('-');
                    }
                }
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private Declaration buildDeclaration(String toolName, OperationDescriptor op) {
        Map<String, Parameter> inputs = new LinkedHashMap<>();
        for (ParameterDescriptor pd : op.params()) {
            inputs.put(pd.name(), new Parameter(
                    mapType(pd.typeName()),
                    pd.required(),
                    null,
                    List.of(),
                    null,
                    pd.description()));
        }
        return new Declaration(toolName, op.summary(),
                inputs, Map.of(), new InvokeBinding.Mcp(toolName));
    }

    static ParameterType mapType(String typeName) {
        if (typeName == null) return ParameterType.STRING;
        return switch (typeName) {
            case "String" -> ParameterType.STRING;
            case "Integer", "Long", "int", "long" -> ParameterType.INTEGER;
            case "Double", "Float", "BigDecimal", "double", "float" -> ParameterType.NUMBER;
            case "Boolean", "boolean" -> ParameterType.BOOLEAN;
            default -> {
                if (typeName.startsWith("List") || typeName.startsWith("Collection"))
                    yield ParameterType.ARRAY;
                yield ParameterType.OBJECT;
            }
        };
    }
}
