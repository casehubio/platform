package io.casehub.template.registry.nlp.svo.experiment1015g;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 8): variations — extra surface patterns mapped onto an existing clause shape.
 * Format (one variation per line, optional indented continuation lines):
 * <pre>
 * &lt;id&gt; [&lt;model&gt;|*] &lt;SHAPE&gt;: &lt;surface pattern&gt; [=&gt; &lt;role&gt; = &lt;template&gt; ; ...]
 *     origin: &lt;sentence that prompted it&gt;
 *     note: &lt;free text&gt;
 * </pre>
 * Matching is complete-match only (every token consumed), literals under the three-class rules (exact or round 5 closed
 * equivalences, contractions expanded, round 5 ignorable words dropped, '~verb' = generated regular forms, '(a|b)' listed
 * alternatives, '[x]' optional), typed slots checked against the model lexicon. No lemma matching.
 */
final class V {

    // ------------------------------------------------------------------ critical-word classes (round 5 CRITICAL, classified, plus the schema's unsupported words)

    static final Map<String, Set<String>> CLASSES = new LinkedHashMap<>();
    static {
        cls("NEGATION", "no not none never nor neither without nothing nobody n't");
        cls("COMPARATOR", "over under more less fewer greater than least most above below exceeds exceed exceeding equal equals same different higher lower");
        cls("QUANTIFIER", "every each all any some both only exactly another other several many few");
        cls("BOUNDARY", "between within before after until till since ago last next inclusive exclusive inclusively up from through");
        cls("MODALITY", "will would should must can could may might shall always usually");
        cls("CONDITION", "if unless when whenever while whereas except otherwise else but");
        cls("CONNECTIVE", "and or");
        cls("TENSE", "was were had did been being");
    }

    private static void cls(String name, String words) { CLASSES.put(name, new LinkedHashSet<>(List.of(words.split(" ")))); }

    static String classOf(String w) {
        for (var e : CLASSES.entrySet()) if (e.getValue().contains(w)) return e.getKey();
        return null;
    }

    static List<String> crit(List<String> toks) {
        List<String> out = new ArrayList<>();
        for (String t : toks) if (classOf(t) != null) out.add(t);
        out.sort(null);
        return out;
    }

    static Set<String> classes(List<String> toks) {
        Set<String> out = new TreeSet<>();
        for (String t : toks) { String c = classOf(t); if (c != null) out.add(c); }
        return out;
    }

    // ------------------------------------------------------------------ normalisation (round 5 tables, read through the facade)

    /** tokens of the round 4 tokenizer after round 5's contraction expansion, ignorable removal and closed equivalences; raw keeps the source case. */
    record Toks(List<String> low, List<String> raw) {}

    static Toks norm(String text) {
        String s = text.replaceAll(G.r5Contractions(), "$1 not").strip();
        while (s.endsWith(".")) s = s.substring(0, s.length() - 1).stripTrailing();
        List<String> low = new ArrayList<>(G.tokens(s)), raw = new ArrayList<>();
        String lb = s.toLowerCase();
        int cur = 0;
        for (String t : low) {
            String key = (t.startsWith("#") ? t.substring(1) : t).toLowerCase();
            int idx = lb.indexOf(key, cur);
            String r = t.startsWith("#") ? t.substring(1) : t;
            if (idx >= 0) { r = s.substring(idx, idx + key.length()); cur = idx + key.length(); }
            raw.add(r);
        }
        Set<String> ign = G.r5Ignorable();
        for (int k = low.size() - 1; k >= 0; k--) if (ign.contains(low.get(k))) { low.remove(k); raw.remove(k); }
        for (String[] e : G.r5Equiv()) {
            List<String> from = List.of(e[0].split(" ")), to = List.of(e[1].split(" "));
            for (int k = 0; k + from.size() <= low.size(); k++) {
                if (!low.subList(k, k + from.size()).equals(from)) continue;
                for (int q = 0; q < from.size(); q++) { low.remove(k); raw.remove(k); }
                low.addAll(k, to);
                raw.addAll(k, to);
            }
        }
        return new Toks(low, raw);
    }

    // ------------------------------------------------------------------ the variation

