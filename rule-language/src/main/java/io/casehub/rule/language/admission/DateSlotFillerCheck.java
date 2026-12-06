package io.casehub.rule.language.admission;

import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class DateSlotFillerCheck {

    private static final Set<String> INDEFINITE_ARTICLES = Set.of("a", "an");

    private DateSlotFillerCheck() {}

    public static Optional<AdmissionCheckResult.Refused> check(
            Variation variation, ModelDescriptor model) {
        if (variation.origin() == null) return Optional.empty();
        if (!hasDateSlots(variation)) return Optional.empty();

        Set<String> typeWords = collectTypeWords(model);

        List<SlotSegment> segments = segmentByPattern(variation);
        String[] originTokens = variation.origin().toLowerCase().split("\\s+");

        for (SlotSegment segment : segments) {
            if (!segment.hasDateSlot) continue;

            String fillerText = extractFillerText(originTokens, segment, variation);
            if (fillerText == null || fillerText.isBlank()) continue;

            if (isIndefiniteThing(fillerText, typeWords)) {
                return Optional.of(new AdmissionCheckResult.Refused(
                        "d",
                        "DATE slot filled with indefinite thing: " + fillerText,
                        List.of(fillerText)));
            }
        }

        return Optional.empty();
    }

    private static boolean hasDateSlots(Variation variation) {
        for (var slot : variation.slots()) {
            if (slot.type() == SlotType.DATE) return true;
        }
        return false;
    }

    private static boolean isIndefiniteThing(String filler, Set<String> typeWords) {
        String[] words = filler.trim().split("\\s+");
        if (words.length < 2) return false;
        if (!INDEFINITE_ARTICLES.contains(words[0])) return false;
        return typeWords.contains(words[1]) && words.length == 2;
    }

    private static Set<String> collectTypeWords(ModelDescriptor model) {
        Set<String> words = new HashSet<>();
        for (TypeDescriptor td : model.allTypes()) {
            words.add(td.word());
            words.add(td.pluralWord());
        }
        return words;
    }

    record SlotSegment(int startLiteralIndex, int endLiteralIndex, boolean hasDateSlot) {}

    private static List<SlotSegment> segmentByPattern(Variation variation) {
        List<SlotSegment> segments = new ArrayList<>();
        List<PatternElement> pattern = variation.pattern();

        int literalCount = 0;
        boolean hasDateSlot = false;
        int segmentStart = 0;

        for (PatternElement elem : pattern) {
            if (elem instanceof PatternElement.Literal) {
                if (hasDateSlot) {
                    segments.add(new SlotSegment(segmentStart, literalCount, true));
                }
                hasDateSlot = false;
                literalCount++;
                segmentStart = literalCount;
            } else if (elem instanceof PatternElement.Slot slot) {
                if (slot.type() == SlotType.DATE) {
                    hasDateSlot = true;
                }
            }
        }
        if (hasDateSlot) {
            segments.add(new SlotSegment(segmentStart, literalCount, true));
        }

        return segments;
    }

    private static String extractFillerText(String[] originTokens, SlotSegment segment, Variation variation) {
        List<String> literals = new ArrayList<>();
        for (PatternElement elem : variation.pattern()) {
            if (elem instanceof PatternElement.Literal lit) {
                literals.add(lit.word().toLowerCase());
            }
        }

        int startToken = 0;
        if (segment.startLiteralIndex > 0) {
            startToken = findLiteralPosition(originTokens, literals.get(segment.startLiteralIndex - 1), 0);
            if (startToken < 0) return null;
            startToken++;
        }

        int endToken = originTokens.length;
        if (segment.endLiteralIndex < literals.size()) {
            endToken = findLiteralPosition(originTokens, literals.get(segment.endLiteralIndex), startToken);
            if (endToken < 0) return null;
        }

        if (startToken >= endToken) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = startToken; i < endToken; i++) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(originTokens[i]);
        }
        return sb.toString();
    }

    private static int findLiteralPosition(String[] tokens, String literal, int from) {
        for (int i = from; i < tokens.length; i++) {
            if (tokens[i].equals(literal)) return i;
        }
        return -1;
    }
}
