package io.casehub.rule.language.api.variation;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record Variation(
        String id,
        String scope,
        String shapeId,
        List<PatternElement> pattern,
        List<SlotDefinition> slots,
        Map<String, BindingTemplate> bindings,
        String origin
) {
    public Variation {
        Objects.requireNonNull(id);
        Objects.requireNonNull(scope);
        Objects.requireNonNull(shapeId);
        pattern = List.copyOf(pattern);
        slots = List.copyOf(slots);
        bindings = Map.copyOf(bindings);
    }

    public record SlotDefinition(String name, SlotType type) {
        public SlotDefinition { Objects.requireNonNull(name); Objects.requireNonNull(type); }
    }
}
