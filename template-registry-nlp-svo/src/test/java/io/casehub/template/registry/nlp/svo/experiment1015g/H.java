package io.casehub.template.registry.nlp.svo.experiment1015g;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 8): the run-time stack and the admission checks.
 * <pre>
 * base(item)  = L0 (round 4 checker) -> if no reading: L1 (round 5 + round 6 layers)      [both with mechanical context, see below]
 * L2(item)    = every complete match of every variation, on the whole item and on each of its segments, rendered as the
 *               target shape's canonical line and judged by base()
 * accept      iff the union of distinct tree fingerprints over base and L2 has exactly one member and nothing was ambiguous
 * </pre>
 * Context: a single item may refer to "the customer" without an introduction (as a line of a longer rule would). When the
 * checker's only complaint is an unresolved 'the &lt;type&gt;' (or '&lt;type&gt; &lt;letter&gt;'), the line "there is a &lt;type&gt;" is put in
 * front and the item is checked again (at most 4 times). The fingerprint treats that introduction like an in-line one.
 */
final class H {

    /** " | " inside an item separates canonical flat lines of one conjunction (the intent key's notation): each is its own outline line. */
    static List<String> lines(String item) {
        List<String> out = new ArrayList<>();
        for (String l : item.split("\\s+\\|\\s+")) if (!l.isBlank()) out.add(l.strip());
        return out;
    }

    static String rule(List<String> pre, String item) {
        StringBuilder sb = new StringBuilder("Rule: item\nWhen all of the following hold:\n");
        for (String p : pre) sb.append("- ").append(p).append('\n');
        for (String l : lines(item)) sb.append("- ").append(l).append('\n');
        return sb.append("then:\n- probe\n").toString();
    }

    // ------------------------------------------------------------------ base: L0 then L1

    record Ev(String status, String layer, String fp, String norm, String canon, String diag, int readings) {
        boolean accepted() { return status.equals("ACCEPT"); }
        boolean ambiguous() { return status.equals("AMBIG"); }
    }

    private static final Map<String, Ev> CACHE = new HashMap<>();
    static int baseCalls, baseMisses;

    private static final Pattern UNRESOLVED = Pattern.compile("unresolved reference '(?:the )?([a-z][a-z ]*?)( [A-Z])?'");

    private static String intro(G.M m, String reason, List<String> pre) {
        if (reason == null) return null;
        Matcher mm = UNRESOLVED.matcher(reason);
        if (!mm.find()) return null;
        String w = mm.group(1).trim();
        if (!m.typeWords.containsKey(w)) return null;
        String line = "there is " + (w.matches("^[aeiou].*") ? "an " : "a ") + w + (mm.group(2) == null ? "" : mm.group(2));
        return pre.contains(line) ? null : line;
    }

    static synchronized Ev base(G.M m, String item) {
        baseCalls++;
        String key = m.name + "\n" + item;
        Ev hit = CACHE.get(key);
        if (hit != null) return hit;
        baseMisses++;
        Ev e = compute(m, item);
        CACHE.put(key, e);
        return e;
    }

    /**
     * Error-driven context first. If that finds no reading, a second attempt puts "there is a &lt;type&gt;" in front for every
     * 'the &lt;type&gt;' / '&lt;type&gt; &lt;letter&gt;' the item mentions (the unresolved reference can be hidden behind another error, e.g.
     * when a round 5 rewrite is needed first), then drops every context line the item is accepted without.
     */
    private static Ev compute(G.M m, String item) {
        Ev e = attempt(m, item, new ArrayList<>());
        if (e.accepted() || e.ambiguous()) return e;
        List<String> men = mentions(m, item);
        if (men.isEmpty()) return e;
        Ev e2 = attempt(m, item, new ArrayList<>(men));
        if (!e2.accepted()) return e2.ambiguous() ? e2 : e;
        List<String> keep = new ArrayList<>(men);
        for (String l : men) {
            List<String> less = new ArrayList<>(keep);
            less.remove(l);
            Ev e3 = attempt(m, item, less);
            if (e3.accepted()) { keep = less; e2 = e3; }
        }
        return e2;
    }

