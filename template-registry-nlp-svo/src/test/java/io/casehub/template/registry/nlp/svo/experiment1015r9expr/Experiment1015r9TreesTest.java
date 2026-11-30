package io.casehub.template.registry.nlp.svo.experiment1015r9expr;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * THROWAWAY experiment (#1015 round 9, expression compilation): runs single-clause lines through the UNCHANGED round 4
 * checker (via the round 8 facade experiment1015g.G, by reflection) and writes the typed tree text per clause. The trees
 * are the input of the expression compiler experiment in the subscriptions test module
 * (io.casehub.platform.subscription.engine.experiment1015h); there is no dependency between the modules, only this TSV.
 *
 * Run: -Dtest=Experiment1015r9TreesTest -Dexp.modelDir=<dir with model-billing.md> -Dexp.out=<trees.tsv>
 */
class Experiment1015r9TreesTest {

    @Test
    void dump() throws Exception {
        String out = System.getProperty("exp.out");
        if (out == null) return;
        if (System.getProperty("exp.modelDir") == null)
            System.setProperty("exp.modelDir", Path.of("src/test/resources/experiment1015r9expr").toAbsolutePath().toString());
        Class<?> g = Class.forName("io.casehub.template.registry.nlp.svo.experiment1015g.G");
        Object model = call(g, null, "model", "billing");
        List<String> rows = new ArrayList<>();
        rows.add("id\tkind\tlines\tstatus\ttree\tdiags");
        List<String> in = Files.readAllLines(Path.of(Objects.requireNonNull(getClass().getResource("/experiment1015r9expr/clauses.tsv")).toURI()));
        int acc = 0, n = 0;
        for (String l : in) {
            if (l.isBlank() || l.startsWith("#") || l.startsWith("id\t")) continue;
            String[] c = l.split("\t");
            StringBuilder rule = new StringBuilder("Rule: item\nWhen all of the following hold:\n");
            for (String part : c[2].split(" \\| ")) rule.append(part.startsWith("- ") ? part : "- " + part).append('\n');
            rule.append("then:\n- probe\n");
            Object r = call(g, null, "check4", model, rule.toString());
            String status = (String) acc(r, "status");
            String tree = ((String) acc(r, "tree")).strip().replace("\n", " ⏎ ");
            StringBuilder ds = new StringBuilder();
            for (Object d : (List<?>) acc(r, "diags")) ds.append(acc(d, "cat")).append(": ").append(acc(d, "reason")).append(" ; ");
            rows.add(c[0] + "\t" + c[1] + "\t" + c[2] + "\t" + status + "\t" + tree + "\t" + ds);
            n++;
            if (status.equals("ACCEPTED")) acc++;
        }
        Files.write(Path.of(out), rows);
        System.out.println("round 9 trees: " + acc + " of " + n + " accepted -> " + out);
    }

    private static Object call(Class<?> c, Object target, String name, Object... args) throws Exception {
        for (Method m : c.getDeclaredMethods()) {
            if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
            m.setAccessible(true);
            return m.invoke(target, args);
        }
        throw new IllegalStateException(c + "." + name);
    }

    private static Object acc(Object o, String name) throws Exception { return call(o.getClass(), o, name); }
}
