package io.casehub.yaml.step.runner;

import java.util.Map;

public sealed interface WaitResult {
    record Completed(Map<String, Object> payload) implements WaitResult {
        public Completed {
            payload = payload != null ? Map.copyOf(payload) : Map.of();
        }
    }

    record TimedOut(String name) implements WaitResult {}

    record Cancelled(String name, String reason) implements WaitResult {}
}