    static List<String> mentions(G.M m, String item) {
        List<String> t = G.tokens(item), out = new ArrayList<>();
        for (int k = 0; k < t.size(); k++) {
            boolean the = t.get(k).equals("the");
            int s = the ? k + 1 : k;
            for (int len = 3; len >= 1; len--) {
                if (s + len > t.size()) continue;
                String w = String.join(" ", t.subList(s, s + len));
                if (!m.typeWords.containsKey(w)) continue;
                boolean label = s + len < t.size() && t.get(s + len).startsWith("#");
                boolean introduced = s > 0 && List.of("a", "an", "another").contains(t.get(s - 1));
                String line = null;
                if (label && !introduced) line = "there is " + (w.matches("^[aeiou].*") ? "an " : "a ") + w + " " + t.get(s + len).substring(1);
                else if (the && !label) line = "there is " + (w.matches("^[aeiou].*") ? "an " : "a ") + w;
                if (line != null && !out.contains(line)) out.add(line);
                break;
            }
        }
        return out;
    }

    private static Ev attempt(G.M m, String item, List<String> pre) {
        String d0 = null;
        List<String> ls = lines(item);
        for (int it = 0; it < 5; it++) {
            String text = rule(pre, item);
            G.R4 r = G.check4(m, text);
            int line = 3 + pre.size(), lastLine = line + ls.size() - 1;
            if (r.status().equals("ACCEPTED")) return accept("L0", r.tree(), canon(pre, ls), pre);
            String add = null, amb = null;
            d0 = null;
            for (G.Diag d : r.diags()) {
                if (d.line() < line || d.line() > lastLine) continue;
                if (d.cat().equals("AMBIGUOUS")) amb = d.reason();
                if (d0 == null) d0 = "L0 [" + d.cat() + "] " + d.reason();
                if (add == null) add = intro(m, d.reason(), pre);
            }
            if (amb != null) return new Ev("AMBIG", "L0", null, null, null, "L0 ambiguous: " + amb, 2);
            if (add == null) break;
            pre.add(add);
        }
        for (int it = 0; it < 5; it++) {
            String text = rule(pre, item);
            G.R6 r = G.check6(m, text);
            int line = 3 + pre.size(), lastLine = line + ls.size() - 1;
            if (r.status().equals("ACCEPTED")) {
                List<String> flat = new ArrayList<>();
                List<G.Rw> rws = null;
                for (int k = 0; k < ls.size(); k++) {
                    List<String> f = null;
                    for (G.Item i : r.items()) if (i.line() == line + k && i.kind().equals("ACCEPT")) f = i.canon();
                    if (f == null) {
                        String to = ls.get(k);
                        if (rws == null) rws = G.rewrites5(m, text);
                        for (G.Rw w : rws) if (w.line() == line + k) to = w.to() + "   [round 5: " + w.how() + "]";
                        f = List.of(to);
                    }
                    flat.addAll(f);
                }
                return accept("L1", r.tree(), canon(pre, flat), pre);
            }
            for (G.Item i : r.items()) if (i.line() >= line && i.line() <= lastLine && i.kind().equals("REJECT") && i.distinct() > 1)
                return new Ev("AMBIG", "L1", null, null, null, "L1 ambiguous: " + String.join(" || ", i.readings()), i.distinct());
            if (r.diags().contains("[AMBIGUOUS]")) return new Ev("AMBIG", "L1", null, null, null, "L1 ambiguous: " + firstReason(r.diags()), 2);
            String add = intro(m, r.diags(), pre);
            if (add == null) {
                String d1 = firstReason(r.diags());
                return new Ev("NONE", "-", null, null, null, (d1 == null ? d0 : "L1 " + d1) + (pre.isEmpty() ? "" : " (context: " + String.join("; ", pre) + ")"), 0);
            }
            pre.add(add);
        }
        return new Ev("NONE", "-", null, null, null, d0, 0);
    }

