package io.casehub.platform.subscription.engine.experiment1015h;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * THROWAWAY experiment (#1015 round 9): compiles the typed tree of ONE clause about ONE root thing (the checker's tree
 * text, as written by experiment1015r9expr.Experiment1015r9TreesTest in template-registry-nlp-svo) to a subscription-filter expression, for MVEL or JQ.
 *
 * Consumer context (subscriptions): the root thing is the event object; the filter sees the flat map that
 * SubscriptionEngine.extractProperties builds from the root's zero-arg methods, so a root member is a top-level key and
 * the root itself is not addressable. Related things are reached by navigation from those keys.
 *
 * The "descriptor" here is derived by reflection from the Java model (record components): member identity in the tree
 * (snake case, e.g. credit_score) -> Java member name (creditScore), value kind, element type of lists, enum constants.
 */
final class TreeCompiler {

    enum Target { MVEL, JQ }

    /** clause kinds the subscription context cannot express; the message says why. */
    static final class Unsupported extends RuntimeException {
        Unsupported(String m) { super(m); }
    }

    // ================================================================== tree

    sealed interface N permits Call, PathN, Member, Proj, By, Money, Num, Str, Word, Dur, Mul, Global {}
    record Call(String fn, List<N> args) implements N {}
    record PathN(String var, List<String> members, String filter) implements N {}
    record Member(N base, String member) implements N {}
    record Proj(N coll, String prop) implements N {}
    record By(N coll, String prop) implements N {}
    record Money(String v) implements N {}
    record Num(String v) implements N {}
    record Str(String v) implements N {}
    record Word(String v) implements N {}
    record Dur(long n, String unit) implements N {}
    record Mul(String k, N e) implements N {}
    record Global(String plural, String filter) implements N {}

    record Decl(String var, String source) {}
    record Line(List<Decl> decls, N expr) {}

    /** the condition lines of a checker tree (between "all of" and "then"). */
    static List<Line> lines(String treeText) {
        List<Line> out = new ArrayList<>();
        boolean in = false;
        for (String raw : treeText.split(" ⏎ ")) {
            String t = raw.strip();
            if (t.equals("all of")) { in = true; continue; }
            if (t.equals("then")) break;
            if (!in || t.isEmpty()) continue;
            List<Decl> decls = new ArrayList<>();
            if (t.startsWith("new ")) {
                int bar = t.indexOf(" | ");
                for (String d : t.substring(4, bar).split(", (?=\\$)")) {
                    int k = d.indexOf(" in ");
                    decls.add(k < 0 ? new Decl(d.strip(), null) : new Decl(d.substring(0, k).strip(), d.substring(k + 4).strip()));
                }
                t = t.substring(bar + 3);
            }
            out.add(new Line(decls, new Parser(t).all()));
        }
        return out;
    }

    static final class Parser {
        final String s;
        int i;
        Parser(String s) { this.s = s; }

        N all() { N n = expr(); ws(); if (i != s.length()) throw new IllegalStateException("trailing: " + s.substring(i) + " in " + s); return n; }

