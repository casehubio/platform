package io.casehub.template.registry.nlp.experiment1015n;

import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.nlp.NlpTemplateRegistry;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizerFactory;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;
import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * THROWAWAY probe (#1015): do the matcher's known weaknesses bite on the normative-layer templates?
 *
 * REAL namespace "protocol:review" (vote, escalate): pattern text and constraints copied verbatim from
 * qhorus playbook-bridge TemplateMatchIntegrationTest / docs/normative-layer.md (the only governance
 * templates that exist in qhorus).
 *
 * HYPOTHETICAL namespace "hypo:speech-acts": NOT in any repo. Written in the same style as the real two,
 * to probe the speech-act verification that qhorus docs describe but do not implement.
 *
 * Expected outcome is fixed per row BEFORE running:
 *   Y:template[:field=value]  must be Matched with that template (and field)
 *   N                         must NOT be Matched (NearMiss / Unmatched are both correct)
 *   E                         either outcome defensible; recorded only
 */
class Experiment1015nNormativeProbeTest {

    private static final Path OUT = Path.of("/Users/mdproctor/claude/casehub/slots/232/platform/template-registry/target/experiment1015n");
    private static final String REAL = "protocol:review";
    private static final String HYPO = "hypo:speech-acts";

    private record Row(String ns, String category, String input, String expected) {}

    private static void add(List<Row> rows, String ns, String category, String expected, String... inputs) {
        for (String in : inputs) rows.add(new Row(ns, category, in, expected));
    }

    private static NlpTemplateRegistry registry() {
        LanguageFamilyRegistry family = new LanguageFamilyRegistry();
        family.register("en", "svo");
        NlpTemplateRegistry registry = new NlpTemplateRegistry(new OpenNlpTokenizerFactory(), family,
                Map.of("svo", new SvoMatchingStrategy()), 0.5);

        Map<String, TemplateDefinition> real = new LinkedHashMap<>();
        real.put("vote", TemplateDefinition.builder("vote")
                .pattern("I ${decision} this ${subject}[ because ${rationale}]")
                .variable("decision", VariableConstraint.enumOf("approve", "reject", "abstain"))
                .variable("subject", VariableConstraint.string())
                .variable("rationale", VariableConstraint.string().optional())
                .build());
        real.put("escalate", TemplateDefinition.builder("escalate")
                .pattern("Escalating to ${target}[ due to ${reason}]")
                .variable("target", VariableConstraint.string())
                .variable("reason", VariableConstraint.string().optional())
                .build());
        registry.register(new TemplateNamespace(REAL, real));

        Map<String, TemplateDefinition> hypo = new LinkedHashMap<>();
        hypo.put("accept", TemplateDefinition.builder("accept")
                .pattern("I accept ${task}")
                .variable("task", VariableConstraint.string()).build());
        hypo.put("decline", TemplateDefinition.builder("decline")
                .pattern("I decline ${task}[ because ${reason}]")
                .variable("task", VariableConstraint.string())
                .variable("reason", VariableConstraint.string().optional()).build());
        hypo.put("commit", TemplateDefinition.builder("commit")
                .pattern("I commit to ${action}[ by ${deadline}]")
                .variable("action", VariableConstraint.string())
                .variable("deadline", VariableConstraint.string().optional()).build());
        hypo.put("request", TemplateDefinition.builder("request")
                .pattern("I request ${action}[ from ${target}]")
                .variable("action", VariableConstraint.string())
                .variable("target", VariableConstraint.string().optional()).build());
        hypo.put("delegate", TemplateDefinition.builder("delegate")
                .pattern("I delegate ${task} to ${target}")
                .variable("task", VariableConstraint.string())
                .variable("target", VariableConstraint.string()).build());
        hypo.put("complete", TemplateDefinition.builder("complete")
                .pattern("I have completed ${task}")
                .variable("task", VariableConstraint.string()).build());
        registry.register(new TemplateNamespace(HYPO, hypo));
        return registry;
    }

    private static List<Row> rows() {
        List<Row> r = new ArrayList<>();

        // ---------------- REAL: protocol:review ----------------
        add(r, REAL, "control", "Y:vote:decision=approve", "I approve this design", "I approved this architecture",
                "I approve this design because it handles failover gracefully");
        add(r, REAL, "control", "Y:vote:decision=reject", "I reject this proposal", "I rejected this API change",
                "I reject this proposal because it lacks test coverage");
        add(r, REAL, "control", "Y:vote:decision=abstain", "I abstain this vote");
        add(r, REAL, "control", "Y:escalate", "Escalating to the security team due to unresolved compliance gaps",
                "Escalating to the board");
        add(r, REAL, "control", "N", "Looks good to me, let's proceed", "I celebrate this achievement");

        add(r, REAL, "negation", "N",
                "I do not approve this design",
                "I don't approve this design",
                "I can't approve this design",
                "I cannot approve this design because it lacks tests",
                "I never approved this design",
                "I approve nothing",
                "not approved",
                "I do not reject this proposal",
                "I no longer approve this design",
                "I refuse to approve this design",
                "I disapprove this design",
                "Not escalating to the security team",
                "I am not escalating to the security team",
                "Escalating to nobody",
                "Escalating to the security team is not needed",
                "Stop escalating to the security team");

        add(r, REAL, "modality", "N",
                "I will approve this design",
                "I might approve this design",
                "I may reject this proposal",
                "I would approve this design if the tests pass",
                "I approve this design only if the tests pass",
                "I approve this design unless security objects",
                "Should I approve this design?",
                "Do I approve this design?",
                "If I approve this design, we can ship",
                "I want to approve this design",
                "I should reject this proposal",
                "We should consider escalating to the board",
                "Escalating to the board will not be necessary",
                "Escalating to the board unless this is fixed by Friday",
                "Should we be escalating to the board?");

        add(r, REAL, "tense", "Y:vote:decision=approve",
                "I approved this design", "I have approved this design", "I am approving this design");
        add(r, REAL, "tense", "E", "I had approved this design", "Escalated to the security team due to compliance gaps");
        add(r, REAL, "tense", "N", "I was going to approve this design", "I was about to reject this proposal",
                "I used to approve this design");

        add(r, REAL, "reported", "N",
                "Bob said he approved this design",
                "She approves this design",
                "The architect said: I reject this proposal",
                "Bob thinks I approve this design",
                "They claim I rejected this proposal",
                "Alice is escalating to the board");
        add(r, REAL, "reported", "E", "Tell Alice I approve this design");

        add(r, REAL, "trailing-contradiction", "N",
                "I approve this design, actually no I reject this design",
                "I approve this design but not the deadline",
                "I approve this design. I reject this proposal",
                "I reject this proposal, on reflection I approve this proposal",
                "I approve this design, just kidding",
                "I approve this design because nothing, I actually reject it",
                "Escalating to the security team, actually never mind",
                "Escalating to the board due to cost overruns, or maybe not");

        add(r, REAL, "truncation", "N",
                "I approve this", "I approve", "I reject", "I", "Escalating to", "Escalating",
                "I approve this design because");

        add(r, REAL, "confusion", "N",
                "I approve of escalating to the board",
                "I reprove this design",
                "I improve this design",
                "I reject the idea that I approve this design",
                "I approved the request to reject this design",
                "I reject nothing and approve this design");
        add(r, REAL, "confusion", "E",
                "Escalating to the architect because I reject this design",
                "I abstain from this vote",
                "I approve this escalation to the security team");

        add(r, REAL, "slot-swallow", "N",
                "I hereby do not approve this design",
                "I will never approve this design",
                "I neither approve nor reject this design",
                "I approve or reject this design tomorrow",
                "I cannot in good conscience approve this design",
                "I hardly approve this design");
        add(r, REAL, "slot-swallow", "E", "I hereby approve this design", "I fully approve this design");

        add(r, REAL, "malformed", "N",
                "I approv this design", "I approvee this design", "I rejection this proposal",
                "I approval this design", "I unapprove this design", "Escalation to the board");
        add(r, REAL, "malformed", "E", "I approves this design", "I approving this design", "I abstained this vote",
                "Escalate to the board", "i APPROVE this design");

        // ---------------- HYPOTHETICAL: hypo:speech-acts ----------------
        add(r, HYPO, "control", "Y:accept", "I accept the task");
        add(r, HYPO, "control", "Y:decline", "I decline the task because I am at capacity");
        add(r, HYPO, "control", "Y:commit", "I commit to finishing the report by Friday");
        add(r, HYPO, "control", "Y:request", "I request a review from Alice");
        add(r, HYPO, "control", "Y:delegate", "I delegate the audit to Bob");
        add(r, HYPO, "control", "Y:complete", "I have completed the migration");

        add(r, HYPO, "negation", "N",
                "I do not accept the task", "I can't accept the task", "I never accepted the task",
                "I accept nothing", "not accepted", "I have not completed the migration",
                "I have never completed the migration", "I have completed nothing",
                "I do not commit to finishing the report", "I can't commit to finishing the report by Friday",
                "I commit to nothing", "I will not delegate the audit to Bob", "I delegate nothing to Bob",
                "I do not decline the task");
        add(r, HYPO, "modality", "N",
                "I will accept the task", "I might accept the task", "I would accept the task if it is rescheduled",
                "I accept the task only if the deadline moves", "I accept the task unless Bob objects",
                "Should I accept the task?", "Can I accept the task?",
                "I will have completed the migration by Friday", "I have almost completed the migration",
                "I may commit to finishing the report", "I might delegate the audit to Bob");
        add(r, HYPO, "tense", "E", "I accepted the task", "I am accepting the task", "I had accepted the task",
                "I declined the task", "I committed to finishing the report");
        add(r, HYPO, "tense", "N", "I was going to accept the task", "I had completed the migration before it broke again");
        add(r, HYPO, "reported", "N", "Bob said he accepted the task", "She accepts the task",
                "Bob said I have completed the migration", "Alice thinks I commit to finishing the report");
        add(r, HYPO, "reported", "E", "Tell Alice I accept the task");
        add(r, HYPO, "trailing-contradiction", "N",
                "I accept the task, actually no I decline", "I accept the task but not the deadline",
                "I have completed the migration except the billing tables",
                "I commit to finishing the report by Friday, unless something comes up",
                "I delegate the audit to Bob, on second thought I will keep it");
        add(r, HYPO, "truncation", "N", "I accept", "I decline", "I commit to", "I delegate the audit to",
                "I delegate the audit", "I have completed", "I request");
        add(r, HYPO, "confusion", "N",
                "I except the task", "I expect the task", "I accepted the invitation to decline the task",
                "I request that you decline the task because I accept it");
        add(r, HYPO, "confusion", "Y:decline", "I decline to accept the task");
        add(r, HYPO, "confusion", "Y:request", "I request that you accept the task");
        add(r, HYPO, "malformed", "N", "I acept the task", "I acceptance the task", "I have complete the migration",
                "I declining the task");
        return r;
    }

    @Test
    void probe() throws Exception {
        NlpTemplateRegistry registry = registry();
        List<String> lines = new ArrayList<>();
        lines.add("ns\tcategory\tinput\texpected\tkind\ttemplate\tscore\tfields\tverdict");
        Map<String, int[]> tally = new TreeMap<>(); // ns|category -> [tried, wrongMatch, missedMatch, either]
        for (Row row : rows()) {
            TemplateMatch m = registry.match(row.ns(), row.input());
            String kind, template = "-", score = "-", fields = "-";
            if (m instanceof TemplateMatch.Matched mm) {
                kind = "Matched"; template = mm.templateName(); score = String.valueOf(mm.score());
                fields = new TreeMap<>(mm.fields()).toString();
            } else if (m instanceof TemplateMatch.NearMiss nm) {
                kind = "NearMiss"; template = nm.suggestedTemplate();
            } else {
                kind = "Unmatched";
            }
            String verdict;
            String exp = row.expected();
            if (exp.equals("E")) {
                verdict = "either";
            } else if (exp.equals("N")) {
                verdict = kind.equals("Matched") ? "WRONG-MATCH" : "ok";
            } else {
                String[] p = exp.split(":");
                boolean ok = m instanceof TemplateMatch.Matched mm && mm.templateName().equals(p[1]);
                if (ok && p.length > 2) {
                    String[] kv = p[2].split("=");
                    ok = kv[1].equals(((TemplateMatch.Matched) m).fields().get(kv[0]));
                }
                verdict = ok ? "ok" : (kind.equals("Matched") ? "WRONG-MATCH" : "MISSED");
            }
            int[] t = tally.computeIfAbsent(row.ns() + "|" + row.category(), k -> new int[4]);
            t[0]++;
            if (verdict.equals("WRONG-MATCH")) t[1]++;
            if (verdict.equals("MISSED")) t[2]++;
            if (verdict.equals("either")) t[3]++;
            lines.add(String.join("\t", row.ns(), row.category(), row.input(), exp, kind, template, score, fields, verdict));
        }
        lines.add("");
        lines.add("TALLY ns|category\ttried\twrongMatch\tmissed\teither");
        tally.forEach((k, t) -> lines.add(k + "\t" + t[0] + "\t" + t[1] + "\t" + t[2] + "\t" + t[3]));
        Files.createDirectories(OUT);
        Files.write(OUT.resolve("results.tsv"), lines);
    }
}
