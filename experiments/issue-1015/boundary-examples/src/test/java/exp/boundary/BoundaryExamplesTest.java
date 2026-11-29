package exp.boundary;

import exp.boundary.Finder.Example;
import exp.boundary.Finder.Result;
import exp.boundary.Finder.Survivor;
import exp.boundary.Model.Rule;
import exp.boundary.Mutator.Mutant;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class BoundaryExamplesTest {

    final StringBuilder out = new StringBuilder();

    void p(String s) {
        out.append(s).append('\n');
    }

    @Test
    void runAll() throws Exception {
        List<Rule> rules = new ArrayList<>(Rules.ten());
        rules.addAll(Rules.stretch());
        for (Rule r : rules) Finder.find(r, false); // JIT warm-up so timings are not dominated by first-call cost

        List<Result> results = new ArrayList<>();
        for (Rule r : rules) results.add(Finder.find(r));
        List<Result> stress = new ArrayList<>();
        for (int n : new int[] {4, 6, 8, 10}) stress.add(Finder.find(Rules.wide(n)));

        p("==== SUMMARY ====");
        p(String.format("%-30s %-14s %7s %6s %5s %7s %10s %10s %9s %8s", "rule", "dims", "mutants", "killed",
                "equiv", "unreach", "candidates", "evals", "ms", "examples"));
        for (Result r : results) p(row(r));
        p("---- combinatorics stress (conjunction of n comparisons on distinct properties) ----");
        for (Result r : stress) p(row(r));

        // per-operator stats, incl. "subsumed": killed anyway by the example set chosen WITHOUT that operator
        Map<String, int[]> ops = new TreeMap<>(); // generated, killed, equivalent, unreachable, notSubsumed
        for (Result r : results) {
            for (int m = 0; m < r.mutants().size(); m++) {
                int[] s = ops.computeIfAbsent(r.mutants().get(m).operator(), k -> new int[5]);
                s[0]++;
                if (r.killed().get(m)) s[1]++;
            }
            for (Survivor sv : r.survivors()) ops.get(r.mutants().get(sv.mutant()).operator())[sv.equivalent() ? 2 : 3]++;
            for (String op : ops.keySet()) {
                BitSet universe = (BitSet) r.killed().clone();
                BitSet mine = new BitSet();
                for (int m = 0; m < r.mutants().size(); m++)
                    if (r.mutants().get(m).operator().equals(op) && r.killed().get(m)) mine.set(m);
                if (mine.isEmpty()) continue;
                universe.andNot(mine);
                BitSet covered = new BitSet();
                for (int c : Finder.select(universe, r.killerChoices(), r.killerSets(), r.killerFires()))
                    covered.or(r.killerSets().get(c));
                mine.andNot(covered);
                ops.get(op)[4] += mine.cardinality();
            }
        }
        p("");
        p("==== PER OPERATOR (R01-R10 + S11-S12) ====");
        p(String.format("%-16s %9s %6s %5s %7s %s", "operator", "generated", "killed", "equiv", "unreach",
                "killed-mutants NOT caught by examples chosen without this operator"));
        for (var e : ops.entrySet()) {
            int[] s = e.getValue();
            p(String.format("%-16s %9d %6d %5d %7d %d", e.getKey(), s[0], s[1], s[2], s[3], s[4]));
        }

        for (Result r : results) detail(r);

        System.out.println(out);
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target", "boundary-report.txt"), out.toString());

        // sanity: every chosen example really distinguishes every mutant it claims to
        for (Result r : results) {
            BitSet covered = new BitSet();
            for (Example ex : r.examples()) {
                boolean o = Evaluator.fires(r.rule(), r.rule().cond(), ex.facts(), Model.NOW);
                assertEquals(ex.fires(), o);
                for (int m : ex.allKilled()) {
                    assertNotEquals(o, Evaluator.fires(r.rule(), r.mutants().get(m).cond(), ex.facts(), Model.NOW));
                    covered.set(m);
                }
            }
            assertEquals(r.killed(), covered, "selected examples must kill all killed mutants: " + r.rule().name());
        }
    }

    String row(Result r) {
        long eq = r.survivors().stream().filter(Survivor::equivalent).count();
        return String.format("%-30s %-14s %7d %6d %5d %7d %10d %10d %9.2f %8d%s", r.rule().name(), r.dims(),
                r.mutants().size(), r.killed().cardinality(), eq, r.survivors().size() - eq, r.candidates(),
                r.evaluations(), r.millis(), r.examples().size(), r.capped() ? " CAPPED" : "");
    }

    void detail(Result r) {
        Rule rule = r.rule();
        p("");
        p("==== " + rule.name() + " ====");
        p("RULE: fires when " + Renderer.phrase(rule, rule.cond()));
        for (Example ex : r.examples()) {
            p((ex.fires() ? "FIRES: " : "DOES NOT FIRE: ") + Renderer.facts(rule, ex.facts(), Model.NOW));
            for (int m : ex.newlyKilled())
                p("      - would " + (ex.fires() ? "NOT fire" : "fire") + " if the rule " + r.mutants().get(m).clause()
                        + "   [" + r.mutants().get(m).operator() + "]");
            int also = ex.allKilled().size() - ex.newlyKilled().size();
            if (also > 0) p("      (also distinguishes " + also + " mutation(s) already covered above)");
        }
        for (Survivor s : r.survivors()) {
            Mutant m = r.mutants().get(s.mutant());
            if (s.equivalent())
                p("SURVIVOR (equivalent? no counterexample in " + Finder.ORACLE_SAMPLES
                        + " wide random fact sets): rule " + m.clause() + "   [" + m.operator() + "]");
            else
                p("SURVIVOR (METHOD LIMIT - wide random search found: "
                        + Renderer.facts(rule, s.counterexample(), Model.NOW) + "): rule " + m.clause() + "   ["
                        + m.operator() + "]");
        }
    }
}
