package exp.boundary.v2;

import exp.boundary.v2.Mut2.Mutant;
import exp.boundary.v2.V2.*;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

/**
 * Round 2 search: scenario = one value per dimension. Reference cases ("typical" firing cases built by interval
 * picking), single-value boundary neighbours, neighbourhood pool (one-at-a-time, then pairs for live mutants),
 * round-1 style full product for comparison, greedy set cover, random oracle for survivors.
 */
public final class Search {
    private Search() {}

    public static final String NONE = "(none)";
    static final long MAX = Long.MAX_VALUE / 4;

    public sealed interface Dim permits PD, XD, CD, CO, SD {}

    /** A property of a bound fact. */
    public record PD(Ref ref) implements Dim {}

    /** The most recent related fact (NONE or its age). "exists within W" == latest age <= W. */
    public record XD(String type, String linkProp, String linkVar, String dateProp) implements Dim {}

    /** Number of related facts matching the filter. */
    public record CD(String type, String linkProp, String linkVar, String filterProp, String filterValue) implements Dim {}

    /** Number of additional related facts NOT matching the filter (0/1). */
    public record CO(String type, String linkProp, String linkVar, String filterProp, String filterValue) implements Dim {}

    /** Sum of a property over the related facts. */
    public record SD(String type, String linkProp, String linkVar, String prop) implements Dim {}

    // ---- dimensions and critical values ---------------------------------------------------------------------

    static void leafDims(Cond leaf, Collection<Dim> out) {
        switch (leaf) {
            case Cmp x -> {
                out.add(new PD(x.left()));
                if (x.right() != null) out.add(new PD(x.right()));
            }
            case EnumIs e -> out.add(new PD(e.ref()));
            case Between b -> out.add(new PD(b.ref()));
            case Exists e -> out.add(new XD(e.type(), e.linkProp(), e.linkVar(), e.dateProp()));
            case Count c -> {
                out.add(new CD(c.type(), c.linkProp(), c.linkVar(), c.filterProp(), c.filterValue()));
                if (c.filterProp() != null)
                    out.add(new CO(c.type(), c.linkProp(), c.linkVar(), c.filterProp(), c.filterValue()));
            }
            case Sum s -> out.add(new SD(s.type(), s.linkProp(), s.linkVar(), s.prop()));
            default -> { }
        }
    }

    public static List<Dim> dims(Rule r) {
        return new ArrayList<>(dimsUnder(r, List.of()));
    }

    static Set<Dim> dimsUnder(Rule r, List<Integer> path) {
        Set<Dim> s = new LinkedHashSet<>();
        Cond sub = V2.at(r.cond(), path);
        for (List<Integer> p : V2.leaves(sub)) leafDims(V2.at(sub, p), s);
        return s;
    }

    public static long step(Rule r, Dim d) {
        return switch (d) {
            case PD p -> r.prop(p.ref()).kind() == Kind.ENUM ? 1 : r.prop(p.ref()).step();
            case XD x -> x.dateProp() == null ? 24 : r.schema().prop(x.type(), x.dateProp()).step();
            case SD s -> r.schema().prop(s.type(), s.prop()).step();
            default -> 1;
        };
    }

    static Object typical(Rule r, Dim d) {
        long s = step(r, d);
        return switch (d) {
            case PD p -> switch (r.prop(p.ref()).kind()) {
                case MONEY -> Math.max(s, (500_000 / s) * s);
                case DATE -> Math.max(s, (720 / s) * s);
                case ENUM -> r.prop(p.ref()).values().get(0);
                default -> 100L;
            };
            case XD x -> NONE;
            case CD c -> 1L;
            default -> 0L;
        };
    }

    private static void around(List<Object> l, long t, long s) {
        long fg = Math.floorDiv(t, s) * s;
        for (long v : new long[] {fg - s, fg, fg + s}) if (v >= 0 && !l.contains(v)) l.add(v);
    }

    private static void addv(List<Object> l, Object v) {
        if (!l.contains(v)) l.add(v);
    }

