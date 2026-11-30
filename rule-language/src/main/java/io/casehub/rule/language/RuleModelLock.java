package io.casehub.rule.language;

import io.casehub.rule.language.api.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class RuleModelLock {

    private final String namespace;
    private final Map<String, Set<String>> membersByType;
    private final Map<String, Set<String>> enumValuesByMember;

    private RuleModelLock(String namespace,
                          Map<String, Set<String>> membersByType,
                          Map<String, Set<String>> enumValuesByMember) {
        this.namespace = namespace;
        this.membersByType = membersByType;
        this.enumValuesByMember = enumValuesByMember;
    }

    public static void write(ModelDescriptor descriptor, Path outputPath) throws IOException {
        var sb = new StringBuilder();
        sb.append("{\n  \"namespace\": \"").append(descriptor.name()).append("\",\n");
        sb.append("  \"types\": [\n");

        var types = new ArrayList<>(descriptor.allTypes());
        for (int t = 0; t < types.size(); t++) {
            var td = types.get(t);
            sb.append("    {\n      \"name\": \"").append(td.name()).append("\",\n");
            sb.append("      \"members\": [\n");

            var props = descriptor.propertiesOf(td.name());
            var rels = descriptor.relationsOf(td.name());
            int memberCount = props.size() + rels.size();
            int idx = 0;

            for (var pd : props) {
                sb.append("        {\"name\": \"").append(pd.memberId().name()).append("\"");
                sb.append(", \"kind\": \"").append(pd.valueKind().name()).append("\"");
                if (pd.valueKind() == ValueKind.ENUM && !pd.enumValues().isEmpty()) {
                    sb.append(", \"enumValues\": [");
                    for (int e = 0; e < pd.enumValues().size(); e++) {
                        if (e > 0) sb.append(", ");
                        sb.append("\"").append(pd.enumValues().get(e).javaConstant()).append("\"");
                    }
                    sb.append("]");
                }
                sb.append("}");
                if (++idx < memberCount) sb.append(",");
                sb.append("\n");
            }

            for (var rd : rels) {
                sb.append("        {\"name\": \"").append(rd.memberId().name()).append("\"");
                sb.append(", \"kind\": \"RELATION\"");
                sb.append(", \"targetType\": \"").append(rd.targetType()).append("\"");
                sb.append("}");
                if (++idx < memberCount) sb.append(",");
                sb.append("\n");
            }

            sb.append("      ]\n    }");
            if (t < types.size() - 1) sb.append(",");
            sb.append("\n");
        }

        sb.append("  ]\n}\n");
        Files.writeString(outputPath, sb.toString());
    }

    public static RuleModelLock load(String namespace, Path path) throws IOException {
        var content = Files.readString(path);
        return parse(namespace, content);
    }

    public static RuleModelLock load(String namespace, ClassLoader loader) throws IOException {
        var resource = loader.getResourceAsStream("rule-model-lock-" + namespace + ".json");
        if (resource == null) return null;
        try (resource) {
            var content = new String(resource.readAllBytes());
            return parse(namespace, content);
        }
    }

    private static RuleModelLock parse(String namespace, String content) {
        var membersByType = new LinkedHashMap<String, Set<String>>();
        var enumValuesByMember = new LinkedHashMap<String, Set<String>>();

        var tokens = tokenize(content);
        int i = 0;
        String currentType = null;

        while (i < tokens.size()) {
            String tok = tokens.get(i);
            if (tok.equals("name") && i + 1 < tokens.size()) {
                String name = tokens.get(i + 1);
                if (i + 2 < tokens.size() && tokens.get(i + 2).equals("members")) {
                    currentType = name;
                    membersByType.put(name, new LinkedHashSet<>());
                    i += 2;
                } else if (currentType != null) {
                    membersByType.get(currentType).add(name);
                    i += 2;
                } else {
                    i++;
                }
            } else if (tok.equals("enumValues") && currentType != null) {
                i++;
                var vals = new LinkedHashSet<String>();
                while (i < tokens.size() && !tokens.get(i).equals("name")
                        && !tokens.get(i).equals("kind") && !tokens.get(i).equals("members")
                        && !tokens.get(i).equals("targetType")) {
                    vals.add(tokens.get(i));
                    i++;
                }
                if (!vals.isEmpty() && !membersByType.get(currentType).isEmpty()) {
                    var lastMember = membersByType.get(currentType).stream()
                            .reduce((a, b) -> b).orElse("");
                    enumValuesByMember.put(currentType + "." + lastMember, vals);
                }
            } else {
                i++;
            }
        }

        return new RuleModelLock(namespace, membersByType, enumValuesByMember);
    }

    private static List<String> tokenize(String json) {
        var tokens = new ArrayList<String>();
        int i = 0;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '"') {
                int end = json.indexOf('"', i + 1);
                if (end > i) {
                    tokens.add(json.substring(i + 1, end));
                    i = end + 1;
                } else {
                    i++;
                }
            } else {
                i++;
            }
        }
        return tokens;
    }

    public void verify(ModelDescriptor descriptor) throws IdentityLockViolation {
        var violations = new ArrayList<String>();

        for (var entry : membersByType.entrySet()) {
            String typeName = entry.getKey();
            var lockedMembers = entry.getValue();

            var td = descriptor.type(typeName);
            if (td == null) {
                violations.add("Type removed: " + typeName);
                continue;
            }

            var currentMembers = new HashSet<String>();
            var aliasCoverage = new HashMap<String, Set<String>>();

            for (var pd : descriptor.propertiesOf(typeName)) {
                currentMembers.add(pd.memberId().name());
            }
            for (var rd : descriptor.relationsOf(typeName)) {
                currentMembers.add(rd.memberId().name());
            }

            for (String lockedMember : lockedMembers) {
                if (!currentMembers.contains(lockedMember)) {
                    violations.add("Member removed from " + typeName + ": " + lockedMember);
                }
            }
        }

        if (!violations.isEmpty()) {
            throw new IdentityLockViolation(violations);
        }
    }
}
