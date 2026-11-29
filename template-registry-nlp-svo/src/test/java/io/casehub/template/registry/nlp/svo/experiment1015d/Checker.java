package io.casehub.template.registry.nlp.svo.experiment1015d;

import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.nlp.svo.experiment1015d.Model.ActionShape;
import io.casehub.template.registry.nlp.svo.experiment1015d.Model.Entity;
import io.casehub.template.registry.nlp.svo.experiment1015d.Model.Kind;
import io.casehub.template.registry.nlp.svo.experiment1015d.Model.Prop;
import io.casehub.template.registry.nlp.svo.experiment1015d.Model.Slot;
import io.casehub.template.registry.nlp.svo.experiment1015d.Model.VType;
import io.casehub.template.registry.nlp.svo.experiment1015d.Phrases.Binding;
import io.casehub.template.registry.nlp.svo.experiment1015d.Phrases.Cat;
import io.casehub.template.registry.nlp.svo.experiment1015d.Phrases.Coll;
import io.casehub.template.registry.nlp.svo.experiment1015d.Phrases.Expr;
import io.casehub.template.registry.nlp.svo.experiment1015d.Phrases.Fail;
import io.casehub.template.registry.nlp.svo.experiment1015d.Phrases.Scope;
import io.casehub.template.registry.nlp.svo.experiment1015d.RuleMatcher.Ns;
import io.casehub.template.registry.nlp.svo.experiment1015d.RuleMatcher.Shape;
import io.casehub.template.registry.nlp.svo.experiment1015d.RuleMatcher.Var;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 4): the round 3 whole-text checker, with clause matching done by the REAL
 * template matcher (SvoMatchingStrategy.matchAllComplete over real TemplateNamespaces) instead of its own align().
 * Outline, phrase resolution, references, types and diagnostics are the round 3 code. v21 switches on schema v2.1.
 */
final class Checker {

    record Diag(int line, String text, Cat cat, String reason, String nearest, String available, String suggestion) {
        String render() {
            StringBuilder sb = new StringBuilder();
            sb.append("line ").append(line).append(": `").append(text).append("`\n");
            sb.append("  reason [").append(cat).append("]: ").append(reason).append('\n');
            if (nearest != null) sb.append("  nearest form: ").append(nearest).append('\n');
            if (available != null) sb.append("  available: ").append(available).append('\n');
            if (suggestion != null) sb.append("  suggestion: ").append(suggestion.replace("\n", "\n    ")).append('\n');
            return sb.toString();
        }
    }

    record Block(String kind, String name, int line, List<String> tree, List<Diag> diags) {
        boolean accepted() { return diags.isEmpty(); }
    }

    record Result(List<Block> blocks, boolean declined) {
        boolean accepted() { return !declined && blocks.stream().allMatch(Block::accepted); }
        List<Diag> diags() { List<Diag> out = new ArrayList<>(); for (Block b : blocks) out.addAll(b.diags()); return out; }
        /** ACCEPTED, DECLINED (v2.1: NOTE lines only), REJECTED (author error) or NOT_IMPLEMENTED (only prototype gaps). */
        String status() {
            if (declined) return "DECLINED";
            if (accepted()) return "ACCEPTED";
            return diags().stream().allMatch(d -> d.cat() == Cat.NOT_IMPLEMENTED) ? "REJECTED (not implemented in prototype)" : "REJECTED";
        }
        String tree() { StringBuilder sb = new StringBuilder(); for (Block b : blocks) for (String l : b.tree()) sb.append(l).append('\n'); return sb.toString(); }
    }

    record Reading(String canon, List<Binding> intros, Set<Binding> refs) {}

    enum Mode { COND, EVENT, ACTION }

    private record Line(int no, int indent, boolean dash, String text) {}

    /** per top-level clause: what the real matcher did. */
    static final class ClauseStat {
        final String mode, text;
        final int tokens;
        Ns ns;
        long steps, drySteps, matchNanos, dryMatchNanos, clauseNanos;
        int structural, survivingAlignments, readings, distinct, dryCalls;
        boolean capped;
        final Set<MatchingStrategy.PatternRef> matched = new LinkedHashSet<>();
        final Set<MatchingStrategy.PatternRef> surviving = new LinkedHashSet<>();
        MatchingStrategy.PatternRef winner;
        List<String> trees = List.of();
        String nearest;
        ClauseStat(String mode, String text, int tokens) { this.mode = mode; this.text = text; this.tokens = tokens; }
    }

    static final List<ClauseStat> STATS = new ArrayList<>();
    static boolean COLLECT = false;
    /** variant: register "in [the last] <duration>" as one pattern with an optional part instead of two patterns. */
    static boolean USE_OPTIONALS = false;

    /** Schema v2 constructs the prototype does not implement: reported as NOT_IMPLEMENTED, never as an author error. */
    static final String[][] NOT_IMPLEMENTED = {
    };

    static final List<String> KEYWORDS = List.of("all of:", "any of:", "none of:", "exactly one of:", "at least <N> of:", "not: <clause>", "in order:");

    static Result check(String ruleText, Model model) { return new Checker(model, false).run(ruleText); }

    static Result check(String ruleText, Model model, boolean v21) { return new Checker(model, v21).run(ruleText); }

    private final Model m;
    private final boolean v21;
    private Phrases P;
    private final List<String[]> condEntries = new ArrayList<>();
    private final List<Function<Map<String, List<String>>, List<Reading>>> condBinders = new ArrayList<>();
    private final List<Function<Map<String, List<String>>, List<Reading>>> actionBinders = new ArrayList<>();
    private final List<Function<Map<String, List<String>>, List<Reading>>> eventBinders = new ArrayList<>();
    final Ns condNs, actionNs, eventNs;

    private List<Line> ls;
    private int pos;
    private List<Diag> diags;
    private List<String> tree;
    private Set<Binding> actionRefs;
    private final Set<Integer> rejected = new LinkedHashSet<>();
    private Reading salvage;
    private ClauseStat cur;

    private Checker(Model m, boolean v21) {
        this.m = m;
        this.v21 = v21;
        this.P = new Phrases(m);
        this.P.v21 = v21;
        for (String p : List.of("${property} is over ${value}", "${property} is more than ${value}", "${property} is greater than ${value}", "${property} exceeds ${value}"))
            cond("GT", p, f -> cmp("gt", f));
        for (String p : List.of("${property} is under ${value}", "${property} is less than ${value}", "${property} is below ${value}")) cond("LT", p, f -> cmp("lt", f));
        cond("GE", "${property} is at least ${value}", f -> cmp("ge", f));
        cond("LE", "${property} is at most ${value}", f -> cmp("le", f));
        for (String p : List.of("${property} is ${value}", "${property} equals ${value}", "${property} is equal to ${value}")) cond("EQ", p, f -> is(false, f));
        for (String p : List.of("${property} is not ${value}", "${property} does not equal ${value}")) cond("NE", p, f -> is(true, f));
        cond("BETWEEN", "${property} is between ${low} and ${high}", this::between);
        cond("BECOMES", "${thing} becomes ${value}", this::becomes);
        cond("DROPS", "${property} drops below ${value}", f -> change("drops_below", f));
        cond("DROPS", "${property} falls below ${value}", f -> change("drops_below", f));
        cond("RISES", "${property} rises above ${value}", f -> change("rises_above", f));
        cond("HAS", "${owner} has ${thing}", this::has);
        cond("HAS_NO", "${owner} has no ${things}", f -> hasNo(false, f));
        cond("HAS_NO_OTHER", "${owner} has no other ${things}", f -> hasNo(true, f));
        cond("HAS_GE", "${owner} has at least ${count} ${things}", f -> hasN("ge", f));
        cond("HAS_LE", "${owner} has at most ${count} ${things}", f -> hasN("le", f));
        cond("HAS_EQ", "${owner} has exactly ${count} ${things}", f -> hasN("eq", f));
        if (USE_OPTIONALS) {
            cond("HAD_NO", "${owner} has had no ${things} in [the last] ${duration}", f -> had(true, f));
            cond("HAD", "${owner} has had a ${things} in [the last] ${duration}", f -> had(false, f));
            cond("HAD", "${owner} has had an ${things} in ${duration}", f -> had(false, f));
        } else {
            cond("HAD_NO", "${owner} has had no ${things} in ${duration}", f -> had(true, f));
            cond("HAD_NO", "${owner} has had no ${things} in the last ${duration}", f -> had(true, f));
            cond("HAD", "${owner} has had a ${things} in ${duration}", f -> had(false, f));
            cond("HAD", "${owner} has had an ${things} in ${duration}", f -> had(false, f));
            cond("HAD", "${owner} has had a ${things} in the last ${duration}", f -> had(false, f));
        }
        cond("EXISTS", "there is ${thing}", this::exists);
        cond("NOT_EXISTS", "there is no ${things}", this::notExists);
        cond("AGO_GT", "${date} is more than ${duration} ago", f -> dateNow("more_than_ago", f));
        cond("WITHIN_LAST", "${date} is within the last ${duration}", f -> dateNow("within_last", f));
        cond("WITHIN_NEXT", "${date} is within the next ${duration}", f -> dateNow("within_next", f));
        cond("AWAY_GT", "${date} is more than ${duration} away", f -> dateNow("more_than_away", f));
        cond("BEFORE", "${date} is before ${other-date}", f -> dateRel("before", f));
        cond("AFTER", "${date} is after ${other-date}", f -> dateRel("after", f));
        cond("SAME_DAY", "${date} is on the same day as ${other-date}", f -> dateRel("same_day", f));
        cond("WITHIN_OF", "${date} is within ${duration} of ${other-date}", f -> dateDist("within_of", f));
        cond("WITHIN_AFTER", "${date} is within ${duration} after ${other-date}", f -> dateDist("within_after", f));
        cond("WITHIN_BEFORE", "${date} is within ${duration} before ${other-date}", f -> dateDist("within_before", f));
        cond("GT_AFTER", "${date} is more than ${duration} after ${other-date}", f -> dateDist("more_than_after", f));
        cond("GT_BEFORE", "${date} is more than ${duration} before ${other-date}", f -> dateDist("more_than_before", f));
        cond("SAME", "${thing} and ${other-thing} have the same ${property}", f -> same(false, f));
        cond("DIFFERENT", "${thing} and ${other-thing} have different ${property}", f -> same(true, f));
        if (v21) {
            cond("ON_OR_BEFORE", "${date} is on or before ${other-date}", f -> dateRel("on_or_before", f));
            cond("ON_OR_AFTER", "${date} is on or after ${other-date}", f -> dateRel("on_or_after", f));
            cond("HAD_NO_ANCHORED", "${owner} has had no ${things} in the ${duration} before ${anchor}", f -> hadAnchored(true, "before", f));
            cond("HAD_NO_ANCHORED", "${owner} has had no ${things} within ${duration} of ${anchor}", f -> hadAnchored(true, "of", f));
            cond("HAD_ANCHORED", "${owner} has had a ${things} in the ${duration} before ${anchor}", f -> hadAnchored(false, "before", f));
            cond("HAD_ANCHORED", "${owner} has had an ${things} in the ${duration} before ${anchor}", f -> hadAnchored(false, "before", f));
            cond("HAD_ANCHORED", "${owner} has had a ${things} within ${duration} of ${anchor}", f -> hadAnchored(false, "of", f));
            cond("HAD_ANCHORED", "${owner} has had an ${things} within ${duration} of ${anchor}", f -> hadAnchored(false, "of", f));
        }
        condNs = RuleMatcher.of("rule-conditions" + (v21 ? "-v21" : "") + (USE_OPTIONALS ? "-opt" : ""), false, condEntries);

        List<String[]> actionEntries = new ArrayList<>();
        int an = 0;
        for (ActionShape a : m.actions) {
            StringBuilder pat = new StringBuilder();
            int slot = 0;
            for (Object o : a.elems()) {
                if (pat.length() > 0) pat.append(' ');
                if (o instanceof Slot) pat.append("${s").append(slot++).append('}');
                else pat.append(o);
            }
            actionEntries.add(new String[] {"ACTION_" + an++, pat.toString(), a.text(), null});
            actionBinders.add(f -> action(a, f));
        }
        actionNs = RuleMatcher.of("rule-actions-" + m.name, false, actionEntries);

        List<String[]> eventEntries = new ArrayList<>();
        for (Entity e : m.entities.values()) {
            if (!e.event) continue;
            for (String c : e.clauseTexts) {
                eventEntries.add(new String[] {"EVENT_" + e.word.replaceAll("[^a-z0-9]", "_"), c.toLowerCase(), c, null});
                eventBinders.add(f -> eventFixed(e));
            }
        }
        eventEntries.add(new String[] {"EVENT_OCCURS", "${event} occurs", "<event> occurs", null});
        eventBinders.add(f -> eventGeneric(f.get("event")));
        eventNs = RuleMatcher.of("rule-events-" + m.name, true, eventEntries);
    }

