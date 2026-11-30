package io.casehub.rule.language.api;

import java.util.List;
import java.util.Objects;

/**
 * A type in the data model: an entity or an event.
 *
 * @param name         the Java type name (e.g. "Invoice")
 * @param word         the singular word used in rules (e.g. "invoice")
 * @param pluralWord   the plural word (e.g. "invoices")
 * @param isEvent      whether this type is an event type
 * @param eventClauses the event clause texts (e.g. "a login fails"); empty for non-events
 * @param javaClass    the fully qualified Java class name, or null if not Java-backed
 * @param javaName     the Java field/getter name, or null
 */
public record TypeDescriptor(
        String name,
        String word,
        String pluralWord,
        boolean isEvent,
        List<String> eventClauses,
        String javaClass,
        String javaName
) {
    public TypeDescriptor {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(word, "word");
        Objects.requireNonNull(pluralWord, "pluralWord");
        eventClauses = eventClauses == null ? List.of() : List.copyOf(eventClauses);
    }
}
