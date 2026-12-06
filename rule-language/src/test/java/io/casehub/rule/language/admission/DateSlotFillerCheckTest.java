package io.casehub.rule.language.admission;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DateSlotFillerCheckTest {

    static ModelDescriptor billing;

    @BeforeAll
    static void setUp() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
    }

    @Test
    void refusesIndefiniteThingInDateSlot() {
        // "a invoice" filling a DATE slot → refuse
        var v = new Variation("test-d-refuse", "billing", "AFTER",
                List.of(
                        new PatternElement.Slot("date", SlotType.DATE),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("after"),
                        new PatternElement.Literal("today")
                ),
                List.of(
                        new Variation.SlotDefinition("date", SlotType.DATE)
                ),
                Map.of(),
                "a invoice is after today"
        );

        var result = DateSlotFillerCheck.check(v, billing);
        assertTrue(result.isPresent(), "should refuse indefinite thing in DATE slot");
        assertEquals("d", result.get().checkId());
    }

    @Test
    void passesDefiniteThingInDateSlot() {
        // "the invoice due date" filling a DATE slot → pass
        var v = new Variation("test-d-definite", "billing", "AFTER",
                List.of(
                        new PatternElement.Slot("date", SlotType.DATE),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("after"),
                        new PatternElement.Literal("today")
                ),
                List.of(
                        new Variation.SlotDefinition("date", SlotType.DATE)
                ),
                Map.of(),
                "the invoice due date is after today"
        );

        var result = DateSlotFillerCheck.check(v, billing);
        assertTrue(result.isEmpty(), "definite thing in DATE slot should pass");
    }

    @Test
    void passesDatePropertyPhraseInDateSlot() {
        // "the last payment date" filling a DATE slot → pass
        var v = new Variation("test-d-prop", "billing", "AFTER",
                List.of(
                        new PatternElement.Slot("date", SlotType.DATE),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("after"),
                        new PatternElement.Literal("today")
                ),
                List.of(
                        new Variation.SlotDefinition("date", SlotType.DATE)
                ),
                Map.of(),
                "the last payment date is after today"
        );

        var result = DateSlotFillerCheck.check(v, billing);
        assertTrue(result.isEmpty(), "date property phrase should pass");
    }

    @Test
    void passesWhenNoDateSlots() {
        var v = new Variation("test-d-noslot", "billing", "GT",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("total"),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("over"),
                        new PatternElement.Slot("value", SlotType.MONEY)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("value", SlotType.MONEY)
                ),
                Map.of(),
                "the invoice total is over $10,000"
        );

        var result = DateSlotFillerCheck.check(v, billing);
        assertTrue(result.isEmpty(), "no DATE slots → pass");
    }

    @Test
    void passesWhenOriginIsNull() {
        var v = new Variation("test-d-null", "billing", "AFTER",
                List.of(
                        new PatternElement.Slot("date", SlotType.DATE),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("after"),
                        new PatternElement.Literal("today")
                ),
                List.of(
                        new Variation.SlotDefinition("date", SlotType.DATE)
                ),
                Map.of(),
                null
        );

        var result = DateSlotFillerCheck.check(v, billing);
        assertTrue(result.isEmpty(), "null origin → pass");
    }

    @Test
    void refusesAnBeforeVowelType() {
        // "an invoice" (indefinite with 'an') in DATE slot → refuse
        var v = new Variation("test-d-an", "billing", "AFTER",
                List.of(
                        new PatternElement.Slot("date", SlotType.DATE),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("after"),
                        new PatternElement.Literal("today")
                ),
                List.of(
                        new Variation.SlotDefinition("date", SlotType.DATE)
                ),
                Map.of(),
                "an invoice is after today"
        );

        var result = DateSlotFillerCheck.check(v, billing);
        assertTrue(result.isPresent(), "should refuse 'an invoice' in DATE slot");
        assertEquals("d", result.get().checkId());
    }
}
