package io.casehub.platform.nlp.intent;

import io.casehub.yaml.core.resolver.VariableConstraint;

public final class VariableConstraintMapper {

    private VariableConstraintMapper() {}

    public static String toSlotTypeName(VariableConstraint constraint) {
        return switch (constraint) {
            case VariableConstraint.EnumConstraint e -> "STATE";
            case VariableConstraint.StringConstraint s -> {
                String slotType = s.metadata().get("slotType");
                yield slotType != null ? slotType : "ANY";
            }
        };
    }
}
