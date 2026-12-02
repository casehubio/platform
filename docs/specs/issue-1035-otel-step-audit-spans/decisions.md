# Decisions — #1035 OTel Step Audit Spans

## D1: Listener slot — composite listener

**Choice:** Create `CompositeStepExecutionListener` that delegates to multiple listeners
**Alternatives:**
- Extend StepTraceCollector with OTel — couples trace collection with OTel
- Change evaluator to `List<Listener>` — most invasive, touches evaluator API
**Rationale:** Keeps OTel and trace collection as separate concerns. PlaybookRunnerCore wires both into the composite. No change to StructuralStepEvaluator's API.
**Trade-offs:** One extra object allocation (the composite) per evaluator construction
**Sources:** `StructuralStepEvaluator.java:37` (single listener field), `StepTraceCollector.java` (current occupant)
**Exploration:** quick
**Status:** captured

## D2: Module placement — in yaml-step-runtime

**Choice:** Add `opentelemetry-api` dependency to `yaml-step-runtime`
**Alternatives:**
- New `yaml-step-otel` module — keeps OTel out of core but requires ServiceLoader/SPI discovery
- In `platform-observability-core` — wrong dependency direction (doesn't depend on yaml-step-runtime)
**Rationale:** OTel API is designed as a lightweight always-available dependency (~1MB). No-op when no SDK present. Zero overhead. Simplest wiring — PlaybookRunnerCore just creates the listener.
**Trade-offs:** Adds opentelemetry-api as a transitive dependency to all yaml-step-runtime consumers
**Sources:** OTel API design philosophy (no-op without SDK), `PlaybookRunnerCore.java:300-309` (manual wiring)
**Exploration:** quick
**Status:** captured

## D3: Span scope — all steps

**Choice:** Create OTel spans for every step execution, not just audit-annotated ones
**Alternatives:**
- Audit-annotated only — minimal footprint but loses execution trace context
**Rationale:** A full span tree gives complete execution tracing. Audit label becomes one attribute among potentially many on a rich span. The span tree mirrors the StepTraceNode tree but in OTel format.
**Trade-offs:** More spans generated (no-op without SDK, so only relevant when OTel is active)
**Sources:** `StepTraceCollector.java` (already builds full trace tree — OTel spans parallel this)
**Exploration:** quick
**Status:** captured
