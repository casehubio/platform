package io.casehub.template.registry.nlp.svo.experiment1015;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** THROWAWAY experiment (#1015): lexicon derived by reflection from record classes. */
final class Lexicon {

    enum Kind { NUMBER, MONEY, DATE, STRING, ENUM, ENTITY, COLLECTION, DURATION }

    record VType(Kind kind, Class<?> cls) {
        @Override public String toString() { return cls == null ? kind.name() : kind + "<" + cls.getSimpleName() + ">"; }
    }

    record Prop(Class<?> owner, String name, String phrase, VType type) {}

    final Map<String, Class<?>> typeWords = new LinkedHashMap<>();       // singular
    final Map<String, Class<?>> typePlurals = new LinkedHashMap<>();
    final Map<Class<?>, Map<String, Prop>> props = new LinkedHashMap<>(); // phrase -> prop
    final List<String> overrides = new ArrayList<>();
    final List<String> dump = new ArrayList<>();

    Lexicon(List<Class<?>> entities) {
        // OVERRIDE 1 (type-level, not word-level): BigDecimal is read as MONEY. Java has no money type.
        overrides.add("BigDecimal => MONEY (no money type in Java; needed so '$10,000' type-checks)");
        for (Class<?> c : entities) {
            String w = split(c.getSimpleName());
            typeWords.put(w, c);
            typePlurals.put(plural(w), c);
            dump.add("type  " + c.getSimpleName() + " -> '" + w + "' / '" + plural(w) + "'");
        }
        for (Class<?> c : entities) {
            Map<String, Prop> m = new LinkedHashMap<>();
            for (RecordComponent rc : c.getRecordComponents()) {
                VType t = vtype(rc, entities);
                Prop p = new Prop(c, rc.getName(), split(rc.getName()), t);
                m.put(p.phrase(), p);
                dump.add("prop  " + c.getSimpleName() + "." + rc.getName() + " -> '" + p.phrase() + "' : " + t);
            }
            props.put(c, m);
        }
    }

    private static VType vtype(RecordComponent rc, List<Class<?>> entities) {
        Class<?> t = rc.getType();
        if (t == int.class || t == long.class || t == Integer.class || t == Long.class || t == double.class)
            return new VType(Kind.NUMBER, null);
        if (t == BigDecimal.class) return new VType(Kind.MONEY, null);
        if (t == LocalDate.class) return new VType(Kind.DATE, null);
        if (t == String.class) return new VType(Kind.STRING, null);
        if (t.isEnum()) return new VType(Kind.ENUM, t);
        if (entities.contains(t)) return new VType(Kind.ENTITY, t);
        if (Collection.class.isAssignableFrom(t)) {
            Class<?> el = (Class<?>) ((ParameterizedType) rc.getGenericType()).getActualTypeArguments()[0];
            return new VType(Kind.COLLECTION, el);
        }
        throw new IllegalStateException("unmapped type " + t);
    }

    static String split(String camel) {
        return camel.replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase();
    }

    static String plural(String w) {
        if (w.endsWith("y") && !w.matches(".*[aeiou]y")) return w.substring(0, w.length() - 1) + "ies";
        if (w.endsWith("s") || w.endsWith("x")) return w + "es";
        return w + "s";
    }

    static String singular(String w) {
        if (w.endsWith("ies")) return w.substring(0, w.length() - 3) + "y";
        if (w.endsWith("s")) return w.substring(0, w.length() - 1);
        return w;
    }

    static String enumPhrase(Enum<?> e) { return e.name().toLowerCase().replace('_', ' '); }

    Prop prop(Class<?> owner, String phrase) {
        Map<String, Prop> m = props.get(owner);
        return m == null ? null : m.get(phrase);
    }
}
