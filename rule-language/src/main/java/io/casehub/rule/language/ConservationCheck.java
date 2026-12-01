package io.casehub.rule.language;

import java.util.*;

public final class ConservationCheck {

    private static final Set<String> CRITICAL_WORDS = Set.of(
            "not", "no", "never", "none", "without",
            "over", "under", "at least", "at most", "exactly", "between",
            "before", "after", "within", "ago",
            "drops", "falls", "rises", "becomes",
            "and", "or"
    );

    private ConservationCheck() {}

    public static List<String> check(String original, String rewritten) {
        var violations = new ArrayList<String>();
        var originalWords = tokenize(original);
        var rewrittenWords = tokenize(rewritten);

        for (String critical : CRITICAL_WORDS) {
            boolean inOriginal = containsPhrase(originalWords, critical);
            boolean inRewritten = containsPhrase(rewrittenWords, critical);

            if (inOriginal && !inRewritten) {
                violations.add("Critical word '" + critical + "' was dropped");
            }
            if (!inOriginal && inRewritten) {
                violations.add("Critical word '" + critical + "' was added");
            }
        }

        if (original.startsWith("not:") && !rewritten.startsWith("not:")) {
            if (!violations.stream().anyMatch(v -> v.contains("'not'"))) {
                violations.add("Negation prefix 'not:' was dropped");
            }
        }

        return violations;
    }

    private static List<String> tokenize(String text) {
        return Arrays.asList(text.toLowerCase().split("\\s+"));
    }

    private static boolean containsPhrase(List<String> words, String phrase) {
        var phraseWords = phrase.split("\\s+");
        if (phraseWords.length == 1) {
            return words.contains(phraseWords[0]);
        }
        for (int i = 0; i <= words.size() - phraseWords.length; i++) {
            boolean match = true;
            for (int j = 0; j < phraseWords.length; j++) {
                if (!words.get(i + j).equals(phraseWords[j])) {
                    match = false;
                    break;
                }
            }
            if (match) return true;
        }
        return false;
    }
}
