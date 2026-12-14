package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import jakarta.enterprise.context.RequestScoped;

import java.util.List;
import java.util.Optional;

@RequestScoped
public class LlmClauseDecomposer {

    record LlmDecomposition(List<ReconstructedClause> clauses, CompositionMode mode) {
        LlmDecomposition { clauses = List.copyOf(clauses); }
    }

    record ReconstructedClause(String originalFragment, String reconstructedText) {}

    public Optional<LlmDecomposition> decompose(String text) {
        return Optional.empty();
    }
}
