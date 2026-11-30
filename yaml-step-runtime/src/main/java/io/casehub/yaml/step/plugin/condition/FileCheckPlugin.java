package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Result;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@Plugin(value = "file-check", description = "Checks that a file or directory exists",
        capability = "condition-probes")
public record FileCheckPlugin(
        @Required String path,
        @Optional String type) {

    @Execute
    public Result run() {
        Path target = Path.of(path);
        boolean exists = Files.exists(target);
        if (!exists) {
            return Result.failed("Path does not exist: " + path);
        }
        if ("file".equalsIgnoreCase(type) && !Files.isRegularFile(target)) {
            return Result.failed("Path exists but is not a regular file: " + path);
        }
        if ("directory".equalsIgnoreCase(type) && !Files.isDirectory(target)) {
            return Result.failed("Path exists but is not a directory: " + path);
        }
        return Result.of(Map.of("satisfied", true,
                "isFile", Files.isRegularFile(target),
                "isDirectory", Files.isDirectory(target)));
    }
}