    private static final Pattern ADJACENT = Pattern.compile("\\$\\{([^}]+)} \\$\\{([^}]+)}");

    /**
     * Registers a clause shape. The real matcher refuses adjacent variables ("${count} ${things}"), so such a pair is
     * registered as ONE slot and split here, in every way, before the round 3 binder sees it.
     */
    private void cond(String name, String pattern, Function<Map<String, List<String>>, List<Reading>> binder) {
        String display = pattern.replace("${", "<").replace("}", ">");
        String merged = null;
        Matcher adj = ADJACENT.matcher(pattern);
        if (adj.find()) {
            String a = adj.group(1), b = adj.group(2);
            String mk = a + "-" + b;
            merged = mk;
            pattern = pattern.replace(adj.group(), "${" + mk + "}");
            Function<Map<String, List<String>>, List<Reading>> inner = binder;
            binder = f -> {
                List<Reading> out = new ArrayList<>();
                List<String> both = f.get(mk);
                for (int k = 1; k < both.size(); k++) {
                    Map<String, List<String>> f2 = new LinkedHashMap<>(f);
                    f2.remove(mk);
                    f2.put(a, both.subList(0, k));
                    f2.put(b, both.subList(k, both.size()));
                    out.addAll(inner.apply(f2));
                }
                return out;
            };
        }
        condEntries.add(new String[] {name, pattern, display, merged});
        condBinders.add(binder);
    }

    // ---------- binders ----------

    private Reading rd(String body, Object... parts) {
        Expr e = Phrases.expr(body, null, parts);
        String intro = "";
        if (!e.intros().isEmpty()) {
            List<String> vs = new ArrayList<>();
            for (Binding b : e.intros()) vs.add("$" + b.var + b.cons);
            intro = "new " + String.join(", ", vs) + " | ";
        }
        return new Reading(intro + body, e.intros(), e.refs());
    }

    private List<Expr> subj(List<String> t) {
        int mark = P.notes.size();
        List<Expr> r = new ArrayList<>(P.path(t, true));
        r.addAll(P.agg(t, true));
        if (!r.isEmpty()) P.truncate(mark);
        return r;
    }

    private void notComparable(Expr s, List<String> t) {
        Kind k = s.type().kind();
        if (k == Kind.DATE) {
            P.note(Cat.TYPE_MISMATCH, 88, "type mismatch: '" + Phrases.join(t) + "' is a date; this form compares numbers or money", null,
                    "for dates use '<date> is before <date>', '<date> is after <date>', '<date> is more than <duration> ago' or '<date> is within <duration> of <date>'");
        } else if (k == Kind.ENTITY) {
            List<String> nums = new ArrayList<>();
            for (Prop p : m.entity(s.type().cls()).props.values()) if (p.type().kind() == Kind.NUMBER || p.type().kind() == Kind.MONEY) nums.add(p.phrase());
            Fail f = P.note(Cat.TYPE_MISMATCH, 88, "type mismatch: '" + Phrases.join(t) + "' is a " + m.word(s.type().cls()) + ", not a number or an amount", "number / money properties of " + s.type().cls() + ": " + nums,
                    "compare one of its properties");
            if (nums.size() == 1) f.fix(Phrases.join(t), Phrases.join(t) + " " + nums.get(0));
        } else {
            P.note(Cat.TYPE_MISMATCH, 88, "type mismatch: '" + Phrases.join(t) + "' is " + P.kindName(s.type()) + ", which cannot be ordered", null, "use 'is' / 'is not'");
        }
    }

    private List<Reading> cmp(String op, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        List<Expr> ss = subj(f.get("property"));
        boolean any = false;
        for (Expr s : ss) {
            Kind k = s.type().kind();
            if (k != Kind.NUMBER && k != Kind.MONEY) continue;
            any = true;
            for (Expr v : P.value(f.get("value"), s.type(), false)) out.add(rd(op + "(" + s.canon() + ", " + v.canon() + ")", s, v));
        }
        if (!any && !ss.isEmpty()) notComparable(ss.get(0), f.get("property"));
        return out;
    }

    private List<Reading> between(Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        List<Expr> ss = subj(f.get("property"));
        boolean any = false;
        for (Expr s : ss) {
            Kind k = s.type().kind();
            if (k != Kind.NUMBER && k != Kind.MONEY) continue;
            any = true;
            for (Expr lo : P.value(f.get("low"), s.type(), false))
                for (Expr hi : P.value(f.get("high"), s.type(), false))
                    out.add(rd("between(" + s.canon() + ", " + lo.canon() + ", " + hi.canon() + ")", s, lo, hi));
        }
        if (!any && !ss.isEmpty()) notComparable(ss.get(0), f.get("property"));
        return out;
    }

    private List<Reading> change(String op, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        List<Expr> ss = subj(f.get("property"));
        boolean any = false;
        for (Expr s : ss) {
            Kind k = s.type().kind();
            if (k != Kind.NUMBER && k != Kind.MONEY) continue;
            any = true;
            for (Expr v : P.value(f.get("value"), s.type(), false)) out.add(rd(op + "(" + s.canon() + ", " + v.canon() + ")", s, v));
        }
        if (!any && !ss.isEmpty()) notComparable(ss.get(0), f.get("property"));
        return out;
    }

    private List<Reading> is(boolean neg, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        List<String> vt = f.get("value");
        for (Expr s : subj(f.get("property"))) {
            if (s.type().kind() == Kind.ENTITY) {
                String type = s.type().cls();
                int mark = P.notes.size();
                int before = out.size();
                List<String> mv = vt.size() > 1 && (vt.get(0).equals("a") || vt.get(0).equals("an")) ? vt.subList(1, vt.size()) : vt;
                String c = P.mods(type, mv);
                if (c != null) out.add(rd((neg ? "not " : "") + "is(" + s.canon() + c + ")", s));
                int afterMods = P.notes.size();
                for (Expr e : P.path(vt, false)) {
                    if (e.type().kind() != Kind.ENTITY) continue;
                    if (!e.type().cls().equals(type)) {
                        P.note(Cat.TYPE_MISMATCH, 88, "type mismatch: '" + Phrases.join(f.get("property")) + "' is a " + m.word(type) + " but '" + Phrases.join(vt) + "' is a " + m.word(e.type().cls()), null, null);
                        continue;
                    }
                    if (e.canon().equals(s.canon())) { P.note(Cat.TYPE_MISMATCH, 80, "both sides are the same thing", null, null); continue; }
                    out.add(rd((neg ? "different" : "same") + "(" + s.canon() + ", " + e.canon() + ")", s, e));
                }
                if (out.size() > before) P.truncate(mark);
                else {
                    // the value looked like a thing (a specific note was left): prefer that over the "not a state word" note
                    boolean specific = false;
                    for (int i = afterMods; i < P.notes.size(); i++) if (P.notes.get(i).rank >= 700) specific = true;
                    if (specific) for (int i = mark; i < afterMods && i < P.notes.size(); i++) P.notes.get(i).rank -= 300;
                }
            } else {
                for (Expr v : P.value(vt, s.type(), false)) out.add(rd((neg ? "ne" : "eq") + "(" + s.canon() + ", " + v.canon() + ")", s, v));
            }
        }
        return out;
    }

