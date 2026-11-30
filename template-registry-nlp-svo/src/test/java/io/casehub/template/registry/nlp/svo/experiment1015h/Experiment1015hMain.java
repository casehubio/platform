package io.casehub.template.registry.nlp.svo.experiment1015h;

import java.nio.file.Path;

/**
 * THROWAWAY (#1015 round 9): command-line launcher used by exp3/prepass/run_prepass.py (the JVM is started directly on the
 * compiled test classes, several in parallel). args: sentences.tsv out.tsv stages [variations-csv|-] [capMs] [append:true|false].
 * Exits with status 3 right after writing a TIMEOUT row; the driver restarts it on the remaining sentences.
 */
public final class Experiment1015hMain {
    public static void main(String[] a) throws Exception {
        String vars = a.length > 3 && !a[3].equals("-") ? a[3] : null;
        long cap = a.length > 4 ? Long.parseLong(a[4]) : 10_000;
        boolean append = a.length > 5 && Boolean.parseBoolean(a[5]);
        Run9.run(Path.of(a[0]), Path.of(a[1]), Run9.stages(a[2]), Run9.paths(vars), !"false".equals(System.getProperty("exp.strict")), cap, append, true);
        System.exit(0);
    }
}
