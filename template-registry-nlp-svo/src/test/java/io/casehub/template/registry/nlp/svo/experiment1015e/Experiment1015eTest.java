package io.casehub.template.registry.nlp.svo.experiment1015e;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.nlp.svo.experiment1015e.D.MV;
import io.casehub.template.registry.nlp.svo.experiment1015e.Morph.Cfg;
import io.casehub.template.registry.nlp.svo.experiment1015e.Morph.Out;
import io.casehub.template.registry.nlp.svo.experiment1015e.Morph.Rewrite;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 5): morphology probes against the unchanged experiment1015d checker (config A) and
 * against the layers of {@link Morph}. Inputs: -Dexp1015e.probes=<file> (default exp3/probes-morphology.md). Report: target/experiment1015e/.
 */
class Experiment1015eTest {

    private static final String EXP3 = "/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3";
    private static final String PROBES = System.getProperty("exp1015e.probes", EXP3 + "/probes-morphology.md");
    private static final Path OUT = Path.of("target", "experiment1015e");

    /** {file, default model} */
    private static final String[][] FILES = {
            {PROBES, "billing"},
            {EXP3 + "/loop/authored-r3.md", "billing"},
            {EXP3 + "/positive-probes-v2.md", "billing"},
            {EXP3 + "/negative-probes-v2.md", "billing"},
            {EXP3 + "/loop/authored-r1.md", "billing"},
            {EXP3 + "/corpus-smoke-v2.md", "travel"},
    };

    record Sec(String id, String model, String text, String noteOnly, String cat, String expect, String note) {}

    record Run(Sec sec, Out out) {}

    private static Cfg cfg(String name, java.util.function.Consumer<Cfg> f) { Cfg c = new Cfg(name); f.accept(c); return c; }

    private static final List<Cfg> CONFIGS = List.of(
            cfg("A", c -> c.layer = false),
            cfg("B", c -> { }),
            cfg("BL", c -> c.agree = Morph.Agree.LOOSE),
            cfg("BN", c -> c.numberReject = false),
            cfg("BP", c -> c.pronounAccept = true),
            cfg("C", c -> c.threeClass = true),
            cfg("D", c -> { c.threeClass = true; c.attr = true; }),
            cfg("D0", c -> { c.threeClass = true; c.attr = true; c.attrNeedsPredicate = false; }),
            cfg("DB", c -> c.attr = true));

    private static List<Sec> sections(String file, String defaultModel) throws Exception {
        boolean probes = file.equals(PROBES);
        Map<String, List<String>> raw = new LinkedHashMap<>();
        List<String> cur = null;
        for (String l : Files.readAllLines(Path.of(file))) {
            Matcher h = Pattern.compile("^## (.+)$").matcher(l);
            if (h.matches()) { cur = new ArrayList<>(); raw.put(h.group(1).trim(), cur); continue; }
            if (cur != null) cur.add(l);
        }
        List<Sec> out = new ArrayList<>();
        for (var e : raw.entrySet()) {
            if (probes && !e.getKey().matches("[A-Z]\\d\\d")) continue;
            String mn = defaultModel, cat = "", expect = "", note = "";
            StringBuilder text = new StringBuilder(), notes = new StringBuilder();
            boolean content = false;
            for (String l : e.getValue()) {
                if (l.startsWith("MODEL:")) mn = l.substring(6).trim();
                if (l.startsWith("> cat:")) cat = l.substring(6).trim();
                if (l.startsWith("> expect:")) { String x = l.substring(9).trim(); expect = x.split(" ")[0]; note = x.contains("—") ? x.substring(x.indexOf('—') + 1).trim() : ""; }
                boolean drop = l.startsWith("MODEL:") || l.startsWith("> ");
                if (l.startsWith("> NOTE")) notes.append(l.substring(2)).append('\n');
                if (!drop && !l.isBlank()) content = true;
                text.append(drop ? "" : l).append('\n');
            }
            out.add(new Sec(e.getKey(), mn, text.toString(), !content && notes.length() > 0 ? notes.toString() : null, cat, expect, note));
        }
        return out;
    }

    private static void extractModels() throws Exception {
        Files.createDirectories(OUT);
        List<String> ls = Files.readAllLines(Path.of(PROBES));
        for (int i = 0; i < ls.size(); i++) {
            if (!ls.get(i).startsWith("MODEL-DEF:")) continue;
            String name = ls.get(i).substring(10).trim();
            int j = i + 1;
            while (!ls.get(j).startsWith("```")) j++;
            StringBuilder sb = new StringBuilder();
            for (j++; !ls.get(j).startsWith("```"); j++) sb.append(ls.get(j)).append('\n');
            Files.writeString(OUT.resolve("model-" + name + ".md"), sb.toString());
        }
    }

