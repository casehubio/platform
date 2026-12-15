package io.casehub.rule.language;

import io.casehub.rule.language.api.DefinitionId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.ConditionGroup;
import io.casehub.rule.language.api.tree.ConditionItem;
import io.casehub.rule.language.api.tree.DefinitionTree;
import io.casehub.rule.language.api.tree.GroupKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DefinitionLayerTest {

    @Test
    void cycle_detection_produces_true_for_cycle() {
        var registry = new DefinitionRegistry();
        var idA = new DefinitionId("large-order");
        var idB = new DefinitionId("very-large-order");
        registry.addDependency(idA, idB);
        registry.addDependency(idB, idA);
        assertTrue(registry.hasCycle(idA));
        assertTrue(registry.hasCycle(idB));
    }

    @Test
    void expand_returns_null_for_unknown_definition() {
        var registry = new DefinitionRegistry();
        assertNull(registry.expand(new DefinitionId("nonexistent"), new BindingId(0)));
    }

    @Test
    void expand_returns_conditions_for_known_definition() {
        var registry = new DefinitionRegistry();
        var defId = new DefinitionId("large-order");
        var typeId = new TypeId("test", "Order");
        var conditions = new ConditionGroup(GroupKind.All.INSTANCE,
                List.of(new ConditionItem.Line(null)));
        var tree = new DefinitionTree(defId, "large", typeId, conditions, "Definition: ...");
        registry.register(tree);

        var expanded = registry.expand(defId, new BindingId(0));
        assertNotNull(expanded);
        assertEquals(1, expanded.items().size());
    }

    @Test
    void expand_returns_null_for_cyclic_definition() {
        var registry = new DefinitionRegistry();
        var idA = new DefinitionId("large-order");
        var idB = new DefinitionId("very-large-order");
        registry.addDependency(idA, idB);
        registry.addDependency(idB, idA);

        // Register both with empty conditions
        var typeId = new TypeId("test", "Order");
        var emptyConditions = new ConditionGroup(GroupKind.All.INSTANCE, List.of());
        registry.register(new DefinitionTree(idA, "large", typeId, emptyConditions, ""));
        registry.register(new DefinitionTree(idB, "very-large", typeId, emptyConditions, ""));

        assertNull(registry.expand(idA, new BindingId(0)));
    }
}
