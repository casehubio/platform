package io.casehub.rule.language.api.variation;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VariationTest {

    @Test
    void slotTypeValues() {
        assertEquals(11, SlotType.values().length);
        assertEquals(SlotType.THING, SlotType.valueOf("THING"));
        assertEquals(SlotType.DATE, SlotType.valueOf("DATE"));
    }

    @Test
    void variationRecordConstruction() {
        var pattern = List.<PatternElement>of(
                new PatternElement.Slot("property", SlotType.PROPERTY),
                new PatternElement.Literal("is"),
                new PatternElement.Literal("higher"),
                new PatternElement.Literal("than"),
                new PatternElement.Slot("value", SlotType.ANY)
        );
        var slots = List.of(
                new Variation.SlotDefinition("property", SlotType.PROPERTY),
                new Variation.SlotDefinition("value", SlotType.ANY)
        );
        var v = new Variation("V-higher", "*", "GT", pattern, slots, Map.of(), null);
        assertEquals("V-higher", v.id());
        assertEquals("*", v.scope());
        assertEquals("GT", v.shapeId());
        assertEquals(5, v.pattern().size());
        assertEquals(2, v.slots().size());
        assertNull(v.origin());
    }

    @Test
    void variationWithBindings() {
        var pattern = List.<PatternElement>of(
                new PatternElement.Slot("person", SlotType.THING),
                new PatternElement.Literal("is"),
                new PatternElement.Slot("n", SlotType.NUMBER),
                new PatternElement.Literal("years"),
                new PatternElement.Literal("old")
        );
        var slots = List.of(
                new Variation.SlotDefinition("person", SlotType.THING),
                new Variation.SlotDefinition("n", SlotType.NUMBER)
        );
        var bindings = Map.of(
                "property", new BindingTemplate(List.of(
                        new BindingTemplate.TemplateElement.SlotRef("person"),
                        new BindingTemplate.TemplateElement.Possessive(),
                        new BindingTemplate.TemplateElement.FixedWord("age")
                )),
                "value", new BindingTemplate(List.of(
                        new BindingTemplate.TemplateElement.SlotRef("n")
                ))
        );
        var v = new Variation("V-age", "people", "EQ", pattern, slots, bindings,
                "Mark is 51 years old");
        assertEquals(2, v.bindings().size());
        assertEquals(3, v.bindings().get("property").elements().size());
        assertEquals("Mark is 51 years old", v.origin());
    }

    @Test
    void patternElementTypes() {
        assertInstanceOf(PatternElement.class, new PatternElement.Literal("over"));
        assertInstanceOf(PatternElement.class, new PatternElement.Slot("x", SlotType.ANY));
        assertInstanceOf(PatternElement.class,
                new PatternElement.Alternative(List.of(List.of("turns"), List.of("goes"))));
        assertInstanceOf(PatternElement.class, new PatternElement.Optional(List.of("well")));
        assertInstanceOf(PatternElement.class, new PatternElement.VerbForm("fail"));
    }

    @Test
    void admissionCheckResultSealed() {
        AdmissionCheckResult admitted = new AdmissionCheckResult.Admitted();
        AdmissionCheckResult refused = new AdmissionCheckResult.Refused(
                "g", "literal not preserved", List.of("passenger"));
        assertInstanceOf(AdmissionCheckResult.Admitted.class, admitted);
        assertInstanceOf(AdmissionCheckResult.Refused.class, refused);
        var r = (AdmissionCheckResult.Refused) refused;
        assertEquals("g", r.checkId());
        assertEquals(1, r.details().size());
        assertEquals("passenger", r.details().get(0));
    }

    @Test
    void collectionsAreImmutable() {
        var pattern = new ArrayList<PatternElement>();
        pattern.add(new PatternElement.Literal("test"));
        var v = new Variation("id", "*", "GT", pattern, List.of(), Map.of(), null);
        pattern.add(new PatternElement.Literal("mutant"));
        assertEquals(1, v.pattern().size());
    }
}
