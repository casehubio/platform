package io.casehub.template.registry.nlp.svo.experiment1015g;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 8): reflective facade over the UNCHANGED earlier rounds.
 * L0 = round 4 checker (experiment1015d.Checker, schema v2.1) through the round 5 facade D.check;
 * L1 = round 6 compound layer (experiment1015f.F, policy GT) over the round 5 layer (three-class + attribute fallback).
 * Nothing of those packages is copied or edited.
 */
final class G {
    static final String P4 = "io.casehub.template.registry.nlp.svo.experiment1015d.";
    static final String P5 = "io.casehub.template.registry.nlp.svo.experiment1015e.";
    static final String P6 = "io.casehub.template.registry.nlp.svo.experiment1015f.";

    static String exp3() { return System.getProperty("exp.modelDir", "/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3"); }

    static final Path WORK = Path.of("target", "experiment1015g");

    /** one loaded data model: the round 6 view (E.Mv), the round 5 view (D.MV) and the round 4 model. */
    static final class M {
        final String name;
        final Object mv6, mv5, raw4;
        final Path file;
        /** type word -> type, plural -> type, enum class -> values, type -> property phrase -> {kind, cls}. */
        final Map<String, String> typeWords, typePlurals;
        final Map<String, List<String>> enums;
        final Map<String, Map<String, String[]>> props = new LinkedHashMap<>();
        final Map<String, String> word = new LinkedHashMap<>();
        final Map<String, Boolean> event = new LinkedHashMap<>();
        final Map<String, List<String>> eventClauses = new LinkedHashMap<>();
        final Map<String, String> naming;
        @SuppressWarnings("unchecked")
        M(String name, Object mv6, Path file) {
            this.name = name;
            this.mv6 = mv6;
            this.file = file;
            this.mv5 = field(mv6, "raw5");
            this.raw4 = field(mv5, "raw");
            this.typeWords = (Map<String, String>) field(mv6, "typeWords");
            this.typePlurals = (Map<String, String>) field(mv6, "typePlurals");
            this.enums = (Map<String, List<String>>) field(mv6, "enums");
            this.naming = (Map<String, String>) field(mv6, "naming");
            for (Object e : ((Map<String, Object>) field(mv5, "ents")).values()) {
                String n = (String) acc(e, "name");
                word.put(n, (String) acc(e, "word"));
                event.put(n, (Boolean) acc(e, "event"));
                eventClauses.put(n, (List<String>) acc(e, "clauseTexts"));
                Map<String, String[]> ps = new LinkedHashMap<>();
                for (Object p : ((Map<String, Object>) acc(e, "props")).values())
                    ps.put((String) acc(p, "phrase"), new String[] {(String) acc(p, "kind"), (String) acc(p, "cls")});
                props.put(n, ps);
            }
        }
    }

    private static final Map<String, M> MODELS = new LinkedHashMap<>();

    /**
     * Loads exp3/model-<name>.md through a derived copy in target/experiment1015g: (1) an action `probe` (no slots) is added so
     * that a single item can be wrapped in a rule without an action that refers to anything; (2) a prose naming line
     * ("Naming property: name — on Person, Pet and Company.") is rewritten to the form round 6 reads ("Person.name, Pet.name, ...").
     */
    static synchronized M model(String name) {
        M hit = MODELS.get(name);
        if (hit != null) return hit;
        try {
            Path src = Path.of(exp3(), "model-" + name + ".md");
            List<String> out = new ArrayList<>();
            boolean inActions = false, added = false;
            for (String l : Files.readAllLines(src)) {
                String t = l.trim();
                if (t.startsWith("## ")) {
                    if (inActions && !added) { out.add("- `probe`"); added = true; }
                    inActions = t.toLowerCase().startsWith("## action");
                }
                Matcher nm = Pattern.compile("^Naming property:\\s*([a-z ]+?)\\s*[—–-]+\\s*on\\s+([^.]+)(\\..*)?$").matcher(t);
                if (nm.matches()) {
                    List<String> parts = new ArrayList<>();
                    for (String ty : nm.group(2).split(",|\\band\\b")) if (!ty.isBlank()) parts.add(ty.trim() + "." + nm.group(1).trim());
                    out.add("Naming property: " + String.join(", ", parts));
                    continue;
                }
                out.add(l);
            }
            if (!added) { if (!inActions) out.add("## Actions"); out.add("- `probe`"); }
            Files.createDirectories(WORK);
            Path p = WORK.resolve("model-" + name + ".md");
            Files.write(p, out);
            Object mv6 = call(cls(P6 + "E"), null, "load", p);
            M m = new M(name, mv6, p);
            MODELS.put(name, m);
            return m;
        } catch (Exception e) {
            throw new IllegalStateException("cannot load model " + name, e);
        }
    }

    // ---------------------------------------------------------------- L0

    record Diag(int line, String cat, String reason, String text) {}

