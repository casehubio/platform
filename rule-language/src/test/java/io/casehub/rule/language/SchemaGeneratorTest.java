package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SchemaGeneratorTest {

    static ModelDescriptor descriptor;
    static Lexicon lexicon;
    static ClauseChecker checker;

    @BeforeAll
    static void setup() {
        descriptor = new ReflectionModelProvider().build("billing", Customer.class);
        lexicon = LexiconBuilder.build(descriptor);
        checker = ClauseChecker.forModel(descriptor);
    }

    @Test
    void generated_schema_contains_model_entities() {
        var schema = SchemaGenerator.generate(descriptor, lexicon, new ActionRegistry(), new DefinitionRegistry());
        assertTrue(schema.contains("Customer"));
        assertTrue(schema.contains("Invoice"));
        assertTrue(schema.contains("Payment"));
    }

    @Test
    void generated_schema_contains_properties() {
        var schema = SchemaGenerator.generate(descriptor, lexicon, new ActionRegistry(), new DefinitionRegistry());
        assertTrue(schema.contains("total"));
        assertTrue(schema.contains("credit score"));
        assertTrue(schema.contains("status"));
    }

    @Test
    void generated_schema_contains_enum_values() {
        var schema = SchemaGenerator.generate(descriptor, lexicon, new ActionRegistry(), new DefinitionRegistry());
        assertTrue(schema.contains("overdue") || schema.contains("pending"),
                "Should contain enum values: " + schema);
    }

    @Test
    void generated_schema_contains_relations() {
        var schema = SchemaGenerator.generate(descriptor, lexicon, new ActionRegistry(), new DefinitionRegistry());
        assertTrue(schema.contains("invoices") || schema.contains("Invoice"),
                "Should contain relations");
    }

    @Test
    void generated_schema_contains_examples() {
        var schema = SchemaGenerator.generate(descriptor, lexicon, new ActionRegistry(), new DefinitionRegistry());
        assertTrue(schema.contains("Example:"), "Should contain examples: " + schema);
    }

    @Test
    void self_test_examples_accepted() {
        var schema = SchemaGenerator.generate(descriptor, lexicon, new ActionRegistry(), new DefinitionRegistry());
        var examples = SchemaGenerator.extractExamples(schema, descriptor);
        for (var example : examples) {
            var result = checker.check(example.line(), example.rootType());
            assertInstanceOf(ClauseResult.Accepted.class, result,
                    "Schema example rejected: '" + example.line() + "' with root " +
                            example.rootType().name() + " → " + result);
        }
    }

    @Test
    void schema_is_not_empty() {
        var schema = SchemaGenerator.generate(descriptor, lexicon, new ActionRegistry(), new DefinitionRegistry());
        assertFalse(schema.isBlank());
        assertTrue(schema.length() > 100, "Schema should be substantial: length=" + schema.length());
    }
}
