package io.casehub.yaml.step.plugin.interaction;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Result;

import java.util.LinkedHashMap;
import java.util.Map;

@Plugin(value = "request-intervention",
        description = "Requests human intervention when automated recovery fails")
public record RequestInterventionPlugin(
        @Required String summary,
        @Required String instructions,
        @Optional String severity) {

    public RequestInterventionPlugin {
        if (severity == null) severity = "medium";
    }

    @Execute
    public Result run(InterventionHandler handler) {
        InterventionHandler.InterventionResult outcome = handler.handle(summary, instructions, severity);
        if (outcome.resolved()) {
            Map<String, Object> output = new LinkedHashMap<>();
            output.put("resolved", true);
            if (outcome.notes() != null) output.put("notes", outcome.notes());
            return Result.of(output);
        }
        String reason = outcome.notes() != null ? outcome.notes() : "Intervention not resolved";
        return Result.failed(reason);
    }
}