    /** Critical values per dimension: every boundary value and its two grid neighbours. */
    public static Map<Dim, List<Object>> crit(Rule r) {
        Map<Dim, List<Object>> m = new LinkedHashMap<>();
        for (Dim d : dims(r)) m.put(d, new ArrayList<>());
        List<Cmp> rels = new ArrayList<>();
        for (List<Integer> p : V2.leaves(r.cond())) {
            switch (V2.at(r.cond(), p)) {
                case Cmp x -> {
                    if (x.right() != null) rels.add(x);
                    else around(m.get(new PD(x.left())), x.c(), step(r, new PD(x.left())));
                }
                case EnumIs e -> {
                    for (String v : r.prop(e.ref()).values()) addv(m.get(new PD(e.ref())), v);
                }
                case Between b -> {
                    around(m.get(new PD(b.ref())), b.lo(), step(r, new PD(b.ref())));
                    around(m.get(new PD(b.ref())), b.hi(), step(r, new PD(b.ref())));
                }
                case Exists e -> {
                    Dim d = new XD(e.type(), e.linkProp(), e.linkVar(), e.dateProp());
                    addv(m.get(d), NONE);
                    if (e.window() == null) addv(m.get(d), 5 * step(r, d));
                    else around(m.get(d), e.window(), step(r, d));
                }
                case Count c -> {
                    around(m.get(new CD(c.type(), c.linkProp(), c.linkVar(), c.filterProp(), c.filterValue())), c.n(), 1);
                    if (c.filterProp() != null) {
                        Dim o = new CO(c.type(), c.linkProp(), c.linkVar(), c.filterProp(), c.filterValue());
                        addv(m.get(o), 0L);
                        addv(m.get(o), 1L);
                    }
                }
                case Sum s -> {
                    Dim d = new SD(s.type(), s.linkProp(), s.linkVar(), s.prop());
                    around(m.get(d), s.value(), step(r, d));
                }
                default -> { }
            }
        }
        for (int pass = 0; pass < 3; pass++) {
            for (Cmp x : rels) {
                List<Object> right = m.get(new PD(x.right())), left = m.get(new PD(x.left()));
                if (right.isEmpty()) right.add(typical(r, new PD(x.right())));
                for (Object v : new ArrayList<>(right))
                    if (left.size() < 40) around(left, x.k() * (Long) v + x.c(), step(r, new PD(x.left())));
            }
        }
        for (List<Object> l : m.values())
            l.sort((a, b) -> a instanceof Long x && b instanceof Long y ? Long.compare(x, y)
                    : a instanceof Long ? 1 : b instanceof Long ? -1 : 0);
        return m;
    }

    // ---- fact construction ----------------------------------------------------------------------------------

    private static String other(Rule r, String type, String prop, String value) {
        for (String v : r.schema().prop(type, prop).values()) if (!v.equals(value)) return v;
        return null;
    }

    /** Scenario -> fact set. Returns null when the dimension values cannot be realised together. */
    public static List<Fact> facts(Rule r, Map<Dim, Object> sc) {
        Map<String, Map<String, Object>> props = new LinkedHashMap<>();
        for (Binding b : r.bindings()) {
            Map<String, Object> p = new LinkedHashMap<>();
            if (b.linkProp() != null) p.put(b.linkProp(), b.linkVar());
            props.put(b.var(), p);
        }
        for (var e : sc.entrySet())
            if (e.getKey() instanceof PD pd) props.get(pd.ref().var()).put(pd.ref().prop(), e.getValue());
        List<Fact> fs = new ArrayList<>();
        for (Binding b : r.bindings()) fs.add(new Fact(b.var(), b.type(), props.get(b.var())));
        int n = 0;
        for (var e : sc.entrySet()) {
            if (!(e.getKey() instanceof XD x) || NONE.equals(e.getValue())) continue;
            Map<String, Object> p = new LinkedHashMap<>();
            p.put(x.linkProp(), x.linkVar());
            if (x.dateProp() != null) p.put(x.dateProp(), e.getValue());
            fs.add(new Fact("extra" + (++n), x.type(), p));
        }
        for (int pass = 0; pass < 2; pass++) { // filtered counts first, then unfiltered ones see what exists
            for (var e : sc.entrySet()) {
                if (!(e.getKey() instanceof CD c) || (c.filterProp() != null) != (pass == 0)) continue;
                long have = 0;
                for (Fact f : fs)
                    if (V2.linked(f, c.type(), c.linkProp(), c.linkVar())
                            && (c.filterProp() == null || c.filterValue().equals(f.props().get(c.filterProp())))) have++;
                long need = (Long) e.getValue() - have;
                if (need < 0) return null;
                for (int i = 0; i < need; i++) {
                    Map<String, Object> p = new LinkedHashMap<>();
                    p.put(c.linkProp(), c.linkVar());
                    if (c.filterProp() != null) p.put(c.filterProp(), c.filterValue());
                    fs.add(new Fact("extra" + (++n), c.type(), p));
                }
                if (pass == 0 && sc.get(new CO(c.type(), c.linkProp(), c.linkVar(), c.filterProp(), c.filterValue()))
                        instanceof Long o) {
                    for (int i = 0; i < o; i++) {
                        Map<String, Object> p = new LinkedHashMap<>();
                        p.put(c.linkProp(), c.linkVar());
                        p.put(c.filterProp(), other(r, c.type(), c.filterProp(), c.filterValue()));
                        fs.add(new Fact("extra" + (++n), c.type(), p));
                    }
                }
            }
        }
        for (var e : sc.entrySet()) {
            if (!(e.getKey() instanceof SD s)) continue;
            long have = 0;
            List<Fact> targets = new ArrayList<>();
            for (Fact f : fs) {
                if (!V2.linked(f, s.type(), s.linkProp(), s.linkVar())) continue;
                if (f.props().get(s.prop()) instanceof Long l) have += l;
                else if (f.id().startsWith("extra")) targets.add(f);
            }
            long rem = (Long) e.getValue() - have;
            if (rem < 0) return null;
            if (targets.isEmpty()) {
                boolean hasCount = sc.keySet().stream()
                        .anyMatch(k -> k instanceof CD c && c.type().equals(s.type()) && c.linkVar().equals(s.linkVar()));
                if (hasCount && rem != 0) return null;
                if (hasCount || rem == 0) continue;
                for (int i = 0; i < 2; i++) { // two facts, so "sum" differs from "any single one"
                    Map<String, Object> p = new LinkedHashMap<>();
                    p.put(s.linkProp(), s.linkVar());
                    Fact f = new Fact("extra" + (++n), s.type(), p);
                    fs.add(f);
                    targets.add(f);
                }
            }
            long st = step(r, s);
            long each = (rem / targets.size() / st) * st;
            for (int i = 0; i < targets.size(); i++)
                targets.get(i).props().put(s.prop(), i == targets.size() - 1 ? rem - each * (targets.size() - 1) : each);
        }
        return fs;
    }

