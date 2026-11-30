package io.casehub.template.registry.nlp.svo.experiment1015g;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * THROWAWAY experiment (#1015 round 8): run-time matching harness, no language model at run time.
 * Entry points (property driven, skipped when the properties are absent):
 * <ul>
 * <li>#run   -Dexp.sentences=&lt;tsv&gt; [-Dexp.variations=&lt;file&gt;[,&lt;file&gt;...]] -Dexp.out=&lt;tsv&gt; [-Dexp.strict=false]</li>
 * <li>#admit -Dexp.proposals=&lt;file&gt; [-Dexp.variations=...] -Dexp.regression=&lt;tsv&gt; -Dexp.out=&lt;tsv&gt; [-Dexp.admitted=&lt;file&gt;]</li>
 * <li>#shapes -Dexp.out=&lt;md&gt; — writes the clause-shape catalogue generated from the checker</li>
 * </ul>
 * Documentation: wksp …/explorations/exp3/runtime/harness.md, variation-format.md, clause-shapes.md.
 */
class Experiment1015gTest {

    private static String prop(String k) { String v = System.getProperty(k); return v == null || v.isBlank() ? null : v.trim(); }

    private static List<Path> paths(String csv) {
        List<Path> out = new ArrayList<>();
        if (csv == null) return out;
        for (String s : csv.split(",")) if (!s.isBlank()) out.add(Path.of(s.trim()));
        return out;
    }

    private static List<String[]> tsv(Path p, int min) throws Exception {
        List<String[]> out = new ArrayList<>();
        for (String l : Files.readAllLines(p)) {
            if (l.isBlank() || l.startsWith("#")) continue;
            String[] c = l.split("\t", -1);
            if (c.length < min) throw new IllegalArgumentException(p + ": expected at least " + min + " tab-separated columns: " + l);
            if (c[0].trim().equalsIgnoreCase("id")) continue;
            out.add(c);
        }
        return out;
    }

    private static String cell(String s) { return s == null ? "" : s.replace('\t', ' ').replace('\n', ' '); }

    @Test
    void run() throws Exception {
        String sent = prop("exp.sentences"), outp = prop("exp.out");
        Assumptions.assumeTrue(sent != null && outp != null, "needs -Dexp.sentences and -Dexp.out");
        boolean strict = !"false".equals(prop("exp.strict"));
        List<V.Var> vars = V.load(paths(prop("exp.variations")));
        List<String[]> rows = tsv(Path.of(sent), 3);
        Map<String, List<V.Var>> active = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        StringBuilder out = new StringBuilder("id\toutcome\tlayer\tvariations\tcanonical\tfingerprint\treadings\tdiagnostic\tms\tkind\ttree\n");
        Map<String, Integer> counts = new TreeMap<>();
        long t0 = System.currentTimeMillis();
        for (String[] r : rows) {
            String id = r[0].trim(), model = r[1].trim(), text = r[2].trim(), kind = r.length > 3 ? r[3].trim() : "";
            G.M m = G.model(model);
            List<V.Var> av = active.computeIfAbsent(model, k -> H.active(vars, m, strict, warnings));
            H.Res x = H.run(m, text, av);
            String diag = x.diag() == null ? "" : x.diag();
            if (!x.accepted() && x.readings() < 2 && diag.isEmpty()) diag = "no reading";
            out.append(String.join("\t", cell(id), x.outcome(), x.layer(), cell(x.vids()), cell(x.canon()), cell(x.fp()), String.valueOf(x.readings()), cell(diag), String.valueOf(x.ms()), cell(kind), cell(x.norm()))).append('\n');
            String key = x.accepted() ? "ACCEPT " + x.layer() : x.readings() >= 2 ? "REJECT ambiguous" : "REJECT no reading";
            counts.merge(key, 1, Integer::sum);
            counts.merge("  " + model + " " + key, 1, Integer::sum);
            if (!kind.isEmpty()) counts.merge("  kind=" + kind + " " + key, 1, Integer::sum);
        }
        Path op = Path.of(outp);
        if (op.getParent() != null) Files.createDirectories(op.getParent());
        Files.writeString(op, out.toString());
        StringBuilder sum = new StringBuilder("\n==== experiment1015g #run: " + rows.size() + " sentences, " + vars.size() + " variations loaded, " + (System.currentTimeMillis() - t0) + " ms\n");
        for (String w : new java.util.LinkedHashSet<>(warnings)) sum.append("  warning: ").append(w).append('\n');
        for (var e : counts.entrySet()) if (!e.getKey().startsWith("  ")) sum.append(String.format("  %-22s %d%n", e.getKey(), e.getValue()));
        for (var e : counts.entrySet()) if (e.getKey().startsWith("  ")) sum.append(String.format("  %-30s %d%n", e.getKey(), e.getValue()));
        sum.append("  distinct texts checked: ").append(H.baseMisses).append(" (").append(H.baseCalls).append(" lookups)\n  output: ").append(op.toAbsolutePath()).append('\n');
        System.out.println(sum);
        Files.writeString(Path.of(outp + ".summary.txt"), sum.toString());
    }

    @Test
    void admit() throws Exception {
        String prop = prop("exp.proposals"), regp = prop("exp.regression"), outp = prop("exp.out");
        Assumptions.assumeTrue(prop != null && regp != null && outp != null, "needs -Dexp.proposals, -Dexp.regression and -Dexp.out");
        List<V.Var> current = V.load(paths(prop("exp.variations")));
        List<V.Var> proposals = V.load(List.of(Path.of(prop)));
        List<H.Reg> regs = new ArrayList<>();
        for (String[] r : tsv(Path.of(regp), 4)) regs.add(new H.Reg(r[0].trim(), r[1].trim(), r[2].trim(), r[3].trim()));
        long t0 = System.currentTimeMillis();
        H.Admission ad = H.admit(current, proposals, regs);
        StringBuilder out = new StringBuilder("id\tverdict\tcheck\tdetail\n");
        int admitted = 0;
        for (H.Verdict v : ad.verdicts) { out.append(String.join("\t", cell(v.id()), v.verdict(), v.check(), cell(v.detail()))).append('\n'); if (v.verdict().equals("ADMIT")) admitted++; }
        Path op = Path.of(outp);
        if (op.getParent() != null) Files.createDirectories(op.getParent());
        Files.writeString(op, out.toString());
        String adm = prop("exp.admitted");
        if (adm != null) {
            StringBuilder sb = new StringBuilder("# admitted by experiment1015g #admit from " + prop + "\n");
            for (V.Var v : ad.admitted) sb.append(v.text()).append('\n');
            Files.writeString(Path.of(adm), sb.toString());
        }
        StringBuilder sum = new StringBuilder("\n==== experiment1015g #admit: " + proposals.size() + " proposals, " + admitted + " admitted, " + regs.size() + " regression sentences, " + (System.currentTimeMillis() - t0) + " ms\n");
        for (H.Verdict v : ad.verdicts) sum.append(String.format("  %-14s %-6s %-2s %s%n", v.id(), v.verdict(), v.check(), v.detail()));
        for (String n : ad.notes) sum.append("  note: ").append(n).append('\n');
        sum.append("  output: ").append(op.toAbsolutePath()).append('\n');
        System.out.println(sum);
        Files.writeString(Path.of(outp + ".summary.txt"), sum.toString());
    }

    @Test
    void shapes() throws Exception {
        String outp = prop("exp.out");
        Assumptions.assumeTrue(outp != null, "needs -Dexp.out");
        Files.writeString(Path.of(outp), Shapes.catalogue(List.of("billing", "travel", "people")));
        System.out.println("catalogue written to " + outp);
    }
}
