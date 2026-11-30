package io.casehub.template.registry.nlp.svo.experiment1015i;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY (#1015 round 10): one candidate reading (canonical outline lines, possibly nested) checked by the canonical checker
 * (L0) with round 9's context rule (CTX: `there is a &lt;type&gt;` is added for an unresolved `the &lt;type&gt;` only when the
 * item introduces no thing of that type) and fingerprinted with round 9's FP stage. This is round 9's H9.base restricted to L0
 * (no L1, no lemma matching), re-implemented here only so that a candidate may contain nested groups (a line prefixed by one
 * "&gt;" per level). The typing is entirely the checker's.
 */
final class Chk {

    record Ev(String status, String fp, String norm, String canon, String diag) {
        boolean accepted() { return status.equals("ACCEPT"); }
        boolean ambiguous() { return status.equals("AMBIG"); }
    }

    static List<String> lines(String item) {
        List<String> out = new ArrayList<>();
        for (String l : item.split("\\s+\\|\\s+")) if (!l.isBlank()) out.add(l.strip());
        return out;
    }

    static int depth(String l) { int d = 0; while (d < l.length() && l.charAt(d) == '>') d++; return d; }

    static String body(String l) { return l.substring(depth(l)).strip(); }

    static String rule(List<String> pre, List<String> ls) {
        StringBuilder sb = new StringBuilder("Rule: item\nWhen all of the following hold:\n");
        for (String p : pre) sb.append("- ").append(p).append('\n');
        for (String l : ls) sb.append("  ".repeat(depth(l))).append("- ").append(body(l)).append('\n');
        return sb.append("then:\n- probe\n").toString();
    }

    private static final Map<String, Ev> CACHE = new HashMap<>();

    static Ev eval(B.M m, List<String> ls) {
        String key = m.name + "\n" + String.join("\n", ls);
        synchronized (CACHE) { Ev e = CACHE.get(key); if (e != null) return e; }
        Ev e = compute(m, ls);
        synchronized (CACHE) { CACHE.put(key, e); }
        return e;
    }

    static String flat(List<String> ls) {
        List<String> b = new ArrayList<>();
        for (String l : ls) b.add(body(l));
        return String.join(" | ", b);
    }

    private static Ev compute(B.M m, List<String> ls) {
        Ev e = attempt(m, ls, new ArrayList<>());
        if (e.accepted() || e.ambiguous()) return e;
        List<String> men = mentions(m, ls);
        if (men.isEmpty()) return e;
        Ev e2 = attempt(m, ls, new ArrayList<>(men));
        if (!e2.accepted()) return e2.ambiguous() ? e2 : e;
        List<String> keep = new ArrayList<>(men);
        for (String l : men) {
            List<String> less = new ArrayList<>(keep);
            less.remove(l);
            Ev e3 = attempt(m, ls, less);
            if (e3.accepted()) { keep = less; e2 = e3; }
        }
        return e2;
    }

    private static final Pattern UNRESOLVED = Pattern.compile("unresolved reference '(?:the )?([a-z][a-z ]*?)( [A-Z])?'");

    private static String intro(B.M m, String reason, List<String> pre, String item) {
        if (reason == null) return null;
        Matcher mm = UNRESOLVED.matcher(reason);
        if (!mm.find()) return null;
        String w = mm.group(1).trim();
        if (!m.typeWords.containsKey(w)) return null;
        if (B.introduces(m, item, w, mm.group(2) == null ? null : mm.group(2).trim())) return null;
        String line = "there is " + (w.matches("^[aeiou].*") ? "an " : "a ") + w + (mm.group(2) == null ? "" : mm.group(2));
        return pre.contains(line) ? null : line;
    }

    /** `the <type>` / an unintroduced label mentioned anywhere: candidate context lines (CTX-filtered). */
    static List<String> mentions(B.M m, List<String> ls) {
        String item = flat(ls);
        List<String> t = B.tokens(item), out = new ArrayList<>();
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
                if (line != null && B.introduces(m, item, w, label ? t.get(s + len).substring(1) : null)) line = null;
                if (line != null && !out.contains(line)) out.add(line);
                break;
            }
        }
        return out;
    }

    private static Ev attempt(B.M m, List<String> ls, List<String> pre) {
        String d0 = null, item = flat(ls);
        for (int it = 0; it < 5; it++) {
            String text = rule(pre, ls);
            B.R4 r = B.check4(m, text);
            int line = 3 + pre.size(), lastLine = line + ls.size() - 1;
            if (r.status().equals("ACCEPTED")) {
                String[] f = B.fp9(r.tree());
                if (f == null) return new Ev("NONE", null, null, null, "L0 accepted but produced no condition tree");
                List<String> all = new ArrayList<>();
                for (String p : pre) all.add(p + "   [context]");
                for (String l : ls) all.add(l);
                return new Ev("ACCEPT", f[0], f[1], String.join(" | ", all), pre.isEmpty() ? "" : "context: " + String.join("; ", pre));
            }
            String add = null, amb = null;
            d0 = null;
            for (B.Diag d : r.diags()) {
                if (d.line() < line || d.line() > lastLine) continue;
                if (d.cat().equals("AMBIGUOUS")) amb = d.reason();
                if (d0 == null) d0 = "L0 [" + d.cat() + "] " + d.reason();
                if (add == null) add = intro(m, d.reason(), pre, item);
            }
            if (amb != null) return new Ev("AMBIG", null, null, null, "L0 ambiguous: " + amb);
            if (add == null) break;
            pre.add(add);
        }
        return new Ev("NONE", null, null, null, d0 == null ? "L0 no reading" : d0);
    }
}
