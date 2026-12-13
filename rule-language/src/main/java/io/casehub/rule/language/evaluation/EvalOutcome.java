package io.casehub.rule.language.evaluation;

public sealed interface EvalOutcome {

    enum Fires implements EvalOutcome { INSTANCE }
    enum DoesNotFire implements EvalOutcome { INSTANCE }
    record Unsupported(String reason) implements EvalOutcome {}

    default boolean fires() { return this == Fires.INSTANCE; }
    default boolean doesNotFire() { return this == DoesNotFire.INSTANCE; }
}
