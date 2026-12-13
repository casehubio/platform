package io.casehub.rule.language.admission;

import io.casehub.rule.language.ClauseChecker;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;
import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class TypeSubstitutionProbe {

    private static final Set<SlotType> THING_SLOT_TYPES = Set.of(SlotType.THING, SlotType.NAME);
    private static final Set<String> VOWELS = Set.of("a", "e", "i", "o", "u");

    private TypeSubstitutionProbe() {}

    public static Optional<AdmissionCheckResult.Refused> check(
            Variation variation, Clause originTree, ClauseChecker checker, ModelDescriptor model) {
        if (variation.origin() == null || originTree == null) {
            return Optional.empty();
        }
        if (!hasThingSlots(variation)) {
            return Optional.empty();
        }

        Set<String> literalWords = collectLiteralWords(variation);
        Set<String> originRelations = collectRelations(originTree);
        TypeId rootTypeId = extractRootType(originTree);
        TypeDescriptor rootTd = rootTypeId != null ? model.type(rootTypeId.name()) : null;

        String originLower = variation.origin().toLowerCase();
        String[] tokens = variation.origin().split("\\s+");

        for (TypeDescriptor td : model.allTypes()) {
            String word = td.word();
            String plural = td.pluralWord();
            if (!originLower.contains(word) && !originLower.contains(plural)) {
                continue;
            }
            if (literalWords.contains(word) || literalWords.contains(plural)) {
                continue;
            }

            boolean isRootType = rootTd != null && td.name().equals(rootTd.name());
            boolean isSingular = containsWord(tokens, word);
            String matchedWord = isSingular ? word : (containsWord(tokens, plural) ? plural : null);
            if (matchedWord == null) {
                continue;
            }

            for (TypeDescriptor other : model.allTypes()) {
                if (other.name().equals(td.name())) {
                    continue;
                }

                String replacement = isSingular ? other.word() : other.pluralWord();
                String modified = replaceWord(tokens, matchedWord, replacement);

                TypeDescriptor checkRoot;
                if (isRootType) {
                    checkRoot = other;
                } else {
                    checkRoot = rootTd;
                }
                if (checkRoot == null) {
                    continue;
                }

                ClauseResult result = checker.check(modified, checkRoot);
                if (result instanceof ClauseResult.Accepted accepted) {
                    Set<String> newRelations = collectRelations(accepted.tree());
                    if (!originRelations.equals(newRelations)) {
                        return Optional.of(new AdmissionCheckResult.Refused(
                                "h",
                                "type substitution " + matchedWord + " → " + replacement
                                        + " changes relations from " + originRelations + " to " + newRelations,
                                List.of(matchedWord, replacement)));
                    }
                }
            }
        }

        return Optional.empty();
    }

    private static boolean hasThingSlots(Variation variation) {
        for (var slot : variation.slots()) {
            if (THING_SLOT_TYPES.contains(slot.type())) {
                return true;
            }
        }
        return false;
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

    private static boolean containsWord(String[] tokens, String word) {
        for (String token : tokens) {
            if (stripPunctuation(token).equalsIgnoreCase(word)) {
                return true;
            }
        }
        return false;
    }

    private static String replaceWord(String[] tokens, String target, String replacement) {
        String[] result = new String[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            if (stripPunctuation(tokens[i]).equalsIgnoreCase(target)) {
                String suffix = trailingPunctuation(tokens[i]);
                result[i] = replacement + suffix;
                if (i > 0) {
                    result[i - 1] = fixArticle(result[i - 1] != null ? result[i - 1] : tokens[i - 1], replacement);
                }
            } else if (result[i] == null) {
                result[i] = tokens[i];
            }
        }
        return String.join(" ", result);
    }

    private static String fixArticle(String article, String nextWord) {
        String lower = article.toLowerCase();
        boolean vowel = !nextWord.isEmpty() && VOWELS.contains(nextWord.substring(0, 1).toLowerCase());
        if (lower.equals("a") && vowel) return "an";
        if (lower.equals("an") && !vowel) return "a";
        return article;
    }

    private static String stripPunctuation(String token) {
        return token.replaceAll("[.,;:!?'\"()]+$", "").replaceAll("^['\"]", "");
    }

    private static String trailingPunctuation(String token) {
        int i = token.length();
        while (i > 0 && ".,;:!?'\"()".indexOf(token.charAt(i - 1)) >= 0) {
            i--;
        }
        return token.substring(i);
    }

    static Set<String> collectRelations(Clause clause) {
        Set<String> relations = new LinkedHashSet<>();
        collectRelationsFromClause(clause, relations);
        return relations;
    }

    private static void collectRelationsFromClause(Clause clause, Set<String> relations) {
        switch (clause) {
            case Clause.Exists e -> {
                relations.add(e.relation().name());
                collectRelationsFromThing(e.owner(), relations);
            }
            case Clause.State s -> collectRelationsFromThing(s.thing(), relations);
            case Clause.Compare c -> {
                collectRelationsFromValue(c.left(), relations);
                collectRelationsFromValue(c.right(), relations);
            }
            case Clause.Between b -> {
                collectRelationsFromValue(b.value(), relations);
                collectRelationsFromValue(b.low(), relations);
                collectRelationsFromValue(b.high(), relations);
            }
            case Clause.SameThing s -> {
                collectRelationsFromThing(s.a(), relations);
                collectRelationsFromThing(s.b(), relations);
            }
            case Clause.DateRelation d -> {
                collectRelationsFromValue(d.date(), relations);
                if (d.other() != null) {collectRelationsFromValue(d.other(), relations);}
            }
            case Clause.Change c -> collectRelationsFromThing(c.thing(), relations);
            case Clause.Not n -> collectRelationsFromClause(n.clause(), relations);
            case Clause.NameType ignored -> {}
            case Clause.DefinitionRef ignored -> {}
        }
    }

    private static void collectRelationsFromThing(Thing thing, Set<String> relations) {
        if (thing == null) return;
        switch (thing) {
            case Thing.Nav n -> {
                relations.add(n.relation().name());
                collectRelationsFromThing(n.from(), relations);
            }
            case Thing.Select s -> {
                relations.add(s.relation().name());
                collectRelationsFromThing(s.owner(), relations);
            }
            case Thing.Bound ignored -> {}
            case Thing.Named ignored -> {}
        }
    }

    private static void collectRelationsFromValue(Value value, Set<String> relations) {
        if (value == null) return;
        switch (value) {
            case Value.Prop p -> collectRelationsFromThing(p.thing(), relations);
            case Value.Aggregate a -> {
                relations.add(a.relation().name());
                collectRelationsFromThing(a.owner(), relations);
            }
            case Value.Times t -> collectRelationsFromValue(t.operand(), relations);
            default -> {}
        }
    }

    static TypeId extractRootType(Clause tree) {
        return switch (tree) {
            case Clause.State s -> s.property().owner();
            case Clause.Exists e -> e.relation().owner();
            case Clause.Compare c -> extractTypeFromValue(c.left());
            case Clause.Between b -> extractTypeFromValue(b.value());
            case Clause.SameThing s -> extractTypeFromThing(s.a());
            case Clause.DateRelation d -> extractTypeFromValue(d.date());
            case Clause.Change c -> extractTypeFromThing(c.thing());
            case Clause.Not n -> extractRootType(n.clause());
            case Clause.NameType nt -> nt.type();
            case Clause.DefinitionRef ignored -> null;
        };
    }

    private static TypeId extractTypeFromValue(Value value) {
        if (value == null) return null;
        return switch (value) {
            case Value.Prop p -> extractTypeFromThing(p.thing());
            case Value.Aggregate a -> extractTypeFromThing(a.owner());
            case Value.Times t -> extractTypeFromValue(t.operand());
            default -> null;
        };
    }

    private static TypeId extractTypeFromThing(Thing thing) {
        if (thing == null) return null;
        return switch (thing) {
            case Thing.Nav n -> n.relation().owner();
            case Thing.Select s -> s.relation().owner();
            case Thing.Named n -> n.type();
            case Thing.Bound ignored -> null;
        };
    }
}
