package io.casehub.template.registry.nlp.svo.experiment1015;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.ElementKind;
import io.casehub.template.registry.ElementTrace;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizer;
import io.casehub.template.registry.nlp.svo.StructuralMatcher;
import io.casehub.template.registry.nlp.svo.experiment1015.Lexicon.Kind;
import io.casehub.template.registry.nlp.svo.experiment1015.Lexicon.Prop;
import io.casehub.template.registry.nlp.svo.experiment1015.PhraseResolver.Ref;
import io.casehub.template.registry.nlp.svo.experiment1015.PhraseResolver.Unresolved;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** THROWAWAY experiment (#1015): clause shapes + uniqueness rule over the real StructuralMatcher. */
final class ClauseDriver {

    /**
     * RAW: unmodified matcher.match(), accepted when score >= 0.5 (registry threshold).
     * STRICT: unmodified matcher.matchWithTrace(), plus test-side checks: every required element matched
     * and every token consumed (derived from the trace). No change to how slots are split.
     * ALLSPLITS: WORKAROUND, test-side re-implementation of alignment that enumerates every split point
     * over the real compiled elements (same literal equality as the matcher), full consumption required.
     */
    enum Mode { RAW, STRICT, ALLSPLITS }

    record Shape(String name, List<String> patterns, Function<Map<String, String>, String> binder) {}

    record Outcome(String status, String binding, List<String> notes) {
        boolean accepted() { return status.equals("ACCEPT"); }
        String shortForm() { return accepted() ? binding : status; }
    }

    final OpenNlpTokenizer tokenizer = new OpenNlpTokenizer();
    final Lexicon lex = new Lexicon(Model.ENTITIES);
    final PhraseResolver r = new PhraseResolver(lex);
    final List<Shape> shapes = new ArrayList<>();
    final Map<String, StructuralMatcher> compiled = new LinkedHashMap<>();
    final List<String> compileErrors = new ArrayList<>();

    ClauseDriver() {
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
        shape("NO_IN_WINDOW", this::window, "${s} has had no ${t} in ${dur}", "${s} has had no ${t} in the last ${n} days", "${s} has not had [a] ${t} for ${dur}");
        shape("ESCALATE", this::escalate, "escalate ${x} to ${team}", "escalate ${x} to the ${team} team");
    }

    private void shape(String name, Function<Map<String, String>, String> binder, String... patterns) {
        shapes.add(new Shape(name, List.of(patterns), binder));
        for (String p : patterns) {
            try {
                compiled.put(p, StructuralMatcher.compile(p, tokenizer));
            } catch (RuntimeException e) {
                compileErrors.add(p + " -> " + e.getMessage());
            }
        }
    }

    // ---------- binders (resolve + type-check); throw Unresolved on failure ----------

    private static final Set<Kind> ORDERED = Set.of(Kind.NUMBER, Kind.MONEY, Kind.DATE);

    private Ref comparable(String slot) {
        Ref s = r.path(slot);
        if (!ORDERED.contains(s.type().kind())) throw new Unresolved("'" + slot + "' is " + s.type() + ", not comparable");
        return s;
    }

    private Ref operand(Ref s, String slot) {
        Ref v = r.value(slot);
        if (v.type().kind() != s.type().kind())
            throw new Unresolved("type mismatch: " + s.canon() + ":" + s.type() + " vs '" + slot + "':" + v.type());
        return v;
    }

    private String cmp(String name, Map<String, String> f) {
        Ref s = comparable(f.get("s"));
        return name + "(" + s.canon() + "," + operand(s, f.get("v")).canon() + ")";
    }

    private String range(String name, Map<String, String> f) {
        Ref s = comparable(f.get("s"));
        return name + "(" + s.canon() + "," + operand(s, f.get("lo")).canon() + "," + operand(s, f.get("hi")).canon() + ")";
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

    private String has(String name, Map<String, String> f, boolean article) {
        Ref s = r.entity(f.get("s"));
        return name + "(" + r.thing(s.type().cls(), f.get("thing"), article) + ")";
    }

    private String window(Map<String, String> f) {
        Ref s = r.entity(f.get("s"));
        Class<?> t = r.related(s.type().cls(), f.get("t"));
        String dur = f.containsKey("n") ? "dur:" + r.number(f.get("n")).canon().substring(4) + "day" : r.duration(f.get("dur")).canon();
        return "NO_IN_WINDOW(" + s.canon() + "," + t.getSimpleName() + "," + dur + ")";
    }

    private String escalate(Map<String, String> f) {
        Ref x = r.entity(f.get("x"));
        return "ESCALATE(" + x.canon() + "," + r.enumValue(f.get("team"), Model.Team.class, true).canon() + ")";
    }

    // ---------- matching ----------

    List<Map<String, String>> structural(StructuralMatcher m, List<AnnotatedToken> tokens, Mode mode) {
        switch (mode) {
            case RAW -> {
                var res = m.match(tokens, Map.of());
                return res.isPresent() && res.get().score() >= 0.5 ? List.of(res.get().fields()) : List.of();
            }
            case STRICT -> {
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
            default -> {
                List<Map<String, String>> out = new ArrayList<>();
                align(m.elements(), tokens, 0, 0, new LinkedHashMap<>(), out);
                return out;
            }
        }
    }

    /** WORKAROUND (test-side): exhaustive alignment instead of the matcher's greedy first-anchor capture. */
    private void align(List<StructuralMatcher.Element> els, List<AnnotatedToken> toks, int ei, int ti,
                       Map<String, String> fields, List<Map<String, String>> out) {
        if (ei == els.size()) {
            if (ti == toks.size()) out.add(new LinkedHashMap<>(fields));
            return;
        }
        StructuralMatcher.Element e = els.get(ei);
        if (e.kind() == ElementKind.LITERAL) {
            if (ti < toks.size() && (toks.get(ti).lemma().equalsIgnoreCase(e.lemma())
                    || toks.get(ti).surface().equalsIgnoreCase(e.surface())))
                align(els, toks, ei + 1, ti + 1, fields, out);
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

    Outcome run(String clause, Mode mode) {
        List<AnnotatedToken> tokens = tokenizer.tokenize(clause);
        Map<String, String> survivors = new LinkedHashMap<>(); // binding -> shape/pattern
        List<String> notes = new ArrayList<>();
        for (Shape shape : shapes) {
            for (String pattern : shape.patterns()) {
                StructuralMatcher m = compiled.get(pattern);
                if (m == null) continue;
                for (Map<String, String> fields : structural(m, tokens, mode)) {
                    try {
                        String b = shape.binder().apply(fields);
                        survivors.putIfAbsent(b, shape.name() + " via '" + pattern + "' " + fields);
                    } catch (Unresolved u) {
                        if (notes.size() < 4) notes.add(shape.name() + " '" + pattern + "' " + fields + ": " + u.getMessage());
                    }
                }
            }
        }
        if (survivors.size() == 1) {
            var e = survivors.entrySet().iterator().next();
            return new Outcome("ACCEPT", e.getKey(), List.of(e.getValue()));
        }
        if (survivors.isEmpty()) return new Outcome("REJECT", null, notes);
        return new Outcome("AMBIGUOUS", null, new ArrayList<>(survivors.keySet()));
    }
}
