package io.casehub.platform.nlp;

import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TemplatePatternParser {

    private static final Pattern SLOT_PATTERN = Pattern.compile("\\{(\\w+)\\}");
    private static final Set<SlotType> UNCONSTRAINED = Set.of(
            SlotType.TEXT, SlotType.ANY, SlotType.NAME, SlotType.STATE,
            SlotType.THING, SlotType.PROPERTY, SlotType.VALUE);

    private TemplatePatternParser() {}

    public static ParsedTemplate parse(String canonical, String templatePattern,
                                        Map<String, String> fieldTypes) {
        List<PatternElement> elements = new ArrayList<>();
        Matcher matcher = SLOT_PATTERN.matcher(templatePattern);
        int lastEnd = 0;

        while (matcher.find()) {
            String before = templatePattern.substring(lastEnd, matcher.start()).trim();
            if (!before.isEmpty()) {
                for (String word : before.split("\\s+")) {
                    elements.add(new PatternElement.Literal(word));
                }
            }
            String slotName = matcher.group(1);
            SlotType type = resolveSlotType(slotName, fieldTypes);
            elements.add(new PatternElement.Slot(slotName, type));
            lastEnd = matcher.end();
        }

        String trailing = templatePattern.substring(lastEnd).trim();
        if (!trailing.isEmpty()) {
            for (String word : trailing.split("\\s+")) {
                elements.add(new PatternElement.Literal(word));
            }
        }

        return new ParsedTemplate(canonical, templatePattern, elements);
    }

    public static int countFixedWords(List<PatternElement> elements) {
        return (int) elements.stream()
                .filter(e -> e instanceof PatternElement.Literal)
                .count();
    }

    public static boolean hasAdjacentUnconstrainedSlots(List<PatternElement> elements) {
        for (int i = 0; i < elements.size() - 1; i++) {
            if (elements.get(i) instanceof PatternElement.Slot s1
                    && elements.get(i + 1) instanceof PatternElement.Slot s2
                    && UNCONSTRAINED.contains(s1.type())
                    && UNCONSTRAINED.contains(s2.type())) {
                return true;
            }
        }
        return false;
    }

    private static SlotType resolveSlotType(String slotName,
                                             Map<String, String> fieldTypes) {
        String typeName = fieldTypes.get(slotName);
        if (typeName == null) return SlotType.ANY;
        try {
            return SlotType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            return SlotType.ANY;
        }
    }
}
