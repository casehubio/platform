package io.casehub.template.registry.nlp.svo.experiment1015j;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * THROWAWAY (#1015 round 10): developer probe.
 * <ul>
 * <li>{@code <file>} of "model&lt;TAB&gt;text" lines (" | " separates outline lines, a leading "&gt;" per nesting level): L0 with
 * context and the FP fingerprint; a second argument also prints the raw tree.</li>
 * <li>{@code asm <file> [aliases-csv]}: the assembler with its trace (classes, conjuncts, every candidate).</li>
 * <li>{@code dump <model>}: the model maps.</li>
 * </ul>
 */
public final class Probe11 {
    public static void main(String[] a) throws Exception {
        if (a[0].equals("dump")) {
            B.M m = B.model(a[1]);
            System.out.println("typeWords " + m.typeWords);
            System.out.println("typePlurals " + m.typePlurals);
            System.out.println("naming " + m.naming);
            System.out.println("enums " + m.enums);
            System.out.println("word " + m.word + "\nevent " + m.event + "\neventClauses " + m.eventClauses);
            for (var e : m.props.entrySet()) { System.out.print(e.getKey() + ":"); for (var p : e.getValue().entrySet()) System.out.print(" [" + p.getKey() + " " + Arrays.toString(p.getValue()) + "]"); System.out.println(); }
            return;
        }
        if (a[0].equals("asm")) {
            Aliases al = a.length > 2 ? Aliases.load(Run11.paths(a[2])) : Aliases.empty();
            for (String l : Files.readAllLines(Path.of(a[1]))) {
                if (l.isBlank() || l.startsWith("#")) continue;
                String[] c = l.split("\t");
                B.M        m = B.model(c[0]);
                Asm.Result r = Asm.run(m, c[1], al, true);
                System.out.println("==== " + c[1]);
                System.out.println("  classes " + r.classes());
                System.out.println("  " + r.outcome() + " readings " + r.readings() + " candidates " + r.candidates() + " | " + r.canon() + " | " + r.diag());
                for (String t : r.trace()) System.out.println("    " + t);
            }
            return;
        }
        for (String l : Files.readAllLines(Path.of(a[0]))) {
            if (l.isBlank() || l.startsWith("#")) continue;
            String[] c = l.split("\t");
            B.M m = B.model(c[0]);
            System.out.println("==== " + c[1]);
            List<String> lines = Chk.lines(c[1]);
            System.out.println("  " + Chk.eval(m, lines));
            if (a.length > 1) {
                B.R4 r = B.check4(m, Chk.rule(List.of(), lines));
                System.out.println("  raw L0 " + r.status() + "\n    | " + (r.tree() == null ? "" : r.tree().replace("\n", "\n    | ")));
                for (B.Diag d : r.diags()) System.out.println("    diag " + d);
            }
        }
    }
}
