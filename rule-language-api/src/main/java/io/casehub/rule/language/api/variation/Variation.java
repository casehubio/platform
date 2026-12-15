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
        String origin,
        VariationSource source
) {
    public Variation {
        Objects.requireNonNull(id);
        Objects.requireNonNull(scope);
        Objects.requireNonNull(shapeId);
        Objects.requireNonNull(source);
        pattern = List.copyOf(pattern);
        slots = List.copyOf(slots);
        bindings = Map.copyOf(bindings);
    }

    /**
     * Convenience constructor for backward compatibility — defaults to MANUAL source.
     */
    public Variation(String id, String scope, String shapeId,
                     List<PatternElement> pattern, List<SlotDefinition> slots,
                     Map<String, BindingTemplate> bindings, String origin) {
        this(id, scope, shapeId, pattern, slots, bindings, origin, VariationSource.MANUAL);
    }

    /**
     * Whether this variation requires approval before entering the active corpus.
     */
    public boolean isPending() {
        return source == VariationSource.GENERATED || source == VariationSource.TRANSFERRED;
    }

    public record SlotDefinition(String name, SlotType type) {
        public SlotDefinition {
                                  Objects.requireNonNull(name);
                                  Objects.requireNonNull(type);
                              }
    }
}
