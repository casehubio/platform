package io.casehub.template.registry.nlp.svo.experiment1015i;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * THROWAWAY (#1015 round 10): alias files (concept.md): one alias per line, tab-separated, no header:
 * {@code model<TAB>phrase<TAB>kind<TAB>target}; kinds type | property | relation | value | notvalue | over | under.
 * A phrase may have several lines (several targets) and may also be a model word: every target is a separate candidate.
 * Lines that do not parse are kept out and reported (they never widen what is accepted).
 */
final class Aliases {

    record A(String model, String phrase, String kind, String target, String src) {}

    final List<A> all = new ArrayList<>();
    final List<String> bad = new ArrayList<>();

    static Aliases empty() { return new Aliases(); }

    static final java.util.Set<String> KINDS = java.util.Set.of("type", "property", "relation", "value", "notvalue", "over", "under");

    static Aliases load(List<Path> files) throws Exception {
        Aliases a = new Aliases();
        for (Path f : files) {
            int n = 0;
            for (String l : Files.readAllLines(f)) {
                n++;
                if (l.isBlank() || l.startsWith("#")) continue;
                String[] c = l.split("\t");
                String where = f.getFileName() + ":" + n;
                if (c.length < 4) { a.bad.add(where + " needs 4 columns: " + l); continue; }
                String kind = c[2].trim().toLowerCase();
                if (!KINDS.contains(kind)) { a.bad.add(where + " unknown kind " + kind); continue; }
                String phrase = c[1].trim().toLowerCase().replaceAll("\\s+", " ");
                if (phrase.isEmpty()) { a.bad.add(where + " empty phrase"); continue; }
                a.all.add(new A(c[0].trim().toLowerCase(), phrase, kind, c[3].trim(), where));
            }
        }
        return a;
    }

    List<A> of(String model) {
        List<A> out = new ArrayList<>();
        for (A x : all) if (x.model().equals(model)) out.add(x);
        return out;
    }
}