        void ws() { while (i < s.length() && s.charAt(i) == ' ') i++; }
        boolean at(String p) { return s.startsWith(p, i); }
        String ident() { int b = i; while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_' || s.charAt(i) == '#')) i++; return s.substring(b, i); }
        String bracket() { int depth = 0, b = i; do { if (s.charAt(i) == '[') depth++; if (s.charAt(i) == ']') depth--; i++; } while (depth > 0); return s.substring(b + 1, i - 1); }

        /** expression with the postfix forms that appear inside aggregate arguments: "<coll> . <prop>", "<coll> by <prop>". */
        N expr() {
            N n = prim();
            ws();
            if (at(". ")) { i += 2; return new Proj(n, ident()); }
            if (at("by ")) { i += 3; return new By(n, ident()); }
            return n;
        }

        N prim() {
            ws();
            if (at("not ")) { i += 4; return new Call("not", List.of(prim())); }
            char c = s.charAt(i);
            if (c == '$' && Character.isDigit(s.charAt(i + 1))) { i++; int b = i; while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1)))) i++; return new Money(s.substring(b, i)); }
            if (c == '$') {
                i++;
                String var = ident();
                List<String> ms = new ArrayList<>();
                while (at(".") && !at(". ")) { i++; ms.add(ident()); }
                String f = at("[") ? bracket() : null;
                return new PathN(var, ms, f);
            }
            if (Character.isDigit(c)) {
                int b = i;
                while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
                String num = s.substring(b, i);
                if (at(" * ")) { i += 3; return new Mul(num, prim()); }
                if (at(" ") && i + 1 < s.length() && Character.isLetter(s.charAt(i + 1))) { int save = i; i++; String u = ident(); if (u.matches("(second|minute|hour|day|week|month|year)s?")) return new Dur(Long.parseLong(num), u.replaceAll("s$", "")); i = save; }
                return new Num(num);
            }
            if (c == '"') { int e = s.indexOf('"', i + 1); String v = s.substring(i + 1, e); i = e + 1; return new Str(v); }
            if (c == '\'') { int e = s.indexOf('\'', i + 1); String v = s.substring(i + 1, e); i = e + 1; return new Word(v); }
            String id = ident();
            if (id.startsWith("all_")) { String f = at("[") ? bracket() : null; return new Global(id.substring(4), f); }
            if (!at("(")) return new Word(id);
            i++;
            List<N> args = new ArrayList<>();
            ws();
            while (!at(")")) { args.add(expr()); ws(); if (at(",")) i++; ws(); }
            i++;
            N n = new Call(id, args);
            while (at(".") && !at(". ")) { i++; n = new Member(n, ident()); }
            return n;
        }
    }

    // ================================================================== descriptor (reflection over the Java model)

    enum Kind { INT, MONEY, TEXT, ENUM, BOOL, DATE, ENTITY, LIST }

    record Ty(Kind kind, Class<?> cls) {
        boolean ordered() { return kind == Kind.INT || kind == Kind.MONEY; }
    }

    static final Map<String, Class<?>> TYPES = new LinkedHashMap<>();
    static {
        TYPES.put("customer", Billing.Customer.class);
        TYPES.put("invoice", Billing.Invoice.class);
        TYPES.put("payment", Billing.Payment.class);
        TYPES.put("order", Billing.Order.class);
        TYPES.put("product", Billing.Product.class);
    }

    record Mem(String java, Ty ty) {}

    static Mem member(Class<?> owner, String snake) {
        for (RecordComponent rc : owner.getRecordComponents())
            if (rc.getName().equalsIgnoreCase(snake.replace("_", ""))) return new Mem(rc.getName(), ty(rc.getGenericType()));
        throw new Unsupported("descriptor: " + owner.getSimpleName() + " has no member '" + snake + "'");
    }

    static Ty ty(Type t) {
        if (t instanceof ParameterizedType p && p.getRawType() == List.class) return new Ty(Kind.LIST, (Class<?>) p.getActualTypeArguments()[0]);
        Class<?> c = (Class<?>) t;
        if (c == int.class || c == long.class || c == Integer.class || c == Long.class) return new Ty(Kind.INT, c);
        if (c == BigDecimal.class) return new Ty(Kind.MONEY, c);
        if (c == String.class) return new Ty(Kind.TEXT, c);
        if (c == boolean.class || c == Boolean.class) return new Ty(Kind.BOOL, c);
        if (c == LocalDate.class) return new Ty(Kind.DATE, c);
        if (c.isEnum()) return new Ty(Kind.ENUM, c);
        if (c.isRecord()) return new Ty(Kind.ENTITY, c);
        throw new Unsupported("descriptor: unsupported Java type " + c);
    }

    static String enumConst(Class<?> e, String word) {
        for (Object k : e.getEnumConstants()) if (((Enum<?>) k).name().equalsIgnoreCase(word.replace(' ', '_'))) return ((Enum<?>) k).name();
        throw new Unsupported("descriptor: " + e.getSimpleName() + " has no value '" + word + "'");
    }

    static Class<?> typeOfVar(String var) {
        Class<?> c = TYPES.get(var.replaceAll("[#0-9_].*$", ""));
        if (c == null) throw new Unsupported("unknown variable type: $" + var);
        return c;
    }

    // ================================================================== compiler

    /** compiled value: code, type, and the guard that must hold for the value to exist (null when always present). */
    record C(String code, Ty ty, String guard) {
        C(String code, Ty ty) { this(code, ty, null); }
    }

    final Target target;
    private final List<String> prelude = new ArrayList<>();
    private int tmp;
    private String rootVar;
    private Class<?> rootCls;
    private final Map<String, C> vars = new LinkedHashMap<>();

    TreeCompiler(Target target) { this.target = target; }

    static String compile(Target t, String treeText) { return new TreeCompiler(t).run(lines(treeText)); }

    String run(List<Line> ls) {
        List<String> conj = new ArrayList<>();
        for (Line l : ls) {
            for (Decl d : l.decls()) {
                if (d.source() == null) {
                    if (rootVar != null && !rootVar.equals(d.var())) throw new Unsupported("more than one root thing (" + rootVar + ", " + d.var() + ")");
                    rootVar = d.var();
                    rootCls = typeOfVar(d.var().substring(1));
                    vars.put(d.var(), new C(root(), new Ty(Kind.ENTITY, rootCls)));
                } else if (!d.source().startsWith("$")) {
                    throw new Unsupported("reverse relation '" + d.source() + "': the root " + rootCls.getSimpleName() + " has no member leading to it, so the related things are not in the event");
                } else {
                    vars.put(d.var(), null); // a thing introduced by HAS: compiled as existence in has()
                }
            }
            N e = l.expr();
            if (e instanceof Call c && c.fn().equals("exists") && c.args().get(0) instanceof PathN p && ("$" + p.var()).equals(rootVar)) continue; // the root is the event: always exists
            conj.add(bool(e, l));
        }
        String body = String.join(target == Target.MVEL ? " && " : " and ", conj);
        if (target == Target.JQ) return JQ_DEFS + body;
        if (prelude.isEmpty()) return body;
        return String.join(" ", prelude) + " return " + body + ";";
    }

    static final String JQ_DEFS = "def day: (.[0:10] + \"T00:00:00Z\" | fromdateiso8601 / 86400 | floor); def today: (now | todateiso8601 | day); ";

    String root() { return target == Target.MVEL ? "" : "."; }

    /** member access; root members are top-level keys of the flat map. */
    String acc(String base, String javaName) {
        if (target == Target.MVEL) return base.isEmpty() ? javaName : base + "." + javaName;
        return (base.equals(".") ? "" : base) + "." + javaName;
    }

    String fqn(Class<?> c) { return c.getCanonicalName(); }

    String and(String a, String b) { return a == null ? b : b == null ? a : target == Target.MVEL ? "(" + a + " && " + b + ")" : "(" + a + " and " + b + ")"; }

    // ------------------------------------------------------------------ boolean forms

    String bool(N e, Line line) {
        if (!(e instanceof Call c)) throw new Unsupported("not a condition: " + e);
        List<N> a = c.args();
        switch (c.fn()) {
            case "not": return neg(bool(a.get(0), line));
            case "gt": case "lt": case "ge": case "le": case "eq": case "ne": {
                C x = val(a.get(0));
                if (a.get(1) instanceof Word w) { // a state word compared with a state property
                    if (x.ty().kind() != Kind.ENUM) throw new Unsupported("word '" + w.v() + "' against " + x.ty());
                    String k = enumConst(x.ty().cls(), w.v());
                    return cmp(c.fn(), x, new C(target == Target.MVEL ? fqn(x.ty().cls()) + "." + k : "\"" + k + "\"", x.ty()));
                }
                return cmp(c.fn(), x, val(a.get(1)));
            }
            case "between": { C x = val(a.get(0)); return and(cmp("ge", x, val(a.get(1))), cmp("le", x, val(a.get(2)))); }
            case "is": { PathN p = (PathN) a.get(0); C thing = path(new PathN(p.var(), p.members(), null)); return and(thing.guard(), pred(p.filter(), thing.code(), thing.ty().cls())); }
            case "none": return coll(a.get(0), "none");
            case "some": return coll(a.get(0), "some");
            case "has": {
                String v = "$" + ((PathN) a.get(1)).var();
                for (Decl d : line.decls()) if (d.var().equals(v)) return coll(new Parser(d.source()).all(), "some");
                throw new Unsupported("has without declaration");
            }
            case "same": case "different": {
                C x = val(a.get(0)), y = val(a.get(1));
                String eq = target == Target.MVEL ? "java.util.Objects.equals(" + x.code() + ", " + y.code() + ")" : "(" + x.code() + " == " + y.code() + ")";
                return c.fn().equals("same") ? eq : neg(eq);
            }
            case "more_than_ago": case "within_last": case "within_next": case "more_than_away": return dateNow(c.fn(), val(a.get(0)), (Dur) a.get(1));
            case "before": case "after": case "on_or_before": case "on_or_after": case "same_day": return dateRel(c.fn(), val(a.get(0)), val(a.get(1)));
            case "within_of": case "within_after": case "within_before": case "more_than_after": case "more_than_before": return dateDist(c.fn(), val(a.get(0)), (Dur) a.get(1), val(a.get(2)));
            case "becomes": case "drops_below": case "rises_above":
                throw new Unsupported(c.fn() + ": a change needs the previous value; the filter sees only the event object's current state");
            default: throw new Unsupported("no compile rule for " + c.fn());
        }
    }

    String neg(String b) { return target == Target.MVEL ? "!(" + b + ")" : "(" + b + " | not)"; }

    static final Map<String, String> OPS = Map.of("gt", ">", "lt", "<", "ge", ">=", "le", "<=", "eq", "==", "ne", "!=");

    String cmp(String op, C x, C y) {
        String guard = and(x.guard(), y.guard());
        Kind k = x.ty().kind();
        String o = OPS.get(op);
        String body;
        if (target == Target.JQ) {
            if (k == Kind.TEXT || k == Kind.ENUM || k == Kind.BOOL) body = "(" + x.code() + " " + o + " " + y.code() + ")";
            else { body = "(" + x.code() + " " + o + " " + y.code() + ")"; if (!op.equals("eq") && !op.equals("ne")) guard = and(guard, "(" + x.code() + " != null)"); }
        } else if (k == Kind.MONEY) {
            body = x.code() + ".compareTo(" + y.code() + ") " + o + " 0";
        } else if (k == Kind.TEXT) {
            body = (op.equals("ne") ? "!" : "") + "java.util.Objects.equals(" + x.code() + ", " + y.code() + ")";
        } else {
            body = x.code() + " " + o + " " + y.code();
        }
        return guard == null ? body : and(guard, body);
    }

    // ------------------------------------------------------------------ values

    C val(N e) {
        if (e instanceof PathN p) return path(p);
        if (e instanceof Num n) return new C(n.v(), new Ty(Kind.INT, int.class));
        if (e instanceof Money m) return new C(target == Target.MVEL ? "new java.math.BigDecimal(\"" + m.v() + "\")" : m.v(), new Ty(Kind.MONEY, BigDecimal.class));
        if (e instanceof Str s) return new C("\"" + s.v() + "\"", new Ty(Kind.TEXT, String.class));
        if (e instanceof Mul m) {
            C x = val(m.e());
            if (x.ty().kind() == Kind.MONEY && target == Target.MVEL) return new C(x.code() + ".multiply(new java.math.BigDecimal(\"" + m.k() + "\"))", x.ty(), x.guard());
            return new C("(" + m.k() + " * " + x.code() + ")", x.ty(), x.guard());
        }
        if (e instanceof Member m) {
            C base = val(m.base());
            Mem mm = member(base.ty().cls(), m.member());
            return new C(acc(base.code(), mm.java()), mm.ty(), base.guard());
        }
        if (e instanceof Call c) return agg(c);
        throw new Unsupported("no value rule for " + e);
    }

    C path(PathN p) {
        C base = vars.get("$" + p.var());
        if (base == null) throw new Unsupported("$" + p.var() + " is not reachable from the root");
        String code = base.code();
        Ty t = base.ty();
        String guard = null;
        for (String m : p.members()) {
            if (t.kind() != Kind.ENTITY) throw new Unsupported("navigation through " + t);
            Mem mm = member(t.cls(), m);
            code = acc(code, mm.java());
            t = mm.ty();
        }
        if (p.filter() != null && t.kind() == Kind.ENTITY) return new C(code, t, pred(p.filter(), code, t.cls()));
        return new C(code, t, guard);
    }

    // ------------------------------------------------------------------ element predicates ([status=overdue], [vip], [date within last 90 day], [total gt $1000])

    String pred(String f, String el, Class<?> cls) {
        if (f == null) return null;
        String[] w = f.split(" ");
        if (f.contains("=") && w.length == 1) {
            String[] kv = f.split("=");
            Mem m = member(cls, kv[0]);
            if (m.ty().kind() != Kind.ENUM) throw new Unsupported("filter on " + m.ty());
            String k = enumConst(m.ty().cls(), kv[1]);
            return target == Target.MVEL ? acc(el, m.java()) + " == " + fqn(m.ty().cls()) + "." + k : "(" + acc(el, m.java()) + " == \"" + k + "\")";
        }
        if (w.length == 1) { Mem m = member(cls, f); return target == Target.MVEL ? acc(el, m.java()) : "(" + acc(el, m.java()) + " == true)"; }
        if (w.length == 5 && w[1].equals("within") && w[2].equals("last")) {
            Mem m = member(cls, w[0]);
            return dateNow("within_last", new C(acc(el, m.java()), m.ty()), new Dur(Long.parseLong(w[3]), w[4]));
        }
        if (w.length == 3 && OPS.containsKey(w[1])) {
            Mem m = member(cls, w[0]);
            N v = new Parser(w[2]).all();
            return cmp(w[1], new C(acc(el, m.java()), m.ty()), val(v));
        }
        throw new Unsupported("filter form not compiled: [" + f + "]");
    }

    // ------------------------------------------------------------------ collections

    record Coll(String code, Class<?> elem, String filter) {}

    Coll collOf(N e) {
        if (e instanceof Global g) throw new Unsupported("all " + g.plural() + ": a quantity over every instance of a type; the filter sees one event object");
        if (!(e instanceof PathN p)) throw new Unsupported("collection form " + e);
        C c = path(new PathN(p.var(), p.members(), null));
        if (c.ty().kind() != Kind.LIST) throw new Unsupported("not a collection: " + c.ty());
        return new Coll(c.code(), c.ty().cls(), p.filter());
    }

    /** lambda / select element expression for a collection element. */
    String elemVar(Class<?> cls, String x) { return target == Target.MVEL ? "((" + fqn(cls) + ") " + x + ")" : "."; }

    String selected(Coll c) {
        if (target == Target.JQ) {
            String p = pred(c.filter(), ".", c.elem());
            return "[" + c.code() + "[]?" + (p == null ? "" : " | select(" + p + ")") + "]";
        }
        String p = pred(c.filter(), elemVar(c.elem(), "x"), c.elem());
        return p == null ? c.code() + ".stream()" : c.code() + ".stream().filter(x -> " + p + ")";
    }

    String coll(N e, String how) {
        Coll c = collOf(e);
        if (target == Target.JQ) return "((" + selected(c) + " | length) " + (how.equals("none") ? "== 0" : "> 0") + ")";
        if (c.filter() == null) return (how.equals("none") ? "" : "!") + c.code() + ".isEmpty()";
        String p = pred(c.filter(), elemVar(c.elem(), "x"), c.elem());
        return c.code() + ".stream()." + (how.equals("none") ? "noneMatch" : "anyMatch") + "(x -> " + p + ")";
    }

    C agg(Call c) {
        String fn = c.fn();
        N a = c.args().get(0);
        switch (fn) {
            case "count": {
                Coll k = collOf(a);
                if (target == Target.JQ) return new C("(" + selected(k) + " | length)", new Ty(Kind.INT, long.class));
                return new C(k.filter() == null ? k.code() + ".size()" : selected(k) + ".count()", new Ty(Kind.INT, long.class));
            }
            case "sum": case "max": case "min": case "avg": {
                Proj pr = (Proj) a;
                Coll k = collOf(pr.coll());
                Mem m = member(k.elem(), pr.prop());
                if (target == Target.JQ) {
                    String vals = "[" + k.code() + "[]?" + (k.filter() == null ? "" : " | select(" + pred(k.filter(), ".", k.elem()) + ")") + " | " + acc(".", m.java()) + "]";
                    return switch (fn) {
                        case "sum" -> new C("(" + vals + " | add // 0)", m.ty());
                        case "avg" -> { String v = "(" + vals + " | if length == 0 then null else add / length end)"; yield new C(v, m.ty(), "(" + v + " != null)"); }
                        default -> { String v = "(" + vals + " | " + fn + ")"; yield new C(v, m.ty(), "(" + v + " != null)"); }
                    };
                }
                if (m.ty().kind() != Kind.MONEY) throw new Unsupported("MVEL aggregate over " + m.ty().kind() + " not written in this experiment");
                String t = "t" + (++tmp), n = "n" + tmp, o = "o" + tmp, el = "e" + tmp;
                String p = pred(k.filter(), el, k.elem());
                String v = acc(el, m.java());
                String loop = "for (Object " + o + " : " + k.code() + ") { " + fqn(k.elem()) + " " + el + " = (" + fqn(k.elem()) + ") " + o + "; if (" + (p == null ? "true" : p) + ") { ";
                switch (fn) {
                    case "sum" -> { prelude.add("java.math.BigDecimal " + t + " = java.math.BigDecimal.ZERO; " + loop + t + " = " + t + ".add(" + v + "); } }"); return new C(t, m.ty()); }
                    case "avg" -> {
                        prelude.add("java.math.BigDecimal " + t + " = java.math.BigDecimal.ZERO; int " + n + " = 0; " + loop + t + " = " + t + ".add(" + v + "); " + n + "++; } } "
                                + "java.math.BigDecimal " + t + "a = " + n + " == 0 ? null : " + t + ".divide(java.math.BigDecimal.valueOf(" + n + "), java.math.MathContext.DECIMAL64);");
                        return new C(t + "a", m.ty(), "java.util.Objects.nonNull(" + t + "a)");
                    }
                    default -> {
                        prelude.add("java.math.BigDecimal " + t + " = null; " + loop + "if (java.util.Objects.isNull(" + t + ") || " + v + ".compareTo(" + t + ") " + (fn.equals("max") ? ">" : "<") + " 0) " + t + " = " + v + "; } }");
                        return new C(t, m.ty(), "java.util.Objects.nonNull(" + t + ")");
                    }
                }
            }
            case "latest": case "earliest": case "max_by": case "min_by": {
                By by = (By) a;
                Coll k = collOf(by.coll());
                Mem m = member(k.elem(), by.prop());
                boolean hi = fn.equals("latest") || fn.equals("max_by");
                if (target == Target.JQ) {
                    String v = "(" + selected(k) + " | " + (hi ? "max_by" : "min_by") + "(" + acc(".", m.java()) + "))";
                    return new C(v, new Ty(Kind.ENTITY, k.elem()), "(" + v + " != null)");
                }
                String t = "s" + (++tmp), o = "o" + tmp, el = "e" + tmp;
                String p = pred(k.filter(), el, k.elem());
                String better = switch (m.ty().kind()) {
                    case DATE -> acc(el, m.java()) + (hi ? ".isAfter(" : ".isBefore(") + acc(t, m.java()) + ")";
                    case MONEY -> acc(el, m.java()) + ".compareTo(" + acc(t, m.java()) + ") " + (hi ? ">" : "<") + " 0";
                    case INT -> acc(el, m.java()) + (hi ? " > " : " < ") + acc(t, m.java());
                    default -> throw new Unsupported("selection by " + m.ty().kind());
                };
                prelude.add(fqn(k.elem()) + " " + t + " = null; for (Object " + o + " : " + k.code() + ") { " + fqn(k.elem()) + " " + el + " = (" + fqn(k.elem()) + ") " + o + "; if ("
                        + (p == null ? "" : p + " && ") + "(java.util.Objects.isNull(" + t + ") || " + better + ")) " + t + " = " + el + "; }");
                return new C(t, new Ty(Kind.ENTITY, k.elem()), "java.util.Objects.nonNull(" + t + ")");
            }
            default: throw new Unsupported("no value rule for " + fn);
        }
    }

    // ------------------------------------------------------------------ dates (LocalDate; durations in the tree are literal)

    String now() { return target == Target.MVEL ? "java.time.LocalDate.now()" : "today"; }

    String shift(String base, Dur d, boolean plus) {
        if (target == Target.JQ) {
            if (!d.unit().equals("day") && !d.unit().equals("week")) throw new Unsupported("JQ: '" + d.unit() + "' has no fixed length in days");
            long days = d.n() * (d.unit().equals("week") ? 7 : 1);
            return "(" + base + (plus ? " + " : " - ") + days + ")";
        }
        String u = switch (d.unit()) { case "day" -> "Days"; case "week" -> "Weeks"; case "month" -> "Months"; case "year" -> "Years"; default -> throw new Unsupported("a date has no " + d.unit()); };
        return base + (plus ? ".plus" : ".minus") + u + "(" + d.n() + ")";
    }

    /** a date value: MVEL LocalDate; JQ day number (ISO string -> days since epoch). */
    String day(C d) { return target == Target.MVEL ? d.code() : "(" + d.code() + " | day)"; }

    String lt(String a, String b) { return target == Target.MVEL ? a + ".isBefore(" + b + ")" : "(" + a + " < " + b + ")"; }

    String le(String a, String b) { return target == Target.MVEL ? "!" + a + ".isAfter(" + b + ")" : "(" + a + " <= " + b + ")"; }

    String dguard(C d) { return target == Target.MVEL ? d.guard() : and(d.guard(), "(" + d.code() + " != null)"); }

    String dateNow(String op, C d, Dur dur) {
        String x = day(d), n = now();
        String body = switch (op) {
            case "more_than_ago" -> lt(x, shift(n, dur, false));
            case "within_last" -> and(le(shift(n, dur, false), x), le(x, n));
            case "within_next" -> and(le(n, x), le(x, shift(n, dur, true)));
            case "more_than_away" -> lt(shift(n, dur, true), x);
            default -> throw new IllegalStateException(op);
        };
        return and(dguard(d), body);
    }

    String dateRel(String op, C d, C e) {
        String x = day(d), y = day(e);
        String body = switch (op) {
            case "before" -> lt(x, y);
            case "after" -> lt(y, x);
            case "on_or_before" -> le(x, y);
            case "on_or_after" -> le(y, x);
            case "same_day" -> target == Target.MVEL ? x + ".isEqual(" + y + ")" : "(" + x + " == " + y + ")";
            default -> throw new IllegalStateException(op);
        };
        return and(and(dguard(d), dguard(e)), body);
    }

    String dateDist(String op, C d, Dur dur, C e) {
        if (!dur.unit().equals("day")) throw new Unsupported("date distance in " + dur.unit() + " not written in this experiment");
        String diff = target == Target.MVEL ? "java.time.temporal.ChronoUnit.DAYS.between(" + day(e) + ", " + day(d) + ")" : "(" + day(d) + " - " + day(e) + ")";
        long n = dur.n();
        String body = switch (op) {
            case "within_of" -> target == Target.MVEL ? "java.lang.Math.abs(" + diff + ") <= " + n : "((" + diff + " | if . < 0 then -. else . end) <= " + n + ")";
            case "within_after" -> wrap(diff + " >= 0", diff + " <= " + n);
            case "within_before" -> wrap(diff + " <= 0", diff + " >= -" + n);
            case "more_than_after" -> paren(diff + " > " + n);
            case "more_than_before" -> paren(diff + " < -" + n);
            default -> throw new IllegalStateException(op);
        };
        return and(and(dguard(d), dguard(e)), body);
    }

    String paren(String s) { return "(" + s + ")"; }

    String wrap(String a, String b) { return and(paren(a), paren(b)); }
}
