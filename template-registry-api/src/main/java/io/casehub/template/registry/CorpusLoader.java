package io.casehub.template.registry;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import io.casehub.yaml.core.resolver.VariableConstraint;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CorpusLoader {

    private static final ObjectMapper YAML = new ObjectMapper(new YAMLFactory());

    private CorpusLoader() {}

    public static TemplateNamespace loadNamespace(Path file) {
        try (InputStream is = Files.newInputStream(file)) {
            return loadNamespace(is);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load corpus file: " + file, e);
        }
    }

    public static TemplateNamespace loadNamespace(InputStream is) {
        try {
            JsonNode root = YAML.readTree(is);
            return parseNamespace(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to parse corpus YAML", e);
        }
    }

    public static List<TemplateNamespace> loadDirectory(Path directory) {
        if (!Files.isDirectory(directory)) {
            throw new IllegalArgumentException("Not a directory: " + directory);
        }
        List<TemplateNamespace> namespaces = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory,
                "*.{yaml,yml}")) {
            for (Path file : stream) {
                namespaces.add(loadNamespace(file));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to scan directory: " + directory, e);
        }
        return List.copyOf(namespaces);
    }

    private static TemplateNamespace parseNamespace(JsonNode root) {
        JsonNode nsNode = root.get("namespace");
        if (nsNode == null || nsNode.isNull()) {
            throw new IllegalArgumentException(
                    "Corpus file missing required 'namespace' field");
        }
        String namespaceName = nsNode.asText();

        String language = "en";
        JsonNode langNode = root.get("language");
        if (langNode != null && !langNode.isNull()) {
            language = langNode.asText();
        }

        JsonNode templatesNode = root.get("templates");
        if (templatesNode == null || !templatesNode.isObject()) {
            throw new IllegalArgumentException(
                    "Corpus file missing required 'templates' object");
        }

        Map<String, TemplateDefinition> definitions = new LinkedHashMap<>();
        var fields = templatesNode.fields();
        while (fields.hasNext()) {
            var entry = fields.next();
            definitions.put(entry.getKey(),
                    parseTemplateDefinition(entry.getKey(), entry.getValue()));
        }

        return new TemplateNamespace(namespaceName, definitions, language);
    }

    private static TemplateDefinition parseTemplateDefinition(
            String name, JsonNode node) {
        var builder = TemplateDefinition.builder(name);

        JsonNode patternsNode = node.get("patterns");
        if (patternsNode != null && patternsNode.isArray()) {
            for (JsonNode p : patternsNode) {
                builder.pattern(p.asText());
            }
        } else {
            JsonNode patternNode = node.get("pattern");
            if (patternNode != null) {
                builder.pattern(patternNode.asText());
            } else {
                throw new IllegalArgumentException(
                        "Template '" + name + "' must have 'pattern' or 'patterns'");
            }
        }

        JsonNode varsNode = node.get("variables");
        if (varsNode != null && varsNode.isObject()) {
            var varFields = varsNode.fields();
            while (varFields.hasNext()) {
                var varEntry = varFields.next();
                builder.variable(varEntry.getKey(),
                        parseVariableConstraint(varEntry.getValue()));
            }
        }

        JsonNode mfNode = node.get("message-format");
        if (mfNode != null && !mfNode.isNull()) {
            builder.messageFormat(mfNode.asText());
        }

        return builder.build();
    }

    @SuppressWarnings("unchecked")
    private static VariableConstraint parseVariableConstraint(JsonNode node) {
        String type = "string";
        boolean required = true;

        JsonNode typeNode = node.get("type");
        if (typeNode != null) {
            type = typeNode.asText();
        }

        JsonNode requiredNode = node.get("required");
        if (requiredNode != null) {
            required = requiredNode.asBoolean();
        }

        VariableConstraint constraint;
        if ("enum".equals(type)) {
            JsonNode valuesNode = node.get("values");
            if (valuesNode == null || !valuesNode.isArray()) {
                throw new IllegalArgumentException(
                        "Enum variable must have 'values' array");
            }
            List<String> values = new ArrayList<>();
            for (JsonNode v : valuesNode) {
                values.add(v.asText());
            }
            constraint = VariableConstraint.enumOf(values.toArray(new String[0]));
        } else {
            constraint = VariableConstraint.string();
        }

        return required ? constraint : constraint.optional();
    }
}
