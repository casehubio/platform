package io.casehub.template.registry.nlp.svo.experiment1015f;

import io.casehub.template.registry.nlp.svo.experiment1015f.E.Mv;
import io.casehub.template.registry.nlp.svo.experiment1015f.F.Item;
import io.casehub.template.registry.nlp.svo.experiment1015f.F.Policy;
import io.casehub.template.registry.nlp.svo.experiment1015f.F.Res;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 6): compound items (several statements, sentences, names, pronouns in one outline item)
 * expanded to flat lines over the unchanged round 5 layer. Probes: exp3/probes-compound.md. Report: target/experiment1015f/report.md.
 */
class Experiment1015fTest {

    private static final String EXP3 = "/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3";
    private static final String PROBES = EXP3 + "/probes-compound.md";
    private static final Path OUT = Path.of("target", "experiment1015f");
    private static final Policy[] POLICIES = Policy.values();
    private static final String[][] REGRESSION = {
            {EXP3 + "/probes-morphology.md", "billing"}, {EXP3 + "/loop/authored-r1.md", "billing"}, {EXP3 + "/loop/authored-r3.md", "billing"},
            {EXP3 + "/positive-probes-v2.md", "billing"}, {EXP3 + "/negative-probes-v2.md", "billing"}, {EXP3 + "/corpus-smoke-v2.md", "travel"}};

    record Probe(String id, String cat, String expect, String note, String model, List<String> pre, String item, List<String> post, String then, String anyOf, List<String> equiv, String thenEq) {}

    record Run(Res res, Item item, String observed, long ms) {}

    private static final Map<String, String> MODEL_TEXT = new LinkedHashMap<>();

    private static void extractModels(String file) throws Exception {
        Files.createDirectories(OUT);
        List<String> ls = Files.readAllLines(Path.of(file));
        for (int i = 0; i < ls.size(); i++) {
            if (!ls.get(i).startsWith("MODEL-DEF:")) continue;
            String name = ls.get(i).substring(10).trim();
            int j = i + 1;
            while (!ls.get(j).startsWith("```")) j++;
            StringBuilder sb = new StringBuilder();
            for (j++; !ls.get(j).startsWith("```"); j++) sb.append(ls.get(j)).append('\n');
            Files.writeString(OUT.resolve("model-" + name + ".md"), sb.toString());
            MODEL_TEXT.put(name, sb.toString());
        }
    }

    private static Path modelPath(String name) {
        Path p = OUT.resolve("model-" + name + ".md");
        return Files.exists(p) ? p : Path.of(EXP3, "model-" + name + ".md");
    }

    private static Mv variant(String base, String name, String... edits) throws Exception {
        String t = MODEL_TEXT.get(base);
        for (int k = 0; k + 1 < edits.length; k += 2) {
            if (!t.contains(edits[k])) throw new IllegalStateException("model edit does not apply: " + edits[k]);
            t = t.replace(edits[k], edits[k + 1]);
        }
        Path p = OUT.resolve("model-" + name + ".md");
        Files.writeString(p, t);
        return E.load(p);
    }

