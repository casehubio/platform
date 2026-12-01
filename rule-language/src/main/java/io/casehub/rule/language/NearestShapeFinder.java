package io.casehub.rule.language;

import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.RelationDescriptor;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.ValueKind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class NearestShapeFinder {

    private NearestShapeFinder() {}

    public record ShapeMatch(String shapeKey, String pattern, int score) {}

    private static final Map<String, List<String>> SHAPE_PATTERNS = Map.ofEntries(
            Map.entry("GT", List.of("is over", "exceeds", "is greater than", "is more than")),
            Map.entry("LT", List.of("is under", "is less than", "is below")),
            Map.entry("GE", List.of("is at least")),
            Map.entry("LE", List.of("is at most")),
            Map.entry("EQ", List.of("is")),
            Map.entry("NE", List.of("is not")),
            Map.entry("BETWEEN", List.of("is between", "and")),
            Map.entry("HAS", List.of("has")),
            Map.entry("HAS_NO", List.of("has no", "have no", "does not have", "doesn't have", "do not have")),
            Map.entry("HAS_GE", List.of("has at least", "have at least")),
            Map.entry("HAS_LE", List.of("has at most", "have at most")),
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
            var relations = descriptor.relationsOf(type.name()).stream()
                                      .filter(r -> r.direction() == RelationDescriptor.Direction.FORWARD)
                                      .toList();

            switch (shapeKey) {
                case "GT" -> {
                    for (var pd : props) {
                        if (pd.valueKind() == ValueKind.MONEY) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is over $10,000", type));
                        } else if (pd.valueKind() == ValueKind.NUMBER) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is over 500", type));
                        }
                    }
                }
                case "LT" -> {
                    for (var pd : props) {
                        if (pd.valueKind() == ValueKind.MONEY) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is under $5,000", type));
                        } else if (pd.valueKind() == ValueKind.NUMBER) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is under 100", type));
                        }
                    }
                }
                case "GE" -> {
                    for (var pd : props) {
                        if (pd.valueKind() == ValueKind.MONEY) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is at least $1,000", type));
                        } else if (pd.valueKind() == ValueKind.NUMBER) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is at least 10", type));
                        }
                    }
                }
                case "LE" -> {
                    for (var pd : props) {
                        if (pd.valueKind() == ValueKind.MONEY) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is at most $50,000", type));
                        } else if (pd.valueKind() == ValueKind.NUMBER) {
                            examples.add(new TypedExample("the " + type.word() + " " + String.join(" ", pd.words()) + " is at most 1000", type));
                        }
                    }
                }
                case "EQ" -> {
                    for (var pd : props) {
                        if (pd.valueKind() == ValueKind.ENUM && !pd.enumValues().isEmpty()) {
                            var ev = pd.enumValues().get(0);
                            examples.add(new TypedExample("the " + type.word() + " is " + ev.word(), type));
                        }
                    }
                }
                case "NE" -> {
                    for (var pd : props) {
                        if (pd.valueKind() == ValueKind.ENUM && !pd.enumValues().isEmpty()) {
                            var ev = pd.enumValues().get(0);
                            examples.add(new TypedExample("the " + type.word() + " is not " + ev.word(), type));
                        }
                    }
                }
                case "HAS" -> {
                    for (var rel : relations) {
                        var targetType = descriptor.type(rel.targetType());
                        if (targetType == null) {continue;}
                        var targetProps = descriptor.propertiesOf(targetType.name());
                        for (var tp : targetProps) {
                            if (tp.valueKind() == ValueKind.ENUM && !tp.enumValues().isEmpty()) {
                                var    ev      = tp.enumValues().get(0);
                                String article = startsWithVowel(ev.word()) ? "an" : "a";
                                examples.add(new TypedExample("the " + type.word() + " has " + article + " " + ev.word() + " " + targetType.word(), type));
                                break;
                            }
                        }
                    }
                }
                case "HAS_NO" -> {
                    for (var rel : relations) {
                        var targetType = descriptor.type(rel.targetType());
                        if (targetType == null) {continue;}
                        var targetProps = descriptor.propertiesOf(targetType.name());
                        for (var tp : targetProps) {
                            if (tp.valueKind() == ValueKind.ENUM && !tp.enumValues().isEmpty()) {
                                var ev = tp.enumValues().get(0);
                                examples.add(new TypedExample("the " + type.word() + " has no " + ev.word() + " " + targetType.pluralWord(), type));
                                break;
                            }
                        }
                    }
                }
                case "HAS_GE" -> {
                    for (var rel : relations) {
                        var targetType = descriptor.type(rel.targetType());
                        if (targetType == null) {continue;}
                        var targetProps = descriptor.propertiesOf(targetType.name());
                        for (var tp : targetProps) {
                            if (tp.valueKind() == ValueKind.ENUM && !tp.enumValues().isEmpty()) {
                                var ev = tp.enumValues().get(0);
                                examples.add(new TypedExample("the " + type.word() + " has at least 3 " + ev.word() + " " + targetType.pluralWord(), type));
                                break;
                            }
                        }
                    }
                }
                case "HAS_LE" -> {
                    for (var rel : relations) {
                        var targetType = descriptor.type(rel.targetType());
                        if (targetType == null) {continue;}
                        var targetProps = descriptor.propertiesOf(targetType.name());
                        for (var tp : targetProps) {
                            if (tp.valueKind() == ValueKind.ENUM && !tp.enumValues().isEmpty()) {
                                var ev = tp.enumValues().get(0);
                                examples.add(new TypedExample("the " + type.word() + " has at most 5 " + ev.word() + " " + targetType.pluralWord(), type));
                                break;
                            }
                        }
                    }
                }
                default -> {}
            }
            if (!examples.isEmpty()) {return examples;}
        }
        return examples;
    }

    private static boolean startsWithVowel(String word) {
        if (word == null || word.isEmpty()) {return false;}
        return "aeiouAEIOU".indexOf(word.charAt(0)) >= 0;
    }

}
