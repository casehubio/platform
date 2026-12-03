package io.casehub.yaml.step.catalog.scannertest;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Result;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Map;

@Plugin(value = "temporal-plugin", description = "Plugin with java.time parameters")
public record TemporalPlugin(@Required LocalDateTime dateTime,
                              @Required Instant instant,
                              @Required ZonedDateTime zonedDateTime,
                              @Required LocalTime time,
                              @Required Duration duration) {
    @Execute
    public Result run() {
        return Result.of(Map.of(
                "date-time", dateTime.toString(),
                "instant", instant.toString(),
                "zoned-date-time", zonedDateTime.toString(),
                "time", time.toString(),
                "duration", duration.toString()));
    }
}
