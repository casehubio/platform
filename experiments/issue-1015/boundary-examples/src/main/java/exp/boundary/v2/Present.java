package exp.boundary.v2;

import exp.boundary.v2.Mut2.Mutant;
import exp.boundary.v2.Search.Analysis;
import exp.boundary.v2.Search.Cand;
import exp.boundary.v2.Search.Dim;
import exp.boundary.v2.Search.Placed;
import exp.boundary.v2.V2.*;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Renderers for the presentation alternatives A (greedy list), B (baseline + neighbours), C (table), D (hybrid). */
public final class Present {
    private Present() {}

    // ---- rule text ------------------------------------------------------------------------------------------

    public static String ruleText(Rule r) {
        return "fires when " + text(r, new ArrayList<>(), true);
    }

    private static String subject(Rule r, Ref ref) {
        return "the " + r.binding(ref.var()).label() + " " + V2.propLabel(ref.prop());
    }

    static String text(Rule r, List<Integer> path, boolean labels) {
        Cond c = V2.at(r.cond(), path);
        switch (c) {
            case All a -> {
                return "all of: " + kidsText(r, path, a.kids().size(), labels);
            }
            case Any a -> {
                return "any of: " + kidsText(r, path, a.kids().size(), labels);
            }
            case Not n -> {
                return "not: " + text(r, V2.plus(path, 0), labels);
            }
            case Const k -> {
                return String.valueOf(k.v());
            }
            case Cmp x -> {
                Prop p = r.prop(x.left());
                if (x.right() != null)
                    return subject(r, x.left()) + " is " + V2.opWord(x.op()) + " " + (x.k() != 1 ? x.k() + " times " : "")
                            + subject(r, x.right()) + (x.c() > 0 ? " plus " + V2.val(p, x.c())
                            : x.c() < 0 ? " minus " + V2.val(p, -x.c()) : "");
                if (p.kind() == Kind.DATE) {
                    String w = switch (x.op()) {
                        case GT -> "more than ";
                        case GE -> "at least ";
                        case LT -> "less than ";
                        case LE -> "at most ";
                        case EQ -> "exactly ";
                        case NE -> "not exactly ";
                    };
                    return subject(r, x.left()) + " is " + w + V2.dur(x.c()) + " in the past";
                }
                return subject(r, x.left()) + " is " + V2.opWord(x.op()) + " " + V2.val(p, x.c());
            }
            case EnumIs e -> {
                return subject(r, e.ref()) + " is " + (e.negated() ? "not " : "") + e.value();
            }
            case Between b -> {
                Prop p = r.prop(b.ref());
                return subject(r, b.ref()) + " is between " + V2.val(p, b.lo()) + " and " + V2.val(p, b.hi()) + " inclusive";
            }
            case Exists e -> {
                return "there is " + (e.negated() ? "no" : "a") + " " + e.type().toLowerCase() + " by the "
                        + r.binding(e.linkVar()).label() + (e.window() != null ? " in the last " + V2.dur(e.window()) : "");
            }
            case Count k -> {
                return "the " + r.binding(k.linkVar()).label() + " has " + V2.opWord(k.op()) + " " + k.n() + " "
                        + (k.filterValue() != null ? k.filterValue() + " " : "") + k.type().toLowerCase() + "s";
            }
            case Sum u -> {
                return "the sum of the " + u.type().toLowerCase() + " " + V2.propLabel(u.prop()) + "s for the "
                        + r.binding(u.linkVar()).label() + " is " + V2.opWord(u.op()) + " "
                        + V2.val(r.schema().prop(u.type(), u.prop()), u.value());
            }
        }
    }

