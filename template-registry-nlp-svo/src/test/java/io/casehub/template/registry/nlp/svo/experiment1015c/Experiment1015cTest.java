package io.casehub.template.registry.nlp.svo.experiment1015c;

import io.casehub.template.registry.nlp.svo.experiment1015c.Checker.Diag;
import io.casehub.template.registry.nlp.svo.experiment1015c.Checker.Result;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THROWAWAY experiment (#1015 round 3). Runs every rule of an authored file through the joined prototype and writes a report.
 *
 *   -Dexp.input=/abs/path/authored.md   (sections "## <id>", rule text fenced or plain)
 *   -Dexp.model=billing                 (loads <exp.modelDir>/model-<name>.md; a section may override with a line "MODEL: <name>")
 *   -Dexp.modelDir=/abs/dir             (default: the exp3 directory)
 *
 * Report: target/experiment1015c/<input-name>-report.md
 */
class Experiment1015cTest {

    private static final String EXP3 = "/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3";

    private static Model model(String name) throws Exception {
        return Model.load(Path.of(System.getProperty("exp.modelDir", EXP3), "model-" + name + ".md"));
    }

    @Test
    void report() throws Exception {
        Path input = Path.of(System.getProperty("exp.input", EXP3 + "/authored-round2.md"));
        String defaultModel = System.getProperty("exp.model", "billing");
        List<String> lines = Files.readAllLines(input);

        // sections
        Map<String, List<String>> sections = new LinkedHashMap<>();
        List<String> cur = null;
        for (String l : lines) {
            Matcher h = Pattern.compile("^## (.+)$").matcher(l);
            if (h.matches()) { cur = new ArrayList<>(); sections.put(h.group(1).trim(), cur); continue; }
            if (cur != null) cur.add(l);
        }

        // models, with every Definition header of the file registered up front (definitions are used across sections)
        Map<String, Model> models = new LinkedHashMap<>();
        Map<String, String> sectionModel = new LinkedHashMap<>();
        for (var e : sections.entrySet()) {
            String mn = defaultModel;
            for (String l : e.getValue()) if (l.startsWith("MODEL:")) mn = l.substring(6).trim();
            sectionModel.put(e.getKey(), mn);
            if (!models.containsKey(mn)) models.put(mn, model(mn));
            for (String l : e.getValue()) if (l.startsWith("Definition:")) Checker.registerTerm(models.get(mn), l);
        }

        StringBuilder body = new StringBuilder();
        int accepted = 0, rejected = 0, notImpl = 0;
        Map<String, Integer> cats = new TreeMap<>();
        List<String> summary = new ArrayList<>();
        for (var e : sections.entrySet()) {
            StringBuilder text = new StringBuilder();
            for (String l : e.getValue()) text.append(l.startsWith("MODEL:") || l.startsWith("> ") ? "" : l).append('\n');
            Result r;
            try {
                r = Checker.check(text.toString(), models.get(sectionModel.get(e.getKey())));
            } catch (RuntimeException ex) {
                body.append("\n## ").append(e.getKey()).append(" — PROTOTYPE CRASH\n\n").append(ex).append('\n');
                for (int i = 0; i < Math.min(6, ex.getStackTrace().length); i++) body.append("    at ").append(ex.getStackTrace()[i]).append('\n');
                summary.add("| " + e.getKey() + " | CRASH | " + ex.getClass().getSimpleName() + " |");
                rejected++;
                cats.merge("CRASH", 1, Integer::sum);
                continue;
            }
            String status = r.status();
            if (r.accepted()) accepted++;
            else if (status.contains("not implemented")) notImpl++;
            else rejected++;
            body.append("\n## ").append(e.getKey()).append(" — ").append(status).append("  (model: ").append(sectionModel.get(e.getKey())).append(")\n\n");
            body.append("```\n").append(text.toString().strip()).append("\n```\n\n");
            if (r.accepted()) {
                body.append("Tree:\n\n```\n").append(r.tree()).append("```\n");
            } else {
                body.append("Diagnostics:\n\n```\n");
                for (Diag d : r.diags()) { body.append(d.render()); cats.merge(d.cat().name(), 1, Integer::sum); }
                body.append("```\n");
            }
            List<String> cs = new ArrayList<>();
            for (Diag d : r.diags()) cs.add(d.cat() + "@" + d.line());
            summary.add("| " + e.getKey() + " | " + status + " | " + String.join(", ", cs) + " |");
        }

        StringBuilder out = new StringBuilder();
        out.append("# Prototype report: ").append(input.getFileName()).append("\n\n");
        out.append("Default model: ").append(defaultModel).append(". Sections: ").append(sections.size()).append(".\n\n");
        out.append("| ACCEPTED | REJECTED (author error or unsupported) | REJECTED (not implemented in prototype) |\n|---|---|---|\n");
        out.append("| ").append(accepted).append(" | ").append(rejected).append(" | ").append(notImpl).append(" |\n\n");
        out.append("Diagnostics by category: ").append(cats).append("\n\n");
        out.append("| Section | Status | Diagnostics (category@line) |\n|---|---|---|\n");
        for (String s : summary) out.append(s).append('\n');
        out.append(body);

        Path dir = Path.of("target", "experiment1015c");
        Files.createDirectories(dir);
        String base = input.getFileName().toString().replaceAll("\\.md$", "");
        Path report = dir.resolve(base + "-report.md");
        Files.writeString(report, out.toString());
        System.out.println("EXPERIMENT1015C report: " + report.toAbsolutePath() + "  accepted=" + accepted + " rejected=" + rejected + " notImplemented=" + notImpl + " of " + sections.size());
    }

    @Test
    void sanity() throws Exception {
        Model m = model("billing");
        Result ok = Checker.check("""
                Rule: escalate large or stale debts
                When all of the following hold:
                - a customer has an overdue invoice
                - any of:
                  - the invoice total is over $10,000
                  - the customer has had no payment in 90 days
                then:
                - escalate the customer to collections
                """, m);
        assertTrue(ok.accepted(), () -> ok.diags().stream().map(Diag::render).toList().toString());
        Result ok2 = Checker.check("""
                Rule: repeat orders within a week
                When all of the following hold:
                - a customer has an order A
                - the customer has an order B
                - order A and order B have the same product
                - order B is after order A
                - order B is within 7 days of order A
                then:
                - notify account manager about the customer
                """, m);
        assertTrue(ok2.accepted(), () -> ok2.diags().stream().map(Diag::render).toList().toString());
        Result bad = Checker.check("""
                Rule: bad
                When all of the following hold:
                - a customer whose credit score is under 500 has an invoice
                - the invoice totl is over 5000
                - the payment amount is over $5
                then:
                - suspend the invoice
                """, m);
        assertFalse(bad.accepted());
        assertEquals(4, bad.diags().size(), () -> bad.diags().stream().map(Diag::render).toList().toString());
        for (Diag d : bad.diags()) {
            assertFalse(d.reason().isBlank());
            System.out.println(d.render());
        }
    }
}