    // ---- candidates -----------------------------------------------------------------------------------------

    public static final class Cand {
        public final Map<Dim, Object> sc;
        public final List<Fact> facts;
        public final boolean fires;
        public final BitSet kills = new BitSet();
        public int ref = -1;
        public int changes;

        Cand(Map<Dim, Object> sc, List<Fact> facts, boolean fires) {
            this.sc = sc;
            this.facts = facts;
            this.fires = fires;
        }
    }

    /** Evaluate original + mutants (all, or only those in {@code only}). null if the scenario is not realisable. */
    public static Cand eval(Rule r, List<Mutant> ms, Map<Dim, Object> sc, BitSet only, long[] evals) {
        List<Fact> fs = facts(r, sc);
        if (fs == null) return null;
        Cand c = new Cand(sc, fs, V2.fires(r, r.cond(), fs));
        evals[0]++;
        for (int m = 0; m < ms.size(); m++) {
            if (only != null && !only.get(m)) continue;
            evals[0]++;
            if (V2.fires(r, ms.get(m).cond(), fs) != c.fires) c.kills.set(m);
        }
        return c;
    }

    static int distance(Map<Dim, Object> a, Map<Dim, Object> b) {
        int n = 0;
        for (var e : a.entrySet()) if (!e.getValue().equals(b.get(e.getKey()))) n++;
        return n;
    }

    static boolean decides(Rule r, List<Fact> fs, List<Integer> path) {
        return V2.fires(r, V2.replace(r.cond(), path, new Const(true)), fs)
                != V2.fires(r, V2.replace(r.cond(), path, new Const(false)), fs);
    }

    // ---- full product (round 1 method, for comparison) ------------------------------------------------------

    public record Product(List<Cand> killers, BitSet killed, long total, boolean capped, long evals, double ms,
                          Map<Dim, Object> firstFiring, long firing) {}

    public static Product product(Rule r, List<Mutant> ms, long cap) {
        long t0 = System.nanoTime();
        List<Dim> ds = dims(r);
        Map<Dim, List<Object>> crit = crit(r);
        long total = 1;
        for (Dim d : ds) {
            total *= crit.get(d).size();
            if (total > 4_000_000_000_000L) break;
        }
        if (total > cap) return new Product(List.of(), new BitSet(), total, true, 0, 0, null, 0);
        int[] choice = new int[ds.size()];
        List<Cand> killers = new ArrayList<>();
        BitSet killed = new BitSet();
        long[] ev = {0};
        Map<Dim, Object> first = null;
        long firing = 0;
        for (long i = 0; i < total; i++) {
            Map<Dim, Object> sc = new LinkedHashMap<>();
            for (int d = 0; d < ds.size(); d++) sc.put(ds.get(d), crit.get(ds.get(d)).get(choice[d]));
            Cand c = eval(r, ms, sc, null, ev);
            if (c != null) {
                if (c.fires) {
                    firing++;
                    if (first == null) first = sc;
                }
                if (!c.kills.isEmpty()) {
                    killers.add(c);
                    killed.or(c.kills);
                }
            }
            for (int d = ds.size() - 1; d >= 0; d--) {
                if (++choice[d] < crit.get(ds.get(d)).size()) break;
                choice[d] = 0;
            }
        }
        return new Product(killers, killed, total, false, ev[0], (System.nanoTime() - t0) / 1e6, first, firing);
    }

    /** Round 1 greedy set cover. First pick prefers a firing example; later picks prefer the nearest to a chosen one. */
    public static List<Cand> greedy(BitSet universe, List<Cand> cands, List<Cand> already) {
        BitSet uncovered = (BitSet) universe.clone();
        for (Cand c : already) uncovered.andNot(c.kills);
        List<Cand> chosen = new ArrayList<>();
        while (!uncovered.isEmpty()) {
            Cand best = null;
            long bestScore = -1;
            for (Cand c : cands) {
                int gain = 0;
                for (int m = c.kills.nextSetBit(0); m >= 0; m = c.kills.nextSetBit(m + 1)) if (uncovered.get(m)) gain++;
                if (gain == 0) continue;
                long tie;
                if (chosen.isEmpty() && already.isEmpty()) tie = c.fires ? 1 : 0;
                else {
                    int min = 400;
                    for (Cand p : chosen) min = Math.min(min, distance(p.sc, c.sc));
                    for (Cand p : already) min = Math.min(min, distance(p.sc, c.sc));
                    tie = 500 - min;
                }
                long score = gain * 1000L + tie;
                if (score > bestScore) {
                    bestScore = score;
                    best = c;
                }
            }
            if (best == null) break;
            chosen.add(best);
            uncovered.andNot(best.kills);
        }
        return chosen;
    }

