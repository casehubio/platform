package io.casehub.template.registry;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public record CriticalWordTable(
        Map<String, Set<String>> equivalences,
        Map<String, String> contractions,
        Map<String, Set<String>> verbForms
) {
    public CriticalWordTable {
        equivalences = Collections.unmodifiableMap(new LinkedHashMap<>(equivalences));
        contractions = Collections.unmodifiableMap(new LinkedHashMap<>(contractions));
        verbForms = Collections.unmodifiableMap(new LinkedHashMap<>(verbForms));
    }

    public boolean matches(String patternSurface, String inputSurface) {
        if (patternSurface.equalsIgnoreCase(inputSurface)) return true;

        String pLower = patternSurface.toLowerCase();
        String iLower = inputSurface.toLowerCase();

        Set<String> directEq = equivalences.get(pLower);
        if (directEq != null && directEq.stream().anyMatch(e -> e.equalsIgnoreCase(inputSurface))) return true;

        for (var entry : equivalences.entrySet()) {
            boolean patternInSet = entry.getKey().equals(pLower)
                    || entry.getValue().stream().anyMatch(v -> v.equalsIgnoreCase(patternSurface));
            if (patternInSet) {
                boolean inputInSet = entry.getKey().equals(iLower)
                        || entry.getValue().stream().anyMatch(v -> v.equalsIgnoreCase(inputSurface));
                if (inputInSet) return true;
            }
        }

        String expanded = contractions.get(iLower);
        if (expanded != null && expanded.equalsIgnoreCase(patternSurface)) return true;

        Set<String> forms = verbForms.get(pLower);
        if (forms != null && forms.stream().anyMatch(f -> f.equalsIgnoreCase(inputSurface))) return true;

        return false;
    }

    public static CriticalWordTable loadDefault() {
        Map<String, Set<String>> equivalences = new LinkedHashMap<>();
        Map<String, String> contractions = new LinkedHashMap<>();
        Map<String, Set<String>> verbForms = new LinkedHashMap<>();
        var is = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream("critical-words-en.properties");
        if (is == null) {
            throw new IllegalStateException("critical-words-en.properties not found on classpath");
        }
        try (var reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq < 0) continue;
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();
                if (key.startsWith("equiv.")) {
                    String word = key.substring(6);
                    Set<String> set = new LinkedHashSet<>();
                    for (String v : value.split(",")) set.add(v.trim());
                    equivalences.put(word, set);
                } else if (key.startsWith("contraction.")) {
                    contractions.put(key.substring(12), value);
                } else if (key.startsWith("verb.")) {
                    String base = key.substring(5);
                    Set<String> set = new LinkedHashSet<>();
                    for (String v : value.split(",")) set.add(v.trim());
                    verbForms.put(base, set);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load critical-words-en.properties", e);
        }
        return new CriticalWordTable(equivalences, contractions, verbForms);
    }
}
