package io.casehub.yaml.step.catalog;

import io.casehub.plugin.manifest.*;
import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.Parameter;
import io.casehub.yaml.plugin.api.ParameterType;
import io.casehub.yaml.plugin.api.PluginRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.*;

@ApplicationScoped
public class StepCapabilityPublisher implements CapabilityPublisher {

    private final PluginRegistry registry;

    @Inject
    public StepCapabilityPublisher(PluginRegistry registry) {
        this.registry = registry;
    }

    @Override
    public List<PluginManifest> discover() {
        return registry.availableActions().stream()
            .map(registry::resolve)
            .flatMap(java.util.Optional::stream)
            .map(this::toManifest)
            .toList();
    }

    private PluginManifest toManifest(Definition def) {
        List<String> tags = new ArrayList<>();
        if (def.capability() != null && !def.capability().isBlank()
                && !"steps".equals(def.capability())) {
            tags.add("capability:" + def.capability());
        }
        if (def.domain() != null && !def.domain().isBlank()) {
            tags.add("domain:" + def.domain());
        }

        return new PluginManifest(
            new PluginIdentity(def.name(), "0", null),
            new PluginCapabilities(
                List.of(new Capability("step.primitive", def.name(), null)),
                List.of()),
            new PluginDiscoverability(
                def.description(), List.of(), tags,
                schemaFromParams(def.inputs()),
                schemaFromParams(def.outputs())),
            new PluginContent(ContentMode.REFERENCED, "java-plugin", null),
            new PluginLifecycle(LifecycleStatus.ACTIVE, null));
    }

    private Map<String, Object> schemaFromParams(Map<String, Parameter> params) {
        if (params == null || params.isEmpty()) { return null; }
        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();
        for (var entry : params.entrySet()) {
            Map<String, Object> prop = new LinkedHashMap<>();
            prop.put("type", jsonSchemaType(entry.getValue().type()));
            if (entry.getValue().description() != null) {
                prop.put("description", entry.getValue().description());
            }
            properties.put(entry.getKey(), prop);
            if (entry.getValue().required()) {
                required.add(entry.getKey());
            }
        }
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        if (!required.isEmpty()) { schema.put("required", required); }
        return schema;
    }

    private static String jsonSchemaType(ParameterType type) {
        return switch (type) {
            case STRING, EXPRESSION -> "string";
            case INTEGER -> "integer";
            case NUMBER -> "number";
            case BOOLEAN -> "boolean";
            case OBJECT -> "object";
            case ARRAY -> "array";
        };
    }
}