    // ---- reference cases: structural "make it true/false", then interval picking ----------------------------

    record Req(List<Integer> path, Cond leaf, boolean want) {}

    private static boolean under(List<Integer> focus, List<Integer> path) {
        return focus.size() >= path.size() && focus.subList(0, path.size()).equals(path);
    }

    /** Minimal requirements for node == want, such that the focus leaf is the deciding one on its path. */
    static void satisfy(Cond node, List<Integer> path, boolean want, List<Integer> focus, List<Req> out) {
        switch (node) {
            case All a -> group(a.kids(), path, want, true, focus, out);
            case Any a -> group(a.kids(), path, want, false, focus, out);
            case Not n -> satisfy(n.kid(), V2.plus(path, 0), !want, focus, out);
            default -> out.add(new Req(path, node, want));
        }
    }

    private static void group(List<Cond> kids, List<Integer> path, boolean want, boolean isAll, List<Integer> focus,
                              List<Req> out) {
        if (want == isAll) { // all-of true / any-of false: every kid takes the same value
            for (int i = 0; i < kids.size(); i++) satisfy(kids.get(i), V2.plus(path, i), want, focus, out);
            return;
        }
        int pick = 0; // all-of false / any-of true: exactly one kid carries it, the rest take the neutral value
        for (int i = 0; i < kids.size(); i++) if (under(focus, V2.plus(path, i))) pick = i;
        for (int i = 0; i < kids.size(); i++)
            satisfy(kids.get(i), V2.plus(path, i), i == pick ? want : !want, focus, out);
    }

    private static Op eff(Op op, boolean want) {
        if (want) return op;
        return switch (op) {
            case GT -> Op.LE;
            case GE -> Op.LT;
            case LT -> Op.GE;
            case LE -> Op.GT;
            case EQ -> Op.NE;
            case NE -> Op.EQ;
        };
    }

    private static void bound(Map<Dim, long[]> iv, Dim d, Op op, long t, long s) {
        long[] b = iv.computeIfAbsent(d, k -> new long[] {0, MAX});
        long fg = Math.floorDiv(t, s) * s, cg = t % s == 0 ? t : fg + s;
        switch (op) {
            case GT -> b[0] = Math.max(b[0], fg + s);
            case GE -> b[0] = Math.max(b[0], cg);
            case LT -> b[1] = Math.min(b[1], cg - s);
            case LE -> b[1] = Math.min(b[1], fg);
            case EQ -> {
                b[0] = Math.max(b[0], t);
                b[1] = Math.min(b[1], t);
            }
            case NE -> b[0] = Math.max(b[0], fg + s);
        }
    }

    private static long nice(long v, long s, long lo, long hi) {
        long u = v / s;
        int len = String.valueOf(u).length();
        for (int digits = 2; digits <= 3; digits++) {
            if (len <= digits) break;
            long p = (long) Math.pow(10, len - digits);
            long cand = (u / p) * p * s;
            if (cand >= lo && cand <= hi && cand - lo >= (v - lo) / 2) return cand;
        }
        return v;
    }

    private static Object pickNum(Rule r, Dim d, long[] b) {
        long s = step(r, d);
        if (b == null || (b[0] == 0 && b[1] == MAX)) return typical(r, d) instanceof Long l ? l : (Object) (5 * s);
        long lo = b[0], hi = b[1];
        if (lo > hi) return null;
        long v;
        if (hi == MAX) v = Math.max(lo + lo / 4, lo + 2 * s);
        else if (lo == 0) v = Math.max(0, Math.min(hi - hi / 4, hi - 2 * s));
        else v = lo + (hi - lo) / 2;
        v = (v / s) * s;
        if (v < lo) v = lo;
        if (v > hi) v = hi;
        return nice(v, s, lo, hi);
    }

    private static Object pick(Rule r, Dim d, Map<Dim, long[]> iv, Map<Dim, Set<String>> is, Map<Dim, Set<String>> isNot,
                               Map<Dim, boolean[]> xf) {
        if (d instanceof CO) return 0L;
        if (d instanceof XD) {
            boolean[] f = xf.getOrDefault(d, new boolean[2]);
            if (f[0] && f[1]) return null;
            if (!f[0]) return NONE;
            return pickNum(r, d, iv.get(d));
        }
        if (d instanceof PD p && r.prop(p.ref()).kind() == Kind.ENUM) {
            Set<String> must = is.getOrDefault(d, Set.of()), not = isNot.getOrDefault(d, Set.of());
            if (must.size() > 1) return null;
            if (must.size() == 1) return not.contains(must.iterator().next()) ? null : must.iterator().next();
            for (String v : r.prop(p.ref()).values()) if (!not.contains(v)) return v;
            return null;
        }
        return pickNum(r, d, iv.get(d));
    }

