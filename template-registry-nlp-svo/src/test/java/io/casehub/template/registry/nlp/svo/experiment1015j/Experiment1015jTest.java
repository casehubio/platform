package io.casehub.template.registry.nlp.svo.experiment1015j;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THROWAWAY experiment (#1015 round 10): type-driven assembly (stage ASM) beside round 9's stages.
 * <ul>
 * <li>#run -Dexp.sentences=&lt;tsv&gt; -Dexp.out=&lt;tsv&gt; -Dexp.stages=ASM | ALL,ASM | &lt;round 9 list&gt;
 * [-Dexp.aliases=&lt;file&gt;[,...]] [-Dexp.variations=&lt;file&gt;[,...]] [-Dexp.capMs=10000]</li>
 * <li>#aliasFixture: the three-line alias fixture (same lines as exp3/assembler/runs/fixture-aliases.tsv) is loaded and each
 * alias kind it holds is used: notvalue, relation (in verb position) and over.</li>
 * </ul>
 * Documentation: wksp …/explorations/exp3/assembler/implementation-report.md.
 */
class Experiment1015jTest {

    private static String prop(String k) { String v = System.getProperty(k); return v == null || v.isBlank() ? null : v.trim(); }

    @Test
    void run() throws Exception {
        String sent = prop("exp.sentences"), outp = prop("exp.out");
        Assumptions.assumeTrue(sent != null && outp != null, "needs -Dexp.sentences and -Dexp.out");
        long cap = prop("exp.capMs") == null ? 10_000 : Long.parseLong(prop("exp.capMs"));
        Run11.run(Path.of(sent), Path.of(outp), Run11.stages(prop("exp.stages") == null ? "ASM" : prop("exp.stages")), Run11.paths(prop("exp.variations")), Run11.paths(prop("exp.aliases")),
                  !"false".equals(prop("exp.strict")), cap, false, false);
    }

    @Test
    void aliasFixture() throws Exception {
        Path f = Files.createTempFile("aliases", ".tsv");
        Files.write(f, List.of("billing\tunpaid\tnotvalue\tInvoice.status=paid", "people\tworks for\trelation\tPerson.employer", "people\ttaller than\tover\tPerson.height"));
        Aliases al = Aliases.load(List.of(f));
        assertEquals(3, al.all.size());
        B.M billing = B.model("billing"), people = B.model("people");
        assertTrue(Lx.of(billing, al).aliasProblems.isEmpty(), Lx.of(billing, al).aliasProblems.toString());
        assertTrue(Lx.of(people, al).aliasProblems.isEmpty(), Lx.of(people, al).aliasProblems.toString());
        same(billing, al, "An invoice is unpaid.", "An invoice is not paid.");
        same(people, al, "Mark works for Acme.", "Mark's employer is Acme.");
        same(people, al, "Mark is taller than John.", "Mark's height is over John's height.");
        Asm.Result e = Asm.run(billing, "An invoice is unpaid.", Aliases.empty(), false);
        assertEquals("REJECT", e.outcome());
        assertEquals("unpaid", e.unknown());
        Files.deleteIfExists(f);
    }

    private static void same(B.M m, Aliases al, String withAlias, String canonical) {
        Asm.Result a = Asm.run(m, withAlias, al, false), b = Asm.run(m, canonical, Aliases.empty(), false);
        assertEquals("ACCEPT", a.outcome(), withAlias + ": " + a.diag());
        assertEquals("ACCEPT", b.outcome(), canonical + ": " + b.diag());
        assertEquals(b.fp(), a.fp(), withAlias);
    }
}
