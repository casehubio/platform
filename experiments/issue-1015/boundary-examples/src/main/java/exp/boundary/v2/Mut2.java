package exp.boundary.v2;

import exp.boundary.v2.V2.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Mutation operators, round 2. Each mutant carries the path of the mutated node and a short, rule-independent
 * clause that completes "would fire if ..." / "would not fire if ...". Conditions are named by position (1, 2a).
 */
public final class Mut2 {
    private Mut2() {}

    public record Mutant(Cond cond, String operator, List<Integer> path, String clause) {}

    public static String why(Mutant m, boolean originalFires) {
        return (originalFires ? "would not fire if " : "would fire if ") + m.clause();
    }

    public static List<Mutant> mutate(Rule r, Set<String> skip) {
        List<Mutant> out = new ArrayList<>();
        collect(r, new ArrayList<>(), skip, out);
        return out;
    }

    static Op boundary(Op op) {
        return switch (op) {
            case GT -> Op.GE;
            case GE -> Op.GT;
            case LT -> Op.LE;
            case LE -> Op.LT;
            case EQ -> Op.NE;
            case NE -> Op.EQ;
        };
    }

    static Op flip(Op op) {
        return switch (op) {
            case GT -> Op.LT;
            case GE -> Op.LE;
            case LT -> Op.GT;
            case LE -> Op.GE;
            default -> null;
        };
    }

    private static void add(Rule r, List<Mutant> out, Set<String> skip, List<Integer> path, Cond repl, String op,
                            List<Integer> labelPath, String clause) {
        if (skip.contains(op)) return;
        out.add(new Mutant(V2.replace(r.cond(), path, repl), op, labelPath, clause));
    }

    private static String said(Op now, Op was) {
        return " said '" + V2.opWord(now) + "' instead of '" + V2.opWord(was) + "'";
    }

    private static void group(Rule r, List<Integer> path, List<Cond> kids, boolean isAll, Set<String> skip,
                              List<Mutant> out) {
        Cond root = r.cond();
        if (kids.size() >= 2) {
            String range = V2.label(root, V2.plus(path, 0)) + " to " + V2.label(root, V2.plus(path, kids.size() - 1));
            add(r, out, skip, path, isAll ? new Any(kids) : new All(kids), "AND_OR_SWAP", path,
                    isAll ? "any one of conditions " + range + " were enough"
                            : "conditions " + range + " all had to hold");
            for (int i = 0; i < kids.size(); i++) {
                List<Cond> l = new ArrayList<>(kids);
                l.remove(i);
                List<Integer> kp = V2.plus(path, i);
                add(r, out, skip, path, isAll ? new All(l) : new Any(l), "DROP_CONDITION", kp,
                        (isAll ? "condition " : "alternative ") + V2.label(root, kp) + " were left out");
            }
        }
        for (int i = 0; i < kids.size(); i++) collect(r, V2.plus(path, i), skip, out);
    }

