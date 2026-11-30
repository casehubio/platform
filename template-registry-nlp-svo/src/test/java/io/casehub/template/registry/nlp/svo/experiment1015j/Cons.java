package io.casehub.template.registry.nlp.svo.experiment1015j;

import io.casehub.template.registry.nlp.svo.experiment1015j.B.M;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.Atom;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.Item;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.K;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.Tgt;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * THROWAWAY (#1015 round 11): stage CONS, the conservation check of exp3/round11/safety-rules.md section 1.
 * <p>
 * An independent verifier run AFTER a reading has been produced by any layer. Inputs: the statement text, the lexicon (model +
 * aliases, Lx) and the final tree (the normalised tree string). It never sees the rewrite trail. It classifies every word of the
 * text, reads what the tree contains (TreeFacts) and compares the two:
 * <ol>
 * <li>an UNKNOWN word fails;</li>
 * <li>every MODEL item of the text is in the tree (a type, a relation or its inverse, a property, a value, an event);</li>
 * <li>every LITERAL of the text is a literal of the tree, as many times (counts: n and n±1 where a strict bound on a count became
 * a non-strict one; a count of 0 is {@code none}); the text's names and the tree's names are the same set;</li>
 * <li>the CRITICAL items of the text and the logical items of the tree match one to one: negations, comparisons, time phrases,
 * aggregates, selections, changes ({@code not over} = {@code at most}; a comparison of two paths may be written with its
 * converse);</li>
 * <li>nothing of the tree is unaccounted for: every type, property, value, literal and logical item of the tree comes from
 * the text, except a member the model leaves no choice about (the single relation between two types; the property of a value
 * word when the value belongs to one property of that type; the naming property of a name; the only date of a thing in a time
 * comparison); every declared thing of the tree is a distinct mention in the text.</li>
 * </ol>
 * A phrase with several meanings passes if one combination of its meanings passes.
 */
final class Cons {

    record Res(boolean ok, String detail) {
        static final Res OK = new Res(true, "pass");
    }

    static String normMoney(String s) {
        String d = s.replace("$", "").replace(",", "");
        if (d.endsWith(".00")) d = d.substring(0, d.length() - 3);
        return "$" + d;
    }

    static String normNum(String s) {
        String d = s.replace(",", "");
        if (d.endsWith(".0")) d = d.substring(0, d.length() - 2);
        return d;
    }

    static String normDur(String num, String unit) {
        String u = unit.toLowerCase();
        if (u.endsWith("s")) u = u.substring(0, u.length() - 1);
        return normNum(num) + " " + u;
    }

    static final int MAX_COMBOS = 256;

    static Res check(M m, Lx lx, String text, String norm) {
        List<Item> items = lx.classify(text);
        List<String> unk = Lx.unknown(items);
        if (!unk.isEmpty()) return new Res(false, "unknown: " + String.join(", ", unk));
        TreeFacts tf = TreeFacts.of(m, norm);
        if (!tf.problems.isEmpty()) return new Res(false, "tree: " + String.join("; ", tf.problems));
        List<List<Atom>> combos = new ArrayList<>();
        combos.add(new ArrayList<>());
        for (Item it : items) {
            List<List<Atom>> next = new ArrayList<>();
            for (List<Atom> c : combos) for (Atom a : it.alts()) { List<Atom> n = new ArrayList<>(c); n.add(a); next.add(n); }
            combos = next;
            if (combos.size() > MAX_COMBOS) return new Res(false, "meaning cap");
        }
        Res best = null;
        int bestN = Integer.MAX_VALUE;
        for (List<Atom> combo : combos) {
            List<String> probs = new Cons(m, lx, items, combo, tf).run();
            if (probs.isEmpty()) return Res.OK;
            if (probs.size() < bestN) { bestN = probs.size(); best = new Res(false, String.join("; ", probs)); }
        }
        return best;
    }

    // ------------------------------------------------------------------ one meaning combination

    final M m;
    final Lx lx;
    final List<Item> items;
    final List<Atom> combo;
    final TreeFacts tf;
    final List<String> missing = new ArrayList<>(), surplus = new ArrayList<>();

    private Cons(M m, Lx lx, List<Item> items, List<Atom> combo, TreeFacts tf) { this.m = m; this.lx = lx; this.items = items; this.combo = combo; this.tf = tf; }

    /** a non-glue item with the glue words before it. */
    record W(Atom a, String surface, List<String> pre) {}

    List<String> run() {
        List<W> ws = new ArrayList<>();
        List<String> pre = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            Atom a = combo.get(i);
            if (a.k() == K.GLUE) { pre.add(items.get(i).surface().toLowerCase()); continue; }
            ws.add(new W(a, items.get(i).surface(), pre));
            pre = new ArrayList<>();
        }
        List<String> hard = new ArrayList<>();
        Set<String> soft = new LinkedHashSet<>();
        textTokens(ws, hard, soft);
        boolean dateCmp = false;
        for (String t : hard) if (List.of("BEFORE", "AFTER", "ONBEFORE", "ONAFTER", "AGO", "AWAY", "LAST", "NEXT", "WITHIN", "LATEST", "EARLIEST").contains(t)) dateCmp = true;
        if (soft.contains("HAD")) dateCmp = true;
        // ---- literals and names
        List<String> tl = new ArrayList<>();
        Set<String> tnames = new LinkedHashSet<>(), tquoted = new LinkedHashSet<>();
        for (W w : ws) {
            if (w.a().k() != K.LIT) continue;
            String lk = w.a().lk(), lv = w.a().lv();
            switch (lk) {
                case "money" -> tl.add(normMoney(lv));
                case "num" -> tl.add(normNum(lv));
                case "pct" -> tl.add(lv);
                case "dur" -> { String[] p = lv.split(" "); tl.add(normDur(p[0], p[1])); }
                case "text" -> { tl.add(lv); tquoted.add(lv.replace("\"", "")); }
                case "name" -> tnames.add(lv);
                default -> { }
            }
        }
        List<String> rl = new ArrayList<>(tf.lits), rc = new ArrayList<>(tf.countLits);
        for (String v : new ArrayList<>(tl)) if (rl.remove(v)) { tl.remove(v); rc.remove(v); }
        // counts are integers: `more than 5 orders` = `at least 6 orders`
        for (String v : new ArrayList<>(tl)) {
            if (!v.matches("\\d+")) continue;
            long n = Long.parseLong(v);
            for (String c : new ArrayList<>(rc)) if (c.matches("\\d+") && Math.abs(Long.parseLong(c) - n) == 1) { rc.remove(c); rl.remove(c); tl.remove(v); break; }
        }
        // a quoted text may be the name it states (`company "Globex"`)
        Set<String> treeNames = new LinkedHashSet<>(tf.names);
        for (String q : tquoted) if (treeNames.contains(q)) { treeNames.remove(q); tl.remove("\"" + q + "\""); }
        for (String n : tnames) if (!treeNames.remove(n)) missing.add("name " + n);
        for (String n : treeNames) surplus.add("name " + n);
        // ---- logical items
        List<String> tt = new ArrayList<>(tf.toks);
        List<String> left = new ArrayList<>(hard);
        for (String h : new ArrayList<>(left)) if (tt.remove(h)) left.remove(h);
        for (String h : new ArrayList<>(left)) for (String t : new ArrayList<>(tt)) if (compat(h, t)) { tt.remove(t); left.remove(h); break; }
        // counts are integers: `the number of X is 0` = `none` (a text 0 accounts for a tree negation of a count);
        // `count < 1` = `none`; `count >= 1` = `is not 0` = `is more than 0` = `at least 1` = existence, which needs no literal
        // in the text (`has had an X in the last 30 days`)
        int exists = tf.exists1;
        while (tl.contains("0")) {
            tl.remove("0");
            if (tt.remove("NEG")) continue;
            if (exists > 0) { exists--; if (!left.remove("NE")) left.remove("GT"); continue; }
            missing.add("literal 0");
        }
        if (left.contains("LT") && tl.contains("1") && tt.contains("NEG")) { left.remove("LT"); tl.remove("1"); tt.remove("NEG"); }
        while (exists > 0 && left.contains("GE") && tl.contains("1")) { left.remove("GE"); tl.remove("1"); exists--; }
        for (String v : tl) missing.add("literal " + v);
        for (String v : rl) surplus.add("literal " + v);
        for (String h : left) missing.add(name(h));
        for (String t : tt) surplus.add(name(t));
        if (soft.contains("COUNT") && !tf.soft.contains("COUNT")) missing.add("`number of` (no count in the tree)");
        if (soft.contains("HAD") && !tf.toks.contains("LAST")) missing.add("`has had` (no window in the tree)");
        if (soft.contains("JUST") && !(tf.toks.contains("BECOMES") || tf.toks.contains("RISE") || tf.toks.contains("DROP"))) missing.add("`just` (no change in the tree)");
        if (soft.contains("EQ") && !(tf.soft.contains("EQ") || tf.soft.contains("EQPATH"))) missing.add("equality (no eq in the tree)");
        if (soft.contains("EQPATH") && !tf.soft.contains("EQPATH")) missing.add("`same` (no equality of two values in the tree)");
        if (soft.contains("DISTINCT") && new LinkedHashSet<>(tf.varType.values()).size() == tf.varType.size()) missing.add("`another` / `other` (no second thing of a type in the tree)");
        // ---- model items present
        for (W w : ws) {
            Atom a = w.a();
            switch (a.k()) {
                case NOUN -> { if (!anyNoun(a)) missing.add(w.surface() + " (" + tgts(a) + ")"); }
                case PROP, CMPPROP -> { if (!anyProp(a)) missing.add(w.surface() + " (" + tgts(a) + ")"); }
                case VALUE -> { if (!anyValue(a)) missing.add(w.surface() + " (" + tgts(a) + ")"); }
                case EVENT -> { if (!tf.events.contains(a.t().get(0).type())) missing.add("event " + w.surface()); }
                case OCCURS -> { if (tf.events.isEmpty()) missing.add("occurs (no event in the tree)"); }
                default -> { }
            }
        }
        // ---- nothing of the tree unaccounted for
        for (String[] v : tf.values) if (!valueNamed(ws, v)) surplus.add("value " + v[0] + "." + v[1] + "=" + v[2]);
        Set<String> seenP = new LinkedHashSet<>();
        for (String[] p : tf.props) {
            String key = p[0] + "." + p[1];
            if (!seenP.add(key)) continue;
            if (!propNamed(ws, p[0], p[1], dateCmp, tnames)) surplus.add("property " + key);
        }
        for (String ty : tf.types) if (!typeMentioned(ws, ty, tnames)) surplus.add("type " + ty);
        thingCount(ws, tnames);
        List<String> out = new ArrayList<>();
        if (!missing.isEmpty()) out.add("missing: " + String.join(", ", missing));
        if (!surplus.isEmpty()) out.add("surplus: " + String.join(", ", surplus));
        return out;
    }

    private static String name(String tok) { return "`" + tok + "`"; }

    private static String tgts(Atom a) {
        List<String> s = new ArrayList<>();
        for (Tgt t : a.t()) s.add(t.type() + (t.phrase() == null ? "" : "." + t.phrase()) + (t.value() == null ? "" : "=" + t.value()));
        return String.join("|", s);
    }

    /** text logical item against tree logical item: equal, or the tree wrote a comparison of two paths as its converse, or a strict bound on a count as a non-strict one. */
    static boolean compat(String text, String tree) {
        return switch (tree) {
            case "C_S" -> text.equals("GT") || text.equals("LT");
            case "C_W" -> text.equals("GE") || text.equals("LE");
            case "T_S" -> text.equals("BEFORE") || text.equals("AFTER");
            case "T_W" -> text.equals("ONBEFORE") || text.equals("ONAFTER");
            case "CUP" -> text.equals("GT") || text.equals("GE");
            case "CDOWN" -> text.equals("LT") || text.equals("LE");
            default -> false;
        };
    }

    static final Map<String, String> COMPLEMENT = Map.of("GT", "LE", "LT", "GE", "GE", "LT", "LE", "GT", "EQ", "NE", "NE", "EQ", "BEFORE", "ONAFTER", "AFTER", "ONBEFORE", "ONBEFORE", "AFTER", "ONAFTER", "BEFORE");

    /**
     * The text's logical items. Pairings computed from the text alone: `not` + comparison = the complement (`not over` = at most);
     * `not` before a state word, a value, a property's value or `the same` = a negated equality (NE); `no`, `without`, `none`, and
     * `not` before a thing after has / have = a negated thing (NEG); a value alias of kind notvalue = NE; `becomes greater than` =
     * rises above.
     */
    private void textTokens(List<W> ws, List<String> hard, Set<String> soft) {
        Set<Integer> used = new LinkedHashSet<>();
        for (int j = 0; j < ws.size(); j++) {
            if (used.contains(j)) continue;
            W w = ws.get(j);
            Atom a = w.a();
            String op = a.op();
            switch (a.k()) {
                case NEG -> {
                    if (op.equals("no") || op.equals("without") || op.equals("none")) {
                        hard.add("NEG");
                        if (j + 1 < ws.size() && ws.get(j + 1).a().k() == K.QW && "any".equals(ws.get(j + 1).a().op())) used.add(j + 1);   // `without any`
                        continue;
                    }
                    if (op.equals("never")) { hard.add("NEVER"); continue; }
                    int q = j + 1;
                    boolean poss = w.pre().contains("has") || w.pre().contains("have");
                    // `does not own any pets`: a relation word in verb position after the negation is possession
                    if (q < ws.size() && ws.get(q).a().k() == K.NOUN && Asm.relOnly(ws.get(q).a()) && !ws.get(q).pre().contains("a") && !ws.get(q).pre().contains("the")) { poss = true; q++; }
                    if (q < ws.size() && ws.get(q).a().k() == K.QW && "any".equals(ws.get(q).a().op())) { poss |= ws.get(q).pre().contains("has") || ws.get(q).pre().contains("have"); used.add(q); q++; }
                    if (q >= ws.size()) { hard.add("NOT?"); continue; }
                    W nx = ws.get(q);
                    poss |= nx.pre().contains("has") || nx.pre().contains("have");
                    switch (nx.a().k()) {
                        case CMP -> { String c = COMPLEMENT.get(nx.a().op()); used.add(q); if (c == null) hard.add("NOT?"); else if (!c.equals("EQ")) hard.add(c); else soft.add("EQ"); }
                        case BETWEEN -> hard.add("NOTBETWEEN");
                        case PROP -> {
                            if (q + 1 < ws.size() && ws.get(q + 1).a().k() == K.CMP && !ws.get(q + 1).a().postfix()) {
                                String c = COMPLEMENT.get(ws.get(q + 1).a().op());
                                used.add(q + 1);
                                if (c == null) hard.add("NOT?"); else if (!c.equals("EQ")) hard.add(c); else soft.add("EQ");
                            } else hard.add("NE");
                        }
                        case SAMEP -> { used.add(q); if ("SAME".equals(nx.a().op())) hard.add("NE"); }
                        case VALUE -> {
                            boolean nounAfter = false;
                            for (int r = q; r < ws.size() && ws.get(r).a().k() == K.VALUE; r++) if (r + 1 < ws.size() && ws.get(r + 1).a().k() == K.NOUN) nounAfter = true;
                            if (poss && (nounAfter || nx.pre().contains("a") || nx.pre().contains("an") || nx.pre().contains("any"))) hard.add("NEG");
                            else if (negValue(nx.a())) used.add(q);   // `not unpaid`: two negations cancel
                            else hard.add("NE");
                        }
                        case NOUN -> hard.add(poss ? "NEG" : "NE");
                        case LIT -> hard.add("NE");
                        case CHG -> hard.add("NOTCHANGE");
                        case TIME -> hard.add("NOTTIME");
                        default -> hard.add("NOT?");
                    }
                }
                case QW -> {
                    // `one of X's Ys`; `any` after a negation (`doesn't own any pets`); `both` beside a coordination (`X and Y are both
                    // active` = `X and Y are active`); `another` / `other` need two things of one type in the tree
                    if ("oneof".equals(op)) soft.add("ONEOF");
                    else if ("any".equals(op) && negBefore(ws, j)) { }
                    else if ("both".equals(op)) soft.add("BOTH");
                    else if ("another".equals(op) || "other".equals(op)) soft.add("DISTINCT");
                    else hard.add("QW:" + op);
                }
                case CONN -> {
                    if (op.equals("and") || op.equals("allof")) continue;
                    hard.add(op.equals("or") ? "ANYOF" : "CONN:" + op);
                }
                case CMP -> {
                    if (op.equals("EQ")) { soft.add("EQ"); continue; }
                    hard.add(op);
                }
                case CMPPROP -> hard.add(op);
                case TIME -> hard.add(switch (op) { case "AGO" -> "AGO"; case "AWAY" -> "AWAY"; case "LAST" -> "LAST"; case "NEXT" -> "NEXT"; case "WITHIN" -> "WITHIN"; default -> "TIME:" + op; });
                case BETWEEN -> hard.add("BETWEEN");
                case SAMEP -> { if ("SAME".equals(op)) soft.add("EQPATH"); else hard.add("NE"); }
                case AGG -> { if (op.equals("COUNT")) soft.add("COUNT"); else hard.add(op); }
                case SEL -> hard.add(op);
                case CHG -> {
                    if (op.equals("TO") && j + 1 < ws.size() && ws.get(j + 1).a().k() == K.CMP && List.of("GT", "LT").contains(ws.get(j + 1).a().op())) {
                        hard.add(ws.get(j + 1).a().op().equals("GT") ? "RISE" : "DROP");
                        used.add(j + 1);
                    } else hard.add(op.equals("TO") ? "BECOMES" : op.equals("UP") ? "RISE" : "DROP");
                }
                case JUST -> soft.add("JUST");
                case HASHAD -> soft.add("HAD");
                case QUESTION -> hard.add("QUESTION");
                case VALUE -> { if (negValue(a)) hard.add("NE"); }
                default -> { }
            }
        }
    }

    private static boolean negBefore(List<W> ws, int j) {
        for (int q = 0; q < j; q++) if (ws.get(q).a().k() == K.NEG) return true;
        return false;
    }

    private static boolean negValue(Atom a) { for (Tgt t : a.t()) if (t.neg()) return true; return false; }

    // ---- presence of model items

    private Set<String> inversePartners(String relKey) {
        Set<String> out = new LinkedHashSet<>();
        out.add(relKey);
        String[] r = lx.rel.get(relKey);
        if (r == null) return out;
        List<String> ab = new ArrayList<>(), ba = new ArrayList<>();
        for (var e : lx.rel.entrySet()) {
            String[] v = e.getValue();
            if (v[0].equals(r[0]) && v[1].equals(r[1])) ab.add(e.getKey());
            else if (v[0].equals(r[1]) && v[1].equals(r[0])) ba.add(e.getKey());
        }
        if (!r[0].equals(r[1]) && ab.size() == 1 && ba.size() == 1) out.add(ba.get(0));
        return out;
    }

    /** the number of distinct relations of the model between two types (an inverse pair counts once). */
    int relationCount(String a, String b) {
        List<String> ab = new ArrayList<>(), ba = new ArrayList<>();
        for (var e : lx.rel.entrySet()) {
            String[] v = e.getValue();
            if (v[0].equals(a) && v[1].equals(b)) ab.add(e.getKey());
            else if (v[0].equals(b) && v[1].equals(a)) ba.add(e.getKey());
        }
        if (!a.equals(b) && ab.size() == 1 && ba.size() == 1) return 1;
        return ab.size() + (a.equals(b) ? 0 : ba.size());
    }

    private boolean anyNoun(Atom a) {
        for (Tgt t : a.t()) {
            if (t.phrase() == null) { if (tf.types.contains(t.type())) return true; continue; }
            for (String k : inversePartners(t.phrase())) if (tf.rels.contains(k)) return true;
        }
        return false;
    }

    private boolean hasProp(String owner, String phrase) {
        for (String[] p : tf.props) if (phrase.equals(p[1]) && (p[0] == null || p[0].equals(owner))) return true;
        return false;
    }

    private boolean anyProp(Atom a) {
        for (Tgt t : a.t()) if (hasProp(t.type(), t.phrase())) return true;
        return false;
    }

    private boolean anyValue(Atom a) {
        for (Tgt t : a.t()) for (String[] v : tf.values) if (t.phrase().equals(v[1]) && t.value().equals(v[2]) && (v[0] == null || v[0].equals(t.type()))) return true;
        return false;
    }

    // ---- the tree accounted for

    private boolean valueNamed(List<W> ws, String[] v) {
        for (W w : ws) if (w.a().k() == K.VALUE) for (Tgt t : w.a().t()) if (t.phrase().equals(v[1]) && t.value().equals(v[2]) && (v[0] == null || v[0].equals(t.type()))) return true;
        return false;
    }

    private boolean propNamed(List<W> ws, String owner, String phrase, boolean dateCmp, Set<String> tnames) {
        String[] pk = tf.prop(owner, phrase);
        for (W w : ws) {
            Atom a = w.a();
            if (a.k() == K.PROP || a.k() == K.CMPPROP) for (Tgt t : a.t()) if (t.phrase().equals(phrase) && (owner == null || t.type().equals(owner))) return true;
            // a relation word names its relation; the plain type word (`flight`, also the singular of Airport.flights) does not
            if (a.k() == K.NOUN && !typeWord(w.surface())) for (Tgt t : a.t()) if (t.phrase() != null && owner != null && inversePartners(t.phrase()).contains(owner + "." + phrase)) return true;
            if (a.k() == K.VALUE && owner != null) {
                // the single property a value belongs to (on that type)
                Set<String> ps = new LinkedHashSet<>();
                for (Tgt t : a.t()) if (t.type().equals(owner)) ps.add(t.phrase());
                if (ps.size() == 1 && ps.contains(phrase)) return true;
            }
        }
        if (owner == null) return false;
        if (phrase.equals(m.naming.get(owner)) && !tf.names.isEmpty()) return true;
        if (pk == null) return false;
        // the single property a value belongs to: an amount of money said of a thing with exactly one money property (`an invoice over $500`)
        if (pk[0].equals("MONEY")) {
            boolean money = false;
            for (W w : ws) if (w.a().k() == K.LIT && "money".equals(w.a().lk())) money = true;
            int n = 0;
            for (String[] p : m.props.get(owner).values()) if (p[0].equals("MONEY")) n++;
            if (money && n == 1) return true;
        }
        // the only date of a thing, in a time comparison / window / selection (schema: a thing with one date stands for it)
        if (pk[0].equals("DATE") && dateCmp) {
            int dates = 0;
            for (String[] p : m.props.get(owner).values()) if (p[0].equals("DATE")) dates++;
            if (dates == 1) return true;
        }
        // the single relation between two types
        if ((pk[0].equals("ENTITY") || pk[0].equals("LIST")) && pk[1] != null && relationCount(owner, pk[1]) == 1) return true;
        return false;
    }

    private boolean typeWord(String surface) {
        String s = surface.toLowerCase();
        return m.typeWords.containsKey(s) || m.typePlurals.containsKey(s);
    }

    private String valueNounType(Atom a) {
        Set<String> ts = new LinkedHashSet<>();
        for (Tgt t : a.t()) if (!t.neg() && !"yes".equals(t.value())) ts.add(t.type());
        return ts.size() == 1 ? ts.iterator().next() : null;
    }

    /** the types a text item can introduce a thing of. */
    private List<String> mentionTypes(W w, Set<String> tnames) {
        Atom a = w.a();
        List<String> out = new ArrayList<>();
        switch (a.k()) {
            case NOUN -> { for (Tgt t : a.t()) if (!out.contains(t.type())) out.add(t.type()); }
            case VALUE -> { String t = valueNounType(a); if (t != null) out.add(t); }
            case EVENT -> out.add(a.t().get(0).type());
            case OCCURS -> out.addAll(tf.events);
            case LIT -> { if ("name".equals(a.lk()) || "text".equals(a.lk())) out.addAll(m.naming.keySet()); }
            default -> { }
        }
        return out;
    }

    private boolean typeMentioned(List<W> ws, String ty, Set<String> tnames) {
        for (W w : ws) if (mentionTypes(w, tnames).contains(ty)) return true;
        return false;
    }

    /** every declared thing of the tree is a distinct mention of the text (a name counts once however often it is repeated). */
    private void thingCount(List<W> ws, Set<String> tnames) {
        List<List<String>> mentions = new ArrayList<>(), negMentions = new ArrayList<>();
        Set<String> namesSeen = new LinkedHashSet<>();
        boolean negated = false;
        for (int wi = 0; wi < ws.size(); wi++) {
            W w = ws.get(wi);
            // a thing named inside a negation (`no overdue invoice`, `without payments`, `does not have any pets`) is not a thing of
            // the reading: it cannot account for a thing the tree introduces outside the negation
            Atom a = w.a();
            if (a.k() == K.NEG && List.of("no", "without", "none").contains(a.op())) { negated = true; continue; }
            if (a.k() == K.NEG && (w.pre().contains("does") || w.pre().contains("do") || w.pre().contains("has") || w.pre().contains("have"))) { negated = true; continue; }
            if (negated) {
                boolean nounNext = wi + 1 < ws.size() && (ws.get(wi + 1).a().k() == K.NOUN || ws.get(wi + 1).a().k() == K.VALUE);
                boolean thing = (a.k() == K.NOUN && !(Asm.relOnly(a) && !typeWord(w.surface()) && w.pre().isEmpty())) || (a.k() == K.VALUE && valueNounType(a) != null && !nounNext);
                // `none of the customer's invoices`: the possessor is not negated, the possessed things are
                if (thing && wi + 1 < ws.size() && ws.get(wi + 1).pre().contains("'s")) { List<String> t = mentionTypes(w, tnames); if (!t.isEmpty()) mentions.add(t); continue; }
                if (thing) { negated = false; negMentions.add(mentionTypes(w, tnames)); continue; }   // the negated thing itself
                if (a.k() == K.VALUE || a.k() == K.QW || a.k() == K.NOUN) continue;                  // `overdue`, `any`, `own` before it
                negated = false;
            }
            if (w.a().k() == K.LIT && ("name".equals(w.a().lk()) || "text".equals(w.a().lk())) && !namesSeen.add(w.surface())) continue;
            List<String> t = mentionTypes(w, tnames);
            if (!t.isEmpty()) mentions.add(t);
        }
        // things declared outside a negation: each a distinct positive mention; inside a negation: each a distinct mention of any kind
        List<String> top = new ArrayList<>(), inner = new ArrayList<>();
        for (var e : tf.varType.entrySet()) (tf.topVars.contains(e.getKey()) ? top : inner).add(e.getValue());
        List<List<String>> all = new ArrayList<>(mentions);
        all.addAll(negMentions);
        for (List<String> things : List.of(top, inner)) {
            List<List<String>> ms = things == top ? mentions : all;
            int[] match = new int[ms.size()];
            java.util.Arrays.fill(match, -1);
            int matched = 0;
            for (int i = 0; i < things.size(); i++) if (augment(i, things, ms, match, new boolean[ms.size()])) matched++;
            if (matched < things.size()) {
                Map<String, Integer> c = new LinkedHashMap<>();
                for (String t : things) c.merge(t, 1, Integer::sum);
                surplus.add((things == top ? "things " : "things inside a negation ") + c + " for " + ms.size() + " mentions");
            }
        }
    }

    private static boolean augment(int thing, List<String> things, List<List<String>> mentions, int[] match, boolean[] seen) {
        for (int j = 0; j < mentions.size(); j++) {
            if (seen[j] || !mentions.get(j).contains(things.get(thing))) continue;
            seen[j] = true;
            if (match[j] < 0 || augment(match[j], things, mentions, match, seen)) { match[j] = thing; return true; }
        }
        return false;
    }
}
