package io.casehub.template.registry.nlp.svo.experiment1015h;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/** THROWAWAY (#1015 round 9): developer view. args: stages file(id TAB model TAB text) [verbose]. Prints every candidate, its evaluation, and the decision. */
public final class Dev {
    public static void main(String[] a) throws Exception {
        Set<String> st = Run9.stages(a[0]);
        boolean verbose = a.length > 2;
        for (String[] r : Run9.tsv(Path.of(a[1]), 3)) {
            R.M m = R.model(r[1].trim());
            String text = r[2].trim();
            System.out.println("==== " + r[0] + "  " + text);
            P9.Gen g = P9.candidates(m, text, st);
            H9.Flags f = new H9.Flags(st.contains("FP"), st.contains("CTX"), st.contains("L1FIX"));
            for (P9.Cand c : g.cands()) {
                H9.Ev e = H9.base(m, c.text(), f);
                if (verbose || e.accepted() || e.ambiguous())
                    System.out.println("   " + e.status() + " " + (e.fp() == null ? "" : e.fp()) + " " + c.tags() + "\n        `" + c.text() + "`" + (e.accepted() ? "\n        " + e.norm() : "\n        " + e.diag()));
            }
            H9.Res x = H9.run(m, text, List.of(), st);
            System.out.println("  => " + x.outcome() + " " + x.fp() + " [" + x.stages() + "] " + x.diag() + "  (" + g.cands().size() + " cands" + (g.capped() ? ", CAPPED " + g.note() : "") + ")\n     " + x.norm());
        }
    }
}