    private static void collect(Rule r, List<Integer> path, Set<String> skip, List<Mutant> out) {
        Cond node = V2.at(r.cond(), path);
        String c = "condition " + V2.label(r.cond(), path);
        switch (node) {
            case All a -> group(r, path, a.kids(), true, skip, out);
            case Any a -> group(r, path, a.kids(), false, skip, out);
            case Not n -> {
                add(r, out, skip, path, n.kid(), "NOT_REMOVE", path, "the 'not' in " + c + " were left out");
                collect(r, V2.plus(path, 0), skip, out);
            }
            case Const k -> { }
            case Cmp x -> {
                Prop p = r.prop(x.left());
                long s = p.step();
                add(r, out, skip, path, new Cmp(x.left(), boundary(x.op()), x.k(), x.right(), x.c()), "OP_BOUNDARY",
                        path, c + said(boundary(x.op()), x.op()));
                if (flip(x.op()) != null)
                    add(r, out, skip, path, new Cmp(x.left(), flip(x.op()), x.k(), x.right(), x.c()), "OP_FLIP",
                            path, c + said(flip(x.op()), x.op()));
                if (x.right() == null || x.c() != 0)
                    for (long t : new long[] {x.c() + s, x.c() - s}) {
                        if (t < 0 && x.right() == null) continue;
                        add(r, out, skip, path, new Cmp(x.left(), x.op(), x.k(), x.right(), t), "THRESHOLD_SHIFT",
                                path, c + "'s limit were " + V2.val(p, t) + " instead of " + V2.val(p, x.c()));
                    }
                if (x.right() != null && x.k() != 1)
                    add(r, out, skip, path, new Cmp(x.left(), x.op(), 1, x.right(), x.c()), "FACTOR_DROP", path,
                            c + " left out the '" + x.k() + " times'");
            }
            case EnumIs e -> {
                add(r, out, skip, path, new EnumIs(e.ref(), e.value(), !e.negated()), "ENUM_NEGATE", path,
                        c + (e.negated() ? " said 'is' instead of 'is not'" : " said 'is not' instead of 'is'"));
                for (String v : r.prop(e.ref()).values()) {
                    if (v.equals(e.value())) continue;
                    add(r, out, skip, path, new EnumIs(e.ref(), v, e.negated()), "ENUM_REPLACE", path,
                            c + " said " + v + " instead of " + e.value());
                }
            }
            case Between b -> {
                Prop p = r.prop(b.ref());
                long s = p.step();
                for (long t : new long[] {b.lo() - s, b.lo() + s})
                    if (t >= 0)
                        add(r, out, skip, path, new Between(b.ref(), t, b.hi()), "BOUND_SHIFT", path,
                                c + "'s range started at " + V2.val(p, t) + " instead of " + V2.val(p, b.lo()));
                for (long t : new long[] {b.hi() - s, b.hi() + s})
                    add(r, out, skip, path, new Between(b.ref(), b.lo(), t), "BOUND_SHIFT", path,
                            c + "'s range ended at " + V2.val(p, t) + " instead of " + V2.val(p, b.hi()));
            }
            case Exists e -> {
                add(r, out, skip, path,
                        new Exists(e.type(), e.linkProp(), e.linkVar(), !e.negated(), e.dateProp(), e.window()),
                        "EXISTS_NEGATE", path, c + (e.negated() ? " said 'there is a' instead of 'there is no'"
                                : " said 'there is no' instead of 'there is a'"));
                if (e.window() != null) {
                    long s = r.schema().prop(e.type(), e.dateProp()).step();
                    for (long w : new long[] {e.window() - s, e.window() + s}) {
                        if (w < 0) continue;
                        add(r, out, skip, path,
                                new Exists(e.type(), e.linkProp(), e.linkVar(), e.negated(), e.dateProp(), w),
                                "WINDOW_SHIFT", path,
                                c + "'s window were " + V2.dur(w) + " instead of " + V2.dur(e.window()));
                    }
                    add(r, out, skip, path,
                            new Exists(e.type(), e.linkProp(), e.linkVar(), e.negated(), e.dateProp(), null),
                            "WINDOW_DROP", path, c + " had no time window");
                }
            }
            case Count k -> {
                add(r, out, skip, path, new Count(k.type(), k.linkProp(), k.linkVar(), k.filterProp(),
                        k.filterValue(), boundary(k.op()), k.n()), "OP_BOUNDARY", path, c + said(boundary(k.op()), k.op()));
                if (flip(k.op()) != null)
                    add(r, out, skip, path, new Count(k.type(), k.linkProp(), k.linkVar(), k.filterProp(),
                            k.filterValue(), flip(k.op()), k.n()), "OP_FLIP", path, c + said(flip(k.op()), k.op()));
                for (long t : new long[] {k.n() + 1, k.n() - 1}) {
                    if (t < 0) continue;
                    add(r, out, skip, path, new Count(k.type(), k.linkProp(), k.linkVar(), k.filterProp(),
                            k.filterValue(), k.op(), t), "THRESHOLD_SHIFT", path,
                            c + "'s limit were " + t + " instead of " + k.n());
                }
                if (k.filterProp() != null)
                    add(r, out, skip, path, new Count(k.type(), k.linkProp(), k.linkVar(), null, null, k.op(), k.n()),
                            "COUNT_FILTER_DROP", path, c + " counted every " + k.type().toLowerCase() + ", not only "
                                    + k.filterValue() + " ones");
            }
            case Sum u -> {
                Prop p = r.schema().prop(u.type(), u.prop());
                long s = p.step();
                add(r, out, skip, path, new Sum(u.type(), u.linkProp(), u.linkVar(), u.prop(), boundary(u.op()),
                        u.value(), false), "OP_BOUNDARY", path, c + said(boundary(u.op()), u.op()));
                if (flip(u.op()) != null)
                    add(r, out, skip, path, new Sum(u.type(), u.linkProp(), u.linkVar(), u.prop(), flip(u.op()),
                            u.value(), false), "OP_FLIP", path, c + said(flip(u.op()), u.op()));
                for (long t : new long[] {u.value() + s, u.value() - s}) {
                    if (t < 0) continue;
                    add(r, out, skip, path, new Sum(u.type(), u.linkProp(), u.linkVar(), u.prop(), u.op(), t, false),
                            "THRESHOLD_SHIFT", path,
                            c + "'s limit were " + V2.val(p, t) + " instead of " + V2.val(p, u.value()));
                }
                add(r, out, skip, path, new Sum(u.type(), u.linkProp(), u.linkVar(), u.prop(), u.op(), u.value(), true),
                        "SUM_TO_ANY", path, c + " tested each " + u.type().toLowerCase() + " " + V2.propLabel(u.prop())
                                + " on its own instead of the sum");
            }
        }
    }
}
