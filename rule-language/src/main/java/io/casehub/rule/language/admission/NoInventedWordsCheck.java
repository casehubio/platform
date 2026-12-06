package io.casehub.rule.language.admission;

import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.BindingTemplate;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.Variation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class NoInventedWordsCheck {

    private static final Set<String> PRONOUNS = Set.of(
            "he", "she", "his", "her", "its", "they", "their", "him", "them");
    private static final Set<String> ARTICLES = Set.of("a", "an", "the");

    private NoInventedWordsCheck() {}

    public static Optional<AdmissionCheckResult.Refused> check(Variation variation) {
        if (variation.bindings().isEmpty()) {
            return Optional.empty();
        }

        Set<String> patternWords = collectPatternWords(variation);
        List<String> invented = new ArrayList<>();

        for (var binding : variation.bindings().values()) {
            for (var elem : binding.elements()) {
                if (elem instanceof BindingTemplate.TemplateElement.FixedWord fw) {
                    String word = fw.word().toLowerCase();
                    if ((PRONOUNS.contains(word) || ARTICLES.contains(word))
                            && !patternWords.contains(word)) {
                        invented.add(fw.word());
                    }
                }

            }
        }

        if (invented.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new AdmissionCheckResult.Refused(
                "i", "binding introduces pronoun/article not in pattern: " + invented, invented));
    }

    private static Set<String> collectPatternWords(Variation variation) {
        Set<String> words = new HashSet<>();
        for (var elem : variation.pattern()) {
            switch (elem) {
                case PatternElement.Literal lit -> words.add(lit.word().toLowerCase());
                case PatternElement.Alternative alt -> {
                    for (var option : alt.options()) {
                        for (String w : option) words.add(w.toLowerCase());
                    }
                }
                case PatternElement.Optional opt -> {
                    for (String w : opt.words()) words.add(w.toLowerCase());
                }
                default -> {}
            }
        }
        return words;
    }
}