    private static List<Probe> probes() throws Exception {
        List<Probe> out = new ArrayList<>();
        String id = null, cat = "", expect = "", note = "", model = "people", item = null, then = null, anyOf = null, thenEq = null;
        List<String> pre = new ArrayList<>(), post = new ArrayList<>(), equiv = new ArrayList<>();
        boolean inEq = false;
        List<String> ls = new ArrayList<>(Files.readAllLines(Path.of(PROBES)));
        ls.add("## END");
        for (String l : ls) {
            if (l.startsWith("## ")) {
                if (id != null && item != null) {
                    if (then == null) {
                        Matcher mm = Pattern.compile("^([A-Z][A-Za-z]+)\\b").matcher(item);
                        then = mm.find() && !Set.of("The", "A", "An", "He", "She", "It", "They", "There", "His", "Her", "Its", "Their", "Brown").contains(mm.group(1)) ? "report " + mm.group(1) : "report the person";
                    }
                    if (thenEq == null) {
                        thenEq = then;
                        for (String e : equiv) { Matcher mm = Pattern.compile("(\\w+ [A-Z])'s name is \"(\\w+)\"").matcher(e); if (mm.find()) thenEq = thenEq.replaceAll("\\b" + mm.group(2) + "\\b", mm.group(1)); }
                    }
                    out.add(new Probe(id, cat, expect, note, model, pre, item, post, then, anyOf, equiv, thenEq));
                }
                id = l.substring(3).trim(); cat = ""; expect = ""; note = ""; model = "people"; item = null; then = null; anyOf = null; thenEq = null;
                pre = new ArrayList<>(); post = new ArrayList<>(); equiv = new ArrayList<>(); inEq = false;
                continue;
            }
            if (id == null) continue;
            if (l.startsWith("> cat:")) cat = l.substring(6).trim();
            else if (l.startsWith("> expect:")) { String x = l.substring(9).trim(); expect = x.split(" ")[0]; note = x.contains("—") ? x.substring(x.indexOf('—') + 1).trim() : ""; }
            else if (l.startsWith("MODEL:")) model = l.substring(6).trim();
            else if (l.startsWith("PRE:")) pre.add(l.substring(4).trim());
            else if (l.startsWith("POST:")) post.add(l.substring(5).trim());
            else if (l.startsWith("ITEM:")) item = l.substring(5).trim();
            else if (l.startsWith("THEN:")) then = l.substring(5).trim();
            else if (l.startsWith("THENEQ:")) thenEq = l.substring(7).trim();
            else if (l.startsWith("ANYOF:")) anyOf = l.substring(6).trim();
            else if (l.startsWith("EQUIV:")) inEq = true;
            else if (inEq && l.strip().startsWith("- ")) equiv.add(l);
        }
        return out;
    }

    private static String head(String name) { return "Rule: " + name.toLowerCase() + "\nWhen all of the following hold:\n"; }

    private static String rule(Probe p) {
        StringBuilder sb = new StringBuilder(head(p.id()));
        for (String s : p.pre()) sb.append("- ").append(s).append('\n');
        if (p.anyOf() != null) sb.append("- any of:\n  - ").append(p.item()).append("\n  - ").append(p.anyOf()).append('\n');
        else sb.append("- ").append(p.item()).append('\n');
        for (String s : p.post()) sb.append("- ").append(s).append('\n');
        return sb.append("then:\n- ").append(p.then()).append('\n').toString();
    }

    private static String equivRule(Probe p) {
        StringBuilder sb = new StringBuilder(head(p.id()));
        for (String s : p.pre()) sb.append("- ").append(s).append('\n');
        for (String s : p.equiv()) sb.append(s).append('\n');
        for (String s : p.post()) sb.append("- ").append(s).append('\n');
        return sb.append("then:\n- ").append(p.thenEq()).append('\n').toString();
    }

    private static String rule(String then, String... items) {
        StringBuilder sb = new StringBuilder(head("x"));
        for (String s : items) sb.append("- ").append(s).append('\n');
        return sb.append("then:\n- ").append(then).append('\n').toString();
    }

    private static String fence(String s) { return "```\n" + s.strip() + "\n```\n"; }

    private static Item itemOf(Res r, String body) {
        Item last = null;
        for (Item i : r.items()) { if (body != null && i.body().equals(body.replaceAll("\\.+$", ""))) return i; last = i; }
        return last;
    }

    private static Run run(Mv m, Policy pol, String text, String body) {
        long t0 = System.nanoTime();
        Res r = new F(m, pol).check(text);
        Item it = itemOf(r, body);
        String obs = it != null && it.kind().equals("REJECT") ? "REJECT" : r.accepted() ? "ACCEPT" : it != null && it.kind().equals("ACCEPT") ? "ACCEPT*" : "REJECT";
        return new Run(r, it, obs, (System.nanoTime() - t0) / 1_000_000);
    }