    sealed interface El permits Lit, Alt, Opt, Slot {}

    /** one literal token; forms = accepted surface tokens (more than one only for '~verb'). */
    record Lit(Set<String> forms) implements El {}

    record Alt(List<List<String>> alts) implements El {}

    record Opt(List<String> toks) implements El {}

    record Slot(String name, String type) implements El {}

    /** a binding template: String literal tokens and Slot references. */
    record Bind(String role, List<Object> parts) {}

    static final class Var {
        String id, scope, target, surface, origin, note, raw;
        final List<El> els = new ArrayList<>();
        final List<Bind> binds = new ArrayList<>();
        String error;
        int line;
        List<String> literalTokens() {
            List<String> out = new ArrayList<>();
            for (El e : els) {
                if (e instanceof Lit l) out.add(l.forms().iterator().next());
                if (e instanceof Alt a) for (List<String> x : a.alts()) out.addAll(x);
                if (e instanceof Opt o) out.addAll(o.toks());
            }
            return out;
        }
        List<Slot> slots() { List<Slot> s = new ArrayList<>(); for (El e : els) if (e instanceof Slot x) s.add(x); return s; }
        String text() {
            StringBuilder sb = new StringBuilder(id + " [" + scope + "] " + target + ": " + surface);
            if (!binds.isEmpty()) {
                List<String> bs = new ArrayList<>();
                for (Bind b : binds) { List<String> ps = new ArrayList<>(); for (Object p : b.parts()) ps.add(p instanceof Slot s ? "<" + s.name() + ">" : (String) p); bs.add(b.role() + " = " + String.join(" ", ps).replace(" 's", "'s")); }
                sb.append(" => ").append(String.join(" ; ", bs));
            }
            if (origin != null) sb.append("\n    origin: ").append(origin);
            if (note != null) sb.append("\n    note: ").append(note);
            return sb.toString();
        }
    }

    static final Set<String> TYPES = Set.of("any", "thing", "property", "value", "number", "money", "duration", "date", "text", "state", "name");
    private static final Pattern HEAD = Pattern.compile("^([A-Za-z0-9_.\\-]+)\\s+\\[([a-z]+|\\*)]\\s+([A-Za-z0-9_]+):\\s*(.+)$");

    static List<Var> load(List<Path> files) throws Exception {
        List<Var> out = new ArrayList<>();
        for (Path f : files) {
            int no = 0;
            Var last = null;
            for (String l : Files.readAllLines(f)) {
                no++;
                if (l.isBlank() || l.trim().startsWith("#")) continue;
                if (Character.isWhitespace(l.charAt(0)) && last != null) {
                    String t = l.trim();
                    if (t.startsWith("origin:")) last.origin = t.substring(7).trim();
                    else if (t.startsWith("note:")) last.note = t.substring(5).trim();
                    else if (last.error == null) last.error = "unknown continuation line: " + t;
                    continue;
                }
                last = parse(l.trim());
                last.line = no;
                out.add(last);
            }
        }
        return out;
    }

    static Var parse(String line) {
        Var v = new Var();
        v.raw = line;
        Matcher mm = HEAD.matcher(line);
        if (!mm.matches()) { v.id = "?"; v.scope = "*"; v.target = "?"; v.surface = line; v.error = "not of the form '<id> [<model>|*] <SHAPE>: <pattern> [=> <bindings>]'"; return v; }
        v.id = mm.group(1); v.scope = mm.group(2); v.target = mm.group(3);
        String rest = mm.group(4);
        String bind = null;
        int arrow = rest.indexOf("=>");
        if (arrow >= 0) { bind = rest.substring(arrow + 2).trim(); rest = rest.substring(0, arrow).trim(); }
        v.surface = rest;
        try {
            parseSurface(v, rest);
            if (bind != null) parseBinds(v, bind);
        } catch (IllegalArgumentException e) {
            v.error = e.getMessage();
        }
        return v;
    }

    private static List<String> litToks(String s) {
        List<String> out = new ArrayList<>();
        for (String w : norm(s).low()) out.add(w.startsWith("#") ? w.substring(1).toLowerCase() : w);
        return out;
    }

