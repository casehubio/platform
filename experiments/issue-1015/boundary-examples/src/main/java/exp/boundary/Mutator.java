package exp.boundary;

import exp.boundary.Model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Mutation operators over the condition tree. */
public final class Mutator {
    private Mutator() {}

    /** clause completes the sentence "would [not] fire if the rule ..." */
    public record Mutant(Cond cond, String operator, String clause) {}

    public static List<Mutant> mutate(Rule r) {
        List<Mutant> out = new ArrayList<>();
        collect(r, r.cond(), c -> c, out);
        return out;
    }

    private static String said(Rule r, Cond mut, Cond orig) {
        return "said '" + Renderer.phrase(r, mut) + "' instead of '" + Renderer.phrase(r, orig) + "'";
    }

    private static List<Cond> with(List<Cond> kids, int i, Cond c) {
        List<Cond> l = new ArrayList<>(kids);
        l.set(i, c);
        return l;
    }

    private static List<Cond> without(List<Cond> kids, int i) {
        List<Cond> l = new ArrayList<>(kids);
        l.remove(i);
        return l;
    }

    private static Op boundary(Op op) {
        return switch (op) {
            case GT -> Op.GE;
            case GE -> Op.GT;
            case LT -> Op.LE;
            case LE -> Op.LT;
            case EQ -> Op.NE;
            case NE -> Op.EQ;
        };
    }

    private static Op flip(Op op) {
        return switch (op) {
            case GT -> Op.LT;
            case GE -> Op.LE;
            case LT -> Op.GT;
            case LE -> Op.GE;
            default -> null;
        };
    }

    private static void collect(Rule r, Cond node, Function<Cond, Cond> wrap, List<Mutant> out) {
        switch (node) {
            case All a -> {
                List<Cond> kids = a.kids();
                if (kids.size() >= 2) {
                    out.add(new Mutant(wrap.apply(new Any(kids)), "AND_OR_SWAP",
                            "said 'any of' instead of 'all of' for " + Renderer.phrase(r, a)));
                    for (int i = 0; i < kids.size(); i++)
                        out.add(new Mutant(wrap.apply(new All(without(kids, i))), "DROP_CONDITION",
                                "left out '" + Renderer.phrase(r, kids.get(i)) + "'"));
                }
                for (int i = 0; i < kids.size(); i++) {
                    int j = i;
                    collect(r, kids.get(i), c -> wrap.apply(new All(with(kids, j, c))), out);
                }
            }
            case Any a -> {
                List<Cond> kids = a.kids();
                if (kids.size() >= 2) {
                    out.add(new Mutant(wrap.apply(new All(kids)), "AND_OR_SWAP",
                            "said 'all of' instead of 'any of' for " + Renderer.phrase(r, a)));
                    for (int i = 0; i < kids.size(); i++)
                        out.add(new Mutant(wrap.apply(new Any(without(kids, i))), "DROP_CONDITION",
                                "left out the alternative '" + Renderer.phrase(r, kids.get(i)) + "'"));
                }
                for (int i = 0; i < kids.size(); i++) {
                    int j = i;
                    collect(r, kids.get(i), c -> wrap.apply(new Any(with(kids, j, c))), out);
                }
            }
            case Not n -> {
                out.add(new Mutant(wrap.apply(n.kid()), "NOT_REMOVE",
                        "left out the 'not' before [" + Renderer.phrase(r, n.kid()) + "]"));
                collect(r, n.kid(), c -> wrap.apply(new Not(c)), out);
            }
            case Cmp x -> {
                Cond m = new Cmp(x.ref(), boundary(x.op()), x.value());
                out.add(new Mutant(wrap.apply(m), "OP_BOUNDARY", said(r, m, x)));
                if (flip(x.op()) != null) {
                    m = new Cmp(x.ref(), flip(x.op()), x.value());
                    out.add(new Mutant(wrap.apply(m), "OP_FLIP", said(r, m, x)));
                }
                m = new Cmp(x.ref(), x.op(), x.value() + 1);
                out.add(new Mutant(wrap.apply(m), "THRESHOLD_SHIFT", said(r, m, x)));
                if (x.value() > 0) {
                    m = new Cmp(x.ref(), x.op(), x.value() - 1);
                    out.add(new Mutant(wrap.apply(m), "THRESHOLD_SHIFT", said(r, m, x)));
                }
            }
            case CmpRef x -> {
                Cond m = new CmpRef(x.left(), boundary(x.op()), x.right());
                out.add(new Mutant(wrap.apply(m), "OP_BOUNDARY", said(r, m, x)));
                if (flip(x.op()) != null) {
                    m = new CmpRef(x.left(), flip(x.op()), x.right());
                    out.add(new Mutant(wrap.apply(m), "OP_FLIP", said(r, m, x)));
                }
            }
            case EnumIs e -> {
                Cond m = new EnumIs(e.ref(), e.value(), !e.negated());
                out.add(new Mutant(wrap.apply(m), "ENUM_NEGATE", said(r, m, e)));
                for (String v : Model.SCHEMA.get(r.binding(e.ref().var()).type()).get(e.ref().prop()).values()) {
                    if (v.equals(e.value())) continue;
                    m = new EnumIs(e.ref(), v, e.negated());
                    out.add(new Mutant(wrap.apply(m), "ENUM_REPLACE", said(r, m, e)));
                }
            }
            case Between b -> {
                long[][] alts = {{b.lo() - 1, b.hi()}, {b.lo() + 1, b.hi()}, {b.lo(), b.hi() - 1}, {b.lo(), b.hi() + 1}};
                for (long[] alt : alts) {
                    Cond m = new Between(b.ref(), alt[0], alt[1]);
                    out.add(new Mutant(wrap.apply(m), "BOUND_SHIFT", said(r, m, b)));
                }
            }
            case Exists e -> {
                Cond m = new Exists(e.type(), e.linkProp(), e.linkVar(), !e.negated(), e.dateProp(), e.windowDays());
                out.add(new Mutant(wrap.apply(m), "EXISTS_NEGATE", said(r, m, e)));
                if (e.windowDays() != null) {
                    for (long w : new long[] {e.windowDays() - 1, e.windowDays() + 1}) {
                        if (w < 0) continue;
                        m = new Exists(e.type(), e.linkProp(), e.linkVar(), e.negated(), e.dateProp(), w);
                        out.add(new Mutant(wrap.apply(m), "WINDOW_SHIFT", said(r, m, e)));
                    }
                    m = new Exists(e.type(), e.linkProp(), e.linkVar(), e.negated(), e.dateProp(), null);
                    out.add(new Mutant(wrap.apply(m), "WINDOW_DROP", said(r, m, e)));
                }
            }
        }
    }
}
