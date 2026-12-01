package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.tree.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DefinitionTest {

    static ModelDescriptor billing;
    static RuleParser parser;

    @BeforeAll
    static void setup() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        parser = new RuleParser(billing);
    }

    @Test
    void definition_parses() {
        var result = parser.parseDefinition("""
                Definition: an invoice is large if all of the following hold:
                - the invoice total is over $5,000
                """);
        assertInstanceOf(DefinitionParseResult.Accepted.class, result,
                "Should accept: " + result);
        var tree = ((DefinitionParseResult.Accepted) result).tree();
        assertEquals("large", tree.adjective());
        assertNotNull(tree.conditions());
    }

    @Test
    void definition_registered_and_resolved() {
        var registry = new DefinitionRegistry();

        var result = parser.parseDefinition("""
                Definition: an invoice is large if all of the following hold:
                - the invoice total is over $5,000
                """);
        assertInstanceOf(DefinitionParseResult.Accepted.class, result);
        var tree = ((DefinitionParseResult.Accepted) result).tree();

        registry.register(tree);
        var resolved = registry.resolve(tree.id());
        assertNotNull(resolved);
        assertEquals("large", resolved.adjective());
    }

    @Test
    void definition_expand_produces_conditions() {
        var registry = new DefinitionRegistry();

        var result = parser.parseDefinition("""
                Definition: an invoice is large if all of the following hold:
                - the invoice total is over $5,000
                """);
        var tree = ((DefinitionParseResult.Accepted) result).tree();
        registry.register(tree);

        var expanded = registry.expand(tree.id(), new BindingId(1));
        assertNotNull(expanded);
        assertFalse(expanded.items().isEmpty());
    }

    @Test
    void cycle_rejected() {
        var registry = new DefinitionRegistry();

        var defA = new DefinitionTree(
                new DefinitionId("expensive"),
                "expensive",
                new TypeId("billing", "Invoice"),
                new ConditionGroup(GroupKind.All.INSTANCE, List.of()),
                "Definition: an invoice is expensive if..."
        );
        var defB = new DefinitionTree(
                new DefinitionId("costly"),
                "costly",
                new TypeId("billing", "Invoice"),
                new ConditionGroup(GroupKind.All.INSTANCE, List.of()),
                "Definition: an invoice is costly if..."
        );

        registry.register(defA);
        registry.register(defB);
        registry.addDependency(defA.id(), defB.id());
        registry.addDependency(defB.id(), defA.id());

        assertTrue(registry.hasCycle(defA.id()));
    }

    @Test
    void no_cycle_when_linear() {
        var registry = new DefinitionRegistry();

        var defA = new DefinitionTree(
                new DefinitionId("large"),
                "large",
                new TypeId("billing", "Invoice"),
                new ConditionGroup(GroupKind.All.INSTANCE, List.of()),
                "Definition: an invoice is large if..."
        );
        var defB = new DefinitionTree(
                new DefinitionId("very-large"),
                "very-large",
                new TypeId("billing", "Invoice"),
                new ConditionGroup(GroupKind.All.INSTANCE, List.of()),
                "Definition: an invoice is very-large if..."
        );

        registry.register(defA);
        registry.register(defB);
        registry.addDependency(defB.id(), defA.id());

        assertFalse(registry.hasCycle(defA.id()));
        assertFalse(registry.hasCycle(defB.id()));
    }
}
