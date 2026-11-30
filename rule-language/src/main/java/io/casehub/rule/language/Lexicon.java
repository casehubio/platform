package io.casehub.rule.language;

import java.util.*;
import java.util.stream.Collectors;

/**
 * The vocabulary of a data model: type words, property phrases, enum values.
 * <p>
 * Built by {@link LexiconBuilder} from a {@link io.casehub.rule.language.api.ModelDescriptor}.
 * The clause checker uses this to recognise words in input text and to
 * produce diagnostics for unrecognised words.
 */
public final class Lexicon {

    private final Set<String> typeWords;
    private final Set<String> propertyPhrases;
    private final Set<String> enumValues;
    // Key: "propertyJavaName:typeName" → set of enum value words
    private final Map<String, Set<String>> enumValuesByPropertyAndType;

    Lexicon(Set<String> typeWords,
            Set<String> propertyPhrases,
            Set<String> enumValues,
            Map<String, Set<String>> enumValuesByPropertyAndType) {
        this.typeWords = Set.copyOf(typeWords);
        this.propertyPhrases = Set.copyOf(propertyPhrases);
        this.enumValues = Set.copyOf(enumValues);
        this.enumValuesByPropertyAndType = Map.copyOf(enumValuesByPropertyAndType);
    }

    /** Whether this word is a known type (e.g. "customer", "invoice"). */
    public boolean isTypeWord(String word) {
        return typeWords.contains(word);
    }

    /** Whether this phrase is a known property (e.g. "credit score", "total"). */
    public boolean isPropertyPhrase(String phrase) {
        return propertyPhrases.contains(phrase);
    }

    /** Whether this word is a known enum value (e.g. "overdue", "active"). */
    public boolean isEnumValue(String word) {
        return enumValues.contains(word);
    }

    /** Whether this word is any known word in the lexicon (type, property word, or enum value). */
    public boolean isKnown(String word) {
        return typeWords.contains(word) || propertyPhrases.contains(word) || enumValues.contains(word)
                || allWords().contains(word);
    }

    /** The closest known word to the given word by Levenshtein distance, or null. */
    public String closest(String word) {
        var all = allWords();
        if (all.isEmpty()) return null;
        var result = closest(word, all, 1);
        return result.isEmpty() ? null : result.get(0);
    }

    /** All individual words in the lexicon. */
    private Set<String> allWords() {
        Set<String> words = new HashSet<>(typeWords);
        for (String phrase : propertyPhrases) {
            for (String w : phrase.split(" ")) words.add(w);
        }
        words.addAll(enumValues);
        return words;
    }

    /**
     * The enum values for a property on a type.
     *
     * @param propertyJavaName the Java name of the property (e.g. "status")
     * @param typeName         the type name (e.g. "Invoice")
     * @return the set of value words, or null if not an enum property
     */
    public Set<String> enumValuesOf(String propertyJavaName, String typeName) {
        return enumValuesByPropertyAndType.get(propertyJavaName + ":" + typeName);
    }

    /**
     * Find the N closest words to the given word by Levenshtein distance.
     *
     * @param word       the input word (possibly misspelt)
     * @param candidates the candidates to compare against
     * @param n          how many to return
     * @return up to N candidates, ordered by increasing distance
     */
    public static List<String> closest(String word, Collection<String> candidates, int n) {
        record Scored(String w, int d) {}
        return candidates.stream()
                .map(c -> new Scored(c, levenshtein(word, c)))
                .sorted(Comparator.comparingInt(Scored::d))
                .limit(n)
                .map(Scored::w)
                .collect(Collectors.toList());
    }

    /**
     * Levenshtein edit distance between two strings.
     */
    static int levenshtein(String a, String b) {
        int m = a.length(), n = b.length();
        int[] prev = new int[n + 1];
        int[] curr = new int[n + 1];
        for (int j = 0; j <= n; j++) prev[j] = j;
        for (int i = 1; i <= m; i++) {
            curr[0] = i;
            for (int j = 1; j <= n; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            var tmp = prev; prev = curr; curr = tmp;
        }
        return prev[n];
    }
}
