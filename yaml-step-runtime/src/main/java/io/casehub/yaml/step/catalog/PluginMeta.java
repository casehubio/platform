package io.casehub.yaml.step.catalog;

import io.casehub.yaml.plugin.api.Parameter;

import java.util.Map;

record PluginMeta(
        String name,
        String description,
        boolean absorb,
        String subject,
        String capabilityName,
        boolean exclude,
        String[] optionalParams,
        Map<String, Parameter> outputs) {

    PluginMeta {
        if (name == null) name = "";
        if (description == null) description = "";
        if (subject == null) subject = "";
        if (capabilityName == null) capabilityName = "";
        optionalParams = optionalParams == null ? new String[0] : optionalParams.clone();
        if (outputs == null) outputs = Map.of();
    }
}