    private static void parseSurface(Var v, String s) {
        int i = 0, n = s.length();
        StringBuilder run = new StringBuilder();
        while (i < n) {
            char c = s.charAt(i);
            if (c == '<' || c == '(' || c == '[' || c == '~') {
                flush(v, run);
                char close = c == '<' ? '>' : c == '(' ? ')' : c == '[' ? ']' : ' ';
                int j = c == '~' ? i + 1 : s.indexOf(close, i + 1);
                if (c == '~') { while (j < n && Character.isLetter(s.charAt(j))) j++; }
                else if (j < 0) throw new IllegalArgumentException("unclosed '" + c + "'");
                String in = s.substring(i + 1, j);
                if (c == '<') {
                    String[] p = in.split(":");
                    String name = p[0].trim(), type = p.length > 1 ? p[1].trim() : "any";
                    if (!name.matches("[a-z][a-z0-9-]*")) throw new IllegalArgumentException("bad slot name '" + name + "'");
                    if (!TYPES.contains(type)) throw new IllegalArgumentException("unknown slot type '" + type + "' (types: " + new TreeSet<>(TYPES) + ")");
                    v.els.add(new Slot(name, type));
                } else if (c == '(') {
                    List<List<String>> alts = new ArrayList<>();
                    for (String a : in.split("\\|")) { if (a.contains("<")) throw new IllegalArgumentException("no slot inside '( | )'"); List<String> t = litToks(a); if (t.isEmpty()) throw new IllegalArgumentException("empty alternative"); alts.add(t); }
                    v.els.add(new Alt(alts));
                } else if (c == '[') {
                    if (in.contains("<")) throw new IllegalArgumentException("no slot inside '[ ]'");
                    v.els.add(new Opt(litToks(in)));
                } else {
                    v.els.add(new Lit(forms(in.toLowerCase())));
                    i = j;
                    continue;
                }
                i = j + 1;
                continue;
            }
            run.append(c);
            i++;
        }
        flush(v, run);
        if (v.els.isEmpty()) throw new IllegalArgumentException("empty pattern");
    }

    private static void flush(Var v, StringBuilder run) {
        String s = run.toString().trim();
        run.setLength(0);
        if (s.isEmpty()) return;
        for (String t : litToks(s)) v.els.add(new Lit(Set.of(t)));
    }

    /** generated regular forms of a content verb: base, third person, past / participle, -ing. A closed set, not lemma matching. */
    static Set<String> forms(String b) {
        Set<String> f = new LinkedHashSet<>();
        f.add(b);
        if (b.matches(".*(s|sh|ch|x|z)")) f.add(b + "es");
        else if (b.matches(".*[^aeiou]y")) f.add(b.substring(0, b.length() - 1) + "ies");
        else f.add(b + "s");
        if (b.endsWith("e")) { f.add(b + "d"); f.add(b.substring(0, b.length() - 1) + "ing"); }
        else if (b.matches(".*[^aeiou]y")) { f.add(b.substring(0, b.length() - 1) + "ied"); f.add(b + "ing"); }
        else { f.add(b + "ed"); f.add(b + "ing"); }
        return f;
    }

    private static void parseBinds(Var v, String s) {
        Map<String, Slot> slots = new LinkedHashMap<>();
        for (Slot x : v.slots()) slots.put(x.name(), x);
        for (String b : s.split(";")) {
            if (b.isBlank()) continue;
            int eq = b.indexOf('=');
            if (eq < 0) throw new IllegalArgumentException("binding without '=': " + b.trim());
            String role = b.substring(0, eq).trim();
            String tpl = b.substring(eq + 1).trim();
            List<Object> parts = new ArrayList<>();
            Matcher mm = Pattern.compile("<([a-z][a-z0-9-]*)>|'s|[^\\s<']+").matcher(tpl);
            while (mm.find()) {
                if (mm.group(1) != null) {
                    Slot x = slots.get(mm.group(1));
                    if (x == null) throw new IllegalArgumentException("binding '" + role + "' uses <" + mm.group(1) + ">, which the pattern does not have");
                    parts.add(x);
                } else parts.add(mm.group().toLowerCase());
            }
            if (parts.isEmpty()) throw new IllegalArgumentException("empty binding for '" + role + "'");
            v.binds.add(new Bind(role, parts));
        }
    }