    private static Path modelPath(String name) {
        Path p = Path.of(EXP3, "model-" + name + ".md");
        return Files.exists(p) ? p : OUT.resolve("model-" + name + ".md");
    }

    private static Map<String, MV> models(List<Sec> secs, boolean patch) throws Exception {
        Map<String, MV> models = new LinkedHashMap<>();
        for (Sec s : secs) {
            if (!models.containsKey(s.model())) {
                MV m = D.load(modelPath(s.model()));
                if (patch) Morph.patchPlurals(m, modelPath(s.model()));
                models.put(s.model(), m);
            }
            for (String l : s.text().split("\n")) if (l.startsWith("Definition:")) D.registerTerm(models.get(s.model()), l);
        }
        return models;
    }

    private static long trials;

    private static List<Run> pass(String file, String dm, Cfg c) throws Exception {
        List<Sec> secs = sections(file, dm);
        Map<String, MV> models = models(secs, c.layer);
        List<Run> runs = new ArrayList<>();
        for (Sec s : secs) {
            Morph mo = new Morph(models.get(s.model()), true, c);
            runs.add(new Run(s, mo.check(s.noteOnly() != null ? s.noteOnly() : s.text())));
            trials += mo.trials;
        }
        return runs;
    }

    private static String fence(String s) { return "```\n" + s.strip() + "\n```\n"; }

    private static String clauses(Sec s) {
        List<String> out = new ArrayList<>();
        for (String l : s.text().split("\n")) if (l.strip().startsWith("- ")) out.add(l.strip().substring(2));
        return String.join(" / ", out);
    }

    private static String verdict(Sec s, Out o) {
        boolean acc = o.status().equals("ACCEPTED");
        if (s.expect().equals("ACCEPT")) return acc ? "ok" : "WRONG_REJECT";
        return acc ? "WRONG_ACCEPT" : "ok";
    }

    private static String name(String file) { return Path.of(file).getFileName().toString(); }

