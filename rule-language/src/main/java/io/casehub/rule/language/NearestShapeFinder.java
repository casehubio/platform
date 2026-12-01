package io.casehub.rule.language;

import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.PropertyDescriptor;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.ValueKind;

import java.util.*;

public final class NearestShapeFinder {

    private NearestShapeFinder() {}

    public record ShapeMatch(String shapeKey, String pattern, int score) {}

    private static final Map<String, List<String>> SHAPE_PATTERNS = Map.ofEntries(
            Map.entry("GT", List.of("is over")),
            Map.entry("LT", List.of("is under")),
            Map.entry("GE", List.of("is at least")),
            Map.entry("LE", List.of("is at most")),
            Map.entry("EQ", List.of("is")),
            Map.entry("NE", List.of("is not")),
            Map.entry("BETWEEN", List.of("is between", "and")),
            Map.entry("HAS", List.of("has")),
            Map.entry("HAS_NO", List.of("has no")),
            Map.entry("HAS_GE", List.of("has at least")),
            Map.entry("HAS_LE", List.of("has at most")),
            Map.entry("HAD", List.of("has had")),
            Map.entry("HAD_NO", List.of("has had no")),
            Map.entry("AGO_GT", List.of("ago")),
            Map.entry("WITHIN_LAST", List.of("within the last")),
            Map.entry("BEFORE", List.of("is before")),
            Map.entry("AFTER", List.of("is after")),
            Map.entry("BECOMES", List.of("becomes")),
            Map.entry("DROPS_BELOW", List.of("drops below", "falls below")),
            Map.entry("RISES_ABOVE", List.of("rises above"))
    );

    public static List<ShapeMatch> find(String text, Lexicon lexicon) {
        String lower = text.toLowerCase();
        var matches = new ArrayList<ShapeMatch>();

        for (var entry : SHAPE_PATTERNS.entrySet()) {
            int score = 0;
            String bestPattern = "";
            for (var pattern : entry.getValue()) {
                if (lower.contains(pattern)) {
                    int s = pattern.split("\\s+").length;
                    if (s > score) {
                        score = s;
                        bestPattern = pattern;
                    }
                }
            }
            if (score > 0) {
                matches.add(new ShapeMatch(entry.getKey(), bestPattern, score));
            }
        }

        matches.sort(Comparator.comparingInt(ShapeMatch::score).reversed());
        return matches;
    }

    public record TypedExample(String line, TypeDescriptor rootType) {}

    public static List<String> examplesFor(String shapeKey, ModelDescriptor descriptor, Lexicon lexicon) {
        return examplesWithTypes(shapeKey, descriptor, lexicon).stream()
                .map(TypedExample::line).collect(java.util.stream.Collectors.toList());
    }

    public static List<TypedExample> examplesWithTypes(String shapeKey, ModelDescriptor descriptor, Lexicon lexicon) {
        var examples = new ArrayList<TypedExample>();

        for (var type : descriptor.allTypes()) {
            var props = descriptor.propertiesOf(type.name());
            for (var pd : props) {
                switch (shapeKey) {
                    case "GT" -> {
                        if (pd.valueKind() == ValueKind.MONEY) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is over $10,000", type));
                        } else if (pd.valueKind() == ValueKind.NUMBER) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is over 500", type));
                        }
                    }
                    case "EQ" -> {
                        if (pd.valueKind() == ValueKind.ENUM && !pd.enumValues().isEmpty()) {
                            var ev = pd.enumValues().get(0);
                            examples.add(new TypedExample("the " + type.word() + " is " + ev.word(), type));
                        }
                    }
                    default -> {}
                }
                if (!examples.isEmpty()) return examples;
            }
        }
        return examples;
    }
}