    private List<Reading> becomes(Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        for (Expr s : P.path(f.get("thing"), true)) {
            if (s.type().kind() == Kind.ENTITY) {
                String c = P.mods(s.type().cls(), f.get("value"));
                if (c != null) out.add(rd("becomes(" + s.canon() + c + ")", s));
            } else if (s.type().kind() == Kind.ENUM || s.type().kind() == Kind.BOOL) {
                for (Expr v : P.value(f.get("value"), s.type(), false)) out.add(rd("becomes(" + s.canon() + " = " + v.canon() + ")", s, v));
            } else {
                P.note(Cat.TYPE_MISMATCH, 88, "type mismatch: 'becomes' needs a thing or a state property, but '" + Phrases.join(f.get("thing")) + "' is " + P.kindName(s.type()), null,
                        "for numbers use '<property> drops below <value>' or '<property> rises above <value>'");
            }
        }
        return out;
    }

    private List<Reading> has(Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        List<String> x = f.get("thing");
        String first = x.get(0);
        if (x.size() < 2 || !(first.equals("a") || first.equals("an") || first.equals("another"))) {
            if (first.equals("no") || first.equals("at") || first.equals("exactly") || first.equals("had")) return out;
            Fail n = P.note(Cat.NO_SHAPE, 62, "after 'has' expected 'a/an <thing>', 'another <thing>', 'no <things>' or 'at least / at most / exactly <N> <things>'", "counting forms: has at least <N>, has at most <N>, has exactly <N>", null);
            if (x.size() > 3 && x.get(2).matches("\\d+")) {
                int k = Integer.parseInt(x.get(2));
                String two = x.get(0) + " " + x.get(1);
                if (two.equals("more than")) n.fix("more than " + k, "at least " + (k + 1));
                if (two.equals("fewer than") || two.equals("less than")) n.fix(two + " " + k, "at most " + (k - 1));
            }
            return out;
        }
        boolean other = first.equals("another");
        List<String> r = x.subList(1, x.size());
        String label = null;
        if (r.size() > 1 && r.get(r.size() - 1).startsWith("#")) { label = r.get(r.size() - 1).substring(1); r = r.subList(0, r.size() - 1); }
        for (Expr owner : P.path(f.get("owner"), true)) {
            if (owner.type().kind() != Kind.ENTITY) { notAThing(owner, f.get("owner")); continue; }
            Coll c = P.rel(owner, r);
            if (c == null) continue;
            boolean clash = false;
            for (Binding ob : owner.intros()) if (label != null && label.equals(ob.label)) clash = true;
            if (clash) {
                P.note(Cat.REFERENCE, 85, "letter " + label + " is used twice in this clause; every letter names one thing", null, "use a different letter for each thing, e.g. 'a customer A has an order B'");
                continue;
            }
            Binding b = P.newBinding(c.elem().cls(), label, other, true, x);
            if (b == null) continue;
            b.cons = " in " + c.canon() + (other ? " (a different one)" : "");
            Expr be = new Expr("$" + b.var, c.elem(), List.of(b), Set.of(b));
            out.add(rd("has(" + owner.canon() + ", $" + b.var + ")", owner, c, be));
        }
        return out;
    }

    private void notAThing(Expr e, List<String> t) {
        P.note(Cat.TYPE_MISMATCH, 85, "type mismatch: '" + Phrases.join(t) + "' is " + P.kindName(e.type()) + ", not a thing", null, null);
    }

    private List<Reading> hasNo(boolean other, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        for (Expr owner : P.path(f.get("owner"), true)) {
            if (owner.type().kind() != Kind.ENTITY) { notAThing(owner, f.get("owner")); continue; }
            Coll c = P.rel(owner, f.get("things"));
            if (c == null) continue;
            if (!other) { out.add(rd("none(" + c.canon() + ")", owner, c)); continue; }
            List<Object> parts = new ArrayList<>(List.of(owner, c));
            List<String> ex = new ArrayList<>();
            for (Binding b : P.scope.visible()) if (b.type.equals(c.elem().cls())) { ex.add("$" + b.var); parts.add(b); }
            if (ex.isEmpty()) {
                P.note(Cat.REFERENCE, 80, "'no other " + Phrases.join(f.get("things")) + "' needs at least one " + m.word(c.elem().cls()) + " mentioned earlier", "things in scope: " + P.describe(P.scope.visible()), null);
                continue;
            }
            out.add(rd("none(" + c.canon() + " except " + String.join(", ", ex) + ")", parts.toArray()));
        }
        return out;
    }

    private List<Reading> hasN(String op, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        String n = Phrases.key(f.get("count"));
        if (!n.matches("\\d+")) {
            P.note(Cat.TYPE_MISMATCH, 60, "'" + n + "' is not a whole number", null, null);
            return out;
        }
        for (Expr owner : P.path(f.get("owner"), true)) {
            if (owner.type().kind() != Kind.ENTITY) { notAThing(owner, f.get("owner")); continue; }
            Coll c = P.rel(owner, f.get("things"));
            if (c != null) out.add(rd(op + "(count(" + c.canon() + "), " + n + ")", owner, c));
        }
        return out;
    }

    private List<Reading> had(boolean neg, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        for (Expr owner : P.path(f.get("owner"), true)) {
            if (owner.type().kind() != Kind.ENTITY) { notAThing(owner, f.get("owner")); continue; }
            Coll c = P.rel(owner, f.get("things"));
            if (c == null) continue;
            List<Prop> dates = m.dateProps(c.elem().cls());
            if (dates.size() != 1) {
                P.note(Cat.TYPE_MISMATCH, 86, "'has had ... in <duration>' needs the " + m.word(c.elem().cls()) + " to have exactly one date property; it has " + dates.size(), null, null);
                continue;
            }
            Expr d = P.duration(f.get("duration"));
            if (d == null) continue;
            out.add(rd((neg ? "none" : "some") + "(" + c.canon() + "[" + dates.get(0).canon() + " within last " + d.canon() + "])", owner, c));
        }
        return out;
    }

    /** v2.1: absence / presence in a window anchored on an event or date ("in the 60 seconds before X", "within 60 seconds of X"). */
    private List<Reading> hadAnchored(boolean neg, String rel, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        for (Expr owner : P.path(f.get("owner"), true)) {
            if (owner.type().kind() != Kind.ENTITY) { notAThing(owner, f.get("owner")); continue; }
            Coll c = P.rel(owner, f.get("things"));
            if (c == null) continue;
            List<Prop> dates = m.dateProps(c.elem().cls());
            if (dates.size() != 1) {
                P.note(Cat.TYPE_MISMATCH, 86, "an event-anchored window needs the " + m.word(c.elem().cls()) + " to have exactly one date property; it has " + dates.size(), null, null);
                continue;
            }
            Expr d = P.duration(f.get("duration"));
            if (d == null) continue;
            for (Expr a : P.anchorDates(f.get("anchor")))
                out.add(rd((neg ? "none" : "some") + "(" + c.canon() + "[" + dates.get(0).canon() + " within " + d.canon() + " " + rel + " " + a.canon() + "])", owner, c, a));
        }
        return out;
    }

    private List<Reading> exists(Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        List<String> x = f.get("thing");
        if (x.get(0).equals("no")) return out;
        for (Expr e : P.path(x, true)) {
            if (e.intros().size() == 1 && e.canon().equals("$" + e.intros().get(0).var)) out.add(rd("exists(" + e.canon() + ")", e));
            else P.note(Cat.REFERENCE, 62, "'there is' introduces a new thing; '" + Phrases.join(x) + "' refers to an existing one", null, "write 'there is a <thing>'");
        }
        return out;
    }

    private List<Reading> notExists(Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        List<String> x = f.get("things");
        for (int j = 0; j < x.size(); j++) {
            String noun = Phrases.key(x.subList(j, x.size()));
            String type = m.typeWords.get(noun);
            if (type == null) type = m.typePlurals.get(noun);
            if (type == null) continue;
            String c = P.mods(type, x.subList(0, j));
            if (c != null) out.add(rd("none(all_" + Model.plural(m.word(type)).replace(' ', '_') + c + ")"));
            return out;
        }
        P.explainUnknown(x);
        return out;
    }

    private List<Expr> dates(List<String> t, boolean intro) {
        List<Expr> out = new ArrayList<>();
        for (Expr e : P.path(t, intro)) {
            Expr d = P.dateOf(e, t);
            if (d != null) out.add(d);
        }
        return out;
    }

    private List<Reading> dateNow(String op, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        for (Expr d : dates(f.get("date"), true)) {
            Expr dur = P.duration(f.get("duration"));
            if (dur != null) out.add(rd(op + "(" + d.canon() + ", " + dur.canon() + ")", d));
        }
        return out;
    }

    private List<Reading> dateRel(String op, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        for (Expr d : dates(f.get("date"), true))
            for (Expr e : dates(f.get("other-date"), false)) out.add(rd(op + "(" + d.canon() + ", " + e.canon() + ")", d, e));
        return out;
    }

