package io.casehub.rule.language.api;

import java.util.List;
import java.util.Objects;

/**
 * One value of an enum property.
 *
 * @param word         the word used in rules (e.g. "overdue")
 * @param aliases      alternative words that mean the same value (e.g. ["late"])
 * @param javaConstant the Java enum constant name (e.g. "OVERDUE")
 */
public record EnumValueDescriptor(
        String word,
        List<String> aliases,
        String javaConstant
) {
    public EnumValueDescriptor {
        Objects.requireNonNull(word, "word");
        aliases = aliases == null ? List.of() : List.copyOf(aliases);
        Objects.requireNonNull(javaConstant, "javaConstant");
    }
}
