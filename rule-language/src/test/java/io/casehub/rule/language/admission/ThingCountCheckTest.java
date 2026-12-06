package io.casehub.rule.language.admission;

import io.casehub.rule.language.api.EnumValueId;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.variation.PatternElement;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ThingCountCheckTest {

    private static final TypeId CUSTOMER = new TypeId("billing", "Customer");
    private static final TypeId INVOICE = new TypeId("billing", "Invoice");
    private static final TypeId PET = new TypeId("people", "Pet");

    @Test
    void refusesWhenMoreSlotsThanThings() {
        // W6: pattern has 2 thing slots (owner + thing) but tree collapses to 1
        var v = new Variation("test-w6", "people", "HAS",
                List.of(
                        new PatternElement.Slot("thing", SlotType.THING),
                        new PatternElement.Literal("belongs"),
                        new PatternElement.Literal("to"),
                        new PatternElement.Slot("owner", SlotType.NAME)
                ),
                List.of(
                        new Variation.SlotDefinition("thing", SlotType.THING),
                        new Variation.SlotDefinition("owner", SlotType.NAME)
                ),
                Map.of(),
                "The dog belongs to Mark."
        );
        // Tree with only 1 binding (1 thing: Pet)
        var tree = new Clause.State(
                new Thing.Bound(new BindingId(0)),
                new MemberId(PET, "kind"),
                new EnumValueId(new MemberId(PET, "kind"), "dog"),
                false
        );

        var result = ThingCountCheck.check(v, tree);
        assertTrue(result.isPresent(), "2 thing slots but only 1 binding in tree");
        assertEquals("j", result.get().checkId());
    }

    @Test
    void passesWhenThingCountMatches() {
        // 2 thing slots, 2 distinct bindings
        var v = new Variation("test-ok", "billing", "HAS",
                List.of(
                        new PatternElement.Slot("owner", SlotType.THING),
                        new PatternElement.Literal("has"),
                        new PatternElement.Slot("thing", SlotType.THING)
                ),
                List.of(
                        new Variation.SlotDefinition("owner", SlotType.THING),
                        new Variation.SlotDefinition("thing", SlotType.THING)
                ),
                Map.of(),
                null
        );
        var tree = new Clause.Exists(
                new Thing.Bound(new BindingId(0)),
                new RelationId(CUSTOMER, "invoices"),
                null, null, null
        );
        // Exists has owner (binding 0) + implicit relation target = 2 things
        var result = ThingCountCheck.check(v, tree);
        assertTrue(result.isEmpty(), "2 thing slots, Exists provides owner + implicit target = 2");
    }

    @Test
    void passesWhenNoThingSlots() {
        // No thing/owner/name slots → count is 0 → any tree passes
        var v = new Variation("test-no", "*", "GT",
                List.of(
                        new PatternElement.Slot("property", SlotType.PROPERTY),
                        new PatternElement.Literal("is"),
                        new PatternElement.Literal("over"),
                        new PatternElement.Slot("value", SlotType.ANY)
                ),
                List.of(
                        new Variation.SlotDefinition("property", SlotType.PROPERTY),
                        new Variation.SlotDefinition("value", SlotType.ANY)
                ),
                Map.of(),
                null
        );
        var tree = new Clause.State(
                new Thing.Bound(new BindingId(0)),
                new MemberId(INVOICE, "status"),
                new EnumValueId(new MemberId(INVOICE, "status"), "overdue"),
                false
        );
        var result = ThingCountCheck.check(v, tree);
        assertTrue(result.isEmpty());
    }

    @Test
    void countsNameSlots() {
        // NAME type slot also counts as a thing slot
        var v = new Variation("test-name", "people", "EQ",
                List.of(
                        new PatternElement.Slot("person", SlotType.NAME),
                        new PatternElement.Literal("is"),
                        new PatternElement.Slot("val", SlotType.ANY)
                ),
                List.of(
                        new Variation.SlotDefinition("person", SlotType.NAME),
                        new Variation.SlotDefinition("val", SlotType.ANY)
                ),
                Map.of(),
                null
        );
        // 1 name slot, 1 binding → passes
        var tree = new Clause.State(
                new Thing.Bound(new BindingId(0)),
                new MemberId(CUSTOMER, "name"),
                new EnumValueId(new MemberId(CUSTOMER, "name"), "Mark"),
                false
        );
        var result = ThingCountCheck.check(v, tree);
        assertTrue(result.isEmpty());
    }
}