    private List<Reading> dateDist(String op, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        for (Expr d : dates(f.get("date"), true)) {
            Expr dur = P.duration(f.get("duration"));
            if (dur == null) continue;
            for (Expr e : dates(f.get("other-date"), false)) out.add(rd(op + "(" + d.canon() + ", " + dur.canon() + ", " + e.canon() + ")", d, e));
        }
        return out;
    }

    private List<Reading> same(boolean diff, Map<String, List<String>> f) {
        List<Reading> out = new ArrayList<>();
        String ph = Phrases.key(f.get("property"));
        for (Expr a : P.path(f.get("thing"), true)) {
            if (a.type().kind() != Kind.ENTITY) { notAThing(a, f.get("thing")); continue; }
            for (Expr b : P.path(f.get("other-thing"), true)) {
                if (b.type().kind() != Kind.ENTITY) { notAThing(b, f.get("other-thing")); continue; }
                Prop pa = m.prop(a.type().cls(), ph), pb = m.prop(b.type().cls(), ph);
                if (pa == null || pb == null) {
                    String miss = pa == null ? a.type().cls() : b.type().cls();
                    Set<String> props = m.entity(miss).props.keySet();
                    List<String> close = Model.closest(ph, props, 1);
                    Fail n = P.note(Cat.UNKNOWN_WORD, 76, "'" + ph + "' is not a property of " + miss, "properties of " + miss + ": " + props, null);
                    if (!close.isEmpty()) n.fix(ph, close.get(0));
                    continue;
                }
                if (!Phrases.compat(pa.type(), pb.type())) {
                    P.note(Cat.TYPE_MISMATCH, 88, "type mismatch: " + pa.owner() + "." + pa.phrase() + " is " + P.kindName(pa.type()) + " but " + pb.owner() + "." + pb.phrase() + " is " + P.kindName(pb.type()), null, null);
                    continue;
                }
                out.add(rd((diff ? "different" : "same") + "(" + a.canon() + "." + pa.canon() + ", " + b.canon() + "." + pb.canon() + ")", a, b));
            }
        }
        return out;
    }

    /** the model's own event clause ("a login fails"), matched as a slot-less template. */
    private List<Reading> eventFixed(Entity e) {
        List<Reading> out = new ArrayList<>();
        Binding b = P.newBinding(e.name, null, false, true, List.of(e.word));
        if (b != null) out.add(rd("event($" + b.var + ")", new Expr("$" + b.var, P.ent(e.name), List.of(b), Set.of(b))));
        return out;
    }

    /** the general form "a <event name> occurs". */
    private List<Reading> eventGeneric(List<String> t) {
        List<Reading> out = new ArrayList<>();
        if (t.size() < 2) return out;
        for (Expr e : P.path(t, true)) {
            if (e.intros().size() != 1 || !e.canon().equals("$" + e.intros().get(0).var)) {
                P.note(Cat.REFERENCE, 70, "an event clause introduces a new event: 'a <event name> occurs'", "event names: " + m.eventNames(), null);
                continue;
            }
            if (!m.entity(e.type().cls()).event) {
                P.note(Cat.TYPE_MISMATCH, 84, "type mismatch: '" + m.word(e.type().cls()) + "' is not an event", "event names: " + m.eventNames(), null);
                continue;
            }
            out.add(rd("event(" + e.canon() + ")", e));
        }
        return out;
    }

    private List<Reading> action(ActionShape a, Map<String, List<String>> f) {
        List<String> args = new ArrayList<>();
        List<Object> parts = new ArrayList<>();
        StringBuilder name = new StringBuilder();
        VType lastProp = null;
        int si = 0;
        for (Object o : a.elems()) {
            if (!(o instanceof Slot s)) { if (name.length() > 0) name.append('_'); name.append(o); continue; }
            List<String> t = f.get("s" + si++);
            List<String> opts = s.options();
            String arg = null;
            if (opts.equals(List.of("property"))) {
                for (Expr e : P.path(t, false)) {
                    if (e.type().kind() == Kind.ENTITY || e.type().kind() == Kind.LIST) { P.note(Cat.TYPE_MISMATCH, 85, "type mismatch: '" + Phrases.join(t) + "' is " + P.kindName(e.type()) + "; 'set' needs a property", null, null); continue; }
                    arg = e.canon(); lastProp = e.type(); parts.add(e);
                    break;
                }
            } else if (opts.equals(List.of("value"))) {
                for (Expr e : P.value(t, lastProp, false)) { arg = e.canon(); parts.add(e); break; }
            } else if (opts.equals(List.of("number")) || opts.equals(List.of("money")) || opts.equals(List.of("text"))) {
                Kind want = opts.get(0).equals("number") ? Kind.NUMBER : opts.get(0).equals("money") ? Kind.MONEY : Kind.TEXT;
                for (Expr e : P.value(t, new VType(want, null), false)) { arg = e.canon(); parts.add(e); break; }
            } else {
                String phrase = Phrases.key(t);
                if (phrase.startsWith("the ")) phrase = phrase.substring(4);
                boolean wantsThing = false;
                List<String> words = new ArrayList<>();
                for (String op : opts) {
                    if (op.equals("thing") || m.entities.containsKey(op)) wantsThing = true;
                    else { words.add(op); if (op.equalsIgnoreCase(phrase)) arg = "'" + op + "'"; }
                }
                if (arg == null && wantsThing) {
                    for (Expr e : P.path(t, false)) {
                        if (e.type().kind() == Kind.ENTITY && (opts.contains("thing") || opts.contains(e.type().cls()))) { arg = e.canon(); parts.add(e); break; }
                        P.note(Cat.TYPE_MISMATCH, 90, "type mismatch: this action takes " + opts + " but '" + Phrases.join(t) + "' is " + P.kindName(e.type()), "action form: " + a.text() + "; things in scope: " + P.describe(P.scope.visible()),
                                "use a thing of the type this action takes, or a different action");
                    }
                } else if (arg == null) {
                    List<String> close = Model.closest(phrase, words, 1);
                    Fail n = P.note(Cat.UNKNOWN_WORD, 72, "'" + Phrases.join(t) + "' is not one of " + words, "action form: " + a.text(), null);
                    if (!close.isEmpty()) n.fix(Phrases.join(t), close.get(0));
                }
            }
            if (arg == null) return List.of();
            args.add(arg);
        }
        return List.of(rd(name + "(" + String.join(", ", args) + ")", parts.toArray()));
    }

    // ---------- clause matching: the REAL matcher (complete matches, all alignments, surface literals) ----------

    private void apply(Ns ns, List<Function<Map<String, List<String>>, List<Reading>>> binders, List<String> t, boolean dry,
                       Map<String, Reading> surv, Map<String, MatchingStrategy.PatternRef> winners) {
        long t0 = System.nanoTime();
        MatchingStrategy.CompleteMatches cm = RuleMatcher.STRATEGY.matchAllComplete(ns.index, Tok.toAnnotated(t), true, RuleMatcher.MAX_STEPS);
        long dt = System.nanoTime() - t0;
        List<MatchingStrategy.CompleteMatch> ms = new ArrayList<>(cm.matches());
        ms.sort(Comparator.comparingInt(c -> ns.shapes.get(c.ref()).ordinal()));
        if (cur != null) {
            if (dry) { cur.drySteps += cm.steps(); cur.dryMatchNanos += dt; }
            else {
                cur.steps += cm.steps(); cur.matchNanos += dt; cur.structural += ms.size(); cur.capped |= cm.capped();
                if (!ns.event) cur.ns = ns;
            }
        }
        for (MatchingStrategy.CompleteMatch c : ms) {
            Shape s = ns.shapes.get(c.ref());
            Map<String, List<String>> f = new LinkedHashMap<>();
            c.slots().forEach((k, v) -> f.put(k, Tok.surfaces(v)));
            P.curPattern = ns.event ? "<event clause>" : s.display();
            P.curBonus = ns.event ? 0 : s.literals();
            List<Reading> rs = binders.get(s.ordinal()).apply(f);
            if (!dry && cur != null) {
                cur.matched.add(c.ref());
                cur.readings += rs.size();
                if (!rs.isEmpty()) { cur.survivingAlignments++; cur.surviving.add(c.ref()); }
            }
            for (Reading r : rs) if (surv.putIfAbsent(r.canon(), r) == null) winners.put(r.canon(), c.ref());
        }
    }

    private static final Set<String> REL = Set.of("that", "which", "whose", "who", "where", "when", "while");
    private static final Set<String> CONJ = Set.of("and", "or", "but", "if", "unless", ",");

