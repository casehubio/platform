package io.casehub.platform.nlp;

import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TemplatePatternParserTest {

    @Test
    void parsesSimpleTemplate() {
        var fieldTypes = Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT");
        ParsedTemplate result = TemplatePatternParser.parse(
                "transfer-funds",
                "Transfer {amount} from {source} to {target}",
                fieldTypes);

        assertEquals("transfer-funds", result.canonical());
        assertEquals("Transfer {amount} from {source} to {target}", result.rawPattern());
        assertEquals(6, result.elements().size());
        assertInstanceOf(PatternElement.Literal.class, result.elements().get(0));
        assertInstanceOf(PatternElement.Slot.class, result.elements().get(1));
        assertEquals("amount", ((PatternElement.Slot) result.elements().get(1)).name());
        assertEquals(SlotType.MONEY, ((PatternElement.Slot) result.elements().get(1)).type());
    }

    @Test
    void parsesTemplateWithNoSlots() {
        ParsedTemplate result = TemplatePatternParser.parse(
                "greet", "hello world", Map.of());
        assertEquals(2, result.elements().size());
        assertInstanceOf(PatternElement.Literal.class, result.elements().get(0));
        assertInstanceOf(PatternElement.Literal.class, result.elements().get(1));
    }

    @Test
    void unknownSlotTypeDefaultsToAny() {
        var fieldTypes = Map.of("thing", "UNKNOWN_TYPE");
        ParsedTemplate result = TemplatePatternParser.parse(
                "test", "find {thing}", fieldTypes);
        assertEquals(SlotType.ANY, ((PatternElement.Slot) result.elements().get(1)).type());
    }

    @Test
    void missingFieldTypeDefaultsToAny() {
        ParsedTemplate result = TemplatePatternParser.parse(
                "test", "find {thing}", Map.of());
        assertEquals(SlotType.ANY, ((PatternElement.Slot) result.elements().get(1)).type());
    }

    @Test
    void countFixedWordsCountsOnlyLiterals() {
        var fieldTypes = Map.of("amount", "MONEY", "target", "TEXT");
        ParsedTemplate t = TemplatePatternParser.parse(
                "x", "Transfer {amount} to {target}", fieldTypes);
        assertEquals(2, TemplatePatternParser.countFixedWords(t.elements()));
    }

    @Test
    void adjacentUnconstrainedSlotsDetected() {
        var fieldTypes = Map.of("a", "TEXT", "b", "TEXT");
        ParsedTemplate t = TemplatePatternParser.parse(
                "x", "do {a} {b} now", fieldTypes);
        assertTrue(TemplatePatternParser.hasAdjacentUnconstrainedSlots(t.elements()));
    }

    @Test
    void adjacentConstrainedSlotsAllowed() {
        var fieldTypes = Map.of("amount", "MONEY", "name", "TEXT");
        ParsedTemplate t = TemplatePatternParser.parse(
                "x", "pay {amount} {name} now", fieldTypes);
        assertFalse(TemplatePatternParser.hasAdjacentUnconstrainedSlots(t.elements()));
    }

    @Test
    void slotsWithLiteralBetweenNotAdjacent() {
        var fieldTypes = Map.of("a", "TEXT", "b", "TEXT");
        ParsedTemplate t = TemplatePatternParser.parse(
                "x", "set {a} to {b}", fieldTypes);
        assertFalse(TemplatePatternParser.hasAdjacentUnconstrainedSlots(t.elements()));
    }

    @Test
    void trailingLiteralsAfterSlot() {
        var fieldTypes = Map.of("name", "TEXT");
        ParsedTemplate t = TemplatePatternParser.parse(
                "x", "hello {name} goodbye", fieldTypes);
        assertEquals(3, t.elements().size());
        assertInstanceOf(PatternElement.Literal.class, t.elements().get(0));
        assertInstanceOf(PatternElement.Slot.class, t.elements().get(1));
        assertInstanceOf(PatternElement.Literal.class, t.elements().get(2));
    }
}
