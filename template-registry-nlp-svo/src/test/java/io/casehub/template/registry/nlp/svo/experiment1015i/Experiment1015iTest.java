package io.casehub.template.registry.nlp.svo.experiment1015i;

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
 * <li>#aliasFixture: loads the three-line alias fixture and checks that each kind is read and used.</li>
 * </ul>
 * Documentation: wksp …/explorations/exp3/assembler/implementation-report.md.
 */
class Experiment1015iTest {

    private static String prop(String k) { String v = System.getProperty(k); return v == null || v.isBlank() ? null : v.trim(); }

    @Test
    void run() throws Exception {
        String sent = prop("exp.sentences"), outp = prop("exp.out");
        Assumptions.assumeTrue(sent != null && outp != null, "needs -Dexp.sentences and -Dexp.out");
        long cap = prop("exp.capMs") == null ? 10_000 : Long.parseLong(prop("exp.capMs"));
        Run10.run(Path.of(sent), Path.of(outp), Run10.stages(prop("exp.stages") == null ? "ASM" : prop("exp.stages")), Run10.paths(prop("exp.variations")), Run10.paths(prop("exp.aliases")),
                !"false".equals(prop("exp.strict")), cap, false, false);
    }

    /** the fixture (three lines, outside the alias folder): a type alias, a value alias and a notvalue alias. */
    @Test
    void aliasFixture() throws Exception {
        Path f = Files.createTempFile("aliases", ".tsv");
        Files.write(f, List.of("travel\tclient\ttype\tCustomer", "billing\tlate\tvalue\tInvoice.status=overdue", "billing\tunpaid\tnotvalue\tInvoice.status=paid"));
        Aliases al = Aliases.load(List.of(f));
        assertEquals(3, al.all.size());
        B.M billing = B.model("billing"), travel = B.model("travel");
        assertTrue(Lx.of(travel, al).aliasProblems.isEmpty(), Lx.of(travel, al).aliasProblems.toString());
        Asm.Result a = Asm.run(travel, "A client is gold.", al, false);
        Asm.Result b = Asm.run(travel, "A customer is gold.", Aliases.empty(), false);
        assertEquals("ACCEPT", a.outcome(), a.diag());
        assertEquals(b.fp(), a.fp());
        Asm.Result c = Asm.run(billing, "An invoice is late.", al, false);
        assertEquals("ACCEPT", c.outcome(), c.diag());
        assertEquals(Asm.run(billing, "An invoice is overdue.", Aliases.empty(), false).fp(), c.fp());
        Asm.Result d = Asm.run(billing, "An invoice is unpaid.", al, false);
        assertEquals("ACCEPT", d.outcome(), d.diag());
        assertEquals(Asm.run(billing, "An invoice is not paid.", Aliases.empty(), false).fp(), d.fp());
        Asm.Result e = Asm.run(billing, "An invoice is late.", Aliases.empty(), false);
        assertEquals("REJECT", e.outcome());
        assertEquals("late", e.unknown());
        Files.deleteIfExists(f);
    }
}
