package io.casehub.template.registry.nlp.svo.experiment1015d;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** THROWAWAY experiment (#1015 round 4, copied unchanged from round 3): data-model descriptor loaded from a model-*.md file, plus the derived lexicon. */
final class Model {

    enum Kind { NUMBER, MONEY, DATE, TEXT, BOOL, ENUM, ENTITY, LIST, DURATION }

    record VType(Kind kind, String cls) {
        @Override public String toString() { return cls == null ? kind.name().toLowerCase() : kind == Kind.ENTITY ? cls : kind.name().toLowerCase() + "<" + cls + ">"; }
    }

    record Prop(String owner, String phrase, VType type) {
        String canon() { return phrase.replace(' ', '_'); }
    }

    static final class Entity {
        final String name;
        final String word;
        final boolean event;
        final List<List<String>> clauses = new ArrayList<>();
        final List<String> clauseTexts = new ArrayList<>();
        final Map<String, Prop> props = new LinkedHashMap<>();
        Entity(String name, String word, boolean event) { this.name = name; this.word = word; this.event = event; }
    }

    record Slot(List<String> options) {}

    /** elems: String literal token, or Slot. */
    record ActionShape(String text, List<Object> elems) {}

    String name = "?";
    String defaultCorrelation;
    final Map<String, Entity> entities = new LinkedHashMap<>();
    final Map<String, String> typeWords = new LinkedHashMap<>();
    final Map<String, String> typePlurals = new LinkedHashMap<>();
    final Map<String, List<String>> enums = new LinkedHashMap<>();
    final List<ActionShape> actions = new ArrayList<>();
    /** "Type|term" for defined terms. */
    final Set<String> terms = new LinkedHashSet<>();

    static Model load(Path file) throws IOException {
        Model m = new Model();
        String section = "";
        List<String[]> pending = new ArrayList<>();
        Pattern ent = Pattern.compile("^- \\*\\*(.+?)\\*\\*:?\\s*(.*)$");
        for (String line : Files.readAllLines(file)) {
            String t = line.trim();
            if (t.startsWith("# Data model:")) { m.name = t.substring(13).trim(); continue; }
            if (t.startsWith("## ")) { section = t.substring(3).trim().toLowerCase(); continue; }
            if (t.startsWith("Default correlation:")) { m.defaultCorrelation = t.substring(20).trim().toLowerCase(); continue; }
            if (!t.startsWith("- ")) continue;
            if (section.startsWith("action")) {
                String a = t.substring(2).trim().replace("`", "");
                List<Object> elems = new ArrayList<>();
                Matcher am = Pattern.compile("<[^>]+>|\\S+").matcher(a);
                while (am.find()) {
                    String g = am.group();
                    if (g.startsWith("<")) {
                        List<String> opts = new ArrayList<>();
                        for (String o : g.substring(1, g.length() - 1).split("\\|")) opts.add(o.trim());
                        elems.add(new Slot(opts));
                    } else {
                        elems.add(g.toLowerCase());
                    }
                }
                m.actions.add(new ActionShape(a, elems));
                continue;
            }
            Matcher mm = ent.matcher(t);
            if (!mm.matches()) continue;
            String name = mm.group(1).trim();
            String rest = mm.group(2);
            Entity e = new Entity(name, split(name), section.startsWith("event"));
            int c = rest.indexOf("clause:");
            if (c >= 0) {
                Matcher bt = Pattern.compile("`([^`]+)`").matcher(rest.substring(c));
                while (bt.find()) { e.clauses.add(Tok.tokens(bt.group(1))); e.clauseTexts.add(bt.group(1)); }
                rest = rest.substring(0, c).replaceAll("[\\s—–-]+$", "");
            }
            m.entities.put(name, e);
            m.typeWords.put(e.word, name);
            m.typePlurals.put(plural(e.word), name);
            pending.add(new String[] {name, rest});
        }
        for (String[] p : pending) {
            Entity e = m.entities.get(p[0]);
            for (String spec : splitTop(p[1])) {
                int o = spec.lastIndexOf('(');
                int cl = spec.lastIndexOf(')');
                if (o < 0 || cl < o) throw new IllegalArgumentException("bad property spec '" + spec + "' on " + p[0]);
                String phrase = spec.substring(0, o).trim().toLowerCase();
                String ty = spec.substring(o + 1, cl).trim();
                e.props.put(phrase, new Prop(p[0], phrase, m.vtype(p[0], phrase, ty)));
            }
        }
        return m;
    }

    private VType vtype(String owner, String phrase, String ty) {
        switch (ty) {
            case "text": return new VType(Kind.TEXT, null);
            case "number": return new VType(Kind.NUMBER, null);
            case "money": return new VType(Kind.MONEY, null);
            case "date": case "time": return new VType(Kind.DATE, null);
            case "yes/no": return new VType(Kind.BOOL, null);
            case "duration": return new VType(Kind.DURATION, null);
            default:
        }
        if (ty.startsWith("list of ")) {
            String el = ty.substring(8).trim();
            if (!entities.containsKey(el)) throw new IllegalArgumentException("unknown element type '" + el + "' on " + owner + "." + phrase);
            return new VType(Kind.LIST, el);
        }
        if (ty.contains("|")) {
            List<String> vals = new ArrayList<>();
            for (String v : ty.split("\\|")) vals.add(v.trim().toLowerCase());
            String cls = owner + "." + phrase;
            enums.put(cls, vals);
            return new VType(Kind.ENUM, cls);
        }
        if (entities.containsKey(ty)) return new VType(Kind.ENTITY, ty);
        throw new IllegalArgumentException("unknown type '" + ty + "' on " + owner + "." + phrase);
    }

    private static List<String> splitTop(String s) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch == '(') depth++;
            if (ch == ')') depth--;
            if (ch == ',' && depth == 0) { if (!sb.toString().isBlank()) out.add(sb.toString().trim()); sb.setLength(0); }
            else sb.append(ch);
        }
        if (!sb.toString().isBlank()) out.add(sb.toString().trim());
        return out;
    }

    static String split(String name) {
        return name.replaceAll("([A-Z]+)([A-Z][a-z])", "$1 $2").replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase();
    }

    static String plural(String phrase) {
        int sp = phrase.lastIndexOf(' ');
        String head = sp < 0 ? "" : phrase.substring(0, sp + 1);
        String w = sp < 0 ? phrase : phrase.substring(sp + 1);
        if (w.equals("person")) return head + "people";
        if (w.endsWith("ch") || w.endsWith("sh") || w.endsWith("s") || w.endsWith("x")) return head + w + "es";
        if (w.endsWith("y") && !w.matches(".*[aeiou]y")) return head + w.substring(0, w.length() - 1) + "ies";
        return head + w + "s";
    }

    static String singular(String phrase) {
        int sp = phrase.lastIndexOf(' ');
        String head = sp < 0 ? "" : phrase.substring(0, sp + 1);
        String w = sp < 0 ? phrase : phrase.substring(sp + 1);
        if (w.equals("people")) return head + "person";
        if (w.endsWith("sses") || w.endsWith("xes") || w.endsWith("ches") || w.endsWith("shes")) return head + w.substring(0, w.length() - 2);
        if (w.endsWith("ies")) return head + w.substring(0, w.length() - 3) + "y";
        if (w.endsWith("s") && !w.endsWith("ss")) return head + w.substring(0, w.length() - 1);
        return head + w;
    }

    Entity entity(String name) { return entities.get(name); }

    String word(String type) { return entities.get(type).word; }

    /** property by exact phrase, or by singular / plural variant of the phrase. */
    Prop prop(String type, String phrase) {
        Entity e = entities.get(type);
        if (e == null) return null;
        Prop p = e.props.get(phrase);
        if (p == null) p = e.props.get(singular(phrase));
        if (p == null) p = e.props.get(plural(phrase));
        return p;
    }

    List<Prop> dateProps(String type) {
        List<Prop> out = new ArrayList<>();
        for (Prop p : entities.get(type).props.values()) if (p.type().kind() == Kind.DATE) out.add(p);
        return out;
    }

    List<String> eventNames() {
        List<String> out = new ArrayList<>();
        for (Entity e : entities.values()) if (e.event) out.add(e.word);
        return out;
    }

    List<String> eventClauseForms() {
        List<String> out = new ArrayList<>();
        for (Entity e : entities.values()) {
            if (!e.event) continue;
            for (List<String> c : e.clauses) out.add(String.join(" ", c));
            String generic = (e.word.matches("^[aeiou].*") ? "an " : "a ") + e.word + " occurs";
            if (!out.contains(generic)) out.add(generic);
        }
        return out;
    }

    /** words a state-like modifier of this type may be: state words, yes/no properties, defined terms. */
    List<String> modifiers(String type) {
        List<String> out = new ArrayList<>();
        for (Prop p : entities.get(type).props.values()) {
            if (p.type().kind() == Kind.ENUM) out.addAll(enums.get(p.type().cls()));
            if (p.type().kind() == Kind.BOOL) out.add(p.phrase());
        }
        for (String t : terms) if (t.startsWith(type + "|")) out.add(t.substring(type.length() + 1));
        return out;
    }

    Set<String> lexicon() {
        Set<String> out = new LinkedHashSet<>(typeWords.keySet());
        for (Entity e : entities.values()) out.addAll(e.props.keySet());
        for (List<String> v : enums.values()) out.addAll(v);
        for (String t : terms) out.add(t.substring(t.indexOf('|') + 1));
        return out;
    }

    Set<String> vocabulary() {
        Set<String> out = new LinkedHashSet<>();
        for (String ph : lexicon()) {
            for (String w : ph.split(" ")) { out.add(w); out.add(singular(w)); out.add(plural(w)); }
        }
        for (String ph : typePlurals.keySet()) for (String w : ph.split(" ")) out.add(w);
        return out;
    }

    // ---------- distance helpers ----------

    static int lev(String a, String b) {
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] cur = new int[b.length() + 1];
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int c = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + c);
            }
            prev = cur;
        }
        return prev[b.length()];
    }

    /** closest candidates: edit distance, with a bonus for sharing a whole word. */
    static List<String> closest(String phrase, Collection<String> candidates, int n) {
        record Sc(String c, double d) {}
        List<Sc> l = new ArrayList<>();
        Set<String> words = new LinkedHashSet<>(List.of(phrase.split(" ")));
        for (String c : new LinkedHashSet<>(candidates)) {
            double d = lev(phrase, c);
            for (String w : c.split(" ")) if (words.contains(w) || words.contains(singular(w)) || words.contains(plural(w))) d -= 3;
            if (d <= Math.max(2, phrase.length() / 2)) l.add(new Sc(c, d));
        }
        l.sort(Comparator.comparingDouble(Sc::d));
        List<String> out = new ArrayList<>();
        for (Sc s : l) { if (out.size() >= n) break; out.add(s.c()); }
        return out;
    }
}
