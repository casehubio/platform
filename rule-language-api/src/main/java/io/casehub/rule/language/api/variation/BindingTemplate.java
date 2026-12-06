package io.casehub.rule.language.api.variation;

import java.util.List;
import java.util.Objects;

public record BindingTemplate(List<TemplateElement> elements) {

    public BindingTemplate { elements = List.copyOf(elements); }

    public sealed interface TemplateElement {

        record SlotRef(String name) implements TemplateElement {
            public SlotRef { Objects.requireNonNull(name); }
        }

        record FixedWord(String word) implements TemplateElement {
            public FixedWord { Objects.requireNonNull(word); }
        }

        record Possessive() implements TemplateElement {}
    }
}