    Reading clause(List<String> t, Mode mode, Scope sc, int line, boolean dry) {
        P.scope = sc;
        P.lineNo = line;
        P.reset();
        if (!dry) {
            cur = new ClauseStat(mode.name(), Tok.text(t), t.size());
            if (COLLECT) STATS.add(cur);
        } else if (cur != null) cur.dryCalls++;
        Map<String, Reading> surv = new LinkedHashMap<>();
        Map<String, MatchingStrategy.PatternRef> winners = new LinkedHashMap<>();
        if (mode != Mode.ACTION) apply(eventNs, eventBinders, t, dry, surv, winners);
        if (mode != Mode.EVENT) apply(mode == Mode.ACTION ? actionNs : condNs, mode == Mode.ACTION ? actionBinders : condBinders, t, dry, surv, winners);
        if (!dry) {
            cur.distinct = surv.size();
            cur.trees = new ArrayList<>(surv.keySet());
            if (surv.size() == 1) cur.winner = winners.values().iterator().next();
        }
        if (surv.size() == 1) return surv.values().iterator().next();
        if (surv.size() > 1) {
            Fail f = new Fail(Cat.AMBIGUOUS, 1000, "this clause has " + surv.size() + " readings", "readings: " + surv.keySet(), "make the intended thing or property explicit");
            throw f;
        }
        List<Fail> notes = new ArrayList<>(P.notes);
        if (!dry) {
            Fail un = unsupported(t, mode);
            if (un != null) throw un;
            Fail split = splitCheck(t, mode, sc, line);
            if (split != null) throw split;
        }
        Fail best = null;
        for (Fail f : notes) if (best == null || f.rank > best.rank) best = f;
        String near = nearest(t, mode);
        if (!dry) cur.nearest = near;
        if (!dry && mode == Mode.COND && (best == null || best.rank < 600)) {
            if (dry(t, Mode.ACTION, sc, line) != null) {
                Fail f = new Fail(Cat.STRUCTURE, 1000, "this line is an action, but it stands among the conditions", null, "put actions after a line 'then:' (indentation 0, no dash)");
                f.pattern = "then:";
                f.suggestion = "then:\n- " + Tok.text(t);
                throw f;
            }
            String nf = nearFix(t, mode, sc, line);
            if (nf != null) {
                Fail f = new Fail(Cat.NO_SHAPE, 500, "no clause form matches this wording", "comparison forms: is over / is more than / exceeds, is under / is less than, is at least, is at most, is, is not, is between <value> and <value>", null);
                f.pattern = near;
                f.suggestion = nf;
                throw f;
            }
        }
        if (mode == Mode.EVENT && !dry) {
            for (int i = 1; i + 2 < t.size(); i++) {
                if (!(t.get(i).equals("for") && t.get(i + 1).equals("the") && t.get(i + 2).equals("same"))) continue;
                Fail f = new Fail(Cat.STRUCTURE, 1000, "'" + Tok.text(t.subList(i, t.size())) + "' is not part of an event clause: it is written once for the whole sequence, on its own line after the last item, at the indentation of the items, without a dash",
                        "event clauses: " + m.eventClauseForms(), null);
                f.pattern = "for the same <property>";
                salvage = dry(t.subList(0, i), mode, sc, line);
                if (salvage != null) f.suggestion = "- " + Tok.text(t.subList(0, i)) + "\n(and once, after the last item of the 'in order:' block, no dash)  " + Tok.text(t.subList(i, t.size()));
                throw f;
            }
        }
        if (mode == Mode.EVENT && (best == null || best.rank < 700)) {
            Fail f = new Fail(Cat.NO_SHAPE, 0, "inside 'in order:' only event clauses are allowed", "event clauses: " + m.eventClauseForms(),
                    "if this is a condition on an event, put it on its own line after the sequence");
            f.pattern = nearestOf(t, m.eventClauseForms());
            throw f;
        }
        if (best == null) {
            best = new Fail(Cat.NO_SHAPE, 0, mode == Mode.ACTION ? "this is not one of the action forms of the data model" : "no clause form matches this line",
                    mode == Mode.ACTION ? "action forms: " + m.actions.stream().map(ActionShape::text).toList() : null, "rewrite the line using the nearest form");
            best.pattern = near;
        } else if (best.rank < 600 && near != null) {
            best.pattern = near;
        }
        throw best;
    }

    private Reading dry(List<String> t, Mode mode, Scope sc, int line) {
        List<Fail> saved = new ArrayList<>(P.notes);
        Scope ss = P.scope;
        try {
            return clause(t, mode, sc, line, true);
        } catch (Fail f) {
            return null;
        } finally {
            P.reset();
            P.notes.addAll(saved);
            P.scope = ss;
        }
    }

    private Fail splitCheck(List<String> t, Mode mode, Scope sc, int line) {
        int at = -1;
        for (int i = 1; i < t.size() - 1 && at < 0; i++) {
            String w = t.get(i);
            if (!REL.contains(w) && !CONJ.contains(w)) continue;
            if (w.equals("and") && (t.contains("between") || t.contains("have"))) continue;
            if (v21 && w.equals("or") && t.get(i - 1).equals("on") && (t.get(i + 1).equals("before") || t.get(i + 1).equals("after"))) continue;
            at = i;
        }
        if (at < 0) return null;
        String w = t.get(at);
        List<String> left = t.subList(0, at), right = t.subList(at + 1, t.size());
        String reason = REL.contains(w) ? "relative clause ('" + w + "') inside a clause: a clause must be flat" : "'" + w + "' joins two statements inside one clause";
        Fail f = new Fail(Cat.SPLIT, 1000, reason, null, "split into separate lines, one flat clause per line"
                + (w.equals("or") ? " under '- any of:'" : w.equals("unless") ? "; put the exception on its own line as '- not: <clause>'" : ""));
        f.pattern = "one clause per line";
        if (mode == Mode.EVENT) return f;
        String sug = null;
        if (w.equals("and") || w.equals(",") || w.equals("but") || w.equals("or") || w.equals("unless")) {
            Reading l = dry(left, mode, sc, line);
            if (l != null) {
                Scope tmp = new Scope(sc);
                tmp.list.addAll(l.intros());
                int v = -1;
                for (int i = 0; i < left.size() && v < 0; i++) if (Set.of("is", "has", "becomes").contains(left.get(i))) v = i;
                List<List<String>> cands = new ArrayList<>();
                cands.add(right);
                if (v > 0) {
                    List<String> subjToks = new ArrayList<>(left.subList(0, v));
                    if (subjToks.get(0).equals("a") || subjToks.get(0).equals("an")) subjToks.set(0, "the");
                    List<String> c1 = new ArrayList<>(subjToks); c1.addAll(right); cands.add(c1);
                    List<String> c2 = new ArrayList<>(subjToks); c2.add(left.get(v)); c2.addAll(right); cands.add(c2);
                }
                for (List<String> c : cands) {
                    if (dry(c, mode, tmp, line) == null) continue;
                    String a = Tok.text(left), b = Tok.text(c);
                    sug = w.equals("or") ? "- any of:\n  - " + a + "\n  - " + b : w.equals("unless") ? "- " + a + "\n- not: " + b : "- " + a + "\n- " + b;
                    break;
                }
            }
        } else if (w.equals("whose")) {
            List<String> c = new ArrayList<>(left); c.add("'s"); c.addAll(right);
            if (dry(c, mode, sc, line) != null) sug = "- " + Tok.text(c);
        } else if (w.equals("that") || w.equals("which") || w.equals("who")) {
            List<String> intro = new ArrayList<>(List.of("there", "is")); intro.addAll(left);
            Reading l = dry(intro, mode, sc, line);
            if (l != null && l.intros().size() == 1) {
                Binding b = l.intros().get(0);
                Scope tmp = new Scope(sc);
                tmp.list.add(b);
                List<String> c = new ArrayList<>();
                if (b.label == null) c.add("the");
                c.addAll(List.of(m.word(b.type).split(" ")));
                if (b.label != null) c.add("#" + b.label);
                c.addAll(right);
                if (dry(c, mode, tmp, line) != null) sug = "- " + Tok.text(intro) + "\n- " + Tok.text(c);
            }
        }
        f.suggestion = sug;
        return f;
    }

    private static final String[][] UNSUPPORTED = {
            {"every|each|all", "a universal quantifier ('every / each / all')", "state the violating case instead: '- none of:' over it, or '<owner> has no <term> <things>' with a Definition for the violating things"},
            {"else|otherwise", "an else branch", "write a second rule with the complementary condition"},
            {"plus|minus|divided|multiplied|difference|differs|twice|half|per", "arithmetic", "only '<number> times <property>' is available; otherwise the data model needs a property that holds the computed value"},
            {"calendar", "calendar sameness other than 'is on the same day as'", "use '<date> is on the same day as <date>' or '<date> is within <duration> of <date>'"},
            {"contains|contain|starts|ends|matches", "text and list operations", "compare whole values with 'is' / 'is not'"},
            {"unknown|undefined|null|missing|empty", "a test for a missing value", "for lists use '<owner> has no <things>'"},
            {"always|never|must|may|should|only", "an obligation or prohibition", "write the violating situation as conditions and act on it"},
    };

    private Fail unsupported(List<String> t, Mode mode) {
        String what = null, advice = null;
        for (int i = 0; i < t.size() && what == null; i++) {
            if (i + 1 < t.size() && t.get(i).equals("one") && t.get(i + 1).equals("of")) {
                what = "membership in a list ('is one of ...')";
                advice = "write '- any of:' with one '<property> is <value>' line per value";
            }
            for (String[] u : UNSUPPORTED) if (what == null && t.get(i).matches(u[0])) { what = u[1] + " ('" + t.get(i) + "')"; advice = u[2]; }
        }
        if (what == null) return null;
        Fail f = new Fail(Cat.UNSUPPORTED, 1000, "not supported by the schema: " + what, null, advice);
        f.pattern = nearest(t, mode);
        return f;
    }

    private Ns nsOf(Mode mode) { return mode == Mode.ACTION ? actionNs : condNs; }

    /** mechanical repair against the nearest two-slot form: keep what stands before and after its literals. */
    private String nearFix(List<String> t, Mode mode, Scope sc, int line) {
        Shape s = nearestShape(t, mode);
        if (s == null || s.elems().size() < 3 || !(s.elems().get(0) instanceof Var) || !(s.elems().get(s.elems().size() - 1) instanceof Var)) return null;
        List<String> lits = new ArrayList<>();
        for (Object o : s.elems().subList(1, s.elems().size() - 1)) { if (!(o instanceof String x)) return null; lits.add(x); }
        int cursor = 0, first = -1, last = -1, matched = 0;
        for (String lit : lits) {
            for (int j = cursor; j < t.size(); j++) {
                String b = t.get(j);
                if (lit.equals(b) || (lit.length() >= 4 && Model.lev(lit, b) <= 1)) { if (first < 0) first = j; last = j; cursor = j + 1; matched++; break; }
            }
        }
        if (first < 1 || matched < Math.max(1, lits.size() - 1) || last + 1 >= t.size()) return null;
        List<String> cand = new ArrayList<>(t.subList(0, first));
        cand.addAll(lits);
        cand.addAll(t.subList(last + 1, t.size()));
        if (cand.equals(t) || dry(cand, mode, sc, line) == null) return null;
        return "- " + Tok.text(cand);
    }