    // ------------------------------------------------------------------ targets: the clause shapes of the checker

    /** id -> {display pattern with <role> slots}, per model; condition shapes (first pattern of each template) and event shapes. */
    static final class Shapes {
        final Map<String, List<String>> patterns = new LinkedHashMap<>();
        String canonical(String id) { List<String> p = patterns.get(id); return p == null ? null : p.get(0); }
        Set<String> roles(String id) {
            Set<String> r = new LinkedHashSet<>();
            Matcher mm = Pattern.compile("<([a-z-]+)>").matcher(canonical(id));
            while (mm.find()) r.add(mm.group(1));
            return r;
        }
    }

    private static final Map<String, Shapes> SHAPES = new LinkedHashMap<>();

    static synchronized Shapes shapes(G.M m) {
        Shapes hit = SHAPES.get(m.name);
        if (hit != null) return hit;
        Shapes s = new Shapes();
        for (String[] e : G.condEntries(m)) s.patterns.computeIfAbsent(e[0], k -> new ArrayList<>()).add(e[2]);
        for (var e : m.event.entrySet()) {
            if (!e.getValue()) continue;
            for (String c : m.eventClauses.get(e.getKey())) s.patterns.computeIfAbsent("EVENT_" + m.word.get(e.getKey()).replaceAll("[^a-z0-9]", "_"), k -> new ArrayList<>()).add(c.toLowerCase());
        }
        s.patterns.computeIfAbsent("EVENT_OCCURS", k -> new ArrayList<>()).add("<event> occurs");
        SHAPES.put(m.name, s);
        return s;
    }

    // ------------------------------------------------------------------ static checks (a) and (b)

    static final Map<String, Set<String>> ROLE_TYPES = new LinkedHashMap<>();
    static {
        for (String r : List.of("property")) ROLE_TYPES.put(r, Set.of("any", "property"));
        for (String r : List.of("value")) ROLE_TYPES.put(r, Set.of("any", "value", "number", "money", "text", "state", "date", "property"));
        for (String r : List.of("low", "high")) ROLE_TYPES.put(r, Set.of("any", "value", "number", "money"));
        ROLE_TYPES.put("count", Set.of("any", "number"));
        ROLE_TYPES.put("duration", Set.of("any", "duration"));
        for (String r : List.of("date", "other-date")) ROLE_TYPES.put(r, Set.of("any", "date", "property"));
        for (String r : List.of("thing", "other-thing", "owner", "things", "event", "anchor")) ROLE_TYPES.put(r, Set.of("any", "thing", "name"));
    }

    /** (a) well-formed for this model; null if fine. */
    static String wellFormed(Var v, G.M m) {
        if (v.error != null) return v.error;
        if (!v.scope.equals("*") && !v.scope.equals(m.name)) return "scoped to model '" + v.scope + "'";
        Shapes s = shapes(m);
        if (!s.patterns.containsKey(v.target)) return "'" + v.target + "' is not a clause shape of the checker for model " + m.name + " (see clause-shapes.md)";
        Set<String> roles = s.roles(v.target);
        Set<String> names = new LinkedHashSet<>();
        for (Slot x : v.slots()) if (!names.add(x.name())) return "slot <" + x.name() + "> appears twice in the pattern";
        Map<String, Bind> binds = new LinkedHashMap<>();
        if (v.binds.isEmpty()) {
            for (Slot x : v.slots()) binds.put(x.name(), new Bind(x.name(), List.of(x)));
        } else for (Bind b : v.binds) if (binds.put(b.role(), b) != null) return "role '" + b.role() + "' is bound twice";
        for (String r : binds.keySet()) if (!roles.contains(r)) return "the shape " + v.target + " has no slot '" + r + "' (its slots: " + roles + ")";
        for (String r : roles) if (!binds.containsKey(r)) return "the shape's slot '" + r + "' is not bound (bind every slot of " + s.canonical(v.target) + ")";
        Map<String, Integer> use = new LinkedHashMap<>();
        for (Bind b : binds.values()) for (Object p : b.parts()) if (p instanceof Slot x) use.merge(x.name(), 1, Integer::sum);
        for (Slot x : v.slots()) {
            int u = use.getOrDefault(x.name(), 0);
            if (u != 1) return "slot <" + x.name() + "> is used " + u + " times in the bindings (exactly once required)";
        }
        for (Bind b : binds.values()) {
            if (b.parts().size() == 1 && b.parts().get(0) instanceof Slot x && !ROLE_TYPES.getOrDefault(b.role(), Set.of("any")).contains(x.type()))
                return "slot <" + x.name() + ":" + x.type() + "> cannot fill the shape's slot '" + b.role() + "' (allowed types: " + new TreeSet<>(ROLE_TYPES.get(b.role())) + ")";
        }
        for (int k = 0; k + 1 < v.els.size(); k++)
            if (v.els.get(k) instanceof Slot a && v.els.get(k + 1) instanceof Slot b && a.type().equals("any") && b.type().equals("any"))
                return "adjacent untyped slots <" + a.name() + "> <" + b.name() + ">: type at least one of them";
        return null;
    }

