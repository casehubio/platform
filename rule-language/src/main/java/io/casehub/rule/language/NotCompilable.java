package io.casehub.rule.language;

/**
 * Thrown when a clause tree cannot be compiled to a subscription filter.
 * <p>
 * Some clause kinds have no filter form by nature:
 * <ul>
 *   <li><b>Change clauses</b> ({@code becomes}, {@code drops below}) — a filter
 *       sees only the event's current state, not the previous value.</li>
 *   <li><b>Reverse navigation</b> — the related things are not in the event.</li>
 *   <li><b>Quantities over all things of a type</b> — a filter sees one event.</li>
 * </ul>
 * The {@link #reason()} explains which of these applies.
 */
public class NotCompilable extends RuntimeException {

    private final String reason;

    public NotCompilable(String reason) {
        super(reason);
        this.reason = reason;
    }

    /** Why this clause cannot be compiled to a filter. */
    public String reason() { return reason; }
}
