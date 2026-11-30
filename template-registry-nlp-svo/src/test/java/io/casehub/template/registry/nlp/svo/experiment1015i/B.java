package io.casehub.template.registry.nlp.svo.experiment1015i;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * THROWAWAY experiment (#1015 round 10): reflective bridge to the UNCHANGED round 9 harness (experiment1015h) and, through it,
 * round 8 (experiment1015g) and the canonical checker (L0). Nothing in those packages is edited.
 */
final class B {
    static final String PH = "io.casehub.template.registry.nlp.svo.experiment1015h.";
    static final String PG = "io.casehub.template.registry.nlp.svo.experiment1015g.";

    /** a model: the opaque round 9 R.M plus the maps the assembler reads. */
    static final class M {
        final Object h;
        final String name;
        final Map<String, String> typeWords, typePlurals, naming;
        final Map<String, List<String>> enums;
        final Map<String, Map<String, String[]>> props;
        final Map<String, String> word;
        final Map<String, Boolean> event;
        final Map<String, List<String>> eventClauses;
        @SuppressWarnings("unchecked")
        M(Object h) {
            this.h = h;
            this.name = (String) field(h, "name");
            this.typeWords = (Map<String, String>) field(h, "typeWords");
            this.typePlurals = (Map<String, String>) field(h, "typePlurals");
            this.naming = (Map<String, String>) field(h, "naming");
            this.enums = (Map<String, List<String>>) field(h, "enums");
            this.props = (Map<String, Map<String, String[]>>) field(h, "props");
            this.word = (Map<String, String>) field(h, "word");
            this.event = (Map<String, Boolean>) field(h, "event");
            this.eventClauses = (Map<String, List<String>>) field(field(h, "g"), "eventClauses");
        }
    }

    private static final Map<String, M> MODELS = new HashMap<>();

    static synchronized M model(String name) {
        return MODELS.computeIfAbsent(name, n -> new M(call(cls(PH + "R"), null, "model", n)));
    }

    record Diag(int line, String cat, String reason) {}

    record R4(String status, String tree, List<Diag> diags) {}

    /** L0: the canonical checker on a full rule text. */
    @SuppressWarnings("unchecked")
    static R4 check4(M m, String text) {
        Object r = call(cls(PH + "R"), null, "check4", m.h, text);
        List<Diag> ds = new ArrayList<>();
        for (Object d : (List<Object>) acc(r, "diags")) ds.add(new Diag((Integer) acc(d, "line"), (String) acc(d, "cat"), (String) acc(d, "reason")));
        return new R4((String) acc(r, "status"), (String) acc(r, "tree"), ds);
    }

    /** round 9 fingerprint with FP on: {fp, norm} or null. */
    static String[] fp9(String tree) {
        Object o = call(cls(PH + "Fp9"), null, "of", tree, true);
        return o == null ? null : new String[] {(String) acc(o, "fp"), (String) acc(o, "norm")};
    }

    @SuppressWarnings("unchecked")
    static List<String> tokens(String s) { return (List<String>) call(cls(PH + "R"), null, "tokens", s); }

    static String singular(String w) { return (String) call(cls(PH + "R"), null, "singular", w); }

    static String plural(String w) { return (String) call(cls(PG + "G"), null, "plural", w); }

    /** round 9's CTX test: does the item introduce a thing of type word w itself? */
    static boolean introduces(M m, String item, String w, String label) {
        Object lex = call(cls(PH + "Lex"), null, "of", m.h);
        return (Boolean) call(cls(PH + "Lex"), lex, "introduces", item, w, label);
    }

    // ---------------------------------------------------------------- round 9 run (stages before ASM)

    record Res9(String outcome, String layer, String vids, String canon, String fp, String norm, int readings, String diag, long ms, String stages) {
        boolean accepted() { return outcome.equals("ACCEPT"); }
    }

    static Res9 run9(M m, String item, List<Object> vars, Set<String> stages) {
        Object r = call(cls(PH + "H9"), null, "run", m.h, item, vars, stages);
        return new Res9((String) acc(r, "outcome"), (String) acc(r, "layer"), (String) acc(r, "vids"), (String) acc(r, "canon"), (String) acc(r, "fp"), (String) acc(r, "norm"),
                (Integer) acc(r, "readings"), (String) acc(r, "diag"), (Long) acc(r, "ms"), (String) acc(r, "stages"));
    }

    /** round 9's base evaluation (L0, then L1 unless l0only, with the context rule) of a flat " | " item. */
    record Ev(String status, String layer, String fp, String norm, String canon, String diag) {}

    static Ev base9(M m, String item, boolean l0only) {
        Object flags = newFlags(true, true, false, l0only);
        Object e = call(cls(PH + "H9"), null, "base", m.h, item, flags);
        return new Ev((String) acc(e, "status"), (String) acc(e, "layer"), (String) acc(e, "fp"), (String) acc(e, "norm"), (String) acc(e, "canon"), (String) acc(e, "diag"));
    }

    private static Object newFlags(boolean fp, boolean ctx, boolean l1fix, boolean l0only) {
        try {
            Class<?> c = cls(PH + "H9$Flags");
            for (Constructor<?> k : c.getDeclaredConstructors()) {
                if (k.getParameterCount() == 4) { k.setAccessible(true); return k.newInstance(fp, ctx, l1fix, l0only); }
            }
            throw new IllegalStateException("Flags");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static List<Object> loadVars(List<java.nio.file.Path> files) { return (List<Object>) call(cls(PH + "R"), null, "loadVars", files); }

    @SuppressWarnings("unchecked")
    static List<Object> active(List<Object> vars, M m, boolean strict, List<String> warnings) { return (List<Object>) call(cls(PH + "R"), null, "active", vars, m.h, strict, warnings); }

    // ---------------------------------------------------------------- reflection

    static Class<?> cls(String n) {
        try { return Class.forName(n); } catch (ClassNotFoundException e) { throw new IllegalStateException(e); }
    }

    static Object call(Class<?> c, Object target, String name, Object... args) {
        for (Method mm : c.getDeclaredMethods()) {
            if (!mm.getName().equals(name) || mm.getParameterCount() != args.length) continue;
            mm.setAccessible(true);
            try {
                return mm.invoke(target, args);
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
