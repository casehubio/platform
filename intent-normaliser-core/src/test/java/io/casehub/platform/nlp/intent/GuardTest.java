package io.casehub.platform.nlp.intent;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GuardTest {

    @Test
    void rejectsNegativeDependsOnClause() {
        assertThatThrownBy(() -> new Guard(-1, "{balance} >= 500"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNullGuardText() {
        assertThatThrownBy(() -> new Guard(0, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void acceptsValidConstruction() {
        var guard = new Guard(0, "{balance} >= 500");
        assertThat(guard.dependsOnClause()).isEqualTo(0);
        assertThat(guard.guardText()).isEqualTo("{balance} >= 500");
    }

    @Test
    void clauseDecisionWithNullGuardIsBackwardCompatible() {
        var decision = new ReflexDecision.ClauseDecision("check balance",
                new ReflexDecision.Fallthrough());
        assertThat(decision.guard()).isNull();
        assertThat(decision.clauseText()).isEqualTo("check balance");
    }

    @Test
    void clauseDecisionCarriesGuard() {
        var guard = new Guard(0, "{balance} >= 500");
        var decision = new ReflexDecision.ClauseDecision("transfer $500",
                new ReflexDecision.Fallthrough(), guard);
        assertThat(decision.guard()).isEqualTo(guard);
    }
}
