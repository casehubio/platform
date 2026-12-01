package io.casehub.rule.language.api;

import java.util.List;

/**
 * A diagnostic explaining why a clause was rejected.
 *
 * @param reason       the kind of failure
 * @param token        the token or phrase that caused the failure
 * @param nearest      the nearest accepted value or word (for VALUE_NOT_FOUND), or null
 * @param available    the available values or words (comma-separated), or null
 * @param suggestion   a suggested rewrite, or null; never removes or changes a critical word
 * @param exampleLines accepted example lines from nearest shape matches, or empty
 */
public record Diagnostic(
        Reason reason,
        String token,
        String nearest,
        String available,
        String suggestion,
        List<String> exampleLines
) {
    public Diagnostic {
        exampleLines = exampleLines == null ? List.of() : List.copyOf(exampleLines);
    }

    public Diagnostic(Reason reason, String token, String nearest, String available, String suggestion) {
        this(reason, token, nearest, available, suggestion, List.of());
    }

    /**
     * Why a clause was rejected.
     */
    public enum Reason {
        /**
         * A word in the clause is not in the lexicon, the critical-word list, or the glue list.
         */
        UNKNOWN_WORD,
        /**
         * A word is known but belongs to a different type than expected.
         */
        TYPE_MISMATCH,
        /**
         * A value is not among the property's declared enum values.
         */
        VALUE_NOT_FOUND,
        /**
         * Singular/plural mismatch (e.g. "3 invoice" instead of "3 invoices").
         */
        AGREEMENT_MISMATCH,
        /**
         * Tense or modality that the word classes do not accept (e.g. "was overdue", "might exceed").
         */
        TENSE_OR_MODALITY,
        /**
         * No registered clause shape matched the input at all.
         */
        NO_SHAPE_MATCHED
    }
}
