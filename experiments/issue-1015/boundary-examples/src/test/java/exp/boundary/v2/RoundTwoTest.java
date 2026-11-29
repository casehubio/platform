package exp.boundary.v2;

import exp.boundary.v2.Mut2.Mutant;
import exp.boundary.v2.Search.Analysis;
import exp.boundary.v2.Search.Cand;
import exp.boundary.v2.Search.Placed;
import exp.boundary.v2.V2.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RoundTwoTest {

    static final Set<String> KEPT = Set.of("ENUM_REPLACE"); // skip set: the kept operator set drops ENUM_REPLACE
    static final long CAP = 300_000;
    final StringBuilder out = new StringBuilder();

    void p(String s) {
        out.append(s).append('\n');
    }

    static String ops(BitSet b, List<Mutant> ms) {
        Map<String, Integer> m = new TreeMap<>();
        for (int i = b.nextSetBit(0); i >= 0; i = b.nextSetBit(i + 1)) m.merge(ms.get(i).operator(), 1, Integer::sum);
        return m.isEmpty() ? "-" : m.toString();
    }

    static BitSet survivors(Analysis a) {
        BitSet s = new BitSet();
        s.set(0, a.ms.size());
        s.andNot(a.killable);
        return s;
    }

    static Rule cents(Rule r) {
        return r.withSchema(r.schema().withStep("Invoice", "total", 1).withStep("Customer", "creditLimit", 1)
                .withStep("Payment", "amount", 1));
    }

    static Rule hours(Rule r) {
        return r.withSchema(r.schema().withStep("Invoice", "dueDate", 1).withStep("Invoice", "issued", 1)
                .withStep("Customer", "since", 1).withStep("Payment", "date", 1));
    }

    @Test
    void runAll() throws Exception {
        List<Rule> twelve = Rules2.twelve();
        for (Rule r : twelve) Search.analyze(r, KEPT, CAP, 0); // JIT warm-up
        for (int i = 0; i < 3; i++) Search.analyze(Rules2.wideAll(10), KEPT, CAP, 0);

        task1(twelve);
        task2(twelve);
        task3(twelve);
        task4(twelve);
        task5();
        task6(twelve);

        System.out.println(out);
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target", "round2-report.txt"), out.toString());
    }

    // ---- task 1 -------------------------------------------------------------------------------------------

    void task1(List<Rule> rules) {
        p("==== TASK 1: PRESENTATION ALTERNATIVES (mutant set without ENUM_REPLACE) ====");
        p(String.format("%-30s %3s %4s %5s %4s | %3s %5s %4s | %3s %-28s | %4s %3s %3s %3s %4s | %s", "rule", "lvs", "mut",
                "kill", "surv", "A#", "Adist", "Abul", "B#", "B lost", "CD#", "ref", "row", "ext", "cells", "CD lost before extras"));
        Map<String, Analysis> byName = new LinkedHashMap<>();
        for (Rule r : rules) {
            Analysis a = Search.analyze(r, KEPT, CAP, 20_000);
            byName.put(r.name(), a);
            List<Cand> ga = Search.greedy(a.prod.killed(), a.prod.killers(), List.of());
            double dist = 0;
            for (int i = 1; i < ga.size(); i++) {
                int min = 99;
                for (int j = 0; j < i; j++) min = Math.min(min, Search.distance(ga.get(i).sc, ga.get(j).sc));
                dist += min;
            }
            int firstBullets = ga.isEmpty() ? 0 : ga.get(0).kills.cardinality();
            p(String.format("%-30s %3d %4d %5d %4d | %3d %5.2f %4d | %3d %-28s | %4d %3d %3d %3d %4d | %s", r.name(),
                    V2.leaves(r.cond()).size(), a.ms.size(), a.killable.cardinality(), survivors(a).cardinality(),
                    ga.size(), ga.size() > 1 ? dist / (ga.size() - 1) : 0, firstBullets, a.shownMin.size(),
                    ops(a.lostMin, a.ms), a.plan.refs.size() + a.plan.placed.size() + a.extras.size(),
                    a.plan.refs.size(), a.plan.placed.size(), a.extras.size(), a.shownFull.size() + a.extras.size(),
                    ops(a.lostFull, a.ms)));
            // the shown set (plus extras) must kill every killable mutant
            BitSet k = Search.kills(a.shownFull);
            k.or(Search.kills(a.extras));
            BitSet lost = (BitSet) a.killable.clone();
            lost.andNot(k);
            assertTrue(lost.isEmpty(), "CD shown set + extras must kill all killable mutants: " + r.name());
            // every survivor must be confirmed equivalent by the oracle, else it is a method limit
            if (!a.oracleHits.isEmpty()) p("   !! METHOD LIMIT in " + r.name() + ": oracle killed " + a.oracleHits.keySet());
        }
        p("columns: lvs=leaves, kill=killable mutants, surv=surviving (no counterexample in product, pool, oracle)");
        p("  A#=examples (round 1 greedy on full product), Adist=avg values changed vs nearest earlier example,");
        p("  Abul=explanation bullets on first example; B#=cases+one neighbour per boundary (1 value changed each);");
        p("  CD#=items in C and D = ref cases + boundary rows + extras; cells=distinct scenarios behind them.");
        int[] alt = {0, 0};
        for (Analysis a : byName.values())
            for (int i = 1; i < a.plan.refCands.size(); i++) {
                alt[0]++;
                alt[1] = Math.max(alt[1], a.plan.refCands.get(i).changes);
            }
        p("  other-cases (for any-of branches): " + alt[0] + " in total, max values changed vs typical case: " + alt[1]);
        for (String n : List.of("R01", "R03", "R06", "R08", "R10")) {
            Analysis a = byName.values().stream().filter(x -> x.r.name().startsWith(n)).findFirst().orElseThrow();
            p("");
            p("---- " + a.r.name() + " ----");
            p("RULE: " + Present.ruleText(a.r));
            p("[A] greedy set cover");
            out.append(Present.renderA(a, Search.greedy(a.prod.killed(), a.prod.killers(), List.of())));
            p("[B] typical case + one neighbour per boundary");
            out.append(Present.renderB(a));
            p("[C] boundary table");
            out.append(Present.renderC(a));
            p("[D] typical case + boundary rows (default view)");
            out.append(Present.renderD(a, false));
            p("[D on request] same, with the reason each value is shown");
            out.append(Present.renderD(a, true));
        }
        p("");
        p("---- remaining rules, [D] only ----");
        for (Analysis a : byName.values()) {
            if (List.of("R01", "R03", "R06", "R08", "R10").contains(a.r.name().substring(0, 3))) continue;
            p(a.r.name() + ": " + Present.ruleText(a.r));
            out.append(Present.renderD(a, false));
        }
    }

    // ---- task 2 -------------------------------------------------------------------------------------------

    void task2(List<Rule> twelve) {
        p("");
        p("==== TASK 2: SCALABILITY (neighbourhood pool vs full product) ====");
        p(String.format("%-32s %3s %4s %4s | %7s %7s %9s %8s | %10s %10s | %5s %5s %s", "rule", "lvs", "mut", "refs",
                "1-at-a", "pairs", "evals", "ms", "product", "prod ms", "poolK", "prodK", "killable lost by pool"));
        List<Rule> rules = new ArrayList<>();
        for (int n : new int[] {6, 10, 14, 20}) rules.add(Rules2.wideAll(n));
        rules.add(Rules2.wideAny(10));
        rules.add(Rules2.widePairs(5));
        rules.add(Rules2.widePairs(10));
        rules.addAll(twelve);
        rules.addAll(Rules2.reach());
        for (Rule r : rules) {
            Analysis a = Search.analyze(r, KEPT, CAP, 0);
            BitSet lost = (BitSet) a.prod.killed().clone();
            lost.andNot(a.pool.killed());
            p(String.format("%-32s %3d %4d %4d | %7d %7d %9d %8.2f | %10s %10s | %5d %5s %s", r.name(),
                    V2.leaves(r.cond()).size(), a.ms.size(), a.plan.refs.size(), a.pool.stage1(), a.pool.stage2(),
                    a.pool.evals(), a.pool.ms() + a.planMs, a.prod.capped() ? ">" + CAP : String.valueOf(a.prod.total()),
                    a.prod.capped() ? "skipped" : String.format("%.1f", a.prod.ms()), a.pool.killed().cardinality(),
                    a.prod.capped() ? "n/a" : String.valueOf(a.prod.killed().cardinality()),
                    a.prod.capped() ? "n/a (alive after pool: " + (a.ms.size() - a.pool.killed().cardinality()) + ")"
                            : ops(lost, a.ms)));
        }
        p("ms = plan (reference cases, boundary pairs) + pool; product cap " + CAP + " candidates.");
    }

    // ---- task 3 -------------------------------------------------------------------------------------------

    void task3(List<Rule> twelve) {
        p("");
        p("==== TASK 3: MUTATION SET ====");
        p("(a) drop one operator, pick examples by greedy set cover on the full product for the remaining operators,");
        p("    then count the dropped operator's killable mutants that the chosen examples do NOT kill (12 rules)");
        Map<String, int[]> stat = new TreeMap<>(); // generated, killable, notCaught, examplesWithout
        int base = 0;
        for (Rule r : twelve) {
            Analysis a = Search.analyze(r, Set.of(), CAP, 0);
            base += Search.greedy(a.prod.killed(), a.prod.killers(), List.of()).size();
            Set<String> names = new java.util.TreeSet<>();
            for (Mutant m : a.ms) names.add(m.operator());
            for (int i = 0; i < a.ms.size(); i++) {
                int[] s = stat.computeIfAbsent(a.ms.get(i).operator(), k -> new int[4]);
                s[0]++;
                if (a.prod.killed().get(i)) s[1]++;
            }
            for (String op : stat.keySet()) {
                BitSet universe = (BitSet) a.prod.killed().clone(), mine = new BitSet();
                for (int i = 0; i < a.ms.size(); i++)
                    if (a.ms.get(i).operator().equals(op) && a.prod.killed().get(i)) mine.set(i);
                universe.andNot(mine);
                List<Cand> chosen = Search.greedy(universe, a.prod.killers(), List.of());
                stat.get(op)[3] += chosen.size();
                mine.andNot(Search.kills(chosen));
                stat.get(op)[2] += mine.cardinality();
            }
        }
        p(String.format("%-18s %9s %8s %22s %26s", "operator dropped", "generated", "killable", "its mutants not caught",
                "examples needed (all=" + base + ")"));
        for (var e : stat.entrySet())
            p(String.format("%-18s %9d %8d %22d %26d", e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2],
                    e.getValue()[3]));
        p("(b) OP_BOUNDARY and the shift operators against each other, same method, both directions");
        for (Set<String> drop : List.of(Set.of("OP_BOUNDARY"), Set.of("THRESHOLD_SHIFT", "BOUND_SHIFT", "WINDOW_SHIFT"),
                Set.of("OP_FLIP", "ENUM_REPLACE"), Set.of("OP_FLIP", "ENUM_REPLACE", "OP_BOUNDARY"))) {
            int notCaught = 0, examples = 0, total = 0;
            for (Rule r : twelve) {
                Analysis a = Search.analyze(r, Set.of(), CAP, 0);
                BitSet universe = (BitSet) a.prod.killed().clone(), mine = new BitSet();
                for (int i = 0; i < a.ms.size(); i++)
                    if (drop.contains(a.ms.get(i).operator()) && a.prod.killed().get(i)) mine.set(i);
                universe.andNot(mine);
                List<Cand> chosen = Search.greedy(universe, a.prod.killers(), List.of());
                examples += chosen.size();
                total += mine.cardinality();
                mine.andNot(Search.kills(chosen));
                notCaught += mine.cardinality();
            }
            p(String.format("  drop %-48s -> %d of its %d killable mutants not caught; examples %d (all=%d)",
                    new java.util.TreeSet<>(drop), notCaught, total, examples, base));
        }
        p("(c) the structure-driven sets do not depend on the mutant set at all; mutants only CHECK them:");
        Map<String, Integer> lostMin = new TreeMap<>(), lostFull = new TreeMap<>();
        int itemsMin = 0, itemsFull = 0;
        for (Rule r : twelve) {
            Analysis a = Search.analyze(r, Set.of(), CAP, 0);
            itemsMin += a.shownMin.size();
            itemsFull += a.shownFull.size();
            for (int i = a.lostMin.nextSetBit(0); i >= 0; i = a.lostMin.nextSetBit(i + 1))
                lostMin.merge(a.ms.get(i).operator(), 1, Integer::sum);
            for (int i = a.lostFull.nextSetBit(0); i >= 0; i = a.lostFull.nextSetBit(i + 1))
                lostFull.merge(a.ms.get(i).operator(), 1, Integer::sum);
        }
        p("  one neighbour per boundary (at the limit):  " + itemsMin + " scenarios, mutants not killed: " + lostMin);
        p("  both sides of every boundary:               " + itemsFull + " scenarios, mutants not killed: " + lostFull);
        p("(d) reviewer-facing wording, one real instance per kept operator (taken from the runs above and task 5)");
        Map<String, String> wording = new TreeMap<>();
        List<Rule> all = new ArrayList<>(twelve);
        all.addAll(Rules2.reach());
        for (Rule r : all) {
            Analysis a = Search.analyze(r, KEPT, CAP, 0);
            List<Cand> shown = new ArrayList<>(a.shownFull);
            shown.addAll(a.extras);
            for (Cand c : shown)
                for (int i = c.kills.nextSetBit(0); i >= 0; i = c.kills.nextSetBit(i + 1))
                    wording.putIfAbsent(a.ms.get(i).operator(), Mut2.why(a.ms.get(i), c.fires) + "      (" + r.name().substring(0, 3) + ")");
        }
        wording.forEach((k, v) -> p(String.format("  %-18s %s", k, v)));
    }

    // ---- task 4 -------------------------------------------------------------------------------------------

    void task4(List<Rule> twelve) {
        p("");
        p("==== TASK 4: GRANULARITY ====");
        Rule r01 = twelve.get(0), r10 = twelve.get(9);
        p("R01, invoice total declared in whole dollars:");
        out.append(Present.renderD(Search.analyze(r01, KEPT, CAP, 0), false));
        p("R01, invoice total declared in cents:");
        out.append(Present.renderD(Search.analyze(cents(r01), KEPT, CAP, 0), false));
        p("R10, dates declared in days: see task 1. R10, dates declared in hours:");
        out.append(Present.renderD(Search.analyze(hours(r10), KEPT, CAP, 0), false));
        p("");
        p("Wrong declaration, 12 rules: examples built with the DECLARED step, mutants generated with the TRUE step");
        p(String.format("%-44s %9s %10s %7s %s", "case", "examples", "T-killable", "missed", "missed by operator / rows whose two values are not adjacent on the true grid"));
        wrong("money: true=cents, declared=whole dollars", twelve, true, false, false);
        wrong("money: true=whole dollars, declared=cents", twelve, false, true, false);
        wrong("dates: true=hours, declared=days", twelve, true, false, true);
        wrong("dates: true=days, declared=hours", twelve, false, true, true);
        wrong("control: declared = true (whole dollars)", twelve, false, false, false);
    }

    void wrong(String name, List<Rule> rules, boolean truthFine, boolean declaredFine, boolean dates) {
        int examples = 0, killable = 0, missed = 0, gaps = 0, rows = 0, offGrid = 0;
        Map<String, Integer> byOp = new TreeMap<>();
        for (Rule r : rules) {
            Rule fine = dates ? hours(r) : cents(r);
            Rule truth = truthFine ? fine : r, declared = declaredFine ? fine : r;
            Analysis d = Search.analyze(declared, KEPT, CAP, 0), t = Search.analyze(truth, KEPT, CAP, 0);
            List<Cand> shown = new ArrayList<>(d.shownFull);
            shown.addAll(d.extras);
            examples += shown.size();
            for (int m = t.killable.nextSetBit(0); m >= 0; m = t.killable.nextSetBit(m + 1)) {
                killable++;
                boolean dead = false;
                for (Cand c : shown)
                    if (V2.fires(truth, truth.cond(), c.facts) != V2.fires(truth, t.ms.get(m).cond(), c.facts)) dead = true;
                if (!dead) {
                    missed++;
                    byOp.merge(t.ms.get(m).operator(), 1, Integer::sum);
                }
            }
            for (Placed pl : d.plan.placed) {
                if (!(pl.b().no() instanceof Long no) || !(pl.b().yes() instanceof Long yes)) continue;
                rows++;
                long ts = Search.step(truth, pl.b().dim());
                if (Math.abs(yes - no) > ts) gaps++;
                if (no % ts != 0 || yes % ts != 0) offGrid++;
            }
        }
        p(String.format("%-44s %9d %10d %7d %s; non-adjacent rows %d of %d; rows with a value that cannot occur %d", name,
                examples, killable, missed, byOp, gaps, rows, offGrid));
    }

    // ---- task 5 -------------------------------------------------------------------------------------------

    void task5() {
        p("");
        p("==== TASK 5: REACH ====");
        for (Rule r : Rules2.reach()) {
            Analysis a = Search.analyze(r, KEPT, CAP, 30_000);
            BitSet surv = survivors(a);
            BitSet lostPool = (BitSet) a.prod.killed().clone();
            lostPool.andNot(a.pool.killed());
            p("");
            p("---- " + r.name() + " ----");
            p("RULE: " + Present.ruleText(r));
            p("  mutants " + a.ms.size() + ", killed by product " + a.prod.killed().cardinality() + " (" + a.prod.total()
                    + " candidates), by pool " + a.pool.killed().cardinality() + " (" + (a.pool.stage1() + a.pool.stage2())
                    + " candidates), pool lost vs product: " + ops(lostPool, a.ms) + "; typical case by "
                    + (a.plan.noBaseline ? "NOTHING (no firing case found)" : a.plan.fallback ? "FALLBACK search" : "interval picking"));
            out.append(Present.renderD(a, false));
            for (int m = surv.nextSetBit(0); m >= 0; m = surv.nextSetBit(m + 1)) {
                Mutant mu = a.ms.get(m);
                if (a.oracleHits.containsKey(m))
                    p("  SURVIVOR = METHOD LIMIT [" + mu.operator() + "] if " + mu.clause() + " -- random oracle found: "
                            + a.oracleHits.get(m));
                else p("  SURVIVOR (no counterexample in 30000 random fact sets) [" + mu.operator() + "] if " + mu.clause());
            }
        }
    }

    // ---- task 6 -------------------------------------------------------------------------------------------

    static List<String> lint(Analysis a) {
        List<String> l = new ArrayList<>();
        if (a.plan.noBaseline && !a.anyFiring) {
            l.add((a.prod.capped() ? "NO FIRING CASE FOUND (search capped)" : "NEVER FIRES: none of " + a.prod.total()
                    + " boundary candidates fires"));
            return l;
        }
        BitSet surv = survivors(a);
        for (int m = surv.nextSetBit(0); m >= 0; m = surv.nextSetBit(m + 1)) {
            Mutant mu = a.ms.get(m);
            if (!mu.operator().equals("DROP_CONDITION")) continue;
            List<Integer> parent = mu.path().subList(0, mu.path().size() - 1);
            boolean any = V2.at(a.r.cond(), parent) instanceof Any;
            l.add((any ? "DEAD ALTERNATIVE " : "REDUNDANT CONDITION ") + V2.label(a.r.cond(), mu.path()) + " ("
                    + Present.text(a.r, mu.path(), false) + ")" + (a.oracleHits.containsKey(m) ? "  !! FALSE POSITIVE per oracle" : ""));
        }
        return l;
    }

    void task6(List<Rule> twelve) {
        p("");
        p("==== TASK 6: LINTS ====");
        List<Rule> rules = new ArrayList<>(Rules2.lint());
        rules.addAll(twelve);
        rules.addAll(Rules2.reach());
        for (Rule r : rules) {
            Analysis a = Search.analyze(r, KEPT, CAP, 30_000);
            List<String> l = lint(a);
            p(String.format("%-44s %s", r.name(), l.isEmpty() ? "clean" : String.join(" | ", l)));
            if (r.name().startsWith("L")) p("      " + Present.ruleText(r) + "   [survivors " + survivors(a).cardinality()
                    + " of " + a.ms.size() + ", unplaced boundaries " + a.plan.unplaced + "]");
        }
    }
}
