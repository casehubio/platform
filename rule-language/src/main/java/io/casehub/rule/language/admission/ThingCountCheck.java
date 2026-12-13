package io.casehub.rule.language.admission;

import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;
import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.SlotType;
import io.casehub.rule.language.api.variation.Variation;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class ThingCountCheck {

    private static final Set<SlotType> THING_SLOT_TYPES = Set.of(
            SlotType.THING, SlotType.NAME);
    private static final Set<String> THING_SLOT_NAMES = Set.of(
            "owner", "thing", "things", "other-thing", "other-things", "anchor", "event");

    private ThingCountCheck() {}

    public static Optional<AdmissionCheckResult.Refused> check(Variation variation, Clause originTree) {
        int thingSlotCount = countThingSlots(variation);
        if (thingSlotCount == 0) {
            return Optional.empty();
        }

        int[] counts = {0, 0}; // [0] = bindings, [1] = names
        Set<BindingId> distinctBindings = new HashSet<>();
        Set<String> distinctNames = new HashSet<>();
        collectThings(originTree, distinctBindings, distinctNames, counts);

        int treeThingCount = distinctBindings.size() + distinctNames.size() + counts[0];
        if (treeThingCount >= thingSlotCount) {
            return Optional.empty();
        }

        return Optional.of(new AdmissionCheckResult.Refused(
                "j",
                "pattern has " + thingSlotCount + " thing slots but tree has only " + treeThingCount + " distinct things",
                List.of(String.valueOf(thingSlotCount), String.valueOf(treeThingCount))));
    }

    private static int countThingSlots(Variation variation) {
        int count = 0;
        for (var slot : variation.slots()) {
            if (THING_SLOT_TYPES.contains(slot.type()) || THING_SLOT_NAMES.contains(slot.name())) {
                count++;
            }
        }
        return count;
    }

    private static void collectThings(Clause clause, Set<BindingId> bindings, Set<String> names, int[] implicitCount) {
        switch (clause) {
            case Clause.State s -> collectFromThing(s.thing(), bindings, names);
            case Clause.Exists e -> {
                collectFromThing(e.owner(), bindings, names);
                implicitCount[0]++;
            }
            case Clause.Compare c -> {
                collectFromValue(c.left(), bindings, names);
                collectFromValue(c.right(), bindings, names);
            }
            case Clause.Between b -> {
                collectFromValue(b.value(), bindings, names);
                collectFromValue(b.low(), bindings, names);
                collectFromValue(b.high(), bindings, names);
            }
            case Clause.SameThing s -> {
                collectFromThing(s.a(), bindings, names);
                collectFromThing(s.b(), bindings, names);
            }
            case Clause.DateRelation d -> {
                collectFromValue(d.date(), bindings, names);
                if (d.other() != null) {collectFromValue(d.other(), bindings, names);}
            }
            case Clause.Change c -> collectFromThing(c.thing(), bindings, names);
            case Clause.Not n -> collectThings(n.clause(), bindings, names, implicitCount);
            case Clause.NameType nt -> names.add(nt.name());
            case Clause.DefinitionRef dr -> {}
        }
    }

    private static void collectFromThing(Thing thing, Set<BindingId> bindings, Set<String> names) {
        if (thing == null) return;
        switch (thing) {
            case Thing.Bound b -> bindings.add(b.binding());
            case Thing.Nav n -> collectFromThing(n.from(), bindings, names);
            case Thing.Select s -> collectFromThing(s.owner(), bindings, names);
            case Thing.Named n -> names.add(n.name());
        }
    }

    private static void collectFromValue(Value value, Set<BindingId> bindings, Set<String> names) {
        if (value == null) return;
        switch (value) {
            case Value.Prop p -> collectFromThing(p.thing(), bindings, names);
            case Value.Aggregate a -> collectFromThing(a.owner(), bindings, names);
            case Value.Times t -> collectFromValue(t.operand(), bindings, names);
            default -> {}
        }
    }
}
