package io.casehub.rule.language.api;

import java.util.List;
import java.util.Objects;

/**
 * A property of a type in the data model.
 *
 * @param memberId    stable identity of this property
 * @param words       the words derived from the identifier (e.g. ["credit", "score"])
 * @param valueKind   what kind of value this property holds
 * @param elementType for LIST properties, the element type name; null otherwise
 * @param currency    for MONEY properties, the currency code; null otherwise
 * @param nullable    whether this property may be null at run time
 * @param javaName    the Java getter name (e.g. "creditScore")
 * @param javaType    the fully qualified Java type (e.g. "java.math.BigDecimal")
 * @param enumValues  for ENUM properties, the declared values; empty otherwise
 */
public record PropertyDescriptor(
        MemberId memberId,
        List<String> words,
        ValueKind valueKind,
        String elementType,
        String currency,
        boolean nullable,
        String javaName,
        String javaType,
        List<EnumValueDescriptor> enumValues
) {
    public PropertyDescriptor {
        Objects.requireNonNull(memberId, "memberId");
        words = words == null ? List.of() : List.copyOf(words);
        Objects.requireNonNull(valueKind, "valueKind");
        enumValues = enumValues == null ? List.of() : List.copyOf(enumValues);
    }
}