    @Test
    void all() throws Exception {
        extractModels();
        StringBuilder rep = new StringBuilder("# Experiment 1015e: morphology probes and layers over the 1015d checker\n\n");
        Map<String, Map<String, List<Run>>> res = new LinkedHashMap<>();
        for (Cfg c : CONFIGS) {
            Map<String, List<Run>> per = new LinkedHashMap<>();
            long t0 = System.nanoTime();
            trials = 0;
            for (String[] f : FILES) per.put(f[0], pass(f[0], f[1], c));
            res.put(c.name, per);
            System.out.println("EXP1015E config " + c.name + ": " + (System.nanoTime() - t0) / 1_000_000 + " ms, checker runs " + trials);
        }

        // ---- probes: table by category
        rep.append("## Probe outcomes by category (ok / wrongly rejected / wrongly accepted)\n\n| cat | n |");
        for (Cfg c : CONFIGS) rep.append(' ').append(c.name).append(" |");
        rep.append("\n|---|---|").append("---|".repeat(CONFIGS.size())).append('\n');
        Set<String> cats = new LinkedHashSet<>();
        for (Run r : res.get("A").get(PROBES)) cats.add(r.sec().cat());
        for (String cat : cats) {
            StringBuilder row = new StringBuilder("| " + cat + " | ");
            StringBuilder so = new StringBuilder("EXP1015E cat " + cat + ":");
            int n = 0;
            for (Cfg c : CONFIGS) {
                int ok = 0, wr = 0, wa = 0;
                n = 0;
                for (Run r : res.get(c.name).get(PROBES)) {
                    if (!r.sec().cat().equals(cat)) continue;
                    n++;
                    String v = verdict(r.sec(), r.out());
                    if (v.equals("ok")) ok++; else if (v.equals("WRONG_REJECT")) wr++; else wa++;
                }
                if (c == CONFIGS.get(0)) row.append(n).append(" |");
                row.append(' ').append(ok).append('/').append(wr).append('/').append(wa).append(" |");
                so.append(' ').append(c.name).append('=').append(ok).append('/').append(wr).append('/').append(wa);
            }
            rep.append(row).append('\n');
            System.out.println(so + " n=" + n);
        }

        // ---- wrong accepts and wrong rejects per config
        for (Cfg c : CONFIGS) {
            rep.append("\n## Config ").append(c.name).append(": wrong accepts (verbatim, with tree)\n\n");
            List<String> wa = new ArrayList<>(), wr = new ArrayList<>();
            for (Run r : res.get(c.name).get(PROBES)) {
                String v = verdict(r.sec(), r.out());
                if (v.equals("WRONG_ACCEPT")) {
                    wa.add(r.sec().id());
                    rep.append("### ").append(r.sec().id()).append(" `").append(clauses(r.sec())).append("` (expected: ").append(r.sec().note()).append(")\n\n");
                    for (Rewrite w : r.out().rewrites()) rep.append("rewritten [").append(w.how()).append("]: `").append(w.from()).append("` -> `").append(w.to()).append("`\n\n");
                    rep.append(fence(r.out().tree()));
                }
                if (v.equals("WRONG_REJECT")) wr.add(r.sec().id());
            }
            rep.append("\nWrong rejects: ").append(wr).append("\n");
            System.out.println("EXP1015E " + c.name + " wrongAccept=" + wa + " wrongReject=" + wr);
        }

        // ---- per probe detail
        rep.append("\n## Per probe\n");
        List<Run> a = res.get("A").get(PROBES);
        for (int i = 0; i < a.size(); i++) {
            Sec s = a.get(i).sec();
            rep.append("\n### ").append(s.id()).append(" [").append(s.cat()).append("] `").append(clauses(s)).append("`\n\nexpect ").append(s.expect()).append(" — ").append(s.note()).append("\n\n");
            String prevStatus = null, prevBody = null;
            for (Cfg c : CONFIGS) {
                Out o = res.get(c.name).get(PROBES).get(i).out();
                String body = (o.status().equals("ACCEPTED") ? o.tree() : o.diags());
                StringBuilder rw = new StringBuilder();
                for (Rewrite w : o.rewrites()) rw.append("rewritten [").append(w.how()).append("]: `").append(w.from()).append("` -> `").append(w.to()).append("`\n");
                body = rw + body;
                if (o.status().equals(prevStatus) && body.equals(prevBody)) { rep.append(c.name).append(": same as previous\n\n"); continue; }
                rep.append(c.name).append(": ").append(o.status()).append(" (").append(verdict(s, o)).append(")\n\n").append(fence(body)).append('\n');
                prevStatus = o.status();
                prevBody = body;
            }
        }

        // ---- regression against config A (= the unchanged 1015d checker) on the non-probe files
        rep.append("\n## Regression against the 1015d checker (status or tree differs)\n");
        for (Cfg c : CONFIGS) {
            if (c.name.equals("A")) continue;
            for (String[] f : FILES) {
                if (f[0].equals(PROBES)) continue;
                List<Run> base = res.get("A").get(f[0]), cur = res.get(c.name).get(f[0]);
                int st = 0, tr = 0;
                Map<String, Integer> statuses = new TreeMap<>();
                StringBuilder det = new StringBuilder();
                for (int i = 0; i < base.size(); i++) {
                    Out b = base.get(i).out(), o = cur.get(i).out();
                    statuses.merge(o.status(), 1, Integer::sum);
                    boolean sd = !b.status().equals(o.status()), td = !b.tree().equals(o.tree());
                    if (!sd && !td) continue;
                    if (sd) st++; else tr++;
                    det.append("\n#### ").append(c.name).append(' ').append(name(f[0])).append(" §").append(base.get(i).sec().id()).append(": ").append(b.status()).append(" -> ").append(o.status()).append("\n\n");
                    for (Rewrite w : o.rewrites()) det.append("rewritten [").append(w.how()).append("]: `").append(w.from()).append("` -> `").append(w.to()).append("`\n");
                    for (Morph.LDiag d : o.ldiags()) det.append(d.render());
                    if (sd && o.status().equals("ACCEPTED")) det.append(fence(o.tree()));
                }
                rep.append("\n### ").append(c.name).append(' ').append(name(f[0])).append(": sections ").append(base.size()).append(", status differs ").append(st).append(", tree differs ").append(tr).append(", outcomes ").append(statuses).append('\n').append(det);
                System.out.println("EXP1015E regression " + c.name + " " + name(f[0]) + ": sections=" + base.size() + " statusDiff=" + st + " treeDiff=" + tr + " " + statuses);
            }
        }

        // ---- every rewrite (clauses accepted that exact matching rejects), per config
        rep.append("\n## Lines accepted through a rewrite\n");
        for (Cfg c : CONFIGS) {
            if (c.name.equals("A")) continue;
            Map<String, Integer> byHow = new TreeMap<>();
            StringBuilder det = new StringBuilder();
            for (String[] f : FILES) for (Run r : res.get(c.name).get(f[0])) for (Rewrite w : r.out().rewrites()) {
                byHow.merge(w.how() + (f[0].equals(PROBES) ? " (probes)" : " (other inputs)"), 1, Integer::sum);
                det.append("- ").append(name(f[0])).append(" §").append(r.sec().id()).append(" [").append(w.how()).append("] `").append(w.from()).append("` -> `").append(w.to()).append("` => ").append(r.out().status()).append('\n');
            }
            rep.append("\n### ").append(c.name).append(": ").append(byHow).append("\n\n").append(det);
            System.out.println("EXP1015E rewrites " + c.name + ": " + byHow);
        }

        // ---- ambiguity
        rep.append("\n## Ambiguity (clauses with more than one distinct tree over the line as written and its variants)\n\n");
        int[] tot = new int[5];
        for (String[] f : FILES) {
            List<Sec> secs = sections(f[0], f[1]);
            Map<String, MV> models = models(secs, true);
            int[] sum = new int[5];
            List<String> detail = new ArrayList<>();
            Cfg c = cfg("amb", x -> { x.threeClass = true; x.attr = true; });
            for (Sec s : secs) {
                if (s.noteOnly() != null) continue;
                int[] r = new Morph(models.get(s.model()), true, c).ambiguity(s.text(), detail);
                for (int k = 0; k < 5; k++) { sum[k] += r[k]; tot[k] += r[k]; }
            }
            rep.append("- ").append(name(f[0])).append(": clauses ").append(sum[0]).append("; >1 tree as written ").append(sum[1]).append("; with agreement variants ").append(sum[2])
                    .append("; with three-class ").append(sum[3]).append("; with attribute fallback ").append(sum[4]).append('\n');
            for (String d : detail) rep.append("  - ").append(d).append('\n');
            System.out.println("EXP1015E ambiguity " + name(f[0]) + ": clauses=" + sum[0] + " asWritten=" + sum[1] + " +agreement=" + sum[2] + " +threeClass=" + sum[3] + " +attr=" + sum[4] + " " + detail);
        }
        System.out.println("EXP1015E ambiguity TOTAL: clauses=" + tot[0] + " asWritten=" + tot[1] + " +agreement=" + tot[2] + " +threeClass=" + tot[3] + " +attr=" + tot[4]);
        System.out.println("EXP1015E sizes: critical=" + Morph.CRITICAL.size() + " equivalences=" + Morph.EQUIV.length + " (+1 contraction pattern, 12 auxiliaries) eventAux=" + Morph.EVENT_AUX.length
                + " ignorable=" + (Morph.IGNORABLE.size() + 1) + " glue=" + Morph.GLUE.size() + " attrCritical=" + Morph.ATTR_CRITICAL.size() + " lemmaFix=" + Morph.LEMMA_FIX.size());
        Files.writeString(OUT.resolve("report.md"), rep.toString());
        System.out.println("EXP1015E report: " + OUT.resolve("report.md").toAbsolutePath());
    }

