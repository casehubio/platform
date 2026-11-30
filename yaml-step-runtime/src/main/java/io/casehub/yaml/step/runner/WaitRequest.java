package io.casehub.yaml.step.runner;

import java.time.Duration;
import java.util.Map;

public record WaitRequest(String name, String description,
                          Map<String, Object> context, Duration timeout) {
    public WaitRequest {
        context = context != null ? Map.copyOf(context) : Map.of();
    }
}
