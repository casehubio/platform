package io.casehub.rule.language.api;

import io.casehub.rule.language.api.tree.Clause;

import java.util.List;
import java.util.Objects;

public sealed interface MatchResult {
    record Accepted(Clause tree, String canonicalText, StatementKind kind,
                    TierSource source, VerificationResult verifications) implements MatchResult {
        public Accepted {
            Objects.requireNonNull(tree, "tree");
            Objects.requireNonNull(canonicalText, "canonicalText");
            Objects.requireNonNull(source, "source");
            if (kind == null) { kind = StatementKind.CONDITION; }
            if (verifications == null) { verifications = VerificationResult.allPassed(); }
        }
    }

    record Rejected(Clause tree, List<VerificationFailure> failures,
                    TierSource source) implements MatchResult {
        public Rejected {
            Objects.requireNonNull(tree, "tree");
            Objects.requireNonNull(source, "source");
            failures = failures == null ? List.of() : List.copyOf(failures);
        }
    }

    record Ambiguous(List<Clause> readings, List<String> readingTexts,
                     TierSource source) implements MatchResult {
        public Ambiguous {
            Objects.requireNonNull(source, "source");
            readings = readings == null ? List.of() : List.copyOf(readings);
            readingTexts = readingTexts == null ? List.of() : List.copyOf(readingTexts);
        }
    }

    record Unmatched(MatchDiagnostic diagnostic) implements MatchResult {
        public Unmatched {
            Objects.requireNonNull(diagnostic, "diagnostic");
        }
    }

    enum TierSource { STRICT, SCHEMA, FLEXIBLE, ADMITTED }

    record VerificationResult(List<VerificationFailure> errors, List<VerificationFailure> warnings) {
        public VerificationResult {
            errors = errors == null ? List.of() : List.copyOf(errors);
            warnings = warnings == null ? List.of() : List.copyOf(warnings);
        }

        public boolean passed() { return errors.isEmpty(); }

        public List<VerificationFailure> failures() { return errors; }

        public static VerificationResult allPassed() { return new VerificationResult(List.of(), List.of()); }

        public static VerificationResult withErrors(List<VerificationFailure> errors) {
            return new VerificationResult(List.copyOf(errors), List.of());
        }

        public static VerificationResult withWarnings(List<VerificationFailure> warnings) {
            return new VerificationResult(List.of(), List.copyOf(warnings));
        }

        public static VerificationResult of(List<VerificationFailure> errors,
                                              List<VerificationFailure> warnings) {
            return new VerificationResult(List.copyOf(errors), List.copyOf(warnings));
        }

        public static VerificationResult failed(List<VerificationFailure> f) {
            return withErrors(f);
        }
    }

    record VerificationFailure(String verifier, String message) {
        public VerificationFailure {
            Objects.requireNonNull(verifier, "verifier");
            Objects.requireNonNull(message, "message");
        }
    }
}