    private static String s3(String b) { return b.matches(".*[^aeiou]y") ? b.substring(0, b.length() - 1) + "ies" : b.matches(".*(s|sh|ch|x)") ? b + "es" : b + "s"; }

    private static String ed(String b) {
        if (b.equals("set")) return "set";
        if (b.equals("give")) return "gave";
        if (Set.of("flag", "occur").contains(b)) return b + b.charAt(b.length() - 1) + "ed";
        return b.endsWith("e") ? b + "d" : b.matches(".*[^aeiou]y") ? b.substring(0, b.length() - 1) + "ied" : b + "ed";
    }

    private static String ing(String b) {
        if (Set.of("flag", "occur", "set").contains(b)) return b + b.charAt(b.length() - 1) + "ing";
        return b.endsWith("e") ? b.substring(0, b.length() - 1) + "ing" : b + "ing";
    }

    /** Part C: is the real lemmatiser reliable on the content words of both models? */
    @Test
    void lemmas() throws Exception {
        extractModels();
        StringBuilder rep = new StringBuilder("# Lemmas of content words (real tokenizer)\n\n");
        int forms = 0, wrong = 0;
        Set<String> wrongForms = new LinkedHashSet<>();
        for (String mn : List.of("billing", "travel")) {
            Morph mo = new Morph(D.load(modelPath(mn)), true, new Cfg("x"));
            rep.append("## ").append(mn).append("\n\naction verbs ").append(mo.actionVerbs).append(", event verbs ").append(mo.eventVerbs).append(" (passive: ").append(mo.passiveEventVerbs).append(")\n\nlemma -> shape word: ").append(mo.contentByLemma).append("\n\n");
            System.out.println("EXP1015E lemmas " + mn + ": actions=" + mo.actionVerbs + " events=" + mo.eventVerbs + " byLemma=" + mo.contentByLemma);
            for (var en : mo.contentByLemma.entrySet()) {
                String shape = en.getValue(), base = en.getKey();
                boolean action = mo.actionVerbs.contains(shape);
                // the dictionary base form: the lemma the tokenizer gives the shape word may itself be wrong
                String dict = shape.equals("fails") ? "fail" : shape.equals("occurs") ? "occur" : shape.equals("requested") ? "request" : shape.equals("approved") ? "approve"
                        : shape.equals("loaded") ? "load" : shape.equals("rescheduled") ? "reschedule" : shape;
                List<String> fs = List.of(dict, s3(dict), ed(dict), ing(dict), dict.equals("give") ? "given" : ed(dict));
                List<String> carriers = action
                        ? List.of("% the customer to collections", "please % the customer", "the system % the customer", "the customer is % to collections", "the customer gets %")
                        : List.of("a login %", "a transfer is %", "a transfer was %", "a transfer has been %", "a login has %");
                for (String f : new LinkedHashSet<>(fs)) {
                    Map<String, List<String>> byLemma = new TreeMap<>();
                    for (String c : carriers) {
                        String sent = c.replace("%", f);
                        for (AnnotatedToken t : D.annotated(sent)) if (t.surface().equalsIgnoreCase(f)) byLemma.computeIfAbsent(t.lemma() + "/" + t.pos(), k -> new ArrayList<>()).add(sent);
                    }
                    forms++;
                    boolean bad = byLemma.keySet().stream().anyMatch(k -> !k.substring(0, k.indexOf('/')).equals(base));
                    if (bad) { wrong++; wrongForms.add(mn + ":" + f + "(shape lemma " + base + ")" + byLemma.keySet()); }
                    rep.append("- ").append(f).append(" (shape word ").append(shape).append(", shape lemma ").append(base).append("): ").append(bad ? "MISMATCH " : "").append(byLemma).append('\n');
                }
            }
        }
        System.out.println("EXP1015E lemmas: forms=" + forms + " withSomeWrongLemma=" + wrong);
        for (String w : wrongForms) System.out.println("EXP1015E lemma mismatch " + w);
        System.out.println("EXP1015E lemma of 'no' in 'the customer has no invoices': " + D.annotated("the customer has no invoices").stream().map(t -> t.surface() + "=" + t.lemma()).toList());
        Files.writeString(OUT.resolve("report-lemmas.md"), rep.toString());
    }

