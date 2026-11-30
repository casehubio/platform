package io.casehub.template.registry.nlp.svo.experiment1015h;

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
 * THROWAWAY experiment (#1015 round 9): runs sentences through H9 and writes the round 8 output columns plus a "stages" column.
 * Each sentence runs on a worker thread with a time cap; a sentence over the cap gets a REJECT TIMEOUT row. In "exit on
 * timeout" mode (the command-line launcher) the process then exits with status 3 so that the driver can restart it on the
 * remaining sentences (the runaway thread cannot be stopped inside the JVM).
 */
final class Run9 {

    static final String HEADER = "id\toutcome\tlayer\tvariations\tcanonical\tfingerprint\treadings\tdiagnostic\tms\tkind\ttree\tstages";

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
            if (y.equals("ALL")) { s.addAll(List.of("FP", "CTX", "SPLIT", "EQ", "REF", "CLAUSE", "L1FIX")); continue; }
            if (!List.of("FP", "CTX", "SPLIT", "EQ", "REF", "CLAUSE", "L1FIX").contains(y)) throw new IllegalArgumentException("unknown stage " + x);
            s.add(y);
        }
        return s;
    }

    /** @return number of sentences written; exits the JVM (status 3) after a timeout row when exitOnTimeout. */
    static int run(Path sentences, Path out, Set<String> stages, List<Path> variations, boolean strict, long capMs, boolean append, boolean exitOnTimeout) throws Exception {
        List<Object> vars = variations.isEmpty() ? List.of() : R.loadVars(variations);
        List<String[]> rows = tsv(sentences, 3);
        Map<String, List<Object>> active = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        if (out.getParent() != null) Files.createDirectories(out.getParent());
        Map<String, Integer> counts = new TreeMap<>();
        long t0 = System.currentTimeMillis();
        ExecutorService ex = Executors.newCachedThreadPool(r -> { Thread th = new Thread(r, "sentence"); th.setDaemon(true); return th; });
        int n = 0;
        try (BufferedWriter w = Files.newBufferedWriter(out, StandardCharsets.UTF_8, append ? new StandardOpenOption[] {StandardOpenOption.CREATE, StandardOpenOption.APPEND} : new StandardOpenOption[] {StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE})) {
            if (!append) { w.write(HEADER); w.write('\n'); w.flush(); }
            for (String[] r : rows) {
                String id = r[0].trim(), model = r[1].trim(), text = r[2].trim(), kind = r.length > 3 ? r[3].trim() : "";
                R.M m = R.model(model);
                List<Object> av = active.computeIfAbsent(model, k -> vars.isEmpty() ? List.of() : R.active(vars, m, strict, warnings));
                long s0 = System.currentTimeMillis();
                Future<H9.Res> f = ex.submit(() -> H9.run(m, text, av, stages));
                H9.Res x;
                boolean timeout = false;
                try {
                    x = f.get(capMs, TimeUnit.MILLISECONDS);
                } catch (TimeoutException te) {
                    f.cancel(true);
                    timeout = true;
                    x = new H9.Res("REJECT", "-", "-", "-", "-", "-", 0, "TIMEOUT after " + capMs + " ms", System.currentTimeMillis() - s0, "-");
                } catch (java.util.concurrent.ExecutionException ee) {
                    Throwable c = ee.getCause();
                    x = new H9.Res("REJECT", "-", "-", "-", "-", "-", 0, "ERROR " + c, System.currentTimeMillis() - s0, "-");
                    if (c instanceof OutOfMemoryError) timeout = true;
                }
                String diag = x.diag() == null ? "" : x.diag();
                w.write(String.join("\t", cell(id), x.outcome(), x.layer(), cell(x.vids()), cell(x.canon()), cell(x.fp()), String.valueOf(x.readings()), cell(diag), String.valueOf(x.ms()), cell(kind), cell(x.norm()), cell(x.stages())));
                w.write('\n');
                w.flush();
                n++;
                String key = x.accepted() ? "ACCEPT " + x.layer() : x.readings() >= 2 ? "REJECT ambiguous" : "REJECT no reading";
                counts.merge(key, 1, Integer::sum);
                if (timeout && exitOnTimeout) { w.flush(); System.out.flush(); Runtime.getRuntime().halt(3); }
            }
        }
        StringBuilder sum = new StringBuilder("\n==== experiment1015h #run: " + rows.size() + " sentences, stages " + stages + ", " + vars.size() + " variations loaded, " + (System.currentTimeMillis() - t0) + " ms\n");
        for (String wn : new LinkedHashSet<>(warnings)) sum.append("  warning: ").append(wn).append('\n');
        for (var e : counts.entrySet()) sum.append(String.format("  %-22s %d%n", e.getKey(), e.getValue()));
        sum.append("  distinct texts checked: ").append(H9.baseMisses).append(" (").append(H9.baseCalls).append(" lookups)\n  output: ").append(out.toAbsolutePath()).append('\n');
        System.out.println(sum);
        if (!append) Files.writeString(Path.of(out + ".summary.txt"), sum.toString());
        return n;
    }

    static List<Path> paths(String csv) {
        List<Path> out = new ArrayList<>();
        if (csv == null) return out;
        for (String s : csv.split(",")) if (!s.isBlank()) out.add(Path.of(s.trim()));
        return out;
    }
}
