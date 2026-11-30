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

    // ── Complete-match query (used by the rule language, spec §5 step 3) ──

    /**
     * One complete match: a (template, pattern, slot-alignment) triple where every
     * input token is consumed. The slots map each variable name to its captured tokens.
     */
    record CompleteMatch(PatternRef ref, Map<String, List<AnnotatedToken>> slots) {}

    /**
     * The result of a complete-match query: all matches found, the total alignment
     * steps taken, and whether the step cap was reached.
     */
    record CompleteMatches(List<CompleteMatch> matches, long steps, boolean capped) {}

    /**
     * Returns every (template, pattern, alignment) triple whose pattern consumes every
     * input token. Unlike {@link #match}, there is no candidate filter, no score and
     * no threshold — all complete alignments are returned.
     *
     * @param index              the pre-built index for this namespace
     * @param inputTokens        the pre-tokenised input
     * @param surfaceLiterals    true to compare literals on surface form (case-insensitive),
     *                           false to compare on lemma
     * @param maxStepsPerPattern the maximum number of alignment steps per pattern before giving up
     * @return all complete matches, with step count and capped flag
     */
    default CompleteMatches matchAllComplete(Index index, List<AnnotatedToken> inputTokens,
                                             boolean surfaceLiterals, long maxStepsPerPattern) {
        return new CompleteMatches(List.of(), 0, false);
    }

    interface Index {}

    record PatternRef(String templateName, int patternIndex) {}

    record MatchResult(Map<String, String> fields, double score) {}
}
