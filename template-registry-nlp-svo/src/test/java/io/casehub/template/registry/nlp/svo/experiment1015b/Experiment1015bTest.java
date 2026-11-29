package io.casehub.template.registry.nlp.svo.experiment1015b;

import io.casehub.template.registry.nlp.svo.StructuralMatcher;
import io.casehub.template.registry.nlp.svo.experiment1015b.C.Case;
import io.casehub.template.registry.nlp.svo.experiment1015b.C.Item;
import io.casehub.template.registry.nlp.svo.experiment1015b.D.Outcome;
import io.casehub.template.registry.nlp.svo.experiment1015b.D.Split;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** THROWAWAY experiment (#1015 round 2). Reports; never fails on mismatches. */
class Experiment1015bTest {

    private static final Path EXP3 = Path.of("/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3");
    private static final String[] COLS = {"CORRECT", "WRONG_REJECT", "AMBIGUOUS", "MISBIND", "WRONG_ACCEPT", "KNOWN_GAP", "NO_GOLD"};

    private final StringBuilder out = new StringBuilder();

    private void p(String s) { out.append(s).append('\n'); }

    interface Section { void run() throws Exception; }

    private void section(String title, Section s) {
        p("\n\n################ " + title + " ################");
        try {
            s.run();
        } catch (Throwable t) {
            StringWriter sw = new StringWriter();
            t.printStackTrace(new PrintWriter(sw));
            p("SECTION FAILED: " + sw);
        }
    }

    private static D ext(M model) {
        D d = new D(model, true);
        d.r.labels = true;
        d.r.quoted = true;
        d.entityEq = true;
        d.preQuote = true;
        return d;
    }

    /** runs cases, returns verdict per case id; appends non-correct lines to bad. */
    private Map<String, String> run(String label, D d, Split split, List<Case> cases, List<String> bad, boolean table) {
        Map<String, Map<String, Integer>> bySrc = new LinkedHashMap<>();
        Map<String, String> verdicts = new LinkedHashMap<>();
        long cand = 0, work = 0, parses = 0;
        int maxCand = 0, maxWork = 0;
        for (Case c : cases) D.tok(c.clause());   // warm token cache so timing excludes OpenNLP
        long t0 = System.nanoTime();
        for (Case c : cases) {
            Outcome o = d.run(c.clause(), split);
            String v = C.verdict(c.gold(), o);
            verdicts.put(c.id(), v + " | " + o.shortForm());
            bySrc.computeIfAbsent(c.src(), k -> new LinkedHashMap<>()).merge(v, 1, Integer::sum);
            bySrc.computeIfAbsent("TOTAL", k -> new LinkedHashMap<>()).merge(v, 1, Integer::sum);
            cand += o.candidates(); work += o.work(); parses += d.r.parsesExamined;
            maxCand = Math.max(maxCand, o.candidates()); maxWork = Math.max(maxWork, o.work());
            if (!v.equals("CORRECT") && bad != null)
                bad.add(String.format("%-12s %-8s \"%s\" gold=%s got=%s tag=%s %s", v, c.id(), c.clause(), c.gold(), o.shortForm(), c.tag(),
                        o.accepted() ? o.notes() : o.notes().stream().limit(3).toList()));
        }
        long ms = (System.nanoTime() - t0) / 1_000_000;
        if (table) {
            p("   [wall " + ms + " ms for the loop below, tokeniser cached for raw clauses]");
            p("-- " + label + " (" + cases.size() + " clauses, split=" + split + ", shapes=" + d.shapes.size() + ", patterns=" + d.compiled.size() + ")");
            p(String.format("   %-7s %5s %8s %13s %10s %8s %13s %10s %8s", "src", "n", COLS[0], COLS[1], COLS[2], COLS[3], COLS[4], COLS[5], COLS[6]));
            Map<String, Map<String, Integer>> ordered = new LinkedHashMap<>(bySrc);
            Map<String, Integer> tot = ordered.remove("TOTAL");
            ordered.put("TOTAL", tot);
            for (var e : ordered.entrySet()) {
                Object[] row = new Object[9];
                row[0] = e.getKey();
                int n = 0;
                for (int i = 0; i < COLS.length; i++) { int x = e.getValue().getOrDefault(COLS[i], 0); row[i + 2] = x; n += x; }
                row[1] = n;
                p(String.format("   %-7s %5d %8d %13d %10d %8d %13d %10d %8d", row));
            }
            p(String.format("   cost: structural candidates handed to binders avg %.1f max %d; work units (ALL=align calls, GREEDY=matcher calls, LEXFIRST=matcher calls+tokens scanned) avg %.1f max %d; phrase parses avg %.1f",
                    cand / (double) cases.size(), maxCand, work / (double) cases.size(), maxWork, parses / (double) cases.size()));
        }
        return verdicts;
    }

    private void diff(String label, List<Case> cases, Map<String, String> a, Map<String, String> b) {
        int n = 0;
        for (Case c : cases) {
            if (!a.get(c.id()).equals(b.get(c.id()))) {
                n++;
                p("   CHANGED " + c.id() + " \"" + c.clause() + "\" gold=" + c.gold() + "\n        before: " + a.get(c.id()) + "\n        after : " + b.get(c.id()));
            }
        }
        p("   " + label + ": " + n + " of " + cases.size() + " clauses changed");
    }

    private String toks(String text) {
        return D.TOK.tokenize(text).stream().map(t -> t.surface() + "/" + t.lemma() + "/" + t.pos()).collect(Collectors.joining("  "));
    }

    private List<Case> independent() throws Exception {
        List<Item> items = new ArrayList<>(C.extract(EXP3.resolve("authored-round1.md")));
        if (Files.exists(EXP3.resolve("authored-round2.md"))) items.addAll(C.extract(EXP3.resolve("authored-round2.md")));
        return C.independent(items);
    }

    @Test
    void runAll() throws Exception {
        section("0. TOKENISER PROBES", this::tokeniser);
        section("1. INDEPENDENT CORPUS", this::task1);
        section("2. SLOT SPLITTING ALTERNATIVES", this::task2);
        section("3. PHRASE RESOLVER AS ONE MECHANISM", this::task3);
        section("4a. TENSE / LEMMA", this::tense);
        section("4b. STRICT COMPLETENESS FROM TRACE", this::completeness);
        section("4c. OPTIONAL LITERAL AFTER VARIABLE", this::optional);
        section("4d. MONEY / NUMBER", this::money);
        System.out.println(out);
        Path report = Path.of("target", "experiment1015b-report.txt");
        Files.createDirectories(report.getParent());
        Files.writeString(report, out.toString());
    }

    // ------------------------------------------------------------------ 0

    private void tokeniser() {
        for (String s : List.of("the invoice total is over $10,000", "the invoice total is over $10,000.50", "the invoice total is over $0.99",
                "the invoice's total is over 3.5", "the customers' invoices", "the discount is over 15%", "the discount is over 15 %",
                "the due date is 1 March 2026", "the due date is 2026-03-01", "the due date is 01/03/2026", "the due date is March 1st, 2026",
                "a customer name is \"Acme Holdings\"", "a customer name is “Acme Holdings”", "a customer name is 'Acme Holdings'",
                "a customer name is \"Over and Under Ltd.\"", "the customer is high-risk", "the customer is key-account",
                "the customer doesn't have any invoices", "the total is over €500", "the total is over USD 500", "the total is over 10k",
                "the customer has had no payment in 90-day", "payment A's amount is over $9,000", "the score is at least -5",
                "the invoice total is over $1,000,000", "a login fails", "a login failed", "QSTR0X is here LEX3X"))
            p(String.format("%-52s -> %s", s, toks(s)));
        p("\n-- quoted text through the driver (union model, ext shapes, ALL)");
        D plain = ext(M.union(true));
        plain.preQuote = false;
        D pre = ext(M.union(true));
        for (String s : List.of("a customer name is \"Acme Holdings\"", "a customer name is “Acme Holdings”", "a customer name is 'Acme Holdings'",
                "a customer name is \"Over and Under Ltd.\"", "a customer name is \"Smith, Jones & Co\"", "a customer name is \"is over $500\"",
                "a customer name is \"A  B\"", "a customer name is Acme Holdings", "a customer name is \"Acme\" or more")) {
            p(String.format("   %-48s noPreQuote ALL: %-45s GREEDY: %-45s | preQuote ALL: %-45s GREEDY: %s", s,
                    plain.run(s, Split.ALL).shortForm(), plain.run(s, Split.GREEDY).shortForm(),
                    pre.run(s, Split.ALL).shortForm(), pre.run(s, Split.GREEDY).shortForm()));
        }
    }

    // ------------------------------------------------------------------ 1

    private void task1() throws Exception {
        List<Item> all = new ArrayList<>();
        for (String f : List.of("authored-round1.md", "authored-round2.md")) {
            if (!Files.exists(EXP3.resolve(f))) { p(f + ": NOT PRESENT"); continue; }
            List<Item> items = C.extract(EXP3.resolve(f));
            all.addAll(items);
            Map<String, Long> kinds = items.stream().collect(Collectors.groupingBy(Item::kind, TreeMap::new, Collectors.counting()));
            Map<String, Long> uniq = items.stream().collect(Collectors.groupingBy(Item::kind, TreeMap::new,
                    Collectors.collectingAndThen(Collectors.mapping(Item::clause, Collectors.toSet()), s -> (long) s.size())));
            p(f + ": dash lines by kind " + kinds + "  unique " + uniq);
        }
        p("event lines skipped (unique): " + all.stream().filter(i -> i.kind().equals("event")).map(Item::clause).distinct().toList());
        List<Case> cases = C.independent(all);
        p("unique condition+action clauses with gold: " + cases.size());

        p("\n==== 1a. BASELINE: round 1 shapes only, round 1 resolver behaviour (no labels/quoted/entity-eq), ALL splits, union model ====");
        D base = new D(M.union(false), false);
        p("compile errors: " + base.compileErrors);
        Map<String, Map<String, Integer>> classes = new LinkedHashMap<>();
        Map<String, String> baseV = new LinkedHashMap<>();
        for (Case c : cases) {
            Outcome o = base.run(c.clause(), Split.ALL);
            String v = C.verdict(c.gold(), o);
            baseV.put(c.id(), v + " | " + o.shortForm());
            String cls;
            if (o.accepted()) cls = v.equals("CORRECT") ? "accepted-correct" : "ACCEPTED-WRONG(" + v + ")";
            else if (o.status().equals("AMBIGUOUS")) cls = "(d) ambiguous";
            else if (c.tag().startsWith("shape:")) cls = "(a) shape missing but in schema";
            else if (c.tag().startsWith("stray:") || (c.tag().startsWith("stray0+") && c.src().startsWith("I1"))) cls = "(b) author strayed";
            else if (c.tag().startsWith("stray0+")) cls = "(a) shape missing but in schema";
            else if (c.tag().startsWith("resolver:")) cls = "(c) resolver gap";
            else cls = "UNEXPECTED reject";
            classes.computeIfAbsent(c.src(), k -> new TreeMap<>()).merge(cls, 1, Integer::sum);
            classes.computeIfAbsent("TOTAL", k -> new TreeMap<>()).merge(cls, 1, Integer::sum);
            p(String.format("%-10s %-34s %-16s \"%s\" -> %s%s", c.id(), cls, c.tag(), c.clause(), o.shortForm(),
                    o.accepted() ? "" : "\n             diag: " + o.notes().stream().limit(3).toList()));
        }
        p("\nbaseline classification:");
        classes.forEach((k, v) -> p("   " + k + ": " + v));

        p("\n==== 1a'. cross-check: the actual round 1 ClauseDriver (reflection, ALLSPLITS, round 1 model) on the authored-round1 clauses ====");
        try {
            Class<?> cd = Class.forName("io.casehub.template.registry.nlp.svo.experiment1015.ClauseDriver");
            Constructor<?> k = cd.getDeclaredConstructor();
            k.setAccessible(true);
            Object drv = k.newInstance();
            Class<?> modeC = Class.forName("io.casehub.template.registry.nlp.svo.experiment1015.ClauseDriver$Mode");
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object allSplits = Enum.valueOf((Class) modeC, "ALLSPLITS");
            Method runM = cd.getDeclaredMethod("run", String.class, modeC);
            runM.setAccessible(true);
            int same = 0, n = 0, acc = 0;
            for (Case c : cases) {
                if (!c.src().startsWith("I1")) continue;
                Object o = runM.invoke(drv, c.clause(), allSplits);
                Method sf = o.getClass().getDeclaredMethod("shortForm");
                sf.setAccessible(true);
                String r1 = (String) sf.invoke(o);
                String mine = base.run(c.clause(), Split.ALL).shortForm();
                n++;
                if (!r1.equals("REJECT") && !r1.equals("AMBIGUOUS")) acc++;
                if (r1.equals(mine)) same++;
                else p("   DIFF \"" + c.clause() + "\" round1=" + r1 + " port=" + mine);
            }
            p("   round 1 driver accepted " + acc + " of " + n + "; port agrees on " + same + " of " + n);
        } catch (Throwable t) {
            p("   reflection failed: " + t);
        }

        p("\n==== 1b. AFTER: schema shapes added (30 shapes), labels + quoted text + entity equality in the resolver ====");
        D after = ext(M.union(true));
        p("compile errors: " + after.compileErrors);
        try {
            StructuralMatcher.compile("${s} has at least ${n} ${thing}", D.TOK);
        } catch (RuntimeException e) {
            p("NOTE schema form 'has at least <N> overdue invoices' as two slots: " + e.getMessage());
        }
        List<String> bad = new ArrayList<>();
        run("baseline again as table", base, Split.ALL, cases, null, true);
        Map<String, String> afterV = run("after", after, Split.ALL, cases, bad, true);
        p("non-correct after:");
        bad.forEach(s -> p("   " + s));
        p("all outcomes after:");
        for (Case c : cases) p(String.format("   %-10s \"%s\" -> %s", c.id(), c.clause(), afterV.get(c.id())));

        p("\n==== 1c. SHAPE GROWTH: does uniqueness-after-type-checking hold from 13 to 30 shapes? ====");
        List<Case> r1 = C.round1();
        D base13 = new D(M.union(false), false);
        D ext30plain = new D(M.union(false), true);          // only shapes added, resolver flags off
        Map<String, String> a = run("round 1 corpus, 13 shapes", base13, Split.ALL, r1, new ArrayList<>(), true);
        List<String> bad30 = new ArrayList<>();
        Map<String, String> b = run("round 1 corpus, 30 shapes (resolver unchanged)", ext30plain, Split.ALL, r1, bad30, true);
        diff("13 -> 30 shapes on round 1 corpus", r1, a, b);
        List<String> bad30f = new ArrayList<>();
        Map<String, String> b2 = run("round 1 corpus, 30 shapes + resolver flags", ext(M.union(true)), Split.ALL, r1, bad30f, true);
        diff("30 shapes plain -> 30 shapes + resolver flags", r1, b, b2);
        bad30f.forEach(s -> p("   " + s));
        List<Case> both = new ArrayList<>(r1);
        both.addAll(cases);
        int[] hist13 = new int[8], hist30 = new int[8];
        for (Case c : both) {
            hist13[Math.min(7, base13.structuralShapes(c.clause(), Split.ALL).size())]++;
            hist30[Math.min(7, after.structuralShapes(c.clause(), Split.ALL).size())]++;
        }
        p("   number of shapes matching structurally per clause (ALL splits), histogram index = #shapes (7 = 7+), over " + both.size() + " clauses");
        p("   13 shapes: " + java.util.Arrays.toString(hist13));
        p("   30 shapes: " + java.util.Arrays.toString(hist30));
        p("   ambiguity probes with 30 shapes:");
        for (String s : List.of("the invoice status is not paid", "the invoice is not paid", "the customer credit score is not 700",
                "a customer has at least one overdue invoice", "a customer has at least 1 overdue invoice", "the customer is active",
                "the invoice due date is more than 120 days ago", "the invoice due date is more than the customer last payment date",
                "the customer has had a payment in 180 days", "the customer has a payment", "there is an overdue invoice",
                "the invoice customer is the customer", "the customer is the customer", "set the invoice bill to to the customer",
                "the customer name is not \"Acme\"", "the customer is not dormant", "the customer is not active"))
            p(String.format("      %-66s -> %s", s, describe(after.run(s, Split.ALL))));
        p("   term/state collision probe: defined term 'active' added to the lexicon");
        M clash = M.union(true);
        clash.terms.add("active");
        D dc = ext(clash);
        for (String s : List.of("the customer is active", "a customer is active", "the customer status is active"))
            p(String.format("      %-66s -> %s", s, describe(dc.run(s, Split.ALL))));
    }

    private static String describe(Outcome o) {
        return o.status() + " " + (o.accepted() ? o.binding() : o.status().equals("AMBIGUOUS") ? o.notes().toString() : o.notes().stream().limit(2).toList().toString());
    }

    // ------------------------------------------------------------------ 2

    private void task2() throws Exception {
        List<Case> union = new ArrayList<>(C.round1());
        union.addAll(independent());
        union.addAll(C.harsh());
        M harsh = M.harsh(true);
        p("harsh model lexicon:");
        harsh.dump.forEach(s -> p("   " + s));
        M naive = M.harsh(false);
        p("naive (round 1) derivation differences:");
        for (int i = 0; i < harsh.dump.size(); i++)
            if (!harsh.dump.get(i).equals(naive.dump.get(i))) p("   smart: " + harsh.dump.get(i) + "   | naive: " + naive.dump.get(i));

        Map<Split, Map<String, String>> res = new LinkedHashMap<>();
        for (Split split : Split.values()) {
            List<String> bad = new ArrayList<>();
            res.put(split, run("union corpus on HARSH model, " + split, ext(harsh), split, union, bad, true));
            p("   non-correct (" + split + "), KNOWN_GAP omitted:");
            bad.stream().filter(s -> !s.startsWith("KNOWN_GAP")).forEach(s -> p("      " + s));
        }
        p("\n-- same, by corpus, on the plain UNION model (no awkward names; harsh corpus omitted)");
        List<Case> noHarsh = union.stream().filter(c -> !c.src().equals("H")).toList();
        for (Split split : Split.values()) {
            List<String> bad = new ArrayList<>();
            run("R1 + independent on UNION model, " + split, ext(M.union(true)), split, noHarsh, bad, true);
            p("   non-correct (" + split + "), KNOWN_GAP omitted:");
            bad.stream().filter(s -> !s.startsWith("KNOWN_GAP")).forEach(s -> p("      " + s));
        }

        p("\n-- naive lexicon derivation (round 1 rules) on HARSH model, ALL splits");
        List<String> badN = new ArrayList<>();
        Map<String, String> nv = run("union corpus, naive lexicon", ext(naive), Split.ALL, union, badN, true);
        diff("smart -> naive lexicon", union, res.get(Split.ALL), nv);

        p("\n-- alternative B lint: model names containing a word where greedy capture would stop");
        for (M m : List.of(M.union(true), harsh)) {
            D d = ext(m);
            Set<String> term = d.terminators();
            Set<String> lits = d.allLiterals();
            Map<String, String> strict = d.lint(term);
            Map<String, String> coarse = d.lint(lits);
            p("   model with " + m.names().size() + " names; terminators(" + term.size() + ")=" + term);
            p("   all literals(" + lits.size() + ")=" + lits);
            p("   forbidden by terminator lint: " + strict.size() + " -> " + strict);
            p("   forbidden by any-literal lint: " + coarse.size() + " -> " + coarse);
        }
        D r1shapes = new D(M.union(true), false);
        p("   with only the 13 round 1 shapes: terminators=" + r1shapes.terminators() + " forbidden=" + r1shapes.lint(r1shapes.terminators()));
    }

    // ------------------------------------------------------------------ 3

    private void task3() throws Exception {
        List<Case> r1 = C.round1();
        List<String> bad = new ArrayList<>();
        run("round 1 corpus through the restated resolver, round 1 shapes, UNION model", new D(M.union(false), false), Split.ALL, r1, bad, true);
        bad.forEach(s -> p("   " + s));
        List<String> bad2 = new ArrayList<>();
        run("independent corpus through the restated resolver, 30 shapes", ext(M.union(true)), Split.ALL, independent(), bad2, true);
        p("   resolver-attributable non-correct on independent corpus:");
        bad2.forEach(s -> p("   " + s));
        p("-- resolver probes (union model, ext): slot-level behaviour");
        D d = ext(M.union(true));
        for (String s : List.of("the status is overdue", "the customer is suspended", "the name is \"Acme\"", "the amount is over $5",
                "the customer of the invoice is suspended", "the invoice customer status is suspended", "the customer invoices total is over $5",
                "payment A's amount is over $9,000", "payment a's amount is over $9,000", "A payment amount is over $9,000",
                "the customer has a payment a", "the customer has an overdue invoice A", "the customer has at least 2 pending invoices B",
                "the customer has an invoice of the customer", "the invoice of the customer is overdue", "the customer's invoices are overdue",
                "the invoices of the customer are overdue", "the number of invoices of the customer is over 3", "the customer has two invoices",
                "the invoice total is over 2 times the payment amount"))
            p(String.format("   %-62s -> %s", s, describe(d.run(s, Split.ALL))));
        D off = new D(M.union(false), false);
        p("-- label handling OFF (round 1 behaviour): silent label loss");
        for (String s : List.of("payment A's amount is over $9,000", "payment B's amount is over $9,000", "customer A is suspended",
                "escalate customer A to legal", "invoice A's total equals invoice B's total"))
            p(String.format("   %-62s -> %s", s, describe(off.run(s, Split.ALL))));
    }

    // ------------------------------------------------------------------ 4a

    private void tense() throws Exception {
        D lemma = ext(M.union(true));
        D surf = ext(M.union(true));
        surf.surfaceOnly = true;
        p(String.format("%-62s %-58s %s", "clause", "lemma-or-surface (current matcher rule)", "surface only"));
        for (String s : List.of("the invoice is overdue", "the invoice was overdue", "the invoice were overdue", "the invoice are overdue",
                "the invoice be overdue", "the invoice been overdue", "the invoice being overdue", "the invoice 's overdue",
                "the invoice has been overdue", "the invoice will be overdue", "the invoice had been overdue",
                "the customer has no invoices", "the customer had no invoices", "the customer have no invoices", "the customer having no invoices",
                "the customer has had no payment in 90 days", "the customer had had no payment in 90 days", "the customer has has no payment in 90 days",
                "the customer have have no payment in 90 days", "the customer has had no payment in the last 90 day",
                "the invoice total exceeds $10,000", "the invoice total exceeded $10,000", "the invoice total exceeding $10,000", "the invoice total exceed $10,000",
                "the payment amount equals the invoice total", "the payment amount equaled the invoice total", "the payment amount equal the invoice total",
                "the invoice becomes paid", "the invoice became paid", "the invoice become paid", "the invoice is becoming paid",
                "the invoice is marked as overdue", "the invoice is mark as overdue", "the invoice is marking overdue",
                "the invoice total is greater than $500", "the invoice total is great than $500", "the invoice total is greatest than $500",
                "the invoice is no longer pending", "the invoice is no long pending", "the invoice total is more than $500", "the invoice total is most than $500",
                "the invoice total is at least $500", "the invoice total is at less $500", "the invoice total is at most $500", "the invoice total is at more $500",
                "the customer does not have any invoices", "the customer did not have any invoices", "the customer do not have any invoices",
                "escalate the invoice to legal", "escalated the invoice to legal", "escalating the invoice to legal",
                "suspend the customer", "suspended the customer", "there is a customer", "there was a customer", "there are a customer",
                "the invoice due date is more than 120 days ago", "the invoice due date was more than 120 days ago"))
            p(String.format("%-62s %-58s %s", s, lemma.run(s, Split.ALL).shortForm(), surf.run(s, Split.ALL).shortForm()));

        List<Case> both = new ArrayList<>(C.round1());
        both.addAll(independent());
        Map<String, String> a = run("R1 + independent, lemma-or-surface", lemma, Split.ALL, both, null, true);
        Map<String, String> b = run("R1 + independent, surface only", surf, Split.ALL, both, null, true);
        diff("lemma -> surface-only", both, a, b);
    }

    // ------------------------------------------------------------------ 4b

    private void completeness() throws Exception {
        D d = ext(M.harsh(true));
        d.preQuote = false;
        List<Case> union = new ArrayList<>(C.round1());
        union.addAll(independent());
        union.addAll(C.harsh());
        int pairs = 0, greedyHits = 0, notInAll = 0, allHits = 0, allOnly = 0;
        for (Case c : union) {
            for (StructuralMatcher m : d.compiled.values()) {
                pairs++;
                List<Map<String, String>> g = d.structural(m, c.clause(), Split.GREEDY);
                List<Map<String, String>> a = d.structural(m, c.clause(), Split.ALL);
                if (!a.isEmpty()) allHits++;
                if (!g.isEmpty()) {
                    greedyHits++;
                    if (!a.contains(g.get(0))) { notInAll++; p("   TRACE-DERIVED ACCEPT NOT A VALID ALIGNMENT: " + c.clause() + " " + g); }
                } else if (!a.isEmpty()) allOnly++;
            }
        }
        p("clause x pattern pairs: " + pairs + "; trace-derived strict accepts: " + greedyHits + "; of those NOT a valid full alignment: " + notInAll
                + "; pairs with at least one full alignment: " + allHits + "; pairs where only exhaustive alignment finds one: " + allOnly);
        p("raw matcher.match() vs trace-derived strictness:");
        for (String[] pr : new String[][] {
                {"${s} is ${v} or more", "the score is 5 or more and then some"},
                {"${s} is over ${v}", "the invoice total is over"},
                {"${s} has had no ${t} in the last ${n} days", "the customer has had no payment in the last 90"},
                {"${s} is over ${v}", "the invoice total is over $500"},
                {"escalate ${x} to the ${team} team", "escalate the invoice to the collections team immediately"},
                {"${s} is [exactly] ${v}", "the score is 5"},
                {"${s} is [exactly] ${v}", "the score is exactly 5"},
                {"${s} is marked [as] ${state}", "the invoice is marked"}}) {
            StructuralMatcher m = StructuralMatcher.compile(pr[0], D.TOK);
            var raw = m.match(D.tok(pr[1]), Map.of());
            var tr = m.matchWithTrace(D.tok(pr[1]), Map.of());
            p(String.format("   %-44s | %-58s raw=%-44s trace.result=%-7s strict=%s  trace=%s", pr[0], pr[1],
                    raw.map(x -> x.score() + " " + x.fields()).orElse("none"), tr.result().isPresent(),
                    d.structural(m, pr[1], Split.GREEDY),
                    tr.elements().stream().map(t -> t.kind().name().charAt(0) + ":" + t.expected() + "=" + t.actual() + (t.matched() ? "+" : "-")).toList()));
        }
    }

    // ------------------------------------------------------------------ 4c

    private void optional() {
        D d = ext(M.union(true));
        for (String pat : List.of("${s} [definitely] is over ${v}", "${s} is [exactly] ${v}", "${s} is over ${v} [exactly]", "${s} [also] has ${thing}",
                "[if] ${s} is over ${v}", "${s} is marked [as] ${state}")) {
            StructuralMatcher m;
            try {
                m = StructuralMatcher.compile(pat, D.TOK);
            } catch (RuntimeException e) {
                p(pat + " -> compile error " + e.getMessage());
                continue;
            }
            for (String s : List.of("the invoice total is over $500", "the invoice total definitely is over $500", "the invoice total is exactly $500",
                    "the invoice total is over $500 exactly", "the customer also has an invoice", "the customer has an invoice",
                    "if the invoice total is over $500", "the invoice is marked as overdue", "the invoice is marked overdue")) {
                List<Map<String, String>> g = d.structural(m, s, Split.GREEDY);
                List<Map<String, String>> a = d.structural(m, s, Split.ALL);
                if (g.isEmpty() && a.isEmpty()) continue;
                p(String.format("   %-34s | %-46s GREEDY=%-40s ALL=%s", pat, s, g, a));
            }
        }
        int varThenOptional = 0;
        List<String> offenders = new ArrayList<>();
        for (var e : d.compiled.entrySet()) {
            var els = e.getValue().elements();
            for (int i = 0; i + 1 < els.size(); i++)
                if (els.get(i).variableName() != null && els.get(i + 1).optional()) { varThenOptional++; offenders.add(e.getKey()); }
        }
        p("   registered patterns with an optional element directly after a variable: " + varThenOptional + " " + offenders + " of " + d.compiled.size());
    }

    // ------------------------------------------------------------------ 4d

    private void money() throws Exception {
        List<Case> union = new ArrayList<>(C.round1());
        union.addAll(independent());
        union.addAll(C.harsh());
        D strict = ext(M.harsh(true));
        D coerce = ext(M.harsh(true));
        coerce.r.coerce = true;
        Map<String, String> a = run("union corpus, strict money/number", strict, Split.ALL, union, null, true);
        Map<String, String> b = run("union corpus, number coerced to money when money expected", coerce, Split.ALL, union, null, true);
        diff("strict -> coercion", union, a, b);
        p("probes:");
        for (String s : List.of("the invoice total is over 10000", "the invoice total is over 10,000", "the invoice total is over $10,000",
                "the customer credit score is over $500", "the invoice total is between 500 and $1,000", "the invoice total is between 500 and 1000",
                "the invoice total is 500", "the invoice total is 500 or more", "the invoice total is over 0.5", "the invoice total is over 90 days",
                "the invoice total is over the customer credit score", "the customer credit score is over the invoice total",
                "set the invoice total to 500", "the invoice total is at least 3 overdue"))
            p(String.format("   %-58s strict=%-46s coerce=%s", s, strict.run(s, Split.ALL).shortForm(), coerce.run(s, Split.ALL).shortForm()));
    }
}
