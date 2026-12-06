package io.casehub.rule.language.api.variation;

import java.util.List;
import java.util.Objects;

public sealed interface AdmissionCheckResult {

    record Admitted() implements AdmissionCheckResult {}

    record Refused(String checkId, String reason, List<String> details) implements AdmissionCheckResult {
        public Refused {
            Objects.requireNonNull(checkId);
            Objects.requireNonNull(reason);
            details = details == null ? List.of() : List.copyOf(details);
        }
    }
}
