package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Action;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.plugin.interaction.CapabilityResolver;
import org.junit.jupiter.api.Test;

import java.util.Map;

class CapabilityCheckPluginTest {

    @Test
    void satisfiedWhenCapabilityAvailable() {
        CapabilityResolver resolver = (cap, sub) -> "sms".equals(cap);
        var                services = new MapServiceRegistry().register(CapabilityResolver.class, resolver);
        Action             action   = loadAction();
        Result             result   = action.execute(Map.of("capability", "sms"), services);
        org.assertj.core.api.Assertions.assertThat(result.isSuccess()).isTrue();
        org.assertj.core.api.Assertions.assertThat(result.output()).containsEntry("satisfied", true);
    }

    @Test
    void failsWhenCapabilityUnavailable() {
        CapabilityResolver resolver = (cap, sub) -> false;
        var                services = new MapServiceRegistry().register(CapabilityResolver.class, resolver);
        Action             action   = loadAction();
        Result             result   = action.execute(Map.of("capability", "sms"), services);
        org.assertj.core.api.Assertions.assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void passesSubQualifier() {
        CapabilityResolver resolver = (cap, sub) -> "sms".equals(cap) && "receive".equals(sub);
        var                services = new MapServiceRegistry().register(CapabilityResolver.class, resolver);
        Action             action   = loadAction();
        Result             result   = action.execute(Map.of("capability", "sms", "sub", "receive"), services);
        org.assertj.core.api.Assertions.assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void failsWhenNoResolverRegistered() {
        var    services = new MapServiceRegistry();
        Action action   = loadAction();
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                                                                   action.execute(Map.of("capability", "sms"), services))
                                       .isInstanceOf(IllegalArgumentException.class);
    }

    private static Action loadAction() {
        try {
            return (Action) Class.forName(
                                         "io.casehub.yaml.step.plugin.condition.CapabilityCheckPluginAction")
                                 .getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new AssertionError("APT-generated action not found: " + e, e);
        }
    }
}
