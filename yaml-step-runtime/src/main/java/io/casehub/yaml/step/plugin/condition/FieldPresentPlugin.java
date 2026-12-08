package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Action;
import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.ParameterType;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.plugin.api.ServiceRegistry;

import java.util.Map;

public class FieldPresentPlugin implements Action {

    public static Definition definition() {
        return Definition.of("field-present")
                .description("Checks that a field is set and non-empty")
                .capability("condition-probes")
                .input("field", ParameterType.STRING, true)
                .execute(new FieldPresentPlugin())
                .build();
    }

    @Override
    public Result execute(Map<String, Object> parameters, ServiceRegistry services) {
        String fieldName = (String) parameters.get("field");
        if (fieldName == null || fieldName.isBlank()) {
            return Result.failed("'field' parameter is required");
        }
        Object value = parameters.get(fieldName);
        if (value == null) {
            return Result.failed("Field '" + fieldName + "' is not set");
        }
        if (value instanceof String s && s.isBlank()) {
            return Result.failed("Field '" + fieldName + "' is empty");
        }
        return Result.of(Map.of("satisfied", true, "value", value));
    }
}