    private static String firstReason(String diags) {
        for (String l : diags.split("\n")) { String t = l.trim(); if (t.startsWith("reason")) return t.replaceFirst("^reason ", ""); }
        for (String l : diags.split("\n")) if (!l.isBlank()) return l.trim();
        return null;
    }

    private static String canon(List<String> pre, List<String> lines) {
        List<String> all = new ArrayList<>();
        for (String p : pre) all.add(p + "   [context]");
        all.addAll(lines);
        return String.join(" | ", all);
    }

    private static Ev accept(String layer, String tree, String canon, List<String> pre) {
        Fp.Out f = Fp.of(tree);
        if (f == null) return new Ev("NONE", "-", null, null, null, layer + " accepted but produced no condition tree", 0);
        return new Ev("ACCEPT", layer, f.fp(), f.norm(), canon, pre.isEmpty() ? "" : "context: " + String.join("; ", pre), 1);
    }

    // ------------------------------------------------------------------ L2 candidates

    record Cand(String text, Set<String> ids) {}

    private static final Map<String, List<V.Match>> MATCHES = new HashMap<>();

    static synchronized List<V.Match> matches(V.Var v, G.M m, String text) {
        String key = m.name + "\n" + v.raw + "\n" + text;
        List<V.Match> hit = MATCHES.get(key);
        if (hit != null) return hit;
        List<V.Match> r = V.match(v, m, V.norm(text));
        MATCHES.put(key, r);
        return r;
    }

    private static final Pattern SEP = Pattern.compile("\\s+\\|\\s+|\\s*[.;,]\\s+|\\s+and\\s+");
    static final int MAX_COMBOS = 64;

    static List<Cand> l2(G.M m, String item, List<V.Var> vars) {
        Map<String, Set<String>> out = new LinkedHashMap<>();
        if (vars.isEmpty()) return List.of();
        if (lines(item).size() == 1) for (V.Var v : vars) for (V.Match mt : matches(v, m, item)) out.computeIfAbsent(mt.rendered(), k -> new LinkedHashSet<>()).add(v.id);
        // segments: sentence, ',' ';' and 'and' boundaries; each segment is either kept or replaced by a variation's canonical line
        String body = item.strip();
        while (body.endsWith(".")) body = body.substring(0, body.length() - 1).stripTrailing();
        List<String> segs = new ArrayList<>(), seps = new ArrayList<>();
        Matcher mm = SEP.matcher(body);
        int last = 0;
        while (mm.find()) { segs.add(body.substring(last, mm.start())); seps.add(mm.group()); last = mm.end(); }
        segs.add(body.substring(last));
        if (segs.size() > 1) {
            List<List<String[]>> opts = new ArrayList<>();
            boolean any = false;
            for (String s : segs) {
                List<String[]> o = new ArrayList<>();
                o.add(new String[] {s, null});
                for (V.Var v : vars) for (V.Match mt : matches(v, m, s)) o.add(new String[] {mt.rendered(), v.id});
                if (o.size() > 1) any = true;
                opts.add(o);
            }
            if (any) {
                List<Object[]> cur = new ArrayList<>();
                cur.add(new Object[] {"", new LinkedHashSet<String>()});
                for (int i = 0; i < segs.size(); i++) {
                    List<Object[]> next = new ArrayList<>();
                    for (Object[] c : cur) for (String[] o : opts.get(i)) {
                        if (next.size() >= MAX_COMBOS) break;
                        @SuppressWarnings("unchecked") Set<String> ids = new LinkedHashSet<>((Set<String>) c[1]);
                        if (o[1] != null) ids.add(o[1]);
                        next.add(new Object[] {c[0] + (i == 0 ? "" : seps.get(i - 1)) + o[0], ids});
                    }
                    cur = next;
                }
                for (Object[] c : cur) {
                    @SuppressWarnings("unchecked") Set<String> ids = (Set<String>) c[1];
                    if (ids.isEmpty()) continue;
                    out.computeIfAbsent((String) c[0], k -> new LinkedHashSet<>()).addAll(ids);
                }
            }
        }
        List<Cand> cs = new ArrayList<>();
        for (var e : out.entrySet()) cs.add(new Cand(e.getKey(), e.getValue()));
        return cs;
    }

