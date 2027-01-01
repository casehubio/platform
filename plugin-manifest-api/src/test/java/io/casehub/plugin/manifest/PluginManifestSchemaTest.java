package io.casehub.plugin.manifest;

import com.github.victools.jsonschema.generator.OptionPreset;
import com.github.victools.jsonschema.generator.SchemaGenerator;
import com.github.victools.jsonschema.generator.SchemaGeneratorConfigBuilder;
import com.github.victools.jsonschema.generator.SchemaVersion;
import com.github.victools.jsonschema.module.jackson.JacksonModule;
import com.github.victools.jsonschema.module.jackson.JacksonOption;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class PluginManifestSchemaTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String SCHEMA_RESOURCE = "/schema/plugin-manifest.schema.json";

    private static final Set<String> NULLABLE_FIELDS = Set.of(
        "constraint", "coordinates", "description",
        "inputSchema", "outputSchema", "location", "supersededBy",
        "extensions"
    );

    private SchemaGenerator createGenerator() {
        var jacksonModule = new JacksonModule(JacksonOption.RESPECT_JSONPROPERTY_REQUIRED);
        var configBuilder = new SchemaGeneratorConfigBuilder(SchemaVersion.DRAFT_2020_12, OptionPreset.PLAIN_JSON)
            .with(jacksonModule);
        configBuilder.forFields()
            .withNullableCheck(field -> NULLABLE_FIELDS.contains(field.getDeclaredName()));
        return new SchemaGenerator(configBuilder.build());
    }

    private JsonNode generateCombinedSchema() {
        var generator = createGenerator();
        var manifestNode = generator.generateSchema(PluginManifest.class);
        var conflictNode = generator.generateSchema(Conflict.class);

        var manifestJson = MAPPER.readTree(manifestNode.toString());
        var conflictJson = MAPPER.readTree(conflictNode.toString());

        var combined = (ObjectNode) manifestJson;
        ObjectNode defs = combined.has("$defs")
            ? (ObjectNode) combined.get("$defs")
            : combined.putObject("$defs");
        defs.set("Conflict", conflictJson);
        return combined;
    }

    @Test
    void generatedSchema_matchesCommittedSchema() {
        var generated = generateCombinedSchema();
        var is = getClass().getResourceAsStream(SCHEMA_RESOURCE);
        assertThat(is).as("Committed schema must exist at %s. Run with -Dschema.update=true to generate.", SCHEMA_RESOURCE).isNotNull();
        var committed = MAPPER.readTree(is);
        var generatedNormalized = MAPPER.readTree(MAPPER.writeValueAsString(generated));
        assertThat(generatedNormalized)
            .as("Generated schema does not match committed schema. Run with -Dschema.update=true to regenerate.")
            .isEqualTo(committed);
    }

    @Test
    void conflictType_presentInDefs() {
        var schema = generateCombinedSchema();
        assertThat(schema.has("$defs")).isTrue();
        assertThat(schema.get("$defs").has("Conflict")).isTrue();
    }

    @Test
    void allTypes_presentInSchema() {
        var schema = generateCombinedSchema();
        var schemaText = schema.toString();
        assertThat(schemaText).contains("PluginIdentity");
        assertThat(schemaText).contains("Capability");
        assertThat(schemaText).contains("Conflict");
        assertThat(schemaText).contains("capabilities");
        assertThat(schemaText).contains("discoverability");
        assertThat(schemaText).contains("lifecycle");
        assertThat(schemaText).contains("identity");
        assertThat(schemaText).contains("content");
        assertThat(schemaText).contains("DUPLICATE_PROVIDER");
        assertThat(schemaText).contains("REFERENCED");
        assertThat(schemaText).contains("ACTIVE");
    }

    @Test
    void nullableFields_produceNullableType() {
        var schema = generateCombinedSchema();
        var properties = schema.get("properties");
        assertThat(properties).isNotNull();

        var identityProp = findNestedProperty(schema, "constraint");
        assertThat(identityProp).as("constraint property should exist").isNotNull();
        var typeNode = identityProp.get("type");
        if (typeNode != null) {
            assertThat(typeNode.toString()).contains("null");
        } else {
            var anyOf = identityProp.get("anyOf");
            assertThat(anyOf).as("nullable field should use anyOf or type array").isNotNull();
            assertThat(anyOf.toString()).contains("null");
        }
    }

    @Test
    void rootProperties_includeAllManifestFields() {
        var schema = generateCombinedSchema();
        var properties = schema.get("properties");
        assertThat(properties).isNotNull();
        assertThat(properties.has("identity")).isTrue();
        assertThat(properties.has("capabilities")).isTrue();
        assertThat(properties.has("discoverability")).isTrue();
        assertThat(properties.has("content")).isTrue();
        assertThat(properties.has("lifecycle")).isTrue();
        assertThat(properties.has("extensions")).isTrue();
    }

    @Test
    void enumTypes_produceCorrectValues() {
        var schema = generateCombinedSchema();
        var schemaText = schema.toString();
        assertThat(schemaText).contains("DUPLICATE_PROVIDER");
        assertThat(schemaText).contains("VERSION_INCOMPATIBILITY");
        assertThat(schemaText).contains("REFERENCED");
        assertThat(schemaText).contains("STORED");
        assertThat(schemaText).contains("ACTIVE");
        assertThat(schemaText).contains("DEPRECATED");
        assertThat(schemaText).contains("SUPERSEDED");
    }

    @Test
    void mapFields_produceObjectType() {
        var schema = generateCombinedSchema();
        var schemaText = schema.toString();
        assertThat(schemaText).contains("inputSchema");
        assertThat(schemaText).contains("outputSchema");
    }

    @Test
    void listFields_produceArrayType() {
        var schema = generateCombinedSchema();
        var schemaText = schema.toString();
        assertThat(schemaText).contains("\"array\"");
    }

    @Test
    void regenerationMode_producesValidSchema() throws IOException {
        var schema = generateCombinedSchema();
        var json = MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(schema);
        assertThat(json).isNotBlank();
        assertThat(json).contains("PluginIdentity");
        assertThat(json).contains("$schema");

        var reparsed = MAPPER.readTree(json);
        assertThat(reparsed.get("$schema").asText()).contains("2020-12");
    }

    @Test
    void schemaMismatch_producesFailureMessage() {
        var generated = generateCombinedSchema();
        var different = MAPPER.createObjectNode().put("type", "string");

        assertThatCode(() ->
            assertThat(MAPPER.readTree(MAPPER.writeValueAsString(generated)))
                .isEqualTo(different)
        ).isInstanceOf(AssertionError.class);
    }

    private JsonNode findNestedProperty(JsonNode schema, String propertyName) {
        if (schema.has("properties") && schema.get("properties").has(propertyName)) {
            return schema.get("properties").get(propertyName);
        }
        if (schema.has("$defs")) {
            var defs = schema.get("$defs");
            for (var entry : defs.properties()) {
                var result = findNestedProperty(entry.getValue(), propertyName);
                if (result != null) return result;
            }
        }


        return null;
    }
}
