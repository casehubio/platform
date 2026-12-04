package io.casehub.template.registry.nlp.svo;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.NlpTokenizer;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClauseBoundarySpikeTest {

    private static final Path OUT = Path.of("target", "spike-clause-boundary");

    private static NlpTokenizer tokenizer;
    private static SvoMatchingStrategy strategy;
    private static MatchingStrategy.Index voteEscalateIndex;

    private static final Set<String> CONJUNCTION_POS = Set.of(
            "SCONJ",  // subordinating conjunction: if, unless, because, although, while, until
            "CCONJ"   // coordinating conjunction: but, yet, and, or
    );

    private static final Set<String> FINITE_VERB_POS = Set.of(
            "AUX",    // auxiliary verb: is, was, has, will, would, could
            "VERB"    // main verb when introducing a new predication
    );

    private static final Set<String> CLAUSE_BOUNDARY_SURFACE = Set.of(
            "actually", "however"
    );

    @BeforeAll
    static void setup() {
        tokenizer = new OpenNlpTokenizer();
        strategy = new SvoMatchingStrategy();

        Map<String, TemplateDefinition> templates = new LinkedHashMap<>();
        templates.put("vote", TemplateDefinition.builder("vote")
                .pattern("I ${decision} this ${subject}[ because ${rationale}]")
                .variable("decision", VariableConstraint.enumOf("approve", "reject", "abstain"))
                .variable("subject", VariableConstraint.string())
                .variable("rationale", VariableConstraint.string().optional())
                .build());
        templates.put("escalate", TemplateDefinition.builder("escalate")
                .pattern("Escalating to ${target}[ due to ${reason}]")
                .variable("target", VariableConstraint.string())
                .variable("reason", VariableConstraint.string().optional())
                .build());

        TemplateNamespace ns = new TemplateNamespace("protocol:review", templates);
        voteEscalateIndex = strategy.buildIndex(ns, tokenizer);
    }

    @Test
    void posTagsOfFailingSentences() throws Exception {
        List<String> sentences = List.of(
                "I approve this design only if the tests pass",
                "I approve this design, actually no I reject this design",
                "Escalating to the security team is not needed",
                "I approve this design but only under certain conditions",
                "I approve this",
                "Escalating to",
                "I approve this design because it looks good",
                "I reject this proposal",
                "I abstain this vote because I have a conflict"
        );

        List<String> out = new ArrayList<>();
        for (String s : sentences) {
            List<AnnotatedToken> tokens = tokenizer.tokenize(s);
            StringBuilder line = new StringBuilder();
            line.append(s).append("\n  ");
            for (AnnotatedToken t : tokens) {
                line.append(t.surface()).append("/").append(t.pos()).append(" ");
            }

            MatchingStrategy.CompleteMatches matches = strategy.matchAllComplete(
                    voteEscalateIndex, tokens, true, 10_000);
            line.append("\n  matches=").append(matches.matches().size());
            for (var m : matches.matches()) {
                line.append("\n    ").append(m.ref().templateName()).append("[").append(m.ref().patternIndex()).append("] slots={");
                for (var e : m.slots().entrySet()) {
                    line.append(e.getKey()).append("=");
                    StringBuilder val = new StringBuilder();
                    for (AnnotatedToken t : e.getValue()) {
                        if (!val.isEmpty()) val.append(" ");
                        val.append(t.surface());
                    }
                    line.append(val).append(", ");
                }
                line.append("}");
            }

            boolean hasBoundary = hasClauseBoundaryInSlots(matches, tokens);
            line.append("\n  clause_boundary_detected=").append(hasBoundary);
            out.add(line.toString());
        }

        Files.createDirectories(OUT);
        Files.write(OUT.resolve("pos-tags.txt"), out);

        for (String s : out) {
            System.out.println(s);
            System.out.println();
        }
    }

    @Test
    void filteredMatchesProduceZeroWrongMatches() throws Exception {
        List<String> shouldNotMatch = List.of(
                "I approve this design only if the tests pass",
                "I approve this design, actually no I reject this design",
                "Escalating to the security team is not needed",
                "I approve this design but only under certain conditions",
                "I approve this",
                "Escalating to",
                "I accept nothing",
                "I approve this design only when reviewed",
                "I approve this design unless there are objections",
                "I approve this design however I have concerns",
                "Escalating to the manager is unnecessary",
                "Escalating to the team although it may not be needed",
                "I approve this design yet I remain skeptical",
                "I approve this design while reserving judgment"
        );

        List<String> shouldMatch = List.of(
                "I approve this design",
                "I reject this proposal",
                "I abstain this vote",
                "I approve this design because it looks good",
                "I reject this plan because it is too risky",
                "Escalating to the security team",
                "Escalating to the manager due to urgency",
                "I approve this feature because we need it",
                "Escalating to the board due to compliance concerns"
        );

        List<String> errors = new ArrayList<>();

        for (String s : shouldNotMatch) {
            List<AnnotatedToken> tokens = tokenizer.tokenize(s);
            MatchingStrategy.CompleteMatches matches = strategy.matchAllComplete(
                    voteEscalateIndex, tokens, true, 10_000);
            List<MatchingStrategy.CompleteMatch> filtered = filterByClauseBoundary(matches, tokens);
            if (!filtered.isEmpty()) {
                errors.add("WRONG MATCH: \"" + s + "\" matched as " +
                        filtered.get(0).ref().templateName());
            }
        }

        for (String s : shouldMatch) {
            List<AnnotatedToken> tokens = tokenizer.tokenize(s);
            MatchingStrategy.CompleteMatches matches = strategy.matchAllComplete(
                    voteEscalateIndex, tokens, true, 10_000);
            List<MatchingStrategy.CompleteMatch> filtered = filterByClauseBoundary(matches, tokens);
            if (filtered.isEmpty()) {
                errors.add("MISSED: \"" + s + "\" should have matched but didn't");
            }
        }

        if (!errors.isEmpty()) {
            Files.createDirectories(OUT);
            Files.write(OUT.resolve("errors.txt"), errors);
            System.out.println("ERRORS:");
            errors.forEach(System.out::println);
        }

        System.out.println("\nShouldNotMatch: " + shouldNotMatch.size() +
                " tested, " + errors.stream().filter(e -> e.startsWith("WRONG")).count() + " wrong matches");
        System.out.println("ShouldMatch: " + shouldMatch.size() +
                " tested, " + errors.stream().filter(e -> e.startsWith("MISSED")).count() + " missed");

        assertTrue(errors.isEmpty(), "Errors found:\n" + String.join("\n", errors));
    }

    private boolean hasClauseBoundaryInSlots(MatchingStrategy.CompleteMatches matches, List<AnnotatedToken> tokens) {
        for (var m : matches.matches()) {
            if (slotCrossesClauseBoundary(m)) return true;
        }
        return false;
    }

    private static boolean slotCrossesClauseBoundary(MatchingStrategy.CompleteMatch m) {
        for (var slotTokens : m.slots().values()) {
            if (slotTokens.size() <= 1) continue;
            boolean seenNounContent = false;
            for (int i = 0; i < slotTokens.size(); i++) {
                AnnotatedToken t = slotTokens.get(i);
                String pos = t.pos();
                if ("NOUN".equals(pos) || "PROPN".equals(pos) || "NUM".equals(pos)) {
                    seenNounContent = true;
                }
                if (i > 0 && CONJUNCTION_POS.contains(pos)) return true;
                if (i > 0 && CLAUSE_BOUNDARY_SURFACE.contains(t.surface().toLowerCase())) return true;
                if (seenNounContent && FINITE_VERB_POS.contains(pos)) return true;
            }
        }
        return false;
    }

    private List<MatchingStrategy.CompleteMatch> filterByClauseBoundary(
            MatchingStrategy.CompleteMatches matches, List<AnnotatedToken> tokens) {
        List<MatchingStrategy.CompleteMatch> filtered = new ArrayList<>();
        for (var m : matches.matches()) {
            if (!slotCrossesClauseBoundary(m)) filtered.add(m);
        }
        return filtered;
    }
}
