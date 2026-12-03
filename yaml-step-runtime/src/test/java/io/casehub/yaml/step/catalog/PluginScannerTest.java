package io.casehub.yaml.step.catalog;

import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.ParameterType;
import io.casehub.yaml.plugin.api.Portability;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.plugin.api.StreamingStep;
import io.casehub.yaml.step.catalog.scannertest.BinaryPlugin;
import io.casehub.yaml.step.catalog.scannertest.CamelCasePlugin;
import io.casehub.yaml.step.catalog.scannertest.EnumPlugin;
import io.casehub.yaml.step.catalog.scannertest.FloatPlugin;
import io.casehub.yaml.step.catalog.scannertest.NumericStreamingPlugin;
import io.casehub.yaml.step.catalog.scannertest.TemporalPlugin;
import io.casehub.yaml.step.catalog.scannertest.TestPlugin;
import io.casehub.yaml.step.catalog.scannertest.UniversalPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PluginScannerTest {

    @Test
    void scansRecordComponentsIntoParameters() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();

        scanner.scanAndRegister(TestPlugin.class, registry);

        var def = registry.resolve("test-plugin");
        assertThat(def).isPresent();
        assertThat(def.get().description()).isEqualTo("A test plugin");
        assertThat(def.get().inputs()).hasSize(2);
        assertThat(def.get().inputs().get("name").required()).isTrue();
        assertThat(def.get().inputs().get("name").type()).isEqualTo(ParameterType.STRING);
        assertThat(def.get().inputs().get("count").required()).isTrue();
        assertThat(def.get().inputs().get("count").type()).isEqualTo(ParameterType.INTEGER);
        assertThat(def.get().portability()).isEqualTo(Portability.JAVA);
    }

    @Test
    void executesWrappedAction() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(TestPlugin.class, registry);

        var def = registry.resolve("test-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("name", "World", "count", 3),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("greeting", "Hello World");
    }

    @Test
    void usesKebabCaseKeys() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();

        scanner.scanAndRegister(CamelCasePlugin.class, registry);
        var def = registry.resolve("camel-test").orElseThrow();
        assertThat(def.inputs()).containsKey("first-name");
        assertThat(def.inputs()).containsKey("max-retries");
    }

    @Test
    void respectsPortabilityAnnotation() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(UniversalPlugin.class, registry);

        assertThat(registry.resolve("universal-plugin").get().portability())
                .isEqualTo(Portability.UNIVERSAL);
    }

    @Test
    void propagatesAbsorbSiblingsFromAnnotation() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(io.casehub.yaml.step.catalog.scannertest.AbsorbingPlugin.class, registry);

        var def = registry.resolve("absorbing-plugin").orElseThrow();
        assertThat(def.absorbSiblings()).isTrue();
    }

    @Test
    void absorbSiblingsDefaultsToFalse() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(TestPlugin.class, registry);

        var def = registry.resolve("test-plugin").orElseThrow();
        assertThat(def.absorbSiblings()).isFalse();
    }

    @Test
    void streamingPluginResolvesFirstExecParamFromStepInput() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(io.casehub.yaml.step.catalog.scannertest.StreamingPlugin.class, registry);

        var def = registry.resolve("streaming-test").orElseThrow();
        Result result = def.action().execute(
                Map.of("text", "hello"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("_output", "hello:hello");
    }

    @ParameterizedTest
    @ValueSource(strings = {"_value", "audio"})
    void streamingPluginWithAllOptionalInputsAcceptsScalarAndNamedInput(String inputKey) {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(io.casehub.yaml.step.catalog.scannertest.AllOptionalStreamingPlugin.class, registry);

        var def = registry.resolve("all-optional-streaming").orElseThrow();
        Result result = def.action().execute(
                Map.of(inputKey, "test-data", "language", "fr"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("_output", "fr:test-data");
    }

    @Test
    void streamingRecordReturnIsUnwrappedToMap() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(io.casehub.yaml.step.catalog.scannertest.RecordOutputStreamingPlugin.class, registry);

        var def = registry.resolve("record-output-streaming").orElseThrow();
        Result result = def.action().execute(
                Map.of("_value", "hello world", "language", "fr"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("text", "hello world");
        assertThat(result.output()).containsEntry("detected-language", "fr");
        assertThat(result.output()).containsEntry("confidence", 0.95);
    }

    @Test
    void stringToInt_coercion() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(TestPlugin.class, registry);

        var def = registry.resolve("test-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("name", "World", "count", "3"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("greeting", "Hello World");
    }

    @Test
    void doubleFromString_coercion() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(FloatPlugin.class, registry);

        var def = registry.resolve("float-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("value", "3.14"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("value", 3.14);
    }

    @Test
    void floatFromDouble_coercion() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(FloatPlugin.class, registry);

        var def = registry.resolve("float-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("value", 3.14),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void missingRequiredField_returnsFailure() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(TestPlugin.class, registry);

        var def = registry.resolve("test-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("count", 3),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isFalse();
        assertThat(((Result.Failure) result).message()).contains("name");
    }

    @Test
    void enumFromString_caseInsensitive() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(EnumPlugin.class, registry);

        var def = registry.resolve("enum-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("priority", "high"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("priority", "HIGH");
    }

    @Test
    void enumFromString_coercion() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(EnumPlugin.class, registry);

        var def = registry.resolve("enum-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("priority", "HIGH"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("priority", "HIGH");
    }

    @Test
    void aptGeneratedMaterializeUnwrapsRecordOutputToKebabCaseMap() {
        var    step   = new io.casehub.yaml.step.catalog.scannertest.RecordOutputStreamingPluginStreamingStep("fr");
        Result result = step.materialize(Map.of("audio", "hello world"), new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("text", "hello world");
        assertThat(result.output()).containsEntry("detected-language", "fr");
        assertThat(result.output()).containsEntry("confidence", 0.95);
        assertThat(result.output()).doesNotContainKey("output");
    }


    @Test
    void processPlugin_hasProcessExecutionCapability() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(io.casehub.yaml.step.plugin.ProcessPlugin.class, registry);

        var def = registry.resolve("process");
        assertThat(def).isPresent();
        assertThat(def.get().capability()).isEqualTo("process-execution");
    }

    @Test
    void restCallPlugin_hasRawHttpCapability() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(io.casehub.yaml.step.plugin.RestCallPlugin.class, registry);

        var def = registry.resolve("rest-call");
        assertThat(def).isPresent();
        assertThat(def.get().capability()).isEqualTo("raw-http");
    }

    @Test
    void byteArrayInputIsAccepted() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(BinaryPlugin.class, registry);

        var def = registry.resolve("binary-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("data", new byte[]{1, 2, 3}, "extra", new byte[]{4}),
                new MapServiceRegistry());

        assertThat(result).as("result %s", result).matches(Result::isSuccess);
        assertThat(result.output()).containsEntry("size", 4);
    }

    @Test
    void missingRequiredByteArrayInputFailsValidation() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(BinaryPlugin.class, registry);

        var def = registry.resolve("binary-plugin").orElseThrow();
        Result result = def.action().execute(Map.of(), new MapServiceRegistry());

        assertThat(result.isSuccess()).isFalse();
        assertThat(((Result.Failure) result).message())
                .contains("Input validation").contains("'data' is required but missing");
    }

    @Test
    void wrongTypeForByteArrayInputFailsValidation() {
        PluginScanner scanner = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(BinaryPlugin.class, registry);

        var def = registry.resolve("binary-plugin").orElseThrow();
        Result result = def.action().execute(Map.of("data", "not-bytes"), new MapServiceRegistry());

        assertThat(result.isSuccess()).isFalse();
        assertThat(((Result.Failure) result).message())
                .contains("Input validation").contains("'data' expected type byte[] but got String");
    }

    @SuppressWarnings("unchecked")
    @Test
    void streamingFactory_coercesStringToInt() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(NumericStreamingPlugin.class, registry);

        var def           = registry.resolve("numeric-streaming").orElseThrow();
        var streamingType = def.streamingType().orElseThrow();
        StreamingStep<String, String> step = (StreamingStep<String, String>) streamingType.factory().create(
                Map.of("threshold", "5"),
                new MapServiceRegistry());
        assertThat(step.apply("hello")).isEqualTo("hello");
        assertThat(step.apply("hi")).isEqualTo("");
    }

    @Test
    void streamingFactory_validatesRequiredFields() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(io.casehub.yaml.step.catalog.scannertest.StreamingPlugin.class, registry);

        var def           = registry.resolve("streaming-test").orElseThrow();
        var streamingType = def.streamingType().orElseThrow();
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                                                                   streamingType.factory().create(Map.of(), new MapServiceRegistry()))
                                       .isInstanceOf(IllegalStateException.class)
                                       .hasMessageContaining("required");
    }


    @Test
    void mapsLocalDateToString() {
        assertThat(PluginScanner.mapType(java.time.LocalDate.class)).isEqualTo(ParameterType.STRING);
    }

    @Test
    void mapsLocalDateTimeToString() {
        assertThat(PluginScanner.mapType(java.time.LocalDateTime.class)).isEqualTo(ParameterType.STRING);
    }

    @Test
    void mapsInstantToString() {
        assertThat(PluginScanner.mapType(java.time.Instant.class)).isEqualTo(ParameterType.STRING);
    }

    @Test
    void mapsZonedDateTimeToString() {
        assertThat(PluginScanner.mapType(java.time.ZonedDateTime.class)).isEqualTo(ParameterType.STRING);
    }

    @Test
    void mapsLocalTimeToString() {
        assertThat(PluginScanner.mapType(java.time.LocalTime.class)).isEqualTo(ParameterType.STRING);
    }

    @Test
    void mapsDurationToString() {
        assertThat(PluginScanner.mapType(java.time.Duration.class)).isEqualTo(ParameterType.STRING);
    }

    @Test
    void temporalParametersAcceptStringValues() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(TemporalPlugin.class, registry);

        var def = registry.resolve("temporal-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("date-time", "2026-12-20T10:30:00",
                       "instant", "2026-12-20T10:30:00Z",
                       "zoned-date-time", "2026-12-20T10:30:00+01:00[Europe/Paris]",
                       "time", "10:30:00",
                       "duration", "PT1H30M"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("date-time", "2026-12-20T10:30");
        assertThat(result.output()).containsEntry("instant", "2026-12-20T10:30:00Z");
        assertThat(result.output()).containsEntry("zoned-date-time", "2026-12-20T10:30+01:00[Europe/Paris]");
        assertThat(result.output()).containsEntry("time", "10:30");
        assertThat(result.output()).containsEntry("duration", "PT1H30M");
    }

    @Test
    void temporalParametersAcceptNativeValues() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(TemporalPlugin.class, registry);

        var def = registry.resolve("temporal-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("date-time", java.time.LocalDateTime.of(2026, 12, 20, 10, 30),
                       "instant", java.time.Instant.parse("2026-12-20T10:30:00Z"),
                       "zoned-date-time", java.time.ZonedDateTime.parse("2026-12-20T10:30:00+01:00[Europe/Paris]"),
                       "time", java.time.LocalTime.of(10, 30),
                       "duration", java.time.Duration.ofMinutes(90)),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("date-time", "2026-12-20T10:30");
        assertThat(result.output()).containsEntry("duration", "PT1H30M");
    }


    @Test
    void localDateParameterAcceptsStringValue() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(io.casehub.yaml.step.catalog.scannertest.DatePlugin.class, registry);

        var def = registry.resolve("date-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("date", "2026-12-20", "label", "holiday"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("formatted", "2026-12-20");
        assertThat(result.output()).containsEntry("label", "holiday");
    }

    @Test
    void localDateParameterAcceptsLocalDateValue() {
        PluginScanner           scanner  = new PluginScanner();
        CompositePluginRegistry registry = new CompositePluginRegistry();
        scanner.scanAndRegister(io.casehub.yaml.step.catalog.scannertest.DatePlugin.class, registry);

        var def = registry.resolve("date-plugin").orElseThrow();
        Result result = def.action().execute(
                Map.of("date", java.time.LocalDate.of(2026, 12, 20), "label", "holiday"),
                new MapServiceRegistry());
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("formatted", "2026-12-20");
    }
}
