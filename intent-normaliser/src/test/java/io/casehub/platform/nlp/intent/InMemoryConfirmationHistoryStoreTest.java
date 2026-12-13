package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.ConfirmationDecision;
import io.casehub.platform.api.nlp.ConfirmationRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryConfirmationHistoryStoreTest {

    private InMemoryConfirmationHistoryStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryConfirmationHistoryStore();
    }

    @Test
    void emptyStoreReturnsZeroCounts() {
        assertThat(store.confirmationCount("alice", "check-balance", "banking")).isZero();
        assertThat(store.rejectionCount("alice", "check-balance", "banking")).isZero();
    }

    @Test
    void emptyStoreReturnsEmptyDecisions() {
        assertThat(store.lastDecisions("alice", "check-balance", "banking", 5)).isEmpty();
    }

    @Test
    void recordsConfirmation() {
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, Instant.now()));

        assertThat(store.confirmationCount("alice", "check-balance", "banking")).isEqualTo(1);
        assertThat(store.rejectionCount("alice", "check-balance", "banking")).isZero();
    }

    @Test
    void recordsRejection() {
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.REJECTED, Instant.now()));

        assertThat(store.confirmationCount("alice", "check-balance", "banking")).isZero();
        assertThat(store.rejectionCount("alice", "check-balance", "banking")).isEqualTo(1);
    }

    @Test
    void countsMixedDecisions() {
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, Instant.now()));
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, Instant.now()));
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.REJECTED, Instant.now()));

        assertThat(store.confirmationCount("alice", "check-balance", "banking")).isEqualTo(2);
        assertThat(store.rejectionCount("alice", "check-balance", "banking")).isEqualTo(1);
    }

    @Test
    void principalsAreIsolated() {
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, Instant.now()));
        store.record(new ConfirmationRecord("bob", "check-balance", "banking",
                ConfirmationDecision.REJECTED, Instant.now()));

        assertThat(store.confirmationCount("alice", "check-balance", "banking")).isEqualTo(1);
        assertThat(store.rejectionCount("alice", "check-balance", "banking")).isZero();
        assertThat(store.confirmationCount("bob", "check-balance", "banking")).isZero();
        assertThat(store.rejectionCount("bob", "check-balance", "banking")).isEqualTo(1);
    }

    @Test
    void intentsAreIsolated() {
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, Instant.now()));
        store.record(new ConfirmationRecord("alice", "transfer-funds", "banking",
                ConfirmationDecision.REJECTED, Instant.now()));

        assertThat(store.confirmationCount("alice", "check-balance", "banking")).isEqualTo(1);
        assertThat(store.confirmationCount("alice", "transfer-funds", "banking")).isZero();
    }

    @Test
    void namespacesAreIsolated() {
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, Instant.now()));

        assertThat(store.confirmationCount("alice", "check-balance", "banking")).isEqualTo(1);
        assertThat(store.confirmationCount("alice", "check-balance", "retail")).isZero();
    }

    @Test
    void lastDecisionsReturnsInInsertionOrder() {
        Instant t1 = Instant.parse("2026-01-01T00:00:00Z");
        Instant t2 = Instant.parse("2026-01-02T00:00:00Z");
        Instant t3 = Instant.parse("2026-01-03T00:00:00Z");

        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, t1));
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.REJECTED, t2));
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, t3));

        List<ConfirmationRecord> last2 = store.lastDecisions("alice", "check-balance", "banking", 2);
        assertThat(last2).hasSize(2);
        assertThat(last2.get(0).timestamp()).isEqualTo(t2);
        assertThat(last2.get(1).timestamp()).isEqualTo(t3);
    }

    @Test
    void lastDecisionsReturnsAllWhenCountExceedsSize() {
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, Instant.now()));

        List<ConfirmationRecord> all = store.lastDecisions("alice", "check-balance", "banking", 10);
        assertThat(all).hasSize(1);
    }

    @Test
    void lastDecisionsWithZeroCountReturnsEmpty() {
        store.record(new ConfirmationRecord("alice", "check-balance", "banking",
                ConfirmationDecision.CONFIRMED, Instant.now()));

        assertThat(store.lastDecisions("alice", "check-balance", "banking", 0)).isEmpty();
    }

    @Test
    void lastDecisionsWithNegativeCountThrows() {
        assertThatThrownBy(() -> store.lastDecisions("alice", "check-balance", "banking", -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void recordNullThrows() {
        assertThatThrownBy(() -> store.record(null))
                .isInstanceOf(NullPointerException.class);
    }
}
