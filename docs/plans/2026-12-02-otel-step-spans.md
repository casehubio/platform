# OTel Step Execution Spans Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use
> subagent-driven-development (recommended) or executing-plans to
> implement this plan task-by-task. Each task follows TDD
> (test-driven-development) and uses ide-tooling for structural
> editing. Steps use checkbox (`- [ ]`) syntax for tracking.

**Focal issue:** #1035 — Add OpenTelemetry span attributes for step audit annotations
**Issue group:** #1035

**Goal:** Add OTel tracing spans to step execution so every step produces an OTel span with attributes including audit labels when present.

**Architecture:** `CompositeStepExecutionListener` enables multiple listeners on `StructuralStepEvaluator`'s single-listener slot. `OTelStepExecutionListener` creates spans per step via `GlobalOpenTelemetry`. Both are wired into `PlaybookRunnerCore`. No-op when no OTel SDK is on the classpath.

**Tech Stack:** OpenTelemetry API (version from Quarkus BOM 3.39.3), opentelemetry-sdk-testing (test scope)

## Global Constraints

- `yaml-step-runtime` has no CDI at runtime (`quarkus-arc` is `provided` scope)
- `StructuralStepEvaluator` is manually constructed in `PlaybookRunnerCore`, not CDI-managed
- OTel API must be safe as a no-op when no SDK is present
- Existing `StepTraceCollector` behavior must be completely unaffected

---

## Batch 1: Composite listener + OTel dependency

### Task 1: CompositeStepExecutionListener

**Files:**
- Create: `yaml-step-runtime/src/main/java/io/casehub/yaml/step/eval/CompositeStepExecutionListener.java`
- Test: `yaml-step-runtime/src/test/java/io/casehub/yaml/step/eval/CompositeStepExecutionListenerTest.java`

**Interfaces:**
- Consumes: `StepExecutionListener` (existing interface at `io.casehub.yaml.step.eval`)
- Produces: `CompositeStepExecutionListener(StepExecutionListener... listeners)` — used by Task 3 wiring

- [ ] **Step 1: Write failing tests**

```java
package io.casehub.yaml.step.eval;

import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.ResolvedStep;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CompositeStepExecutionListenerTest {

    @Test
    void delegatesBeforeStepToAllListeners() {
        var calls = new ArrayList<String>();
        var l1 = recording("l1", calls);
        var l2 = recording("l2", calls);
        var composite = new CompositeStepExecutionListener(l1, l2);

        var step = new ResolvedStep.PluginStep(null, "greet", Map.of(), Map.of());
        composite.beforeStep(step);

        assertThat(calls).containsExactly("l1:before", "l2:before");
    }

    @Test
    void delegatesAfterStepToAllListeners() {
        var calls = new ArrayList<String>();
        var l1 = recording("l1", calls);
        var l2 = recording("l2", calls);
        var composite = new CompositeStepExecutionListener(l1, l2);

        var step = new ResolvedStep.PluginStep(null, "greet", Map.of(), Map.of());
        composite.afterStep(step, Result.of(Map.of()), Map.of());

        assertThat(calls).containsExactly("l1:after", "l2:after");
    }

    @Test
    void delegatesOnBackgroundFailureToAllListeners() {
        var calls = new ArrayList<String>();
        var l1 = recording("l1", calls);
        var l2 = recording("l2", calls);
        var composite = new CompositeStepExecutionListener(l1, l2);

        composite.onBackgroundFailure("step1", Result.failed("oops"));

        assertThat(calls).containsExactly("l1:bgfail", "l2:bgfail");
    }

    @Test
    void emptyCompositeDoesNothing() {
        var composite = new CompositeStepExecutionListener();
        var step = new ResolvedStep.PluginStep(null, "greet", Map.of(), Map.of());
        composite.beforeStep(step);
        composite.afterStep(step, Result.of(Map.of()), Map.of());
        composite.onBackgroundFailure("step1", Result.failed("oops"));
    }

    private static StepExecutionListener recording(String name, List<String> calls) {
        return new StepExecutionListener() {
            @Override
            public void beforeStep(ResolvedStep step) { calls.add(name + ":before"); }
            @Override
            public void afterStep(ResolvedStep step, Result result, Map<String, Object> detail) {
                calls.add(name + ":after");
            }
            @Override
            public void onBackgroundFailure(String stepName, Result result) {
                calls.add(name + ":bgfail");
            }
        };
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn -pl yaml-step-runtime -am --batch-mode test -Dtest=CompositeStepExecutionListenerTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL — `CompositeStepExecutionListener` class not found

- [ ] **Step 3: Implement CompositeStepExecutionListener**

Use `ide_create_file`:

```java
package io.casehub.yaml.step.eval;