    // ------------------------------------------------------------------ one sentence

    record Res(String outcome, String layer, String vids, String canon, String fp, String norm, int readings, String diag, long ms) {
        boolean accepted() { return outcome.equals("ACCEPT"); }
    }

    private record Rd(String layer, Set<String> ids, String canon, String norm) {}

    static Res run(G.M m, String item, List<V.Var> vars) {
        long t0 = System.nanoTime();
        Ev b = base(m, item);
        if (b.ambiguous()) return new Res("REJECT", "-", "-", "-", "-", "-", Math.max(2, b.readings()), "ambiguous: " + b.diag(), ms(t0));
        Map<String, Rd> rd = new LinkedHashMap<>();
        if (b.accepted()) rd.put(b.fp(), new Rd(b.layer(), new LinkedHashSet<>(), b.canon(), b.norm()));
        List<String> amb = new ArrayList<>();
        Set<String> alsoSame = new TreeSet<>();
        for (Cand c : l2(m, item, vars)) {
            Ev e = base(m, c.text());
            if (e.ambiguous()) { amb.add(c.ids() + " -> `" + c.text() + "`: " + e.diag()); continue; }
            if (!e.accepted()) continue;
            Rd prev = rd.get(e.fp());
            if (prev == null) rd.put(e.fp(), new Rd("L2", new TreeSet<>(c.ids()), e.canon(), e.norm()));
            else if (prev.layer().equals("L2")) prev.ids().addAll(c.ids());
            else alsoSame.addAll(c.ids());
        }
        long ms = ms(t0);
        if (!amb.isEmpty() || rd.size() > 1) {
            List<String> rs = new ArrayList<>();
            for (var e : rd.entrySet()) rs.add(e.getValue().layer() + (e.getValue().ids().isEmpty() ? "" : e.getValue().ids().toString()) + " " + e.getKey() + " `" + e.getValue().canon() + "`");
            rs.addAll(amb);
            Set<String> ids = new TreeSet<>();
            for (Rd r : rd.values()) ids.addAll(r.ids());
            return new Res("REJECT", "-", ids.isEmpty() ? "-" : String.join(",", ids), "-", "-", "-", Math.max(2, rd.size() + amb.size()), "ambiguous: " + String.join(" || ", rs), ms);
        }
        if (rd.size() == 1) {
            var e = rd.entrySet().iterator().next();
            Rd r = e.getValue();
            String diag = (b.accepted() ? b.diag() : "base: " + b.diag());
            if (!alsoSame.isEmpty()) diag = (diag.isEmpty() ? "" : diag + "; ") + "also matched (same tree) by " + alsoSame;
            return new Res("ACCEPT", r.layer(), r.ids().isEmpty() ? "-" : String.join(",", r.ids()), r.canon(), e.getKey(), r.norm(), 1, diag, ms);
        }
        return new Res("REJECT", "-", "-", "-", "-", "-", 0, b.diag() == null ? "no reading" : b.diag(), ms);
    }

    private static long ms(long t0) { return (System.nanoTime() - t0) / 1_000_000; }

    // ------------------------------------------------------------------ admission

    record Reg(String id, String model, String text, String expected) {}

    record Verdict(String id, String verdict, String check, String detail) {}

    /** variations usable at run time for a model: well-formed (a) and, if strict, critical-class clean (b). */
    static List<V.Var> active(List<V.Var> all, G.M m, boolean strict, List<String> warnings) {
        List<V.Var> out = new ArrayList<>();
        for (V.Var v : all) {
            if (!v.scope.equals("*") && !v.scope.equals(m.name)) continue;
            String a = V.wellFormed(v, m);
            if (a != null) { if (warnings != null) warnings.add(v.id + " (" + m.name + ") skipped, (a): " + a); continue; }
            String c = strict ? V.critical(v, m) : null;
            if (c != null) { if (warnings != null) warnings.add(v.id + " (" + m.name + ") skipped, (b): " + c); continue; }
            out.add(v);
        }
        return out;
    }

