package exp.boundary.v2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Round 2 model + direct evaluator. Throwaway experiment.
 * All numeric values are longs in a fixed base unit: money = cents, date = age in hours, number = 1.
 * A property's {@code step} is its DECLARED granularity in base units (money 100 = whole dollars, date 24 = days).
 */
public final class V2 {
    private V2() {}

    public enum Kind { MONEY, NUMBER, DATE, ENUM, REF }

    public record Prop(Kind kind, List<String> values, long step) {}

    public static final class Schema {
        final Map<String, Map<String, Prop>> types = new LinkedHashMap<>();

        public Schema put(String type, String prop, Kind kind, long step, String... values) {
            types.computeIfAbsent(type, k -> new LinkedHashMap<>()).put(prop, new Prop(kind, List.of(values), step));
            return this;
        }

        public Prop prop(String type, String prop) {
            return types.get(type).get(prop);
        }

        public Schema withStep(String type, String prop, long step) {
            Schema s = new Schema();
            types.forEach((t, m) -> s.types.put(t, new LinkedHashMap<>(m)));
            Prop p = prop(type, prop);
            s.types.get(type).put(prop, new Prop(p.kind(), p.values(), step));
            return s;
        }
    }

    public record Fact(String id, String type, Map<String, Object> props) {}

    public record Ref(String var, String prop) {}

    public enum Op { LT, LE, GT, GE, EQ, NE }

    public sealed interface Cond permits All, Any, Not, Const, Cmp, EnumIs, Between, Exists, Count, Sum {}

    public record All(List<Cond> kids) implements Cond {}

    public record Any(List<Cond> kids) implements Cond {}

    public record Not(Cond kid) implements Cond {}

    /** Only used internally for masking checks (is this leaf deciding?). */
    public record Const(boolean v) implements Cond {}

    /** left op k*right + c. right == null: left op c (comparison to a constant). */
    public record Cmp(Ref left, Op op, long k, Ref right, long c) implements Cond {}

    public record EnumIs(Ref ref, String value, boolean negated) implements Cond {}

    /** Inclusive on both ends. */
    public record Between(Ref ref, long lo, long hi) implements Cond {}

    /** (Non-)existence of a related fact, optionally with dateProp age within [0, window]. */
    public record Exists(String type, String linkProp, String linkVar, boolean negated, String dateProp,
                         Long window) implements Cond {}

    /** Number of related facts (optionally with filterProp == filterValue) op n. */
    public record Count(String type, String linkProp, String linkVar, String filterProp, String filterValue, Op op,
                        long n) implements Cond {}

    /** Sum of prop over related facts op value. anySingle = mutant form: some single related fact has prop op value. */
    public record Sum(String type, String linkProp, String linkVar, String prop, Op op, long value,
                      boolean anySingle) implements Cond {}

    public record Binding(String var, String type, String label, String linkProp, String linkVar) {}

    public record Rule(String name, Schema schema, List<Binding> bindings, Cond cond) {
        public Binding binding(String var) {
            return bindings.stream().filter(b -> b.var().equals(var)).findFirst().orElseThrow();
        }

        public Prop prop(Ref ref) {
            return schema.prop(binding(ref.var()).type(), ref.prop());
        }

        public Rule withSchema(Schema s) {
            return new Rule(name, s, bindings, cond);
        }
    }

    // ---- evaluator ------------------------------------------------------------------------------------------

    public static boolean fires(Rule rule, Cond cond, List<Fact> facts) {
        return assign(rule.bindings(), 0, new HashMap<>(), cond, facts);
    }

    private static boolean assign(List<Binding> bs, int i, Map<String, Fact> asg, Cond cond, List<Fact> facts) {
        if (i == bs.size()) return eval(cond, asg, facts);
        Binding b = bs.get(i);
        for (Fact f : facts) {
            if (!f.type().equals(b.type())) continue;
            boolean used = false;
            for (Fact g : asg.values()) if (g == f) used = true;
            if (used) continue;
            if (b.linkProp() != null && !asg.get(b.linkVar()).id().equals(f.props().get(b.linkProp()))) continue;
            asg.put(b.var(), f);
            boolean ok = assign(bs, i + 1, asg, cond, facts);
            asg.remove(b.var());
            if (ok) return true;
        }
        return false;
    }

    static Long num(Fact f, String prop) {
        return f.props().get(prop) instanceof Long l ? l : null;
    }

    static boolean cmp(long a, Op op, long b) {
        return switch (op) {
            case LT -> a < b;
            case LE -> a <= b;
            case GT -> a > b;
            case GE -> a >= b;
            case EQ -> a == b;
            case NE -> a != b;
        };
    }

    static boolean linked(Fact f, String type, String linkProp, String targetId) {
        return f.type().equals(type) && targetId.equals(f.props().get(linkProp));
    }

