package io.casehub.rule.language.api.variation;

import java.util.List;
import java.util.Objects;

public sealed interface PatternElement {

    record Literal(String word) implements PatternElement {
        public Literal { Objects.requireNonNull(word); }
    }

    record Slot(String name, SlotType type) implements PatternElement {
        public Slot { Objects.requireNonNull(name); Objects.requireNonNull(type); }
    }

    record Alternative(List<List<String>> options) implements PatternElement {
        public Alternative {
            Objects.requireNonNull(options);
            options = options.stream()
                    .map(List::copyOf)
                    .toList();
        }
    }

    record Optional(List<String> words) implements PatternElement {
        public Optional { words = List.copyOf(words); }
    }

    record VerbForm(String base) implements PatternElement {
        public VerbForm { Objects.requireNonNull(base); }
    }
}
