package io.casehub.yaml.step.plugin.condition;

import io.casehub.platform.api.process.ProcessCommand;
import io.casehub.platform.api.process.ProcessExecutionException;
import io.casehub.platform.api.process.ProcessExecutor;
import io.casehub.platform.api.process.ProcessResult;
import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Result;

import java.util.Map;

@Plugin(value = "command-check", description = "Checks that a command exits with code 0",
        capability = "condition-probes")
public record CommandCheckPlugin(
        @Required String command,
        @Optional String timeout) {

    @Execute
    public Result run(ProcessExecutor executor) {
        try {
            ProcessCommand cmd = ProcessCommand.of(command.split("\\s+"));
            if (timeout != null) {
                cmd = cmd.timeout(io.casehub.yaml.core.orchestration.DurationParser.parseOrNull(timeout));
            }
            ProcessResult result = executor.execute(cmd);
            if (result.isSuccess()) {
                return Result.of(Map.of("satisfied", true, "exitCode", result.exitCode()));
            }
            return Result.failed("Command exited with code " + result.exitCode());
        } catch (ProcessExecutionException e) {
            return Result.failed("Command execution failed: " + e.getMessage());
        }
    }
}
