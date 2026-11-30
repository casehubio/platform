package io.casehub.template.registry.nlp.svo.experiment1015g;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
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
 * THROWAWAY experiment (#1015 round 8): tree fingerprint of the condition part of a checked rule.
 * <ul>
 * <li>Only the condition tree counts: the "Rule:" line, the "fires when matched" line and the "then" section are dropped.</li>
 * <li>Variables are renamed canonically: labels, counters and "_other" suffixes are removed ($person_M, $person2 -> $person),
 * then numbered by first appearance in the sorted tree ($person#1, $person#2).</li>
 * <li>Introductions ("new $x ... | ") of the items of an all-of group are hoisted into the group's declaration set, so where a
 * thing is introduced inside an all-of does not matter; an "exists($x)" clause whose $x is used by another clause is dropped
 * (so "there is a customer / the customer is suspended" = "a customer is suspended").</li>
 * <li>Children of all of / any of / none of / exactly one of / at least N of are sorted; "in order" keeps its order.</li>
 * </ul>
 * The fingerprint is "fp:" + the first 12 hex digits of SHA-256 over the normalised string.
 */
final class Fp {

    private static final Pattern VAR = Pattern.compile("\\$([a-z][a-z0-9_]*?)(_[A-Z]|_other|\\d+)?\\b");

    static final class Node {
        String label;           // group keyword, or null for a leaf
        String body;            // leaf body (with "not " kept)
        final Set<String> decls = new LinkedHashSet<>();
        final List<Node> kids = new ArrayList<>();
        boolean ordered;
    }

    record Out(String fp, String norm) {}

    /** null if the tree has no condition part. */
    static Out of(String tree) {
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
        Set<String> used = new HashSet2();
        collectUse(root, used);
        prune(root, used);
        hoist(root);
        String abs = render(root, null);
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, Integer> per = new HashMap<>();
        sortTree(root, null);
        number(root, names, per);
        sortTree(root, names);
        String norm = render(root, names);
        return new Out("fp:" + sha(norm).substring(0, 12), norm.isEmpty() ? abs : norm);
    }

    /** a set that remembers multiplicity: a variable used twice ("exists" plus another clause) is "used elsewhere". */
    private static final class HashSet2 extends LinkedHashSet<String> {}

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

    private static void splitDecl(Node n) {
        String b = n.body;
        String neg = "";
        if (b.startsWith("not ")) { neg = "not "; b = b.substring(4); }
        if (b.startsWith("new ")) {
            int bar = b.indexOf(" | ");
            if (bar > 0) {
                for (String d : b.substring(4, bar).split(", (?=\\$)")) n.decls.add(d.trim());
                b = b.substring(bar + 3);
            }
        }
        // one tree form per meaning: "is($x[status=overdue])" (state word as modifier) = "eq($x.status, 'overdue')"
        Matcher st = IS_STATE.matcher(b);
        if (st.matches()) b = "eq(" + st.group(1) + "." + st.group(2) + ", '" + st.group(3) + "')";
        if (neg.equals("not ") && b.startsWith("eq(")) { b = "ne(" + b.substring(3); neg = ""; }
        n.body = neg + b;
    }

    private static final Pattern IS_STATE = Pattern.compile("^is\\((\\$[A-Za-z0-9_]+)\\[([a-z_]+)=([a-z_ ]+)]\\)$");

    /** counts uses of each abstracted variable in leaf bodies and declaration constraints; "exists($x)" bodies are not counted. */
    private static void collectUse(Node n, Set<String> used) {
        if (n.label == null) {
            if (!n.body.matches("exists\\(\\$[A-Za-z0-9_]+\\)")) addVars(n.body, used);
            for (String d : n.decls) { int sp = d.indexOf(' '); if (sp > 0) addVars(d.substring(sp), used); }
        }
        for (Node k : n.kids) collectUse(k, used);
    }

    private static void addVars(String s, Set<String> used) {
        Matcher mm = Pattern.compile("\\$[A-Za-z][A-Za-z0-9_]*").matcher(s);
        while (mm.find()) used.add(mm.group());
    }

    private static void prune(Node n, Set<String> used) {
        List<Node> keep = new ArrayList<>();
        for (Node k : n.kids) {
            prune(k, used);
            Matcher ex = Pattern.compile("^exists\\((\\$[A-Za-z0-9_]+)\\)$").matcher(k.label == null ? k.body : "");
            if (ex.matches() && used.contains(ex.group(1)) && n.label != null && n.label.startsWith("all of")) {
                // keep the declaration in the group, drop the clause
                n.decls.addAll(k.decls);
                continue;
            }
            keep.add(k);
        }
        n.kids.clear();
        n.kids.addAll(keep);
    }

    private static void hoist(Node n) {
        for (Node k : n.kids) hoist(k);
        if (n.label != null && n.label.startsWith("all of") && !n.label.contains("any order")) {
            for (Node k : n.kids) if (k.label == null && !k.body.startsWith("not ")) { n.decls.addAll(k.decls); k.decls.clear(); }
        }
    }

    private static String abstractVars(String s, Map<String, String> names) {
        Matcher mm = VAR.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (mm.find()) {
            String full = mm.group();
            String rep = names == null ? "\\$" + mm.group(1) : Matcher.quoteReplacement(names.getOrDefault(full, "$" + mm.group(1) + "?"));
            mm.appendReplacement(sb, rep);
        }
        mm.appendTail(sb);
        return sb.toString();
    }

    private static String render(Node n, Map<String, String> names) {
        StringBuilder sb = new StringBuilder();
        if (n.label == null) {
            if (!n.decls.isEmpty()) sb.append("new[").append(String.join("; ", sortedDecls(n, names))).append("] ");
            return sb.append(abstractVars(n.body, names)).toString();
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

    /** numbers variables by first appearance: declarations of a node (sorted by abstract text), then its children in order. */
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

    static Set<String> sorted(Set<String> s) { return new TreeSet<>(s); }
}
