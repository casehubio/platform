package io.casehub.rule.language.admission;

import io.casehub.rule.language.ClauseChecker;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ExtendedMutationProbe {

    private static final Set<String> DURATION_UNITS = Set.of(
            "days", "weeks", "months", "years", "hours", "minutes",
            "day", "week", "month", "year", "hour", "minute");
    private static final Set<String> VOWELS = Set.of("a", "e", "i", "o", "u");
    private static final Pattern IN_BEFORE_DURATION = Pattern.compile(
            "\\bin\\s+(\\d+\\s+(?:days?|weeks?|months?|years?|hours?|minutes?))\\b",
            Pattern.CASE_INSENSITIVE);

    private ExtendedMutationProbe() {}

    public static Optional<AdmissionCheckResult.Refused> check(
            Variation variation, Clause originTree, ClauseChecker checker, ModelDescriptor model) {
        if (variation.origin() == null || originTree == null) {
            return Optional.empty();
        }

        Set<String> originRelations = TypeSubstitutionProbe.collectRelations(originTree);
        TypeId rootTypeId = TypeSubstitutionProbe.extractRootType(originTree);
        if (rootTypeId == null) {
            return Optional.empty();
        }
        TypeDescriptor rootTd = model.type(rootTypeId.name());
        if (rootTd == null) {
            return Optional.empty();
        }

        Set<String> literalWords = collectLiteralWords(variation);
        List<String> typeWordsInOrigin = findTypeWordsInOrigin(variation.origin(), model, literalWords);

        // Mutation 1: "the X" → "a X" — only when variation has DATE slots (targets W4)
        if (hasDateSlots(variation)) {
            for (String typeWord : typeWordsInOrigin) {
                String mutated = mutateArticle(variation.origin(), typeWord);
                if (mutated != null) {
                    var refused = checkMutant(mutated, rootTd, originRelations, checker, "the→a on " + typeWord);
                    if (refused.isPresent()) return refused;
                }
            }
        }

        // Mutation 2: "in" → "for" before duration units
        String inForMutated = mutateInToFor(variation.origin());
        if (inForMutated != null) {
            var refused = checkMutant(inForMutated, rootTd, originRelations, checker, "in→for");
            if (refused.isPresent()) return refused;
        }

        // Mutation 3: prepend "there is a <type>" introduction
        for (String typeWord : typeWordsInOrigin) {
            String article = startsWithVowel(typeWord) ? "an" : "a";
            String mutated = "there is " + article + " " + typeWord + " " + variation.origin();
            var refused = checkMutant(mutated, rootTd, originRelations, checker, "introduction of " + typeWord);
            if (refused.isPresent()) return refused;
        }

        return Optional.empty();
    }

    private static Optional<AdmissionCheckResult.Refused> checkMutant(
            String mutated, TypeDescriptor rootTd, Set<String> originRelations,
            ClauseChecker checker, String mutationDesc) {
        ClauseResult result = checker.check(mutated, rootTd);
        if (result instanceof ClauseResult.Accepted accepted) {
            Set<String> newRelations = TypeSubstitutionProbe.collectRelations(accepted.tree());
            if (originRelations.equals(newRelations)) {
                return Optional.of(new AdmissionCheckResult.Refused(
                        "k",
                        "mutation (" + mutationDesc + ") accepted with same tree: " + mutated,
                        List.of(mutated)));
            }
        }
        return Optional.empty();
    }

    private static boolean hasDateSlots(Variation variation) {
        for (var slot : variation.slots()) {
            if (slot.type() == SlotType.DATE) {return true;}
        }
        return false;
    }


    private static String mutateArticle(String origin, String typeWord) {
        String[] tokens = origin.split("\\s+");
        for (int i = 1; i < tokens.length; i++) {
            if (stripPunctuation(tokens[i]).equalsIgnoreCase(typeWord)) {
                String prev = tokens[i - 1].toLowerCase();
                if (prev.equals("the")) {
                    String[] result = tokens.clone();
                    result[i - 1] = startsWithVowel(typeWord) ? "an" : "a";
                    return String.join(" ", result);
                }
            }
        }
        return null;
    }

    private static String mutateInToFor(String origin) {
        Matcher m = IN_BEFORE_DURATION.matcher(origin);
        if (m.find()) {
            return origin.substring(0, m.start()) + "for " + m.group(1) + origin.substring(m.end());
        }
        return null;
    }

    private static List<String> findTypeWordsInOrigin(String origin, ModelDescriptor model, Set<String> literalWords) {
        List<String> found = new ArrayList<>();
        String[] tokens = origin.split("\\s+");
        for (String token : tokens) {
            String word = stripPunctuation(token).toLowerCase();
            if (literalWords.contains(word)) continue;
            for (TypeDescriptor td : model.allTypes()) {
                if (word.equals(td.word()) || word.equals(td.pluralWord())) {
                    found.add(word);
                    break;
                }
            }
        }
        return found;
    }

    private static Set<String> collectLiteralWords(Variation variation) {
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

    private static boolean startsWithVowel(String word) {
        return !word.isEmpty() && VOWELS.contains(word.substring(0, 1).toLowerCase());
    }

    private static String stripPunctuation(String token) {
        return token.replaceAll("[.,;:!?'\"()]+$", "").replaceAll("^['\"]", "");
    }
}