    record R4(String status, String tree, List<Diag> diags) {}

    @SuppressWarnings("unchecked")
    static R4 check4(M m, String text) {
        Object r = call(cls(P5 + "D"), null, "check", text, m.mv5, true);
        List<Diag> ds = new ArrayList<>();
        for (Object d : (List<Object>) acc(r, "diags")) ds.add(new Diag((Integer) acc(d, "line"), (String) acc(d, "cat"), (String) acc(d, "reason"), (String) acc(d, "text")));
        return new R4((String) acc(r, "status"), (String) acc(r, "tree"), ds);
    }

    // ---------------------------------------------------------------- L1

    record Item(int line, String body, String kind, List<String> flat, List<String> canon, String diag, int distinct, List<String> readings) {}

    record R6(String status, String tree, String diags, List<Item> items, String expanded) {}

    @SuppressWarnings("unchecked")
    static R6 check6(M m, String text) {
        try {
            Class<?> fc = cls(P6 + "F");
            Object gt = null;
            for (Object c : cls(P6 + "F$Policy").getEnumConstants()) if (c.toString().equals("GT")) gt = c;
            Constructor<?> k = fc.getDeclaredConstructors()[0];
            k.setAccessible(true);
            Object f = k.newInstance(m.mv6, gt);
            Object r = call(fc, f, "check", text);
            List<Item> items = new ArrayList<>();
            for (Object i : (List<Object>) acc(r, "items"))
                items.add(new Item((Integer) acc(i, "line"), (String) acc(i, "body"), (String) acc(i, "kind"), (List<String>) acc(i, "flat"), (List<String>) acc(i, "canon"),
                        (String) acc(i, "diag"), (Integer) acc(i, "distinct"), (List<String>) acc(i, "readings")));
            return new R6((String) acc(r, "status"), (String) acc(r, "tree"), (String) acc(r, "diags"), items, (String) acc(r, "expanded"));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        } catch (RuntimeException e) {
            return new R6("CRASH", "", "line 0: CRASH " + e, List.of(), text);
        }
    }

    record Rw(int line, String from, String to, String how) {}

    /** the round 5 layer alone (as round 6 calls it): only used to read which canonical line a single-line rewrite produced. */
    @SuppressWarnings("unchecked")
    static List<Rw> rewrites5(M m, String text) {
        Object o = call(cls(P6 + "E"), null, "check", m.mv6, text);
        List<Rw> out = new ArrayList<>();
        for (Object r : (List<Object>) acc(o, "rewrites")) out.add(new Rw((Integer) acc(r, "line"), (String) acc(r, "from"), (String) acc(r, "to"), (String) acc(r, "how")));
        return out;
    }

    // ---------------------------------------------------------------- tokens, shapes

    @SuppressWarnings("unchecked")
    static List<String> tokens(String s) { return (List<String>) call(cls(P4 + "Tok"), null, "tokens", s); }

    static String text(List<String> t) { return (String) call(cls(P4 + "Tok"), null, "text", t); }

    static String singular(String w) { return (String) call(cls(P4 + "Model"), null, "singular", w); }

    static String plural(String w) { return (String) call(cls(P4 + "Model"), null, "plural", w); }

    /** the condition shapes the round 4 checker registers with schema v2.1 on: {template name, pattern, display, merged slot or null}. */
    @SuppressWarnings("unchecked")
    static List<String[]> condEntries(M m) {
        try {
            Class<?> cc = cls(P4 + "Checker");
            Constructor<?> k = null;
            for (Constructor<?> c : cc.getDeclaredConstructors()) if (c.getParameterCount() == 2) k = c;
            k.setAccessible(true);
            Object ch = k.newInstance(m.raw4, true);
            List<String[]> out = new ArrayList<>();
            for (String[] e : (List<String[]>) field(cc, ch, "condEntries")) out.add(e.clone());
            return out;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** round 5 closed tables (read, not copied): critical words, equivalence pairs, ignorable words, contraction regex. */
    @SuppressWarnings("unchecked")
    static java.util.Set<String> r5Critical() { return (java.util.Set<String>) field(cls(P5 + "Morph"), null, "CRITICAL"); }

    static String[][] r5Equiv() { return (String[][]) field(cls(P5 + "Morph"), null, "EQUIV"); }

    @SuppressWarnings("unchecked")
    static java.util.Set<String> r5Ignorable() { return (java.util.Set<String>) field(cls(P5 + "Morph"), null, "IGNORABLE"); }

    static String r5Contractions() { return (String) field(cls(P5 + "Morph"), null, "CONTRACTIONS"); }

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
                throw new IllegalStateException(e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException(c + "." + name);
    }

    static Object acc(Object o, String name) { return call(o.getClass(), o, name); }

    static Object field(Object target, String name) { return field(target.getClass(), target, name); }

    static Object field(Class<?> c, Object target, String name) {
        try {
            Field f = c.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
