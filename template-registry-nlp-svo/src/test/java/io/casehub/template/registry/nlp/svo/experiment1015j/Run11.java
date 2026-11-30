package io.casehub.template.registry.nlp.svo.experiment1015j;

import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * THROWAWAY (#1015 round 11): round 10's runner plus two stages. CONS (Cons): the conservation check on the final tree of every
 * accepted reading, whichever layer produced it. FIX (Guard + Asm with fix on): safety-rules.md sections 2–4. A reading CONS or a
 * FIX tree check fails is discarded and still counts as a reading (no other layer is asked; an ambiguity stays an ambiguity).
 * Two extra columns record what CONS and FIX did, or with the stage off what they would have said of the accepted reading.
 * <p>
 * Round 10: runs sentences through the round 9 stages (called unchanged by reflection) and / or the
 * assembler (ASM). Stage list: any of round 9's FP, CTX, SPLIT, EQ, REF, CLAUSE, L1FIX (or ALL), plus ASM.
 * <ul>
 * <li>{@code ASM} alone: the assembler only, its candidates checked by L0 with FP + CTX (Chk).</li>
 * <li>{@code ALL,ASM} (or any round 9 list plus ASM): round 9 first; ASM only for statements round 9 rejects.</li>
 * <li>no ASM: round 9 as is.</li>
 * </ul>
 * Each part has its own time cap; a part over the cap is a REJECT with diagnostic TIMEOUT. Output: round 9's columns plus
 * {@code classes} (every word with its class M / L / C / G / U, several meanings joined by |) and {@code unknown}.
 */
final class Run11 {

    static final String HEADER = "id\toutcome\tlayer\tvariations\tcanonical\tfingerprint\treadings\tdiagnostic\tms\tkind\ttree\tstages\tclasses\tunknown\tcons\tfix";

    static String safe(java.util.function.Supplier<String> s) {
        try { return s.get(); } catch (RuntimeException e) { return "check failed: " + e; }
    }

    static Cons.Res safeCons(B.M m, Lx lx, String text, String norm) {
        try { return Cons.check(m, lx, text, norm); } catch (RuntimeException e) { return new Cons.Res(false, "check failed: " + e); }
    }

    static final List<String> R9 = List.of("FP", "CTX", "SPLIT", "EQ", "REF", "CLAUSE", "L1FIX");

    static List<String[]> tsv(Path p, int min) throws Exception {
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

    static String cell(String s) { return s == null ? "" : s.replace('\t', ' ').replace('\n', ' '); }

    static Set<String> stages(String csv) {
        Set<String> s = new LinkedHashSet<>();
        if (csv == null) return s;
        for (String x : csv.split(",")) {
            String y = x.trim().toUpperCase();
            if (y.isEmpty() || y.equals("NONE")) continue;
            if (y.equals("ALL")) { s.addAll(R9); continue; }
            if (!R9.contains(y) && !y.equals("ASM") && !y.equals("CONS") && !y.equals("FIX")) throw new IllegalArgumentException("unknown stage " + x);
            s.add(y);
        }
        return s;
    }

    static List<Path> paths(String csv) {
        List<Path> out = new ArrayList<>();
        if (csv == null) return out;
        for (String s : csv.split(",")) if (!s.isBlank() && !s.equals("-")) out.add(Path.of(s.trim()));
        return out;
    }

    record Row(String outcome, String layer, String vids, String canon, String fp, String norm, int readings, String diag, long ms, String stages, String classes, String unknown) {}

    /** @return number of rows written; with exitOnTimeout the JVM halts (status 3) after a row with a timeout. */
    static int run(Path sentences, Path out, Set<String> stages, List<Path> variations, List<Path> aliasFiles, boolean strict, long capMs, boolean append, boolean exitOnTimeout) throws Exception {        boolean asm = stages.contains("ASM"), cons = stages.contains("CONS"), fix = stages.contains("FIX");
        Set<String> r9 = new LinkedHashSet<>(stages);
        r9.removeAll(List.of("ASM", "CONS", "FIX"));
        boolean asmOnly = asm && (r9.isEmpty() || (r9.size() <= 2 && R9.subList(0, 2).containsAll(r9)));
        List<Object> vars = variations.isEmpty() ? List.of() : B.loadVars(variations);
        Aliases al = aliasFiles.isEmpty() ? Aliases.empty() : Aliases.load(aliasFiles);
        List<String[]> rows = tsv(sentences, 3);
        Map<String, List<Object>> active = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>(al.bad);
        if (out.getParent() != null) Files.createDirectories(out.getParent());
        Map<String, Integer> counts = new TreeMap<>();
        long t0 = System.currentTimeMillis();
        ExecutorService ex = Executors.newCachedThreadPool(r -> { Thread th = new Thread(r, "sentence"); th.setDaemon(true); return th; });
        int n = 0;
        try (BufferedWriter w = Files.newBufferedWriter(out, StandardCharsets.UTF_8, append ? new StandardOpenOption[] {StandardOpenOption.CREATE, StandardOpenOption.APPEND} : new StandardOpenOption[] {StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE})) {
            if (!append) { w.write(HEADER); w.write('\n'); w.flush(); }
            for (String[] r : rows) {
                String id = r[0].trim(), model = r[1].trim(), text = r[2].trim(), kind = r.length > 3 ? r[3].trim() : "";
                B.M m = B.model(model);
                if (asm) for (String p : Lx.of(m, al, fix).aliasProblems) if (!warnings.contains(p)) warnings.add(p);
                List<Object> av = active.computeIfAbsent(model, k -> vars.isEmpty() ? List.of() : B.active(vars, m, strict, warnings));
                Lx lxc = Lx.of(m, al, fix), lxf = Lx.of(m, al, true);
                // CONS and the FIX tree checks: one verifier, applied to the final tree of whichever layer produced the reading
                List<String> consNotes = new ArrayList<>(), fixNotes = new ArrayList<>();
                java.util.function.Function<String, String> verify = norm -> {
                    if (fix) {
                        String g = safe(() -> Guard.tree(m, lxf, text, norm));
                        if (g != null) { fixNotes.add(g); return "fix " + g; }
                    }
                    if (cons) {
                        Cons.Res c = safeCons(m, lxc, text, norm);
                        if (!c.ok()) { consNotes.add(c.detail()); return "cons-fail: " + c.detail(); }
                    }
                    return null;
                };
                String guardText = safe(() -> Guard.text(m, lxf, text));
                boolean timeout = false;
                Row row = null;
                String r9diag = null;
                if (fix && guardText != null) row = new Row("REJECT", "-", "-", "-", "-", "-", 0, "fix: " + guardText, 0, "-", "-", "-");
                if (row == null && !asmOnly) {
                    long s0 = System.currentTimeMillis();
                    Future<B.Res9> f = ex.submit(() -> B.run9(m, text, av, r9));
                    try {
                        B.Res9 x = f.get(capMs, TimeUnit.MILLISECONDS);
                        String why = x.accepted() && (cons || fix) ? verify.apply(x.norm()) : null;
                        if (x.accepted() && why == null) row = new Row(x.outcome(), x.layer(), x.vids(), x.canon(), x.fp(), x.norm(), x.readings(), x.diag(), x.ms(), x.stages(), "-", "-");
                        else if (x.accepted()) {
                            // the reading still counts: the statement is rejected, ASM is not asked for another reading
                            r9diag = "the reading of round 9 (" + x.layer() + ") is discarded, " + why + " `" + x.canon() + "`";
                            row = new Row("REJECT", "-", "-", "-", "-", "-", 1, r9diag, x.ms(), "-", "-", "-");
                        } else if (!asm) row = new Row(x.outcome(), x.layer(), x.vids(), x.canon(), x.fp(), x.norm(), x.readings(), x.diag(), x.ms(), x.stages(), "-", "-");
                        else r9diag = x.diag();
                    } catch (TimeoutException te) {
                        f.cancel(true);
                        timeout = true;
                        r9diag = "TIMEOUT after " + capMs + " ms";
                        if (!asm) row = new Row("REJECT", "-", "-", "-", "-", "-", 0, r9diag, System.currentTimeMillis() - s0, "-", "-", "-");
                    } catch (java.util.concurrent.ExecutionException ee) {
                        r9diag = "ERROR " + ee.getCause();
                        if (ee.getCause() instanceof OutOfMemoryError) timeout = true;
                        if (!asm) row = new Row("REJECT", "-", "-", "-", "-", "-", 0, r9diag, System.currentTimeMillis() - s0, "-", "-", "-");
                    }
                }
                if (row == null) {
                    long s0 = System.currentTimeMillis();
                    Future<Asm.Result> f = ex.submit(() -> Asm.run(m, text, al, false, fix, cons || fix ? verify : null));
                    Asm.Result a;
                    try {
                        a = f.get(capMs, TimeUnit.MILLISECONDS);
                    } catch (TimeoutException te) {
                        f.cancel(true);
                        timeout = true;
                        a = new Asm.Result("REJECT", 0, 0, safeClasses(m, al, text, fix), "-", "-", "-", "-", "TIMEOUT after " + capMs + " ms", List.of());
                    } catch (java.util.concurrent.ExecutionException ee) {
                        Throwable c = ee.getCause();
                        a = new Asm.Result("REJECT", 0, 0, safeClasses(m, al, text, fix), "-", "-", "-", "-", "ERROR " + c, List.of());
                        if (c instanceof OutOfMemoryError || c instanceof StackOverflowError) timeout = true;
                    }
                    long ms = System.currentTimeMillis() - s0;
                    String diag = a.diag() + (r9diag == null ? "" : " || round 9: " + r9diag);
                    boolean acc = a.outcome().equals("ACCEPT");
                    row = new Row(a.outcome(), acc ? "ASM" : "-", "-", acc ? a.canon() : "-", acc ? a.fp() : "-", acc ? a.norm() : "-", a.readings(), diag, ms, acc ? "ASM" : "-", a.classes(), a.unknown());
                }
                if (row.classes().equals("-")) {
                    // the classification is recorded for every statement, also where round 9 decided
                    List<Lx.Item> items = classifySafe(m, al, text, fix);
                    String unk = items == null ? "-" : String.join(",", Lx.unknown(items));
                    row = new Row(row.outcome(), row.layer(), row.vids(), row.canon(), row.fp(), row.norm(), row.readings(), row.diag(), row.ms(), row.stages(),
                            items == null ? "-" : Lx.classes(items), unk.isEmpty() ? "-" : unk);
                }
                // what CONS and FIX say: when the stage is on, what it discarded; when off, what it would have said of the accepted reading
                boolean accepted = row.outcome().equals("ACCEPT");
                final String finalNorm = row.norm();
                String consCol, fixCol;
                if (cons) consCol = accepted ? "pass" + (consNotes.isEmpty() ? "" : "; discarded: " + String.join(" ;; ", consNotes)) : consNotes.isEmpty() ? "-" : "cons-fail: " + String.join(" ;; ", consNotes);
                else if (accepted) { Cons.Res c = safeCons(m, lxc, text, finalNorm); consCol = c.ok() ? "would pass" : "would fail: " + c.detail(); }
                else consCol = "-";
                if (fix) fixCol = guardText != null ? "rejected: " + guardText : accepted ? "pass" + (fixNotes.isEmpty() ? "" : "; discarded: " + String.join(" ;; ", fixNotes)) : fixNotes.isEmpty() ? "-" : "discarded: " + String.join(" ;; ", fixNotes);
                else if (accepted) {
                    String g = guardText != null ? guardText : safe(() -> Guard.tree(m, lxf, text, finalNorm));
                    fixCol = g == null ? "would pass" : "would reject: " + g;
                } else fixCol = "-";
                w.write(String.join("\t", cell(id), row.outcome(), row.layer(), cell(row.vids()), cell(row.canon()), cell(row.fp()), String.valueOf(row.readings()), cell(row.diag()), String.valueOf(row.ms()), cell(kind),
                        cell(row.norm()), cell(row.stages()), cell(row.classes()), cell(row.unknown()), cell(consCol), cell(fixCol)));
                w.write('\n');
                w.flush();
                n++;
                String key = row.outcome().equals("ACCEPT") ? "ACCEPT " + row.layer() : row.readings() >= 2 ? "REJECT ambiguous" : "REJECT no reading";
                counts.merge(key, 1, Integer::sum);
                if (timeout && exitOnTimeout) { w.flush(); System.out.flush(); Runtime.getRuntime().halt(3); }
            }
        }
        StringBuilder sum = new StringBuilder("\n==== experiment1015j #run: " + rows.size() + " sentences, stages " + stages + ", " + vars.size() + " variations, " + al.all.size() + " aliases, "
                + (System.currentTimeMillis() - t0) + " ms\n");
        for (String wn : new LinkedHashSet<>(warnings)) sum.append("  warning: ").append(wn).append('\n');
        for (var e : counts.entrySet()) sum.append(String.format("  %-22s %d%n", e.getKey(), e.getValue()));
        sum.append("  output: ").append(out.toAbsolutePath()).append('\n');
        System.out.println(sum);
        if (!append) Files.writeString(Path.of(out + ".summary.txt"), sum.toString());
        return n;}

    private static List<Lx.Item> classifySafe(B.M m, Aliases al, String text, boolean fix) {
        try { return Lx.of(m, al, fix).classify(text); } catch (RuntimeException e) { return null; }
    }

    private static String safeClasses(B.M m, Aliases al, String text, boolean fix) {
        try { return Lx.classes(Lx.of(m, al, fix).classify(text)); } catch (RuntimeException e) { return "-"; }
    }
}
