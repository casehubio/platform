package io.casehub.rule.language;

import java.util.HashMap;
import java.util.Map;

/**
 * Singular ↔ plural conversion for English nouns.
 * <p>
 * Covers regular rules, an irregular table, and same-form nouns.
 * Per-model overrides can be added with {@link #override(String, String)}.
 */
public final class Plurals {

    private static final Map<String, String> SINGULAR_TO_PLURAL = new HashMap<>();
    private static final Map<String, String> PLURAL_TO_SINGULAR = new HashMap<>();

    static {
        addIrregular("person", "people");
        addIrregular("child", "children");
        addIrregular("man", "men");
        addIrregular("woman", "women");
        addIrregular("goose", "geese");
        addIrregular("mouse", "mice");
        addIrregular("foot", "feet");
        addIrregular("tooth", "teeth");
        addIrregular("ox", "oxen");

        // Same-form plurals
        for (String w : new String[]{"fish", "sheep", "deer", "moose", "series", "species"}) {
            addIrregular(w, w);
        }
    }

    private static void addIrregular(String singular, String plural) {
        SINGULAR_TO_PLURAL.put(singular, plural);
        PLURAL_TO_SINGULAR.put(plural, singular);
    }

    private Plurals() {}

    /**
     * Register a per-model override for a singular/plural pair.
     */
    public static void override(String singular, String plural) {
        addIrregular(singular, plural);
    }

    /**
     * Return the plural form of a singular noun.
     */
    public static String plural(String singular) {
        if (singular == null || singular.isEmpty()) return singular;

        var known = SINGULAR_TO_PLURAL.get(singular);
        if (known != null) return known;

        // Rules applied in order
        if (singular.endsWith("s") || singular.endsWith("x") || singular.endsWith("z")
                || singular.endsWith("ch") || singular.endsWith("sh")) {
            return singular + "es";
        }
        if (singular.endsWith("y")) {
            char before = singular.length() > 1 ? singular.charAt(singular.length() - 2) : 0;
            if (before != 'a' && before != 'e' && before != 'i' && before != 'o' && before != 'u') {
                return singular.substring(0, singular.length() - 1) + "ies";
            }
        }
        if (singular.endsWith("fe")) {
            return singular.substring(0, singular.length() - 2) + "ves";
        }
        if (singular.endsWith("f") && !singular.endsWith("ff")) {
            return singular.substring(0, singular.length() - 1) + "ves";
        }
        return singular + "s";
    }

    /**
     * Return the singular form of a plural noun.
     */
    public static String singular(String plural) {
        if (plural == null || plural.isEmpty()) return plural;

        var known = PLURAL_TO_SINGULAR.get(plural);
        if (known != null) return known;

        if (plural.endsWith("ies")) {
            return plural.substring(0, plural.length() - 3) + "y";
        }
        if (plural.endsWith("ves")) {
            return plural.substring(0, plural.length() - 3) + "f";
        }
        if (plural.endsWith("ses") || plural.endsWith("xes") || plural.endsWith("zes")
                || plural.endsWith("ches") || plural.endsWith("shes")) {
            return plural.substring(0, plural.length() - 2);
        }
        if (plural.endsWith("s") && !plural.endsWith("ss")) {
            return plural.substring(0, plural.length() - 1);
        }
        return plural;
    }
}
