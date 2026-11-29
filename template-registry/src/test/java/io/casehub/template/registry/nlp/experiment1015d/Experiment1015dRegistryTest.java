package io.casehub.template.registry.nlp.experiment1015d;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.CollisionDetector;
import io.casehub.template.registry.InMemoryTemplateRegistry;
import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.NlpTokenizer;
import io.casehub.template.registry.NlpTokenizerFactory;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.nlp.NlpTemplateRegistry;
import io.casehub.template.registry.nlp.svo.LiteralProtectingTokenizer;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizerFactory;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THROWAWAY experiment (#1015 round 4): the same condition namespace registered in a REAL NlpTemplateRegistry.
 * Reads the namespace and the clauses (with the complete matches the strategy produced) that the nlp-svo
 * experiment wrote to its target directory; skipped if that has not run.
 */
class Experiment1015dRegistryTest {

    private static final Path SVO = Path.of("/Users/mdproctor/claude/casehub/slots/232/platform/template-registry-nlp-svo/target/experiment1015d");
    private static final String NS = "rule-conditions";

    /** the rule layer's normalisation (copy of the nlp-svo experiment's Tok.normalise). */
    private static List<AnnotatedToken> normalise(List<AnnotatedToken> ts) {
        List<String> out = new ArrayList<>();
        for (AnnotatedToken t : ts) {
            String raw = t.surface();
            if (raw.length() >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) { out.add(raw); continue; }
            if (LiteralProtectingTokenizer.LITERAL_POS.equals(t.pos())) { out.add(raw.toLowerCase()); continue; }
            boolean poss = raw.length() > 2 && raw.toLowerCase().endsWith("'s");
            String base = poss ? raw.substring(0, raw.length() - 2) : raw;
            if (base.matches("[A-Z]") && !out.isEmpty()) out.add("#" + base);
            else out.add(base.toLowerCase());
            if (poss) out.add("'s");
        }
        List<AnnotatedToken> res = new ArrayList<>();
        for (String s : out) res.add(new AnnotatedToken(s, s, "X", 0, 0));
        return res;
    }

    private static String fmt(MatchingStrategy.CompleteMatches cm) {
        List<String> out = new ArrayList<>();
        for (MatchingStrategy.CompleteMatch c : cm.matches()) {
            List<String> slots = new ArrayList<>();
            c.slots().forEach((k, v) -> slots.add(k + "=" + String.join(" ", v.stream().map(AnnotatedToken::surface).toList())));
            out.add(c.ref().templateName() + "#" + c.ref().patternIndex() + "{" + String.join(";", slots) + "}");
        }
        return String.join(" | ", out);
    }

    @Test
    void registryPath() throws Exception {
        Assumptions.assumeTrue(Files.exists(SVO.resolve("cond-namespace.tsv")), "run the nlp-svo experiment first");

        Map<String, List<String>> patterns = new LinkedHashMap<>();
        for (String l : Files.readAllLines(SVO.resolve("cond-namespace.tsv"))) {
            String[] p = l.split("\t");
            patterns.computeIfAbsent(p[0], k -> new ArrayList<>()).add(p[1]);
        }
        Map<String, TemplateDefinition> defs = new LinkedHashMap<>();
        int patternCount = 0;
        for (var e : patterns.entrySet()) {
            Map<String, VariableConstraint> vars = new LinkedHashMap<>();
            for (String p : e.getValue()) {
                patternCount++;
                Matcher m = Pattern.compile("\\$\\{([^}]+)}").matcher(p);
                while (m.find()) vars.put(m.group(1), VariableConstraint.string());
            }
            defs.put(e.getKey(), new TemplateDefinition(e.getKey(), e.getValue(), vars));
        }
        TemplateNamespace ns = new TemplateNamespace(NS, defs);

        NlpTokenizerFactory base = new OpenNlpTokenizerFactory();
        NlpTokenizerFactory protecting = new NlpTokenizerFactory() {
            @Override public NlpTokenizer create(String languageTag) { return new LiteralProtectingTokenizer(base.create(languageTag)); }
            @Override public Set<String> supportedLanguages() { return base.supportedLanguages(); }
        };
        LanguageFamilyRegistry family = new LanguageFamilyRegistry();
        family.register("en", "svo");
        NlpTemplateRegistry registry = new NlpTemplateRegistry(protecting, family, Map.of("svo", new SvoMatchingStrategy()), 0.5);
        registry.register(ns);
        InMemoryTemplateRegistry regexOnly = new InMemoryTemplateRegistry();
        regexOnly.register(ns);

        int n = 0, sameAsStrategy = 0;
        int withWinner = 0, regexHit = 0, regexRight = 0, bestMatched = 0, bestRight = 0, bestScoreOne = 0;
        int rejected = 0, regexAcceptsRejected = 0, bestAcceptsRejected = 0;
        long us = 0;
        List<String> wrong = new ArrayList<>(), mismatch = new ArrayList<>();
        Map<String, Integer> wrongPairs = new TreeMap<>();
        for (String l : Files.readAllLines(SVO.resolve("cond-clauses.tsv"))) {
            String[] p = l.split("\t", -1);
            String text = p[0], expected = p[1], winner = p[2];
            n++;
            long t0 = System.nanoTime();
            MatchingStrategy.CompleteMatches cm = registry.matchAllComplete(NS, normalise(registry.tokenize(NS, text)), true, 5_000_000);
            us += (System.nanoTime() - t0) / 1000;
            if (fmt(cm).equals(expected)) sameAsStrategy++; else if (mismatch.size() < 10) mismatch.add("`" + text + "`: registry " + fmt(cm) + " vs strategy " + expected);

            TemplateMatch rx = regexOnly.match(NS, text);
            TemplateMatch best = registry.match(NS, text);
            if (!winner.equals("-")) {
                withWinner++;
                if (rx instanceof TemplateMatch.Matched m) { regexHit++; if (m.templateName().equals(winner)) regexRight++; }
                if (best instanceof TemplateMatch.Matched m) {
                    bestMatched++;
                    if (m.score() == 1.0) bestScoreOne++;
                    if (m.templateName().equals(winner)) bestRight++;
                    else { wrongPairs.merge(winner + " -> " + m.templateName(), 1, Integer::sum); if (wrong.size() < 10) wrong.add("`" + text + "`: rule path " + winner + ", registry.match " + m.templateName() + " " + m.fields()); }
                }
            } else {
                rejected++;
                if (rx instanceof TemplateMatch.Matched) regexAcceptsRejected++;
                if (best instanceof TemplateMatch.Matched) bestAcceptsRejected++;
            }
        }

        // CollisionDetector over every template of the namespace
        int templatesWithCollision = 0, collisions = 0;
        List<String> collisionExamples = new ArrayList<>();
        for (TemplateDefinition def : defs.values()) {
            List<CollisionDetector.Collision> cs = CollisionDetector.detect(def.patterns(), def.variables(), NS, def.name(), registry);
            if (!cs.isEmpty()) templatesWithCollision++;
            collisions += cs.size();
            for (CollisionDetector.Collision c : cs) if (collisionExamples.size() < 40) collisionExamples.add(def.name() + " `" + c.variation() + "` -> " + c.collidingTemplate());
        }

        StringBuilder rep = new StringBuilder("# Experiment 1015d: the condition namespace in a real NlpTemplateRegistry\n\n");
        rep.append("Templates: ").append(defs.size()).append(", patterns: ").append(patternCount).append(". Distinct condition clauses: ").append(n).append(" (").append(withWinner).append(" accepted by the rule path, ").append(rejected).append(" rejected).\n\n");
        rep.append("- registry.matchAllComplete (new) gives the same (template, pattern, alignment) set as the strategy called directly: ").append(sameAsStrategy).append(" of ").append(n).append("; mean ").append(n == 0 ? 0 : us / n).append(" us per clause including tokenising.\n");
        for (String s : mismatch) rep.append("  - ").append(s).append('\n');
        rep.append("- regex tier alone (InMemoryTemplateRegistry.match), on accepted clauses: matches ").append(regexHit).append(" of ").append(withWinner).append("; names the rule path's template in ").append(regexRight).append(".\n");
        rep.append("- existing registry.match (regex tier, then keyword filter, greedy match, best score above 0.5), on accepted clauses: Matched ").append(bestMatched).append(" of ").append(withWinner)
                .append(" (score 1.0: ").append(bestScoreOne).append("); same template as the rule path: ").append(bestRight).append(".\n");
        rep.append("  - wrong template pairs (rule path -> registry.match): ").append(wrongPairs).append('\n');
        for (String s : wrong) rep.append("  - ").append(s).append('\n');
        rep.append("- on clauses the rule path rejects: regex tier returns Matched for ").append(regexAcceptsRejected).append(" of ").append(rejected).append("; registry.match returns Matched for ").append(bestAcceptsRejected).append(".\n");
        rep.append("- CollisionDetector: ").append(collisions).append(" collisions over ").append(patternCount).append(" patterns; templates with at least one: ").append(templatesWithCollision).append(" of ").append(defs.size()).append(".\n");
        for (String s : collisionExamples) rep.append("  - ").append(s).append('\n');
        Path out = Path.of("target", "experiment1015d");
        Files.createDirectories(out);
        Files.writeString(out.resolve("registry-report.md"), rep.toString());

        System.out.println("EXP1015D registry: clauses=" + n + " sameAsStrategy=" + sameAsStrategy + " usPerClause=" + (n == 0 ? 0 : us / n));
        System.out.println("EXP1015D registry regex tier: accepted=" + withWinner + " regexHit=" + regexHit + " regexRight=" + regexRight + " rejected=" + rejected + " regexAcceptsRejected=" + regexAcceptsRejected);
        System.out.println("EXP1015D registry.match: matched=" + bestMatched + " score1=" + bestScoreOne + " sameTemplate=" + bestRight + " acceptsRejected=" + bestAcceptsRejected + " wrongPairs=" + wrongPairs);
        System.out.println("EXP1015D CollisionDetector: collisions=" + collisions + " patterns=" + patternCount + " templatesWithCollision=" + templatesWithCollision + "/" + defs.size());
        System.out.println("EXP1015D report: " + out.resolve("registry-report.md").toAbsolutePath());
        assertEquals(n, sameAsStrategy, "registry.matchAllComplete must agree with the strategy");
    }
}
