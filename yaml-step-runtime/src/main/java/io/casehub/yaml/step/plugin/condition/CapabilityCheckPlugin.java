package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.plugin.interaction.CapabilityResolver;

import java.util.Map;

@Plugin(value = "capability-check", description = "Checks that a runtime capability is available",
        capability = "condition-probes")
public record CapabilityCheckPlugin(
        @Required String capability,
        @Optional String sub) {

    @Execute
    public Result run(CapabilityResolver resolver) {
        boolean available = resolver.hasCapability(capability, sub);
        if (available) {
            return Result.of(Map.of("satisfied", true));
        }
        String desc = sub != null ? capability + "/" + sub : capability;
        return Result.failed("Capability not available: " + desc);
    }
}
