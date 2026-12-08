package io.casehub.yaml.step.plugin.interaction;

@FunctionalInterface
public interface FieldPrompter {
    String prompt(String field, String displayPrompt, String defaultValue);
}
