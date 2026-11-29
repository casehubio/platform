package io.casehub.template.registry.nlp.svo.experiment1015f;

import io.casehub.template.registry.AnnotatedToken;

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

/**
 * THROWAWAY experiment (#1015 round 6): reflective facade over the UNCHANGED round 5 layer (experiment1015e: D, Morph),
 * which itself sits on the unchanged round 4 checker. Nothing of either is copied or edited.
 */
final class E {
    private static final String P5 = "io.casehub.template.registry.nlp.svo.experiment1015e.";

    record Prop(String phrase, String kind, String cls) {}

    record Rw(int line, String from, String to, String how) {}

    record Out(String status, String tree, String diags, List<Rw> rewrites) {
        boolean accepted() { return status.equals("ACCEPTED"); }
    }

    /** read-only view of the model, plus the two declarations only this layer reads. */
    static final class Mv {
        Object raw5;
        Map<String, String> typeWords, typePlurals;
        Map<String, List<String>> enums;
        final Map<String, String> word = new LinkedHashMap<>();
        final Map<String, Map<String, Prop>> props = new LinkedHashMap<>();
        /** type -> naming property phrase ('Naming property: Person.name, Pet.name'). */
        final Map<String, String> naming = new LinkedHashMap<>();
        /** alias -> declared spelling ('Also written: blond: blonde'). */
        final Map<String, String> alias = new LinkedHashMap<>();
    }

    static Class<?> cls(String n) {
        try { return Class.forName(P5 + n); } catch (ClassNotFoundException e) { throw new IllegalStateException(e); }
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

    static void set(Object target, String name, Object v) {
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, v);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static Mv load(Path file) throws Exception {
        Mv v = new Mv();
        v.raw5 = call(cls("D"), null, "load", file);
        call(cls("Morph"), null, "patchPlurals", v.raw5, file);
        Class<?> mc = v.raw5.getClass();
        v.typeWords = (Map<String, String>) field(mc, v.raw5, "typeWords");
        v.typePlurals = (Map<String, String>) field(mc, v.raw5, "typePlurals");
        v.enums = (Map<String, List<String>>) field(mc, v.raw5, "enums");
        for (Object e : ((Map<String, Object>) field(mc, v.raw5, "ents")).values()) {
            Map<String, Prop> ps = new LinkedHashMap<>();
            for (Object p : ((Map<String, Object>) acc(e, "props")).values())
                ps.put((String) acc(p, "phrase"), new Prop((String) acc(p, "phrase"), (String) acc(p, "kind"), (String) acc(p, "cls")));
            v.props.put((String) acc(e, "name"), ps);
            v.word.put((String) acc(e, "name"), (String) acc(e, "word"));
        }
        for (String l : Files.readAllLines(file)) {
            if (l.startsWith("Naming property:")) for (String s : l.substring(16).split(",")) { String[] sp = s.trim().split("\\."); if (sp.length == 2) v.naming.put(sp[0].trim(), sp[1].trim().toLowerCase()); }
            if (l.startsWith("Also written:")) for (String s : l.substring(13).split(",")) { String[] sp = s.trim().split(":"); if (sp.length == 2) v.alias.put(sp[1].trim().toLowerCase(), sp[0].trim().toLowerCase()); }
        }
        return v;
    }

    static void registerTerm(Mv m, String header) { call(cls("D"), null, "registerTerm", m.raw5, header); }

    /** the round 5 layer in its recommended configuration: three-class matching plus the attribute fallback. */
    @SuppressWarnings("unchecked")
    static Out check(Mv m, String text) {
        try {
            Class<?> cc = cls("Morph$Cfg");
            Constructor<?> k = cc.getDeclaredConstructors()[0];
            k.setAccessible(true);
            Object cfg = k.newInstance("F");
            set(cfg, "threeClass", true);
            set(cfg, "attr", true);
            Constructor<?> mk = cls("Morph").getDeclaredConstructors()[0];
            mk.setAccessible(true);
            Object morph = mk.newInstance(m.raw5, true, cfg);
            Object o = call(cls("Morph"), morph, "check", text);
            List<Rw> rws = new ArrayList<>();
            for (Object r : (List<Object>) acc(o, "rewrites")) rws.add(new Rw((Integer) acc(r, "line"), (String) acc(r, "from"), (String) acc(r, "to"), (String) acc(r, "how")));
            return new Out((String) acc(o, "status"), (String) acc(o, "tree"), (String) acc(o, "diags"), rws);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static List<String> tokens(String s) { return (List<String>) call(cls("D"), null, "tokens", s); }

    @SuppressWarnings("unchecked")
    static List<AnnotatedToken> annotated(String s) { return (List<AnnotatedToken>) call(cls("D"), null, "annotated", s); }

    static String text(List<String> t) { return (String) call(cls("D"), null, "text", t); }

    static String singular(String w) { return (String) call(cls("D"), null, "singular", w); }
}
