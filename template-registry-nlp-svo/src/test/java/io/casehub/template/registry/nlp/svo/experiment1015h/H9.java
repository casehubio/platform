package io.casehub.template.registry.nlp.svo.experiment1015h;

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
 * THROWAWAY experiment (#1015 round 9): the run-time stack of round 8 (L0, then L1 if L0 has no reading, then L2 variations)
 * applied to every candidate text the pre-pass (P9) generates. Accept iff exactly one distinct tree fingerprint over all
 * candidates and all variation matches, and no evaluation was ambiguous.
 * <p>
 * base() is round 8's H.base, re-implemented over the unchanged facade so that two switches can act on it: FP (fingerprint
 * normalisation, Fp9) and CTX (the context rule adds "there is a &lt;type&gt;" only when the item introduces no thing of that type).
 * With both off it computes exactly what round 8 computed.
 */
final class H9 {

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

    record Ev(String status, String layer, String fp, String norm, String canon, String diag, int readings) {
        boolean accepted() { return status.equals("ACCEPT"); }
        boolean ambiguous() { return status.equals("AMBIG"); }
    }

    private static final Map<String, Ev> CACHE = new HashMap<>();
    static int baseCalls, baseMisses;

    private static final Pattern UNRESOLVED = Pattern.compile("unresolved reference '(?:the )?([a-z][a-z ]*?)( [A-Z])?'");

    /** l1fix: (1) an L0 ambiguity on one line of a candidate whose other lines fail on their own is no reading (the candidate is refuted, not ambiguous); (2) an L1 ambiguity over the type of a proper name is decided by the name-labelled candidates instead. */
    record Flags(boolean fp, boolean ctx, boolean l1fix, boolean l0only) {
        Flags(boolean fp, boolean ctx) { this(fp, ctx, false, false); }
        Flags(boolean fp, boolean ctx, boolean l1fix) { this(fp, ctx, l1fix, false); }
        Flags l0() { return new Flags(fp, ctx, l1fix, true); }
    }

    static final String NAMEAMB = "[name type] ";

    private static boolean hasName(R.M m, String item) {
        Lex lx = Lex.of(m);
        for (String t : Lex.tok(item)) if (lx.isName(t)) return true;
        return false;
    }

    private static String intro(R.M m, String reason, List<String> pre, Flags f, String item) {
        if (reason == null) return null;
        Matcher mm = UNRESOLVED.matcher(reason);
        if (!mm.find()) return null;
        String w = mm.group(1).trim();
        if (!m.typeWords.containsKey(w)) return null;
        if (f.ctx() && Lex.of(m).introduces(item, w, mm.group(2) == null ? null : mm.group(2).trim())) return null;
        String line = "there is " + (w.matches("^[aeiou].*") ? "an " : "a ") + w + (mm.group(2) == null ? "" : mm.group(2));
        return pre.contains(line) ? null : line;
    }

    static Ev base(R.M m, String item, Flags f) {
        String key = m.name + "\n" + f + "\n" + item;
        synchronized (CACHE) {
            baseCalls++;
            Ev hit = CACHE.get(key);
            if (hit != null) return hit;
            baseMisses++;
        }
        Ev e = compute(m, item, f);
        synchronized (CACHE) { CACHE.put(key, e); }
        return e;
    }

    private static Ev compute(R.M m, String item, Flags f) {
        Ev e = attempt(m, item, new ArrayList<>(), f);
        if (e.accepted() || e.ambiguous()) return e;
        List<String> men = mentions(m, item, f);
        if (men.isEmpty()) return e;
        Ev e2 = attempt(m, item, new ArrayList<>(men), f);
        if (!e2.accepted()) return e2.ambiguous() ? e2 : e;
        List<String> keep = new ArrayList<>(men);
        for (String l : men) {
            List<String> less = new ArrayList<>(keep);
            less.remove(l);
            Ev e3 = attempt(m, item, less, f);
            if (e3.accepted()) { keep = less; e2 = e3; }
        }
        return e2;
    }

