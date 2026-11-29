package io.casehub.template.registry.nlp.svo.experiment1015b;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.ElementKind;
import io.casehub.template.registry.ElementTrace;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizer;
import io.casehub.template.registry.nlp.svo.StructuralMatcher;
import io.casehub.template.registry.nlp.svo.experiment1015b.M.Kind;
import io.casehub.template.registry.nlp.svo.experiment1015b.M.Prop;
import io.casehub.template.registry.nlp.svo.experiment1015b.NP.Ref;
import io.casehub.template.registry.nlp.svo.experiment1015b.NP.Unresolved;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** THROWAWAY experiment (#1015 round 2): clause shapes over the real StructuralMatcher, several slot-splitting strategies. */
final class D {

    /**
     * GREEDY: unmodified matcher.matchWithTrace + completeness derived from the trace (round 1 STRICT).
     * ALL: test-side exhaustive alignment over the real compiled elements (round 1 ALLSPLITS).
     * LEXFIRST: longest-match lexicon scan replaces known phrases by one placeholder token, then GREEDY.
     * LEXFIRST_RAW: union of LEXFIRST and GREEDY-on-raw-tokens candidates.
     */
    enum Split { GREEDY, ALL, LEXFIRST, LEXFIRST_RAW }

    record Shape(String name, List<String> patterns, Function<Map<String, String>, String> binder) {}

    record Outcome(String status, String binding, List<String> notes, int candidates, int work) {
        boolean accepted() { return status.equals("ACCEPT"); }
        String shortForm() { return accepted() ? binding : status; }
    }

    static final OpenNlpTokenizer TOK = new OpenNlpTokenizer();
    private static final Map<String, List<AnnotatedToken>> CACHE = new java.util.HashMap<>();
    static List<AnnotatedToken> tok(String text) { return CACHE.computeIfAbsent(text, TOK::tokenize); }
    private static final Pattern QUOTE =Pattern.compile("[\"“][^\"“”]*[\"”]");
    private static final Set<String> ARTICLES = Set.of("the", "a", "an");

    final M lex;
    final NP r;
    final boolean ext;
    final List<Shape> shapes = new ArrayList<>();
    final Map<String, StructuralMatcher> compiled = new LinkedHashMap<>();
    final List<String> compileErrors = new ArrayList<>();
    /** literals match on surface form only (no lemma equality). Applies to ALL mode. */
    boolean surfaceOnly;
    /** replace quoted text by one token before tokenising. */
    boolean preQuote;
    /** EQ may compare two entity references of the same type. */
    boolean entityEq;
    private int work;
    private final List<String[]> scanPhrases = new ArrayList<>();

    D(M lex, boolean ext) {
        this.lex = lex;
        this.r = new NP(lex);
        this.ext = ext;
        for (String p : lex.scanPhrases()) scanPhrases.add(p.split(" "));
        // ---- round 1 shapes, verbatim ----
        shape("GT", f -> cmp("GT", f), "${s} is over ${v}", "${s} is more than ${v}", "${s} is greater than ${v}", "${s} exceeds ${v}");
        shape("LT", f -> cmp("LT", f), "${s} is under ${v}", "${s} is less than ${v}", "${s} is below ${v}");
        shape("GE", f -> cmp("GE", f), "${s} is at least ${v}", "${s} is no less than ${v}", "${s} is ${v} or more");
        shape("LE", f -> cmp("LE", f), "${s} is at most ${v}", "${s} is no more than ${v}", "${s} is ${v} or less");
        shape("EQ", f -> cmp("EQ", f), "${s} equals ${v}", "${s} is equal to ${v}", "${s} is [exactly] ${v}");
        shape("STATE", f -> state("STATE", f), "${s} is [currently] ${state}", "${s} is marked [as] ${state}");
        shape("NOT_STATE", f -> state("NOT_STATE", f), "${s} is not ${state}", "${s} is not marked [as] ${state}", "${s} is no longer ${state}");
        shape("HAS", f -> has("HAS", f, true), "${s} has ${thing}", "${s} has at least one ${thing}");
        shape("HAS_NO", f -> has("HAS_NO", f, false), "${s} has no ${thing}", "${s} does not have [any] ${thing}", "${s} doesn't have [any] ${thing}");
        shape("BETWEEN", f -> range("BETWEEN", f), "${s} is between ${lo} and ${hi}", "${s} is from ${lo} to ${hi}", "${s} is in the range ${lo} to ${hi}");
        shape("RANGE", f -> range("RANGE", f), "${s} is over ${lo} and under ${hi}", "${s} is more than ${lo} and less than ${hi}");
        shape("NO_IN_WINDOW", f -> window("NO_IN_WINDOW", f), "${s} has had no ${t} in ${dur}", "${s} has had no ${t} in the last ${n} days", "${s} has not had [a] ${t} for ${dur}");
        shape("ESCALATE", this::escalate, "escalate ${x} to ${team}", "escalate ${x} to the ${team} team");
        if (!ext) return;
        // ---- shapes promised by schema v0 / v1 that round 1 did not have ----
        shape("NE", f -> cmp("NE", f), "${s} is not ${v}", "${s} does not equal ${v}");
        shape("HAS_GE", f -> hasCount("HAS_GE", f), "${s} has at least ${q}");
        shape("HAS_LE", f -> hasCount("HAS_LE", f), "${s} has at most ${q}");
        shape("HAS_EQ", f -> hasCount("HAS_EQ", f), "${s} has exactly ${q}");
        shape("AGO_GT", f -> dateDur("AGO_GT", f), "${s} is more than ${dur} ago");
        shape("AWAY_GT", f -> dateDur("AWAY_GT", f), "${s} is more than ${dur} away");
        shape("WITHIN_LAST", f -> dateDur("WITHIN_LAST", f), "${s} is within the last ${dur}");
        shape("WITHIN_NEXT", f -> dateDur("WITHIN_NEXT", f), "${s} is within the next ${dur}");
        shape("IN_WINDOW", f -> window("IN_WINDOW", f), "${s} has had a ${t} in ${dur}");
        shape("TERM", f -> term("TERM", f), "${s} is ${term}");
        shape("NOT_TERM", f -> term("NOT_TERM", f), "${s} is not ${term}");
        shape("BECOMES", f -> state("BECOMES", f), "${s} becomes ${state}");
        shape("EXISTS", f -> "EXISTS(" + r.entity(f.get("x")).canon() + ")", "there is ${x}");
        shape("SUSPEND", f -> "SUSPEND(" + typed(f.get("x"), "Customer").canon() + ")", "suspend ${x}");
        shape("FLAG", f -> "FLAG(" + typed(f.get("x"), "Account").canon() + ")", "flag ${x} for review");
        shape("NOTIFY", f -> "NOTIFY(" + r.enumValue(f.get("who"), "Recipient", true).canon() + "," + r.entity(f.get("x")).canon() + ")",
                "notify ${who} about ${x}");
        shape("SET", this::set, "set ${p} to ${v}");
    }

    private void shape(String name, Function<Map<String, String>, String> binder, String... patterns) {
        shapes.add(new Shape(name, List.of(patterns), binder));
        for (String p : patterns) {
            try {
                compiled.put(p, StructuralMatcher.compile(p, TOK));
            } catch (RuntimeException e) {
                compileErrors.add(p + " -> " + e.getMessage());
            }
        }
    }

    // ---------- binders ----------

    private static final Set<Kind> ORDERED = EnumSet.of(Kind.NUMBER, Kind.MONEY, Kind.DATE);

    private Ref subject(String slot, String name) {
        Ref s = r.path(slot);
        Set<Kind> ok = EnumSet.copyOf(ORDERED);
        if (ext && (name.equals("EQ") || name.equals("NE"))) ok.add(Kind.STRING);
        if (entityEq && name.equals("EQ")) ok.add(Kind.ENTITY);
        if (!ok.contains(s.type().kind())) throw new Unresolved("'" + slot + "' is " + s.type() + ", not usable with " + name);
        return s;
    }

    private String cmp(String name, Map<String, String> f) {
        Ref s = subject(f.get("s"), name);
        return name + "(" + s.canon() + "," + r.value(f.get("v"), s.type()).canon() + ")";
    }

    private String range(String name, Map<String, String> f) {
        Ref s = subject(f.get("s"), name);
        return name + "(" + s.canon() + "," + r.value(f.get("lo"), s.type()).canon() + "," + r.value(f.get("hi"), s.type()).canon() + ")";
    }

    private String state(String name, Map<String, String> f) {
        Ref s = r.path(f.get("s"));
        if (s.type().kind() == Kind.ENUM)
            return name + "(" + s.canon() + "," + r.enumValue(f.get("state"), s.type().cls(), false).canon() + ")";
        if (s.type().kind() != Kind.ENTITY) throw new Unresolved("'" + f.get("s") + "' has no state");
        List<String> hits = new ArrayList<>();
        for (Prop p : lex.props.get(s.type().cls()).values()) {
            if (p.type().kind() != Kind.ENUM) continue;
            try {
                hits.add(name + "(" + s.canon() + "." + p.name() + "," + r.enumValue(f.get("state"), p.type().cls(), false).canon() + ")");
            } catch (Unresolved ignored) { }
        }
        if (hits.size() != 1) throw new Unresolved("'" + f.get("state") + "' matches " + hits.size() + " enum properties of " + s.canon());
        return hits.get(0);
    }

    private String term(String name, Map<String, String> f) {
        Ref s = r.entity(f.get("s"));
        return name + "(" + s.canon() + "," + r.term(f.get("term")) + ")";
    }

    private String has(String name, Map<String, String> f, boolean article) {
        Ref s = r.entity(f.get("s"));
        return name + "(" + r.relative(s, r.norm(f.get("thing")), article) + ")";
    }

    private String hasCount(String name, Map<String, String> f) {
        Ref s = r.entity(f.get("s"));
        List<String> q = r.norm(f.get("q"));
        if (q.size() < 2 || !q.get(0).matches("\\d+")) throw new Unresolved("'" + f.get("q") + "' does not start with a count");
        return name + "(" + r.relative(s, q.subList(1, q.size()), false) + "," + q.get(0) + ")";
    }

    private String dateDur(String name, Map<String, String> f) {
        Ref s = r.path(f.get("s"));
        if (s.type().kind() != Kind.DATE) throw new Unresolved("'" + f.get("s") + "' is " + s.type() + ", not a date");
        return name + "(" + s.canon() + "," + r.duration(f.get("dur")).canon() + ")";
    }

    private String window(String name, Map<String, String> f) {
        Ref s = r.entity(f.get("s"));
        String t = r.related(s.type().cls(), f.get("t"));
        String dur = f.containsKey("n") ? "dur:" + r.number(f.get("n")).canon().substring(4) + "day" : r.duration(f.get("dur")).canon();
        return name + "(" + s.canon() + "," + t + "," + dur + ")";
    }

    private String escalate(Map<String, String> f) {
        Ref x = r.entity(f.get("x"));
        return "ESCALATE(" + x.canon() + "," + r.enumValue(f.get("team"), "Team", true).canon() + ")";
    }

    private Ref typed(String slot, String cls) {
        Ref x = r.entity(slot);
        if (!x.type().cls().equals(cls)) throw new Unresolved("'" + slot + "' is a " + x.type().cls() + ", this action needs a " + cls);
        return x;
    }

    private String set(Map<String, String> f) {
        Ref p = r.path(f.get("p"));
        if (p.type().kind() == Kind.ENTITY || p.type().kind() == Kind.COLLECTION) throw new Unresolved("cannot set " + p.type());
        return "SET(" + p.canon() + "," + r.value(f.get("v"), p.type()).canon() + ")";
    }

    // ---------- structural matching ----------

    private List<Map<String, String>> greedy(StructuralMatcher m, List<AnnotatedToken> tokens) {
        work++;
        var tr = m.matchWithTrace(tokens, Map.of());
        if (tr.result().isEmpty()) return List.of();
        int consumed = 0;
        List<StructuralMatcher.Element> els = m.elements();
        List<ElementTrace> traces = tr.elements();
        for (int i = 0; i < traces.size(); i++) {
            ElementTrace t = traces.get(i);
            if (!t.matched()) {
                if (!els.get(i).optional()) return List.of();
                continue;
            }
            consumed += t.kind() == ElementKind.CLAUSE ? t.actual().split(" ").length : 1;
        }
        return consumed == tokens.size() ? List.of(tr.result().get().fields()) : List.of();
    }

    private void align(List<StructuralMatcher.Element> els, List<AnnotatedToken> toks, int ei, int ti,
                       Map<String, String> fields, List<Map<String, String>> out) {
        work++;
        if (ei == els.size()) {
            if (ti == toks.size()) out.add(new LinkedHashMap<>(fields));
            return;
        }
        StructuralMatcher.Element e = els.get(ei);
        if (e.kind() == ElementKind.LITERAL) {
            if (ti < toks.size() && literalMatches(toks.get(ti), e)) align(els, toks, ei + 1, ti + 1, fields, out);
            if (e.optional()) align(els, toks, ei + 1, ti, fields, out);
        } else {
            StringBuilder sb = new StringBuilder();
            for (int end = ti + 1; end <= toks.size(); end++) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(toks.get(end - 1).surface());
                fields.put(e.variableName(), sb.toString());
                align(els, toks, ei + 1, end, fields, out);
            }
            fields.remove(e.variableName());
        }
    }

    private boolean literalMatches(AnnotatedToken t, StructuralMatcher.Element e) {
        if (t.surface().equalsIgnoreCase(e.surface())) return true;
        return !surfaceOnly && t.lemma().equalsIgnoreCase(e.lemma());
    }

    /** Longest-match scan: known lexicon phrases become one placeholder token each. */
    List<AnnotatedToken> lexScan(List<AnnotatedToken> tokens, Map<String, String> expand) {
        List<AnnotatedToken> out = new ArrayList<>();
        int i = 0;
        while (i < tokens.size()) {
            int best = 0;
            for (String[] ph : scanPhrases) best = Math.max(best, matchAt(tokens, i, ph));
            if (best == 0) { out.add(tokens.get(i++)); continue; }
            StringBuilder sb = new StringBuilder();
            for (int j = i; j < i + best; j++) sb.append(j > i ? " " : "").append(tokens.get(j).surface());
            String ph = "LEX" + expand.size() + "X";
            expand.put(ph, sb.toString());
            out.add(new AnnotatedToken(ph, ph, "X", tokens.get(i).start(), tokens.get(i + best - 1).end()));
            i += best;
        }
        return out;
    }

    private static int matchAt(List<AnnotatedToken> tokens, int i, String[] phrase) {
        int j = i;
        for (int w = 0; w < phrase.length; w++) {
            if (w > 0) while (j < tokens.size() && ARTICLES.contains(tokens.get(j).surface().toLowerCase())) j++;
            if (j >= tokens.size()) return 0;
            String s = tokens.get(j).surface().toLowerCase().replace('’', '\'');
            boolean last = w == phrase.length - 1;
            if (last && s.endsWith("'s")) s = s.substring(0, s.length() - 2);
            if (!s.equals(phrase[w])) return 0;
            j++;
        }
        return j - i;
    }

    private static Map<String, String> expandFields(Map<String, String> fields, Map<String, String> expand) {
        if (expand.isEmpty()) return fields;
        Map<String, String> out = new LinkedHashMap<>();
        fields.forEach((k, v) -> {
            StringBuilder sb = new StringBuilder();
            for (String w : v.split(" ")) sb.append(sb.length() > 0 ? " " : "").append(expand.getOrDefault(w, w));
            out.put(k, sb.toString());
        });
        return out;
    }

    /** All structural candidates (field maps) of one pattern for a clause. */
    List<Map<String, String>> structural(StructuralMatcher m, String clause, Split split) {
        Map<String, String> expand = new LinkedHashMap<>();
        String text = clause;
        if (preQuote) {
            Matcher q = QUOTE.matcher(clause);
            StringBuilder sb = new StringBuilder();
            while (q.find()) {
                String ph = "QSTR" + expand.size() + "X";
                expand.put(ph, q.group());
                q.appendReplacement(sb, ph);
            }
            q.appendTail(sb);
            text = sb.toString();
        }
        List<AnnotatedToken> tokens = tok(text);
        Set<Map<String, String>> out = new LinkedHashSet<>();
        switch (split) {
            case GREEDY -> out.addAll(greedy(m, tokens));
            case ALL -> {
                List<Map<String, String>> l = new ArrayList<>();
                align(m.elements(), tokens, 0, 0, new LinkedHashMap<>(), l);
                out.addAll(l);
            }
            case LEXFIRST, LEXFIRST_RAW -> {
                out.addAll(greedy(m, lexScan(tokens, expand)));
                if (split == Split.LEXFIRST_RAW) out.addAll(greedy(m, tokens));
            }
        }
        List<Map<String, String>> res = new ArrayList<>();
        Set<Map<String, String>> seen = new LinkedHashSet<>();
        for (Map<String, String> f : out) {
            Map<String, String> x = expandFields(f, expand);
            if (seen.add(x)) res.add(x);
        }
        return res;
    }

    Set<String> structuralShapes(String clause, Split split) {
        Set<String> out = new LinkedHashSet<>();
        for (Shape s : shapes)
            for (String p : s.patterns())
                if (compiled.containsKey(p) && !structural(compiled.get(p), clause, split).isEmpty()) out.add(s.name());
        return out;
    }

    Outcome run(String clause, Split split) {
        work = (split == Split.LEXFIRST || split == Split.LEXFIRST_RAW) ? tok(clause).size() : 0; // one scan per clause
        r.parsesExamined = 0;
        Map<String, String> survivors = new LinkedHashMap<>();
        List<String> notes = new ArrayList<>();
        int candidates = 0;
        for (Shape shape : shapes) {
            for (String pattern : shape.patterns()) {
                StructuralMatcher m = compiled.get(pattern);
                if (m == null) continue;
                for (Map<String, String> fields : structural(m, clause, split)) {
                    candidates++;
                    try {
                        String b = shape.binder().apply(fields);
                        survivors.putIfAbsent(b, shape.name() + " via '" + pattern + "' " + fields);
                    } catch (Unresolved u) {
                        if (notes.size() < 6) notes.add(shape.name() + " '" + pattern + "' " + fields + ": " + u.getMessage());
                    }
                }
            }
        }
        if (survivors.size() == 1) {
            var e = survivors.entrySet().iterator().next();
            return new Outcome("ACCEPT", e.getKey(), List.of(e.getValue()), candidates, work);
        }
        if (survivors.isEmpty()) return new Outcome("REJECT", null, notes, candidates, work);
        return new Outcome("AMBIGUOUS", null, new ArrayList<>(survivors.keySet()), candidates, work);
    }

    // ---------- lint for alternative B ----------

    /** Lemmas/surfaces of the first literal after each variable, over all patterns: where greedy capture stops. */
    Set<String> terminators() {
        Set<String> out = new LinkedHashSet<>();
        for (StructuralMatcher m : compiled.values()) {
            List<StructuralMatcher.Element> els = m.elements();
            for (int i = 0; i < els.size(); i++) {
                if (els.get(i).kind() == ElementKind.LITERAL) continue;
                for (int j = i + 1; j < els.size(); j++)
                    if (els.get(j).kind() == ElementKind.LITERAL) { out.add(els.get(j).lemma().toLowerCase()); break; }
            }
        }
        return out;
    }

    Set<String> allLiterals() {
        Set<String> out = new LinkedHashSet<>();
        for (StructuralMatcher m : compiled.values())
            for (StructuralMatcher.Element e : m.elements())
                if (e.kind() == ElementKind.LITERAL) out.add(e.lemma().toLowerCase());
        return out;
    }

    /** name phrase -> offending words (by lemma, as the matcher compares). */
    Map<String, String> lint(Set<String> forbidden) {
        Map<String, String> out = new LinkedHashMap<>();
        lex.names().forEach((phrase, where) -> {
            List<String> bad = new ArrayList<>();
            for (AnnotatedToken t : TOK.tokenize(phrase))
                if (forbidden.contains(t.lemma().toLowerCase()) || forbidden.contains(t.surface().toLowerCase())) bad.add(t.surface());
            if (!bad.isEmpty()) out.put(where + " '" + phrase + "'", bad.toString());
        });
        return out;
    }
}