    /** Requirements -> one comfortable value per dimension. null = this greedy picker found no assignment. */
    static Map<Dim, Object> resolve(Rule r, List<Req> reqs) {
        Map<Dim, long[]> iv = new HashMap<>();
        Map<Dim, Set<String>> is = new HashMap<>(), isNot = new HashMap<>();
        Map<Dim, boolean[]> xf = new HashMap<>();
        List<Req> rel = new ArrayList<>();
        for (Req q : reqs) {
            switch (q.leaf()) {
                case Cmp x -> {
                    if (x.right() != null) rel.add(q);
                    else bound(iv, new PD(x.left()), eff(x.op(), q.want()), x.c(), step(r, new PD(x.left())));
                }
                case EnumIs e -> (q.want() != e.negated() ? is : isNot)
                        .computeIfAbsent(new PD(e.ref()), k -> new LinkedHashSet<>()).add(e.value());
                case Between b -> {
                    Dim d = new PD(b.ref());
                    long s = step(r, d);
                    if (q.want()) {
                        bound(iv, d, Op.GE, b.lo(), s);
                        bound(iv, d, Op.LE, b.hi(), s);
                    } else if (b.lo() - s >= 0) bound(iv, d, Op.LT, b.lo(), s);
                    else bound(iv, d, Op.GT, b.hi(), s);
                }
                case Exists e -> {
                    Dim d = new XD(e.type(), e.linkProp(), e.linkVar(), e.dateProp());
                    boolean present = q.want() != e.negated();
                    boolean[] f = xf.computeIfAbsent(d, k -> new boolean[2]);
                    if (e.window() == null) f[present ? 0 : 1] = true;
                    else if (present) {
                        f[0] = true;
                        bound(iv, d, Op.LE, e.window(), step(r, d));
                    } else bound(iv, d, Op.GT, e.window(), step(r, d));
                }
                case Count c -> bound(iv, new CD(c.type(), c.linkProp(), c.linkVar(), c.filterProp(), c.filterValue()),
                        eff(c.op(), q.want()), c.n(), 1);
                case Sum s -> {
                    Dim d = new SD(s.type(), s.linkProp(), s.linkVar(), s.prop());
                    bound(iv, d, eff(s.op(), q.want()), s.value(), step(r, d));
                }
                default -> { }
            }
        }
        List<Req> pending = new ArrayList<>(rel);
        while (!pending.isEmpty()) { // right-hand sides first; a cycle means: no order exists -> give up
            Req next = null;
            for (Req q : pending) {
                Dim right = new PD(((Cmp) q.leaf()).right());
                boolean blocked = false;
                for (Req o : pending) if (o != q && new PD(((Cmp) o.leaf()).left()).equals(right)) blocked = true;
                if (!blocked) {
                    next = q;
                    break;
                }
            }
            if (next == null) return null;
            Cmp x = (Cmp) next.leaf();
            Dim rd = new PD(x.right());
            if (!(pick(r, rd, iv, is, isNot, xf) instanceof Long rv)) return null;
            iv.put(rd, new long[] {rv, rv});
            bound(iv, new PD(x.left()), eff(x.op(), next.want()), x.k() * rv + x.c(), step(r, new PD(x.left())));
            pending.remove(next);
        }
        Map<Dim, Object> sc = new LinkedHashMap<>();
        for (Dim d : dims(r)) {
            Object v = pick(r, d, iv, is, isNot, xf);
            if (v == null) return null;
            sc.put(d, v);
        }
        return sc;
    }

    /** A firing case in which the focus leaf decides the outcome, with comfortable values. null if not found. */
    static Map<Dim, Object> buildRef(Rule r, List<Integer> focus) {
        List<Req> reqs = new ArrayList<>();
        satisfy(r.cond(), new ArrayList<>(), true, focus, reqs);
        Map<Dim, Object> sc = resolve(r, reqs);
        if (sc == null) return null;
        List<Fact> fs = facts(r, sc);
        if (fs == null || !V2.fires(r, r.cond(), fs)) return null;
        return sc;
    }

    // ---- boundaries and the plan ----------------------------------------------------------------------------

    /** no / yes = values making the LEAF false / true; exact = the one to show if only one neighbour is shown. */
    public record Boundary(List<Integer> path, String sub, Dim dim, Object no, Object yes, Object exact) {}

    public record Placed(Boundary b, int ref, Cand no, Cand yes) {}

    public static final class Plan {
        public final List<Map<Dim, Object>> refs = new ArrayList<>();
        public final List<String> refFocus = new ArrayList<>();
        public final List<Cand> refCands = new ArrayList<>();
        public final List<Placed> placed = new ArrayList<>();
        public final List<String> unplaced = new ArrayList<>();
        public boolean fallback;
        public boolean noBaseline;
    }

    private static void numeric(List<Boundary> out, List<Integer> path, String sub, Dim d, Op op, long t, long s) {
        long fg = Math.floorDiv(t, s) * s, cg = t % s == 0 ? t : fg + s, no, yes;
        switch (op) {
            case GT -> {
                no = fg;
                yes = fg + s;
            }
            case GE -> {
                yes = cg;
                no = cg - s;
            }
            case LT -> {
                no = cg;
                yes = cg - s;
            }
            case LE -> {
                yes = fg;
                no = fg + s;
            }
            case EQ -> {
                yes = t;
                no = t + s;
            }
            default -> {
                no = t;
                yes = t + s;
            }
        }
        if (no < 0 || yes < 0) return;
        out.add(new Boundary(path, sub, d, no, yes, no == t ? (Object) no : yes == t ? (Object) yes : (Object) no));
    }

