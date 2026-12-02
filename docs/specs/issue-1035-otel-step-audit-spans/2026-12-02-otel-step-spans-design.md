---
title: "OTel Span Attributes for Step Execution"
date: 2026-12-02
issue: casehubio/platform#1035
branch: issue-1035-otel-step-audit-spans
---

# OTel Span Attributes for Step Execution

## Problem

The `#@audit` annotation is parsed, resolved onto `ResolvedStep`, and surfaced in `Result.executionMetadata` (#1034). But there is no OpenTelemetry infrastructure in the codebase — no dependency, no spans, no instrumentation. Downstream observability tools cannot trace step execution or see audit labels without manual log scraping.

## Design

### New classes in `yaml-step-runtime`

**`CompositeStepExecutionListener`** (`io.casehub.yaml.step.eval`)
- Implements `StepExecutionListener`
- Constructor: `CompositeStepExecutionListener(StepExecutionListener... listeners)`
- Delegates `beforeStep`, `afterStep`, `onBackgroundFailure` to all listeners in order
- Solves the single-listener slot constraint on `StructuralStepEvaluator`

**`OTelStepExecutionListener`** (`io.casehub.yaml.step.eval`)
- Implements `StepExecutionListener`
- Uses `GlobalOpenTelemetry.getTracer("casehub-yaml-step-runtime")`
- `beforeStep()`: starts a span, pushes to a thread-local stack
- `afterStep()`: pops the span, sets attributes, ends the span
- Thread-local span stack handles nested steps (block → plugin)

Span naming:
- Plugin steps: `step:{actionName}` (e.g. `step:greet`)
- Structural steps: `step:{type}` (e.g. `step:block`, `step:if-else`)

Span attributes:
| Attribute | Value | When |
|-----------|-------|------|
| `casehub.step.name` | step name | always (when non-null) |
| `casehub.step.type` | PluginStep, BlockStep, etc. | always |
| `casehub.step.action` | action name | plugin steps only |
| `casehub.step.outcome` | SUCCESS, FAILURE, SKIPPED | always |
| `casehub.step.audit` | audit label | when present in executionMetadata |

On failure: sets span status to `ERROR` with the failure message.

### Dependency change

Add to `yaml-step-runtime/pom.xml`:
```xml
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-api</artifactId>
</dependency>
```
Version managed by Quarkus BOM (3.39.3). No-op when no SDK on classpath.

### Wiring change

In `PlaybookRunnerCore` (lines 300-309), change from:
```java
evaluator.withListener(traceCollector)
```
to:
```java
evaluator.withListener(new CompositeStepExecutionListener(traceCollector, new OTelStepExecutionListener()))
```

### Consumer activation

Consumers add `quarkus-opentelemetry` to their own `pom.xml` to activate span export. Without it, `GlobalOpenTelemetry` returns no-op implementations — zero overhead.

### Scope boundary

This design covers step execution spans only. It does NOT cover:
- Playbook-level root spans (future work)
- OTel metrics (Micrometer already handles metrics via `platform-observability-core`)
- Propagation of trace context across service boundaries

## Testing

- `CompositeStepExecutionListener`: unit test verifying delegation to multiple listeners in order
- `OTelStepExecutionListener`: unit test with `opentelemetry-sdk-testing` — verify span creation, attribute population, audit label enrichment, nested span stacking, and no-op behavior
- Integration: verify `PlaybookRunnerCore` wires the composite correctly (existing playbook tests should still pass)

## References

- `StepExecutionListener.java` — hook interface
- `StepTraceCollector.java` — existing listener (trace tree builder)
- `StructuralStepEvaluator.java:37,75` — single listener field, `withListener()`
- `PlaybookRunnerCore.java:300-309` — manual wiring
- `CatalogStepRunner.java:15` — `AUDIT_METADATA_KEY` constant
- `platform-observability-core/` — existing two-layer observability pattern (reference, not used here)
- casehubio/platform#1034 — audit label surfacing in executionMetadata
