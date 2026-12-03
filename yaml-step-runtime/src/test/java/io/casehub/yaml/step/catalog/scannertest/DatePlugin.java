package io.casehub.yaml.step.catalog.scannertest;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Result;

import java.time.LocalDate;
import java.util.Map;

@Plugin(value = "date-plugin", description = "Plugin with LocalDate parameter")
public record DatePlugin(@Required LocalDate date, @Required String label) {
    @Execute
    public Result run() {
        return Result.of(Map.of("formatted", date.toString(), "label", label));
    }
}