    static List<Boundary> boundaries(Rule r, List<Integer> path, Map<Dim, Object> ref) {
        List<Boundary> out = new ArrayList<>();
        switch (V2.at(r.cond(), path)) {
            case Cmp x -> {
                Dim d = new PD(x.left());
                long t = x.c();
                boolean ok = true;
                if (x.right() != null) {
                    if (ref.get(new PD(x.right())) instanceof Long rv) t = x.k() * rv + x.c();
                    else ok = false;
                }
                if (ok) numeric(out, path, "", d, x.op(), t, step(r, d));
            }
            case Between b -> {
                Dim d = new PD(b.ref());
                numeric(out, path, "low end", d, Op.GE, b.lo(), step(r, d));
                numeric(out, path, "high end", d, Op.LE, b.hi(), step(r, d));
            }
            case EnumIs e -> {
                Dim d = new PD(e.ref());
                String o = null;
                for (String v : r.prop(e.ref()).values()) if (o == null && !v.equals(e.value())) o = v;
                if (o != null) {
                    Object yes = e.negated() ? o : e.value(), no = e.negated() ? e.value() : o;
                    out.add(new Boundary(path, "", d, no, yes, no.equals(ref.get(d)) ? yes : no));
                }
            }
            case Exists e -> {
                Dim d = new XD(e.type(), e.linkProp(), e.linkVar(), e.dateProp());
                long s = step(r, d);
                if (e.window() != null) numeric(out, path, "", d, e.negated() ? Op.GT : Op.LE, e.window(), s);
                else {
                    Object present = 5 * s, yes = e.negated() ? NONE : present, no = e.negated() ? present : NONE;
                    out.add(new Boundary(path, "", d, no, yes, no.equals(ref.get(d)) ? yes : no));
                }
            }
            case Count k -> numeric(out, path, "",
                    new CD(k.type(), k.linkProp(), k.linkVar(), k.filterProp(), k.filterValue()), k.op(), k.n(), 1);
            case Sum u -> {
                Dim d = new SD(u.type(), u.linkProp(), u.linkVar(), u.prop());
                numeric(out, path, "", d, u.op(), u.value(), step(r, d));
            }
            default -> { }
        }
        return out;
    }

    private static Map<Dim, Object> with(Map<Dim, Object> sc, Dim d, Object v) {
        Map<Dim, Object> m = new LinkedHashMap<>(sc);
        m.put(d, v);
        return m;
    }

    private static int place(Rule r, List<Mutant> ms, Plan p, List<Integer> leaf, int ref, Set<String> done,
                             Set<String> all, long[] ev) {
        int n = 0;
        for (Boundary b : boundaries(r, leaf, p.refs.get(ref))) {
            all.add(b.sub());
            if (done.contains(b.sub())) continue;
            Cand no = eval(r, ms, with(p.refs.get(ref), b.dim(), b.no()), null, ev);
            Cand yes = eval(r, ms, with(p.refs.get(ref), b.dim(), b.yes()), null, ev);
            if (no == null || yes == null || no.fires == yes.fires) continue;
            if (!decides(r, no.facts, leaf) || !decides(r, yes.facts, leaf)) continue;
            no.ref = ref;
            yes.ref = ref;
            no.changes = distance(no.sc, p.refs.get(ref));
            yes.changes = distance(yes.sc, p.refs.get(ref));
            p.placed.add(new Placed(b, ref, no, yes));
            done.add(b.sub());
            n++;
        }
        return n;
    }

    public static Plan plan(Rule r, List<Mutant> ms, Product prod, long[] ev) {
        Plan p = new Plan();
        List<List<Integer>> leaves = V2.leaves(r.cond());
        for (List<Integer> f : leaves) {
            Map<Dim, Object> sc = buildRef(r, f);
            if (sc != null) {
                p.refs.add(sc);
                p.refFocus.add(V2.label(r.cond(), f));
                break;
            }
        }
        if (p.refs.isEmpty()) {
            if (prod == null || prod.firstFiring() == null) {
                p.noBaseline = true;
                return p;
            }
            p.refs.add(prod.firstFiring());
            p.refFocus.add("?");
            p.fallback = true;
        }
        for (List<Integer> leaf : leaves) {
            Set<String> done = new HashSet<>(), all = new LinkedHashSet<>();
            for (int i = 0; i < p.refs.size(); i++) place(r, ms, p, leaf, i, done, all, ev);
            if (all.isEmpty() || !done.containsAll(all)) {
                Map<Dim, Object> sc = buildRef(r, leaf);
                if (sc != null && !p.refs.contains(sc)) {
                    p.refs.add(sc);
                    p.refFocus.add(V2.label(r.cond(), leaf));
                    if (place(r, ms, p, leaf, p.refs.size() - 1, done, all, ev) == 0) {
                        p.refs.remove(p.refs.size() - 1);
                        p.refFocus.remove(p.refFocus.size() - 1);
                    }
                }
            }
            for (String s : all)
                if (!done.contains(s)) p.unplaced.add(V2.label(r.cond(), leaf) + (s.isEmpty() ? "" : " " + s));
            if (all.isEmpty()) p.unplaced.add(V2.label(r.cond(), leaf));
        }
        for (int i = 0; i < p.refs.size(); i++) {
            Cand c = eval(r, ms, p.refs.get(i), null, ev);
            c.ref = i;
            c.changes = distance(c.sc, p.refs.get(0));
            p.refCands.add(c);
        }
        return p;
    }

