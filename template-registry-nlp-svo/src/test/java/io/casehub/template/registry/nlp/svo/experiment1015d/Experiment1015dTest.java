package io.casehub.template.registry.nlp.svo.experiment1015d;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.CandidateTrace;
import io.casehub.template.registry.ElementKind;
import io.casehub.template.registry.ElementTrace;
import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.MatchingStrategy.PatternRef;
import io.casehub.template.registry.nlp.svo.StructuralMatcher;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import io.casehub.template.registry.nlp.svo.experiment1015d.Checker.ClauseStat;
import io.casehub.template.registry.nlp.svo.experiment1015d.Checker.Diag;
import io.casehub.template.registry.nlp.svo.experiment1015d.Checker.Result;
import io.casehub.template.registry.nlp.svo.experiment1015d.RuleMatcher.Ns;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THROWAWAY experiment (#1015 round 4). Runs every input through the round 3 prototype (by reflection) and through the
 * port that matches clauses with the REAL template matcher, and writes reports to target/experiment1015d/.
 */
class Experiment1015dTest {

    private static final String EXP3 = "/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3";
    private static final String C = "io.casehub.template.registry.nlp.svo.experiment1015c.";
    private static final Path OUT = Path.of("target", "experiment1015d");

    /** {file, default model} — the inputs named for round 4, then two extra authoring rounds. */
    private static final String[][] FILES = {
            {EXP3 + "/loop/authored-r3.md", "billing"},
            {EXP3 + "/negative-probes-v2.md", "billing"},
            {EXP3 + "/positive-probes-v2.md", "billing"},
            {EXP3 + "/corpus-smoke-v2.md", "travel"},
            {EXP3 + "/authored-round2-translated-v2.md", "billing"},
            {EXP3 + "/loop/authored-r1.md", "billing"},
            {EXP3 + "/loop/authored-r2.md", "billing"},
    };

    record Sec(String id, String model, String text, String noteOnly) {}

    record Out(String status, String tree, String diags) {}

    record Run(String file, Sec sec, Out out, List<ClauseStat> stats, long nanos) {}

    // ---------- reflection into round 3 ----------

    private static Object inv(Class<?> cls, Object target, String name, Object... args) throws Exception {
        for (Method m : cls.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                try {
                    return m.invoke(target, args);
                } catch (InvocationTargetException e) {
                    if (e.getCause() instanceof RuntimeException r) throw r;
                    throw e;
                }
            }
        }
        throw new NoSuchMethodException(cls + "." + name);
    }

    private static Object cModel(String name) throws Exception {
        return inv(Class.forName(C + "Model"), null, "load", Path.of(EXP3, "model-" + name + ".md"));
    }

    @SuppressWarnings("unchecked")
    private static Out runC(String text, Object model) {
        try {
            Object r = inv(Class.forName(C + "Checker"), null, "check", text, model);
            StringBuilder d = new StringBuilder();
            for (Object dg : (List<Object>) inv(r.getClass(), r, "diags")) d.append((String) inv(dg.getClass(), dg, "render"));
            return new Out((String) inv(r.getClass(), r, "status"), (String) inv(r.getClass(), r, "tree"), d.toString());
        } catch (Exception ex) {
            return new Out("CRASH", "", ex.toString());
        }
    }

    private static Out runD(String text, Model model, boolean v21) {
        try {
            Result r = Checker.check(text, model, v21);
            StringBuilder d = new StringBuilder();
            for (Diag dg : r.diags()) d.append(dg.render());
            return new Out(r.status(), r.tree(), d.toString());
        } catch (RuntimeException ex) {
            StringBuilder sb = new StringBuilder(ex.toString());
            for (int i = 0; i < Math.min(8, ex.getStackTrace().length); i++) sb.append("\n    at ").append(ex.getStackTrace()[i]);
            return new Out("CRASH", "", sb.toString());
        }
    }

    // ---------- inputs ----------

    private static List<Sec> sections(String file, String defaultModel) throws Exception {
        Map<String, List<String>> raw = new LinkedHashMap<>();
        List<String> cur = null;
        for (String l : Files.readAllLines(Path.of(file))) {
            Matcher h = Pattern.compile("^## (.+)$").matcher(l);
            if (h.matches()) { cur = new ArrayList<>(); raw.put(h.group(1).trim(), cur); continue; }
            if (cur != null) cur.add(l);
        }
        List<Sec> out = new ArrayList<>();
        for (var e : raw.entrySet()) {
            String mn = defaultModel;
            StringBuilder text = new StringBuilder();
            StringBuilder notes = new StringBuilder();
            boolean content = false;
            for (String l : e.getValue()) {
                if (l.startsWith("MODEL:")) mn = l.substring(6).trim();
                boolean drop = l.startsWith("MODEL:") || l.startsWith("> ");
                if (l.startsWith("> NOTE")) notes.append(l.substring(2)).append('\n');
                if (!drop && !l.isBlank()) content = true;
                text.append(drop ? "" : l).append('\n');
            }
            out.add(new Sec(e.getKey(), mn, text.toString(), !content && notes.length() > 0 ? notes.toString() : null));
        }
        return out;
    }

    private static Map<String, Model> dModels(List<Sec> secs) throws Exception {
        Map<String, Model> models = new LinkedHashMap<>();
        for (Sec s : secs) {
            if (!models.containsKey(s.model())) models.put(s.model(), Model.load(Path.of(EXP3, "model-" + s.model() + ".md")));
            for (String l : s.text().split("\n")) if (l.startsWith("Definition:")) Checker.registerTerm(models.get(s.model()), l);
        }
        return models;
    }

    private static Map<String, Object> cModels(List<Sec> secs) throws Exception {
        Map<String, Object> models = new LinkedHashMap<>();
        for (Sec s : secs) {
            if (!models.containsKey(s.model())) models.put(s.model(), cModel(s.model()));
            for (String l : s.text().split("\n")) if (l.startsWith("Definition:")) inv(Class.forName(C + "Checker"), null, "registerTerm", models.get(s.model()), l);
        }
        return models;
    }

    /** one pass of the port over a file. v21: NOTE-only sections are handed over as NOTE lines. */
    private static List<Run> passD(String file, String defaultModel, boolean v21) throws Exception {
        List<Sec> secs = sections(file, defaultModel);
        Map<String, Model> models = dModels(secs);
        List<Run> runs = new ArrayList<>();
        for (Sec s : secs) {
            int from = Checker.STATS.size();
            long t0 = System.nanoTime();
            Out o = runD(v21 && s.noteOnly() != null ? s.noteOnly() : s.text(), models.get(s.model()), v21);
            long dt = System.nanoTime() - t0;
            runs.add(new Run(Path.of(file).getFileName().toString(), s, o, new ArrayList<>(Checker.STATS.subList(from, Checker.STATS.size())), dt));
        }
        return runs;
    }

    private static String fence(String s) { return "```\n" + s.strip() + "\n```\n"; }

    private static String dist(List<Long> v) {
        if (v.isEmpty()) return "n=0";
        List<Long> s = new ArrayList<>(v);
        Collections.sort(s);
        double mean = s.stream().mapToLong(Long::longValue).average().orElse(0);
        return "n=" + s.size() + ", mean=" + String.format("%.1f", mean) + ", median=" + s.get(s.size() / 2) + ", p95=" + s.get(Math.min(s.size() - 1, (int) (s.size() * 0.95))) + ", max=" + s.get(s.size() - 1);
    }

    private static String fmt(MatchingStrategy.CompleteMatches cm) {
        List<String> out = new ArrayList<>();
        for (MatchingStrategy.CompleteMatch c : cm.matches()) {
            List<String> slots = new ArrayList<>();
            c.slots().forEach((k, v) -> slots.add(k + "=" + String.join(" ", Tok.surfaces(v))));
            out.add(c.ref().templateName() + "#" + c.ref().patternIndex() + "{" + String.join(";", slots) + "}");
        }
        return String.join(" | ", out);
    }

    // ---------- the experiment ----------

    @Test
    void all() throws Exception {
        Files.createDirectories(OUT);
        StringBuilder rep = new StringBuilder("# Experiment 1015d: rule path on the real template matcher\n\n");

        // ---- 0. tokenizer: round 3 Tok vs real tokenizer ----
        rep.append("## Tokenizer\n\n");
        int lines = 0, same = 0, rawSame = 0;
        List<String> tokDiffs = new ArrayList<>(), rawDiffs = new ArrayList<>();
        Set<String> seenBodies = new HashSet<>();
        for (String[] f : FILES) {
            for (Sec s : sections(f[0], f[1])) {
                for (String l : s.text().split("\n")) {
                    String t = l.strip();
                    if (!t.startsWith("- ") || !seenBodies.add(t)) continue;
                    String body = t.substring(2).strip();
                    lines++;
                    @SuppressWarnings("unchecked")
                    List<String> c = (List<String>) inv(Class.forName(C + "Tok"), null, "tokens", body);
                    List<String> d = Tok.tokens(body);
                    List<String> raw = Tok.normalise(Tok.OPEN_NLP.tokenize(Tok.prep(body)));
                    if (c.equals(d)) same++; else tokDiffs.add("`" + body + "`: round3 " + c + " real+pre-tokeniser " + d);
                    if (c.equals(raw)) rawSame++; else if (rawDiffs.size() < 25) rawDiffs.add("`" + body + "`: round3 " + c + " plain OpenNLP " + raw);
                }
            }
        }
        rep.append("Distinct item lines over all inputs: ").append(lines).append(". Same tokens as round 3 with OpenNLP behind the pre-tokeniser: ").append(same)
                .append("; with plain OpenNLP (no pre-tokeniser): ").append(rawSame).append(".\n\n");
        rep.append("Glued possessives split by the rule layer: ").append(Tok.gluedPossessive).append("; glued trailing punctuation: ").append(Tok.gluedPunctuation).append(" (counted over both variants).\n\n");
        rep.append("Differences with pre-tokeniser (").append(tokDiffs.size()).append("):\n\n");
        for (String s : tokDiffs) rep.append("- ").append(s).append('\n');
        rep.append("\nFirst differences with plain OpenNLP:\n\n");
        for (String s : rawDiffs) rep.append("- ").append(s).append('\n');
        rep.append("\nLiteral probes (surface/pos):\n\n");
        for (String probe : List.of("the invoice total is over $10,000", "the discount is 15%", "the due date is before 2024-03-01", "the drop-off branch of the rental is the pickup branch of the rental",
                "the customer's name is \"Acme  Corp, Inc.\"", "payment A's amount is over €500", "the amount is USD 500", "the amount is over 10k", "the price is 12.50", "order B is within 7 days of order A")) {
            rep.append("- `").append(probe).append("`\n  - plain OpenNLP: ").append(Tok.surfaces(Tok.OPEN_NLP.tokenize(probe)))
                    .append("\n  - with pre-tokeniser: ").append(Tok.REAL.tokenize(probe).stream().map(t -> t.surface() + "/" + t.pos()).toList()).append('\n');
        }
        System.out.println("EXP1015D tokenizer: lines=" + lines + " same=" + same + " plainOpenNlpSame=" + rawSame + " gluedPoss=" + Tok.gluedPossessive + " gluedPunct=" + Tok.gluedPunctuation);

        // ---- 1. equivalence ----
        rep.append("\n## Equivalence (round 3 prototype vs port on the real matcher, schema v2)\n\n");
        rep.append("| File | Sections | Identical (status, tree, diagnostics) | Status differs | Tree differs | Diagnostics only differ |\n|---|---|---|---|---|---|\n");
        StringBuilder diffs = new StringBuilder();
        Checker.COLLECT = true;
        Map<String, List<Run>> firstPass = new LinkedHashMap<>();
        int totSec = 0, totSame = 0, totStatus = 0, totTree = 0, totDiag = 0;
        Map<String, Integer> statusCounts = new TreeMap<>();
        for (String[] f : FILES) {
            List<Sec> secs = sections(f[0], f[1]);
            Map<String, Object> cm = cModels(secs);
            List<Run> runs = passD(f[0], f[1], false);
            firstPass.put(f[0], runs);
            int n = 0, id = 0, st = 0, tr = 0, dg = 0;
            for (int i = 0; i < secs.size(); i++) {
                Sec s = secs.get(i);
                Out c = runC(s.text(), cm.get(s.model()));
                Out d = runs.get(i).out();
                n++;
                statusCounts.merge(Path.of(f[0]).getFileName() + " " + d.status(), 1, Integer::sum);
                String kind = null;
                if (!c.status().equals(d.status())) { st++; kind = "STATUS"; }
                else if (!c.tree().equals(d.tree())) { tr++; kind = "TREE"; }
                else if (!c.diags().equals(d.diags())) { dg++; kind = "DIAGNOSTICS"; }
                else id++;
                if (kind != null) {
                    diffs.append("\n### ").append(Path.of(f[0]).getFileName()).append(" section ").append(s.id()).append(" — ").append(kind).append(" differs\n\n");
                    diffs.append("Input:\n\n").append(fence(s.text()));
                    diffs.append("\nRound 3: ").append(c.status()).append("\n\n").append(fence(c.status().equals("ACCEPTED") ? c.tree() : c.diags()));
                    diffs.append("\nPort: ").append(d.status()).append("\n\n").append(fence(d.status().equals("ACCEPTED") ? d.tree() : d.diags()));
                }
            }
            rep.append("| ").append(Path.of(f[0]).getFileName()).append(" | ").append(n).append(" | ").append(id).append(" | ").append(st).append(" | ").append(tr).append(" | ").append(dg).append(" |\n");
            System.out.println("EXP1015D equivalence " + Path.of(f[0]).getFileName() + ": sections=" + n + " identical=" + id + " statusDiff=" + st + " treeDiff=" + tr + " diagDiff=" + dg);
            totSec += n; totSame += id; totStatus += st; totTree += tr; totDiag += dg;
        }
        rep.append("| TOTAL | ").append(totSec).append(" | ").append(totSame).append(" | ").append(totStatus).append(" | ").append(totTree).append(" | ").append(totDiag).append(" |\n\n");
        rep.append("Port outcomes: ").append(statusCounts).append("\n");
        rep.append(diffs);
        System.out.println("EXP1015D equivalence TOTAL: sections=" + totSec + " identical=" + totSame + " statusDiff=" + totStatus + " treeDiff=" + totTree + " diagDiff=" + totDiag);
        System.out.println("EXP1015D outcomes: " + statusCounts);

        // ---- warm passes for timing; the last one is measured ----
        List<Run> measured = new ArrayList<>();
        for (int pass = 0; pass < 3; pass++) {
            measured.clear();
            Checker.STATS.clear();
            for (int i = 0; i < 5; i++) measured.addAll(passD(FILES[i][0], FILES[i][1], false));
        }
        List<ClauseStat> stats = new ArrayList<>();
        for (Run r : measured) stats.addAll(r.stats());

        // ---- 2. namespaces ----
        Ns condNs = null;
        Set<Ns> nss = new HashSet<>();
        for (ClauseStat s : stats) if (s.ns != null) { nss.add(s.ns); if (s.ns.name.equals("rule-conditions")) condNs = s.ns; }
        rep.append("\n## Namespaces registered (real TemplateNamespace / TemplateDefinition, indexed by SvoMatchingStrategy)\n\n");
        for (Ns ns : nss) rep.append("- ").append(ns.name).append(": ").append(ns.namespace.templates().size()).append(" templates, ").append(ns.shapes.size()).append(" patterns\n");
        rep.append("\nIndex build time, all namespaces of the run: ").append(RuleMatcher.buildNanos / 1_000_000).append(" ms. Tokenizer: ").append(Tok.calls).append(" calls, ")
                .append(Tok.nanos / 1_000_000).append(" ms total (").append(Tok.calls == 0 ? 0 : Tok.nanos / Tok.calls / 1000).append(" us per call, first call includes model loading).\n");
        System.out.println("EXP1015D namespaces: " + nss.stream().map(n -> n.name + "=" + n.shapes.size()).toList() + " buildMs=" + RuleMatcher.buildNanos / 1_000_000 + " tokCalls=" + Tok.calls + " tokMs=" + Tok.nanos / 1_000_000);

        // ---- 3. ambiguity (task 5) ----
        rep.append("\n## Ambiguity on the real matcher (5 named inputs, ").append(stats.size()).append(" clauses)\n\n");
        List<Long> structural = new ArrayList<>(), survAl = new ArrayList<>(), readings = new ArrayList<>(), distinct = new ArrayList<>();
        int multiStructural = 0, multiSurv = 0, multiDistinct = 0, zero = 0, one = 0;
        StringBuilder amb = new StringBuilder();
        for (Run r : measured) for (ClauseStat s : r.stats()) {
            structural.add((long) s.structural); survAl.add((long) s.survivingAlignments); readings.add((long) s.readings); distinct.add((long) s.distinct);
            if (s.structural > 1) multiStructural++;
            if (s.survivingAlignments > 1) multiSurv++;
            if (s.distinct == 0) zero++;
            if (s.distinct == 1) one++;
            if (s.distinct > 1) { multiDistinct++; amb.append("- ").append(r.file()).append(" §").append(r.sec().id()).append(" `").append(s.text).append("` -> ").append(s.trees).append('\n'); }
        }
        rep.append("- structural (template, pattern, alignment) matches per clause: ").append(dist(structural)).append("; clauses with more than one: ").append(multiStructural).append('\n');
        rep.append("- alignments that survive resolution and type checking per clause: ").append(dist(survAl)).append("; clauses with more than one: ").append(multiSurv).append('\n');
        rep.append("- readings per clause before de-duplication: ").append(dist(readings)).append('\n');
        rep.append("- distinct trees per clause: 0 -> ").append(zero).append(" clauses, 1 -> ").append(one).append(", more than 1 -> ").append(multiDistinct).append("\n\n");
        rep.append("Clauses with more than one surviving distinct tree:\n\n").append(amb.length() == 0 ? "(none)\n" : amb);
        System.out.println("EXP1015D ambiguity: clauses=" + stats.size() + " structural{" + dist(structural) + "} multiStructural=" + multiStructural + " survivingAlignments{" + dist(survAl) + "} multiSurviving=" + multiSurv
                + " distinct0=" + zero + " distinct1=" + one + " distinctMany=" + multiDistinct);

        // ---- 4. cost (task 6) ----
        rep.append("\n## Cost on the real matcher (third pass, warm JVM)\n\n");
        List<Long> steps = new ArrayList<>(), drySteps = new ArrayList<>(), matchUs = new ArrayList<>(), clauseUs = new ArrayList<>(), toks = new ArrayList<>();
        ClauseStat worstSteps = null, worstClause = null, worstDry = null;
        int capped = 0;
        for (ClauseStat s : stats) {
            steps.add(s.steps); drySteps.add(s.drySteps); matchUs.add(s.matchNanos / 1000); clauseUs.add(s.clauseNanos / 1000); toks.add((long) s.tokens);
            if (worstSteps == null || s.steps > worstSteps.steps) worstSteps = s;
            if (worstClause == null || s.clauseNanos > worstClause.clauseNanos) worstClause = s;
            if (worstDry == null || s.drySteps > worstDry.drySteps) worstDry = s;
            if (s.capped) capped++;
        }
        List<Long> ruleSteps = new ArrayList<>(), ruleUs = new ArrayList<>(), ruleMatchUs = new ArrayList<>();
        Run worstRule = null;
        for (Run r : measured) {
            long st = 0, mu = 0;
            for (ClauseStat s : r.stats()) { st += s.steps + s.drySteps; mu += (s.matchNanos + s.dryMatchNanos) / 1000; }
            ruleSteps.add(st); ruleMatchUs.add(mu); ruleUs.add(r.nanos() / 1000);
            if (worstRule == null || r.nanos() > worstRule.nanos()) worstRule = r;
        }
        rep.append("- tokens per clause: ").append(dist(toks)).append('\n');
        rep.append("- alignment search steps per clause (all patterns of the namespace, first match only): ").append(dist(steps)).append('\n');
        rep.append("- extra steps per clause spent in diagnostics (re-matching candidate repairs): ").append(dist(drySteps)).append('\n');
        rep.append("- matcher wall time per clause, microseconds: ").append(dist(matchUs)).append('\n');
        rep.append("- whole clause (match + resolution + types + diagnostics), microseconds: ").append(dist(clauseUs)).append('\n');
        rep.append("- per rule section: steps ").append(dist(ruleSteps)).append("; matcher microseconds ").append(dist(ruleMatchUs)).append("; whole check microseconds ").append(dist(ruleUs)).append('\n');
        rep.append("- worst clause by steps: `").append(worstSteps.text).append("` (").append(worstSteps.tokens).append(" tokens, ").append(worstSteps.steps).append(" steps, ").append(worstSteps.matchNanos / 1000).append(" us)\n");
        rep.append("- worst clause by time: `").append(worstClause.text).append("` (").append(worstClause.clauseNanos / 1000).append(" us, ").append(worstClause.dryCalls).append(" repair attempts, ").append(worstClause.drySteps).append(" repair steps)\n");
        rep.append("- worst clause by repair steps: `").append(worstDry.text).append("` (").append(worstDry.drySteps).append(" steps in ").append(worstDry.dryCalls).append(" attempts)\n");
        rep.append("- worst rule: ").append(worstRule.file()).append(" §").append(worstRule.sec().id()).append(" (").append(worstRule.nanos() / 1000).append(" us)\n");
        rep.append("- clauses that hit the step cap of ").append(RuleMatcher.MAX_STEPS).append(": ").append(capped).append('\n');
        System.out.println("EXP1015D cost: tokens{" + dist(toks) + "} steps{" + dist(steps) + "} drySteps{" + dist(drySteps) + "} matchUs{" + dist(matchUs) + "} clauseUs{" + dist(clauseUs) + "}");
        System.out.println("EXP1015D cost per rule: steps{" + dist(ruleSteps) + "} matchUs{" + dist(ruleMatchUs) + "} checkUs{" + dist(ruleUs) + "} capped=" + capped);
        System.out.println("EXP1015D worst: steps `" + worstSteps.text + "` " + worstSteps.steps + " tokens=" + worstSteps.tokens + "; time `" + worstClause.text + "` " + worstClause.clauseNanos / 1000 + "us dry=" + worstClause.dryCalls + "; rule " + worstRule.file() + " §" + worstRule.sec().id() + " " + worstRule.nanos() / 1000 + "us");

        // synthetic worst case: long clause, many slots
        StringBuilder growth = new StringBuilder();
        for (int n : new int[] {10, 20, 40, 80, 160}) {
            List<String> t = new ArrayList<>();
            for (int i = 0; i < n; i++) t.add(i % 5 == 2 ? "is" : i % 7 == 3 ? "of" : i % 11 == 5 ? "within" : "w" + i);
            long t0 = System.nanoTime();
            MatchingStrategy.CompleteMatches cm = RuleMatcher.STRATEGY.matchAllComplete(condNs.index, Tok.toAnnotated(t), true, RuleMatcher.MAX_STEPS);
            long us = (System.nanoTime() - t0) / 1000;
            growth.append("- ").append(n).append(" tokens: ").append(cm.steps()).append(" steps, ").append(cm.matches().size()).append(" complete matches, ").append(us).append(" us, capped=").append(cm.capped()).append('\n');
            System.out.println("EXP1015D synthetic: tokens=" + n + " steps=" + cm.steps() + " matches=" + cm.matches().size() + " us=" + us + " capped=" + cm.capped());
        }
        rep.append("\nSynthetic long clauses against the condition namespace (every 5th token 'is', some 'of' / 'within'):\n\n").append(growth);
        StringBuilder adv = new StringBuilder();
        for (int reps : new int[] {2, 4, 8, 16, 32, 64}) {
            List<String> t = new ArrayList<>();
            for (int i = 0; i < reps; i++) t.addAll(List.of("a", "is", "within", "b", "of"));
            t.add("c");
            long t0 = System.nanoTime();
            MatchingStrategy.CompleteMatches cm = RuleMatcher.STRATEGY.matchAllComplete(condNs.index, Tok.toAnnotated(t), true, RuleMatcher.MAX_STEPS);
            long us = (System.nanoTime() - t0) / 1000;
            adv.append("- ").append(t.size()).append(" tokens: ").append(cm.steps()).append(" steps, ").append(cm.matches().size()).append(" complete matches, ").append(us).append(" us, capped=").append(cm.capped()).append('\n');
            System.out.println("EXP1015D adversarial: tokens=" + t.size() + " steps=" + cm.steps() + " matches=" + cm.matches().size() + " us=" + us + " capped=" + cm.capped());
        }
        rep.append("\nAdversarial clauses ('a is within b of' repeated, so every literal of a three-slot pattern recurs):\n\n").append(adv);
        // tokenizer cost without the cache
        long tk0 = System.nanoTime();
        int tkN = 0;
        for (String body : seenBodies) { Tok.REAL.tokenize(Tok.prep(body.substring(2))); tkN++; }
        long tkUs = (System.nanoTime() - tk0) / 1000 / Math.max(1, tkN);
        rep.append("\nReal tokenizer (OpenNLP tokenise + POS + lemma behind the pre-tokeniser), warm, uncached: ").append(tkUs).append(" us per item line (").append(tkN).append(" lines).\n");
        System.out.println("EXP1015D tokenizer warm: usPerLine=" + tkUs + " lines=" + tkN);
        rep.append("\nEvent clauses are a third namespace per model (billing: 5 fixed clauses + '<event> occurs'; travel: 2 + 1).\n");

        // ---- 5. existing machinery (task 4) ----
        rep.append("\n## Existing machinery measured on the same clauses\n\n");
        SvoMatchingStrategy trieStrategy = new SvoMatchingStrategy(0.3, 1);
        Map<Ns, MatchingStrategy.Index> trieIdx = new HashMap<>();
        int n = 0, kwDropMatched = 0, kwDropSurv = 0, kwDropWinner = 0, trDropMatched = 0, trDropSurv = 0, trDropWinner = 0;
        long kwSelected = 0, trSelected = 0, patterns = 0;
        int withWinner = 0, wAbsent = 0, wBelow = 0, wUniqueTop = 0, wTiedTop = 0, wNotTop = 0, rejected = 0, greedyAccepts = 0;
        int traceN = 0, traceAgree = 0;
        List<String> kwExamples = new ArrayList<>(), trExamples = new ArrayList<>(), notTopExamples = new ArrayList<>(), greedyExamples = new ArrayList<>();
        int eventWinners = 0;
        for (ClauseStat s0 : stats) {
            if (s0.ns == null) continue;
            if (s0.winner != null && !s0.ns.shapes.containsKey(s0.winner)) { eventWinners++; continue; }
            // only the condition / action namespace is looked at here; event-clause templates are left out
            ClauseStat s = new ClauseStat(s0.mode, s0.text, s0.tokens);
            s.ns = s0.ns; s.winner = s0.winner; s.distinct = s0.distinct; s.nearest = s0.nearest;
            for (PatternRef r0 : s0.matched) if (s.ns.shapes.containsKey(r0)) s.matched.add(r0);
            for (PatternRef r0 : s0.surviving) if (s.ns.shapes.containsKey(r0)) s.surviving.add(r0);
            n++;
            List<AnnotatedToken> real = Tok.annotated(s.text);
            Set<PatternRef> kw = new HashSet<>(RuleMatcher.STRATEGY.selectCandidates(s.ns.index, real));
            MatchingStrategy.Index ti = trieIdx.computeIfAbsent(s.ns, k -> trieStrategy.buildIndex(k.namespace, Tok.REAL));
            Set<PatternRef> tr = new HashSet<>(trieStrategy.selectCandidates(ti, real));
            kwSelected += kw.size(); trSelected += tr.size(); patterns += s.ns.shapes.size();
            if (!kw.containsAll(s.matched)) kwDropMatched++;
            if (!kw.containsAll(s.surviving)) kwDropSurv++;
            if (s.winner != null && !kw.contains(s.winner)) { kwDropWinner++; if (kwExamples.size() < 12) kwExamples.add("`" + s.text + "` winner " + s.ns.shapes.get(s.winner).display() + "; token lemmas " + real.stream().map(AnnotatedToken::lemma).toList()); }
            if (!tr.containsAll(s.matched)) trDropMatched++;
            if (!tr.containsAll(s.surviving)) trDropSurv++;
            if (s.winner != null && !tr.contains(s.winner)) { trDropWinner++; if (trExamples.size() < 12) trExamples.add("`" + s.text + "` winner " + s.ns.shapes.get(s.winner).display()); }
            // greedy lemma match + score, as the registry's best-score path sees each pattern
            double top = 0, wScore = -1;
            List<PatternRef> tops = new ArrayList<>();
            for (PatternRef ref : s.ns.shapes.keySet()) {
                Optional<MatchingStrategy.MatchResult> g = RuleMatcher.STRATEGY.match(s.ns.index, ref, real);
                if (g.isEmpty()) continue;
                double sc = g.get().score();
                if (ref.equals(s.winner)) wScore = sc;
                if (sc > top) { top = sc; tops.clear(); }
                if (sc == top) tops.add(ref);
            }
            if (s.winner != null) {
                withWinner++;
                if (wScore < 0) wAbsent++;
                else if (wScore <= 0.5) wBelow++;
                else if (wScore == top && tops.size() == 1) wUniqueTop++;
                else if (wScore == top) wTiedTop++;
                else { wNotTop++; if (notTopExamples.size() < 8) notTopExamples.add("`" + s.text + "` winner " + s.ns.shapes.get(s.winner).display() + " score " + wScore + ", top " + top + " " + tops.stream().map(r -> s.ns.shapes.get(r).display()).toList()); }
            } else if (s.distinct == 0) {
                rejected++;
                if (top > 0.5) { greedyAccepts++; if (greedyExamples.size() < 8) greedyExamples.add("`" + s.text + "` -> " + s.ns.shapes.get(tops.get(0)).display() + " score " + top); }
            }
            // nearest form from traceAll (greedy element traces) vs the round 3 nearest-form score
            if (s.distinct == 0 && s.mode.equals("COND") && s.nearest != null) {
                traceN++;
                double bestSc = -1e9;
                String bestDisplay = null;
                for (CandidateTrace ct : RuleMatcher.STRATEGY.traceAll(s.ns.index, s.ns.name, real, 0.5)) {
                    if (ct.elements().isEmpty()) continue;
                    int ok = 0, miss = 0;
                    for (ElementTrace et : ct.elements()) if (et.kind() == ElementKind.LITERAL) { if (et.matched()) ok++; else miss++; }
                    double sc = ok - 0.5 * miss;
                    if (sc > bestSc) { bestSc = sc; bestDisplay = s.ns.shapes.get(new PatternRef(ct.templateName(), ct.patternIndex())).display(); }
                }
                if (s.nearest.equals(bestDisplay)) traceAgree++;
            }
        }
        rep.append("Clauses matched against a condition or action namespace: ").append(n).append(" (").append(withWinner).append(" with exactly one tree, ").append(rejected).append(" with none; ").append(eventWinners).append(" more were event clauses and are left out).\n\n");
        rep.append("- keyword-affinity filter (threshold 0.3): passes ").append(String.format("%.1f", 100.0 * kwSelected / patterns)).append("% of patterns on average; drops at least one completely matching pattern in ")
                .append(kwDropMatched).append(" clauses, a pattern that survives resolution in ").append(kwDropSurv).append(", the winning pattern in ").append(kwDropWinner).append(".\n");
        for (String e : kwExamples) rep.append("  - ").append(e).append('\n');
        rep.append("- DiscriminationTrie (forced on with activation threshold 1): passes ").append(String.format("%.1f", 100.0 * trSelected / patterns)).append("% of patterns on average; drops at least one completely matching pattern in ")
                .append(trDropMatched).append(" clauses, a surviving pattern in ").append(trDropSurv).append(", the winning pattern in ").append(trDropWinner).append(".\n");
        for (String e : trExamples) rep.append("  - ").append(e).append('\n');
        rep.append("- greedy lemma match() + score, on the ").append(withWinner).append(" clauses with one tree: winning pattern not matched at all ").append(wAbsent).append("; matched with score <= 0.5 ").append(wBelow)
                .append("; the unique top score ").append(wUniqueTop).append("; tied for top with other patterns ").append(wTiedTop).append("; outscored by another pattern ").append(wNotTop).append(".\n");
        for (String e : notTopExamples) rep.append("  - ").append(e).append('\n');
        rep.append("- on the ").append(rejected).append(" clauses the rule path rejects, greedy match() gives some pattern a score above the 0.5 threshold in ").append(greedyAccepts).append(".\n");
        for (String e : greedyExamples) rep.append("  - ").append(e).append('\n');
        rep.append("- nearest form for a rejected condition: traceAll-based ranking (matched minus half of missed literal traces) names the same form as the round 3 literal-sequence score in ").append(traceAgree).append(" of ").append(traceN).append(".\n");
        System.out.println("EXP1015D filter: clauses=" + n + " kwPass%=" + String.format("%.1f", 100.0 * kwSelected / patterns) + " kwDropMatched=" + kwDropMatched + " kwDropSurviving=" + kwDropSurv + " kwDropWinner=" + kwDropWinner
                + " triePass%=" + String.format("%.1f", 100.0 * trSelected / patterns) + " trieDropMatched=" + trDropMatched + " trieDropSurviving=" + trDropSurv + " trieDropWinner=" + trDropWinner);
        System.out.println("EXP1015D greedy: withWinner=" + withWinner + " absent=" + wAbsent + " below=" + wBelow + " uniqueTop=" + wUniqueTop + " tiedTop=" + wTiedTop + " notTop=" + wNotTop + " rejected=" + rejected + " greedyAccepts=" + greedyAccepts
                + " traceNearestAgree=" + traceAgree + "/" + traceN);

        // ---- export for the registry-module test ----
        StringBuilder nsOut = new StringBuilder();
        for (String[] e : condNs.entries) nsOut.append(e[0]).append('\t').append(e[1]).append('\n');
        Files.writeString(OUT.resolve("cond-namespace.tsv"), nsOut.toString());
        StringBuilder clOut = new StringBuilder();
        Set<String> seenClause = new HashSet<>();
        for (ClauseStat s : stats) {
            if (s.ns != condNs || !seenClause.add(s.text) || s.text.contains("\t")) continue;
            MatchingStrategy.CompleteMatches cm = RuleMatcher.STRATEGY.matchAllComplete(condNs.index, Tok.toAnnotated(Tok.tokens(s.text)), true, RuleMatcher.MAX_STEPS);
            clOut.append(s.text).append('\t').append(fmt(cm)).append('\t').append(s.winner == null ? "-" : s.winner.templateName()).append('\n');
        }
        Files.writeString(OUT.resolve("cond-clauses.tsv"), clOut.toString());

        // ---- 6. variant: optional parts ----
        Checker.COLLECT = false;
        Checker.USE_OPTIONALS = true;
        int optSec = 0, optDiff = 0;
        StringBuilder optOut = new StringBuilder();
        try {
            for (String[] f : FILES) {
                List<Run> base = firstPass.get(f[0]);
                List<Run> opt = passD(f[0], f[1], false);
                for (int i = 0; i < base.size(); i++) {
                    optSec++;
                    if (!base.get(i).out().status().equals(opt.get(i).out().status()) || !base.get(i).out().tree().equals(opt.get(i).out().tree())) {
                        optDiff++;
                        optOut.append("- ").append(base.get(i).file()).append(" §").append(base.get(i).sec().id()).append(": ").append(base.get(i).out().status()).append(" -> ").append(opt.get(i).out().status()).append('\n');
                    }
                }
            }
        } finally {
            Checker.USE_OPTIONALS = false;
        }
        rep.append("\n## Variant: '[the last]' as an optional part (44 condition patterns instead of 46)\n\nSections: ").append(optSec).append("; status or tree differs from the 46-pattern port: ").append(optDiff).append("\n").append(optOut);
        System.out.println("EXP1015D optionals variant: sections=" + optSec + " differ=" + optDiff);

        Files.writeString(OUT.resolve("report.md"), rep.toString());
        System.out.println("EXP1015D report: " + OUT.resolve("report.md").toAbsolutePath());
    }

    /** Task 7: schema v2.1 on the port. */
    @Test
    void schemaV21() throws Exception {
        Files.createDirectories(OUT);
        StringBuilder rep = new StringBuilder("# Experiment 1015d: schema v2.1 on the port\n\n");
        for (String file : List.of(EXP3 + "/loop/authored-r3.md", EXP3 + "/loop/authored-r1.md")) {
            List<Run> v2 = passD(file, "billing", false);
            List<Run> v21 = passD(file, "billing", true);
            Map<String, Integer> c2 = new TreeMap<>(), c21 = new TreeMap<>();
            int statusChanged = 0, treeChanged = 0, diagChanged = 0;
            StringBuilder det = new StringBuilder();
            for (int i = 0; i < v2.size(); i++) {
                Out a = v2.get(i).out(), b = v21.get(i).out();
                c2.merge(a.status(), 1, Integer::sum);
                c21.merge(b.status(), 1, Integer::sum);
                String ta = a.tree().replaceAll("(?m)^.*fires once per:.*\\n", ""), tb = b.tree().replaceAll("(?m)^.*fires when matched;.*\\n", "");
                String kind = !a.status().equals(b.status()) ? "status " + a.status() + " -> " + b.status() : !ta.equals(tb) ? "tree" : !a.diags().equals(b.diags()) ? "diagnostics" : null;
                if (kind == null) continue;
                if (kind.startsWith("status")) statusChanged++; else if (kind.equals("tree")) treeChanged++; else diagChanged++;
                det.append("\n### ").append(Path.of(file).getFileName()).append(" §").append(v2.get(i).sec().id()).append(": ").append(kind).append("\n\n");
                if (!kind.startsWith("status") || !b.status().equals("DECLINED")) {
                    det.append("v2:\n\n").append(fence(a.status().equals("ACCEPTED") ? a.tree() : a.diags())).append("\nv2.1:\n\n").append(fence(b.status().equals("ACCEPTED") ? b.tree() : b.diags()));
                }
            }
            rep.append("## ").append(Path.of(file).getFileName()).append("\n\nv2: ").append(c2).append("; v2.1: ").append(c21).append(". Sections whose status changed: ").append(statusChanged)
                    .append("; tree changed (other than the firing line): ").append(treeChanged).append("; only diagnostics changed: ").append(diagChanged).append("\n").append(det).append('\n');
            System.out.println("EXP1015D v2.1 " + Path.of(file).getFileName() + ": v2=" + c2 + " v2.1=" + c21 + " statusChanged=" + statusChanged + " treeChanged=" + treeChanged + " diagChanged=" + diagChanged);
        }

        rep.append("## Probes for the v2.1 forms\n");
        String[][] probes = {
                {"on-or-before", "billing", "Rule: p\nWhen all of the following hold:\n- a customer has an invoice\n- the customer has a payment\n- the payment date is on or before the invoice due date\n- the invoice due date is on or after the payment date\nthen:\n- notify account manager about the customer\n"},
                {"on-or-after-date-literal", "billing", "Rule: p\nWhen all of the following hold:\n- a customer has a payment\n- the payment date is on or after 2024-01-01\nthen:\n- notify account manager about the customer\n"},
                {"count-before-anchor", "travel", "Rule: p\nWhen all of the following hold:\n- a withdrawal A occurs\n- the number of withdrawals of the account of withdrawal A in the 60 seconds before withdrawal A is at least 3\nthen:\n- report the account of withdrawal A\n"},
                {"count-within-anchor", "travel", "Rule: p\nWhen all of the following hold:\n- a withdrawal A occurs\n- the number of withdrawals of the account of withdrawal A within 60 seconds of withdrawal A is at least 3\nthen:\n- report the account of withdrawal A\n"},
                {"absence-before-anchor", "travel", "Rule: p\nWhen all of the following hold:\n- a withdrawal occurs\n- the account of the withdrawal has had no login in the 60 seconds before the withdrawal\nthen:\n- report the withdrawal\n"},
                {"presence-within-anchor", "travel", "Rule: p\nWhen all of the following hold:\n- a withdrawal occurs\n- the account of the withdrawal has had a fraud warning within 10 minutes of the withdrawal\nthen:\n- report the withdrawal\n"},
                {"anchor-not-a-date", "travel", "Rule: p\nWhen all of the following hold:\n- a withdrawal occurs\n- the account of the withdrawal has had no login in the 60 seconds before the account of the withdrawal\nthen:\n- report the withdrawal\n"},
                {"now-window-still-works", "travel", "Rule: p\nWhen all of the following hold:\n- a withdrawal occurs\n- the number of withdrawals of the account of the withdrawal in the last 60 seconds is at least 3\nthen:\n- report the withdrawal\n"},
                {"decline", "billing", "NOTE: a definition with two subjects is not supported; nothing written.\n"},
                {"note-after-rule-is-not-a-decline", "billing", "Rule: p\nWhen all of the following hold:\n- there is a customer\nthen:\n- suspend the customer\nNOTE: dropped the second half.\n"},
                {"none-of-sibling-reference", "billing", "Rule: p\nWhen all of the following hold:\n- there is a customer\n- none of:\n  - the customer has an order\n  - the order amount is over $200\nthen:\n- notify account manager about the customer\n"},
                {"none-of-reference-from-outside", "billing", "Rule: p\nWhen all of the following hold:\n- there is a customer\n- none of:\n  - the customer has an order\n- the order amount is over $200\nthen:\n- notify account manager about the customer\n"},
                {"none-of-nested-all-of", "billing", "Rule: p\nWhen all of the following hold:\n- there is a customer\n- none of:\n  - all of:\n    - the customer has an order\n    - the order amount is over $200\nthen:\n- notify account manager about the customer\n"},
                {"any-of-reference-keeps-old-advice", "billing", "Rule: p\nWhen all of the following hold:\n- there is a customer\n- any of:\n  - the customer has an order\n  - the customer is suspended\n- the order amount is over $200\nthen:\n- notify account manager about the customer\n"},
        };
        for (String[] p : probes) {
            Model m = Model.load(Path.of(EXP3, "model-" + p[1] + ".md"));
            Out o2 = runD(p[2], m, false);
            Out o = runD(p[2], Model.load(Path.of(EXP3, "model-" + p[1] + ".md")), true);
            rep.append("\n### ").append(p[0]).append(" — v2.1: ").append(o.status()).append(" (v2: ").append(o2.status()).append(")\n\n").append(fence(p[2])).append('\n').append(fence(o.tree() + o.diags()));
            System.out.println("EXP1015D v2.1 probe " + p[0] + ": v2.1=" + o.status() + " v2=" + o2.status());
        }
        Files.writeString(OUT.resolve("report-v21.md"), rep.toString());
        System.out.println("EXP1015D report: " + OUT.resolve("report-v21.md").toAbsolutePath());
    }

    /** the additions to the real matcher, directly. */
    @Test
    void matcherApi() {
        StructuralMatcher over = StructuralMatcher.compile("${property} is over ${value}", Tok.REAL);
        StructuralMatcher.AlignmentResult r = over.matchAllComplete(Tok.toAnnotated(Tok.tokens("the total of the invoice is over $10,000")), StructuralMatcher.LiteralMode.SURFACE, 10_000);
        assertEquals(1, r.alignments().size());
        assertEquals(List.of("$10,000"), Tok.surfaces(r.alignments().get(0).slots().get("value")));
        assertFalse(r.capped());

        // all alignments: two places where "is" can be the literal
        StructuralMatcher is = StructuralMatcher.compile("${property} is ${value}", Tok.REAL);
        assertEquals(2, is.matchAllComplete(Tok.toAnnotated(List.of("x", "is", "y", "is", "z")), StructuralMatcher.LiteralMode.SURFACE, 10_000).alignments().size());

        // complete: trailing tokens are not ignored, missing tokens are not forgiven
        assertEquals(0, StructuralMatcher.compile("there is ${thing}", Tok.REAL).matchAllComplete(Tok.toAnnotated(List.of("there", "is")), StructuralMatcher.LiteralMode.SURFACE, 10_000).alignments().size());

        // surface vs lemma literals
        List<AnnotatedToken> was = Tok.REAL.tokenize("the total was over 500");
        assertEquals(0, over.matchAllComplete(was, StructuralMatcher.LiteralMode.SURFACE, 10_000).alignments().size());
        System.out.println("EXP1015D lemma mode accepts 'was' for 'is': " + over.matchAllComplete(was, StructuralMatcher.LiteralMode.LEMMA, 10_000).alignments().size()
                + " (lemmas " + was.stream().map(AnnotatedToken::lemma).toList() + ")");

        // optional segment: taken as a whole or skipped
        StructuralMatcher had = StructuralMatcher.compile("${owner} has had no ${things} in [the last] ${duration}", Tok.REAL);
        List<String> a = new ArrayList<>();
        for (StructuralMatcher.Alignment al : had.matchAllComplete(Tok.toAnnotated(Tok.tokens("the customer has had no payment in the last 90 days")), StructuralMatcher.LiteralMode.SURFACE, 10_000).alignments())
            a.add(String.join(" ", Tok.surfaces(al.slots().get("duration"))));
        assertEquals(List.of("the last 90 days", "90 days"), a);
        List<String> b = new ArrayList<>();
        for (StructuralMatcher.Alignment al : had.matchAllComplete(Tok.toAnnotated(Tok.tokens("the customer has had no payment in the 90 days")), StructuralMatcher.LiteralMode.SURFACE, 10_000).alignments())
            b.add(String.join(" ", Tok.surfaces(al.slots().get("duration"))));
        assertEquals(List.of("the 90 days"), b);

        // cap
        StructuralMatcher.AlignmentResult capped = is.matchAllComplete(Tok.toAnnotated(List.of("x", "is", "y", "is", "z")), StructuralMatcher.LiteralMode.SURFACE, 3);
        assertTrue(capped.capped());

        // adjacent variables are still refused by compile()
        boolean refused = false;
        try { StructuralMatcher.compile("${owner} has at least ${count} ${things}", Tok.REAL); } catch (IllegalArgumentException e) { refused = true; }
        assertTrue(refused);

        // existing greedy match() is unchanged by the additions
        assertTrue(over.match(Tok.OPEN_NLP.tokenize("the total is over 500"), Map.of()).isPresent());
    }
}
