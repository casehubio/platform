package io.casehub.rule.language;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits a Java identifier into lower-case words.
 * <p>
 * Handles camelCase ({@code creditScore} → {@code ["credit", "score"]})
 * and acronyms ({@code HTMLParser} → {@code ["html", "parser"]}).
 */
public final class IdentifierSplitter {

    private IdentifierSplitter() {}

    /**
     * Split a Java identifier into lower-case words.
     *
     * @param identifier a Java identifier (e.g. "creditScore", "HTMLParser")
     * @return the words in lower case (e.g. ["credit", "score"], ["html", "parser"])
     */
    public static List<String> split(String identifier) {
        if (identifier == null || identifier.isEmpty()) {
            return List.of();
        }

        var words = new ArrayList<String>();
        int start = 0;

        for (int i = 1; i < identifier.length(); i++) {
            char c = identifier.charAt(i);
            char prev = identifier.charAt(i - 1);

            if (Character.isUpperCase(c)) {
                if (Character.isLowerCase(prev)) {
                    // camelCase boundary: "credit|Score"
                    words.add(identifier.substring(start, i).toLowerCase());
                    start = i;
                } else if (i + 1 < identifier.length() && Character.isLowerCase(identifier.charAt(i + 1))) {
                    // End of acronym: "HTM|L|Parser" — the last upper-case letter
                    // starts a new word: "HTML" → split before the 'P'
                    // But we're at the boundary: prev is upper, current is upper,
                    // next is lower → split before current
                    words.add(identifier.substring(start, i).toLowerCase());
                    start = i;
                }
                // Otherwise: consecutive upper-case letters (still in acronym)
            }
        }

        // Add the last word
        words.add(identifier.substring(start).toLowerCase());
        return List.copyOf(words);
    }
}
