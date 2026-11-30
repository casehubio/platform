package io.casehub.template.registry.nlp.svo.experiment1015i;

import java.nio.file.Path;

/**
 * THROWAWAY (#1015 round 10): command-line launcher used by exp3/assembler/run_asm.py (several JVMs started directly on the
 * compiled test classes). args: sentences.tsv out.tsv stages [variations-csv|-] [aliases-csv|-] [capMs] [append:true|false].
 * Exits with status 3 right after writing a row that timed out; the driver restarts it on the remaining sentences.
 */
public final class Experiment1015iMain {
    public static void main(String[] a) throws Exception {
        String vars = a.length > 3 && !a[3].equals("-") ? a[3] : null;
        String als = a.length > 4 && !a[4].equals("-") ? a[4] : null;
        long cap = a.length > 5 ? Long.parseLong(a[5]) : 10_000;
        boolean append = a.length > 6 && Boolean.parseBoolean(a[6]);
        Run10.run(Path.of(a[0]), Path.of(a[1]), Run10.stages(a[2]), Run10.paths(vars), Run10.paths(als), !"false".equals(System.getProperty("exp.strict")), cap, append, true);
        System.exit(0);
    }
}
