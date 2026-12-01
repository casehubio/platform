package io.casehub.yaml.step.catalog;

import io.casehub.yaml.core.step.Declaration;
import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.Parameter;
import io.casehub.yaml.plugin.api.PluginRegistry;
import io.casehub.yaml.plugin.api.Portability;
import io.casehub.yaml.plugin.api.Result;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;

public class McpToolSource {

    private final Map<String, Declaration>                                     declarations;
    private final Map<String, String>                                          actionDomains;
    private final Map<String, PluginMeta>                                      pluginMetas;
    private final BiFunction<String, Map<String, Object>, Map<String, Object>> toolInvoker;

    public McpToolSource(
            Map<String, Declaration> declarations,
            BiFunction<String, Map<String, Object>, Map<String, Object>> toolInvoker) {
        this(declarations, Map.of(), Map.of(), toolInvoker);
    }

    public McpToolSource(
            Map<String, Declaration> declarations,
            Map<String, String> actionDomains,
            BiFunction<String, Map<String, Object>, Map<String, Object>> toolInvoker) {
        this(declarations, actionDomains, Map.of(), toolInvoker);
    }

    public McpToolSource(
            Map<String, Declaration> declarations,
            Map<String, String> actionDomains,
            Map<String, PluginMeta> pluginMetas,
            BiFunction<String, Map<String, Object>, Map<String, Object>> toolInvoker) {
        this.declarations  = Map.copyOf(declarations);
        this.actionDomains = Map.copyOf(actionDomains);
        this.pluginMetas   = Map.copyOf(pluginMetas);
        this.toolInvoker   = toolInvoker;
    }

    public void populate(PluginRegistry registry) {
        for (var e : declarations.entrySet()) {
            String      toolName = e.getKey();
            Declaration decl     = e.getValue();
            String      domain   = actionDomains.get(toolName);
            PluginMeta  meta     = pluginMetas.get(toolName);

            String regName    = toolName;
            String desc       = decl.description();
            String capability = "mcp-invoke";
            boolean absorb    = false;
            Map<String, Parameter> inputs  = decl.inputs();
            Map<String, Parameter> outputs = decl.outputs();

            if (meta != null) {
                regName    = meta.name().isEmpty() ? toolName : meta.name();
                desc       = meta.description().isEmpty() ? desc : meta.description();
                capability = meta.capabilityName().isEmpty() ? capability : meta.capabilityName();
                absorb     = meta.absorb();
                outputs    = meta.outputs();
                inputs     = applyInputModifications(decl.inputs(), meta);
            }

            String finalToolName = toolName;
            registry.register(new Definition(regName, desc,
                                             inputs, outputs, Portability.UNIVERSAL,
                                             (params, services) -> {
                                                 try {
                                                     Map<String, Object> result = toolInvoker.apply(finalToolName, params);
                                                     return Result.of(
                                                             result != null ? result : Map.of(),
                                                             Map.of("tool", finalToolName));
                                                 } catch (Exception ex) {
                                                     return Result.failed(
                                                             "MCP tool '" + finalToolName + "' failed: " + ex.getMessage());
                                                 }
                                             }, capability, Optional.empty(), absorb, Map.of(), domain));
        }
    }

    private static Map<String, Parameter> applyInputModifications(
            Map<String, Parameter> original, PluginMeta meta) {
        Map<String, Parameter> modified = new LinkedHashMap<>(original);

        Set<String> optionals = Set.of(meta.optionalParams());
        if (!optionals.isEmpty()) {
            for (String paramName : optionals) {
                Parameter p = modified.get(paramName);
                if (p != null) {
                    modified.put(paramName, new Parameter(
                            p.type(), false, p.defaultValue(),
                            p.allowedValues(), p.format(), p.description()));
                }
            }
        }

        if (!meta.subject().isEmpty() && modified.containsKey(meta.subject())) {
            Parameter subjectParam = modified.remove(meta.subject());
            Parameter required = new Parameter(
                    subjectParam.type(), true, subjectParam.defaultValue(),
                    subjectParam.allowedValues(), subjectParam.format(), subjectParam.description());
            Map<String, Parameter> reordered = new LinkedHashMap<>();
            reordered.put(meta.subject(), required);
            reordered.putAll(modified);
            return Collections.unmodifiableMap(reordered);
        }

        return Collections.unmodifiableMap(modified);
    }
}
