package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;
import io.casehub.platform.api.nlp.ConfidenceScore;
import io.casehub.platform.api.nlp.IntentFeedback;
import io.casehub.platform.api.nlp.IntentNormaliser;
import io.casehub.platform.api.nlp.IntentResolution;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AutoPromotingIntentNormaliserTest {

    @Test
    void autoExecuteResolutionIsAutoPromoted() {
        var resolved = new IntentResolution.Resolved(
                new AtomicIntent("check-balance", "banking", Set.of()),
                ConfidenceScore.of(0.97),
                Map.of());
        var recorder = new RecordingFeedback();
        var decorator = decorator((text, ns) -> resolved, recorder, true,
                ConfidenceScore.ConfidenceBand.AUTO_EXECUTE);

        IntentResolution result = decorator.resolve("check my balance", "banking");

        assertThat(result).isSameAs(resolved);
        assertThat(recorder.confirmations).hasSize(1);
        assertThat(recorder.confirmations.get(0).originalText).isEqualTo("check my balance");
    }

    @Test
    void confirmBandResolutionNotPromotedWhenMinBandIsAutoExecute() {
        var resolved = new IntentResolution.Resolved(
                new AtomicIntent("transfer", "banking", Set.of()),
                ConfidenceScore.of(0.85),
                Map.of());
        var recorder = new RecordingFeedback();
        var decorator = decorator((text, ns) -> resolved, recorder, true,
                ConfidenceScore.ConfidenceBand.AUTO_EXECUTE);

        decorator.resolve("move money", "banking");

        assertThat(recorder.confirmations).isEmpty();
    }

    @Test
    void confirmBandResolutionPromotedWhenMinBandIsConfirm() {
        var resolved = new IntentResolution.Resolved(
                new AtomicIntent("transfer", "banking", Set.of()),
                ConfidenceScore.of(0.85),
                Map.of());
        var recorder = new RecordingFeedback();
        var decorator = decorator((text, ns) -> resolved, recorder, true,
                ConfidenceScore.ConfidenceBand.CONFIRM);

        decorator.resolve("move money", "banking");

        assertThat(recorder.confirmations).hasSize(1);
    }

    @Test
    void disabledDoesNotPromote() {
        var resolved = new IntentResolution.Resolved(
                new AtomicIntent("check-balance", "banking", Set.of()),
                ConfidenceScore.of(0.97),
                Map.of());
        var recorder = new RecordingFeedback();
        var decorator = decorator((text, ns) -> resolved, recorder, false,
                ConfidenceScore.ConfidenceBand.AUTO_EXECUTE);

        decorator.resolve("check my balance", "banking");

        assertThat(recorder.confirmations).isEmpty();
    }

    @Test
    void unresolvedIsNotPromoted() {
        var recorder = new RecordingFeedback();
        var decorator = decorator(
                (text, ns) -> new IntentResolution.Unresolved(text),
                recorder, true, ConfidenceScore.ConfidenceBand.AUTO_EXECUTE);

        decorator.resolve("gibberish", "banking");

        assertThat(recorder.confirmations).isEmpty();
    }

    @Test
    void resolutionIsReturnedUnchanged() {
        var resolved = new IntentResolution.Resolved(
                new AtomicIntent("check-balance", "banking", Set.of()),
                ConfidenceScore.of(0.97),
                Map.of("accountId", "123"));
        var decorator = decorator((text, ns) -> resolved, new RecordingFeedback(), true,
                ConfidenceScore.ConfidenceBand.AUTO_EXECUTE);

        IntentResolution result = decorator.resolve("check balance 123", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
        var r = (IntentResolution.Resolved) result;
        assertThat(r.extractedFields()).containsEntry("accountId", "123");
    }


    @Test
    void autoConfirmsComposedWhenAllResolvedAndAutoExecute() {
        var intent1 = new AtomicIntent("a", "ns", Set.of());
        var intent2 = new AtomicIntent("b", "ns", Set.of());
        var r1      = new IntentResolution.Resolved(intent1, ConfidenceScore.of(0.99), Map.of());
        var r2      = new IntentResolution.Resolved(intent2, ConfidenceScore.of(0.98), Map.of());
        var composed = new IntentResolution.Composed(
                List.of(new io.casehub.platform.api.nlp.ClauseResolution("do a", r1),
                        new io.casehub.platform.api.nlp.ClauseResolution("do b", r2)),
                io.casehub.platform.api.nlp.CompositionMode.UNORDERED);

        var recorder = new RecordingFeedback();
        var decorator = decorator((text, ns) -> composed, recorder, true,
                                  ConfidenceScore.ConfidenceBand.AUTO_EXECUTE);

        decorator.resolve("do a and do b", "ns");
        assertThat(recorder.confirmations).hasSize(2);
        assertThat(recorder.confirmations.get(0).originalText()).isEqualTo("do a");
        assertThat(recorder.confirmations.get(1).originalText()).isEqualTo("do b");
    }

    @Test
    void doesNotConfirmComposedWhenClauseUnresolved() {
        var intent = new AtomicIntent("a", "ns", Set.of());
        var r      = new IntentResolution.Resolved(intent, ConfidenceScore.of(0.99), Map.of());
        var composed = new IntentResolution.Composed(
                List.of(new io.casehub.platform.api.nlp.ClauseResolution("do a", r),
                        new io.casehub.platform.api.nlp.ClauseResolution("do x",
                                                                         new IntentResolution.Unresolved("do x"))),
                io.casehub.platform.api.nlp.CompositionMode.UNORDERED);

        var recorder = new RecordingFeedback();
        var decorator = decorator((text, ns) -> composed, recorder, true,
                                  ConfidenceScore.ConfidenceBand.AUTO_EXECUTE);

        decorator.resolve("do a and do x", "ns");
        assertThat(recorder.confirmations).isEmpty();
    }


    private static AutoPromotingIntentNormaliser decorator(
            IntentNormaliser delegate, IntentFeedback feedback,
            boolean enabled, ConfidenceScore.ConfidenceBand minBand) {
        return new AutoPromotingIntentNormaliser(delegate, feedback, enabled, minBand);
    }

    private static class RecordingFeedback implements IntentFeedback {
        final List<Confirmation> confirmations = new ArrayList<>();

        @Override
        public void confirm(IntentResolution.Resolved resolved, String originalText) {
            confirmations.add(new Confirmation(resolved, originalText));
        }

        record Confirmation(IntentResolution.Resolved resolved, String originalText) {}
    }
}
