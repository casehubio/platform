package io.casehub.yaml.step.plugin.interaction;

public interface InterventionHandler {
    InterventionResult handle(String summary, String instructions, String severity);

    record InterventionResult(boolean resolved, String notes) {}
}
