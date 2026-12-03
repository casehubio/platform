package io.casehub.yaml.step.eval;

import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.ResolvedStep;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

public final class OTelStepExecutionListener implements StepExecutionListener {

    private static final AttributeKey<String> STEP_NAME    = AttributeKey.stringKey("casehub.step.name");
    private static final AttributeKey<String> STEP_TYPE    = AttributeKey.stringKey("casehub.step.type");
    private static final AttributeKey<String> STEP_ACTION  = AttributeKey.stringKey("casehub.step.action");
    private static final AttributeKey<String> STEP_OUTCOME = AttributeKey.stringKey("casehub.step.outcome");
    private static final AttributeKey<String> STEP_AUDIT   = AttributeKey.stringKey("casehub.step.audit");

    private final Tracer tracer;
    private final ThreadLocal<Deque<SpanEntry>> spanStack = ThreadLocal.withInitial(ArrayDeque::new);

    private record SpanEntry(Span span, Scope scope) {}

    public OTelStepExecutionListener() {
        this(GlobalOpenTelemetry.get());
    }

    public OTelStepExecutionListener(OpenTelemetry openTelemetry) {
        this.tracer = openTelemetry.getTracer("casehub-yaml-step-runtime");
    }

    @Override
    public void beforeStep(ResolvedStep step) {
        String spanName = resolveSpanName(step);
        Span span = tracer.spanBuilder(spanName).startSpan();
        Scope scope = span.makeCurrent();
        spanStack.get().push(new SpanEntry(span, scope));
    }

    @Override
    public void afterStep(ResolvedStep step, Result result, Map<String, Object> detail) {
        Deque<SpanEntry> stack = spanStack.get();
        if (stack.isEmpty()) return;
        SpanEntry entry = stack.pop();
        Span span = entry.span();

        if (step.name() != null) {
            span.setAttribute(STEP_NAME, step.name());
        }
        span.setAttribute(STEP_TYPE, resolveStepType(step));

        if (step instanceof ResolvedStep.PluginStep ps) {
            span.setAttribute(STEP_ACTION, ps.actionName());
        }

        String outcome = result.isSkipped() ? "SKIPPED" : result.isSuccess() ? "SUCCESS" : "FAILURE";
        span.setAttribute(STEP_OUTCOME, outcome);

        if (!result.isSuccess() && !result.isSkipped()) {
            String message = result instanceof Result.Failure f ? f.message() : "unknown error";
            span.setStatus(StatusCode.ERROR, message);
        }

        Object auditLabel = result.executionMetadata().get(CatalogStepRunner.AUDIT_METADATA_KEY);
        if (auditLabel != null) {
            span.setAttribute(STEP_AUDIT, String.valueOf(auditLabel));
        }

        entry.scope().close();
        span.end();
    }

    @Override
    public void onBackgroundFailure(String stepName, Result result) {
        Span span = tracer.spanBuilder("step:background:" + stepName).startSpan();
        span.setAttribute(STEP_NAME, stepName);
        span.setAttribute(STEP_OUTCOME, "FAILURE");
        String message = result instanceof Result.Failure f ? f.message() : "unknown error";
        span.setStatus(StatusCode.ERROR, message);
        span.end();
    }

    private static String resolveSpanName(ResolvedStep step) {
        if (step instanceof ResolvedStep.PluginStep ps) return "step:" + ps.actionName();
        return "step:" + resolveStepType(step);
    }

    private static String resolveStepType(ResolvedStep step) {
        return switch (step) {
            case ResolvedStep.PluginStep ignored -> "plugin";
            case ResolvedStep.InvokeStep ignored -> "invoke";
            case ResolvedStep.BlockStep ignored -> "block";
            case ResolvedStep.IfElseStep ignored -> "if-else";
            case ResolvedStep.MatchStep ignored -> "match";
            case ResolvedStep.ParallelStep ignored -> "parallel";
            case ResolvedStep.TryCatchFinallyStep ignored -> "try-catch-finally";
            case ResolvedStep.SelectStep ignored -> "select";
            case ResolvedStep.BarrierStep ignored -> "barrier";
            case ResolvedStep.QuorumStep ignored -> "quorum";
            case ResolvedStep.ControlStep ignored -> "control";
            case ResolvedStep.RaceStep ignored -> "race";
            case ResolvedStep.FusedPipelineStep ignored -> "fused-pipeline";
            case ResolvedStep.AwaitStep ignored -> "await";
            case ResolvedStep.ErrorStep ignored -> "error";
        };
    }
}
