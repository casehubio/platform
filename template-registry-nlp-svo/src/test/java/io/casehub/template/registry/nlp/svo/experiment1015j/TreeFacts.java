package io.casehub.template.registry.nlp.svo.experiment1015j;

import io.casehub.template.registry.nlp.svo.experiment1015j.B.M;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * THROWAWAY (#1015 round 11): what a final tree contains, read from the normalised tree string alone (the FP fingerprint's
 * {@code norm}, the same for every layer: L0, L1, L2, the round 9 stages and ASM). Used by CONS (Cons) and by the FIX tree checks
 * (Guard). Nothing here looks at how the tree was produced.
 * <p>
 * The tree language: groups {@code all of{...}}, {@code none of{...}}, {@code not{new[...] ...}}, {@code any of{...}}; declarations
 * {@code new[$x#1; $y#1 in <path>]}; clauses separated by {@code " ; "}, optionally prefixed {@code not }; calls
 * {@code f(arg, arg)}; paths {@code $var#n.prop.prop[filter] . prop by prop}; inverse navigation {@code orders(customer=$c#1)};
 * literals {@code $500}, {@code 5}, {@code 90 day}, {@code "text"}, enum values {@code 'overdue'}.
 */
final class TreeFacts {

    /** one comparison-like clause: function, raw argument texts. */
    record Cmp(String f, List<String> args) {}

    final M m;
    final String norm;
    /** declared things: var -> type; declared at the top level (not inside a negation group). */
    final Map<String, String> varType = new LinkedHashMap<>();
    final Set<String> topVars = new LinkedHashSet<>();
    /** every type that occurs (declared, navigated to, counted, inverse-navigated). */
    final Set<String> types = new LinkedHashSet<>();
    /** (owner or null, property phrase) for every property used; relation keys "Owner.prop". */
    final List<String[]> props = new ArrayList<>();
    final Set<String> rels = new LinkedHashSet<>();
    /** (owner or null, property, value) for every enum / yes-no value used. */
    final List<String[]> values = new ArrayList<>();
    /** literals, normalised: $1000, 5, 90 day, "text". */
    final List<String> lits = new ArrayList<>();
    /** literals that are the right side of a count comparison (counts are integers: n and n+1 may express the same bound). */
    final List<String> countLits = new ArrayList<>();
    final Set<String> names = new LinkedHashSet<>();
    /** hard logical tokens (see Cons) and soft presence marks. */
    final List<String> toks = new ArrayList<>();
    final Set<String> soft = new LinkedHashSet<>();
    final Set<String> events = new LinkedHashSet<>();
    final List<Cmp> cmps = new ArrayList<>();
    /** per declared var: its name and the enum values said of it directly (`$pet#1.kind = 'dog'`). */
    final Map<String, String> varName = new LinkedHashMap<>();
    final Map<String, Set<String>> varValues = new LinkedHashMap<>();
    final List<String> problems = new ArrayList<>();
    /** clauses `count(...) >= 1` (existence of a counted thing). */
    int exists1;

    private TreeFacts(M m, String norm) { this.m = m; this.norm = norm; }

    static TreeFacts of(M m, String norm) {
        TreeFacts t = new TreeFacts(m, norm);
        try { t.block(norm, false); } catch (RuntimeException e) { t.problems.add("tree not read: " + e.getMessage()); }
        return t;
    }

    // ------------------------------------------------------------------ model helpers

    String typeOfBase(String base) {
        String w = base.replace('_', ' ');
        String t = m.typeWords.get(w);
        if (t != null) return t;
        for (String ty : m.props.keySet()) if (ty.equalsIgnoreCase(w) || ty.replace(" ", "").equalsIgnoreCase(base.replace("_", ""))) return ty;
        return null;
    }

    String typeOfPlural(String w) {
        String p = w.replace('_', ' ');
        String t = m.typePlurals.get(p);
        if (t != null) return t;
        return typeOfBase(w.endsWith("s") ? w.substring(0, w.length() - 1) : w);
    }

    String[] prop(String owner, String phrase) {
        if (owner == null) return null;
        Map<String, String[]> ps = m.props.get(owner);
        return ps == null ? null : ps.get(phrase);
    }

    // ------------------------------------------------------------------ groups, declarations, clauses

    private static int close(String s, int open, char o, char c) {
        int d = 0;
        boolean q1 = false, q2 = false;
        for (int i = open; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\'' && !q2) q1 = !q1;
            else if (ch == '"' && !q1) q2 = !q2;
            if (q1 || q2) continue;
            if (ch == o) d++;
            else if (ch == c) { d--; if (d == 0) return i; }
        }
        throw new IllegalStateException("unbalanced " + o + " at " + open);
    }

    private static final java.util.regex.Pattern LABEL = java.util.regex.Pattern.compile("^(all of|none of|not|any of|exactly one of|at least \\d+ of|at most \\d+ of|in order[^{]*)\\{");

    private void block(String s, boolean neg) {
        int i = 0, n = s.length();
        while (i < n) {
            char ch = s.charAt(i);
            if (ch == ' ' || ch == ';') { i++; continue; }
            var mm = LABEL.matcher(s.substring(i));
            if (mm.find()) {
                String label = mm.group(1);
                int open = i + mm.end() - 1, cl = close(s, open, '{', '}');
                boolean ng = neg;
                switch (label) {
                    case "all of" -> { }
                    case "none of", "not" -> { toks.add("NEG"); ng = true; }
                    case "any of" -> { toks.add("ANYOF"); ng = true; }
                    default -> { toks.add("GROUP:" + label); ng = true; }
                }
                block(s.substring(open + 1, cl), ng);
                i = cl + 1;
                continue;
            }
            if (s.startsWith("new[", i)) {
                int cl = close(s, i + 3, '[', ']');
                for (String d : splitTop(s.substring(i + 4, cl), ';')) decl(d.trim(), neg);
                i = cl + 1;
                continue;
            }
            // a clause: up to the next top-level " ; " or the end
            int j = i, dp = 0;
            boolean q1 = false, q2 = false;
            while (j < n) {
                char c = s.charAt(j);
                if (c == '\'' && !q2) q1 = !q1;
                else if (c == '"' && !q1) q2 = !q2;
                else if (!q1 && !q2) {
                    if (c == '(' || c == '[' || c == '{') dp++;
                    else if (c == ')' || c == ']' || c == '}') dp--;
                    else if (c == ';' && dp == 0) break;
                }
                j++;
            }
            clause(s.substring(i, j).trim(), neg);
            i = j + 1;
        }
    }

    static List<String> splitTop(String s, char sep) {
        List<String> out = new ArrayList<>();
        int d = 0, last = 0;
        boolean q1 = false, q2 = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\'' && !q2) q1 = !q1;
            else if (ch == '"' && !q1) q2 = !q2;
            if (q1 || q2) continue;
            if (ch == '(' || ch == '[' || ch == '{') d++;
            else if (ch == ')' || ch == ']' || ch == '}') d--;
            else if (ch == sep && d == 0) { out.add(s.substring(last, i).trim()); last = i + 1; }
        }
        if (!s.substring(last).isBlank()) out.add(s.substring(last).trim());
        return out;
    }

    private void decl(String d, boolean neg) {
        if (d.isEmpty()) return;
        int in = d.indexOf(" in ");
        String v = (in < 0 ? d : d.substring(0, in)).trim();
        Ex e = new Ex(v);
        Node vn = e.expr();
        if (vn.var != null) {
            varType.put(vn.var, vn.type);
            if (!neg) topVars.add(vn.var);
        }
        if (in >= 0) {
            Node path = new Ex(d.substring(in + 4).trim()).expr();
            if (vn.type != null && path.type != null && !vn.type.equals(path.type)) problems.add("declared type differs from its path: " + d);
        }
    }

    private static final Set<String> CMPF = Set.of("gt", "lt", "ge", "le", "before", "after", "on_or_before", "on_or_after");

    private void clause(String c, boolean neg) {
        if (c.isEmpty()) return;
        boolean not = false;
        if (c.startsWith("not ")) { not = true; c = c.substring(4).trim(); }
        if (c.startsWith("new[")) {   // a clause with its own declaration (not{new[...] ...} is handled as a group)
            int cl = close(c, 3, '[', ']');
            for (String d : splitTop(c.substring(4, cl), ';')) decl(d.trim(), neg || not);
            c = c.substring(cl + 1).trim();
        }
        Node x = new Ex(c).expr();
        if (x.fname == null) { problems.add("clause not read: " + c); return; }
        String f = x.fname;
        List<Node> a = x.args;
        if (CMPF.contains(f) && a.size() == 2) {
            cmps.add(new Cmp(f, List.of(a.get(0).raw, a.get(1).raw)));
            if (a.get(0).count && a.get(1).lit != null) {
                // `count >= 1` is existence (`has had an X in the last 30 days`, `has at least one X`, `the number of X is not 0`): optional on the text side
                if (f.equals("ge") && "1".equals(a.get(1).lit)) { lits.remove("1"); soft.add("EXISTS"); exists1++; }
                else {
                    toks.add(f.equals("gt") || f.equals("ge") ? "CUP" : "CDOWN");
                    if (a.get(1).lit != null) countLits.add(a.get(1).lit);
                }
            } else if (a.get(0).lit != null || a.get(1).lit != null) toks.add(f.toUpperCase());
            else toks.add(switch (f) { case "gt", "lt" -> "C_S"; case "ge", "le" -> "C_W"; case "before", "after" -> "T_S"; default -> "T_W"; });
            if (not) toks.add("NEG");
            return;
        }
        switch (f) {
            case "eq", "ne", "same", "different" -> {
                if (a.size() != 2) { problems.add("clause not read: " + c); return; }
                cmps.add(new Cmp(f, List.of(a.get(0).raw, a.get(1).raw)));
                boolean ne = f.equals("ne") || f.equals("different") || not;
                if (ne) toks.add("NE");
                Node l = a.get(0), r = a.get(1);
                if (r.enumv != null) {
                    soft.add("EQ");
                    values.add(new String[] {l.owner, l.prop, r.enumv});
                    if (l.var != null && l.depth == 1 && !ne) varValues.computeIfAbsent(l.var, k -> new LinkedHashSet<>()).add(r.enumv);
                } else if (r.quoted != null && l.prop != null && l.owner != null && l.prop.equals(m.naming.get(l.owner))) {
                    lits.remove("\"" + r.quoted + "\"");
                    names.add(r.quoted);
                    if (l.var != null && l.depth == 1) varName.put(l.var, r.quoted);
                } else if (l.count && r.lit != null) { soft.add("EQ"); countLits.add(r.lit); }
                else if (r.lit == null && r.quoted == null && l.lit == null) soft.add("EQPATH");
                else soft.add("EQ");
            }
            case "between" -> toks.add("BETWEEN");
            case "within_last" -> toks.add("LAST");
            case "within_next" -> toks.add("NEXT");
            case "more_than_ago" -> { toks.add("GT"); toks.add("AGO"); }
            case "more_than_away" -> { toks.add("GT"); toks.add("AWAY"); }
            case "within_after" -> { toks.add("WITHIN"); toks.add("AFTER"); }
            case "within_before" -> { toks.add("WITHIN"); toks.add("BEFORE"); }
            case "none" -> { toks.add("NEG"); soft.add("COUNT"); soft.add("EQ"); }
            case "becomes" -> toks.add("BECOMES");
            case "rises_above" -> toks.add("RISE");
            case "drops_below" -> toks.add("DROP");
            case "event" -> { if (!a.isEmpty() && a.get(0).type != null) events.add(a.get(0).type); }
            case "has", "exists" -> { }
            case "is" -> { if (not) toks.add("NE"); return; }
            default -> toks.add("F:" + f);
        }
        if (not && !f.equals("eq") && !f.equals("ne")) toks.add("NEG");
    }

    // ------------------------------------------------------------------ expressions

    /** a parsed expression: its type (a model type when it denotes things), or the property it ends in. */
    static final class Node {
        String raw, type, owner, prop, var, lit, quoted, enumv, fname;
        int depth;
        boolean count;
        List<Node> args = new ArrayList<>();
    }

    private final class Ex {
        final String s;
        int i;

        Ex(String s) { this.s = s; }

        boolean at(String p) { return s.startsWith(p, i); }

        String ident() {
            int j = i;
            // property names may contain a hyphen (`drop-off_branch`)
            while (j < s.length() && (Character.isLetterOrDigit(s.charAt(j)) || s.charAt(j) == '_' || (s.charAt(j) == '-' && j + 1 < s.length() && Character.isLetter(s.charAt(j + 1))))) j++;
            String r = s.substring(i, j);
            i = j;
            return r;
        }

        Node expr() {
            int st = i;
            Node n = primary();
            postfix(n);
            n.raw = s.substring(st, i).trim();
            return n;
        }

        Node primary() {
            Node n = new Node();
            while (i < s.length() && s.charAt(i) == ' ') i++;
            if (i >= s.length()) return n;
            char c = s.charAt(i);
            if (c == '$' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1))) {
                int j = i + 1;
                while (j < s.length() && (Character.isDigit(s.charAt(j)) || (s.charAt(j) == '.' && j + 1 < s.length() && Character.isDigit(s.charAt(j + 1))))) j++;
                n.lit = Cons.normMoney(s.substring(i, j));
                lits.add(n.lit);
                i = j;
                return n;
            }
            if (c == '$') {
                int j = i + 1;
                while (j < s.length() && (Character.isLetterOrDigit(s.charAt(j)) || s.charAt(j) == '_' || s.charAt(j) == '#')) j++;
                n.var = s.substring(i, j);
                String base = n.var.substring(1).replaceAll("#\\d+$", "").replaceAll("_[A-Z]$", "");
                n.type = typeOfBase(base);
                if (n.type == null) problems.add("unknown type of " + n.var);
                else types.add(n.type);
                i = j;
                return n;
            }
            if (c == '\'') { int j = s.indexOf('\'', i + 1); n.enumv = s.substring(i + 1, j); i = j + 1; return n; }
            if (c == '"') { int j = s.indexOf('"', i + 1); n.quoted = s.substring(i + 1, j); lits.add("\"" + n.quoted + "\""); i = j + 1; return n; }
            if (Character.isDigit(c) || (c == '-' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1)))) {
                int j = i + 1;
                while (j < s.length() && (Character.isDigit(s.charAt(j)) || (s.charAt(j) == '.' && j + 1 < s.length() && Character.isDigit(s.charAt(j + 1))) || s.charAt(j) == '%')) j++;
                String num = s.substring(i, j);
                i = j;
                if (i < s.length() && s.charAt(i) == ' ') {
                    int k = i + 1, e = k;
                    while (e < s.length() && Character.isLetter(s.charAt(e))) e++;
                    String u = s.substring(k, e);
                    if (Lx.UNITS.contains(u) || Lx.UNITS.contains(u + "s")) { n.lit = Cons.normDur(num, u); lits.add(n.lit); i = e; return n; }
                }
                n.lit = num.endsWith("%") ? num : Cons.normNum(num);
                lits.add(n.lit);
                return n;
            }
            if (Character.isLetter(c)) {
                String id = ident();
                if (at("(")) {
                    i++;
                    // inverse navigation: orders(customer=$customer#1)
                    int save = i;
                    String f2 = ident();
                    if (!f2.isEmpty() && at("=")) {
                        i++;
                        Node inner = expr();
                        if (at(")")) i++;
                        String el = typeOfPlural(id);
                        n.type = el;
                        if (el != null) {
                            types.add(el);
                            String ph = f2.replace('_', ' ');
                            props.add(new String[] {el, ph});
                            String[] pk = prop(el, ph);
                            if (pk != null && (pk[0].equals("ENTITY") || pk[0].equals("LIST"))) rels.add(el + "." + ph);
                            else problems.add("inverse navigation over a non-relation: " + id + "(" + f2 + "=)");
                        } else problems.add("unknown collection " + id);
                        return n;
                    }
                    i = save;
                    n.fname = id;
                    while (i < s.length() && !at(")")) {
                        n.args.add(expr());
                        while (i < s.length() && s.charAt(i) == ' ') i++;
                        if (at(",")) i++;
                        else if (!at(")")) { problems.add("argument not read in " + s); i = s.length(); }
                    }
                    if (at(")")) i++;
                    Node a0 = n.args.isEmpty() ? null : n.args.get(0);
                    switch (id) {
                        case "count" -> { n.count = true; soft.add("COUNT"); }
                        case "sum" -> toks.add("SUM");
                        case "avg", "average" -> toks.add("AVG");
                        case "max", "max_by" -> { toks.add("MAX"); if (a0 != null) n.type = a0.type; }
                        case "min", "min_by" -> { toks.add("MIN"); if (a0 != null) n.type = a0.type; }
                        case "latest" -> { toks.add("LATEST"); if (a0 != null) n.type = a0.type; }
                        case "earliest" -> { toks.add("EARLIEST"); if (a0 != null) n.type = a0.type; }
                        default -> { if (a0 != null && (id.equals("is") || id.equals("becomes") || id.equals("event") || id.equals("none") || id.equals("exists"))) n.type = a0.type; }
                    }
                    return n;
                }
                n.raw = id;
                return n;
            }
            problems.add("unexpected `" + c + "` in " + s);
            i = s.length();
            return n;
        }

        void postfix(Node n) {
            while (i < s.length()) {
                if (at(".") && i + 1 < s.length() && Character.isLetter(s.charAt(i + 1))) { i++; step(n, ident()); continue; }
                if (at(" . ")) { i += 3; step(n, ident()); continue; }
                if (at(" by ")) { i += 4; String p = ident().replace('_', ' '); props.add(new String[] {n.type, p}); continue; }
                if (at("[")) {
                    int cl = close(s, i, '[', ']');
                    filter(n.type, s.substring(i + 1, cl).trim());
                    i = cl + 1;
                    continue;
                }
                break;
            }
        }

        void step(Node n, String id) {
            String ph = id.replace('_', ' ');
            String owner = n.type;
            props.add(new String[] {owner, ph});
            String[] pk = prop(owner, ph);
            n.depth++;
            if (pk != null && (pk[0].equals("ENTITY") || pk[0].equals("LIST"))) {
                rels.add(owner + "." + ph);
                n.type = pk[1];
                if (n.type != null) types.add(n.type);
                n.owner = owner; n.prop = ph;
                return;
            }
            if (owner != null && pk == null) problems.add("unknown property " + owner + "." + ph);
            n.owner = owner; n.prop = ph; n.type = null;
        }

        void filter(String type, String f) {
            var eq = java.util.regex.Pattern.compile("^([a-z_]+)=(.+)$").matcher(f);
            if (eq.matches()) {
                String p = eq.group(1).replace('_', ' '), v = eq.group(2).trim();
                props.add(new String[] {type, p});
                if (v.startsWith("\"")) lits.add(v);
                else values.add(new String[] {type, p, v.replace("'", "")});
                return;
            }
            if (f.matches("^[a-z_]+$")) { String p = f.replace('_', ' '); props.add(new String[] {type, p}); values.add(new String[] {type, p, "yes"}); return; }
            var op = java.util.regex.Pattern.compile("^([a-z_]+) (gt|lt|ge|le) (.+)$").matcher(f);
            if (op.matches()) {
                props.add(new String[] {type, op.group(1).replace('_', ' ')});
                toks.add(op.group(2).toUpperCase());
                new Ex(op.group(3)).expr();
                return;
            }
            var w = java.util.regex.Pattern.compile("^([a-z_]+) within (last|next) (.+)$").matcher(f);
            if (w.matches()) {
                props.add(new String[] {type, w.group(1).replace('_', ' ')});
                toks.add(w.group(2).equals("last") ? "LAST" : "NEXT");
                new Ex(w.group(3)).expr();
                return;
            }
            problems.add("filter not read: [" + f + "]");
            toks.add("FILTER?");
        }
    }
}
