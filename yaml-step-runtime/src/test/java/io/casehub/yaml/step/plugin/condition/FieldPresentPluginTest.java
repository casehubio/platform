package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.Result;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FieldPresentPluginTest {

    private final Definition definition = FieldPresentPlugin.definition();
    private final MapServiceRegistry services = new MapServiceRegistry();

    @Test
    void satisfiedWhenFieldPresent() {
        Result result = definition.action().execute(
                Map.of("field", "phoneNumber", "phoneNumber", "+1234567890"), services);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("satisfied", true);
        assertThat(result.output()).containsEntry("value", "+1234567890");
    }

    @Test
    void failsWhenFieldMissing() {
        Result result = definition.action().execute(
                Map.of("field", "phoneNumber"), services);
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void failsWhenFieldIsEmptyString() {
        Result result = definition.action().execute(
                Map.of("field", "phoneNumber", "phoneNumber", ""), services);
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void failsWhenFieldIsNull() {
        var params = new java.util.HashMap<String, Object>();
        params.put("field", "phoneNumber");
        params.put("phoneNumber", null);
        Result result = definition.action().execute(params, services);
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void definitionHasCorrectCapability() {
        assertThat(definition.capability()).isEqualTo("condition-probes");
    }
}
