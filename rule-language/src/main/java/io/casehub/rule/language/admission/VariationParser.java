package io.casehub.rule.language.admission;

import io.casehub.rule.language.api.variation.BindingTemplate;
import io.casehub.rule.language.api.variation.BindingTemplate.TemplateElement;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class VariationParser {

    private VariationParser() {}

    public static Variation parse(String block) {
        String[] lines = block.split("\n");
        String mainLine = lines[0].trim();

        String origin = null;
        for (int i = 1; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (trimmed.startsWith("origin:")) {
                origin = trimmed.substring("origin:".length()).trim();
            }
        }

        int colonPos = mainLine.indexOf(':');
        String header = mainLine.substring(0, colonPos).trim();
        String body = mainLine.substring(colonPos + 1).trim();

        String id = parseId(header);
        String scope = parseScope(header);
        String shapeId = parseShapeId(header);

        String patternText;
        Map<String, BindingTemplate> bindings;
        int bindingPos = body.indexOf("=>");
        if (bindingPos >= 0) {
            patternText = body.substring(0, bindingPos).trim();
            bindings = parseBindings(body.substring(bindingPos + 2).trim());
        } else {
            patternText = body;
            bindings = Map.of();
        }

        List<PatternElement> pattern = parsePattern(patternText);
        List<Variation.SlotDefinition> slots = extractSlots(pattern);

        return new Variation(id, scope, shapeId, pattern, slots, bindings, origin);
    }

    private static String parseId(String header) {
        int spacePos = header.indexOf(' ');
        return spacePos >= 0 ? header.substring(0, spacePos) : header;
    }

    private static String parseScope(String header) {
        int open = header.indexOf('[');
        int close = header.indexOf(']');
        if (open >= 0 && close > open) {
            return header.substring(open + 1, close);
        }
        return "*";
    }

    private static String parseShapeId(String header) {
        int close = header.indexOf(']');
        if (close >= 0) {
            return header.substring(close + 1).trim();
        }
        int spacePos = header.indexOf(' ');
        return spacePos >= 0 ? header.substring(spacePos + 1).trim() : header;
    }

    private static List<PatternElement> parsePattern(String text) {
        List<PatternElement> elements = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == ' ') {
                i++;
                continue;
            }
            if (c == '<') {
                int end = text.indexOf('>', i);
                String slotContent = text.substring(i + 1, end);
                String name;
                SlotType type;
                int colonIdx = slotContent.indexOf(':');
                if (colonIdx >= 0) {
                    name = slotContent.substring(0, colonIdx);
                    type = parseSlotType(slotContent.substring(colonIdx + 1));
                } else {
                    name = slotContent;
                    type = SlotType.ANY;
                }
                elements.add(new PatternElement.Slot(name, type));
                i = end + 1;
            } else if (c == '(') {
                int end = text.indexOf(')', i);
                String altContent = text.substring(i + 1, end);
                String[] options = altContent.split("\\|");
                List<List<String>> optionLists = new ArrayList<>();
                for (String opt : options) {
                    optionLists.add(List.of(opt.trim().split("\\s+")));
                }
                elements.add(new PatternElement.Alternative(optionLists));
                i = end + 1;
            } else if (c == '[') {
                int end = text.indexOf(']', i);
                String optContent = text.substring(i + 1, end).trim();
                elements.add(new PatternElement.Optional(List.of(optContent.split("\\s+"))));
                i = end + 1;
            } else if (c == '~') {
                int end = i + 1;
                while (end < text.length() && text.charAt(end) != ' ') end++;
                elements.add(new PatternElement.VerbForm(text.substring(i + 1, end)));
                i = end;
            } else {
                int end = i;
                while (end < text.length() && text.charAt(end) != ' ' && text.charAt(end) != '<'
                        && text.charAt(end) != '(' && text.charAt(end) != '[' && text.charAt(end) != '~') {
                    end++;
                }
                elements.add(new PatternElement.Literal(text.substring(i, end)));
                i = end;
            }
        }
        return elements;
    }

    private static SlotType parseSlotType(String typeStr) {
        return switch (typeStr.toLowerCase(Locale.ROOT)) {
            case "any" -> SlotType.ANY;
            case "thing" -> SlotType.THING;
            case "property" -> SlotType.PROPERTY;
            case "date" -> SlotType.DATE;
            case "value" -> SlotType.VALUE;
            case "number" -> SlotType.NUMBER;
            case "money" -> SlotType.MONEY;
            case "duration" -> SlotType.DURATION;
            case "text" -> SlotType.TEXT;
            case "state" -> SlotType.STATE;
            case "name" -> SlotType.NAME;
            default -> SlotType.ANY;
        };
    }

    private static Map<String, BindingTemplate> parseBindings(String bindingsText) {
        Map<String, BindingTemplate> result = new LinkedHashMap<>();
        String[] parts = bindingsText.split(";");
        for (String part : parts) {
            String trimmed = part.trim();
            int eqPos = trimmed.indexOf('=');
            if (eqPos < 0) continue;
            String role = trimmed.substring(0, eqPos).trim();
            String templateText = trimmed.substring(eqPos + 1).trim();
            result.put(role, parseTemplate(templateText));
        }
        return result;
    }

    private static BindingTemplate parseTemplate(String text) {
        List<TemplateElement> elements = new ArrayList<>();
        String[] tokens = text.split("\\s+");
        for (String token : tokens) {
            if (token.equals("'s")) {
                elements.add(new TemplateElement.Possessive());
            } else if (token.endsWith("'s") && token.startsWith("<")) {
                int closeAngle = token.indexOf('>');
                String inner = token.substring(1, closeAngle);
                elements.add(new TemplateElement.SlotRef(inner));
                elements.add(new TemplateElement.Possessive());
            } else if (token.startsWith("<") && token.endsWith(">")) {
                elements.add(new TemplateElement.SlotRef(token.substring(1, token.length() - 1)));
            } else {
                elements.add(new TemplateElement.FixedWord(token));
            }
        }
        return new BindingTemplate(elements);
    }

    private static List<Variation.SlotDefinition> extractSlots(List<PatternElement> pattern) {
        List<Variation.SlotDefinition> slots = new ArrayList<>();
        for (var elem : pattern) {
            if (elem instanceof PatternElement.Slot slot) {
                slots.add(new Variation.SlotDefinition(slot.name(), slot.type()));
            }
        }
        return slots;
    }
}