    /** (b) critical-word classes of the literal text equal those of one pattern of the target shape; binding literals carry no critical word. */
    static String critical(Var v, G.M m) {
        Set<String> mine = classes(v.literalTokens());
        Shapes s = shapes(m);
        List<Set<String>> theirs = new ArrayList<>();
        for (String p : s.patterns.get(v.target)) theirs.add(classes(litToks(p.replaceAll("<[a-z-]+>", " "))));
        boolean ok = false;
        for (Set<String> t : theirs) if (t.equals(mine)) ok = true;
        if (!ok) return "critical-word classes of the variation " + mine + " differ from those of the shape " + v.target + " " + (theirs.size() == 1 ? theirs.get(0) : theirs) + " (literal words: " + v.literalTokens() + ")";
        for (Bind b : v.binds) for (Object p : b.parts()) if (p instanceof String w && classOf(w) != null)
            return "binding '" + b.role() + "' adds the critical word '" + w + "' (" + classOf(w) + ")";
        for (El e : v.els) if (e instanceof Opt o && !classes(o.toks()).isEmpty()) return "optional part [" + String.join(" ", o.toks()) + "] contains a critical word: a critical word may never be optional";
        for (El e : v.els) if (e instanceof Alt a) {
            Set<String> c0 = classes(a.alts().get(0));
            for (List<String> x : a.alts()) if (!crit(x).equals(crit(a.alts().get(0))) || !classes(x).equals(c0))
                return "alternatives " + a.alts() + " differ in their critical words: alternatives may only differ in non-critical words";
        }
        return null;
    }

    // ------------------------------------------------------------------ matching

    record Match(Var v, Map<String, List<Integer>> spans, String rendered) {}

    static final int MAX_ALIGN = 40;
    static final long MAX_STEPS = 200_000;

    /** words of the model lexicon (type words, plurals, property phrases, state words) as phrases, for slot exemptions and typing. */
    static final class Lex {
        final Set<List<String>> phrases = new LinkedHashSet<>();
        final Set<String> typeWords = new LinkedHashSet<>(), propWords = new LinkedHashSet<>(), dateWords = new LinkedHashSet<>(), states = new LinkedHashSet<>();
        Lex(G.M m) {
            for (String w : m.typeWords.keySet()) { phrases.add(List.of(w.split(" "))); for (String x : w.split(" ")) typeWords.add(x); }
            for (String w : m.typePlurals.keySet()) { phrases.add(List.of(w.split(" "))); for (String x : w.split(" ")) typeWords.add(x); }
            for (var e : m.props.values()) for (var p : e.entrySet()) {
                phrases.add(List.of(p.getKey().split(" ")));
                for (String x : p.getKey().split(" ")) { propWords.add(x); propWords.add(G.plural(x)); }
                if (p.getValue()[0].equals("DATE")) for (String x : p.getKey().split(" ")) dateWords.add(x);
            }
            for (List<String> vs : m.enums.values()) for (String x : vs) { phrases.add(List.of(x.split(" "))); states.add(x); }
        }
    }

