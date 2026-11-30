package io.casehub.rule.language;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pre-tokenises a line of schema-like English into normalised tokens.
 * <p>
 * Protected literals (quoted text, money, numbers, percentages, ISO dates,
 * hyphenated terms) are kept as single tokens. The rest is lower-cased,
 * possessives are split ({@code invoice's} → {@code invoice}, {@code 's}),
 * trailing full stops are removed, and number+unit pairs are merged into
 * duration tokens ({@code 90 days}).
 * <p>
 * This is step 1 of the check procedure (spec §5).
 */
public final class PreTokeniser {

    private PreTokeniser() {}

    /** Literals that must stay as single tokens. */
    private static final Pattern PROTECTED = Pattern.compile(
            "\"[^\"]*\""                                                        // quoted text
            + "|(?<![\\p{L}\\d])\\d{4}-\\d{2}-\\d{2}(?![\\p{L}\\d])"           // ISO date
            + "|(?<![\\p{L}\\d])[$€£]?(?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d+)?%?(?![\\p{L}\\d])" // money, number, %
            + "|(?<![\\p{L}\\d-])[\\p{L}\\d]+(?:-[\\p{L}\\d]+)+(?![\\p{L}\\d-])"); // hyphenated

    /** Duration units that merge with a preceding number. */
    private static final Set<String> DURATION_UNITS = Set.of(
            "second", "seconds", "minute", "minutes", "hour", "hours",
            "day", "days", "week", "weeks", "month", "months", "year", "years");

    /**
     * Tokenise a line of schema-like English.
     *
     * @param line the raw input line
     * @return an unmodifiable list of normalised tokens
     */
    public static List<String> tokenise(String line) {
        if (line == null || line.isBlank()) return List.of();

        // Strip trailing full stop
        line = line.strip();
        if (line.endsWith(".") && !line.endsWith("..")) {
            line = line.substring(0, line.length() - 1).strip();
        }

        // Extract protected literals
        List<String> raw = new ArrayList<>();
        Matcher m = PROTECTED.matcher(line);
        int last = 0;
        while (m.find()) {
            splitWords(line, last, m.start(), raw);
            raw.add(m.group()); // keep literal as-is
            last = m.end();
        }
        splitWords(line, last, line.length(), raw);

        // Post-pass: merge durations, normalise case
        List<String> result = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            String tok = raw.get(i);

            // A single uppercase letter after a word is a label — keep uppercase
            if (tok.length() == 1 && Character.isUpperCase(tok.charAt(0)) && i > 0) {
                result.add(tok);
                continue;
            }

            // Protected literals (start with $, €, £, ", digit for dates, or contain hyphen) stay as-is
            if (isProtected(tok)) {
                result.add(tok);
                continue;
            }

            // Lower-case normal words
            String lower = tok.toLowerCase();

            // Handle possessive: "invoice's" → "invoice", "'s"
            if (lower.endsWith("'s")) {
                result.add(lower.substring(0, lower.length() - 2));
                result.add("'s");
                continue;
            }

            // Merge number + duration unit
            if (i + 1 < raw.size() && isNumeric(lower) && DURATION_UNITS.contains(raw.get(i + 1).toLowerCase())) {
                result.add(lower + " " + raw.get(i + 1).toLowerCase());
                i++; // skip the unit
                continue;
            }

            result.add(lower);
        }

        return Collections.unmodifiableList(result);
    }

    private static void splitWords(String text, int from, int to, List<String> out) {
        if (from >= to) return;
        String segment = text.substring(from, to);
        // Split on whitespace, keeping non-empty tokens
        for (String word : segment.split("\\s+")) {
            if (!word.isEmpty()) {
                out.add(word);
            }
        }
    }

    private static boolean isProtected(String tok) {
        if (tok.isEmpty()) return false;
        char c = tok.charAt(0);
        return c == '"' || c == '$' || c == '€' || c == '£'
                || (Character.isDigit(c) && tok.contains("-") && tok.length() == 10) // ISO date
                || (tok.contains("-") && tok.length() > 2 && !tok.startsWith("-")); // hyphenated
    }

    private static boolean isNumeric(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!Character.isDigit(c) && c != ',' && c != '.') return false;
        }
        return true;
    }
}
