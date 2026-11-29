package io.casehub.template.registry.nlp.svo.experiment1015;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.nlp.svo.StructuralMatcher;
import io.casehub.template.registry.nlp.svo.experiment1015.ClauseDriver.Mode;
import io.casehub.template.registry.nlp.svo.experiment1015.ClauseDriver.Outcome;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** THROWAWAY experiment (#1015, D9). Reports; never fails on mismatches. */
class Experiment1015Test {

    private final StringBuilder out = new StringBuilder();

    private void p(String s) { out.append(s).append('\n'); }

    private static String verdict(String expected, Outcome o) {
        if (expected.equals(Corpus.REJECT)) return o.accepted() ? "WRONG_ACCEPT" : "CORRECT";
        if (!o.accepted()) return "WRONG_REJECT";
        return o.binding().equals(expected) ? "CORRECT" : "MISBIND";
    }

    private String toks(ClauseDriver d, String text) {
        return d.tokenizer.tokenize(text).stream()
                .map(t -> t.surface() + "/" + t.lemma() + "/" + t.pos()).collect(Collectors.joining(" "));
    }

    @Test
    void runCorpus() throws Exception {
        ClauseDriver d = new ClauseDriver();

        p("==== LEXICON (derived) ====");
        d.lex.dump.forEach(this::p);
        p("overrides: " + d.lex.overrides);

        p("\n==== PATTERNS (compiled elements: literal surface/lemma, <var>, ?=optional) ====");
        p("compile errors: " + d.compileErrors);
        d.compiled.forEach((pat, m) -> p(String.format("%-48s %s", pat, m.elements().stream()
                .map(e -> (e.variableName() != null ? "<" + e.variableName() + ">" : e.surface() + "/" + e.lemma())
                        + (e.optional() ? "?" : "")).collect(Collectors.joining(" ")))));

        p("\n==== MECHANICS PROBES (unmodified matcher) ====");
        probe(d, "${s} [definitely] is over ${v}", "the invoice total is over $500");
        probe(d, "${s} is ${v} or more", "the score is 5 or more and then some");
        probe(d, "${s} has had no ${t} in the last ${n} days", "the customer has had no payment in the last 90");
        probe(d, "${s} is over ${v}", "the invoice total is over");
        probe(d, "${a} ${b}", "x y");
        p("tokens: " + toks(d, "the invoice's total is over $10,000"));
        p("tokens: " + toks(d, "the customer doesn't have any invoices"));
        p("tokens: " + toks(d, "the invoice total exceeds $10,000"));
        p("tokens: " + toks(d, "the payment amount equals the invoice total"));

        List<Corpus.Case> cases = Corpus.all();
        Map<Mode, Map<Character, Map<String, Integer>>> summary = new LinkedHashMap<>();
        Map<Mode, List<String>> bad = new LinkedHashMap<>();
        int multiStructural = 0;

        p("\n==== CORPUS (" + cases.size() + " clauses) ====");
        for (Corpus.Case c : cases) {
            p(c.id() + "  \"" + c.clause() + "\"");
            p("      expected : " + c.expected());
            for (Mode mode : Mode.values()) {
                Outcome o = d.run(c.clause(), mode);
                String v = verdict(c.expected(), o);
                summary.computeIfAbsent(mode, k -> new LinkedHashMap<>())
                        .computeIfAbsent(c.group(), k -> new LinkedHashMap<>()).merge(v, 1, Integer::sum);
                p(String.format("      %-9s: %-12s %s", mode, v, o.shortForm()));
                if (!v.equals("CORRECT")) {
                    bad.computeIfAbsent(mode, k -> new ArrayList<>())
                            .add(v + " " + c.id() + " \"" + c.clause() + "\" expected=" + c.expected() + " got=" + o.shortForm() + " " + o.notes());
                }
            }
            Set<String> structShapes = new LinkedHashSet<>();
            List<AnnotatedToken> tokens = d.tokenizer.tokenize(c.clause());
            for (ClauseDriver.Shape s : d.shapes)
                for (String pat : s.patterns())
                    if (d.compiled.containsKey(pat) && !d.structural(d.compiled.get(pat), tokens, Mode.STRICT).isEmpty())
                        structShapes.add(s.name());
            if (structShapes.size() > 1) multiStructural++;
            p("      shapes matching structurally (STRICT, before resolver): " + structShapes);
        }

        p("\n==== SUMMARY ====");
        for (Mode mode : Mode.values()) {
            p("mode " + mode);
            p(String.format("  %-6s %8s %13s %13s %8s", "group", "correct", "wrong_reject", "wrong_accept", "MISBIND"));
            int[] tot = new int[4];
            for (var e : summary.get(mode).entrySet()) {
                Map<String, Integer> m = e.getValue();
                int[] row = {m.getOrDefault("CORRECT", 0), m.getOrDefault("WRONG_REJECT", 0),
                        m.getOrDefault("WRONG_ACCEPT", 0), m.getOrDefault("MISBIND", 0)};
                for (int i = 0; i < 4; i++) tot[i] += row[i];
                p(String.format("  %-6s %8d %13d %13d %8d", e.getKey(), row[0], row[1], row[2], row[3]));
            }
            p(String.format("  %-6s %8d %13d %13d %8d", "total", tot[0], tot[1], tot[2], tot[3]));
        }
        p("clauses where >1 shape matched structurally and only the resolver/uniqueness rule decided: "
                + multiStructural + " of " + cases.size());

        p("\n==== NON-CORRECT, PER MODE ====");
        for (Mode mode : Mode.values()) {
            p("mode " + mode + ":");
            bad.getOrDefault(mode, List.of()).forEach(s -> p("  " + s));
        }

        System.out.println(out);
        Path report = Path.of("target", "experiment1015-report.txt");
        Files.createDirectories(report.getParent());
        Files.writeString(report, out.toString());
    }

    private void probe(ClauseDriver d, String pattern, String text) {
        try {
            StructuralMatcher m = StructuralMatcher.compile(pattern, d.tokenizer);
            var res = m.match(d.tokenizer.tokenize(text), Map.of());
            p("probe '" + pattern + "' vs '" + text + "' -> "
                    + res.map(x -> "score=" + x.score() + " fields=" + x.fields()).orElse("no match"));
        } catch (RuntimeException e) {
            p("probe '" + pattern + "' -> compile error: " + e.getMessage());
        }
    }
}
