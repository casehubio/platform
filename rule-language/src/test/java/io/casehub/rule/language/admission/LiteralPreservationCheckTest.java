package io.casehub.rule.language.admission;

import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.LexiconBuilder;
import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.BindingTemplate;
import io.casehub.rule.language.api.variation.BindingTemplate.TemplateElement;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LiteralPreservationCheckTest {

    private static final ModelDescriptor model =
            new ReflectionModelProvider().build("billing", Customer.class);
    private static final Lexicon lexicon = LexiconBuilder.build(model);

    @Test
    void refusesDroppedPropertyWord() {
        // W2-like: pattern has "status" (an enum value / property word) but
        // binding maps to a different property, dropping "status"
        var v = new Variation("test-w2", "billing", "EQ",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("has"),
                        new PatternElement.Literal("no"),
                        new PatternElement.Literal("status"),
                        new PatternElement.Literal("of"),
                        new PatternElement.Slot("val", SlotType.STATE)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("val", SlotType.STATE)
                ),
                Map.of("property", new BindingTemplate(List.of(
                        new TemplateElement.SlotRef("thing")
                )), "value", new BindingTemplate(List.of(
                        new TemplateElement.SlotRef("val")
                ))),
                "the customer has no status of overdue"
        );
        var result = LiteralPreservationCheck.check(v, lexicon, model);
        assertTrue(result.isPresent(), "should refuse: 'status' is a property phrase not in binding");
        assertEquals("g", result.get().checkId());
    }

    @Test
    void keepsWordThatNamesAType() {
        // "customer" in pattern — Customer is a type in the model, and it
        // names the type itself. This is allowed even if not in the binding.
        var v = new Variation("test-ok", "billing", "HAS",
                List.of(
                        new PatternElement.Slot("owner", SlotType.THING),
                        new PatternElement.Literal("has"),
                        new PatternElement.Literal("a"),
                        new PatternElement.Literal("customer")
                ),
                List.of(new Variation.SlotDefinition("owner", SlotType.THING)),
                Map.of("thing", new BindingTemplate(List.of(
                        new TemplateElement.SlotRef("owner")
                ))),
                null
        );
        var result = LiteralPreservationCheck.check(v, lexicon, model);
        assertTrue(result.isEmpty());
    }

    @Test
    void passesWhenNoBindings() {
        var v = new Variation("test-no-bind", "*", "GT",
                List.of(
                        new PatternElement.Slot("property", SlotType.PROPERTY),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("higher"),
                        new PatternElement.Literal("than"),
                        new PatternElement.Slot("value", SlotType.ANY)
                ),
                List.of(
                        new Variation.SlotDefinition("property", SlotType.PROPERTY),
                        new Variation.SlotDefinition("value", SlotType.ANY)
                ),
                Map.of(),
                null
        );
        var result = LiteralPreservationCheck.check(v, lexicon, model);
        assertTrue(result.isEmpty());
    }

    @Test
    void passesWhenLexiconWordInBinding() {
        // "invoice" is a type word AND appears in the binding — passes
        var v = new Variation("test-preserved", "billing", "HAS",
                List.of(
                        new PatternElement.Slot("owner", SlotType.THING),
                        new PatternElement.Literal("has"),
                        new PatternElement.Literal("an"),
                        new PatternElement.Literal("invoice")
                ),
                List.of(new Variation.SlotDefinition("owner", SlotType.THING)),
                Map.of("thing", new BindingTemplate(List.of(
                        new TemplateElement.FixedWord("an"),
                        new TemplateElement.FixedWord("invoice")
                ))),
                null
        );
        var result = LiteralPreservationCheck.check(v, lexicon, model);
        assertTrue(result.isEmpty());
    }

    @Test
    void checksAlternativeWordsAlso() {
        // A model word inside an alternative group should be checked
        var v = new Variation("test-alt", "billing", "BECOMES",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Alternative(List.of(
                                List.of("invoice"), List.of("payment")
                        )),
                        new PatternElement.Slot("val", SlotType.STATE)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("val", SlotType.STATE)
                ),
                Map.of("thing", new BindingTemplate(List.of(
                        new TemplateElement.SlotRef("thing")
                ))),
                null
        );
        var result = LiteralPreservationCheck.check(v, lexicon, model);
        // "invoice" and "payment" are type words, not in the binding
        // But they name types → allowed
        assertTrue(result.isEmpty());
    }
}
