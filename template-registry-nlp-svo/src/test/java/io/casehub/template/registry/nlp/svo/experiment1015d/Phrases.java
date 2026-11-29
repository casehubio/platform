package io.casehub.template.registry.nlp.svo.experiment1015d;

import io.casehub.template.registry.nlp.svo.experiment1015d.Model.Kind;
import io.casehub.template.registry.nlp.svo.experiment1015d.Model.Prop;
import io.casehub.template.registry.nlp.svo.experiment1015d.Model.VType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * THROWAWAY experiment (#1015 round 4, copied from round 3): phrase resolution against the lexicon and the current scope.
 * All parses are produced; callers require exactly one reading per clause. Dead ends that were lexically
 * recognisable leave a ranked note, which becomes the diagnostic if the whole clause fails.
 * Round 4 additions are guarded by v21 (schema v2.1): event-anchored windows and the none-of reference advice.
 */
final class Phrases {

    enum Cat { STRUCTURE, NO_SHAPE, SPLIT, UNKNOWN_WORD, TYPE_MISMATCH, REFERENCE, AMBIGUOUS, UNSUPPORTED, NOT_IMPLEMENTED }

    static final class Fail extends RuntimeException {
        final Cat cat;
        int rank;
        final String available;
        final String advice;
        String fixFrom, fixTo, suggestion, pattern;
        /** v2.1: the thing this reference was aimed at, hidden inside a negated group. */
        Binding hidden;

        Fail(Cat cat, int rank, String reason, String available, String advice) {
            super(reason, null, false, false);
            this.cat = cat;
            this.rank = rank;
            this.available = available;
            this.advice = advice;
        }

        /** candidate mechanical rewrites (replace from by to in the line); the first one that parses is suggested. */
        final List<String[]> fixes = new ArrayList<>();
        /** type of an unresolved 'the <type>': a placeholder is put in scope so the error is reported once. */
        String recoverType;

        Fail fix(String from, String to) { fixes.add(new String[] {from, to}); if (fixFrom == null) { fixFrom = from; fixTo = to; } return this; }
    }

    static final class Binding {
        final String var, type, label;
        final boolean other;
        final int line;
        String cons = "";
        /** v2.1: the scope the binding was added to. */
        Scope home;
        Binding(String var, String type, String label, boolean other, int line) {
            this.var = var; this.type = type; this.label = label; this.other = other; this.line = line;
        }
    }

    static final class Scope {
        final Scope parent;
        /** v2.1: keyword of the group whose item opened this scope ("none of:", "any of:", "not:", ...), or null. */
        final String kind;
        final List<Binding> list = new ArrayList<>();
        Scope(Scope parent) { this(parent, null); }
        Scope(Scope parent, String kind) { this.parent = parent; this.kind = kind; }
        List<Binding> visible() {
            List<Binding> out = new ArrayList<>();
            for (Scope s = this; s != null; s = s.parent) out.addAll(s.list);
            return out;
        }
    }

    record Expr(String canon, VType type, List<Binding> intros, Set<Binding> refs) {}

    /** inner / proj: set when this is a projection ("customers of the orders of X"); filters and windows then apply to inner. */
    record Coll(String canon, VType elem, List<Binding> intros, Set<Binding> refs, Coll inner, Prop proj) {
        Coll(String canon, VType elem, List<Binding> intros, Set<Binding> refs) { this(canon, elem, intros, refs, null, null); }
    }

    static final Set<String> UNITS = Set.of("second", "minute", "hour", "day", "week", "month", "year");
    private static final Set<String> FUNCTION = Set.of("the", "a", "an", "another", "other", "of", "'s", "is", "not", "no", "has", "had", "have",
            "and", "in", "on", "at", "to", "with", "most", "recent", "earliest", "latest", "highest", "lowest", "number", "sum", "average",
            "distinct", "last", "next", "same", "different", "times", "over", "under", "least", "than", "more", "less", "equal");

    final Model m;
    Scope scope;
    int lineNo;
    boolean v21;
    final List<Binding> ever = new ArrayList<>();
    final List<Fail> notes = new ArrayList<>();
    String curPattern;
    int curBonus;
    private final Map<String, Object[]> cache = new HashMap<>();
    private int depth;

    Phrases(Model m) { this.m = m; }

    void reset() { notes.clear(); cache.clear(); depth = 0; curPattern = null; curBonus = 0; }

    void truncate(int mark) { while (notes.size() > mark) notes.remove(notes.size() - 1); }

    Fail note(Cat cat, int rank, String reason, String available, String advice) {
        Fail f = new Fail(cat, rank * 10 + Math.min(curBonus, 9), reason, available, advice);
        f.pattern = curPattern;
        notes.add(f);
        return f;
    }

    static String join(List<String> t) { return Tok.text(t); }

    static String key(List<String> t) { return String.join(" ", t); }

    VType ent(String type) { return new VType(Kind.ENTITY, type); }

    static Expr expr(String canon, VType type, Object... parts) {
        List<Binding> intros = new ArrayList<>();
        Set<Binding> refs = new LinkedHashSet<>();
        for (Object o : parts) {
            if (o instanceof Expr e) { for (Binding b : e.intros()) if (!intros.contains(b)) intros.add(b); refs.addAll(e.refs()); }
            if (o instanceof Coll c) { for (Binding b : c.intros()) if (!intros.contains(b)) intros.add(b); refs.addAll(c.refs()); }
            if (o instanceof Binding b) refs.add(b);
        }
        return new Expr(canon, type, intros, refs);
    }

    private String closeHint(String phrase, java.util.Collection<String> cands) {
        List<String> c = Model.closest(phrase, cands, 3);
        return c.isEmpty() ? "" : "; closest: " + c;
    }

    // ---------- literals ----------

    Expr literal(List<String> t) {
        if (t.size() == 1) {
            String x = t.get(0);
            if (x.startsWith("\"")) return expr(x, new VType(Kind.TEXT, null));
            if (x.matches("\\$(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d+)?")) return expr("$" + x.substring(1).replace(",", ""), new VType(Kind.MONEY, null));
            if (x.matches("(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d+)?%?")) return expr(x.replace(",", ""), new VType(Kind.NUMBER, null));
            if (x.matches("\\d{4}-\\d{2}-\\d{2}")) return expr(x, new VType(Kind.DATE, null));
        }
        if (t.size() == 2 && t.get(0).matches("\\d+") && UNITS.contains(Model.singular(t.get(1))))
            return expr(t.get(0) + " " + Model.singular(t.get(1)), new VType(Kind.DURATION, null));
        return null;
    }

    Expr duration(List<String> t) {
        Expr l = literal(t);
        if (l != null && l.type().kind() == Kind.DURATION) return l;
        note(Cat.TYPE_MISMATCH, 88, "'" + join(t) + "' is not a duration", "a duration is a whole number and a unit: seconds, minutes, hours, days, weeks, months, years (e.g. '90 days')",
                t.get(0).matches("\\d.*") ? null : "a duration is always a literal; a duration taken from a property or written in words is not supported");
        return null;
    }

    // ---------- things and navigation paths ----------

    @SuppressWarnings("unchecked")
    List<Expr> path(List<String> t, boolean intro) {
        String key = (intro ? "I|" : "R|") + key(t);
        Object[] hit = cache.get(key);
        if (hit != null) { notes.addAll((List<Fail>) hit[1]); return (List<Expr>) hit[0]; }
        int mark = notes.size();
        Map<String, Expr> out = new LinkedHashMap<>();
        depth++;
        try { pathInto(t, intro, out); } finally { depth--; }
        List<Fail> mine = List.of();
        if (!out.isEmpty()) truncate(mark);
        else {
            if (notes.size() == mark && depth == 0) explainUnknown(t);
            mine = new ArrayList<>(notes.subList(mark, notes.size()));
        }
        List<Expr> res = new ArrayList<>(out.values());
        cache.put(key, new Object[] {res, mine});
        return res;
    }

    private void pathInto(List<String> t, boolean intro, Map<String, Expr> out) {
        int n = t.size();
        if (n == 0) return;
        String first = t.get(0);
        if (first.equals("a") || first.equals("an") || first.equals("another")) {
            Expr e = introduce(t.subList(1, n), first.equals("another"), intro, t);
            if (e != null) out.put(e.canon() + "!", e);
        } else {
            List<String> r = first.equals("the") ? t.subList(1, n) : t;
            boolean other = first.equals("the") && r.size() > 1 && r.get(0).equals("other");
            if (other) r = r.subList(1, r.size());
            String label = null;
            if (r.size() > 1 && r.get(r.size() - 1).startsWith("#")) { label = r.get(r.size() - 1).substring(1); r = r.subList(0, r.size() - 1); }
            String type = r.isEmpty() ? null : m.typeWords.get(key(r));
            if (type == null && label != null && !r.contains("of") && !r.contains("'s")) {
                for (Binding b : scope.visible()) {
                    if (!label.equals(b.label)) continue;
                    note(Cat.REFERENCE, 81, "'" + join(r) + "' is not a type word; the letter " + label + " was given to a " + m.word(b.type) + " on line " + b.line, "refer to a labelled thing by its type word and letter", null)
                            .fix(join(r) + " " + label, m.word(b.type) + " " + label);
                }
            }
            if (type != null) {
                if (label == null && !first.equals("the")) {
                    note(Cat.REFERENCE, 62, "'" + join(t) + "' needs an article or a letter", null, "write 'a " + join(t) + "' to introduce one, 'the " + join(t) + "' to refer back");
                } else {
                    Binding b = lookup(type, label, other, t);
                    if (b != null) out.put("$" + b.var, expr("$" + b.var, ent(type), b));
                }
            }
        }
        if (first.equals("the")) selection(t, intro, out);
        for (int i = 1; i < n - 1; i++) {
            if (!t.get(i).equals("of")) continue;
            List<String> left = t.subList(first.equals("the") ? 1 : 0, i);
            if (left.isEmpty() || left.contains("'s")) continue;
            for (Expr owner : path(t.subList(i + 1, n), intro)) nav(owner, left, n - i - 1, t, out);
        }
        for (int i = 1; i < n; i++) {
            if (t.get(i - 1).equals("'s")) continue;
            List<String> right = t.subList(i, n);
            if (right.get(0).equals("'s")) right = right.subList(1, right.size());
            if (right.isEmpty() || right.contains("of") || right.contains("'s")) continue;
            for (Expr owner : path(t.subList(0, i), intro)) nav(owner, right, i, t, out);
        }
    }

    private void nav(Expr owner, List<String> phrase, int resolved, List<String> whole, Map<String, Expr> out) {
        if (owner.type().kind() == Kind.LIST && !phrase.get(0).startsWith("#")) {
            String el = owner.type().cls();
            Prop ep = m.prop(el, key(phrase));
            if (ep != null) note(Cat.TYPE_MISMATCH, 86, "'" + join(whole) + "': '" + ep.phrase() + "' is a property of one " + m.word(el) + ", but this refers to a list of " + Model.plural(m.word(el)), null,
                    "use an aggregate over the list: 'the sum of the " + m.word(el) + " " + Model.plural(ep.phrase()) + " of <owner>' (also 'the highest', 'the lowest', 'the average'), or introduce one "
                            + m.word(el) + " with '<owner> has a " + m.word(el) + "'");
            return;
        }
        if (owner.type().kind() != Kind.ENTITY) return;
        String type = owner.type().cls();
        String ph = key(phrase);
        Prop p = m.entity(type).props.get(ph);
        if (p != null) {
            String canon = owner.canon() + "." + p.canon();
            out.put(canon, expr(canon, p.type(), owner));
            return;
        }
        if (ph.startsWith("#") || phrase.get(0).equals("the") || phrase.get(0).equals("a")) return;
        Set<String> props = m.entity(type).props.keySet();
        List<String> close = Model.closest(ph, props, 2);
        Fail f = note(Cat.UNKNOWN_WORD, 70 + Math.min(resolved, 9), "'" + join(phrase) + "' is not a property of " + type + " (in '" + join(whole) + "')",
                "properties of " + type + ": " + props + (close.isEmpty() ? "" : "; closest: " + close), null);
        if (!close.isEmpty()) f.fix(join(phrase), close.get(0));
    }

    /** v2.1: advice for a reference to something introduced inside a negated group; never suggests moving it outside. */
    private String negAdvice(Binding b, String w) {
        if (!v21 || b == null || b.home == null) return null;
        String k = b.home.kind;
        if (!"none of:".equals(k) && !"not:".equals(k)) return null;
        boolean sameGroup = false;
        for (Scope s = scope; s != null; s = s.parent) if (s != b.home && s.parent == b.home.parent && "none of:".equals(s.kind)) sameGroup = true;
        String zero = "state the absence as a zero count ('<owner> has no <things>', or 'the number of <things> of <owner> with <property> over <value> is 0')";
        String never = ". Do not move the " + w + " out of the group: that would require one to exist";
        if (sameGroup)
            return "each item of '- none of:' is a separate case, so this line cannot see the " + w + " introduced on line " + b.line
                    + ". Put both lines under one nested '- all of:' inside the '- none of:', or " + zero + never;
        return "the " + w + " of line " + b.line + " exists only inside the negated group ('" + k + "'); when the rule matches there is no such " + w
                + " to refer to. Move this line into the group next to line " + b.line + " (both under a nested '- all of:'), or " + zero + never;
    }

    private Binding lookup(String type, String label, boolean other, List<String> t) {
        List<Binding> vis = scope.visible();
        String w = m.word(type);
        if (label != null) {
            for (Binding b : vis) {
                if (!label.equals(b.label)) continue;
                if (!b.type.equals(type)) {
                    note(Cat.TYPE_MISMATCH, 85, "letter " + label + " was given to a " + m.word(b.type) + " on line " + b.line + ", not to " + (w.matches("^[aeiou].*") ? "an " : "a ") + w, "letters in scope: " + describe(vis),
                            "every letter names one thing; use a different letter for each thing, and the type word it was introduced with")
                            .fix(join(t), m.word(b.type) + " " + label);
                    return null;
                }
                return b;
            }
            List<String> labels = new ArrayList<>();
            for (Binding b : vis) if (b.label != null) labels.add(m.word(b.type) + " " + b.label + " (line " + b.line + ")");
            String hidden = "";
            Binding hb = null;
            for (Binding b : ever) if (label.equals(b.label)) { hidden = "; " + m.word(b.type) + " " + label + " is introduced on line " + b.line + " inside a group, and cannot be referred to from here"; hb = b; }
            String na = negAdvice(hb, w);
            Fail f = note(Cat.REFERENCE, 80, "unresolved reference: nothing labelled " + label + " is in scope here" + hidden,
                    "letters in scope: " + (labels.isEmpty() ? "none" : labels), na != null ? na : "introduce it first, e.g. 'there is a " + w + " " + label + "'");
            if (na != null) f.hidden = hb;
            return null;
        }
        List<Binding> c = new ArrayList<>();
        for (Binding b : vis) if (b.type.equals(type) && b.other == other) c.add(b);
        if (c.size() == 1) return c.get(0);
        String art = w.matches("^[aeiou].*") ? "an " : "a ";
        if (c.isEmpty()) {
            String hint = "no earlier line introduces " + art + w;
            Binding hb = null;
            for (Binding b : ever) if (b.type.equals(type) && !vis.contains(b)) { hint = art + w + " is introduced on line " + b.line + ", but inside a group or 'not:' item; it cannot be referred to from here"; hb = b; }
            if (other) hint = "'the other " + w + "' needs an earlier 'another " + w + "'";
            List<String> navs = new ArrayList<>();
            for (Binding b : vis)
                for (Prop p : m.entity(b.type).props.values())
                    if (p.type().kind() == Kind.ENTITY && p.type().cls().equals(type))
                        navs.add("the " + p.phrase() + " of " + (b.label != null ? m.word(b.type) + " " + b.label : (b.other ? "the other " : "the ") + m.word(b.type)));
            String na = other ? null : negAdvice(hb, w);
            Fail f = note(Cat.REFERENCE, 80, "unresolved reference '" + join(t) + "': " + hint, "things in scope: " + describe(vis) + (navs.isEmpty() ? "" : "; reachable from them: " + navs),
                    na != null ? na
                            : !hint.startsWith("no earlier") && !other ? "introduce the " + w + " before the group, at the outer level, if it is needed here"
                            : navs.isEmpty() ? "introduce it on an earlier line of the same group, e.g. '- there is " + art + w + "'"
                            : "reach it by navigation (" + navs.get(0) + "), or introduce it on an earlier line with '" + art + w + "'");
            if (na != null) f.hidden = hb;
            if (!other) {
                for (String nv : navs) f.fix(join(t), nv);
                if (hint.startsWith("no earlier")) f.fix(join(t), art + w);
                f.recoverType = type;
            }
            return null;
        }
        List<String> cand = new ArrayList<>();
        for (Binding b : c) cand.add((b.label == null ? "the " + w : w + " " + b.label) + " introduced on line " + b.line);
        boolean labelled = c.stream().allMatch(b -> b.label != null);
        note(Cat.REFERENCE, 82, "ambiguous reference '" + join(t) + "': " + c.size() + " candidates", "candidates: " + cand,
                labelled ? "refer to one by its letter, e.g. '" + w + " " + c.get(0).label + "'"
                        : "give each a letter where it is introduced (e.g. '" + art + w + " A') and refer to it as '" + w + " A'");
        return null;
    }

    String describe(List<Binding> vis) {
        if (vis.isEmpty()) return "none";
        List<String> out = new ArrayList<>();
        for (Binding b : vis) out.add((b.label != null ? m.word(b.type) + " " + b.label : b.other ? "the other " + m.word(b.type) : "the " + m.word(b.type)) + " (line " + b.line + ")");
        return out.toString();
    }

    String var(String type, String label, boolean other) {
        String base = m.word(type).replace(' ', '_');
        if (label != null) return base + "_" + label;
        if (other) base = base + "_other";
        int n = 0;
        for (Binding b : ever) if (b.type.equals(type) && b.label == null && b.other == other) n++;
        return n == 0 ? base : base + (n + 1);
    }

    private Expr introduce(List<String> r, boolean other, boolean allowed, List<String> full) {
        String label = null;
        if (r.size() > 1 && r.get(r.size() - 1).startsWith("#")) { label = r.get(r.size() - 1).substring(1); r = r.subList(0, r.size() - 1); }
        for (int j = 0; j < r.size(); j++) {
            String type = m.typeWords.get(key(r.subList(j, r.size())));
            if (type == null) continue;
            String cons = mods(type, r.subList(0, j));
            if (cons == null) return null;
            Binding b = newBinding(type, label, other, allowed, full);
            if (b == null) return null;
            b.cons = cons;
            return new Expr("$" + b.var, ent(type), List.of(b), Set.of(b));
        }
        return null;
    }

    Binding newBinding(String type, String label, boolean other, boolean allowed, List<String> full) {
        String w = m.word(type);
        if (!allowed) {
            note(Cat.REFERENCE, 75, "'" + join(full) + "' would introduce a new " + w + " here, where an existing thing is needed", "things in scope: " + describe(scope.visible()),
                    "introduce it on its own line first, then refer to it with 'the " + w + "'");
            return null;
        }
        if (label != null) for (Binding b : scope.visible()) if (label.equals(b.label)) {
            note(Cat.REFERENCE, 85, "letter " + label + " is already used for the " + m.word(b.type) + " introduced on line " + b.line, null,
                    "refer to it as '" + m.word(b.type) + " " + label + "' (no article), or pick a new letter");
            return null;
        }
        if (other) {
            boolean any = false;
            for (Binding b : scope.visible()) if (b.type.equals(type)) any = true;
            if (!any) {
                note(Cat.REFERENCE, 80, "'another " + w + "' needs an earlier " + w + " to differ from", "things in scope: " + describe(scope.visible()), null)
                        .fix("another " + w, (w.matches("^[aeiou].*") ? "an " : "a ") + w);
                return null;
            }
        }
        return new Binding(var(type, label, other), type, label, other, lineNo);
    }

    /** state words, yes/no properties, defined terms in front of a noun. "" for none, null (with a note) if unresolvable. */
    String mods(String type, List<String> t) {
        if (t.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < t.size()) {
            String hit = null;
            int used = 0;
            for (int j = t.size(); j > i; j--) {
                String c = mod1(type, key(t.subList(i, j)), false);
                if (c != null) { hit = c; used = j - i; break; }
            }
            if (hit == null) { mod1(type, key(t.subList(i, t.size())), true); return null; }
            sb.append("[").append(hit).append("]");
            i += used;
        }
        return sb.toString();
    }

    private String mod1(String type, String phrase, boolean noteIt) {
        List<String> hits = new ArrayList<>();
        for (Prop p : m.entity(type).props.values()) {
            if (p.type().kind() == Kind.ENUM && m.enums.get(p.type().cls()).contains(phrase)) hits.add(p.canon() + "=" + phrase.replace(' ', '_'));
            if (p.type().kind() == Kind.BOOL && p.phrase().equals(phrase)) hits.add(p.canon());
        }
        if (m.terms.contains(type + "|" + phrase)) hits.add("is:" + phrase.replace(' ', '_'));
        if (hits.size() == 1) return hits.get(0);
        if (noteIt) {
            List<String> mods = m.modifiers(type);
            if (hits.isEmpty()) {
                List<String> close = Model.closest(phrase, mods, 2);
                Fail f = note(Cat.UNKNOWN_WORD, 66, "'" + phrase + "' is not a state word, yes/no property or defined term of " + type,
                        "for a " + m.word(type) + ": " + (mods.isEmpty() ? "none" : mods) + (close.isEmpty() ? "" : "; closest: " + close),
                        "if this is a new concept, write a 'Definition: a " + m.word(type) + " is " + phrase + " if ...' block");
                if (!close.isEmpty()) f.fix(phrase, close.get(0));
            } else {
                note(Cat.AMBIGUOUS, 92, "'" + phrase + "' has " + hits.size() + " meanings for a " + m.word(type) + ": " + hits, null,
                        "a defined term must not be a state word of the same type; rename the term");
            }
        }
        return null;
    }

    // ---------- collections, relations, selections, aggregates ----------

    List<String> relNames(String ot) {
        List<String> out = new ArrayList<>();
        for (Prop p : m.entity(ot).props.values()) if (p.type().kind() == Kind.LIST || p.type().kind() == Kind.ENTITY) out.add(p.phrase());
        for (Model.Entity e : m.entities.values())
            for (Prop p : e.props.values())
                if (p.type().kind() == Kind.ENTITY && p.type().cls().equals(ot) && !out.contains(Model.plural(e.word))) out.add(Model.plural(e.word));
        return out;
    }

    /** things of a kind related to an owner: "overdue invoices" of a customer; either direction of a relationship. */
    Coll rel(Expr owner, List<String> left) {
        String ot = owner.type().cls();
        for (int j = 0; j < left.size(); j++) {
            String noun = key(left.subList(j, left.size()));
            String base;
            String et;
            Prop p = m.prop(ot, noun);
            if (p != null && (p.type().kind() == Kind.LIST || p.type().kind() == Kind.ENTITY)) {
                base = owner.canon() + "." + p.canon();
                et = p.type().cls();
            } else {
                String tt = m.typeWords.get(noun);
                if (tt == null) tt = m.typePlurals.get(noun);
                if (tt == null) continue;
                List<Prop> fwd = new ArrayList<>();
                for (Prop q : m.entity(ot).props.values())
                    if ((q.type().kind() == Kind.LIST || q.type().kind() == Kind.ENTITY) && q.type().cls().equals(tt)) fwd.add(q);
                List<Prop> rev = new ArrayList<>();
                for (Prop q : m.entity(tt).props.values()) if (q.type().kind() == Kind.ENTITY && q.type().cls().equals(ot)) rev.add(q);
                if (fwd.size() == 1) base = owner.canon() + "." + fwd.get(0).canon();
                else if (fwd.size() > 1) {
                    note(Cat.AMBIGUOUS, 86, "a " + m.word(ot) + " is related to " + Model.plural(m.word(tt)) + " in " + fwd.size() + " ways", "name the property: " + fwd.stream().map(Prop::phrase).toList(), null);
                    return null;
                } else if (rev.size() == 1) base = Model.plural(m.word(tt)).replace(' ', '_') + "(" + rev.get(0).canon() + "=" + owner.canon() + ")";
                else if (rev.size() > 1) {
                    note(Cat.AMBIGUOUS, 86, "a " + m.word(tt) + " refers to a " + m.word(ot) + " in " + rev.size() + " ways (" + rev.stream().map(Prop::phrase).toList() + ")", null,
                            "navigate from the " + m.word(tt) + " instead, e.g. 'the " + rev.get(0).phrase() + " of the " + m.word(tt) + " is the " + m.word(ot) + "'");
                    return null;
                } else {
                    note(Cat.TYPE_MISMATCH, 84, "the data model has no relationship between a " + m.word(ot) + " and " + Model.plural(m.word(tt)), "a " + m.word(ot) + " has: " + relNames(ot),
                            "for unrelated things use '... and ... have the same <property>'");
                    return null;
                }
                et = tt;
            }
            String cons = mods(et, left.subList(0, j));
            if (cons == null) return null;
            return new Coll(base + cons, ent(et), owner.intros(), owner.refs());
        }
        List<String> names = relNames(ot);
        String noun = key(left);
        Fail f = note(Cat.UNKNOWN_WORD, 74, "'" + join(left) + "' is not something a " + m.word(ot) + " has", "a " + m.word(ot) + " has: " + names + closeHint(noun, names), null);
        List<String> close = Model.closest(noun, names, 1);
        if (!close.isEmpty()) f.fix(join(left), close.get(0));
        return null;
    }

    List<Coll> coll(List<String> t0, boolean intro) {
        List<Coll> out = new ArrayList<>();
        if (t0.isEmpty()) return out;
        boolean the = t0.get(0).equals("the");
        List<String> x = the ? t0.subList(1, t0.size()) : t0;
        if (!the) {
            for (int j = 0; j < x.size(); j++) {
                String type = m.typePlurals.get(key(x.subList(j, x.size())));
                if (type == null) continue;
                String cons = mods(type, x.subList(0, j));
                if (cons != null) out.add(new Coll("all_" + Model.plural(m.word(type)).replace(' ', '_') + cons, ent(type), List.of(), Set.of()));
                break;
            }
        }
        for (int i = 1; i < x.size() - 1; i++) {
            if (!x.get(i).equals("of")) continue;
            List<String> left = x.subList(0, i);
            List<String> right = x.subList(i + 1, x.size());
            for (Expr owner : path(right, intro)) {
                if (owner.type().kind() != Kind.ENTITY) continue;
                Coll c = rel(owner, left);
                if (c != null) out.add(c);
            }
            for (Coll inner : coll(right, intro)) {
                if (inner.elem().kind() != Kind.ENTITY) continue;
                Prop p = m.prop(inner.elem().cls(), key(left));
                if (p == null) continue;
                VType et = p.type().kind() == Kind.LIST ? ent(p.type().cls()) : p.type();
                out.add(new Coll(inner.canon() + "." + p.canon(), et, inner.intros(), inner.refs(), inner.inner() != null ? inner.inner() : inner, p));
            }
        }
        return out;
    }

    private void selection(List<String> t, boolean intro, Map<String, Expr> out) {
        int n = t.size();
        String fn = null;
        int k = 0;
        if (n > 3 && t.get(1).equals("most") && t.get(2).equals("recent")) { fn = "latest"; k = 3; }
        else if (n > 2 && t.get(1).equals("latest")) { fn = "latest"; k = 2; }
        else if (n > 2 && t.get(1).equals("earliest")) { fn = "earliest"; k = 2; }
        if (fn != null) {
            for (Coll c : coll(t.subList(k, n), intro)) {
                if (c.elem().kind() != Kind.ENTITY) continue;
                List<Prop> dates = m.dateProps(c.elem().cls());
                if (dates.size() != 1) {
                    note(Cat.TYPE_MISMATCH, 86, "'" + join(t) + "': a " + m.word(c.elem().cls()) + " has " + dates.size() + " date properties, so 'most recent / earliest' is undefined",
                            "date properties: " + dates.stream().map(Prop::phrase).toList(), "use 'the <thing> of <owner> with the highest <property>'");
                    continue;
                }
                String canon = fn + "(" + c.canon() + " by " + dates.get(0).canon() + ")";
                out.put(canon, expr(canon, c.elem(), c));
            }
        }
        for (int w = 2; w + 3 < n; w++) {
            if (!t.get(w).equals("with") || !t.get(w + 1).equals("the")) continue;
            String hl = t.get(w + 2);
            if (!hl.equals("highest") && !hl.equals("lowest")) continue;
            for (Coll c : coll(t.subList(1, w), intro)) {
                if (c.elem().kind() != Kind.ENTITY) continue;
                Prop p = m.entity(c.elem().cls()).props.get(key(t.subList(w + 3, n)));
                if (p == null || !(p.type().kind() == Kind.NUMBER || p.type().kind() == Kind.MONEY || p.type().kind() == Kind.DATE)) {
                    note(Cat.UNKNOWN_WORD, 78, "'" + join(t.subList(w + 3, n)) + "' is not a number, money or date property of " + c.elem().cls(),
                            "properties of " + c.elem().cls() + ": " + m.entity(c.elem().cls()).props.keySet(), null);
                    continue;
                }
                String canon = (hl.equals("highest") ? "max" : "min") + "_by(" + c.canon() + " by " + p.canon() + ")";
                out.put(canon, expr(canon, c.elem(), c));
            }
        }
    }

    private static final String[][] FILTER_OPS = {{"gt", "over"}, {"gt", "more", "than"}, {"lt", "under"}, {"lt", "less", "than"}, {"ge", "at", "least"}, {"le", "at", "most"}, {"eq", "equal", "to"}};

    /** v2.1: window text ("within last 30 day", "within 60 second before $x.time") and the anchor expression, if any. */
    record Window(String text, Expr anchor) {}

    /** v2.1: the dates an anchor phrase can stand for (a date, or a thing with exactly one date property). */
    List<Expr> anchorDates(List<String> t) {
        List<Expr> out = new ArrayList<>();
        for (Expr e : path(t, false)) {
            Expr d = dateOf(e, t);
            if (d != null) out.add(d);
        }
        return out;
    }

    List<Expr> agg(List<String> t, boolean intro) {
        List<Expr> out = new ArrayList<>();
        int n = t.size();
        if (n < 4 || !t.get(0).equals("the")) return out;
        String fn;
        int k;
        String a = t.get(1), b = t.get(2);
        if (a.equals("number") && b.equals("of")) { fn = "count"; k = 3; }
        else if (a.equals("sum") && b.equals("of")) { fn = "sum"; k = 3; }
        else if (a.equals("average") && b.equals("of")) { fn = "avg"; k = 3; }
        else if (a.equals("highest")) { fn = "max"; k = 2; }
        else if (a.equals("lowest")) { fn = "min"; k = 2; }
        else if (a.equals("average")) { fn = "avg"; k = 2; }
        else return out;
        List<String> body = new ArrayList<>(t.subList(k, n));
        List<Window> windows = new ArrayList<>();
        int bs = body.size();
        if (bs > 5 && body.get(bs - 5).equals("in") && body.get(bs - 4).equals("the") && body.get(bs - 3).equals("last")) {
            Expr d = duration(body.subList(bs - 2, bs));
            if (d == null) return out;
            windows.add(new Window("within last " + d.canon(), null));
            body = body.subList(0, bs - 5);
        } else if (v21) {
            String rel = null;
            Expr dur = null;
            List<String> anchor = null;
            int cut = -1;
            for (int i = 1; i + 5 < bs && cut < 0; i++) {
                if (body.get(i).equals("in") && body.get(i + 1).equals("the") && body.get(i + 4).equals("before")) {
                    Expr d = literal(body.subList(i + 2, i + 4));
                    if (d != null && d.type().kind() == Kind.DURATION) { rel = "before"; dur = d; anchor = body.subList(i + 5, bs); cut = i; }
                }
            }
            for (int i = 1; i + 4 < bs && cut < 0; i++) {
                if (body.get(i).equals("within") && body.get(i + 3).equals("of")) {
                    Expr d = literal(body.subList(i + 1, i + 3));
                    if (d != null && d.type().kind() == Kind.DURATION) { rel = "of"; dur = d; anchor = body.subList(i + 4, bs); cut = i; }
                }
            }
            if (cut >= 0) {
                List<Expr> ads = anchorDates(new ArrayList<>(anchor));
                if (ads.isEmpty()) return out;
                for (Expr ad : ads) windows.add(new Window("within " + dur.canon() + " " + rel + " " + ad.canon(), ad));
                body = body.subList(0, cut);
            }
        }
        List<String> filter = null;
        int wi = body.lastIndexOf("with");
        if (wi > 0 && wi < body.size() - 2) { filter = body.subList(wi + 1, body.size()); body = body.subList(0, wi); }
        boolean distinct = false;
        if (fn.equals("count") && !body.isEmpty() && body.get(0).equals("distinct")) { distinct = true; body = body.subList(1, body.size()); }
        record Src(Coll c, Prop p) {}
        List<Src> srcs = new ArrayList<>();
        if (fn.equals("count")) {
            for (Coll c : coll(body, intro)) srcs.add(new Src(c, null));
        } else {
            List<String> x = !body.isEmpty() && body.get(0).equals("the") ? body.subList(1, body.size()) : body;
            for (int i = 1; i < x.size() - 1; i++) {
                if (!x.get(i).equals("of")) continue;
                List<String> left = x.subList(0, i);
                List<String> right = x.subList(i + 1, x.size());
                for (Coll c : coll(right, intro)) {
                    if (c.elem().kind() != Kind.ENTITY) continue;
                    Prop p = m.prop(c.elem().cls(), key(left));
                    if (p != null) srcs.add(new Src(c, p));
                }
                for (Expr owner : path(right, intro)) {
                    if (owner.type().kind() != Kind.ENTITY) continue;
                    for (int j = 1; j < left.size(); j++) {
                        int mark = notes.size();
                        Coll c = rel(owner, left.subList(0, j));
                        if (c == null) { truncate(mark); continue; }
                        Prop p = m.prop(c.elem().cls(), key(left.subList(j, left.size())));
                        if (p != null) srcs.add(new Src(c, p));
                        else note(Cat.UNKNOWN_WORD, 76, "'" + join(left.subList(j, left.size())) + "' is not a property of " + c.elem().cls() + " (in '" + join(t) + "')",
                                "properties of " + c.elem().cls() + ": " + m.entity(c.elem().cls()).props.keySet(), null);
                    }
                }
            }
        }
        List<Window> wins = windows.isEmpty() ? java.util.Collections.singletonList((Window) null) : windows;
        for (Src s : srcs) for (Window window : wins) {
            String canon = s.c().canon();
            List<Object> parts = new ArrayList<>();
            parts.add(s.c());
            VType vt = new VType(Kind.NUMBER, null);
            if (s.p() != null) {
                Kind pk = s.p().type().kind();
                if (pk != Kind.NUMBER && pk != Kind.MONEY) {
                    note(Cat.TYPE_MISMATCH, 87, "'" + s.p().phrase() + "' of " + s.p().owner() + " is " + s.p().type() + "; " + fn + " needs a number or money property", null, null);
                    continue;
                }
                vt = s.p().type();
            }
            if (filter != null || window != null) {
                Coll target = s.c().inner() != null && s.c().inner().inner() == null ? s.c().inner() : s.c();
                String tail = target == s.c() ? "" : s.c().canon().substring(target.canon().length());
                canon = target.canon();
                if (target.elem().kind() != Kind.ENTITY) { note(Cat.TYPE_MISMATCH, 86, "a filter or window needs a collection of things, not of " + target.elem(), null, null); continue; }
                String et = target.elem().cls();
                if (filter != null) {
                    String fc = null;
                    for (String[] op : FILTER_OPS) {
                        int len = op.length - 1;
                        for (int p0 = 1; p0 + len < filter.size() && fc == null; p0++) {
                            boolean eq = true;
                            for (int q = 0; q < len; q++) if (!filter.get(p0 + q).equals(op[q + 1])) eq = false;
                            if (!eq) continue;
                            Prop fp = m.entity(et).props.get(key(filter.subList(0, p0)));
                            if (fp == null) continue;
                            for (Expr v : value(filter.subList(p0 + len, filter.size()), fp.type(), intro)) { fc = "[" + fp.canon() + " " + op[0] + " " + v.canon() + "]"; parts.add(v); }
                        }
                    }
                    if (fc == null) {
                        note(Cat.UNKNOWN_WORD, 79, "the filter 'with " + join(filter) + "' is not '<property of " + et + "> <over | under | at least | at most | equal to> <value>'",
                                "properties of " + et + ": " + m.entity(et).props.keySet(), "for a richer filter write a Definition and use its term before the noun");
                        continue;
                    }
                    canon += fc;
                }
                if (window != null) {
                    List<Prop> dates = m.dateProps(et);
                    if (dates.size() != 1) {
                        note(Cat.TYPE_MISMATCH, 86, (window.anchor() == null ? "'in the last " + window.text().substring(12) + "'" : "an event-anchored window") + " needs the " + m.word(et) + " to have exactly one date property; it has " + dates.size(), null, null);
                        continue;
                    }
                    canon += "[" + dates.get(0).canon() + " " + window.text() + "]";
                    if (window.anchor() != null) parts.add(window.anchor());
                }
                canon += tail;
            }
            String c2 = fn + "(" + (distinct ? "distinct " : "") + canon + (s.p() == null ? "" : " . " + s.p().canon()) + ")";
            out.add(expr(c2, vt, parts.toArray()));
        }
        return out;
    }

    // ---------- values ----------

    static boolean compat(VType exp, VType found) {
        if (exp == null) return true;
        if (exp.kind() != found.kind()) return false;
        return exp.cls() == null || found.cls() == null || exp.cls().equals(found.cls());
    }

    String kindName(VType t) {
        return switch (t.kind()) {
            case NUMBER -> "a number";
            case MONEY -> "an amount of money";
            case DATE -> "a date";
            case TEXT -> "quoted text";
            case BOOL -> "yes/no";
            case DURATION -> "a duration";
            case ENUM -> "one of " + m.enums.get(t.cls());
            case ENTITY -> (m.word(t.cls()).matches("^[aeiou].*") ? "an " : "a ") + m.word(t.cls());
            case LIST -> "a list of " + Model.plural(m.word(t.cls()));
        };
    }

    List<Expr> value(List<String> t, VType exp, boolean intro) {
        int mark = notes.size();
        List<Expr> all = new ArrayList<>();
        Expr lit = literal(t);
        if (lit != null) all.add(lit);
        else {
            if (t.size() > 2 && t.get(0).matches("\\d+(\\.\\d+)?") && t.get(1).equals("times")) {
                for (Expr e : value(t.subList(2, t.size()), exp, intro)) all.add(expr(t.get(0) + " * " + e.canon(), e.type(), e));
            }
            if (exp != null && exp.kind() == Kind.ENUM && m.enums.get(exp.cls()).contains(key(t))) all.add(expr("'" + key(t) + "'", exp));
            if (exp != null && exp.kind() == Kind.BOOL && (key(t).equals("yes") || key(t).equals("no"))) all.add(expr(key(t), exp));
            all.addAll(agg(t, intro));
            all.addAll(path(t, intro));
        }
        List<Expr> ok = new ArrayList<>();
        for (Expr e : all) if (compat(exp, e.type())) ok.add(e);
        if (!ok.isEmpty()) { truncate(mark); return ok; }
        if (!all.isEmpty()) {
            truncate(mark);
            Expr f = all.get(0);
            Fail n = note(Cat.TYPE_MISMATCH, 90, "type mismatch: expected " + kindName(exp) + " but '" + join(t) + "' is " + kindName(f.type()), null, null);
            if (exp.kind() == Kind.MONEY && f.type().kind() == Kind.NUMBER && lit != null) n.fix(join(t), "$" + join(t));
            if (exp.kind() == Kind.NUMBER && f.type().kind() == Kind.MONEY && lit != null) n.fix(join(t), join(t).substring(1));
        } else {
            int max = 0;
            for (int i = mark; i < notes.size(); i++) max = Math.max(max, notes.get(i).rank);
            if (exp != null && exp.kind() == Kind.ENUM && max < 700) {
                truncate(mark);
                List<String> vals = m.enums.get(exp.cls());
                Fail n = note(Cat.UNKNOWN_WORD, 72, "'" + join(t) + "' is not one of the state words here", "state words: " + vals + closeHint(key(t), vals), null);
                List<String> c = Model.closest(key(t), vals, 1);
                if (!c.isEmpty()) n.fix(join(t), c.get(0));
            } else if (notes.size() == mark) explainUnknown(t);
        }
        return ok;
    }

    /** a date: a date-typed path, or a thing with exactly one date property. */
    Expr dateOf(Expr e, List<String> t) {
        if (e.type().kind() == Kind.DATE) return e;
        if (e.type().kind() == Kind.ENTITY) {
            List<Prop> dates = m.dateProps(e.type().cls());
            if (dates.size() == 1) return expr(e.canon() + "." + dates.get(0).canon(), dates.get(0).type(), e);
            note(Cat.TYPE_MISMATCH, 88, "'" + join(t) + "' is a " + m.word(e.type().cls()) + " with " + dates.size() + " date properties; say which date is meant",
                    "date properties of " + e.type().cls() + ": " + dates.stream().map(Prop::phrase).toList(), null);
            return null;
        }
        note(Cat.TYPE_MISMATCH, 88, "type mismatch: expected a date but '" + join(t) + "' is " + kindName(e.type()), null, null);
        return null;
    }

    void explainUnknown(List<String> t) {
        Set<String> vocab = m.vocabulary();
        List<String> unknown = new ArrayList<>();
        for (String w : t) {
            if (FUNCTION.contains(w) || vocab.contains(w) || w.startsWith("#") || w.startsWith("\"") || w.matches("[$\\d].*")) continue;
            unknown.add(w);
        }
        String phrase = unknown.isEmpty() ? key(t) : key(unknown);
        List<String> close = Model.closest(phrase, m.lexicon(), 3);
        String reason = unknown.isEmpty() ? "'" + join(t) + "' cannot be resolved to a thing, property or value here"
                : "unknown word" + (unknown.size() > 1 ? "s " : " ") + unknown.stream().map(w -> "'" + w + "'").toList() + " in '" + join(t) + "'";
        Fail f = note(Cat.UNKNOWN_WORD, unknown.isEmpty() ? 45 : 55, reason, "types: " + m.typeWords.keySet() + (close.isEmpty() ? "" : "; closest lexicon entries: " + close),
                "use only words from the data model");
        if (unknown.size() == 1 && !close.isEmpty()) f.fix(unknown.get(0), close.get(0));
    }
}
