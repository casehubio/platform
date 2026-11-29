package exp.boundary;

import exp.boundary.Model.*;
import exp.boundary.Mutator.Mutant;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;

/** Solver-free distinguishing-example finder: boundary-value enumeration + direct evaluation + greedy set cover. */
public final class Finder {
    private Finder() {}

    public static final long CAP = 2_000_000;
    public static final int ORACLE_SAMPLES = 30_000;

    /** One enumeration dimension: either a (binding, property) or an Exists leaf (null value = no related fact). */
    static final class Dim {
        Ref ref;
        Exists ex;
        final List<Object> values = new ArrayList<>();

        void add(Object v) {
            if (v instanceof Long l && l < 0) return;
            if (!values.contains(v)) values.add(v);
        }
    }

    public record Example(List<Fact> facts, boolean fires, List<Integer> newlyKilled, List<Integer> allKilled) {}

    public record Survivor(int mutant, boolean equivalent, List<Fact> counterexample) {}

    public record Result(Rule rule, List<Mutant> mutants, String dims, long candidates, long evaluations,
                         boolean capped, BitSet killed, List<Example> examples, List<Survivor> survivors,
                         double millis, List<int[]> killerChoices, List<BitSet> killerSets,
                         List<Boolean> killerFires) {}

    // ---- critical values ----------------------------------------------------------------------------------

    static List<Dim> dims(Rule r) {
        Map<Object, Dim> map = new LinkedHashMap<>();
        List<CmpRef> crs = new ArrayList<>();
        walk(r, r.cond(), map, crs);
        for (CmpRef x : crs) { // property-to-property: left gets right's critical values -1/0/+1
            Dim right = map.get(x.right());
            Dim left = map.get(x.left());
            if (right.values.isEmpty()) right.add(100L);
            for (Object v : new ArrayList<>(right.values)) {
                long l = (Long) v;
                left.add(l - 1);
                left.add(l);
                left.add(l + 1);
            }
        }
        for (Dim d : map.values())
            if (d.ref != null && r.kind(d.ref) != Kind.ENUM) d.values.sort((a, b) -> Long.compare((Long) a, (Long) b));
        return new ArrayList<>(map.values());
    }

    private static Dim dim(Map<Object, Dim> map, Ref ref) {
        return map.computeIfAbsent(ref, k -> {
            Dim d = new Dim();
            d.ref = ref;
            return d;
        });
    }

    private static void walk(Rule r, Cond c, Map<Object, Dim> map, List<CmpRef> crs) {
        switch (c) {
            case All a -> a.kids().forEach(k -> walk(r, k, map, crs));
            case Any a -> a.kids().forEach(k -> walk(r, k, map, crs));
            case Not n -> walk(r, n.kid(), map, crs);
            case Cmp x -> {
                Dim d = dim(map, x.ref());
                d.add(x.value() - 1);
                d.add(x.value());
                d.add(x.value() + 1);
            }
            case CmpRef x -> {
                dim(map, x.left());
                dim(map, x.right());
                crs.add(x);
            }
            case EnumIs e -> {
                Dim d = dim(map, e.ref());
                for (String v : Model.SCHEMA.get(r.binding(e.ref().var()).type()).get(e.ref().prop()).values()) d.add(v);
            }
            case Between b -> {
                Dim d = dim(map, b.ref());
                for (long v : new long[] {b.lo() - 1, b.lo(), b.lo() + 1, b.hi() - 1, b.hi(), b.hi() + 1}) d.add(v);
            }
            case Exists e -> {
                // one dimension per distinct Exists leaf (ignoring polarity): none / just inside / on / just outside
                Exists key = new Exists(e.type(), e.linkProp(), e.linkVar(), false, e.dateProp(), e.windowDays());
                Dim d = map.computeIfAbsent(key, k -> {
                    Dim n = new Dim();
                    n.ex = key;
                    n.values.add(null);
                    return n;
                });
                if (e.windowDays() == null) d.add(5L);
                else {
                    d.add(e.windowDays() - 1);
                    d.add(e.windowDays());
                    d.add(e.windowDays() + 1);
                }
            }
        }
    }

    // ---- fact construction --------------------------------------------------------------------------------

    private static Object conv(Rule r, Ref ref, Object v, LocalDate now) {
        return r.kind(ref) == Kind.DATE ? now.minusDays((Long) v) : v;
    }

