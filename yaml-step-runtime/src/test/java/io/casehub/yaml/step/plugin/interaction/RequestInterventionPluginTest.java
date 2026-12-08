package io.casehub.yaml.step.plugin.interaction;

import io.casehub.yaml.plugin.api.Action;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.Result;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestInterventionPluginTest {

    @Test
    void succeedsWhenInterventionResolved() {
        InterventionHandler handler = (summary, instructions, severity) ->
                new InterventionHandler.InterventionResult(true, "Fixed manually");
        var services = new MapServiceRegistry().register(InterventionHandler.class, handler);
        Action action = loadAction();
        Result result = action.execute(
                Map.of("summary", "Registration failed", "instructions", "Verify the code"), services);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("resolved", true);
        assertThat(result.output()).containsEntry("notes", "Fixed manually");
    }

    @Test
    void failsWhenInterventionNotResolved() {
        InterventionHandler handler = (summary, instructions, severity) ->
                new InterventionHandler.InterventionResult(false, "Could not fix");
        var services = new MapServiceRegistry().register(InterventionHandler.class, handler);
        Action action = loadAction();
        Result result = action.execute(
                Map.of("summary", "Registration failed", "instructions", "Verify the code"), services);
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void passesSeverityToHandler() {
        var received = new String[1];
        InterventionHandler handler = (summary, instructions, severity) -> {
            received[0] = severity;
            return new InterventionHandler.InterventionResult(true, null);
        };
        var services = new MapServiceRegistry().register(InterventionHandler.class, handler);
        Action action = loadAction();
        action.execute(Map.of("summary", "Failure", "instructions", "Fix it", "severity", "high"), services);
        assertThat(received[0]).isEqualTo("high");
    }

    @Test
    void defaultsSeverityToMedium() {
        var received = new String[1];
        InterventionHandler handler = (summary, instructions, severity) -> {
            received[0] = severity;
            return new InterventionHandler.InterventionResult(true, null);
        };
        var services = new MapServiceRegistry().register(InterventionHandler.class, handler);
        Action action = loadAction();
        action.execute(Map.of("summary", "Failure", "instructions", "Fix it"), services);
        assertThat(received[0]).isEqualTo("medium");
    }

    @Test
    void failsWhenNoHandlerRegistered() {
        var services = new MapServiceRegistry();
        Action action = loadAction();
        assertThatThrownBy(() ->
                action.execute(Map.of("summary", "Failure", "instructions", "Fix it"), services))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static Action loadAction() {
        try {
            return (Action) Class.forName(
                    "io.casehub.yaml.step.plugin.interaction.RequestInterventionPluginAction")
                    .getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new AssertionError("APT-generated action not found: " + e, e);
        }
    }
}
