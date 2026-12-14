package io.casehub.platform.nlp.intent;

import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariableConstraintMapperTest {

    @Test
    void enumConstraintMapsToState() {
        var constraint = new VariableConstraint.EnumConstraint(
                Set.of("on", "off"), true, Map.of());
        assertEquals("STATE", VariableConstraintMapper.toSlotTypeName(constraint));
    }

    @Test
    void stringConstraintWithSlotTypeMetadata() {
        var constraint = new VariableConstraint.StringConstraint(
                true, Map.of("slotType", "MONEY"));
        assertEquals("MONEY", VariableConstraintMapper.toSlotTypeName(constraint));
    }

    @Test
    void stringConstraintWithoutMetadataDefaultsToAny() {
        var constraint = new VariableConstraint.StringConstraint(true, Map.of());
        assertEquals("ANY", VariableConstraintMapper.toSlotTypeName(constraint));
    }
}
