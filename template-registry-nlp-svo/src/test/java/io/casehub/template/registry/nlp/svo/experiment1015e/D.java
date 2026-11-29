package io.casehub.template.registry.nlp.svo.experiment1015e;

import io.casehub.template.registry.AnnotatedToken;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * THROWAWAY experiment (#1015 round 5): reflective facade over the UNCHANGED experiment1015d checker (package-private there).
 * Everything in this package is a layer over that checker; nothing of it is copied or edited.
 */
final class D {
    private static final String P = "io.casehub.template.registry.nlp.svo.experiment1015d.";

    record DG(int line, String text, String cat, String reason, String suggestion, String rendered) {}

    record Res(String status, String tree, List<DG> diags) {
        String rendered() { StringBuilder sb = new StringBuilder(); for (DG d : diags) sb.append(d.rendered()); return sb.toString(); }
    }

    record PropV(String phrase, String kind, String cls) {}

    record EntV(String name, String word, boolean event, List<String> clauseTexts, Map<String, PropV> props) {}

    /** read-only view of a 1015d Model, plus the two live maps the plural patch changes. */
    static final class MV {
        Object raw;
        Map<String, String> typeWords, typePlurals;
        final Map<String, EntV> ents = new LinkedHashMap<>();
        Map<String, List<String>> enums;
        /** per action: String literal or List<String> slot options. */
        final List<List<Object>> actions = new ArrayList<>();
        String wordOf(String type) { return ents.get(type).word(); }
    }

    record Stat(String mode, String text, List<String> trees) {}

    static Class<?> cls(String n) {
        try { return Class.forName(P + n); } catch (ClassNotFoundException e) { throw new IllegalStateException(e); }
    }

    static Object call(Class<?> c, Object target, String name, Object... args) {
        for (Method m : c.getDeclaredMethods()) {
            if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
            m.setAccessible(true);
            try {
                return m.invoke(target, args);
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof RuntimeException r) throw r;
                throw new IllegalStateException(e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException(c + "." + name);
    }

    static Object acc(Object o, String name) { return call(o.getClass(), o, name); }

    static Object field(Class<?> c, Object target, String name) {
        try {
            Field f = c.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static MV load(Path file) {
        Class<?> mc = cls("Model");
        MV v = new MV();
        v.raw = call(mc, null, "load", file);
        v.typeWords = (Map<String, String>) field(mc, v.raw, "typeWords");
        v.typePlurals = (Map<String, String>) field(mc, v.raw, "typePlurals");
        v.enums = (Map<String, List<String>>) field(mc, v.raw, "enums");
        for (Object e : ((Map<String, Object>) field(mc, v.raw, "entities")).values()) {
            Class<?> ec = e.getClass();
            Map<String, PropV> props = new LinkedHashMap<>();
            for (Object p : ((Map<String, Object>) field(ec, e, "props")).values()) {
                Object t = acc(p, "type");
                props.put((String) acc(p, "phrase"), new PropV((String) acc(p, "phrase"), acc(t, "kind").toString(), (String) acc(t, "cls")));
            }
            v.ents.put((String) field(ec, e, "name"), new EntV((String) field(ec, e, "name"), (String) field(ec, e, "word"), (Boolean) field(ec, e, "event"),
                    (List<String>) field(ec, e, "clauseTexts"), props));
        }
        for (Object a : (List<Object>) field(mc, v.raw, "actions")) {
            List<Object> elems = new ArrayList<>();
            for (Object o : (List<Object>) acc(a, "elems")) elems.add(o instanceof String ? o : acc(o, "options"));
            v.actions.add(elems);
        }
        return v;
    }

    static void registerTerm(MV m, String header) { call(cls("Checker"), null, "registerTerm", m.raw, header); }

    @SuppressWarnings("unchecked")
    static Res check(String text, MV m, boolean v21) {
        try {
            Object r = call(cls("Checker"), null, "check", text, m.raw, v21);
            List<DG> ds = new ArrayList<>();
            for (Object d : (List<Object>) acc(r, "diags"))
                ds.add(new DG((Integer) acc(d, "line"), (String) acc(d, "text"), acc(d, "cat").toString(), (String) acc(d, "reason"), (String) acc(d, "suggestion"), (String) acc(d, "render")));
            return new Res((String) acc(r, "status"), (String) acc(r, "tree"), ds);
        } catch (RuntimeException ex) {
            return new Res("CRASH", "", List.of(new DG(0, "", "CRASH", ex.toString(), null, "CRASH " + ex + "\n")));
        }
    }

    @SuppressWarnings("unchecked")
    static List<String> tokens(String s) { return (List<String>) call(cls("Tok"), null, "tokens", s); }

    static String text(List<String> t) { return (String) call(cls("Tok"), null, "text", t); }

    @SuppressWarnings("unchecked")
    static List<AnnotatedToken> annotated(String s) { return (List<AnnotatedToken>) call(cls("Tok"), null, "annotated", s); }

    static String singular(String w) { return (String) call(cls("Model"), null, "singular", w); }

    static String plural(String w) { return (String) call(cls("Model"), null, "plural", w); }

    static void collect(boolean on) {
        try {
            Field f = cls("Checker").getDeclaredField("COLLECT");
            f.setAccessible(true);
            f.setBoolean(null, on);
            ((List<?>) field(cls("Checker"), null, "STATS")).clear();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static List<Stat> stats() {
        List<Stat> out = new ArrayList<>();
        for (Object s : (List<Object>) field(cls("Checker"), null, "STATS"))
            out.add(new Stat((String) field(s.getClass(), s, "mode"), (String) field(s.getClass(), s, "text"), new ArrayList<>((List<String>) field(s.getClass(), s, "trees"))));
        return out;
    }
}