    static boolean eval(Cond c, Map<String, Fact> asg, List<Fact> facts) {
        return switch (c) {
            case All a -> {
                for (Cond k : a.kids()) if (!eval(k, asg, facts)) yield false;
                yield true;
            }
            case Any a -> {
                for (Cond k : a.kids()) if (eval(k, asg, facts)) yield true;
                yield false;
            }
            case Not n -> !eval(n.kid(), asg, facts);
            case Const k -> k.v();
            case Cmp x -> {
                Long l = num(asg.get(x.left().var()), x.left().prop());
                if (l == null) yield false;
                long rhs = x.c();
                if (x.right() != null) {
                    Long r = num(asg.get(x.right().var()), x.right().prop());
                    if (r == null) yield false;
                    rhs = x.k() * r + x.c();
                }
                yield cmp(l, x.op(), rhs);
            }
            case EnumIs e -> {
                Object v = asg.get(e.ref().var()).props().get(e.ref().prop());
                yield v != null && (e.value().equals(v) != e.negated());
            }
            case Between b -> {
                Long v = num(asg.get(b.ref().var()), b.ref().prop());
                yield v != null && v >= b.lo() && v <= b.hi();
            }
            case Exists e -> {
                boolean found = false;
                String target = asg.get(e.linkVar()).id();
                for (Fact f : facts) {
                    if (!linked(f, e.type(), e.linkProp(), target)) continue;
                    if (e.window() != null) {
                        Long age = num(f, e.dateProp());
                        if (age == null || age < 0 || age > e.window()) continue;
                    }
                    found = true;
                    break;
                }
                yield found != e.negated();
            }
            case Count k -> {
                long n = 0;
                String target = asg.get(k.linkVar()).id();
                for (Fact f : facts)
                    if (linked(f, k.type(), k.linkProp(), target)
                            && (k.filterProp() == null || k.filterValue().equals(f.props().get(k.filterProp())))) n++;
                yield cmp(n, k.op(), k.n());
            }
            case Sum s -> {
                long sum = 0;
                boolean any = false;
                String target = asg.get(s.linkVar()).id();
                for (Fact f : facts) {
                    if (!linked(f, s.type(), s.linkProp(), target)) continue;
                    Long v = num(f, s.prop());
                    if (v == null) continue;
                    sum += v;
                    if (cmp(v, s.op(), s.value())) any = true;
                }
                yield s.anySingle() ? any : cmp(sum, s.op(), s.value());
            }
        };
    }

    // ---- tree utilities -------------------------------------------------------------------------------------

    public static List<Cond> kids(Cond c) {
        return switch (c) {
            case All a -> a.kids();
            case Any a -> a.kids();
            case Not n -> List.of(n.kid());
            default -> List.of();
        };
    }

    public static Cond at(Cond c, List<Integer> path) {
        for (int i : path) c = kids(c).get(i);
        return c;
    }

    public static Cond replace(Cond c, List<Integer> path, Cond repl) {
        if (path.isEmpty()) return repl;
        int i = path.get(0);
        List<Integer> rest = path.subList(1, path.size());
        return switch (c) {
            case All a -> new All(with(a.kids(), i, replace(a.kids().get(i), rest, repl)));
            case Any a -> new Any(with(a.kids(), i, replace(a.kids().get(i), rest, repl)));
            case Not n -> new Not(replace(n.kid(), rest, repl));
            default -> throw new IllegalStateException();
        };
    }

    static List<Cond> with(List<Cond> kids, int i, Cond c) {
        List<Cond> l = new ArrayList<>(kids);
        l.set(i, c);
        return l;
    }

    static List<Integer> plus(List<Integer> path, int i) {
        List<Integer> l = new ArrayList<>(path);
        l.add(i);
        return l;
    }

    /** Paths of all leaves (anything that is not All/Any/Not), in rule order. */
    public static List<List<Integer>> leaves(Cond c) {
        List<List<Integer>> out = new ArrayList<>();
        leaves(c, new ArrayList<>(), out);
        return out;
    }

    private static void leaves(Cond c, List<Integer> path, List<List<Integer>> out) {
        List<Cond> ks = kids(c);
        if (ks.isEmpty()) {
            out.add(path);
            return;
        }
        for (int i = 0; i < ks.size(); i++) leaves(ks.get(i), plus(path, i), out);
    }

    /** Short positional label: 1, 2, 2a, 2b, 2a.1 ... ('not' adds nothing). */
    public static String label(Cond root, List<Integer> path) {
        StringBuilder sb = new StringBuilder();
        Cond n = root;
        int level = 0;
        for (int i : path) {
            if (n instanceof Not not) {
                n = not.kid();
                continue;
            }
            if (level == 0) sb.append(i + 1);
            else if (level == 1) sb.append((char) ('a' + i));
            else sb.append('.').append(i + 1);
            level++;
            n = kids(n).get(i);
        }
        return sb.isEmpty() ? "1" : sb.toString();
    }

    // ---- value formatting -----------------------------------------------------------------------------------

    static String money(long cents, long step) {
        if (step % 100 == 0 && cents % 100 == 0) return "$" + String.format("%,d", cents / 100);
        return "$" + String.format("%,d.%02d", cents / 100, cents % 100);
    }

    static String dur(long hours) {
        long d = hours / 24, h = hours % 24;
        String ds = d + (d == 1 ? " day" : " days"), hs = h + (h == 1 ? " hour" : " hours");
        return h == 0 ? ds : d == 0 ? hs : ds + " " + hs;
    }

    static String val(Prop p, long v) {
        return switch (p.kind()) {
            case MONEY -> money(v, p.step());
            case DATE -> dur(v);
            default -> String.valueOf(v);
        };
    }

    static String opWord(Op op) {
        return switch (op) {
            case GT -> "over";
            case GE -> "at least";
            case LT -> "under";
            case LE -> "at most";
            case EQ -> "exactly";
            case NE -> "other than";
        };
    }

    static String propLabel(String prop) {
        return prop.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase();
    }
}