    private static final Map<String, Lex> LEX = new LinkedHashMap<>();

    static synchronized Lex lex(G.M m) { return LEX.computeIfAbsent(m.name, k -> new Lex(m)); }

    private static final Set<String> PRONOUNS = Set.of("he", "she", "it", "they", "him", "her", "them", "his", "its", "their");
    private static final Set<String> NUMWORDS = Set.of("one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten");
    private static final Set<String> UNITS = Set.of("second", "seconds", "minute", "minutes", "hour", "hours", "day", "days", "week", "weeks", "month", "months", "year", "years");

    /** why a token span cannot fill a slot, or null. The runtime guard of check (b): no slot ever captures a critical word. */
    static String slotGuard(Slot slot, String role, List<String> low, List<String> raw, Lex lx) {
        int n = low.size();
        boolean[] covered = new boolean[n];
        for (int k = 0; k < n; k++) for (List<String> p : lx.phrases) {
            if (p.size() < 2 || k + p.size() > n || !low.subList(k, k + p.size()).equals(p)) continue;
            for (int q = 0; q < p.size(); q++) covered[k + q] = true;
        }
        for (int k = 0; k < n; k++) {
            String w = low.get(k);
            if (w.startsWith("\"") || covered[k] || classOf(w) == null) continue;
            if (w.equals("other") && k > 0 && low.get(k - 1).equals("the")) continue;
            if (w.equals("another") && k == 0 && ("thing".equals(role) || "other-thing".equals(role))) continue;
            return "slot <" + slot.name() + "> would capture the critical word '" + w + "'";
        }
        String t = slot.type();
        String one = n == 1 ? low.get(0) : null;
        switch (t) {
            case "number": if (one == null || !(one.matches("\\d+(\\.\\d+)?") || NUMWORDS.contains(one))) return "not a number"; break;
            case "money": if (one == null || !one.matches("\\$[\\d,]+(\\.\\d+)?")) return "not an amount"; break;
            case "duration": if (n != 2 || !(low.get(0).matches("\\d+") || NUMWORDS.contains(low.get(0))) || !UNITS.contains(low.get(1))) return "not a duration"; break;
            case "text": if (one == null || !one.startsWith("\"")) return "not quoted text"; break;
            case "state": if (!lx.states.contains(String.join(" ", low))) return "not a state word of the model"; break;
            case "name": if (n != 1 || !raw.get(0).matches("[A-Z][a-z]+")) return "not a name"; break;
            case "thing": {
                boolean ok = false;
                for (int k = 0; k < n; k++) if (lx.typeWords.contains(low.get(k)) || PRONOUNS.contains(low.get(k)) || raw.get(k).matches("[A-Z][a-z]+")) ok = true;
                if (!ok) return "names no thing";
                break;
            }
            case "property": {
                boolean ok = false;
                for (String w : low) if (lx.propWords.contains(w)) ok = true;
                if (!ok) return "names no property";
                break;
            }
            case "date": {
                boolean ok = false;
                for (String w : low) if (lx.dateWords.contains(w) || w.matches("\\d{4}-\\d{2}-\\d{2}")) ok = true;
                if (!ok) return "names no date";
                break;
            }
            default:
        }
        return null;
    }

    /** every complete alignment of v over the tokens, rendered as the target shape's canonical line. */
    static List<Match> match(Var v, G.M m, Toks t) {
        List<Match> out = new ArrayList<>();
        Map<String, String> roleOf = new LinkedHashMap<>();
        if (v.binds.isEmpty()) for (Slot x : v.slots()) roleOf.put(x.name(), x.name());
        else for (Bind b : v.binds) for (Object p : b.parts()) if (p instanceof Slot x) roleOf.put(x.name(), b.parts().size() == 1 ? b.role() : "part");
        long[] steps = {0};
        rec(v, m, t, 0, 0, new LinkedHashMap<>(), roleOf, out, steps);
        return out;
    }

