package io.casehub.rule.language;

import io.casehub.rule.language.api.*;

import java.util.ArrayList;
import java.util.List;

public final class SchemaGenerator {

    private SchemaGenerator() {}

    public static String generate(ModelDescriptor descriptor, Lexicon lexicon,
                                   ActionRegistry actions, DefinitionRegistry definitions) {
        var sb = new StringBuilder();

        sb.append("# Rule Language Schema v2.1\n\n");
        sb.append("## Model: ").append(descriptor.name()).append("\n\n");

        sb.append("### Types\n\n");
        for (var type : descriptor.allTypes()) {
            sb.append("**").append(type.name()).append("** (").append(type.word()).append(")\n");

            var props = descriptor.propertiesOf(type.name());
            if (!props.isEmpty()) {
                sb.append("  Properties:\n");
                for (var pd : props) {
                    sb.append("  - ").append(String.join(" ", pd.words()));
                    sb.append(" (").append(pd.valueKind().name().toLowerCase()).append(")");
                    if (pd.valueKind() == ValueKind.ENUM && !pd.enumValues().isEmpty()) {
                        sb.append(": ");
                        for (int i = 0; i < pd.enumValues().size(); i++) {
                            if (i > 0) sb.append(", ");
                            sb.append(pd.enumValues().get(i).word());
                        }
                    }
                    sb.append("\n");
                }
            }

            var rels = descriptor.relationsOf(type.name());
            if (!rels.isEmpty()) {
                sb.append("  Relations:\n");
                for (var rd : rels) {
                    sb.append("  - ").append(rd.javaName());
                    sb.append(" → ").append(rd.targetType()).append("\n");
                }
            }
            sb.append("\n");
        }

        sb.append("### Clause Forms\n\n");
        sb.append("Comparison:\n");
        appendExamples(sb, descriptor, lexicon, "GT", "is over");
        appendExamples(sb, descriptor, lexicon, "EQ", "is");

        sb.append("\nPossession:\n");
        appendPossessionExamples(sb, descriptor);

        sb.append("\nDate:\n");
        appendDateExamples(sb, descriptor);

        if (definitions != null && !definitions.all().isEmpty()) {
            sb.append("\n### Definitions\n\n");
            for (var def : definitions.all()) {
                sb.append("- **").append(def.adjective()).append("** ")
                        .append(def.subjectType().name()).append("\n");
            }
        }

        return sb.toString();
    }

    public record SchemaExample(String line, TypeDescriptor rootType) {}

    public static List<SchemaExample> extractExamples(String schema, ModelDescriptor descriptor) {
        var examples = new ArrayList<SchemaExample>();
        for (var line : schema.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("Example: ")) {
                String example = trimmed.substring(9).trim();
                var rootType = inferRootType(example, descriptor);
                if (rootType != null) {
                    examples.add(new SchemaExample(example, rootType));
                }
            }
        }
        return examples;
    }

    private static void appendExamples(StringBuilder sb, ModelDescriptor descriptor,
                                        Lexicon lexicon, String shapeKey, String op) {
        for (var type : descriptor.allTypes()) {
            for (var pd : descriptor.propertiesOf(type.name())) {
                if (pd.valueKind() == ValueKind.MONEY) {
                    sb.append("  Example: the ").append(type.word()).append(" ")
                            .append(String.join(" ", pd.words())).append(" ").append(op).append(" $10,000\n");
                    return;
                }
                if (pd.valueKind() == ValueKind.NUMBER) {
                    sb.append("  Example: the ").append(type.word()).append(" ")
                            .append(String.join(" ", pd.words())).append(" ").append(op).append(" 500\n");
                    return;
                }
                if (pd.valueKind() == ValueKind.ENUM && !pd.enumValues().isEmpty() && "is".equals(op)) {
                    sb.append("  Example: the ").append(type.word()).append(" is ")
                            .append(pd.enumValues().get(0).word()).append("\n");
                    return;
                }
            }
        }
    }

    private static void appendPossessionExamples(StringBuilder sb, ModelDescriptor descriptor) {
        for (var type : descriptor.allTypes()) {
            for (var rd : descriptor.relationsOf(type.name())) {
                var targetType = descriptor.type(rd.targetType());
                if (targetType != null) {
                    sb.append("  Example: the ").append(type.word())
                            .append(" has an ").append(targetType.word()).append("\n");
                    return;
                }
            }
        }
    }

    private static void appendDateExamples(StringBuilder sb, ModelDescriptor descriptor) {
        for (var type : descriptor.allTypes()) {
            for (var pd : descriptor.propertiesOf(type.name())) {
                if (pd.valueKind() == ValueKind.DATE) {
                    sb.append("  Example: the ").append(type.word()).append(" ")
                            .append(String.join(" ", pd.words()))
                            .append(" is more than 30 days ago\n");
                    return;
                }
            }
        }
    }

    private static TypeDescriptor inferRootType(String example, ModelDescriptor descriptor) {
        String lower = example.toLowerCase();
        for (var type : descriptor.allTypes()) {
            if (lower.contains(type.word())) return type;
        }
        return descriptor.allTypes().isEmpty() ? null : descriptor.allTypes().iterator().next();
    }
}
