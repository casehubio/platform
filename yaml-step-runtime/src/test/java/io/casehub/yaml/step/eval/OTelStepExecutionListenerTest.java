package io.casehub.yaml.step.eval;

import io.casehub.yaml.core.annotation.Annotation;
import io.casehub.yaml.core.annotation.AnnotationArg;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.ResolvedStep;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.sdk.testing.junit5.OpenTelemetryExtension;
import io.opentelemetry.sdk.trace.data.SpanData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OTelStepExecutionListenerTest {

    @RegisterExtension
    static final OpenTelemetryExtension otelTesting = OpenTelemetryExtension.create();

    @Test
    void createsSpanForPluginStep() {
        var listener = new OTelStepExecutionListener(otelTesting.getOpenTelemetry());
        var step = new ResolvedStep.PluginStep("greet-step", "greet", Map.of(), Map.of());

        listener.beforeStep(step);
        listener.afterStep(step, Result.of(Map.of()), Map.of());

        var spans = otelTesting.getSpans();
        assertThat(spans).hasSize(1);
        SpanData span = spans.get(0);
        assertThat(span.getName()).isEqualTo("step:greet");
        assertThat(span.getAttributes().get(AttributeKey.stringKey("casehub.step.name")))
                .isEqualTo("greet-step");
        assertThat(span.getAttributes().get(AttributeKey.stringKey("casehub.step.type")))
                .isEqualTo("plugin");
        assertThat(span.getAttributes().get(AttributeKey.stringKey("casehub.step.action")))
                .isEqualTo("greet");
        assertThat(span.getAttributes().get(AttributeKey.stringKey("casehub.step.outcome")))
                .isEqualTo("SUCCESS");
    }

    @Test
    void setsAuditAttributeWhenPresent() {
        var listener = new OTelStepExecutionListener(otelTesting.getOpenTelemetry());
        var step = new ResolvedStep.PluginStep("audit-step", "greet", Map.of(), Map.of(),
                List.of(new Annotation("audit", List.of(new AnnotationArg.Positional("PII access")))));

        listener.beforeStep(step);
        var result = Result.of(Map.of(), Map.of(CatalogStepRunner.AUDIT_METADATA_KEY, "PII access"));
        listener.afterStep(step, result, Map.of());

        var spans = otelTesting.getSpans();
        assertThat(spans).hasSize(1);
        assertThat(spans.get(0).getAttributes().get(AttributeKey.stringKey("casehub.step.audit")))
                .isEqualTo("PII access");
    }

    @Test
    void noAuditAttributeWhenAbsent() {
        var listener = new OTelStepExecutionListener(otelTesting.getOpenTelemetry());
        var step = new ResolvedStep.PluginStep(null, "echo", Map.of(), Map.of());

        listener.beforeStep(step);
        listener.afterStep(step, Result.of(Map.of()), Map.of());

        var spans = otelTesting.getSpans();
        assertThat(spans).hasSize(1);
        assertThat(spans.get(0).getAttributes().get(AttributeKey.stringKey("casehub.step.audit")))
                .isNull();
    }

    @Test
    void setsErrorStatusOnFailure() {
        var listener = new OTelStepExecutionListener(otelTesting.getOpenTelemetry());
        var step = new ResolvedStep.PluginStep(null, "fail-action", Map.of(), Map.of());

        listener.beforeStep(step);
        listener.afterStep(step, Result.failed("something broke"), Map.of());

        var spans = otelTesting.getSpans();
        assertThat(spans).hasSize(1);
        assertThat(spans.get(0).getStatus().getStatusCode()).isEqualTo(StatusCode.ERROR);
        assertThat(spans.get(0).getAttributes().get(AttributeKey.stringKey("casehub.step.outcome")))
                .isEqualTo("FAILURE");
    }

    @Test
    void handlesNestedSteps() {
        var listener = new OTelStepExecutionListener(otelTesting.getOpenTelemetry());
        var block = new ResolvedStep.BlockStep("outer", List.of(), Map.of());
        var inner = new ResolvedStep.PluginStep("inner", "greet", Map.of(), Map.of());

        listener.beforeStep(block);
        listener.beforeStep(inner);
        listener.afterStep(inner, Result.of(Map.of()), Map.of());
        listener.afterStep(block, Result.of(Map.of()), Map.of());

        var spans = otelTesting.getSpans();
        assertThat(spans).hasSize(2);
        SpanData innerSpan = spans.stream().filter(s -> s.getName().equals("step:greet")).findFirst().orElseThrow();
        SpanData outerSpan = spans.stream().filter(s -> s.getName().equals("step:block")).findFirst().orElseThrow();
        assertThat(innerSpan.getParentSpanId()).isEqualTo(outerSpan.getSpanId());
    }

    @Test
    void skippedOutcome() {
        var listener = new OTelStepExecutionListener(otelTesting.getOpenTelemetry());
        var step = new ResolvedStep.PluginStep(null, "maybe", Map.of(), Map.of());

        listener.beforeStep(step);
        listener.afterStep(step, Result.skipped(), Map.of());

        var spans = otelTesting.getSpans();
        assertThat(spans).hasSize(1);
        assertThat(spans.get(0).getAttributes().get(AttributeKey.stringKey("casehub.step.outcome")))
                .isEqualTo("SKIPPED");
    }

    @Test
    void onBackgroundFailureCreatesErrorSpan() {
        var listener = new OTelStepExecutionListener(otelTesting.getOpenTelemetry());

        listener.onBackgroundFailure("bg-step", Result.failed("background error"));

        var spans = otelTesting.getSpans();
        assertThat(spans).hasSize(1);
        SpanData span = spans.get(0);
        assertThat(span.getName()).isEqualTo("step:background:bg-step");
        assertThat(span.getStatus().getStatusCode()).isEqualTo(StatusCode.ERROR);
        assertThat(span.getAttributes().get(AttributeKey.stringKey("casehub.step.name")))
                .isEqualTo("bg-step");
        assertThat(span.getAttributes().get(AttributeKey.stringKey("casehub.step.outcome")))
                .isEqualTo("FAILURE");
    }

}