    private Shape nearestShape(List<String> t, Mode mode) {
        double best = 0;
        Shape bs = null;
        for (Shape s : nsOf(mode).shapes.values()) {
            List<String> lits = new ArrayList<>();
            for (Object o : s.elems()) if (o instanceof String x) lits.add(x);
            double sc = score(lits, t);
            if (sc > best) { best = sc; bs = s; }
        }
        return bs;
    }

    private String nearest(List<String> t, Mode mode) {
        if (mode == Mode.EVENT) return nearestOf(t, m.eventClauseForms());
        double best = 0;
        String bp = null;
        for (Shape s : nsOf(mode).shapes.values()) {
            List<String> lits = new ArrayList<>();
            for (Object o : s.elems()) if (o instanceof String x) lits.add(x);
            double sc = score(lits, t);
            if (sc > best) { best = sc; bp = s.display(); }
        }
        return bp;
    }

    private static String nearestOf(List<String> t, List<String> forms) {
        double best = 0;
        String bp = null;
        for (String f : forms) {
            double sc = score(List.of(f.split(" ")), t);
            if (sc > best) { best = sc; bp = f; }
        }
        return bp;
    }

    /** matched literals in order (fuzzy), minus half a point for every literal missing. */
    private static double score(List<String> lits, List<String> t) {
        int[][] d = new int[lits.size() + 1][t.size() + 1];
        for (int i = 1; i <= lits.size(); i++)
            for (int j = 1; j <= t.size(); j++) {
                String a = lits.get(i - 1), b = t.get(j - 1);
                boolean eq = a.equals(b) || (a.length() >= 4 && Model.lev(a, b) <= 1);
                d[i][j] = eq ? d[i - 1][j - 1] + 1 : Math.max(d[i - 1][j], d[i][j - 1]);
            }
        int l = d[lits.size()][t.size()];
        return l - 0.5 * (lits.size() - l) + 0.01 * lits.size();
    }

    // ---------- outline ----------

    private Result run(String text) {
        List<Line> all = new ArrayList<>();
        String[] raw = text.split("\n", -1);
        boolean inNote = false;
        boolean sawNote = false;
        for (int i = 0; i < raw.length; i++) {
            String l = raw[i].replace("\t", "  ");
            if (l.isBlank() || l.trim().startsWith("```")) continue;
            int indent = 0;
            while (l.charAt(indent) == ' ') indent++;
            String rest = l.substring(indent).stripTrailing();
            boolean header = rest.startsWith("Rule:") || rest.startsWith("Definition:");
            if (header) inNote = false;
            if (rest.startsWith("NOTE")) { inNote = true; sawNote = true; }
            if (inNote) continue;
            boolean dash = rest.startsWith("- ") || rest.equals("-");
            all.add(new Line(i + 1, indent, dash, dash ? rest.substring(1).strip() : rest));
        }
        // v2.1: a section consisting only of NOTE lines is a decline, not an error
        if (v21 && all.isEmpty() && sawNote) return new Result(List.of(), true);
        List<List<Line>> blocks = new ArrayList<>();
        List<Line> stray = new ArrayList<>();
        List<Line> cur = null;
        for (Line l : all) {
            if (!l.dash() && (l.text().startsWith("Rule:") || l.text().startsWith("Definition:"))) { cur = new ArrayList<>(); blocks.add(cur); }
            if (cur == null) stray.add(l); else cur.add(l);
        }
        for (List<Line> b : blocks) registerTerm(m, b.get(0).text());
        List<Block> out = new ArrayList<>();
        if (!stray.isEmpty() || blocks.isEmpty()) {
            Line l = stray.isEmpty() ? new Line(1, 0, false, "") : stray.get(0);
            out.add(new Block("?", "?", l.no(), List.of(), List.of(new Diag(l.no(), l.text(), Cat.STRUCTURE,
                    "a block must start with 'Rule: <name>' or 'Definition: a <type> is <term> if all of the following hold:'", "Rule: <name>", null,
                    "Rule: <name>\nWhen all of the following hold:\n- <clause>\nthen:\n- <action>"))));
        }
        for (List<Line> b : blocks) out.add(block(b));
        return new Result(out, false);
    }

    private static final Pattern DEF = Pattern.compile("^Definition:\\s*(a|an)\\s+(.+?)\\s+is\\s+(?:(?:a|an)\\s+)?(.+?)\\s+if\\s+(all|any)\\s+of\\s+the\\s+following\\s+hold:$");

    /** registers the term of a Definition header (so other blocks can use it); returns false if the header is malformed. */
    static boolean registerTerm(Model m, String header) {
        Matcher d = DEF.matcher(header.trim());
        if (!d.matches()) return false;
        String type = m.typeWords.get(d.group(2).toLowerCase());
        if (type == null) return false;
        m.terms.add(type + "|" + String.join(" ", Tok.tokens(d.group(3))));
        return true;
    }

    private void structure(Line l, String reason, String nearest, String available, String suggestion) {
        diags.add(new Diag(l.no(), l.text(), Cat.STRUCTURE, reason, nearest, available, suggestion));
        rejected.add(l.no());
    }

    private void emit(int depth, String s) { tree.add("  ".repeat(depth) + s); }

    private Block block(List<Line> lines) {
        ls = lines;
        pos = 1;
        diags = new ArrayList<>();
        tree = new ArrayList<>();
        actionRefs = new LinkedHashSet<>();
        P = new Phrases(m);
        P.v21 = v21;
        Line head = ls.get(0);
        boolean isDef = head.text().startsWith("Definition:");
        Scope top = new Scope(null);
        String name;
        boolean any;
        if (isDef) {
            Matcher d = DEF.matcher(head.text());
            name = head.text().substring(11).trim();
            if (!d.matches()) {
                structure(head, "malformed Definition header", "Definition: a <type> is <term> if all of the following hold:", "types: " + m.typeWords.keySet(),
                        "Definition: a <type> is <term> if all of the following hold:");
                return new Block("Definition", name, head.no(), tree, diags);
            }
            String type = m.typeWords.get(d.group(2).toLowerCase());
            if (type == null) {
                List<String> close = Model.closest(d.group(2).toLowerCase(), m.typeWords.keySet(), 2);
                diags.add(new Diag(head.no(), head.text(), Cat.UNKNOWN_WORD, "'" + d.group(2) + "' is not a type in the data model", "Definition: a <type> is <term> if all of the following hold:",
                        "types: " + m.typeWords.keySet() + (close.isEmpty() ? "" : "; closest: " + close), close.isEmpty() ? null : head.text().replace(d.group(2), close.get(0))));
                return new Block("Definition", name, head.no(), tree, diags);
            }
            String term = String.join(" ", Tok.tokens(d.group(3)));
            for (Prop p : m.entity(type).props.values()) {
                if (p.type().kind() == Kind.ENUM && m.enums.get(p.type().cls()).contains(term))
                    diags.add(new Diag(head.no(), head.text(), Cat.AMBIGUOUS, "the term '" + term + "' is already a state word of " + type + " (" + p.phrase() + ")", null,
                            "state words of " + type + ": " + m.enums.get(p.type().cls()), "choose a different term"));
            }
            any = d.group(4).equals("any");
            Binding self = new Binding(m.word(type).replace(' ', '_'), type, null, false, head.no());
            top.list.add(self);
            P.ever.add(self);
            emit(0, "Definition: " + m.word(type) + " is '" + term + "' (subject $" + self.var + ")");
            emit(1, any ? "any of" : "all of");
            int c = items(0, top, any, 2, head.no(), "Definition");
            if (c == 0) structure(head, "the definition has no conditions: expected '- <clause>' at indentation 0 on the next line", "- <clause>", null, null);
            while (pos < ls.size()) {
                Line l = ls.get(pos++);
                structure(l, l.text().equals("then:") ? "a Definition has no 'then:' section; actions belong in a Rule" : "unexpected line in a Definition: expected '- <clause or group>' at indentation 0",
                        "- <clause>", "group keywords: " + KEYWORDS, null);
                if (l.text().equals("then:")) break;
            }
            return new Block("Definition", name, head.no(), tree, diags);
        }
        name = head.text().substring(5).trim();
        if (name.isEmpty()) structure(head, "the rule has no name", "Rule: <name>", null, "Rule: <short name>");
        emit(0, "Rule: " + name);
        any = false;
        int whenLine = head.no();
        if (pos < ls.size() && !ls.get(pos).dash() && ls.get(pos).text().matches("When (all|any) of the following hold:")) {
            any = ls.get(pos).text().contains(" any ");
            whenLine = ls.get(pos).no();
            pos++;
        } else {
            Line l = pos < ls.size() ? ls.get(pos) : head;
            structure(l, "expected 'When all of the following hold:' (or 'When any of the following hold:') on the line after 'Rule:'", "When all of the following hold:", null, "When all of the following hold:");
            if (pos < ls.size() && !l.dash() && !l.text().equals("then:")) pos++;
        }
        emit(1, any ? "any of" : "all of");
        int count = 0;
        boolean sawThen = false;
        while (true) {
            count += items(0, top, any, 2, whenLine, "When");
            if (pos >= ls.size()) break;
            Line l = ls.get(pos);
            if (!l.dash() && l.text().equals("then:")) { pos++; sawThen = true; break; }
            if (l.dash()) {
                structure(l, "unexpected indentation: this item is at " + l.indent() + " spaces, less than the group it follows", null, "items of the top-level group are at indentation 0", null);
            } else if (l.text().matches("^(within|with no|for the same)\\b.*")) {
                structure(l, "'" + l.text() + "' only applies to a sequence: it must sit inside '- in order:', at the indentation of its items, without a dash", "- in order:", null, null);
            } else {
                String nk = Model.closest(l.text(), List.of("then:", "When all of the following hold:"), 1).stream().findFirst().orElse("then:");
                structure(l, "unexpected line: expected '- <clause or group>' at indentation 0, or 'then:'", nk, "group keywords: " + KEYWORDS, l.text().endsWith(":") ? null : "- " + l.text());
            }
            pos++;
        }
        if (count == 0) structure(head, "the rule has no conditions: expected '- <clause>' after the When line", "- <clause>", null, null);
        if (!sawThen) {
            structure(ls.get(ls.size() - 1), "missing 'then:' section after the conditions", "then:", "action forms: " + m.actions.stream().map(ActionShape::text).toList(), "then:\n- <action>");
        } else {
            int acts = 0;
            emit(1, "then");
            while (pos < ls.size()) {
                Line l = ls.get(pos++);
                if (!l.dash() && l.text().toLowerCase().matches("^(else|otherwise|or else)\\b.*")) {
                    structure(l, "there is no else branch ('" + l.text() + "'): a rule has one 'then:' section", "Rule: <name>", null,
                            "write a second rule with the complementary condition (the actions after this line were checked as if they belonged to this rule)");
                    continue;
                }
                if (!l.dash()) { structure(l, "expected '- <action>' at indentation 0", "- <action>", "action forms: " + m.actions.stream().map(ActionShape::text).toList(), "- " + l.text()); continue; }
                acts++;
                clauseLine(l, l.text(), top, Mode.ACTION, 2, "");
            }
            if (acts == 0) structure(ls.get(ls.size() - 1), "'then:' has no actions: expected '- <action>'", "- <action>", "action forms: " + m.actions.stream().map(ActionShape::text).toList(), null);
        }
        List<String> each = new ArrayList<>(), exist = new ArrayList<>();
        for (Binding b : P.ever) (actionRefs.contains(b) ? each : exist).add("$" + b.var);
        if (v21)
            tree.add(1, "  fires when matched; acted on individually: " + (each.isEmpty() ? "(nothing)" : String.join(", ", each)) + (exist.isEmpty() ? "" : "   | only has to exist: " + String.join(", ", exist)));
        else
            tree.add(1, "  fires once per: " + (each.isEmpty() ? "(nothing: once)" : String.join(" x ", each)) + (exist.isEmpty() ? "" : "   | only has to exist: " + String.join(", ", exist)));
        return new Block("Rule", name, head.no(), tree, diags);
    }

