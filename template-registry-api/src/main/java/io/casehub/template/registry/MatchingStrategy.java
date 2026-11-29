package io.casehub.template.registry;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface MatchingStrategy {

    String familyId();

    Index buildIndex(TemplateNamespace namespace, NlpTokenizer tokenizer);

    List<PatternRef> selectCandidates(Index index,
                                      List<AnnotatedToken> inputTokens);

    Optional<MatchResult> match(Index index, PatternRef candidate,
                                 List<AnnotatedToken> inputTokens);

    record TraceableMatchResult(Optional<MatchResult> result,
                                 List<ElementTrace> elements) {}

    default TraceableMatchResult matchWithTrace(Index index, PatternRef candidate,
                                                 List<AnnotatedToken> inputTokens) {
        Optional<MatchResult> result = match(index, candidate, inputTokens);
        return new TraceableMatchResult(result, List.of());
    }

    default List<CandidateTrace> traceAll(Index index,
                                           String namespaceName,
                                           List<AnnotatedToken> inputTokens,
                                           double scoreThreshold) {
        return List.of();
    }

    default List<TemplateSchema.StructuralSummary> structuralSummaries(
            Index index, String templateName) {
        return List.of();
    }

    // ---- EXPERIMENT #1015 round 4 (additive): every complete match in a namespace, not the best score ----

    /** One (template, pattern, alignment): the pattern consumed all tokens; slot name -> captured tokens. */
    record CompleteMatch(PatternRef ref, Map<String, List<AnnotatedToken>> slots) {}

    record CompleteMatches(List<CompleteMatch> matches, long steps, boolean capped) {}

    /**
     * All (template, pattern, alignment) triples whose pattern consumes every input token. No candidate filter,
     * no score, no threshold. surfaceLiterals = literals compare on surface form instead of lemma.
     * Order: template name, pattern index, then alignment order of the matcher.
     */
    default CompleteMatches matchAllComplete(Index index, List<AnnotatedToken> inputTokens,
                                             boolean surfaceLiterals, long maxStepsPerPattern) {
        return new CompleteMatches(List.of(), 0, false);
    }

    interface Index {}

    record PatternRef(String templateName, int patternIndex) {}

    record MatchResult(Map<String, String> fields, double score) {}
}