    static List<Fact> build(Rule r, List<Dim> dims, int[] choice, LocalDate now) {
        Map<String, Map<String, Object>> props = new LinkedHashMap<>();
        for (Binding b : r.bindings()) {
            Map<String, Object> p = new LinkedHashMap<>();
            if (b.linkProp() != null) p.put(b.linkProp(), b.linkVar());
            props.put(b.var(), p);
        }
        List<Fact> facts = new ArrayList<>();
        int pc = 0;
        List<Fact> related = new ArrayList<>();
        for (int i = 0; i < dims.size(); i++) {
            Dim d = dims.get(i);
            Object v = d.values.get(choice[i]);
            if (d.ref != null) props.get(d.ref.var()).put(d.ref.prop(), conv(r, d.ref, v, now));
            else if (v != null) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put(d.ex.linkProp(), d.ex.linkVar());
                if (d.ex.dateProp() != null) p.put(d.ex.dateProp(), now.minusDays((Long) v));
                related.add(new Fact("x" + (++pc), d.ex.type(), p));
            }
        }
        for (Binding b : r.bindings()) facts.add(new Fact(b.var(), b.type(), props.get(b.var())));
        facts.addAll(related);
        return facts;
    }

    // ---- main ---------------------------------------------------------------------------------------------

    public static Result find(Rule r) {
        return find(r, true);
    }

    public static Result find(Rule r, boolean runOracle) {
        LocalDate now = Model.NOW;
        long t0 = System.nanoTime();
        List<Dim> dims = dims(r);
        List<Mutant> mutants = Mutator.mutate(r);
        long total = 1;
        StringBuilder ds = new StringBuilder();
        for (Dim d : dims) {
            total = Math.multiplyExact(total, (long) d.values.size());
            ds.append(ds.isEmpty() ? "" : "x").append(d.values.size());
        }
        boolean capped = total > CAP;
        long limit = Math.min(total, CAP);

        int[] choice = new int[dims.size()];
        List<int[]> killerChoices = new ArrayList<>();
        List<BitSet> killerSets = new ArrayList<>();
        List<Boolean> killerFires = new ArrayList<>();
        BitSet killed = new BitSet();
        for (long n = 0; n < limit; n++) {
            List<Fact> facts = build(r, dims, choice, now);
            boolean o = Evaluator.fires(r, r.cond(), facts, now);
            BitSet k = null;
            for (int m = 0; m < mutants.size(); m++) {
                if (Evaluator.fires(r, mutants.get(m).cond(), facts, now) != o) {
                    if (k == null) k = new BitSet();
                    k.set(m);
                }
            }
            if (k != null) {
                killerChoices.add(choice.clone());
                killerSets.add(k);
                killerFires.add(o);
                killed.or(k);
            }
            for (int i = dims.size() - 1; i >= 0; i--) { // mixed-radix increment
                if (++choice[i] < dims.get(i).values.size()) break;
                choice[i] = 0;
            }
        }

        List<Integer> chosen = select(killed, killerChoices, killerSets, killerFires);
        List<Example> examples = new ArrayList<>();
        BitSet covered = new BitSet();
        for (int c : chosen) {
            List<Integer> all = new ArrayList<>(), fresh = new ArrayList<>();
            BitSet ks = killerSets.get(c);
            for (int m = ks.nextSetBit(0); m >= 0; m = ks.nextSetBit(m + 1)) {
                all.add(m);
                if (!covered.get(m)) fresh.add(m);
            }
            covered.or(ks);
            examples.add(new Example(build(r, dims, killerChoices.get(c), now), killerFires.get(c), fresh, all));
        }
        double millis = (System.nanoTime() - t0) / 1e6;

        List<Survivor> survivors = new ArrayList<>();
        List<Integer> alive = new ArrayList<>();
        for (int m = 0; m < mutants.size(); m++) if (!killed.get(m)) alive.add(m);
        if (!alive.isEmpty()) {
            Map<Integer, List<Fact>> found = runOracle ? oracle(r, dims, mutants, alive, now) : Map.of();
            for (int m : alive) survivors.add(new Survivor(m, !found.containsKey(m), found.get(m)));
        }
        return new Result(r, mutants, ds.toString(), total, limit * (1 + mutants.size()), capped, killed, examples,
                survivors, millis, killerChoices, killerSets, killerFires);
    }

    /**
     * Greedy set cover over the mutants in {@code universe}. Tie-break: first pick prefers a firing example;
     * later picks prefer the candidate closest (fewest differing values) to an already chosen example.
     */
    public static List<Integer> select(BitSet universe, List<int[]> choices, List<BitSet> sets, List<Boolean> fires) {
        BitSet uncovered = (BitSet) universe.clone();
        List<Integer> chosen = new ArrayList<>();
        while (!uncovered.isEmpty()) {
            int best = -1;
            long bestScore = -1;
            for (int c = 0; c < sets.size(); c++) {
                BitSet ks = sets.get(c);
                int gain = 0;
                for (int m = ks.nextSetBit(0); m >= 0; m = ks.nextSetBit(m + 1)) if (uncovered.get(m)) gain++;
                if (gain == 0) continue;
                long tie;
                if (chosen.isEmpty()) tie = fires.get(c) ? 1 : 0;
                else {
                    int min = Integer.MAX_VALUE;
                    for (int p : chosen) {
                        int dist = 0;
                        int[] a = choices.get(p), b = choices.get(c);
                        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) dist++;
                        min = Math.min(min, dist);
                    }
                    tie = 500 - min;
                }
                long score = gain * 1000L + tie;
                if (score > bestScore) {
                    bestScore = score;
                    best = c;
                }
            }
            if (best < 0) break;
            chosen.add(best);
            uncovered.andNot(sets.get(best));
        }
        return chosen;
    }

    // ---- independent check for survivors: wide random search (NOT a proof) ----------------------------------

    static Map<Integer, List<Fact>> oracle(Rule r, List<Dim> dims, List<Mutant> mutants, List<Integer> alive,
                                           LocalDate now) {
        List<Dim> wide = new ArrayList<>();
        for (Dim d : dims) {
            Dim w = new Dim();
            w.ref = d.ref;
            w.ex = d.ex;
            if (d.ref != null && r.kind(d.ref) == Kind.ENUM) w.values.addAll(d.values);
            else {
                TreeSet<Long> s = new TreeSet<>();
                for (Object v : d.values) if (v != null) for (long k = -3; k <= 3; k++) s.add((Long) v + k);
                Long prev = null;
                for (Long v : new ArrayList<>(s)) {
                    if (prev != null && v - prev > 1) s.add((prev + v) / 2);
                    prev = v;
                }
                s.add(0L);
                s.add(s.last() * 2 + 7);
                for (Long v : s) w.add(v);
            }
            wide.add(w);
        }
        Random rnd = new Random(1015);
        Map<Integer, List<Fact>> found = new LinkedHashMap<>();
        for (int n = 0; n < ORACLE_SAMPLES && found.size() < alive.size(); n++) {
            Map<String, List<Fact>> byVar = new LinkedHashMap<>();
            List<Fact> facts = new ArrayList<>();
            for (Binding b : r.bindings()) {
                int count = 1 + (rnd.nextInt(3) == 0 ? 1 : 0);
                List<Fact> mine = new ArrayList<>();
                for (int k = 0; k < count; k++) {
                    Map<String, Object> p = new LinkedHashMap<>();
                    if (b.linkProp() != null) {
                        List<Fact> targets = byVar.get(b.linkVar());
                        p.put(b.linkProp(), targets.get(rnd.nextInt(targets.size())).id());
                    }
                    for (Dim d : wide)
                        if (d.ref != null && d.ref.var().equals(b.var()))
                            p.put(d.ref.prop(), conv(r, d.ref, d.values.get(rnd.nextInt(d.values.size())), now));
                    mine.add(new Fact(k == 0 ? b.var() : b.var() + "#" + (k + 1), b.type(), p));
                }
                byVar.put(b.var(), mine);
                facts.addAll(mine);
            }
            int pc = 0;
            for (Dim d : wide) {
                if (d.ex == null) continue;
                int count = rnd.nextInt(4);
                for (int k = 0; k < count; k++) {
                    Map<String, Object> p = new LinkedHashMap<>();
                    List<Fact> targets = byVar.get(d.ex.linkVar());
                    p.put(d.ex.linkProp(), targets.get(rnd.nextInt(targets.size())).id());
                    if (d.ex.dateProp() != null)
                        p.put(d.ex.dateProp(), now.minusDays((Long) d.values.get(rnd.nextInt(d.values.size()))));
                    facts.add(new Fact("x" + (++pc), d.ex.type(), p));
                }
            }
            boolean o = Evaluator.fires(r, r.cond(), facts, now);
            for (int m : alive)
                if (!found.containsKey(m) && Evaluator.fires(r, mutants.get(m).cond(), facts, now) != o)
                    found.put(m, facts);
        }
        return found;
    }
}