    private static String kidsText(Rule r, List<Integer> path, int n, boolean labels) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            List<Integer> kp = V2.plus(path, i);
            if (i > 0) sb.append("; ");
            if (labels) sb.append("(").append(V2.label(r.cond(), kp)).append(") ");
            sb.append(text(r, kp, labels));
        }
        return sb.toString();
    }

    // ---- scenario text --------------------------------------------------------------------------------------

    static String dimName(Rule r, Dim d) {
        return switch (d) {
            case Search.PD p -> r.binding(p.ref().var()).label() + " " + V2.propLabel(p.ref().prop());
            case Search.XD x -> (x.dateProp() != null ? "latest " : "") + x.type().toLowerCase() + " by the "
                    + r.binding(x.linkVar()).label();
            case Search.CD c -> "number of " + (c.filterValue() != null ? c.filterValue() + " " : "")
                    + c.type().toLowerCase() + "s for the " + r.binding(c.linkVar()).label();
            case Search.CO c -> "other " + c.type().toLowerCase() + "s (not " + c.filterValue() + ")";
            case Search.SD s -> "sum of " + s.type().toLowerCase() + " " + V2.propLabel(s.prop()) + "s for the "
                    + r.binding(s.linkVar()).label();
        };
    }

    static String dimValue(Rule r, Dim d, Object v) {
        return switch (d) {
            case Search.PD p -> {
                Prop pr = r.prop(p.ref());
                yield v instanceof Long l ? V2.val(pr, l) + (pr.kind() == Kind.DATE ? " ago" : "") : String.valueOf(v);
            }
            case Search.XD x -> Search.NONE.equals(v) ? "none" : x.dateProp() == null ? "one" : V2.dur((Long) v) + " ago";
            case Search.SD s -> V2.val(r.schema().prop(s.type(), s.prop()), (Long) v);
            default -> String.valueOf(v);
        };
    }

    static String dimPhrase(Rule r, Dim d, Object v) {
        return switch (d) {
            case Search.XD x -> Search.NONE.equals(v) ? "no " + x.type().toLowerCase() + " by the "
                    + r.binding(x.linkVar()).label()
                    : x.dateProp() == null ? "a " + x.type().toLowerCase() + " by the " + r.binding(x.linkVar()).label()
                    : dimName(r, d) + " " + dimValue(r, d, v);
            case Search.CD c -> v + " " + (c.filterValue() != null ? c.filterValue() + " " : "") + c.type().toLowerCase()
                    + ((Long) v == 1 ? "" : "s") + " for the " + r.binding(c.linkVar()).label();
            case Search.CO c -> (Long) v == 0 ? "no other " + c.type().toLowerCase() + "s"
                    : v + " further " + c.type().toLowerCase() + " that is not " + c.filterValue();
            case Search.SD s -> s.type().toLowerCase() + " " + V2.propLabel(s.prop()) + "s for the "
                    + r.binding(s.linkVar()).label() + " adding up to " + dimValue(r, d, v);
            default -> dimName(r, d) + " " + dimValue(r, d, v);
        };
    }

    public static String describe(Rule r, Cand c) {
        Map<String, List<String>> byVar = new LinkedHashMap<>();
        List<String> rest = new ArrayList<>();
        for (var e : c.sc.entrySet()) {
            if (e.getKey() instanceof Search.PD p)
                byVar.computeIfAbsent(p.ref().var(), k -> new ArrayList<>())
                        .add(V2.propLabel(p.ref().prop()) + " " + dimValue(r, p, e.getValue()));
            else if (e.getKey() instanceof Search.CO && (Long) e.getValue() == 0) continue;
            else if (e.getKey() instanceof Search.SD s) {
                List<String> parts = new ArrayList<>();
                for (Fact f : c.facts)
                    if (V2.linked(f, s.type(), s.linkProp(), s.linkVar()) && f.props().get(s.prop()) instanceof Long l)
                        parts.add(dimValue(r, s, l));
                rest.add(dimPhrase(r, s, e.getValue()) + " (" + String.join(" + ", parts) + ")");
            } else rest.add(dimPhrase(r, e.getKey(), e.getValue()));
        }
        List<String> out = new ArrayList<>();
        for (Binding b : r.bindings())
            if (byVar.containsKey(b.var())) out.add(b.label() + " (" + String.join(", ", byVar.get(b.var())) + ")");
        out.addAll(rest);
        return String.join("; ", out);
    }

    static String diff(Rule r, Map<Dim, Object> ref, Map<Dim, Object> sc) {
        List<String> parts = new ArrayList<>();
        for (var e : sc.entrySet())
            if (!e.getValue().equals(ref.get(e.getKey()))) parts.add(dimPhrase(r, e.getKey(), e.getValue()));
        return parts.isEmpty() ? "(nothing)" : String.join("; ", parts);
    }

    static String out(boolean fires) {
        return fires ? "fires" : "does not fire";
    }

    private static String refTitle(Analysis a, int i) {
        Cand c = a.plan.refCands.get(i);
        if (i == 0)
            return (a.plan.fallback ? "BASE CASE (found by search, NOT typical: values sit on limits)" : "TYPICAL CASE")
                    + " - " + out(c.fires) + ": " + describe(a.r, c);
        return "OTHER CASE (so that condition " + a.plan.refFocus.get(i) + " decides) - " + out(c.fires)
                + ": as typical, but " + diff(a.r, a.plan.refs.get(0), c.sc);
    }

    private static String rowLabel(Analysis a, Placed pl) {
        return V2.label(a.r.cond(), pl.b().path()) + (pl.b().sub().isEmpty() ? "" : " " + pl.b().sub());
    }

    private static String cells(Analysis a, Placed pl, boolean markRef) {
        Cand first = pl.no(), second = pl.yes();
        if (pl.b().no() instanceof Long n && pl.b().yes() instanceof Long y && y < n) {
            first = pl.yes();
            second = pl.no();
        }
        Object refVal = a.plan.refs.get(pl.ref()).get(pl.b().dim());
        StringBuilder sb = new StringBuilder();
        for (Cand c : List.of(first, second)) {
            Object v = c.sc.get(pl.b().dim());
            if (!sb.isEmpty()) sb.append("  |  ");
            sb.append(dimValue(a.r, pl.b().dim(), v)).append(": ").append(out(c.fires));
            if (markRef && v.equals(refVal)) sb.append(" (as above)");
        }
        return sb.toString();
    }

    private static void extras(Analysis a, StringBuilder sb) {
        for (Cand c : a.extras)
            sb.append("  ALSO  as case ").append(c.ref + 1).append(", but ")
                    .append(c.ref >= 0 ? diff(a.r, a.plan.refs.get(c.ref), c.sc) : describe(a.r, c)).append(" -> ")
                    .append(out(c.fires)).append("   [").append(c.changes).append(" values changed]\n");
        for (String u : a.plan.unplaced)
            sb.append("  NOTE  condition ").append(u).append(": no single-value pair found in which it decides the outcome\n");
    }

    // ---- A: round 1 greedy set cover ------------------------------------------------------------------------

    public static String renderA(Analysis a, List<Cand> chosen) {
        StringBuilder sb = new StringBuilder();
        BitSet covered = new BitSet();
        for (Cand c : chosen) {
            BitSet fresh = (BitSet) c.kills.clone();
            fresh.andNot(covered);
            covered.or(c.kills);
            sb.append(c.fires ? "  FIRES: " : "  DOES NOT FIRE: ").append(describe(a.r, c)).append("   [")
                    .append(fresh.cardinality()).append(" explanation bullets]\n");
        }
        return sb.toString();
    }

    // ---- B: baseline + one neighbour per boundary, as diffs -------------------------------------------------

    public static String renderB(Analysis a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.plan.refs.size(); i++) {
            sb.append("  ").append(refTitle(a, i)).append('\n');
            for (Placed pl : a.plan.placed) {
                if (pl.ref() != i) continue;
                Object refVal = a.plan.refs.get(i).get(pl.b().dim());
                Cand ex = pl.b().exact().equals(pl.b().no()) ? pl.no() : pl.yes();
                if (pl.b().exact().equals(refVal)) ex = ex == pl.no() ? pl.yes() : pl.no();
                sb.append("    - same, but ").append(diff(a.r, a.plan.refs.get(i), ex.sc)).append(" -> ")
                        .append(out(ex.fires)).append("   [").append(rowLabel(a, pl)).append("]\n");
            }
        }
        return sb.toString();
    }

    // ---- C: boundary table only -----------------------------------------------------------------------------

    public static String renderC(Analysis a) {
        StringBuilder sb = new StringBuilder();
        sb.append("  BOUNDARY TABLE (one condition varied at a time, the others set so that it decides)\n");
        for (Placed pl : a.plan.placed)
            sb.append(String.format("    %-11s %-38s %s%n", rowLabel(a, pl), dimName(a.r, pl.b().dim()), cells(a, pl, false)));
        sb.append("  STRUCTURE\n");
        for (Cand c : a.plan.refCands) {
            List<String> holds = new ArrayList<>(), not = new ArrayList<>();
            for (List<Integer> p : V2.leaves(a.r.cond()))
                (V2.fires(a.r, V2.at(a.r.cond(), p), c.facts) ? holds : not).add(V2.label(a.r.cond(), p));
            sb.append("    holds: ").append(String.join(", ", holds))
                    .append(not.isEmpty() ? "" : "; does not hold: " + String.join(", ", not)).append(" -> ")
                    .append(out(c.fires)).append('\n');
        }
        extras(a, sb);
        return sb.toString();
    }

    // ---- D: typical case(s) + table rows anchored to them ---------------------------------------------------

    public static String renderD(Analysis a, boolean onRequest) {
        StringBuilder sb = new StringBuilder();
        BitSet covered = new BitSet();
        for (int i = 0; i < a.plan.refs.size(); i++) {
            sb.append("  ").append(refTitle(a, i)).append('\n');
            if (onRequest) why(a, a.plan.refCands.get(i), covered, sb, "this case");
            for (Placed pl : a.plan.placed) {
                if (pl.ref() != i) continue;
                sb.append(String.format("    %-11s %-38s %s%n", rowLabel(a, pl), dimName(a.r, pl.b().dim()), cells(a, pl, true)));
                if (onRequest)
                    for (Cand c : List.of(pl.no(), pl.yes()))
                        why(a, c, covered, sb, "at " + dimValue(a.r, pl.b().dim(), c.sc.get(pl.b().dim())));
            }
        }
        extras(a, sb);
        if (onRequest) for (Cand c : a.extras) why(a, c, covered, sb, "ALSO case");
        return sb.toString();
    }

    private static void why(Analysis a, Cand c, BitSet covered, StringBuilder sb, String where) {
        for (int m = c.kills.nextSetBit(0); m >= 0; m = c.kills.nextSetBit(m + 1)) {
            if (covered.get(m)) continue;
            Mutant mu = a.ms.get(m);
            sb.append("          > ").append(where).append(": ").append(Mut2.why(mu, c.fires)).append("   [")
                    .append(mu.operator()).append("]\n");
        }
        covered.or(c.kills);
    }
}
