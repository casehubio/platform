package io.casehub.platform.nlp;

import io.casehub.rule.language.api.variation.PatternElement;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class TemplateMatcher {

    private TemplateMatcher() {}

    public static Optional<Map<String, String>> match(String input,
                                                       ParsedTemplate template) {
        String[] tokens = input.trim().split("\\s+");
        Map<String, String> extracted = new LinkedHashMap<>();
        int tokenIdx = 0;

        for (int elemIdx = 0; elemIdx < template.elements().size(); elemIdx++) {
            PatternElement element = template.elements().get(elemIdx);

            if (element instanceof PatternElement.Literal lit) {
                if (tokenIdx >= tokens.length) return Optional.empty();
                if (!tokens[tokenIdx].equalsIgnoreCase(lit.word())) return Optional.empty();
                tokenIdx++;
            } else if (element instanceof PatternElement.Slot slot) {
                if (tokenIdx >= tokens.length) return Optional.empty();
                String nextLiteral = findNextLiteral(template, elemIdx + 1);
                int endIdx;
                if (nextLiteral != null) {
                    endIdx = findLiteralPosition(tokens, tokenIdx, nextLiteral);
                    if (endIdx < 0) return Optional.empty();
                } else {
                    endIdx = tokens.length;
                }
                if (endIdx <= tokenIdx) return Optional.empty();
                String span = joinTokens(tokens, tokenIdx, endIdx);
                if (!SlotTypeValidator.validates(slot.type(), span)) return Optional.empty();
                extracted.put(slot.name(), span);
                tokenIdx = endIdx;
            }
        }

        if (tokenIdx != tokens.length) return Optional.empty();
        return Optional.of(Map.copyOf(extracted));
    }

    private static String findNextLiteral(ParsedTemplate template, int fromElemIdx) {
        for (int i = fromElemIdx; i < template.elements().size(); i++) {
            if (template.elements().get(i) instanceof PatternElement.Literal lit) {
                return lit.word();
            }
        }
        return null;
    }

    private static int findLiteralPosition(String[] tokens, int from, String literal) {
        for (int i = from; i < tokens.length; i++) {
            if (tokens[i].equalsIgnoreCase(literal)) return i;
        }
        return -1;
    }

    private static String joinTokens(String[] tokens, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (i > from) sb.append(' ');
            sb.append(tokens[i]);
        }
        return sb.toString();
    }
}
