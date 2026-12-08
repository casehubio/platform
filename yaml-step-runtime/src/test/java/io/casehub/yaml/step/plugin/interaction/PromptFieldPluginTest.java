package io.casehub.yaml.step.plugin.interaction;

import io.casehub.yaml.plugin.api.Action;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.Result;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PromptFieldPluginTest {

    @Test
    void returnsPromptedValue() {
        FieldPrompter prompter = (field, prompt, def) -> "+1234567890";
        var services = new MapServiceRegistry().register(FieldPrompter.class, prompter);
        Action action = loadAction();
        Result result = action.execute(
                Map.of("field", "phoneNumber", "prompt", "Enter phone number"), services);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("phoneNumber", "+1234567890");
    }

    @Test
    void passesDefaultValueToPrompter() {
        var received           = new String[1];
        FieldPrompter prompter = (field, prompt, def) -> {
            received[0] = def;
            return "value";
        };
        var services           = new MapServiceRegistry().register(FieldPrompter.class, prompter);
        Action action          = loadAction();
        action.execute(Map.of("field", "name", "prompt", "Name?", "default-value", "Alice"), services);
        assertThat(received[0]).isEqualTo("Alice");
    }

    @Test
    void failsWhenValidationDoesNotMatch() {
        FieldPrompter prompter = (field, prompt, def) -> "invalid";
        var services = new MapServiceRegistry().register(FieldPrompter.class, prompter);
        Action action = loadAction();
        Result result = action.execute(
                Map.of("field", "phone", "prompt", "Phone?", "validation", "^\\+\\d+$"), services);
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void passesWhenValidationMatches() {
        FieldPrompter prompter = (field, prompt, def) -> "+1234567890";
        var services = new MapServiceRegistry().register(FieldPrompter.class, prompter);
        Action action = loadAction();
        Result result = action.execute(
                Map.of("field", "phone", "prompt", "Phone?", "validation", "^\\+\\d+$"), services);
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void failsWhenNoPrompterRegistered() {
        var services = new MapServiceRegistry();
        Action action = loadAction();
        assertThatThrownBy(() ->
                action.execute(Map.of("field", "phone", "prompt", "Phone?"), services))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static Action loadAction() {
        try {
            return (Action) Class.forName(
                    "io.casehub.yaml.step.plugin.interaction.PromptFieldPluginAction")
                    .getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new AssertionError("APT-generated action not found: " + e, e);
        }
    }
}
