package io.casehub.platform.api.playbook;

import java.time.Instant;
import java.util.Map;

public record ActiveInstance(
    String playbookName,
    String state,
    Instant startedAt,
    Map<String, String> context
) {
    public ActiveInstance {
        context = context != null ? Map.copyOf(context) : Map.of();
    }
}
