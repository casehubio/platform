package io.casehub.template.registry.nlp.svo.experiment1015h;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 9): tree fingerprint with the FP stage (true equivalences only). With FP off the round 8
 * fingerprint (experiment1015g.Fp) is used unchanged. With FP on, on top of round 8's steps:
 * <ol>
 * <li>a state / yes-no filter on an introduction directly under an {@code all of} becomes a clause of that group
 * ({@code new $c[category=gold]} = {@code new $c} + {@code eq($c.category, 'gold')}; {@code drivers[barred]} = {@code is($d[barred])});
 * also {@code [p gt v]}-style filters (gt / lt / ge / le);</li>
 * <li>{@code is(<path>[p=v])} = {@code eq(<path>.p, 'v')} on any path; {@code becomes(<path>.p = 'v')} = {@code becomes(<path>[p=v])};</li>
 * <li>{@code same} = {@code eq}, {@code different} = {@code ne} (two non-literal arguments); arguments of eq / ne sorted;</li>
 * <li>converse comparators with two non-literal arguments: {@code lt(a,b)} = {@code gt(b,a)}, {@code le} = {@code ge},
 * {@code before} = {@code after}, {@code on_or_before} = {@code on_or_after};</li>
 * <li>negation of a comparison with no introduction of its own: {@code not gt} = {@code le} etc., {@code not before} =
 * {@code on_or_after} etc., {@code not same} = {@code different};</li>
 * <li>counts (integers): {@code count = 0} = {@code count <= 0} = {@code count < 1} = {@code none}; {@code count > n} =
 * {@code count >= n+1}; {@code count < n} = {@code count <= n-1};</li>
 * <li>a negated clause that carries its own introduction ({@code not: an account's balance is over $100}: there is no such
 * account) is rendered as {@code not{new[...] ...}}, never like an introduction hoisted out of the negation;</li>
 * <li>variable numbering: every permutation of the things of one type is tried and the smallest rendering is kept, so the
 * order in which two named people are introduced does not matter (up to 5040 permutations, else round 8 numbering).</li>
 * </ol>
 */
final class Fp9 {

    private static final Pattern VAR = Pattern.compile("\\$([a-z][a-z0-9_]*?)(_[A-Z]|_other|\\d+)?\\b");
    private static final Pattern ANYVAR = Pattern.compile("\\$[A-Za-z][A-Za-z0-9_]*");

    static final class Node {
        String label;
        String body;
        boolean neg, outerDecl;
        final Set<String> decls = new LinkedHashSet<>();
        final List<Node> kids = new ArrayList<>();
        boolean ordered;
    }

    record Out(String fp, String norm) {}

    static Out of(String tree, boolean fp) {
        if (!fp) {
            String[] o = R.fp8(tree);
            return o == null ? null : new Out(o[0], o[1]);
        }
        List<String[]> ls = new ArrayList<>();
        for (String l : tree.split("\n")) {
            if (l.isBlank() || l.startsWith("Rule:") || l.startsWith("Definition:") || l.trim().startsWith("fires when matched") || l.trim().startsWith("fires once per")) continue;
            int ind = 0;
            while (ind < l.length() && l.charAt(ind) == ' ') ind++;
            if (ind == 2 && l.trim().equals("then")) break;
            ls.add(new String[] {String.valueOf(ind / 2), l.trim()});
        }
        if (ls.isEmpty()) return null;
        int[] pos = {0};
        Node root = parse(ls, pos, Integer.parseInt(ls.get(0)[0]));
        hoist(root);
        extract(root);
        Set<String> used = new LinkedHashSet<>();
        collectUse(root, used);
        prune(root, used);
        hoist(root);
        String norm = canonical(root);
        return new Out("fp:" + sha(norm).substring(0, 12), norm);
    }

    private static Node parse(List<String[]> ls, int[] pos, int depth) {
        String[] h = ls.get(pos[0]++);
        Node n = new Node();
        boolean group = pos[0] < ls.size() && Integer.parseInt(ls.get(pos[0])[0]) > depth;
        if (!group) { n.body = h[1]; splitDecl(n); return n; }
        n.label = h[1];
        n.ordered = h[1].startsWith("in order");
        while (pos[0] < ls.size() && Integer.parseInt(ls.get(pos[0])[0]) > depth) n.kids.add(parse(ls, pos, Integer.parseInt(ls.get(pos[0])[0])));
        return n;
    }

    private static final Pattern IS_STATE = Pattern.compile("^is\\((\\$[A-Za-z0-9_]+(?:\\.[a-z_]+)*)\\[([a-z_]+)=([a-z_ \\-]+)]\\)$");
    private static final Pattern BECOMES_EQ = Pattern.compile("^becomes\\((\\$[A-Za-z0-9_]+(?:\\.[a-z_]+)*)\\.([a-z_]+) = '([a-z_ \\-]+)'\\)$");
    private static final Pattern CALL = Pattern.compile("^([a-z_]+)\\((.*)\\)$");
    private static final Pattern MULTI_IS = Pattern.compile("^is\\((\\$[A-Za-z0-9_]+(?:\\.[a-z_]+)*)((?:\\[[^\\]]+])+)\\)$");

    private static void splitDecl(Node n) {
        String b = n.body;
        if (b.startsWith("not ")) { n.neg = true; b = b.substring(4); }
        if (b.startsWith("new ")) {
            int bar = b.indexOf(" | ");
            if (bar > 0) {
                // "(a different one)" on a second thing of a type: the schema makes labelled things distinct too, where the tree has no mark
                for (String d : b.substring(4, bar).split(", (?=\\$)")) n.decls.add(d.trim().replace(" (a different one)", ""));
                b = b.substring(bar + 3);
                // "new $x | not ...": the introduction is outside the negation (there is an x that is not ...)
                if (!n.neg && b.startsWith("not ")) { n.neg = true; b = b.substring(4); n.outerDecl = true; }
            }
        }
        n.body = b;
        normLeaf(n);
    }

    /** body-level equivalences; called again for clauses made from filters. */
    private static final Pattern MAXBY = Pattern.compile("\\b(max|min)_by\\(([^()]*?) by ([a-z_]+)\\)\\.([a-z_]+)");

    private static void normLeaf(Node n) {
        String b = n.body;
        // the p of the X with the highest p = the highest p of the Xs
        Matcher mb = MAXBY.matcher(b);
        StringBuilder sbm = new StringBuilder();
        while (mb.find()) mb.appendReplacement(sbm, Matcher.quoteReplacement(mb.group(3).equals(mb.group(4)) ? mb.group(1) + "(" + mb.group(2) + " . " + mb.group(3) + ")" : mb.group()));
        mb.appendTail(sbm);
        b = sbm.toString();
        Matcher st = IS_STATE.matcher(b);
        if (st.matches()) b = "eq(" + st.group(1) + "." + st.group(2) + ", '" + st.group(3) + "')";
        Matcher be = BECOMES_EQ.matcher(b);
        if (be.matches()) b = "becomes(" + be.group(1) + "[" + be.group(2) + "=" + be.group(3) + "])";
        Matcher c = CALL.matcher(b);
        if (c.matches()) {
            String f = c.group(1);
            List<String> args = args(c.group(2));
            if (args.size() == 2) {
                String x = args.get(0), y = args.get(1);
                boolean nonLit = !literal(x) && !literal(y);
                if (n.neg && (n.decls.isEmpty() || n.outerDecl)) {
                    String g = switch (f) {
                        case "eq" -> "ne"; case "ne" -> "eq"; case "same" -> "different"; case "different" -> "same";
                        case "gt" -> "le"; case "le" -> "gt"; case "lt" -> "ge"; case "ge" -> "lt";
                        case "before" -> "on_or_after"; case "on_or_after" -> "before"; case "after" -> "on_or_before"; case "on_or_before" -> "after";
                        default -> null;
                    };
                    if (g != null) { f = g; n.neg = false; }
                }
                if (nonLit && f.equals("same")) f = "eq";
                if (nonLit && f.equals("different")) f = "ne";
                if (nonLit) {
                    switch (f) {
                        case "lt" -> { f = "gt"; String t = x; x = y; y = t; }
                        case "le" -> { f = "ge"; String t = x; x = y; y = t; }
                        case "before" -> { f = "after"; String t = x; x = y; y = t; }
                        case "on_or_before" -> { f = "on_or_after"; String t = x; x = y; y = t; }
                        default -> { }
                    }
                }
                if (x.startsWith("count(") && y.matches("\\d+")) {
                    long k = Long.parseLong(y);
                    if ((f.equals("eq") && k == 0) || (f.equals("le") && k == 0) || (f.equals("lt") && k == 1)) { f = "none"; x = x.substring(6, x.length() - 1); y = null; }
                    else if (f.equals("gt")) { f = "ge"; y = String.valueOf(k + 1); }
                    else if (f.equals("lt") && k >= 2) { f = "le"; y = String.valueOf(k - 1); }
                }
                b = f + "(" + x + (y == null ? "" : ", " + y) + ")";
            }
        }
        n.body = b;
    }

    private static boolean literal(String a) { return !a.contains("$") || a.matches("^\\$[0-9].*"); }

    /** top-level comma-separated arguments (parentheses and brackets nest; quotes are opaque). */
    static List<String> args(String s) {
        List<String> out = new ArrayList<>();
        int depth = 0, last = 0;
        boolean q1 = false, q2 = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\'' && !q2) q1 = !q1;
            else if (ch == '"' && !q1) q2 = !q2;
            if (q1 || q2) continue;
            if (ch == '(' || ch == '[') depth++;
            else if (ch == ')' || ch == ']') depth--;
            else if (ch == ',' && depth == 0) { out.add(s.substring(last, i).trim()); last = i + 1; }
        }
        out.add(s.substring(last).trim());
        return out;
    }

    /** filters on introductions of an all-of group become clauses of that group. */
    private static void extract(Node n) {
        for (Node k : n.kids) extract(k);
        if (n.label == null || !n.label.startsWith("all of")) return;
        // is(<path>[f1][f2]) under an all-of = one clause per filter
        List<Node> kids = new ArrayList<>(n.kids);
        n.kids.clear();
        for (Node k : kids) {
            Matcher mi = MULTI_IS.matcher(k.label == null && !k.neg && k.decls.isEmpty() ? k.body : "");
            if (mi.matches() && mi.group(2).indexOf("][") > 0) {
                List<String> cls = new ArrayList<>();
                String fs = mi.group(2);
                boolean ok = true;
                for (String f : fs.substring(1, fs.length() - 1).split("]\\[")) { String c = filterClause(mi.group(1), f.trim()); if (c == null) { ok = false; break; } cls.add(c); }
                if (ok) { for (String c : cls) { Node leaf = new Node(); leaf.body = c; normLeaf(leaf); n.kids.add(leaf); } continue; }
            }
            n.kids.add(k);
        }
        List<String> ds = new ArrayList<>(n.decls);
        n.decls.clear();
        for (String d : ds) {
            Matcher v = Pattern.compile("^(\\$[A-Za-z][A-Za-z0-9_]*)").matcher(d);
            if (!v.find()) { n.decls.add(d); continue; }
            String var = v.group(1);
            String rest = d;
            List<String> clauses = new ArrayList<>();
            while (rest.endsWith("]")) {
                int open = matchOpen(rest);
                if (open < 0) break;
                String f = rest.substring(open + 1, rest.length() - 1).trim();
                String cl = filterClause(var, f);
                if (cl == null) break;
                clauses.add(0, cl);
                rest = rest.substring(0, open);
            }
            n.decls.add(rest);
            for (String cl : clauses) { Node leaf = new Node(); leaf.body = cl; normLeaf(leaf); n.kids.add(leaf); }
        }
    }

    private static int matchOpen(String s) {
        int depth = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            char c = s.charAt(i);
            if (c == ']') depth++;
            else if (c == '[') { depth--; if (depth == 0) return i; }
        }
        return -1;
    }

    private static String filterClause(String var, String f) {
        Matcher eq = Pattern.compile("^([a-z_]+)=(.+)$").matcher(f);
        if (eq.matches()) {
            String val = eq.group(2).trim();
            if (!(val.startsWith("'") || val.startsWith("\""))) val = "'" + val + "'";
            return "eq(" + var + "." + eq.group(1) + ", " + val + ")";
        }
        if (f.matches("^[a-z_]+$")) return "is(" + var + "[" + f + "])";
        Matcher op = Pattern.compile("^([a-z_]+) (gt|lt|ge|le) (\\S+)$").matcher(f);
        if (op.matches()) return op.group(2) + "(" + var + "." + op.group(1) + ", " + op.group(3) + ")";
        return null;
    }

    private static void collectUse(Node n, Set<String> used) {
        if (n.label == null) {
            if (!n.body.matches("exists\\(\\$[A-Za-z0-9_]+\\)")) addVars(n.body, used);
            for (String d : n.decls) { int sp = d.indexOf(' '); if (sp > 0) addVars(d.substring(sp), used); }
        }
        for (Node k : n.kids) collectUse(k, used);
    }

    private static void addVars(String s, Set<String> used) {
        Matcher mm = ANYVAR.matcher(s);
        while (mm.find()) used.add(mm.group());
    }

    private static void prune(Node n, Set<String> used) {
        List<Node> keep = new ArrayList<>();
        for (Node k : n.kids) {
            prune(k, used);
            Matcher ex = Pattern.compile("^exists\\((\\$[A-Za-z0-9_]+)\\)$").matcher(k.label == null && !k.neg ? k.body : "");
            if (ex.matches() && used.contains(ex.group(1)) && n.label != null && n.label.startsWith("all of")) { n.decls.addAll(k.decls); continue; }
            keep.add(k);
        }
        n.kids.clear();
        n.kids.addAll(keep);
    }

    private static void hoist(Node n) {
        for (Node k : n.kids) hoist(k);
        if (n.label != null && n.label.startsWith("all of") && !n.label.contains("any order"))
            for (Node k : n.kids) if (k.label == null && (!k.neg || k.outerDecl)) { n.decls.addAll(k.decls); k.decls.clear(); k.outerDecl = false; }
    }

    // ---------------------------------------------------------------- canonical numbering and rendering

    private static String canonical(Node root) {
        Map<String, List<String>> byBase = new LinkedHashMap<>();
        collectVars(root, byBase);
        long combos = 1;
        for (List<String> l : byBase.values()) { combos *= fact(l.size()); if (combos > 5040) break; }
        if (combos > 5040) return fallback(root);
        List<Map<String, String>> assigns = new ArrayList<>();
        assigns.add(new LinkedHashMap<>());
        for (var e : byBase.entrySet()) {
            List<Map<String, String>> next = new ArrayList<>();
            for (List<String> perm : perms(e.getValue())) for (Map<String, String> a : assigns) {
                Map<String, String> b = new LinkedHashMap<>(a);
                for (int i = 0; i < perm.size(); i++) b.put(perm.get(i), "$" + e.getKey() + "#" + (i + 1));
                next.add(b);
            }
            assigns = next;
        }
        String best = null;
        for (Map<String, String> a : assigns) {
            sortTree(root, a);
            String r = render(root, a);
            if (best == null || r.compareTo(best) < 0) best = r;
        }
        return best;
    }

    private static String fallback(Node root) {
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, Integer> per = new LinkedHashMap<>();
        sortTree(root, null);
        number(root, names, per);
        sortTree(root, names);
        return render(root, names);
    }

    private static void number(Node n, Map<String, String> names, Map<String, Integer> per) {
        List<String> ds = new ArrayList<>(n.decls);
        ds.sort((a, b) -> abstractVars(a, null).compareTo(abstractVars(b, null)));
        for (String d : ds) assign(d, names, per);
        if (n.label == null) assign(n.body, names, per);
        for (Node k : n.kids) number(k, names, per);
    }

    private static void assign(String s, Map<String, String> names, Map<String, Integer> per) {
        Matcher mm = VAR.matcher(s);
        while (mm.find()) {
            if (names.containsKey(mm.group())) continue;
            int k = per.merge(mm.group(1), 1, Integer::sum);
            names.put(mm.group(), "$" + mm.group(1) + "#" + k);
        }
    }

    private static void collectVars(Node n, Map<String, List<String>> byBase) {
        List<String> texts = new ArrayList<>(n.decls);
        if (n.body != null) texts.add(n.body);
        for (String t : texts) {
            Matcher mm = VAR.matcher(t);
            while (mm.find()) {
                List<String> l = byBase.computeIfAbsent(mm.group(1), k -> new ArrayList<>());
                if (!l.contains(mm.group())) l.add(mm.group());
            }
        }
        for (Node k : n.kids) collectVars(k, byBase);
    }

    private static long fact(int n) { long f = 1; for (int i = 2; i <= n; i++) f *= i; return f; }

    private static List<List<String>> perms(List<String> l) {
        List<List<String>> out = new ArrayList<>();
        if (l.size() <= 1) { out.add(new ArrayList<>(l)); return out; }
        for (int i = 0; i < l.size(); i++) {
            List<String> rest = new ArrayList<>(l);
            String h = rest.remove(i);
            for (List<String> p : perms(rest)) { p.add(0, h); out.add(p); }
        }
        return out;
    }

    private static String abstractVars(String s, Map<String, String> names) {
        Matcher mm = VAR.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (mm.find()) {
            String rep = names == null ? "\\$" + mm.group(1) : Matcher.quoteReplacement(names.getOrDefault(mm.group(), "$" + mm.group(1) + "?"));
            mm.appendReplacement(sb, rep);
        }
        mm.appendTail(sb);
        return sb.toString();
    }

    private static String leafBody(Node n, Map<String, String> names) {
        String b = abstractVars(n.body, names);
        Matcher c = CALL.matcher(b);
        if (c.matches() && (c.group(1).equals("eq") || c.group(1).equals("ne"))) {
            List<String> a = args(c.group(2));
            if (a.size() == 2 && !literal(a.get(0)) && !literal(a.get(1)) && a.get(0).compareTo(a.get(1)) > 0) b = c.group(1) + "(" + a.get(1) + ", " + a.get(0) + ")";
        }
        return (n.neg ? "not " : "") + b;
    }

    private static String render(Node n, Map<String, String> names) {
        StringBuilder sb = new StringBuilder();
        if (n.label == null) {
            if (!n.decls.isEmpty() && n.neg && !n.outerDecl) return "not{new[" + String.join("; ", sortedDecls(n, names)) + "] " + leafBody(n, names).substring(4) + "}";
            if (!n.decls.isEmpty()) sb.append("new[").append(String.join("; ", sortedDecls(n, names))).append("] ");
            return sb.append(leafBody(n, names)).toString();
        }
        sb.append(n.label).append('{');
        if (!n.decls.isEmpty()) sb.append("new[").append(String.join("; ", sortedDecls(n, names))).append("] ");
        List<String> ks = new ArrayList<>();
        for (Node k : n.kids) ks.add(render(k, names));
        sb.append(String.join(" ; ", ks)).append('}');
        return sb.toString();
    }

    private static List<String> sortedDecls(Node n, Map<String, String> names) {
        List<String> ds = new ArrayList<>();
        for (String d : n.decls) ds.add(abstractVars(d, names));
        ds.sort(null);
        return ds;
    }

    private static void sortTree(Node n, Map<String, String> names) {
        for (Node k : n.kids) sortTree(k, names);
        if (n.label != null && !n.ordered) n.kids.sort((a, b) -> render(a, names).compareTo(render(b, names)));
    }

    static String sha(String s) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