    /** What is shown: the reference cases plus, per boundary, both sides (full) or only the at-the-limit side. */
    public static List<Cand> shown(Plan p, boolean full) {
        Map<Map<Dim, Object>, Cand> m = new LinkedHashMap<>();
        for (Cand c : p.refCands) m.putIfAbsent(c.sc, c);
        for (Placed pl : p.placed) {
            Object refVal = p.refs.get(pl.ref()).get(pl.b().dim());
            if (full) {
                m.putIfAbsent(pl.no().sc, pl.no());
                m.putIfAbsent(pl.yes().sc, pl.yes());
            } else {
                Cand ex = pl.b().exact().equals(pl.b().no()) ? pl.no() : pl.yes();
                if (pl.b().exact().equals(refVal)) ex = ex == pl.no() ? pl.yes() : pl.no();
                m.putIfAbsent(ex.sc, ex);
            }
        }
        return new ArrayList<>(m.values());
    }

    public static BitSet kills(List<Cand> cs) {
        BitSet b = new BitSet();
        for (Cand c : cs) b.or(c.kills);
        return b;
    }

    // ---- neighbourhood pool (task 2) ------------------------------------------------------------------------

    public record Pool(List<Cand> cands, BitSet killed, long stage1, long stage2, long evals, double ms) {}

    public static Pool pool(Rule r, List<Mutant> ms, List<Map<Dim, Object>> refs) {
        long t0 = System.nanoTime();
        long[] ev = {0};
        Map<Dim, List<Object>> crit = crit(r);
        List<Dim> ds = dims(r);
        List<Cand> cands = new ArrayList<>();
        BitSet killed = new BitSet();
        Set<Map<Dim, Object>> seen = new HashSet<>();
        long s1 = 0, s2 = 0;
        for (int i = 0; i < refs.size(); i++) {
            if (!seen.add(refs.get(i))) continue;
            Cand c = eval(r, ms, refs.get(i), null, ev);
            s1++;
            if (c == null) continue;
            c.ref = i;
            cands.add(c);
            killed.or(c.kills);
        }
        for (int i = 0; i < refs.size(); i++) {
            for (Dim d : ds) {
                for (Object v : crit.get(d)) {
                    Map<Dim, Object> sc = with(refs.get(i), d, v);
                    if (!seen.add(sc)) continue;
                    Cand c = eval(r, ms, sc, null, ev);
                    s1++;
                    if (c == null) continue;
                    c.ref = i;
                    c.changes = 1;
                    cands.add(c);
                    killed.or(c.kills);
                }
            }
        }
        BitSet alive = new BitSet();
        alive.set(0, ms.size());
        alive.andNot(killed);
        for (int m = alive.nextSetBit(0); m >= 0; m = alive.nextSetBit(m + 1)) {
            Set<Dim> dm = dimsUnder(r, ms.get(m).path());
            search:
            for (int i = 0; i < refs.size(); i++) {
                for (Dim d1 : dm) {
                    for (Dim d2 : ds) {
                        if (d1.equals(d2)) continue;
                        for (Object v1 : crit.get(d1)) {
                            for (Object v2 : crit.get(d2)) {
                                Map<Dim, Object> sc = with(with(refs.get(i), d1, v1), d2, v2);
                                if (!seen.add(sc)) continue;
                                Cand c = eval(r, ms, sc, alive, ev);
                                s2++;
                                if (c == null || c.kills.isEmpty()) continue;
                                c.ref = i;
                                c.changes = distance(sc, refs.get(i));
                                cands.add(c);
                                killed.or(c.kills);
                                alive.andNot(c.kills);
                                if (!alive.get(m)) break search;
                            }
                        }
                    }
                }
            }
        }
        return new Pool(cands, killed, s1, s2, ev[0], (System.nanoTime() - t0) / 1e6);
    }

    // ---- independent check for survivors: random fact sets built WITHOUT the dimension machinery ------------