    private static void rec(Var v, G.M m, Toks t, int e, int j, Map<String, List<Integer>> spans, Map<String, String> roleOf, List<Match> out, long[] steps) {
        if (out.size() >= MAX_ALIGN || ++steps[0] > MAX_STEPS) return;
        int n = t.low().size();
        if (e == v.els.size()) {
            if (j == n) out.add(new Match(v, new LinkedHashMap<>(spans), render(v, m, t, spans)));
            return;
        }
        El el = v.els.get(e);
        if (el instanceof Lit l) {
            if (j < n && l.forms().contains(t.low().get(j))) rec(v, m, t, e + 1, j + 1, spans, roleOf, out, steps);
        } else if (el instanceof Alt a) {
            for (List<String> x : a.alts()) if (j + x.size() <= n && t.low().subList(j, j + x.size()).equals(x)) rec(v, m, t, e + 1, j + x.size(), spans, roleOf, out, steps);
        } else if (el instanceof Opt o) {
            if (j + o.toks().size() <= n && t.low().subList(j, j + o.toks().size()).equals(o.toks())) rec(v, m, t, e + 1, j + o.toks().size(), spans, roleOf, out, steps);
            rec(v, m, t, e + 1, j, spans, roleOf, out, steps);
        } else if (el instanceof Slot s) {
            Lex lx = lex(m);
            for (int end = j + 1; end <= n; end++) {
                if (slotGuard(s, roleOf.get(s.name()), t.low().subList(j, end), t.raw().subList(j, end), lx) != null) {
                    // a critical word inside the span blocks every longer span too
                    if (classOf(t.low().get(end - 1)) != null) {
                        String w = t.low().get(end - 1);
                        boolean exempt = w.equals("other") || w.equals("another") || covered(t.low(), end - 1, lx);
                        if (!exempt) break;
                    }
                    continue;
                }
                spans.put(s.name(), List.of(j, end));
                rec(v, m, t, e + 1, end, spans, roleOf, out, steps);
                spans.remove(s.name());
            }
        }
    }

    private static boolean covered(List<String> low, int k, Lex lx) {
        for (List<String> p : lx.phrases) {
            if (p.size() < 2) continue;
            for (int s = Math.max(0, k - p.size() + 1); s <= k; s++) if (s + p.size() <= low.size() && low.subList(s, s + p.size()).equals(p)) return true;
        }
        return false;
    }

    private static final Map<String, String> POSS = Map.of("he", "his", "she", "her", "it", "its", "they", "their");

    static String render(Var v, G.M m, Toks t, Map<String, List<Integer>> spans) {
        Shapes s = shapes(m);
        String out = s.canonical(v.target);
        Map<String, List<Object>> binds = new LinkedHashMap<>();
        if (v.binds.isEmpty()) for (Slot x : v.slots()) binds.put(x.name(), List.of(x));
        else for (Bind b : v.binds) binds.put(b.role(), b.parts());
        for (var b : binds.entrySet()) {
            StringBuilder sb = new StringBuilder();
            List<Object> parts = b.getValue();
            for (int k = 0; k < parts.size(); k++) {
                Object p = parts.get(k);
                String piece;
                if (p instanceof Slot x) {
                    List<Integer> sp = spans.get(x.name());
                    List<String> raw = new ArrayList<>(t.raw().subList(sp.get(0), sp.get(1)));
                    boolean possAfter = k + 1 < parts.size() && "'s".equals(parts.get(k + 1));
                    if (possAfter && raw.size() == 1 && POSS.containsKey(raw.get(0).toLowerCase())) { raw.set(0, POSS.get(raw.get(0).toLowerCase())); parts = new ArrayList<>(parts); parts.remove(k + 1); }
                    piece = join(raw);
                } else piece = (String) p;
                if (piece.equals("'s")) { sb.append("'s"); continue; }
                if (sb.length() > 0) sb.append(' ');
                sb.append(piece);
            }
            out = out.replace("<" + b.getKey() + ">", sb.toString());
        }
        return out;
    }

    static String join(List<String> raw) {
        StringBuilder sb = new StringBuilder();
        for (String x : raw) {
            if (x.equals("'s") || x.equals(",") || x.equals(".")) { sb.append(x); continue; }
            if (sb.length() > 0) sb.append(' ');
            sb.append(x);
        }
        return sb.toString();
    }
}
