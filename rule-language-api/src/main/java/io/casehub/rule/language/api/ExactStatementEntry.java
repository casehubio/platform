package io.casehub.rule.language.api;

import io.casehub.rule.language.api.tree.Clause;

import java.util.List;
import java.util.Objects;

public record ExactStatementEntry(
        String canonicalKey,
        Clause tree,
        StatementKind kind,
        List<PlaceholderSlot> slots,
        String modelVersion,
        io.casehub.rule.language.api.variation.VariationSource source
) {
    public ExactStatementEntry {
        Objects.requireNonNull(canonicalKey, "canonicalKey");
        Objects.requireNonNull(tree, "tree");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(source, "source");
        slots = slots == null ? List.of() : List.copyOf(slots);
    }

    /**
     * Backward-compatible constructor — defaults to MANUAL source.
     */
    public ExactStatementEntry(String canonicalKey, Clause tree, StatementKind kind,
                               List<PlaceholderSlot> slots, String modelVersion) {
        this(canonicalKey, tree, kind, slots, modelVersion,
             io.casehub.rule.language.api.variation.VariationSource.MANUAL);
    }

    /**
     * Whether this entry requires approval before active matching.
     */
    public boolean isPending() {
        return source == io.casehub.rule.language.api.variation.VariationSource.GENERATED
               || source == io.casehub.rule.language.api.variation.VariationSource.TRANSFERRED;
    }

    public record PlaceholderSlot(int position, String type) {
        public PlaceholderSlot {
            Objects.requireNonNull(type, "type");
        }
    }
}