    public static Map<Integer, List<Fact>> oracle(Rule r, List<Mutant> ms, BitSet alive, int samples) {
        TreeSet<Long> nums = new TreeSet<>();
        for (List<Object> l : crit(r).values())
            for (Object o : l)
                if (o instanceof Long v) for (long x : new long[] {v, v / 2, v / 3, v * 2, v / 2 + 100, v - 100})
                    if (x >= 0) nums.add(x);
        nums.add(0L);
        nums.add(100L);
        List<Long> pool = new ArrayList<>(nums);
        Set<String> related = new LinkedHashSet<>();
        Map<String, String[]> link = new HashMap<>();
        for (Dim d : dims(r)) {
            switch (d) {
                case XD x -> link.put(x.type(), new String[] {x.linkProp(), x.linkVar()});
                case CD x -> link.put(x.type(), new String[] {x.linkProp(), x.linkVar()});
                case SD x -> link.put(x.type(), new String[] {x.linkProp(), x.linkVar()});
                default -> { }
            }
        }
        related.addAll(link.keySet());
        Random rnd = new Random(1015);
        Map<Integer, List<Fact>> found = new LinkedHashMap<>();
        for (int n = 0; n < samples && found.size() < alive.cardinality(); n++) {
            List<Fact> fs = new ArrayList<>();
            for (Binding b : r.bindings()) {
                int count = 1 + (rnd.nextInt(3) == 0 ? 1 : 0);
                for (int k = 0; k < count; k++)
                    fs.add(new Fact(k == 0 ? b.var() : b.var() + "#" + (k + 1), b.type(),
                            randomProps(r, b.type(), b.linkProp(), b.linkVar(), rnd, pool)));
            }
            int x = 0;
            for (String t : related) {
                int count = rnd.nextInt(6);
                for (int k = 0; k < count; k++)
                    fs.add(new Fact("extra" + (++x), t, randomProps(r, t, link.get(t)[0], link.get(t)[1], rnd, pool)));
            }
            boolean o = V2.fires(r, r.cond(), fs);
            for (int m = alive.nextSetBit(0); m >= 0; m = alive.nextSetBit(m + 1))
                if (!found.containsKey(m) && V2.fires(r, ms.get(m).cond(), fs) != o) found.put(m, fs);
        }
        return found;
    }

    private static Map<String, Object> randomProps(Rule r, String type, String linkProp, String linkVar, Random rnd,
                                                   List<Long> pool) {
        Map<String, Object> p = new LinkedHashMap<>();
        for (var e : r.schema().types.get(type).entrySet()) {
            Prop pr = e.getValue();
            if (pr.kind() == Kind.REF) continue;
            if (pr.kind() == Kind.ENUM) p.put(e.getKey(), pr.values().get(rnd.nextInt(pr.values().size())));
            else p.put(e.getKey(), pool.get(rnd.nextInt(pool.size())));
        }
        if (linkProp != null) p.put(linkProp, linkVar);
        return p;
    }

    // ---- everything for one rule ----------------------------------------------------------------------------

    public static final class Analysis {
        public Rule r;
        public List<Mutant> ms;
        public Product prod;
        public Plan plan;
        public Pool pool;
        public BitSet killable;
        public List<Cand> shownMin, shownFull, extras = new ArrayList<>();
        public BitSet lostMin, lostFull;
        public Map<Integer, List<Fact>> oracleHits = Map.of();
        public boolean anyFiring;
        public double planMs;
    }

    public static Analysis analyze(Rule r, Set<String> skip, long productCap, int oracleSamples) {
        Analysis a = new Analysis();
        a.r = r;
        a.ms = Mut2.mutate(r, skip);
        a.prod = product(r, a.ms, productCap);
        long t0 = System.nanoTime();
        a.plan = plan(r, a.ms, a.prod, new long[1]);
        a.planMs = (System.nanoTime() - t0) / 1e6;
        a.pool = pool(r, a.ms, a.plan.refs);
        a.shownMin = shown(a.plan, false);
        a.shownFull = shown(a.plan, true);
        a.killable = (BitSet) a.prod.killed().clone();
        a.killable.or(a.pool.killed());
        a.killable.or(kills(a.shownFull));
        a.lostMin = (BitSet) a.killable.clone();
        a.lostMin.andNot(kills(a.shownMin));
        a.lostFull = (BitSet) a.killable.clone();
        a.lostFull.andNot(kills(a.shownFull));
        if (!a.lostFull.isEmpty()) {
            List<Cand> src = new ArrayList<>(a.pool.cands());
            for (Cand c : a.prod.killers()) {
                if (c.ref < 0 && !a.plan.refs.isEmpty()) {
                    int best = 0;
                    for (int i = 1; i < a.plan.refs.size(); i++)
                        if (distance(c.sc, a.plan.refs.get(i)) < distance(c.sc, a.plan.refs.get(best))) best = i;
                    c.ref = best;
                    c.changes = distance(c.sc, a.plan.refs.get(best));
                }
                src.add(c);
            }
            BitSet uncovered = (BitSet) a.lostFull.clone();
            while (!uncovered.isEmpty()) { // max gain, then fewest changed values
                Cand best = null;
                long bs = -1;
                for (Cand c : src) {
                    BitSet g = (BitSet) c.kills.clone();
                    g.and(uncovered);
                    if (g.isEmpty()) continue;
                    long score = g.cardinality() * 1000L + (500 - c.changes);
                    if (score > bs) {
                        bs = score;
                        best = c;
                    }
                }
                if (best == null) break;
                a.extras.add(best);
                uncovered.andNot(best.kills);
            }
        }
        a.anyFiring = a.prod.firing() > 0 || a.pool.cands().stream().anyMatch(c -> c.fires);
        BitSet alive = new BitSet();
        alive.set(0, a.ms.size());
        alive.andNot(a.killable);
        if (oracleSamples > 0 && !alive.isEmpty()) a.oracleHits = oracle(r, a.ms, alive, oracleSamples);
        return a;
    }
}
