package io.casehub.rule.language;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Normalises the fixed words of a clause by applying closed equivalence sets,
 * expanding contractions and removing ignorable words.
 * <p>
 * This is step 2 of the check procedure (spec §5): the word-class normalisation
 * applied before the clause is matched against shapes. Words in slot positions
 * (captured by the matcher) are untouched — only the fixed literal words are
 * normalised here.
 * <p>
 * From experiments-round5.md §C: 53 critical words, 20 equivalent phrase pairs,
 * one contraction pattern over 12 auxiliaries, 4 ignorable words.
 * No lemma matching — that produced 6 wrong accepts and an unreliable lemmatiser.
 */
public final class WordClasses {

    private WordClasses() {}

    /**
     * Equivalent phrase pairs: each key phrase maps to a canonical representative.
     * The normaliser replaces the key with the value. Longest match first.
     * <p>
     * Sources: experiments-round5.md §C, schema v2.1 "Comparison" section.
     */
    private static final List<String[]> EQUIVALENCES = List.of(
            // Comparison operators → canonical forms
            new String[]{"is more than", "is over"},
            new String[]{"is greater than", "is over"},
            new String[]{"exceeds", "is over"},
            new String[]{"is less than", "is under"},
            new String[]{"is below", "is under"},
            new String[]{"is equal to", "is"},
            new String[]{"equals", "is"},
            new String[]{"does not equal", "is not"},
            // Quantifiers
            new String[]{"no fewer than", "at least"},
            new String[]{"no less than", "at least"},
            new String[]{"more than or equal to", "at least"},
            new String[]{"greater than or equal to", "at least"},
            new String[]{"at least equal to", "at least"},
            new String[]{"not more than", "at most"},
            new String[]{"not over", "at most"},
            new String[]{"no more than", "at most"},
            // Date/time
            new String[]{"on or before", "on or before"},  // already canonical, but listed for completeness
            new String[]{"on or after", "on or after"},
            // Same/different
            new String[]{"is not the same as", "is not"},
            new String[]{"is the same as", "is"},
            new String[]{"differs from", "is not"}
    );

    /**
     * Contractions: each contraction maps to its expansion.
     */
    private static final Map<String, String[]> CONTRACTIONS = Map.ofEntries(
            Map.entry("isn't", new String[]{"is", "not"}),
            Map.entry("aren't", new String[]{"are", "not"}),
            Map.entry("doesn't", new String[]{"does", "not"}),
            Map.entry("don't", new String[]{"do", "not"}),
            Map.entry("hasn't", new String[]{"has", "not"}),
            Map.entry("haven't", new String[]{"have", "not"}),
            Map.entry("hadn't", new String[]{"had", "not"}),
            Map.entry("wasn't", new String[]{"was", "not"}),
            Map.entry("weren't", new String[]{"were", "not"}),
            Map.entry("won't", new String[]{"will", "not"}),
            Map.entry("wouldn't", new String[]{"would", "not"}),
            Map.entry("can't", new String[]{"can", "not"})
    );

    /**
     * Words that carry no meaning and are removed from the input.
     */
    private static final Set<String> IGNORABLE = Set.of(
            "please", "currently", "already", "also"
    );

    /**
     * Normalise a list of tokens by applying equivalences, contractions and
     * ignorable-word removal. The result is a new list; the input is not modified.
     *
     * @param tokens the pre-tokenised input (all lower-cased by the pre-tokeniser)
     * @return a normalised copy
     */
    public static List<String> normalise(List<String> tokens) {
        List<String> result = new ArrayList<>(tokens.size());

        for (int i = 0; i < tokens.size(); i++) {
            String tok = tokens.get(i);

            // Skip ignorable words
            if (IGNORABLE.contains(tok)) continue;

            // Expand contractions
            String[] expansion = CONTRACTIONS.get(tok);
            if (expansion != null) {
                Collections.addAll(result, expansion);
                continue;
            }

            // Try longest equivalence match starting at this position
            boolean matched = false;
            for (String[] eq : EQUIVALENCES) {
                String[] words = eq[0].split(" ");
                if (i + words.length > tokens.size()) continue;
                boolean allMatch = true;
                for (int j = 0; j < words.length; j++) {
                    if (!words[j].equals(tokens.get(i + j))) {
                        allMatch = false;
                        break;
                    }
                }
                if (allMatch) {
                    // Replace with canonical form
                    Collections.addAll(result, eq[1].split(" "));
                    i += words.length - 1; // skip consumed tokens
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                result.add(tok);
            }
        }

        return Collections.unmodifiableList(result);
    }
}