    private int items(int indent, Scope sc, boolean branch, int depth, int ownerLine, String owner) {
        int count = 0;
        while (pos < ls.size()) {
            Line l = ls.get(pos);
            if (!l.dash() || l.indent() < indent) break;
            if (l.indent() > indent)
                structure(l, "unexpected indentation: this item is at " + l.indent() + " spaces, but the items of '" + owner + "' (line " + ownerLine + ") are at " + indent,
                        null, "only a group keyword ending in ':' opens a deeper level (two more spaces)", " ".repeat(indent) + "- " + l.text());
            pos++;
            count++;
            item(l, indent, branch ? new Scope(sc, owner) : sc, depth);
        }
        return count;
    }

    private static final Pattern COUNTED = Pattern.compile("^(\\d+ or more times|\\d+ to \\d+ times|exactly \\d+ times|optionally):\\s*(.*)$");

    private void item(Line l, int indent, Scope sc, int depth) {
        String x = l.text();
        boolean branch = x.equals("any of:") || x.equals("none of:") || x.equals("exactly one of:") || x.matches("at least \\d+ of:");
        if (x.equals("all of:") || branch) {
            emit(depth, x.substring(0, x.length() - 1));
            int c = items(indent + 2, sc, branch, depth + 1, l.no(), x);
            if (c == 0) {
                Line nx = pos < ls.size() ? ls.get(pos) : null;
                structure(l, "the group '" + x + "' has no items: expected '- <clause>' at indentation " + (indent + 2) + " on the next line"
                                + (nx != null && nx.dash() ? "; the next item (line " + nx.no() + ") is at indentation " + nx.indent() + ", so it is not inside the group" : ""), "- <clause>",
                        "items of a group are indented two spaces more than the group keyword", nx != null && nx.dash() ? "- " + x + "\n" + " ".repeat(indent + 2) + "- " + nx.text() : null);
            }
        } else if (x.equals("in order:")) {
            seq(l, indent, sc, depth);
        } else if (x.startsWith("not:")) {
            String body = x.substring(4).trim();
            if (body.isEmpty()) { structure(l, "'not:' takes one clause on the same line; for several use '- none of:'", "not: <clause>", null, "- none of:"); skipDeeper(indent); return; }
            clauseLine(l, body, new Scope(sc, "not:"), Mode.COND, depth, "not ");
        } else if (COUNTED.matcher(x).matches() || x.matches("^no .+ within .+$") && m.typeWords.containsKey(x.replaceAll("^no (.+) within .+$", "$1")) && m.entity(m.typeWords.get(x.replaceAll("^no (.+) within .+$", "$1"))).event) {
            structure(l, "counted items and timeouts ('<N> or more times:', 'optionally:', 'no <event name> within <duration>') are only allowed inside '- in order:'", "- in order:", null,
                    "- in order:\n  - " + x);
        } else if (x.endsWith(":")) {
            String nk = Model.closest(x, KEYWORDS, 1).stream().findFirst().orElse(null);
            Matcher num = Pattern.compile("^(?:exactly |at most |more than )?(\\d+)(?: or more)? of:$").matcher(x);
            if (num.matches()) nk = x.startsWith("exactly 1 ") ? "exactly one of:" : "at least " + num.group(1) + " of:";
            String fw = x.split("[ :]")[0].toLowerCase();
            if (Set.of("either", "one", "some", "any", "or").contains(fw)) nk = "any of:";
            if (Set.of("both", "each", "every", "and").contains(fw)) nk = "all of:";
            if (Set.of("neither", "no", "not", "nor", "unless", "except").contains(fw)) nk = "none of:";
            if (Set.of("else", "otherwise").contains(fw)) {
                structure(l, "there is no else branch ('" + x + "')", "Rule: <name>", null, "write a second rule with the complementary condition");
                skipDeeper(indent);
                return;
            }
            structure(l, "unknown keyword '" + x + "'", nk, "group keywords: " + KEYWORDS, nk == null || nk.contains("<") ? null : "- " + nk);
            skipDeeper(indent);
        } else {
            clauseLine(l, x, sc, Mode.COND, depth, "");
        }
    }

    private void skipDeeper(int indent) {
        while (pos < ls.size() && ls.get(pos).indent() > indent) pos++;
    }

    /** v2.1: concrete rewrite for a reference between two items of one 'none of:' group, checked by parsing it. */
    private String negSuggestion(Fail f, String body, List<String> toks, Scope sc, Mode mode, int line) {
        Binding hb = f.hidden;
        String adv = f.advice;
        if (mode != Mode.COND || hb.home == null || !"none of:".equals(hb.home.kind)) return adv;
        boolean sibling = false;
        for (Scope s = sc; s != null; s = s.parent) if (s != hb.home && s.parent == hb.home.parent && "none of:".equals(s.kind)) sibling = true;
        if (!sibling) return adv;
        String intro = null;
        for (Line x : ls) if (x.no() == hb.line && x.dash()) intro = x.text();
        if (intro == null || intro.endsWith(":") || intro.startsWith("not:")) return adv;
        Scope tmp = new Scope(hb.home.parent, "none of:");
        Reading l1 = dry(Tok.tokens(intro), Mode.COND, tmp, line);
        if (l1 == null) return adv;
        tmp.list.addAll(l1.intros());
        if (dry(toks, Mode.COND, tmp, line) == null) return adv;
        return adv + "\nfor example (checked: these two lines parse together):\n- none of:\n  - all of:\n    - " + intro + "\n    - " + body;
    }

