package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Result;

import java.util.Map;

@Plugin(value = "config-check", description = "Checks that a configuration property exists and is non-empty",
        capability = "condition-probes")
public record ConfigCheckPlugin(
        @Required String property,
        @Optional String expectedValue) {

    @Execute
    public Result run() {
        String value = System.getProperty(property);
        if (value == null) {
            value = System.getenv(property);
        }
        if (value == null || value.isBlank()) {
            return Result.failed("Configuration property not set or empty: " + property);
        }
        if (expectedValue != null && !expectedValue.equals(value)) {
            return Result.failed("Configuration property '" + property
                                 + "' has value '" + value + "', expected '" + expectedValue + "'");
        }
        return Result.of(Map.of("satisfied", true, "value", value));
    }
}
