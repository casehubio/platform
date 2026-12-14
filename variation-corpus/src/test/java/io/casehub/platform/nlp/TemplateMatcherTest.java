package io.casehub.platform.nlp;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TemplateMatcherTest {

    @Test
    void matchesSimpleTemplate() {
        var template = TemplatePatternParser.parse("transfer-funds",
                "Transfer {amount} from {source} to {target}",
                Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));
        var result = TemplateMatcher.match("Transfer £100 from savings to current", template);
        assertTrue(result.isPresent());
        assertEquals("£100", result.get().get("amount"));
        assertEquals("savings", result.get().get("source"));
        assertEquals("current", result.get().get("target"));
    }

    @Test
    void matchesMultiWordSlotValues() {
        var template = TemplatePatternParser.parse("transfer-funds",
                "Transfer {amount} from {source} to {target}",
                Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));
        var result = TemplateMatcher.match(
                "Transfer £100 from savings account to current account", template);
        assertTrue(result.isPresent());
        assertEquals("savings account", result.get().get("source"));
        assertEquals("current account", result.get().get("target"));
    }

    @Test
    void rejectsWrongLiteral() {
        var template = TemplatePatternParser.parse("transfer-funds",
                "Transfer {amount} from {source} to {target}",
                Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));
        var result = TemplateMatcher.match("Send £100 from savings to current", template);
        assertFalse(result.isPresent());
    }

    @Test
    void caseInsensitiveLiteralMatching() {
        var template = TemplatePatternParser.parse("transfer-funds",
                "Transfer {amount} to {target}",
                Map.of("amount", "MONEY", "target", "TEXT"));
        var result = TemplateMatcher.match("transfer £50 to savings", template);
        assertTrue(result.isPresent());
    }

    @Test
    void rejectsInvalidSlotType() {
        var template = TemplatePatternParser.parse("transfer-funds",
                "Transfer {amount} to {target}",
                Map.of("amount", "MONEY", "target", "TEXT"));
        var result = TemplateMatcher.match("Transfer the to HR", template);
        assertFalse(result.isPresent());
    }

    @Test
    void lastSlotConsumesRemainingTokens() {
        var template = TemplatePatternParser.parse("transfer-funds",
                "Transfer {amount} to {target}",
                Map.of("amount", "MONEY", "target", "TEXT"));
        var result = TemplateMatcher.match("Transfer £50 to savings please", template);
        assertTrue(result.isPresent());
        assertEquals("savings please", result.get().get("target"));
    }

    @Test
    void rejectsExtraTokensAfterTrailingLiteral() {
        var template = TemplatePatternParser.parse("set-alarm",
                "Set alarm for {count} minutes",
                Map.of("count", "NUMBER"));
        var result = TemplateMatcher.match("Set alarm for 30 minutes now", template);
        assertFalse(result.isPresent());
    }

    @Test
    void rejectsMissingTokens() {
        var template = TemplatePatternParser.parse("transfer-funds",
                "Transfer {amount} from {source} to {target}",
                Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));
        var result = TemplateMatcher.match("Transfer £50", template);
        assertFalse(result.isPresent());
    }

    @Test
    void matchesWithNumberSlot() {
        var template = TemplatePatternParser.parse("set-alarm",
                "Set alarm for {count} minutes",
                Map.of("count", "NUMBER"));
        var result = TemplateMatcher.match("Set alarm for 30 minutes", template);
        assertTrue(result.isPresent());
        assertEquals("30", result.get().get("count"));
    }

    @Test
    void rejectsNonNumberForNumberSlot() {
        var template = TemplatePatternParser.parse("set-alarm",
                "Set alarm for {count} minutes",
                Map.of("count", "NUMBER"));
        var result = TemplateMatcher.match("Set alarm for many minutes", template);
        assertFalse(result.isPresent());
    }
}
