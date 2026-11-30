package io.casehub.template.registry.nlp.svo.experiment1015h;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

/**
 * THROWAWAY experiment (#1015 round 9): deterministic structural pre-pass before the round 8 stack.
 * <ul>
 * <li>#run -Dexp.sentences=&lt;tsv&gt; -Dexp.out=&lt;tsv&gt; [-Dexp.variations=&lt;file&gt;[,...]] [-Dexp.strict=false]
 * [-Dexp.stages=FP,CTX,SPLIT,EQ,REF,CLAUSE,L1FIX | ALL] [-Dexp.capMs=10000]</li>
 * </ul>
 * With no stages the result is round 8's (experiment1015g #run). Output columns are round 8's plus "stages" (the rewrites
 * applied to the accepted reading). A sentence over the time cap gets a REJECT row with diagnostic TIMEOUT (inside surefire the
 * runaway thread is abandoned, not stopped; the command-line launcher Experiment1015hMain restarts the JVM instead).
 * Documentation: wksp …/explorations/exp3/prepass/implementation-report.md.
 */
class Experiment1015hTest {

    private static String prop(String k) { String v = System.getProperty(k); return v == null || v.isBlank() ? null : v.trim(); }

    @Test
    void run() throws Exception {
        String sent = prop("exp.sentences"), outp = prop("exp.out");
        Assumptions.assumeTrue(sent != null && outp != null, "needs -Dexp.sentences and -Dexp.out");
        long cap = prop("exp.capMs") == null ? 10_000 : Long.parseLong(prop("exp.capMs"));
        Run9.run(Path.of(sent), Path.of(outp), Run9.stages(prop("exp.stages")), Run9.paths(prop("exp.variations")), !"false".equals(prop("exp.strict")), cap, false, false);
    }
}