import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.ResolvedStep;

import java.util.List;
import java.util.Map;

public final class CompositeStepExecutionListener implements StepExecutionListener {

    private final List<StepExecutionListener> listeners;

    public CompositeStepExecutionListener(StepExecutionListener... listeners) {
        this.listeners = List.of(listeners);
    }

    @Override
    public void beforeStep(ResolvedStep step) {
        for (var listener : listeners) {
            listener.beforeStep(step);
        }
    }

    @Override
    public void afterStep(ResolvedStep step, Result result, Map<String, Object> detail) {
        for (var listener : listeners) {
            listener.afterStep(step, result, detail);
        }
    }

    @Override
    public void onBackgroundFailure(String stepName, Result result) {
        for (var listener : listeners) {
            listener.onBackgroundFailure(stepName, result);
        }
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn -pl yaml-step-runtime -am --batch-mode test -Dtest=CompositeStepExecutionListenerTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: PASS — all 4 tests green

- [ ] **Step 5: Commit**

```bash
git add yaml-step-runtime/src/main/java/io/casehub/yaml/step/eval/CompositeStepExecutionListener.java yaml-step-runtime/src/test/java/io/casehub/yaml/step/eval/CompositeStepExecutionListenerTest.java
git commit -m "feat(#1035): add CompositeStepExecutionListener for multi-listener support"
```

### Task 2: Add opentelemetry-api dependency

**Files:**
- Modify: `yaml-step-runtime/pom.xml` — add `opentelemetry-api` compile dependency

**Interfaces:**
- Consumes: Quarkus BOM version management for `io.opentelemetry:opentelemetry-api`
- Produces: `opentelemetry-api` classes available in `yaml-step-runtime`

- [ ] **Step 1: Add opentelemetry-api dependency to pom.xml**

Add after the `jackson-dataformat-yaml` dependency (line 82) and before the `quarkus-arc` dependency (line 84):

```xml
        <dependency>
            <groupId>io.opentelemetry</groupId>
            <artifactId>opentelemetry-api</artifactId>
        </dependency>
```

- [ ] **Step 2: Add opentelemetry-sdk-testing test dependency**

Add after the `mockito-core` test dependency (line 115):

```xml
        <dependency>
            <groupId>io.opentelemetry</groupId>
            <artifactId>opentelemetry-sdk-testing</artifactId>
            <scope>test</scope>
        </dependency>
```

- [ ] **Step 3: Verify compilation**

Run: `mvn -pl yaml-step-runtime -am --batch-mode compile`
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add yaml-step-runtime/pom.xml
git commit -m "feat(#1035): add opentelemetry-api dependency to yaml-step-runtime"
```

---

## Batch 2: OTel listener + wiring

### Task 3: OTelStepExecutionListener

**Files:**
- Create: `yaml-step-runtime/src/main/java/io/casehub/yaml/step/eval/OTelStepExecutionListener.java`
- Test: `yaml-step-runtime/src/test/java/io/casehub/yaml/step/eval/OTelStepExecutionListenerTest.java`

**Interfaces:**
- Consumes: `StepExecutionListener` interface, `CatalogStepRunner.AUDIT_METADATA_KEY`, `PlaybookRunnerCore.resolveStepType(ResolvedStep)` (package-private — reuse the same switch logic)
- Produces: `OTelStepExecutionListener()` — no-arg constructor, used by Task 4 wiring

- [ ] **Step 1: Write failing tests**

```java
package io.casehub.yaml.step.eval;

import io.casehub.yaml.core.annotation.Annotation;
import io.casehub.yaml.core.annotation.AnnotationArg;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.ResolvedStep;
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
        assertThat(span.getAttributes().get(io.opentelemetry.api.common.AttributeKey.stringKey("casehub.step.name")))
                .isEqualTo("greet-step");
        assertThat(span.getAttributes().get(io.opentelemetry.api.common.AttributeKey.stringKey("casehub.step.type")))
                .isEqualTo("plugin");
        assertThat(span.getAttributes().get(io.opentelemetry.api.common.AttributeKey.stringKey("casehub.step.action")))
                .isEqualTo("greet");
        assertThat(span.getAttributes().get(io.opentelemetry.api.common.AttributeKey.stringKey("casehub.step.outcome")))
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
        assertThat(spans.get(0).getAttributes().get(
                io.opentelemetry.api.common.AttributeKey.stringKey("casehub.step.audit")))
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
        assertThat(spans.get(0).getAttributes().get(
                io.opentelemetry.api.common.AttributeKey.stringKey("casehub.step.audit")))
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
        assertThat(spans.get(0).getAttributes().get(
                io.opentelemetry.api.common.AttributeKey.stringKey("casehub.step.outcome")))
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
        assertThat(spans.get(0).getAttributes().get(
                io.opentelemetry.api.common.AttributeKey.stringKey("casehub.step.outcome")))
                .isEqualTo("SKIPPED");
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn -pl yaml-step-runtime -am --batch-mode test -Dtest=OTelStepExecutionListenerTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL — `OTelStepExecutionListener` class not found

- [ ] **Step 3: Implement OTelStepExecutionListener**

Use `ide_create_file`:

```java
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
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn -pl yaml-step-runtime -am --batch-mode test -Dtest=OTelStepExecutionListenerTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: PASS — all 6 tests green

- [ ] **Step 5: Commit**

```bash
git add yaml-step-runtime/src/main/java/io/casehub/yaml/step/eval/OTelStepExecutionListener.java yaml-step-runtime/src/test/java/io/casehub/yaml/step/eval/OTelStepExecutionListenerTest.java
git commit -m "feat(#1035): add OTelStepExecutionListener with span-per-step and audit attributes"
```

### Task 4: Wire composite listener in PlaybookRunnerCore

**Files:**
- Modify: `yaml-step-runtime/src/main/java/io/casehub/yaml/step/runner/PlaybookRunnerCore.java:306-307`

**Interfaces:**
- Consumes: `CompositeStepExecutionListener` from Task 1, `OTelStepExecutionListener` from Task 3
- Produces: wired evaluator with both trace collection and OTel spans

- [ ] **Step 1: Modify PlaybookRunnerCore wiring**

At line 306-307, change:
```java
var evaluator = new StructuralStepEvaluator(conditionEvaluator, scope, templateRegistry)
                        .withListener(traceCollector)
```
to:
```java
var evaluator = new StructuralStepEvaluator(conditionEvaluator, scope, templateRegistry)
                        .withListener(new CompositeStepExecutionListener(traceCollector, new OTelStepExecutionListener()))
```

Add import: `import io.casehub.yaml.step.eval.CompositeStepExecutionListener;`
Add import: `import io.casehub.yaml.step.eval.OTelStepExecutionListener;`

- [ ] **Step 2: Run existing playbook tests to verify no regressions**

Run: `mvn -pl yaml-step-runtime -am --batch-mode test -Dsurefire.failIfNoSpecifiedTests=false`
Expected: BUILD SUCCESS — all existing tests pass unchanged (OTel creates no-op spans without SDK)

- [ ] **Step 3: Commit**

```bash
git add yaml-step-runtime/src/main/java/io/casehub/yaml/step/runner/PlaybookRunnerCore.java
git commit -m "feat(#1035): wire OTelStepExecutionListener via CompositeStepExecutionListener"
```

## References

- [2026-12-02-otel-step-spans-design.md] — design spec this plan implements
- [StepExecutionListener.java] — hook interface
- [StepTraceCollector.java] — existing listener (trace tree builder, occupies single slot)
- [StructuralStepEvaluator.java:37,75] — single listener field, `withListener()`
- [PlaybookRunnerCore.java:300-309] — manual evaluator construction and listener wiring
- [CatalogStepRunner.java:15] — `AUDIT_METADATA_KEY` constant
- [PlaybookRunnerCore.java:748-766] — `resolveStepType()` switch
- [GitHub #1034] — audit label surfacing in executionMetadata
- [GitHub #1035] — this issue
