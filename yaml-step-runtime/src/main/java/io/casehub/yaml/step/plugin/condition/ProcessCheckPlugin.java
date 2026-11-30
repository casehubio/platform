package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Result;

import java.util.Map;

@Plugin(value = "process-check", description = "Checks that a named process is running",
        capability = "condition-probes")
public record ProcessCheckPlugin(
        @Required String name) {

    @Execute
    public Result run() {
        boolean found = ProcessHandle.allProcesses()
                .filter(ProcessHandle::isAlive)
                .anyMatch(ph -> ph.info().command()
                        .map(cmd -> cmd.contains(name))
                        .orElse(false));
        if (found) {
            return Result.of(Map.of("satisfied", true, "process", name));
        }
        return Result.failed("No running process found matching: " + name);
    }
}
