package io.casehub.rule.language;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConservationCheckTest {

    @Test
    void detectsDroppedForBeforeDuration() {
        var violations = ConservationCheck.check(
                "paid for 30 days", "paid 30 days");
        assertTrue(violations.stream().anyMatch(v -> v.contains("for") && v.contains("dropped")),
                "should detect dropped 'for' before duration");
    }

    @Test
    void detectsAddedForBeforeDuration() {
        var violations = ConservationCheck.check(
                "paid 30 days", "paid for 30 days");
        assertTrue(violations.stream().anyMatch(v -> v.contains("for") && v.contains("added")),
                "should detect added 'for' before duration");
    }

    @Test
    void noViolationWhenForPreserved() {
        var violations = ConservationCheck.check(
                "paid for 30 days", "paid for 30 days");
        assertTrue(violations.stream().noneMatch(v -> v.contains("for")),
                "no 'for' violation when preserved");
    }

    @Test
    void forWithoutDurationNotCritical() {
        var violations = ConservationCheck.check(
                "looking for the customer", "looking the customer");
        assertTrue(violations.stream().noneMatch(v -> v.contains("for") && v.contains("duration")),
                "'for' not before duration should not trigger aspect violation");
    }

    @Test
    void existingCriticalWordsStillDetected() {
        var violations = ConservationCheck.check(
                "the total is not over $10,000", "the total is over $10,000");
        assertTrue(violations.stream().anyMatch(v -> v.contains("'not'")),
                "should still detect dropped 'not'");
    }
}
