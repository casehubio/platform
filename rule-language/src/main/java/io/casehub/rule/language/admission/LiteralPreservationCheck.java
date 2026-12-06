package io.casehub.rule.language.admission;

import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.BindingTemplate;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.Variation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class LiteralPreservationCheck {

    private LiteralPreservationCheck() {}

    public static Optional<AdmissionCheckResult.Refused> check(
            Variation variation, Lexicon lexicon, ModelDescriptor model) {
        if (variation.bindings().isEmpty()) {
            return Optional.empty();
        }

        Set<String> literalModelWords = collectLiteralModelWords(variation, lexicon);
        if (literalModelWords.isEmpty()) {
            return Optional.empty();
        }

        Set<String> bindingWords = collectBindingWords(variation);

        List<String> missing = new ArrayList<>();
        for (String word : literalModelWords) {
            if (!bindingWords.contains(word) && !namesModelType(word, model)) {
                missing.add(word);
            }
        }

        if (missing.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new AdmissionCheckResult.Refused(
                "g", "literal model word not preserved in binding: " + missing, missing));
    }

    private static Set<String> collectLiteralModelWords(Variation variation, Lexicon lexicon) {
        Set<String> words = new HashSet<>();
        for (var elem : variation.pattern()) {
            switch (elem) {
                case PatternElement.Literal lit -> {
                    String lower = lit.word().toLowerCase();
                    if (isModelLexiconWord(lower, lexicon)) words.add(lower);
                }
                case PatternElement.Alternative alt -> {
                    for (var option : alt.options()) {
                        for (String w : option) {
                            String lower = w.toLowerCase();
                            if (isModelLexiconWord(lower, lexicon)) words.add(lower);
                        }
                    }
                }
                case PatternElement.Optional opt -> {
                    for (String w : opt.words()) {
                        String lower = w.toLowerCase();
                        if (isModelLexiconWord(lower, lexicon)) words.add(lower);
                    }
                }
                default -> {}
            }
        }
        return words;
    }

    private static Set<String> collectBindingWords(Variation variation) {
        Set<String> words = new HashSet<>();
        for (var binding : variation.bindings().values()) {
            for (var elem : binding.elements()) {
                if (elem instanceof BindingTemplate.TemplateElement.FixedWord fw) {
                    words.add(fw.word().toLowerCase());
                }
            }
        }
        return words;
    }

    private static boolean isModelLexiconWord(String word, Lexicon lexicon) {
        return lexicon.isTypeWord(word) || lexicon.isPropertyPhrase(word) || lexicon.isEnumValue(word);
    }

    private static boolean namesModelType(String word, ModelDescriptor model) {
        return model.typeByWord(word) != null;
    }
}
