package io.casehub.template.registry.nlp.svo;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.MatchingStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ClauseBoundaryFilter {

    private static final Set<String> CONJUNCTION_POS = Set.of("SCONJ", "CCONJ");
    private static final Set<String> FINITE_VERB_POS = Set.of("AUX", "VERB");
    private static final Set<String> NOUN_POS = Set.of("NOUN", "PROPN", "NUM");
    private static final Set<String> BOUNDARY_SURFACE = Set.of("actually", "however");

    private ClauseBoundaryFilter() {}

    public static List<MatchingStrategy.CompleteMatch> filter(List<MatchingStrategy.CompleteMatch> matches) {
        List<MatchingStrategy.CompleteMatch> result = new ArrayList<>();
        for (var m : matches) {
            if (!crossesBoundary(m)) result.add(m);
        }
        return result;
    }

    private static boolean crossesBoundary(MatchingStrategy.CompleteMatch m) {
        for (var slotTokens : m.slots().values()) {
            if (slotTokens.size() <= 1) continue;
            boolean seenNounContent = false;
            for (int i = 0; i < slotTokens.size(); i++) {
                AnnotatedToken t = slotTokens.get(i);
                String pos = t.pos();
                if (NOUN_POS.contains(pos)) seenNounContent = true;
                if (i > 0 && CONJUNCTION_POS.contains(pos)) return true;
                if (i > 0 && BOUNDARY_SURFACE.contains(t.surface().toLowerCase())) return true;
                if (seenNounContent && FINITE_VERB_POS.contains(pos)) return true;
            }
        }
        return false;
    }
}
