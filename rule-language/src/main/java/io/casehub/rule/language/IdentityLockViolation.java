package io.casehub.rule.language;

import java.util.List;

public final class IdentityLockViolation extends Exception {

    private final List<String> violations;

    public IdentityLockViolation(List<String> violations) {
        super("Identity lock violations:\n" + String.join("\n", violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> violations() { return violations; }
}
