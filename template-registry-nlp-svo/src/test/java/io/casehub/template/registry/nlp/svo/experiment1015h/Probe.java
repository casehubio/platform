package io.casehub.template.registry.nlp.svo.experiment1015h;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** THROWAWAY (#1015 round 9): developer probe. args: file with lines "model<TAB>text" (" | " separates outline lines); prints L0 / L1 raw results. "dump <model>" prints the model maps. */
public final class Probe {
    public static void main(String[] a) throws Exception {
        if (a[0].equals("dump")) {
            R.M m = R.model(a[1]);
            System.out.println("typeWords " + m.typeWords);
            System.out.println("typePlurals " + m.typePlurals);
            System.out.println("naming " + m.naming);
            System.out.println("enums " + m.enums);
            System.out.println("word " + m.word + "\nevent " + m.event);
            for (var e : m.props.entrySet()) { System.out.print(e.getKey() + ":"); for (var p : e.getValue().entrySet()) System.out.print(" [" + p.getKey() + " " + Arrays.toString(p.getValue()) + "]"); System.out.println(); }
            return;
        }
        for (String l : Files.readAllLines(Path.of(a[0]))) {
            if (l.isBlank() || l.startsWith("#")) continue;
            String[] c = l.split("\t");
            R.M m = R.model(c[0]);
            System.out.println("==== " + c[1]);
            System.out.println("  tokens " + R.tokens(c[1]));
            StringBuilder sb = new StringBuilder("Rule: item\nWhen all of the following hold:\n");
            for (String x : c[1].split("\\s+\\|\\s+")) sb.append("- ").append(x).append('\n');
            String text = sb.append("then:\n- probe\n").toString();
            R.R4 r = R.check4(m, text);
            System.out.println("  L0 " + r.status() + "\n" + indent(r.tree()));
            for (R.Diag d : r.diags()) System.out.println("    diag " + d);
            if (!r.status().equals("ACCEPTED")) {
                R.R6 r6 = R.check6(m, text);
                System.out.println("  L1 " + r6.status() + "\n" + indent(r6.tree()) + "\n" + indent(r6.diags()));
                for (R.Item i : r6.items()) System.out.println("    item " + i);
            }
            String[] f = R.fp8(r.tree() == null ? "" : r.tree());
            if (f != null) System.out.println("  fp8 " + List.of(f));
        }
    }

    static String indent(String s) { return s == null ? "    (null)" : "    | " + s.replace("\n", "\n    | "); }
}