    static List<String> mentions(R.M m, String item, Flags f) {
        List<String> t = R.tokens(item), out = new ArrayList<>();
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
                if (line != null && f.ctx() && Lex.of(m).introduces(item, w, label ? t.get(s + len).substring(1) : null)) line = null;
                if (line != null && !out.contains(line)) out.add(line);
                break;
            }
        }
        return out;
    }

    private static Ev attempt(R.M m, String item, List<String> pre, Flags f) {
        String d0 = null;
        List<String> ls = lines(item);
        for (int it = 0; it < 5; it++) {
            String text = rule(pre, item);
            R.R4 r = R.check4(m, text);
            int line = 3 + pre.size(), lastLine = line + ls.size() - 1;
            if (r.status().equals("ACCEPTED")) return accept("L0", r.tree(), canon(pre, ls), pre, f);
            String add = null, amb = null;
            d0 = null;
            for (R.Diag d : r.diags()) {
                if (d.line() < line || d.line() > lastLine) continue;
                if (d.cat().equals("AMBIGUOUS")) amb = d.reason();
                if (d0 == null) d0 = "L0 [" + d.cat() + "] " + d.reason();
                if (add == null) add = intro(m, d.reason(), pre, f, item);
            }
            if (amb != null && f.l1fix()) {
                String other = null;
                for (R.Diag d : r.diags()) if (d.line() >= line && d.line() <= lastLine && !d.cat().equals("AMBIGUOUS") && !d.reason().contains("may be a consequence")) other = "L0 [" + d.cat() + "] " + d.reason();
                if (other != null) return new Ev("NONE", "-", null, null, null, "refuted: " + other + " (another line is ambiguous: " + amb + ")", 0);
            }
            if (amb != null) return new Ev("AMBIG", "L0", null, null, null, "L0 ambiguous: " + amb, 2);
            if (add == null) break;
            pre.add(add);
        }
        if (f.l0only()) return new Ev("NONE", "-", null, null, null, d0 + " (read by L0 only)", 0);
        for (int it = 0; it < 5; it++) {
            String text = rule(pre, item);
            R.R6 r = R.check6(m, text);
            int line = 3 + pre.size(), lastLine = line + ls.size() - 1;
            if (r.status().equals("ACCEPTED")) {
                List<String> flat = new ArrayList<>();
                List<R.Rw> rws = null;
                for (int k = 0; k < ls.size(); k++) {
                    List<String> fl = null;
                    for (R.Item i : r.items()) if (i.line() == line + k && i.kind().equals("ACCEPT")) fl = i.canon();
                    if (fl == null) {
                        String to = ls.get(k);
                        if (rws == null) rws = R.rewrites5(m, text);
                        for (R.Rw w : rws) if (w.line() == line + k) to = w.to() + "   [round 5: " + w.how() + "]";
                        fl = List.of(to);
                    }
                    flat.addAll(fl);
                }
                return accept("L1", r.tree(), canon(pre, flat), pre, f);
            }
            boolean nameAmb = f.l1fix() && hasName(m, item);
            for (R.Item i : r.items()) if (i.line() >= line && i.line() <= lastLine && i.kind().equals("REJECT") && i.distinct() > 1)
                return new Ev("AMBIG", "L1", null, null, null, (nameAmb ? NAMEAMB : "") + "L1 ambiguous: " + String.join(" || ", i.readings()), i.distinct());
            if (r.diags().contains("[AMBIGUOUS]")) return new Ev("AMBIG", "L1", null, null, null, (nameAmb ? NAMEAMB : "") + "L1 ambiguous: " + firstReason(r.diags()), 2);
            String add = intro(m, r.diags(), pre, f, item);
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

    private static Ev accept(String layer, String tree, String canon, List<String> pre, Flags f) {
        Fp9.Out o = Fp9.of(tree, f.fp());
        if (o == null) return new Ev("NONE", "-", null, null, null, layer + " accepted but produced no condition tree", 0);
        return new Ev("ACCEPT", layer, o.fp(), o.norm(), canon, pre.isEmpty() ? "" : "context: " + String.join("; ", pre), 1);
    }

    // ------------------------------------------------------------------ one sentence

    record Res(String outcome, String layer, String vids, String canon, String fp, String norm, int readings, String diag, long ms, String stages) {
        boolean accepted() { return outcome.equals("ACCEPT"); }
    }

    private static final class Rd {
        final String layer, canon, norm;
        final Set<String> ids = new TreeSet<>();
        List<String> tags;
        int n;
        Rd(String layer, String canon, String norm, List<String> tags) { this.layer = layer; this.canon = canon; this.norm = norm; this.tags = tags; }
    }

    static Res run(R.M m, String item, List<Object> vars, Set<String> stages) {
        long t0 = System.nanoTime();
        Flags f = new Flags(stages.contains("FP"), stages.contains("CTX"), stages.contains("L1FIX"));
        P9.Gen g = P9.candidates(m, item, stages);
        Map<String, Rd> rd = new LinkedHashMap<>();
        List<String> amb = new ArrayList<>();
        Set<String> alsoSame = new TreeSet<>();
        int parsed = 0;
        // L1FIX (vii-b): name-labelled candidates ("there is a pet Z | pet Z's name is "Oscar" | ...", one per assignment of
        // naming types to the names) are read by L0 only, i.e. with exact property phrases. Where some assignment of a text is
        // accepted at L0, an L1 ambiguity over the type of a name in that same (unlabelled) text is decided by them.
        Set<String> exactGroups = new LinkedHashSet<>();
        for (P9.Cand c : g.cands()) if (c.group() != null && base(m, c.text(), f.l0()).accepted()) exactGroups.add(c.group());
        // the item as written, read by round 6 as one compound item, binds names across its sentences; a rewritten candidate
        // that cuts it into lines can make a name's type ambiguous line by line. That ambiguity is not final when the whole
        // item, read as written, has exactly one reading.
        boolean wholeItemRead = false;
        if (f.l1fix()) for (P9.Cand c : g.cands()) if (c.text().equals(item) && c.tags().isEmpty()) { Ev e0 = base(m, item, f); wholeItemRead = e0.accepted() && e0.layer().equals("L1"); }
        if (wholeItemRead) for (P9.Cand c : g.cands()) if (c.nameKey() != null) exactGroups.add(c.nameKey());
        for (P9.Cand c : g.cands()) {
            Ev e = base(m, c.text(), c.group() != null ? f.l0() : f);
            if (c.group() != null && !e.layer().equals("L0")) continue;
            if (e.ambiguous() && e.diag().startsWith(NAMEAMB) && c.nameKey() != null && exactGroups.contains(c.nameKey())) continue;
            if (e.ambiguous()) { amb.add((c.tags().isEmpty() ? "original" : String.join(",", c.tags())) + " -> `" + c.text() + "`: " + e.diag()); continue; }
            if (!e.accepted()) continue;
            parsed++;
            Rd prev = rd.get(e.fp());
            if (prev == null) { prev = new Rd(e.layer(), e.canon(), e.norm(), c.tags()); rd.put(e.fp(), prev); }
            else if (c.tags().size() < prev.tags.size()) prev.tags = c.tags();
            prev.n++;
        }
        // L2: variations on the original text and on every candidate text (round 8 matching, unchanged)
        if (!vars.isEmpty()) {
            Set<String> seen = new LinkedHashSet<>();
            for (P9.Cand c : g.cands()) {
                for (R.Cand vc : R.l2(m, c.text(), vars)) {
                    if (!seen.add(vc.text())) continue;
                    Ev e = base(m, vc.text(), f);
                    if (e.ambiguous()) { amb.add(vc.ids() + " -> `" + vc.text() + "`: " + e.diag()); continue; }
                    if (!e.accepted()) continue;
                    List<String> tags = new ArrayList<>(c.tags());
                    tags.add("L2");
                    Rd prev = rd.get(e.fp());
                    if (prev == null) { prev = new Rd("L2", e.canon(), e.norm(), tags); prev.ids.addAll(vc.ids()); rd.put(e.fp(), prev); }
                    else if (prev.layer.equals("L2")) prev.ids.addAll(vc.ids());
                    else alsoSame.addAll(vc.ids());
                    prev.n++;
                }
            }
        }
        long ms = (System.nanoTime() - t0) / 1_000_000;
        String gnote = g.note() == null ? "" : g.note();
        if (g.capped()) return new Res("REJECT", "-", "-", "-", "-", "-", 0, "prepass: candidate cap reached (" + gnote + "); not every reading could be tested", ms, "-");
        if (!amb.isEmpty() || rd.size() > 1) {
            List<String> rs = new ArrayList<>();
            for (var e : rd.entrySet()) rs.add(e.getValue().layer + (e.getValue().ids.isEmpty() ? "" : e.getValue().ids.toString()) + "{" + String.join(",", e.getValue().tags) + "} " + e.getKey() + " `" + e.getValue().canon + "`");
            rs.addAll(amb);
            Set<String> ids = new TreeSet<>();
            for (Rd r : rd.values()) ids.addAll(r.ids);
            return new Res("REJECT", "-", ids.isEmpty() ? "-" : String.join(",", ids), "-", "-", "-", Math.max(2, rd.size() + amb.size()), "ambiguous: " + String.join(" || ", rs), ms, "-");
        }
        if (rd.size() == 1) {
            var e = rd.entrySet().iterator().next();
            Rd r = e.getValue();
            String diag = "candidates " + g.cands().size() + ", agreeing " + r.n;
            if (!alsoSame.isEmpty()) diag += "; also matched (same tree) by " + alsoSame;
            return new Res("ACCEPT", r.layer, r.ids.isEmpty() ? "-" : String.join(",", r.ids), r.canon, e.getKey(), r.norm, 1, diag, ms, r.tags.isEmpty() ? "-" : String.join(",", r.tags));
        }
        Ev b = base(m, item, f);
        return new Res("REJECT", "-", "-", "-", "-", "-", 0, (b.diag() == null ? "no reading" : b.diag()) + (g.cands().size() > 1 ? " [" + g.cands().size() + " candidates, none accepted]" : ""), ms, "-");
    }
}
