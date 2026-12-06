package io.casehub.rule.language.admission;

import io.casehub.rule.language.api.variation.BindingTemplate;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VariationParserTest {

    @Test
    void parseSimpleVariation() {
        var v = VariationParser.parse(
                "V-higher [*] GT: <property:property> is higher than <value>");
        assertEquals("V-higher", v.id());
        assertEquals("*", v.scope());
        assertEquals("GT", v.shapeId());
        assertEquals(5, v.pattern().size());
        assertInstanceOf(PatternElement.Slot.class, v.pattern().get(0));
        assertEquals("property", ((PatternElement.Slot) v.pattern().get(0)).name());
        assertEquals(SlotType.PROPERTY, ((PatternElement.Slot) v.pattern().get(0)).type());
        assertEquals(new PatternElement.Literal("is"), v.pattern().get(1));
        assertEquals(new PatternElement.Literal("higher"), v.pattern().get(2));
        assertEquals(new PatternElement.Literal("than"), v.pattern().get(3));
        assertInstanceOf(PatternElement.Slot.class, v.pattern().get(4));
        assertEquals(SlotType.ANY, ((PatternElement.Slot) v.pattern().get(4)).type());
        assertEquals(2, v.slots().size());
        assertNull(v.origin());
        assertTrue(v.bindings().isEmpty());
    }

    @Test
    void parseAlternatives() {
        var v = VariationParser.parse(
                "V-turns [billing] BECOMES: <thing:thing> (turns|goes) <value:state>");
        assertEquals(3, v.pattern().size());
        assertInstanceOf(PatternElement.Alternative.class, v.pattern().get(1));
        var alt = (PatternElement.Alternative) v.pattern().get(1);
        assertEquals(List.of(List.of("turns"), List.of("goes")), alt.options());
    }

    @Test
    void parseMultiWordAlternatives() {
        var v = VariationParser.parse(
                "V-test [*] GT: <property:property> (is over|exceeds|is more than) <value>");
        assertEquals(3, v.pattern().size());
        var alt = (PatternElement.Alternative) v.pattern().get(1);
        assertEquals(List.of(List.of("is", "over"), List.of("exceeds"), List.of("is", "more", "than")),
                alt.options());
    }

    @Test
    void parseOptional() {
        var v = VariationParser.parse(
                "V-well [billing] GE: <property:property> is [well] over <value:money>");
        var optionals = v.pattern().stream()
                .filter(e -> e instanceof PatternElement.Optional)
                .toList();
        assertEquals(1, optionals.size());
        assertEquals(List.of("well"), ((PatternElement.Optional) optionals.get(0)).words());
    }

    @Test
    void parseVerbForm() {
        var v = VariationParser.parse(
                "V-login [billing] EVENT_login_failure: a login attempt ~fail");
        assertInstanceOf(PatternElement.VerbForm.class, v.pattern().get(3));
        assertEquals("fail", ((PatternElement.VerbForm) v.pattern().get(3)).base());
    }

    @Test
    void parseBindings() {
        var v = VariationParser.parse(
                "V-age [people] EQ: <person:thing> is <n:number> years old => property = <person>'s age ; value = <n>");
        assertTrue(v.bindings().containsKey("property"));
        assertTrue(v.bindings().containsKey("value"));
        var propBinding = v.bindings().get("property");
        assertEquals(3, propBinding.elements().size());
        assertInstanceOf(BindingTemplate.TemplateElement.SlotRef.class, propBinding.elements().get(0));
        assertEquals("person", ((BindingTemplate.TemplateElement.SlotRef) propBinding.elements().get(0)).name());
        assertInstanceOf(BindingTemplate.TemplateElement.Possessive.class, propBinding.elements().get(1));
        assertInstanceOf(BindingTemplate.TemplateElement.FixedWord.class, propBinding.elements().get(2));
        assertEquals("age", ((BindingTemplate.TemplateElement.FixedWord) propBinding.elements().get(2)).word());

        var valBinding = v.bindings().get("value");
        assertEquals(1, valBinding.elements().size());
        assertEquals("n", ((BindingTemplate.TemplateElement.SlotRef) valBinding.elements().get(0)).name());
    }

    @Test
    void parseWithOrigin() {
        var v = VariationParser.parse(
                "P-lower [billing] LT: <property:property> is lower than <value>\n    origin: the invoice's total is lower than $100");
        assertEquals("the invoice's total is lower than $100", v.origin());
    }

    @Test
    void parseUntypedSlotDefaultsToAny() {
        var v = VariationParser.parse("V-test [*] GT: <property:property> is over <value>");
        var valueSlot = (PatternElement.Slot) v.pattern().get(3);
        assertEquals(SlotType.ANY, valueSlot.type());
    }

    @Test
    void parseScopedToOneModel() {
        var v = VariationParser.parse("V-test [travel] GT: <property:property> is over <value>");
        assertEquals("travel", v.scope());
    }

    @Test
    void slotsCollectedFromPattern() {
        var v = VariationParser.parse(
                "V-age [people] EQ: <person:thing> is <n:number> years old => property = <person>'s age ; value = <n>");
        assertEquals(2, v.slots().size());
        assertEquals("person", v.slots().get(0).name());
        assertEquals(SlotType.THING, v.slots().get(0).type());
        assertEquals("n", v.slots().get(1).name());
        assertEquals(SlotType.NUMBER, v.slots().get(1).type());
    }
}
