package io.casehub.template.registry.nlp.svo.experiment1015h;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * THROWAWAY experiment (#1015 round 9): reflective bridge to the UNCHANGED round 8 harness (package experiment1015g).
 * Round 9 reuses its model loading, its L0 / L1 facade (which itself calls rounds 4-6 unchanged), its fingerprint (when the FP
 * stage is off) and its variation layer L2. Nothing in experiment1015g is edited.
 */
final class R {
    static final String PG = "io.casehub.template.registry.nlp.svo.experiment1015g.";

    /** a round 8 model (opaque experiment1015g.G.M) with the maps round 9 reads. */
    static final class M {
        final Object g;
        final String name;
        final Map<String, String> typeWords, typePlurals, naming;
        final Map<String, List<String>> enums;
        final Map<String, Map<String, String[]>> props;
        final Map<String, String> word;
        final Map<String, Boolean> event;
        @SuppressWarnings("unchecked")
        M(Object g) {
            this.g = g;
            this.name = (String) field(g, "name");
            this.typeWords = (Map<String, String>) field(g, "typeWords");
            this.typePlurals = (Map<String, String>) field(g, "typePlurals");
            this.naming = (Map<String, String>) field(g, "naming");
            this.enums = (Map<String, List<String>>) field(g, "enums");
            this.props = (Map<String, Map<String, String[]>>) field(g, "props");
            this.word = (Map<String, String>) field(g, "word");
            this.event = (Map<String, Boolean>) field(g, "event");
        }
    }

    private static final java.util.Map<String, M> MODELS = new java.util.HashMap<>();

    static synchronized M model(String name) {
        return MODELS.computeIfAbsent(name, n -> new M(call(cls(PG + "G"), null, "model", n)));
    }

    record Diag(int line, String cat, String reason, String text) {}

    record R4(String status, String tree, List<Diag> diags) {}

    @SuppressWarnings("unchecked")
    static R4 check4(M m, String text) {
        Object r = call(cls(PG + "G"), null, "check4", m.g, text);
        List<Diag> ds = new ArrayList<>();
        for (Object d : (List<Object>) acc(r, "diags")) ds.add(new Diag((Integer) acc(d, "line"), (String) acc(d, "cat"), (String) acc(d, "reason"), (String) acc(d, "text")));
        return new R4((String) acc(r, "status"), (String) acc(r, "tree"), ds);
    }

    record Item(int line, String kind, List<String> canon, int distinct, List<String> readings) {}

    record R6(String status, String tree, String diags, List<Item> items) {}

    @SuppressWarnings("unchecked")
    static R6 check6(M m, String text) {
        Object r = call(cls(PG + "G"), null, "check6", m.g, text);
        List<Item> items = new ArrayList<>();
        for (Object i : (List<Object>) acc(r, "items"))
            items.add(new Item((Integer) acc(i, "line"), (String) acc(i, "kind"), (List<String>) acc(i, "canon"), (Integer) acc(i, "distinct"), (List<String>) acc(i, "readings")));
        return new R6((String) acc(r, "status"), (String) acc(r, "tree"), (String) acc(r, "diags"), items);
    }

    record Rw(int line, String to, String how) {}

    @SuppressWarnings("unchecked")
    static List<Rw> rewrites5(M m, String text) {
        List<Rw> out = new ArrayList<>();
        for (Object r : (List<Object>) call(cls(PG + "G"), null, "rewrites5", m.g, text)) out.add(new Rw((Integer) acc(r, "line"), (String) acc(r, "to"), (String) acc(r, "how")));
        return out;
    }

    @SuppressWarnings("unchecked")
    static List<String> tokens(String s) { return (List<String>) call(cls(PG + "G"), null, "tokens", s); }

    static String singular(String w) { return (String) call(cls(PG + "G"), null, "singular", w); }

    /** round 8 fingerprint, unchanged: {fp, norm} or null. */
    static String[] fp8(String tree) {
        Object o = call(cls(PG + "Fp"), null, "of", tree);
        return o == null ? null : new String[] {(String) acc(o, "fp"), (String) acc(o, "norm")};
    }

    // ---------------------------------------------------------------- variations (L2), through round 8 unchanged

    @SuppressWarnings("unchecked")
    static List<Object> loadVars(List<Path> files) { return (List<Object>) call(cls(PG + "V"), null, "load", files); }

    @SuppressWarnings("unchecked")
    static List<Object> active(List<Object> vars, M m, boolean strict, List<String> warnings) { return (List<Object>) call(cls(PG + "H"), null, "active", vars, m.g, strict, warnings); }

    record Cand(String text, java.util.Set<String> ids) {}

    @SuppressWarnings("unchecked")
    static List<Cand> l2(M m, String item, List<Object> vars) {
        List<Cand> out = new ArrayList<>();
        for (Object c : (List<Object>) call(cls(PG + "H"), null, "l2", m.g, item, vars)) out.add(new Cand((String) acc(c, "text"), (java.util.Set<String>) acc(c, "ids")));
        return out;
    }

    // ---------------------------------------------------------------- reflection

    static Class<?> cls(String n) {
        try { return Class.forName(n); } catch (ClassNotFoundException e) { throw new IllegalStateException(e); }
    }

    static Object call(Class<?> c, Object target, String name, Object... args) {
        for (Method m : c.getDeclaredMethods()) {
            if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
            m.setAccessible(true);
            try {
                return m.invoke(target, args);
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof RuntimeException r) throw r;
                if (e.getCause() instanceof Error r) throw r;
                throw new IllegalStateException(e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException(c + "." + name);
    }

    static Object acc(Object o, String name) { return call(o.getClass(), o, name); }

    static Object field(Object target, String name) {
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