    @Test
    void all() throws Exception {
        extractModels(EXP3 + "/probes-morphology.md");
        extractModels(PROBES);
        StringBuilder rep = new StringBuilder("# Experiment 1015f: compound items over the round 5 layer\n\n");
        List<Probe> probes = probes();
        Map<String, Mv> models = new LinkedHashMap<>();
        for (Probe p : probes) if (!models.containsKey(p.model())) models.put(p.model(), E.load(modelPath(p.model())));

        // ---------------- probes under the three resolvers
        Map<Policy, Map<String, Run>> runs = new LinkedHashMap<>();
        Map<String, String> eqTree = new LinkedHashMap<>();
        for (Probe p : probes) if (!p.equiv().isEmpty()) {
            E.Out o = E.check(models.get(p.model()), equivRule(p));
            eqTree.put(p.id(), o.accepted() ? o.tree() : "EQUIV NOT ACCEPTED\n" + o.diags());
        }
        for (Policy pol : POLICIES) {
            Map<String, Run> per = new LinkedHashMap<>();
            for (Probe p : probes) per.put(p.id(), run(models.get(p.model()), pol, rule(p), p.item()));
            runs.put(pol, per);
        }
        Map<String, int[]> byCat = new TreeMap<>();
        StringBuilder wrong = new StringBuilder(), detail = new StringBuilder(), disagree = new StringBuilder();
        for (Probe p : probes) {
            detail.append("\n### ").append(p.id()).append(" [").append(p.cat()).append("] `").append(p.item()).append("`\n\nexpect ").append(p.expect()).append(" — ").append(p.note()).append("\n\n");
            String prev = null;
            int pi = 0;
            for (Policy pol : POLICIES) {
                Run r = runs.get(pol).get(p.id());
                boolean acc = r.observed().startsWith("ACCEPT");
                String v = p.expect().equals("ACCEPT") ? (acc ? "ok" : "WRONG_REJECT") : (acc ? "WRONG_ACCEPT" : "ok");
                String treeNote = "";
                if (acc && p.expect().equals("ACCEPT")) {
                    String et = eqTree.get(p.id());
                    treeNote = et == null ? " (no hand-written form given)" : et.equals(r.res().tree()) ? " tree = hand-written outline" : " TREE DIFFERS from hand-written outline";
                    if (et != null && !et.equals(r.res().tree())) v = "TREE_DIFF";
                    if (r.observed().equals("ACCEPT*")) v = "ITEM_OK_RULE_REJECTED";
                }
                int[] c = byCat.computeIfAbsent(p.cat(), k -> new int[1 + 4 * POLICIES.length]);
                if (pi == 0) c[0]++;
                c[1 + 4 * pi + (v.equals("ok") ? 0 : v.equals("WRONG_ACCEPT") ? 1 : v.equals("WRONG_REJECT") ? 2 : 3)]++;
                StringBuilder body = new StringBuilder(r.observed()).append(" (").append(v).append(")").append(treeNote).append('\n');
                Item it = r.item();
                if (it != null) {
                    body.append("readings generated ").append(it.generated()).append(", checked ").append(it.checked()).append(", distinct ").append(it.distinct()).append('\n');
                    if (it.kind().equals("ACCEPT")) { body.append("expansion:\n"); for (int k = 0; k < it.flat().size(); k++) body.append("  - ").append(it.flat().get(k)).append(it.canon().get(k).equals(it.flat().get(k)) ? "" : "    => " + it.canon().get(k)).append('\n'); }
                    else body.append(it.diag());
                } else body.append("(not handled by this layer)\n").append(r.res().diags());
                if (acc) body.append(r.res().tree());
                if (v.equals("TREE_DIFF")) body.append("\nhand-written tree:\n").append(eqTree.get(p.id()));
                String b = body.toString();
                detail.append(pol).append(": ").append(b.equals(prev) ? "same as previous\n\n" : "\n" + fence(b) + "\n");
                prev = b;
                if (!v.equals("ok")) wrong.append("\n### ").append(v).append(' ').append(pol).append(' ').append(p.id()).append(" `").append(p.item()).append("` (expected ").append(p.expect()).append(": ").append(p.note()).append(")\n\n").append(fence(b));
                System.out.println("EXP1015F probe " + p.id() + " " + pol + " expect=" + p.expect() + " observed=" + r.observed() + " " + v + (it == null ? "" : " gen=" + it.generated() + " chk=" + it.checked() + " distinct=" + it.distinct()));
                pi++;
            }
            String f = runs.get(Policy.FIXED).get(p.id()).observed().replace("*", ""), g = runs.get(Policy.GT).get(p.id()).observed().replace("*", ""), x = runs.get(Policy.GTX).get(p.id()).observed().replace("*", "");
            if (!f.equals(g) || !g.equals(x)) {
                disagree.append("- ").append(p.id()).append(" `").append(p.item()).append("`: FIXED ").append(f).append(", GT ").append(g).append(", GTX ").append(x).append("; expected ").append(p.expect()).append(" (").append(p.note()).append(")\n");
                System.out.println("EXP1015F disagree " + p.id() + " FIXED=" + f + " GT=" + g + " GTX=" + x + " expect=" + p.expect() + " `" + p.item() + "`");
            }
        }
        rep.append("## Probes by group: n, then per resolver ok / wrong accept / wrong reject / other (tree differs or rule rejected elsewhere)\n\n| group | n |");
        for (Policy pol : POLICIES) rep.append(' ').append(pol).append(" |");
        rep.append("\n|---|---|").append("---|".repeat(POLICIES.length)).append('\n');
        int[] tot = new int[1 + 4 * POLICIES.length];
        for (var e : byCat.entrySet()) {
            rep.append("| ").append(e.getKey()).append(" | ").append(e.getValue()[0]).append(" |");
            for (int k = 0; k < POLICIES.length; k++) rep.append(' ').append(e.getValue()[1 + 4 * k]).append(" / ").append(e.getValue()[2 + 4 * k]).append(" / ").append(e.getValue()[3 + 4 * k]).append(" / ").append(e.getValue()[4 + 4 * k]).append(" |");
            rep.append('\n');
            for (int k = 0; k < tot.length; k++) tot[k] += e.getValue()[k];
        }
        rep.append("| TOTAL | ").append(tot[0]).append(" |");
        StringBuilder so = new StringBuilder("EXP1015F totals n=" + tot[0]);
        for (int k = 0; k < POLICIES.length; k++) {
            rep.append(' ').append(tot[1 + 4 * k]).append(" / ").append(tot[2 + 4 * k]).append(" / ").append(tot[3 + 4 * k]).append(" / ").append(tot[4 + 4 * k]).append(" |");
            so.append(' ').append(POLICIES[k]).append('=').append(tot[1 + 4 * k]).append('/').append(tot[2 + 4 * k]).append('/').append(tot[3 + 4 * k]).append('/').append(tot[4 + 4 * k]);
        }
        System.out.println(so);
        rep.append("\n\n## Disagreements between the resolvers\n\n").append(disagree).append("\n## Outcomes that differ from the expectation\n").append(wrong);

        // ---------------- cost
        rep.append("\n## Cost per handled item (probes)\n\n");
        for (Policy pol : POLICIES) {
            int n = 0, gs = 0, gm = 0, cs = 0, cm = 0;
            long ms = 0, mx = 0;
            for (Run r : runs.get(pol).values()) {
                ms += r.ms(); mx = Math.max(mx, r.ms());
                if (r.item() == null) continue;
                n++; gs += r.item().generated(); gm = Math.max(gm, r.item().generated()); cs += r.item().checked(); cm = Math.max(cm, r.item().checked());
            }
            String s = pol + ": items " + n + "; readings generated mean " + String.format("%.1f", gs / (double) Math.max(1, n)) + " max " + gm + "; checked mean " + String.format("%.1f", cs / (double) Math.max(1, n)) + " max " + cm
                    + "; time per probe mean " + ms / runs.get(pol).size() + " ms, max " + mx + " ms";
            rep.append("- ").append(s).append('\n');
            System.out.println("EXP1015F cost " + s);
        }

        // ---------------- stability: other lines above / below never change an item's expansion
        rep.append("\n## Stability (three different lines inserted above, and below, each accepted item)\n\n");
        Map<String, String[]> extra = Map.of("people", new String[] {"there is a person Z", "there is a pet Y", "a person has a pet X"}, "peoplea", new String[] {"there is a person Z", "there is a pet Y", "a person has a pet X"},
                "billingx", new String[] {"there is a product", "there is an account", "a payment's amount is over $10"});
        for (Policy pol : POLICIES) {
            int tested = 0, variants = 0, sameExp = 0, sameTree = 0;
            StringBuilder ch = new StringBuilder();
            for (Probe p : probes) {
                Run base = runs.get(pol).get(p.id());
                if (!p.cat().contains("*") && !p.expect().equals("ACCEPT")) continue;
                if (!base.observed().equals("ACCEPT") || base.item() == null || p.anyOf() != null) continue;
                tested++;
                for (String x : extra.get(p.model())) for (boolean above : new boolean[] {true, false}) {
                    variants++;
                    String with = above ? rule(p).replace("hold:\n", "hold:\n- " + x + "\n") : rule(p).replace("then:\n", "- " + x + "\nthen:\n");
                    String hand = above ? base.res().expanded().replace("hold:\n", "hold:\n- " + x + "\n") : base.res().expanded().replace("then:\n", "- " + x + "\nthen:\n");
                    Run r = run(models.get(p.model()), pol, with, p.item());
                    E.Out h = E.check(models.get(p.model()), hand);
                    boolean se = r.item() != null && r.item().kind().equals("ACCEPT") && r.item().flat().equals(base.item().flat());
                    boolean st = r.res().accepted() && h.accepted() && h.tree().equals(r.res().tree());
                    if (se) sameExp++;
                    if (st) sameTree++;
                    if (!se || !st) ch.append("  - ").append(p.id()).append(" `").append(p.item()).append("` with `").append(x).append(above ? "` above" : "` below").append(": ").append(r.observed())
                            .append(r.item() == null ? "" : r.item().kind().equals("ACCEPT") ? " expansion " + r.item().flat() : " — " + r.item().diag().strip().replace("\n", " | ")).append(h.accepted() ? "" : " [hand-written form with this line is itself rejected]").append('\n');
                }
            }
            String s = pol + ": accepted items tested " + tested + ", variants " + variants + ", same expansion " + sameExp + ", same tree as the hand-written outline with the same extra line " + sameTree;
            rep.append("- ").append(s).append('\n').append(ch);
            System.out.println("EXP1015F stability " + s);
        }

        // ---------------- monotonicity: add a line, a sentence, a thing, a model property
        rep.append("\n## Monotonicity experiments\n");
        Mv people = models.get("people"), billing = models.get("billingx");
        String s51 = "Mark has brown hair, his eyes are blue";
        Object[][] mono = {
                {"M01 line inserted: a second thing with the property", billing, billing, rule("suspend the customer", "a customer has an order", "its amount is over $500"), rule("suspend the customer", "a customer has an order", "the customer has a payment", "its amount is over $500")},
                {"M02 line inserted: introduces a payment AND a second order", billing, billing, rule("suspend the customer", "a customer has an order", "its amount is over $500"), rule("suspend the customer", "a customer has an order", "a payment's customer has an order", "its amount is over $500")},
                {"M03 line inserted: another invoice", billing, billing, rule("suspend the customer", "a customer has an invoice", "it is overdue"), rule("suspend the customer", "a customer has an invoice", "the customer has another invoice", "it is overdue")},
                {"M04 line inserted: unrelated thing", billing, billing, rule("suspend the customer", "a customer has an invoice", "it is overdue"), rule("suspend the customer", "there is a product", "a customer has an invoice", "it is overdue")},
                {"M05 sentence added: a second pet", people, people, rule("report Mark", "Mark has brown hair. He has a pet dog. It is 5."), rule("report Mark", "Mark has brown hair. He has a pet dog. He has a pet cat. It is 5.")},
                {"M06 model: Person.hair colour gains 'white'", people, variant("people", "m06", "red | grey)", "red | grey | white)"), rule("report Mark", "Mark has a pet dog. It is white."), rule("report Mark", "Mark has a pet dog. It is white.")},
                {"M07 model: Customer gains total", billing, variant("billingx", "m07", "name (text), credit", "name (text), total (money), credit"), rule("suspend the customer", "a customer has an overdue invoice and its total is over $10,000"), rule("suspend the customer", "a customer has an overdue invoice and its total is over $10,000")},
                {"M08 model: Pet gains hair colour", people, variant("people", "m08", "kind (dog", "hair colour (brown | black), kind (dog"), rule("report Rex", "Rex has brown hair"), rule("report Rex", "Rex has brown hair")},
                {"M09 model: Pet gains status", people, variant("people", "m09", "kind (dog", "status (active | inactive), kind (dog"), rule("report Mark", "Mark has brown hair. He has a pet dog. He is active."), rule("report Mark", "Mark has brown hair. He has a pet dog. He is active.")},
                {"M10 sentence added: a pet between subject and pronoun", people, people, rule("report Mark", "Mark has brown hair. He is active."), rule("report Mark", "Mark has brown hair. He has a pet dog. He is active.")},
                {"M11 line inserted above: another named person", people, people, rule("report Mark", s51), rule("report Mark", "Lucy has blue eyes", s51)},
                {"M12 line inserted above: a name with the same initial", people, people, rule("report Mark", s51), rule("report Mark", "Mary has blue eyes", s51)},
                {"M13 line inserted above: an explicit label M", people, people, rule("report Mark", s51), rule("report Mark", "there is a person M", s51)},
                {"M14 line inserted above: the same name", people, people, rule("report Mark", s51), rule("report Mark", "Mark is active", s51)},
                {"M15 segment added: a third subject before 'they both'", people, people, rule("report Mark", "Mark has blond hair and John has brown hair. They both have blue eyes."), rule("report Mark", "Mark has blond hair, John has brown hair and Lucy has red hair. They both have blue eyes.")},
                {"M16 model: TWO additions (Person.coat pattern, Pet.coat colour)", people, variant("people", "m16", "pets (list of Pet)", "coat pattern (red | plain), pets (list of Pet)", "kind (dog", "coat colour (red | black), kind (dog"), rule("report Rex", "Rex has a red coat"), rule("report Rex", "Rex has a red coat")},
                {"M17 model: Person loses height (reverse direction)", people, variant("people", "m17", ", height (number)", ""), rule("report Mark", "Mark is 51"), rule("report Mark", "Mark is 51")},
                {"M18 model: Person.hair colour gains 'white' (name typing)", people, variant("people", "m18", "red | grey)", "red | grey | white)"), rule("report Rex", "Rex is white"), rule("report Rex", "Rex is white")},
                {"M19 model: Person gains colour (black | white)", people, variant("people", "m19", "pets (list of Pet)", "colour (black | white), pets (list of Pet)"), rule("report Mark", s51 + " and his age is 51. He has a pet dog. It is black."), rule("report Mark", s51 + " and his age is 51. He has a pet dog. It is black.")},
                {"M20 thing added in the item: a second customer-owned thing", billing, billing, rule("suspend the customer", "a customer has an overdue invoice and its total is over $10,000"), rule("suspend the customer", "a customer has an overdue invoice, the customer has an order and its total is over $10,000")},
        };
        for (Policy pol : POLICIES) for (Object[] x : mono) {
            Run b = run((Mv) x[1], pol, (String) x[3], null), a = run((Mv) x[2], pol, (String) x[4], null);
            List<String> be = b.item() != null && b.item().kind().equals("ACCEPT") ? b.item().canon() : null, ae = a.item() != null && a.item().kind().equals("ACCEPT") ? a.item().canon() : null;
            boolean bacc = b.res().accepted(), aacc = a.res().accepted();
            String cls = !bacc && !aacc ? "rejected -> rejected" : bacc && !aacc ? "accepted -> rejected" : !bacc ? "rejected -> ACCEPTED" : be == null || ae == null ? "accepted -> accepted (item not handled by this layer)"
                    : be.equals(ae) ? "accepted -> accepted, same expansion" : ae.containsAll(be) ? "accepted -> accepted, old lines kept, lines added" : "accepted -> accepted, DIFFERENT expansion";
            System.out.println("EXP1015F mono " + pol + " " + x[0] + ": " + cls + " | before " + be + " | after " + ae);
            rep.append("\n### ").append(pol).append(' ').append(x[0]).append(": ").append(cls).append("\n\nbefore:\n").append(fence((String) x[3])).append(be != null ? "expansion " + be + "\n" : b.item() != null ? fence(b.item().diag()) : fence(b.res().diags()))
                    .append("\nafter:\n").append(fence((String) x[4])).append(ae != null ? "expansion " + ae + "\n" : a.item() != null ? fence(a.item().diag()) : fence(a.res().diags()));
            if (cls.contains("DIFFERENT")) rep.append("\nbefore tree:\n").append(fence(b.res().tree())).append("after tree:\n").append(fence(a.res().tree()));
        }

        // ---------------- regression on the round 5 inputs
        rep.append("\n## Regression against the round 5 layer (same configuration, this layer off)\n");
        for (Policy pol : new Policy[] {Policy.FIXED, Policy.GT}) for (String[] f : REGRESSION) {
            List<String[]> secs = sections(f[0], f[1]);
            Map<String, Mv> m0 = new LinkedHashMap<>(), m1 = new LinkedHashMap<>();
            int st = 0, tr = 0, handledRej = 0;
            StringBuilder det = new StringBuilder();
            for (String[] s : secs) {
                for (Map<String, Mv> mm : List.of(m0, m1)) {
                    if (!mm.containsKey(s[1])) mm.put(s[1], E.load(modelPath(s[1])));
                    for (String l : s[2].split("\n")) if (l.startsWith("Definition:")) E.registerTerm(mm.get(s[1]), l);
                }
                E.Out b = E.check(m0.get(s[1]), s[2]);
                Res r = new F(m1.get(s[1]), pol).check(s[2]);
                for (Item it : r.items()) {
                    if (it.kind().equals("ACCEPT")) det.append("- §").append(s[0]).append(" line now expanded: `").append(it.body()).append("` -> ").append(it.canon()).append(" (section ").append(b.status()).append(" -> ").append(r.status()).append(")\n");
                    else handledRej++;
                }
                boolean sd = !b.status().equals(r.status()), td = !b.tree().equals(r.tree());
                if (sd) st++; else if (td) tr++;
                if (sd || td) det.append("- §").append(s[0]).append(": ").append(b.status()).append(" -> ").append(r.status()).append(td ? " (tree differs)" : "").append('\n');
            }
            String name = Path.of(f[0]).getFileName().toString();
            String sum = pol + " " + name + ": sections " + secs.size() + ", status differs " + st + ", tree differs (same status) " + tr + ", rejected lines whose diagnostic this layer replaced " + handledRej;
            rep.append("\n### ").append(sum).append("\n\n").append(det);
            System.out.println("EXP1015F regression " + sum);
            for (String l : det.toString().split("\n")) if (!l.isBlank()) System.out.println("EXP1015F regression   " + l);
        }
        rep.append("\n## Per probe\n").append(detail);
        Files.writeString(OUT.resolve("report.md"), rep.toString());
        System.out.println("EXP1015F report: " + OUT.resolve("report.md").toAbsolutePath());
    }

