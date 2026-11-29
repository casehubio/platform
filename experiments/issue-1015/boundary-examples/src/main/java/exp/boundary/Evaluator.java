package exp.boundary;

import exp.boundary.Model.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Direct evaluator: fires iff some assignment of distinct facts to bindings satisfies the tree. */
public final class Evaluator {
    private Evaluator() {}

    public static boolean fires(Rule rule, Cond cond, List<Fact> facts, LocalDate now) {
        return assign(rule.bindings(), 0, new HashMap<>(), cond, facts, now);
    }

    private static boolean assign(List<Binding> bs, int i, Map<String, Fact> asg, Cond cond, List<Fact> facts,
                                  LocalDate now) {
        if (i == bs.size()) return eval(cond, asg, facts, now);
        Binding b = bs.get(i);
        for (Fact f : facts) {
            if (!f.type().equals(b.type())) continue;
            boolean used = false;
            for (Fact g : asg.values()) if (g == f) used = true;
            if (used) continue;
            if (b.linkProp() != null && !asg.get(b.linkVar()).id().equals(f.props().get(b.linkProp()))) continue;
            asg.put(b.var(), f);
            boolean ok = assign(bs, i + 1, asg, cond, facts, now);
            asg.remove(b.var());
            if (ok) return true;
        }
        return false;
    }

    static Long num(Fact f, String prop, LocalDate now) {
        Object v = f.props().get(prop);
        if (v instanceof Long l) return l;
        if (v instanceof LocalDate d) return ChronoUnit.DAYS.between(d, now);
        return null;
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

    static boolean eval(Cond c, Map<String, Fact> asg, List<Fact> facts, LocalDate now) {
        return switch (c) {
            case All a -> {
                for (Cond k : a.kids()) if (!eval(k, asg, facts, now)) yield false;
                yield true;
            }
            case Any a -> {
                for (Cond k : a.kids()) if (eval(k, asg, facts, now)) yield true;
                yield false;
            }
            case Not n -> !eval(n.kid(), asg, facts, now);
            case Cmp x -> {
                Long v = num(asg.get(x.ref().var()), x.ref().prop(), now);
                yield v != null && cmp(v, x.op(), x.value());
            }
            case CmpRef x -> {
                Long l = num(asg.get(x.left().var()), x.left().prop(), now);
                Long r = num(asg.get(x.right().var()), x.right().prop(), now);
                yield l != null && r != null && cmp(l, x.op(), r);
            }
            case EnumIs e -> {
                Object v = asg.get(e.ref().var()).props().get(e.ref().prop());
                yield v != null && (e.value().equals(v) != e.negated());
            }
            case Between b -> {
                Long v = num(asg.get(b.ref().var()), b.ref().prop(), now);
                yield v != null && v >= b.lo() && v <= b.hi();
            }
            case Exists e -> {
                boolean found = false;
                String target = asg.get(e.linkVar()).id();
                for (Fact f : facts) {
                    if (!f.type().equals(e.type()) || !target.equals(f.props().get(e.linkProp()))) continue;
                    if (e.windowDays() != null) {
                        Long age = num(f, e.dateProp(), now);
                        if (age == null || age < 0 || age > e.windowDays()) continue;
                    }
                    found = true;
                    break;
                }
                yield found != e.negated();
            }
        };
    }
}