    static List<V.Var> plus(List<V.Var> a, V.Var p) { List<V.Var> o = new ArrayList<>(a); o.add(p); return o; }

    /** (d) failures of the set 'with' over the regression set, relative to the expectation and to the baseline set 'without'. */
    static List<String> regression(List<Reg> regs, List<V.Var> without, List<V.Var> with) {
        List<String> fails = new ArrayList<>();
        for (Reg r : regs) {
            G.M m = G.model(r.model());
            Res r1 = run(m, r.text(), active(with, m, true, null));
            Res r0 = run(m, r.text(), active(without, m, true, null));
            boolean ok = r.expected().equals("REJECT") ? !r1.accepted() : r1.accepted() && r1.fp().equals(r.expected());
            boolean same = r1.outcome().equals(r0.outcome()) && r1.fp().equals(r0.fp());
            if (ok || same) continue;
            String what = r.expected().equals("REJECT") ? "REJECT sentence now accepted (" + r1.fp() + " via " + r1.vids() + ")"
                    : !r1.accepted() ? "flipped ACCEPT -> REJECT (" + r1.diag() + ")" : "tree changed " + r.expected() + " -> " + r1.fp() + " via " + r1.vids();
            fails.add(r.id() + ": " + what);
        }
        return fails;
    }

    static final String[][] SWAP = {{"over", "under"}, {"under", "over"}, {"more", "less"}, {"less", "more"}, {"fewer", "more"}, {"greater", "less"}, {"above", "below"}, {"below", "above"},
            {"least", "most"}, {"most", "least"}, {"before", "after"}, {"after", "before"}, {"higher", "lower"}, {"lower", "higher"}, {"same", "different"}, {"different", "same"},
            {"all", "some"}, {"every", "some"}, {"each", "some"}, {"some", "no"}, {"any", "no"}, {"no", "a"}, {"exactly", "at least"}, {"within", "more than"}, {"ago", "away"}, {"earlier", "later"}, {"later", "earlier"}};

    static List<String> mutants(String s) {
        String b = s.strip();
        while (b.endsWith(".")) b = b.substring(0, b.length() - 1).stripTrailing();
        List<String> w = List.of(b.split("\\s+"));
        Set<String> out = new LinkedHashSet<>();
        for (int p = 1; p < w.size(); p++) for (String ins : List.of("not", "never")) {
            List<String> x = new ArrayList<>(w);
            x.add(p, ins);
            out.add(String.join(" ", x));
        }
        for (int p = 0; p < w.size(); p++) for (String[] sw : SWAP) {
            if (!w.get(p).equalsIgnoreCase(sw[0])) continue;
            List<String> x = new ArrayList<>(w);
            x.set(p, sw[1]);
            out.add(String.join(" ", x));
        }
        for (int k = 1; k <= 3 && k < w.size(); k++) out.add(String.join(" ", w.subList(0, w.size() - k)));
        out.add(b + " unless it is disputed");
        out.add(b + " only if approved");
        out.remove(b);
        return new ArrayList<>(out);
    }

    static final class Admission {
        final List<Verdict> verdicts = new ArrayList<>();
        final List<V.Var> admitted = new ArrayList<>();
        final List<String> notes = new ArrayList<>();
    }

    static Admission admit(List<V.Var> current, List<V.Var> proposals, List<Reg> regs) {
        Admission ad = new Admission();
        Map<String, Verdict> byId = new LinkedHashMap<>();
        List<V.Var> provisional = new ArrayList<>();
        for (V.Var p : proposals) {
            Verdict v = one(current, p, regs, ad.notes);
            byId.put(p.id, v);
            if (v.verdict().equals("ADMIT")) provisional.add(p);
        }
        // (f) jointly: add the individually admitted ones in order; keep each only if (c) and (d) still hold with everything kept so far
        List<V.Var> joint = new ArrayList<>(current);
        for (V.Var p : provisional) {
            List<V.Var> with = plus(joint, p);
            G.M m = G.model(p.scope);
            Res c = run(m, p.origin, active(with, m, true, null));
            String why = null;
            if (!(c.accepted() && c.layer().equals("L2") && List.of(c.vids().split(",")).contains(p.id))) why = "with the variations admitted before it, its originating sentence is no longer accepted through it: " + c.outcome() + " " + c.diag();
            List<String> f = why == null ? regression(regs, current, with) : List.of();
            if (why == null && !f.isEmpty()) why = "regression together with the variations admitted before it: " + String.join("; ", f.subList(0, Math.min(3, f.size()))) + (f.size() > 3 ? " (+" + (f.size() - 3) + " more)" : "");
            if (why != null) { byId.put(p.id, new Verdict(p.id, "REFUSE", "f", why)); continue; }
            joint.add(p);
            ad.admitted.add(p);
        }
        ad.verdicts.addAll(byId.values());
        return ad;
    }

