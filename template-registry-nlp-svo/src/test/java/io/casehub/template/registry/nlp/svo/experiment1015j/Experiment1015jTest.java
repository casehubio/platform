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

    /** round 11: CONS (presence, polarity, surplus) and FIX (direction of a relation verb, question word, perfect tense). */
    @Test
    void safety() throws Exception {
        B.M billing = B.model("billing"), people = B.model("people");
        Lx lb = Lx.of(billing, Aliases.empty(), true);
        String overdue = "all of{new[$invoice#1] eq($invoice#1.status, 'overdue')}";
        assertTrue(Cons.check(billing, lb, "An invoice is overdue.", overdue).ok());
        assertTrue(!Cons.check(billing, lb, "An invoice is paid.", overdue).ok(), "a value of the text missing, another in the tree");
        assertTrue(!Cons.check(billing, lb, "An invoice is not overdue.", overdue).ok(), "a negation of the text missing in the tree");
        assertTrue(!Cons.check(billing, lb, "An invoice is overdue.", "all of{new[$invoice#1] ne($invoice#1.status, 'overdue')}").ok(), "a negation the text lacks");
        assertTrue(Cons.check(billing, lb, "A customer has more than 5 orders.", "all of{new[$customer#1] ge(count(orders(customer=$customer#1)), 6)}").ok(), "counts are integers");
        assertTrue(!Cons.check(billing, lb, "A customer has overdue invoices.", "all of{new[$customer#1] gt($customer#1.credit_score, 500)}").ok());
        assertEquals(null, Guard.text(billing, lb, "An invoice is overdue."));
        assertTrue(Guard.text(billing, lb, "Which invoice is overdue") != null);
        assertTrue(Guard.text(billing, lb, "A customer has paid an invoice.") != null);
        assertTrue(Guard.text(billing, lb, "Customer suspended.") != null);
        assertTrue(Guard.tree(billing, lb, "An invoice's total is over its total.", "all of{new[$invoice#1] gt($invoice#1.total, $invoice#1.total)}") != null);
        Path f = Files.createTempFile("aliases", ".tsv");
        Files.write(f, List.of("people\temploys\trelation\tCompany.employees"));
        Aliases al = Aliases.load(List.of(f));
        assertEquals("ACCEPT", Asm.run(people, "A company employs a person.", al, false, true, null).outcome());
        assertEquals("REJECT", Asm.run(people, "A person employs a company.", al, false, true, null).outcome());
        assertEquals("ACCEPT", Asm.run(people, "A person employs a company.", al, false, false, null).outcome(), "round 10 behaviour with FIX off");
        Files.deleteIfExists(f);
    }

    private static void same(B.M m, Aliases al, String withAlias, String canonical) {
        Asm.Result a = Asm.run(m, withAlias, al, false), b = Asm.run(m, canonical, Aliases.empty(), false);
        assertEquals("ACCEPT", a.outcome(), withAlias + ": " + a.diag());
        assertEquals("ACCEPT", b.outcome(), canonical + ": " + b.diag());
        assertEquals(b.fp(), a.fp(), withAlias);
    }
}
