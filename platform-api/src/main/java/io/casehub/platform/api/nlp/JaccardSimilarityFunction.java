package io.casehub.platform.api.nlp;

import java.util.HashSet;
import java.util.Set;

/**
 * Jaccard coefficient over shingle sets: {@code |A ∩ B| / |A ∪ B|}.
 *
 * <p>Two modes:
 * <ul>
 *   <li>{@link #wordLevel()} — shingles are whitespace-delimited words
 *   <li>{@link #charNgram(int)} — shingles are character n-grams of the given size
 * </ul>
 */
public final class JaccardSimilarityFunction implements SimilarityFunction {

    private final int charNgramSize;
    private final boolean wordMode;

    private JaccardSimilarityFunction(int charNgramSize, boolean wordMode) {
        this.charNgramSize = charNgramSize;
        this.wordMode = wordMode;
    }

    public static JaccardSimilarityFunction wordLevel() {
        return new JaccardSimilarityFunction(0, true);
    }

    public static JaccardSimilarityFunction charNgram(int size) {
        if (size < 1) throw new IllegalArgumentException("shingle size must be >= 1");
        return new JaccardSimilarityFunction(size, false);
    }

    @Override
    public double score(String a, String b) {
        Set<String> shinglesA = shingles(a);
        Set<String> shinglesB = shingles(b);

        if (shinglesA.isEmpty() && shinglesB.isEmpty()) return 1.0;
        if (shinglesA.isEmpty() || shinglesB.isEmpty()) return 0.0;

        Set<String> intersection = new HashSet<>(shinglesA);
        intersection.retainAll(shinglesB);

        Set<String> union = new HashSet<>(shinglesA);
        union.addAll(shinglesB);

        return (double) intersection.size() / union.size();
    }

    private Set<String> shingles(String text) {
        if (wordMode) {
            return wordShingles(text);
        }
        return charShingles(text);
    }

    private static Set<String> wordShingles(String text) {
        if (text.isEmpty()) return Set.of();
        String[] words = text.split("\\s+");
        Set<String> result = new HashSet<>(words.length);
        for (String w : words) {
            if (!w.isEmpty()) result.add(w);
        }
        return result;
    }

    private Set<String> charShingles(String text) {
        if (text.length() < charNgramSize) return Set.of();
        Set<String> result = new HashSet<>();
        for (int i = 0; i <= text.length() - charNgramSize; i++) {
            result.add(text.substring(i, i + charNgramSize));
        }
        return result;
    }
}