    private void clauseLine(Line l, String body, Scope sc, Mode mode, int depth, String prefix) {
        for (String[] ni : NOT_IMPLEMENTED) {
            if (!body.matches(ni[0])) continue;
            diags.add(new Diag(l.no(), body, Cat.NOT_IMPLEMENTED, "not implemented in prototype: " + ni[1], null, null, "no author change needed; the schema allows this form"));
            rejected.add(l.no());
            return;
        }
        List<String> toks = Tok.tokens(body);
        if (toks.isEmpty()) { structure(l, "empty item", "- <clause>", null, null); return; }
        long t0 = System.nanoTime();
        ClauseStat mine = null;
        try {
            Reading r;
            try {
                r = clause(toks, mode, sc, l.no(), false);
            } finally {
                mine = cur;
            }
            sc.list.addAll(r.intros());
            for (Binding b : r.intros()) b.home = sc;
            P.ever.addAll(r.intros());
            if (mode == Mode.ACTION) actionRefs.addAll(r.refs());
            emit(depth, prefix + r.canon());
        } catch (Fail f) {
            String sug = f.suggestion;
            for (String[] fx : f.fixes) {
                if (sug != null) break;
                int i = body.toLowerCase().indexOf(fx[0].toLowerCase());
                if (i < 0) continue;
                String fixed = body.substring(0, i) + fx[1] + body.substring(i + fx[0].length());
                if (dry(Tok.tokens(fixed), mode, sc, l.no()) != null) sug = "- " + (prefix.equals("not ") ? "not: " : prefix) + fixed;
            }
            if (sug == null && f.fixFrom != null && f.cat == Cat.UNKNOWN_WORD)
                sug = "closest known wording is '" + f.fixTo + "' (for '" + f.fixFrom + "'), but the line does not parse with it either" + (f.advice == null ? "" : "; " + f.advice);
            if (sug == null && v21 && f.hidden != null) sug = negSuggestion(f, body, toks, sc, mode, l.no());
            if (sug == null) sug = f.advice;
            if (f.recoverType != null) {
                Scope root = sc;
                while (root.parent != null) root = root.parent;
                boolean have = false;
                for (Binding b : root.list) if (b.type.equals(f.recoverType) && b.label == null && !b.other) have = true;
                if (!have) {
                    Binding b = new Binding(P.var(f.recoverType, null, false), f.recoverType, null, false, l.no());
                    root.list.add(b);
                    P.ever.add(b);
                }
            }
            String reason = f.getMessage();
            if (f.cat == Cat.REFERENCE && !rejected.isEmpty()) reason += " (note: line" + (rejected.size() > 1 ? "s " : " ") + rejected + " rejected earlier; this may be a consequence)";
            diags.add(new Diag(l.no(), body, f.cat, reason, f.pattern, f.available, sug));
            rejected.add(l.no());
            if (salvage != null) { sc.list.addAll(salvage.intros()); P.ever.addAll(salvage.intros()); salvage = null; }
            else recover(toks, sc, l.no());
        } finally {
            if (mine != null) mine.clauseNanos = System.nanoTime() - t0;
        }
    }

    /** error recovery: things a rejected line visibly tried to introduce stay referable, so one error does not cascade. */
    private void recover(List<String> t, Scope sc, int line) {
        for (int i = 0; i < t.size() - 1; i++) {
            String a = t.get(i);
            if (!a.equals("a") && !a.equals("an") && !a.equals("another")) continue;
            for (int skip = 0; skip <= 2; skip++) {
                String type = null;
                int end = -1;
                for (int j = Math.min(t.size(), i + 1 + skip + 3); j > i + 1 + skip; j--) {
                    type = m.typeWords.get(Phrases.key(t.subList(i + 1 + skip, j)));
                    if (type != null) { end = j; break; }
                }
                if (type == null) continue;
                String label = end < t.size() && t.get(end).startsWith("#") ? t.get(end).substring(1) : null;
                boolean dup = false;
                for (Binding b : sc.visible()) if (label != null ? label.equals(b.label) : b.type.equals(type) && b.label == null && b.other == a.equals("another")) dup = true;
                if (!dup) {
                    P.scope = sc;
                    Binding b = new Binding(P.var(type, label, a.equals("another")), type, label, a.equals("another"), line);
                    b.home = sc;
                    sc.list.add(b);
                    P.ever.add(b);
                }
                break;
            }
        }
    }

    // ---------- sequences ----------

    private void seq(Line head, int indent, Scope sc, int depth) {
        emit(depth, "in order");
        int ii = indent + 2;
        Set<String> types = new LinkedHashSet<>();
        String corr = null;
        Line corrLine = null;
        int count = 0;
        while (true) {
            count += seqItems(ii, sc, depth + 1, types, false, head.no());
            if (pos >= ls.size()) break;
            Line l = ls.get(pos);
            if (l.dash() || l.indent() != ii) break;
            pos++;
            String x = l.text();
            Matcher mm;
            if ((mm = Pattern.compile("^within (.+)$").matcher(x)).matches()) {
                P.reset();
                Expr d = P.duration(Tok.tokens(mm.group(1)));
                if (d == null) structure(l, "'" + mm.group(1) + "' is not a duration", "within <duration>", "units: seconds, minutes, hours, days, weeks, months, years", "within 10 minutes");
                else emit(depth + 1, "within " + d.canon());
            } else if ((mm = Pattern.compile("^with no (.+) in between$").matcher(x)).matches()) {
                String ev = eventType(mm.group(1));
                if (ev == null) structure(l, "'" + mm.group(1) + "' is not an event name", "with no <event name> in between", "event names: " + m.eventNames() + closest(mm.group(1), m.eventNames()), fixName(x, mm.group(1), m.eventNames()));
                else emit(depth + 1, "with no " + ev + " in between");
            } else if ((mm = Pattern.compile("^for the same (.+)$").matcher(x)).matches()) {
                corr = mm.group(1).toLowerCase();
                corrLine = l;
            } else {
                String nk = Model.closest(x, List.of("within <duration>", "with no <event name> in between", "for the same <property>"), 1).stream().findFirst().orElse("within <duration>");
                structure(l, "unexpected line inside 'in order:': an item must start with '- '; without a dash only 'within <duration>', 'with no <event name> in between' and 'for the same <property>' are allowed", nk, null,
                        " ".repeat(ii) + "- " + x);
            }
        }
        if (count == 0) structure(head, "'in order:' has no items: expected '- <event clause>' at indentation " + ii, "- <event clause>", "event clauses: " + m.eventClauseForms(), null);
        boolean explicit = corr != null;
        if (corr == null) corr = m.defaultCorrelation;
        if (corr != null && !types.isEmpty()) {
            Prop key = null;
            String missing = null;
            for (String t : types) {
                Prop p = m.entity(t).props.get(corr);
                if (p == null) missing = t; else key = p;
            }
            if (missing != null) {
                if (explicit) structure(corrLine, "'" + corr + "' is not a property of the event '" + m.word(missing) + "'", "for the same <property>", "properties of " + m.word(missing) + ": " + m.entity(missing).props.keySet(), null);
            } else {
                emit(depth + 1, "for the same " + corr + (explicit ? "" : " (model default)"));
                if (key.type().kind() == Kind.ENTITY) {
                    boolean have = false;
                    for (Binding b : sc.visible()) if (b.type.equals(key.type().cls())) have = true;
                    if (!have) {
                        P.scope = sc;
                        Binding b = new Binding(P.var(key.type().cls(), null, false), key.type().cls(), null, false, head.no());
                        b.home = sc;
                        sc.list.add(b);
                        P.ever.add(b);
                    }
                }
            }
        }
    }

    private String closest(String x, List<String> c) {
        List<String> l = Model.closest(x.toLowerCase(), c, 2);
        return l.isEmpty() ? "" : "; closest: " + l;
    }

    private String fixName(String line, String bad, List<String> c) {
        List<String> l = Model.closest(bad.toLowerCase(), c, 1);
        return l.isEmpty() ? null : line.replace(bad, l.get(0));
    }

    private String eventType(String name) {
        String t = m.typeWords.get(name.toLowerCase().trim());
        if (t == null) t = m.typePlurals.get(name.toLowerCase().trim());
        return t != null && m.entity(t).event ? t : null;
    }

    private int seqItems(int ii, Scope sc, int depth, Set<String> types, boolean branch, int ownerLine) {
        int count = 0;
        while (pos < ls.size()) {
            Line l = ls.get(pos);
            if (!l.dash() || l.indent() < ii) break;
            if (l.indent() > ii)
                structure(l, "unexpected indentation: this item is at " + l.indent() + " spaces, but the items of the sequence or group on line " + ownerLine + " are at " + ii, null, null, " ".repeat(ii) + "- " + l.text());
            pos++;
            count++;
            Scope isc = branch ? new Scope(sc, "any of:") : sc;
            String x = l.text();
            Matcher cm = COUNTED.matcher(x);
            Matcher nm = Pattern.compile("^no (.+) within (.+)$").matcher(x);
            if (x.equals("any of:") || x.equals("all of:")) {
                emit(depth, x.substring(0, x.length() - 1) + " (any order)");
                int c = seqItems(ii + 2, isc, depth + 1, types, x.equals("any of:"), l.no());
                if (c == 0) structure(l, "the group '" + x + "' has no items: expected '- <event clause>' at indentation " + (ii + 2), "- <event clause>", null, null);
            } else if (x.equals("in order:")) {
                seq(l, ii, isc, depth);
            } else if (cm.matches()) {
                int before = P.ever.size();
                clauseLine(l, cm.group(2), new Scope(isc, "counted"), Mode.EVENT, depth, cm.group(1) + ": ");
                for (int i = before; i < P.ever.size(); i++) types.add(P.ever.get(i).type);
            } else if (nm.matches()) {
                String ev = eventType(nm.group(1));
                P.reset();
                Expr d = P.duration(Tok.tokens(nm.group(2)));
                if (ev == null) structure(l, "'" + nm.group(1) + "' is not an event name", "no <event name> within <duration>", "event names: " + m.eventNames() + closest(nm.group(1), m.eventNames()), fixName("- " + x, nm.group(1), m.eventNames()));
                else if (d == null) structure(l, "'" + nm.group(2) + "' is not a duration", "no <event name> within <duration>", "units: seconds, minutes, hours, days, weeks, months, years", null);
                else { emit(depth, "timeout: no " + ev + " within " + d.canon()); types.add(ev); }
            } else if (x.endsWith(":")) {
                String nk = Model.closest(x, List.of("any of:", "all of:", "in order:", "optionally: <event clause>", "<N> or more times: <event clause>"), 1).stream().findFirst().orElse(null);
                structure(l, "unknown keyword '" + x + "' inside 'in order:'", nk, "allowed: any of:, all of:, in order:, <N> or more times:, <N> to <M> times:, exactly <N> times:, optionally:", null);
                skipDeeper(ii);
            } else {
                int before = P.ever.size();
                clauseLine(l, x, isc, Mode.EVENT, depth, "");
                for (int i = before; i < P.ever.size(); i++) types.add(P.ever.get(i).type);
            }
        }
        return count;
    }
}
