package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class SyntacticClauseSplitter {

    private static final int MIN_CLAUSE_TOKENS = 2;

    record SplitResult(List<String> clauses, CompositionMode mode) {
        SplitResult {
            clauses = List.copyOf(clauses);
        }
    }

    private record ConjunctionPattern(Pattern pattern, CompositionMode mode) {}

    private static final List<ConjunctionPattern> PATTERNS = List.of(
            new ConjunctionPattern(
                    Pattern.compile("\\s+and\\s+then\\s+", Pattern.CASE_INSENSITIVE),
                    CompositionMode.SEQUENTIAL),
            new ConjunctionPattern(
                    Pattern.compile("\\s+after\\s+that\\s+", Pattern.CASE_INSENSITIVE),
                    CompositionMode.SEQUENTIAL),
            new ConjunctionPattern(
                    Pattern.compile(",\\s+and\\s+", Pattern.CASE_INSENSITIVE),
                    CompositionMode.UNORDERED),
            new ConjunctionPattern(
                    Pattern.compile("\\s+then\\s+", Pattern.CASE_INSENSITIVE),
                    CompositionMode.SEQUENTIAL),
            new ConjunctionPattern(
                    Pattern.compile("\\s+and\\s+", Pattern.CASE_INSENSITIVE),
                    CompositionMode.UNORDERED)
    );

    public Optional<SplitResult> split(String text) {
        if (text == null || text.isBlank()) return Optional.empty();

        List<String> clauses = new ArrayList<>();
        CompositionMode detectedMode = null;
        boolean mixedMode = false;
        String remaining = text;

        while (!remaining.isEmpty()) {
            ConjunctionMatch best = findEarliestConjunction(remaining);
            if (best == null) {
                clauses.add(remaining.strip());
                break;
            }

            String before = remaining.substring(0, best.start).strip();
            if (!before.isEmpty()) clauses.add(before);

            if (detectedMode == null) {
                detectedMode = best.mode;
            } else if (detectedMode != best.mode) {
                mixedMode = true;
            }

            remaining = remaining.substring(best.end);
        }

        if (mixedMode) return Optional.empty();
        if (clauses.size() < 2) return Optional.empty();
        if (detectedMode == null) return Optional.empty();

        for (String clause : clauses) {
            if (tokenCount(clause) < MIN_CLAUSE_TOKENS) return Optional.empty();
        }

        return Optional.of(new SplitResult(clauses, detectedMode));
    }

    private record ConjunctionMatch(int start, int end, CompositionMode mode) {}

    private ConjunctionMatch findEarliestConjunction(String text) {
        ConjunctionMatch earliest = null;
        for (ConjunctionPattern cp : PATTERNS) {
            Matcher m = cp.pattern.matcher(text);
            if (m.find()) {
                if (earliest == null || m.start() < earliest.start
                        || (m.start() == earliest.start && m.end() > earliest.end)) {
                    earliest = new ConjunctionMatch(m.start(), m.end(), cp.mode);
                }
            }
        }
        return earliest;
    }

    private static int tokenCount(String text) {
        return text.strip().split("\\s+").length;
    }
}
