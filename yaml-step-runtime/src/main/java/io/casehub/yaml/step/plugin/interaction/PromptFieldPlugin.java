package io.casehub.yaml.step.plugin.interaction;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Result;

import java.util.Map;
import java.util.regex.Pattern;

@Plugin(value = "prompt-field", description = "Prompts for user input and returns the value")
public record PromptFieldPlugin(
        @Required String field,
        @Required String prompt,
        @Optional String defaultValue,
        @Optional String validation) {

    @Execute
    public Result run(FieldPrompter prompter) {
        String value = prompter.prompt(field, prompt, defaultValue);
        if (value == null || value.isBlank()) {
            return Result.failed("No value provided for field: " + field);
        }
        if (validation != null && !Pattern.matches(validation, value)) {
            return Result.failed("Value '" + value + "' does not match validation pattern: " + validation);
        }
        return Result.of(Map.of(field, value));
    }
}
