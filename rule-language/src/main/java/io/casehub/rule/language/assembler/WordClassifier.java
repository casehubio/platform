package io.casehub.rule.language.assembler;

import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.api.ModelDescriptor;

import java.util.Set;

public final class WordClassifier {

    private static final Set<String> CRITICAL_WORDS = Set.of(
            "not", "no", "never", "none", "without",
            "over", "under", "at", "least", "most", "exactly", "between",
            "before", "after", "within", "ago",
            "drops", "falls", "rises", "becomes",
            "same", "different"
    );

    private static final Set<String> GLUE_WORDS = Set.of(
            "the", "a", "an", "is", "are", "has", "have", "had",
            "of", "than", "to", "its", "their", "with", "that", "which",
            "in", "on", "for", "was", "and", "or", "other"
    );
    private static final Set<String> DURATION_UNITS = Set.of(
            "days", "weeks", "months", "years", "hours", "minutes",
            "day", "week", "month", "year", "hour", "minute");


    private WordClassifier() {}

    public static WordCategory classify(String word, Lexicon lexicon, ModelDescriptor model) {
        String lower = word.toLowerCase();

        if (GLUE_WORDS.contains(lower)) return WordCategory.GLUE;
        if (CRITICAL_WORDS.contains(lower)) return WordCategory.CRITICAL;
        if (lexicon.isTypeWord(lower)) return WordCategory.MODEL;
        if (lexicon.isPropertyPhrase(lower)) return WordCategory.MODEL;
        if (lexicon.isEnumValue(lower)) return WordCategory.MODEL;

        if (isLiteral(word)) return WordCategory.LITERAL;

        return WordCategory.UNKNOWN;
    }

    public static WordCategory classifyInContext(String[] words, int index, Lexicon lexicon, ModelDescriptor model) {
        String word = words[index];
        if (word.equalsIgnoreCase("for") && isDurationContext(words, index)) {
            return WordCategory.ASPECT;
        }
        return classify(word, lexicon, model);
    }

    private static boolean isDurationContext(String[] words, int forIndex) {
        if (forIndex + 1 >= words.length) {return false;}
        String next = words[forIndex + 1].toLowerCase();
        if (DURATION_UNITS.contains(next)) {return true;}
        if (forIndex + 2 < words.length && isNumeric(next)) {
            return DURATION_UNITS.contains(words[forIndex + 2].toLowerCase());
        }
        return false;
    }

    private static boolean isNumeric(String s) {
        try {
            Double.parseDouble(s.replace(",", ""));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }


    private static boolean isLiteral(String word) {
        if (word.startsWith("$") || word.startsWith("£") || word.startsWith("€")) {
            return word.length() > 1;
        }
        try {
            Double.parseDouble(word.replace(",", ""));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