    /** optional variant of (iii): accept it / its / they / their when exactly one thing fits; what happens when a line is inserted above. */
    @Test
    void pronounVariant() throws Exception {
        extractModels();
        String head = "Rule: e\nWhen all of the following hold:\n";
        String tail = "then:\n- notify account manager about the customer\n";
        String[][] ex = {
                {"ex1 before", "- a customer has an order\n- its amount is over $500\n"},
                {"ex1 after inserting 'the customer has a payment'", "- a customer has an order\n- the customer has a payment\n- its amount is over $500\n"},
                {"ex2 before", "- a customer has an order\n- its amount is over $500\n"},
                {"ex2 after inserting 'a payment's customer has an order'", "- a customer has an order\n- a payment's customer has an order\n- its amount is over $500\n"},
                {"ex3 before", "- a customer has an invoice\n- it is overdue\n"},
                {"ex3 after inserting 'the customer has another invoice'", "- a customer has an invoice\n- the customer has another invoice\n- it is overdue\n"},
                {"ex4 before", "- a customer has an invoice\n- their status is not pending\n"},
                {"ex4 after inserting 'the customer has an invoice' above", "- a customer has an invoice\n- the customer has an invoice\n- their status is not pending\n"},
        };
        StringBuilder rep = new StringBuilder("# Optional pronoun variant\n");
        for (String[] e : ex) {
            Out o = new Morph(D.load(modelPath("billing")), true, cfg("BP", c -> c.pronounAccept = true)).check(head + e[1] + tail);
            StringBuilder sb = new StringBuilder();
            for (Rewrite w : o.rewrites()) sb.append(" [").append(w.from()).append(" => ").append(w.to()).append("]");
            for (Morph.LDiag d : o.ldiags()) sb.append(" {").append(d.kind()).append(": ").append(d.reason()).append("}");
            System.out.println("EXP1015E pronoun " + e[0] + ": " + o.status() + sb);
            rep.append("\n## ").append(e[0]).append(": ").append(o.status()).append("\n\n").append(fence(e[1])).append(sb).append("\n\n").append(fence(o.tree() + o.diags()));
        }
        Files.writeString(OUT.resolve("report-pronouns.md"), rep.toString());
    }
}