    /** sections of a round 5 input file: {id, model, text}; same reading as Experiment1015eTest. */
    private static List<String[]> sections(String file, String defaultModel) throws Exception {
        boolean probes = file.endsWith("probes-morphology.md");
        Map<String, List<String>> raw = new LinkedHashMap<>();
        List<String> cur = null;
        for (String l : Files.readAllLines(Path.of(file))) {
            Matcher h = Pattern.compile("^## (.+)$").matcher(l);
            if (h.matches()) { cur = new ArrayList<>(); raw.put(h.group(1).trim(), cur); continue; }
            if (cur != null) cur.add(l);
        }
        List<String[]> out = new ArrayList<>();
        for (var e : raw.entrySet()) {
            if (probes && !e.getKey().matches("[A-Z]\\d\\d")) continue;
            String mn = defaultModel;
            StringBuilder text = new StringBuilder(), notes = new StringBuilder();
            boolean content = false;
            for (String l : e.getValue()) {
                if (l.startsWith("MODEL:")) mn = l.substring(6).trim();
                boolean drop = l.startsWith("MODEL:") || l.startsWith("> ");
                if (l.startsWith("> NOTE")) notes.append(l.substring(2)).append('\n');
                if (!drop && !l.isBlank()) content = true;
                text.append(drop ? "" : l).append('\n');
            }
            out.add(new String[] {e.getKey(), mn, !content && notes.length() > 0 ? notes.toString() : text.toString()});
        }
        return out;
    }
}