    static Verdict one(List<V.Var> current, V.Var p, List<Reg> regs, List<String> notes) {
        if (p.scope.equals("*")) return new Verdict(p.id, "REFUSE", "a", "a learned variation must be scoped to the model of its originating sentence, not '*'");
        G.M m;
        try { m = G.model(p.scope); } catch (RuntimeException e) { return new Verdict(p.id, "REFUSE", "a", "unknown model '" + p.scope + "'"); }
        String a = V.wellFormed(p, m);
        if (a != null) return new Verdict(p.id, "REFUSE", "a", a);
        for (V.Var c : current) if (c.id.equals(p.id)) return new Verdict(p.id, "REFUSE", "a", "id already used by an existing variation");
        String b = V.critical(p, m);
        if (b != null) return new Verdict(p.id, "REFUSE", "b", b);
        if (p.origin == null || p.origin.isBlank()) return new Verdict(p.id, "REFUSE", "c", "no 'origin:' sentence");
        List<V.Var> cur = active(current, m, true, null), with = plus(cur, p);
        Res r0 = run(m, p.origin, cur);
        if (r0.accepted()) return new Verdict(p.id, "REFUSE", "c", "originating sentence is already accepted without it (" + r0.layer() + " " + r0.fp() + "); not needed");
        Res r1 = run(m, p.origin, with);
        if (!r1.accepted()) return new Verdict(p.id, "REFUSE", "c", "originating sentence not accepted with it: " + r1.diag());
        if (!r1.layer().equals("L2") || !List.of(r1.vids().split(",")).contains(p.id)) return new Verdict(p.id, "REFUSE", "c", "originating sentence accepted, but not through this variation (" + r1.layer() + " " + r1.vids() + ")");
        List<String> d = regression(regs, current, plus(current, p));
        if (!d.isEmpty()) return new Verdict(p.id, "REFUSE", "d", d.size() + " regression failure(s): " + String.join("; ", d.subList(0, Math.min(3, d.size()))) + (d.size() > 3 ? " (+" + (d.size() - 3) + " more)" : ""));
        List<String> bad = new ArrayList<>();
        for (String mu : mutants(p.origin)) {
            Res x = run(m, mu, with);
            if (!x.accepted() || !x.fp().equals(r1.fp())) continue;
            Res x0 = run(m, mu, cur);
            boolean earlier = x0.accepted() && x0.fp().equals(r1.fp());
            if (!earlier || List.of(x.vids().split(",")).contains(p.id)) bad.add("`" + mu + "`");
            else notes.add(p.id + ": earlier layers already accept mutant `" + mu + "` with the original tree (not blamed on the proposal)");
        }
        if (!bad.isEmpty()) return new Verdict(p.id, "REFUSE", "e", bad.size() + " mutant(s) accepted with the original tree " + r1.fp() + ": " + String.join(", ", bad.subList(0, Math.min(4, bad.size()))) + (bad.size() > 4 ? " (+" + (bad.size() - 4) + " more)" : ""));
        return new Verdict(p.id, "ADMIT", "-", "origin accepted at L2 as " + r1.fp() + " `" + r1.canon() + "`; " + regs.size() + " regression sentences unchanged; " + mutants(p.origin).size() + " mutants checked");
    }
}
