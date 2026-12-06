package io.casehub.rule.language.admission;

import io.casehub.rule.language.api.variation.BindingTemplate;
import io.casehub.rule.language.api.variation.BindingTemplate.TemplateElement;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NoInventedWordsCheckTest {

    @Test
    void refusesInventedPronoun() {
        // W3: binding invents "his" which is not in the pattern
        var v = new Variation("test-w3", "people", "EQ",
                List.of(
                        new PatternElement.Literal("is"),
                        new PatternElement.Slot("n", SlotType.NUMBER),
                        new PatternElement.Alternative(List.of(
                                List.of("cm"), List.of("centimetres"), List.of("inches"))),
                        new PatternElement.Literal("tall")
                ),
                List.of(new Variation.SlotDefinition("n", SlotType.NUMBER)),
                Map.of("property", new BindingTemplate(List.of(
                        new TemplateElement.FixedWord("his"),
                        new TemplateElement.FixedWord("height")
                )), "value", new BindingTemplate(List.of(
                        new TemplateElement.SlotRef("n")
                ))),
                "The dog is white and is 40 cm tall."
        );
        var result = NoInventedWordsCheck.check(v);
        assertTrue(result.isPresent(), "should refuse: 'his' is invented");
        assertEquals("i", result.get().checkId());
    }

    @Test
    void keepsWhenPronounIsInPattern() {
        var v = new Variation("test-ok", "people", "EQ",
                List.of(
                        new PatternElement.Literal("his"),
                        new PatternElement.Slot("prop", SlotType.PROPERTY),
                        new PatternElement.Literal("is"),
                        new PatternElement.Slot("val", SlotType.ANY)
                ),
                List.of(
                        new Variation.SlotDefinition("prop", SlotType.PROPERTY),
                        new Variation.SlotDefinition("val", SlotType.ANY)
                ),
                Map.of("property", new BindingTemplate(List.of(
                        new TemplateElement.FixedWord("his"),
                        new TemplateElement.SlotRef("prop")
                )), "value", new BindingTemplate(List.of(
                        new TemplateElement.SlotRef("val")
                ))),
                null
        );
        var result = NoInventedWordsCheck.check(v);
        assertTrue(result.isEmpty());
    }

    @Test
    void refusesChangedArticle() {
        // Pattern has "a", binding has "the"
        var v = new Variation("test-art", "billing", "HAS",
                List.of(
                        new PatternElement.Slot("owner", SlotType.THING),
                        new PatternElement.Literal("has"),
                        new PatternElement.Literal("a"),
                        new PatternElement.Slot("thing", SlotType.THING)
                ),
                List.of(
                        new Variation.SlotDefinition("owner", SlotType.THING),
                        new Variation.SlotDefinition("thing", SlotType.THING)
                ),
                Map.of("thing", new BindingTemplate(List.of(
                        new TemplateElement.FixedWord("the"),
                        new TemplateElement.SlotRef("thing")
                ))),
                null
        );
        var result = NoInventedWordsCheck.check(v);
        assertTrue(result.isPresent(), "should refuse: 'the' is not in pattern (only 'a')");
        assertEquals("i", result.get().checkId());
    }

    @Test
    void passesWhenNoBindings() {
        var v = new Variation("test-no", "*", "GT",
                List.of(
                        new PatternElement.Slot("prop", SlotType.PROPERTY),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("over"),
                        new PatternElement.Slot("val", SlotType.ANY)
                ),
                List.of(
                        new Variation.SlotDefinition("prop", SlotType.PROPERTY),
                        new Variation.SlotDefinition("val", SlotType.ANY)
                ),
                Map.of(),
                null
        );
        var result = NoInventedWordsCheck.check(v);
        assertTrue(result.isEmpty());
    }

    @Test
    void allowsFixedPropertyWords() {
        // "age" is a property word, not a pronoun/article — allowed even if not in pattern
        var v = new Variation("test-prop", "people", "EQ",
                List.of(
                        new PatternElement.Slot("person", SlotType.THING),
                        new PatternElement.Literal("is"),
                        new PatternElement.Slot("n", SlotType.NUMBER),
                        new PatternElement.Literal("years"),
                        new PatternElement.Literal("old")
                ),
                List.of(
                        new Variation.SlotDefinition("person", SlotType.THING),
                        new Variation.SlotDefinition("n", SlotType.NUMBER)
                ),
                Map.of("property", new BindingTemplate(List.of(
                        new TemplateElement.SlotRef("person"),
                        new TemplateElement.Possessive(),
                        new TemplateElement.FixedWord("age")
                )), "value", new BindingTemplate(List.of(
                        new TemplateElement.SlotRef("n")
                ))),
                "Mark is 51 years old"
        );
        var result = NoInventedWordsCheck.check(v);
        assertTrue(result.isEmpty(), "property word 'age' in binding is allowed");
    }

    @Test
    void pronounInAlternativeIsAllowed() {
        var v = new Variation("test-alt-pron", "people", "EQ",
                List.of(
                        new PatternElement.Alternative(List.of(
                                List.of("his"), List.of("her"))),
                        new PatternElement.Slot("prop", SlotType.PROPERTY),
                        new PatternElement.Literal("is"),
                        new PatternElement.Slot("val", SlotType.ANY)
                ),
                List.of(
                        new Variation.SlotDefinition("prop", SlotType.PROPERTY),
                        new Variation.SlotDefinition("val", SlotType.ANY)
                ),
                Map.of("property", new BindingTemplate(List.of(
                        new TemplateElement.FixedWord("his"),
                        new TemplateElement.SlotRef("prop")
                ))),
                null
        );
        var result = NoInventedWordsCheck.check(v);
        assertTrue(result.isEmpty(), "'his' is in an alternative — allowed");
    }
}
