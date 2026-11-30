# Await intervention step type

**Issue:** casehubio/platform#1026
**Depends on:** None

## Problem

Playbooks have distributed coordination primitives (select, barrier, quorum, signal, channel) that block on external resolution. A common case management pattern — "pause here, wait for external resolution, carry the response payload forward" — requires manual wiring of signals and notifications. There is no first-class step type for entering a pluggable wait state.

## Design

### YAML syntax

```yaml
- await:
    intervention: approval-gate
    description: "Approve deployment to production"
    context:
      environment: production
      version: "${var.version}"
  timeout: 24h
  name: deploy-approval
```

`await` is the structural key. `intervention:` is a sub-key identifying the resolution mechanism — the same pattern as `select` using `subscribe:`/`wait:` sub-keys. Future resolution mechanisms (signal, barrier unification) can be added as additional sub-keys without new top-level keywords.

### SPI types

All in `io.casehub.yaml.step.runner`, package-consistent with `UserInputProvider`, `FailureRecoveryHandler`, and `SimulationActivator`.

```java
@FunctionalInterface
public interface WaitProvider {
    WaitResult await(WaitRequest request);
}
```

```java
public record WaitRequest(String name, String description,
                          Map<String, Object> context, java.time.Duration timeout) {
    public WaitRequest {
        context = context != null ? Map.copyOf(context) : Map.of();
    }
}
```

```java
public sealed interface WaitResult {
    record Completed(Map<String, Object> payload) implements WaitResult {
        public Completed {
            payload = payload != null ? Map.copyOf(payload) : Map.of();
        }
    }
    record TimedOut(String name) implements WaitResult {}
    record Cancelled(String name, String reason) implements WaitResult {}
}
```

The provider is agnostic about what resolves the wait — human approval UI, agent decision, external callback, polling. The step loop calls `WaitProvider.await(request)` and blocks until the provider returns. The provider is responsible for timeout enforcement if `timeout` is non-null.

### Step catalog

New variant in `ResolvedStep`:

```java
record AwaitStep(String name, String interventionName, String description,
                 Map<String, Object> context,
                 Map<String, Object> decorators,
                 List<Annotation> annotations) implements ResolvedStep {
    public AwaitStep {
        context     = context != null ? Map.copyOf(context) : Map.of();
        decorators  = Map.copyOf(decorators);
        annotations = annotations != null ? List.copyOf(annotations) : List.of();
    }
}
```

Add `ResolvedStep.AwaitStep` to the sealed `permits` clause.

### Walker

Add `"await"` to the structural key set at line 261 (alongside `block`, `parallel`, `try`, etc.).

Parse in the structural dispatch section:

```java
if ("await".equals(structuralType)) {
    var awaitMap = (Map<String, Object>) structuralValue;
    String intervention = (String) awaitMap.get("intervention");
    if (intervention == null) {
        // error: await requires 'intervention' sub-key
    }
    String description = (String) awaitMap.get("description");
    Map<String, Object> context = (Map<String, Object>) awaitMap.getOrDefault("context", Map.of());
    return new ResolvedStep.AwaitStep(stepName, intervention, description, context, decorators);
}
```

### Evaluator

New `evaluateAwait()` method in `StructuralStepEvaluator`:

1. Resolve `${var}` references in `description` and `context` values via the resolver
2. Extract `timeout` from the step's decorators (parsed via `DurationParser`, same as barrier/quorum)
3. Build `WaitRequest(interventionName, resolvedDescription, resolvedContext, timeout)`
4. Call `waitProvider.await(request)` — blocks until resolved
5. Map result:
   - `Completed(payload)` → `Result.of(payload)` — payload becomes step output, available as `${capture.fieldName}` via `capture:` decorator
   - `TimedOut(name)` → `Result.failed("Intervention '" + name + "' timed out", "timeout")`
   - `Cancelled(name, reason)` → `Result.failed("Intervention '" + name + "' cancelled: " + reason, "cancelled")`

### WaitProvider injection

Passed to `StructuralStepEvaluator` via `withWaitProvider(WaitProvider)` — same immutable-copy pattern as `withListener()` and `withCaptureCollector()`. `PlaybookRunnerCore` accepts `WaitProvider` as a constructor parameter, passes it through to the evaluator.

### Default implementation

`NoOpWaitProvider` — always returns `Cancelled(name, "no wait provider configured")`. Fail-closed. Installed by default when no provider is explicitly configured. Same pattern as `NoOpPreferenceStore`.

### Trace

`PlaybookRunnerCore.resolveStepType()` returns `"await"` for `AwaitStep`. Normal `beforeStep`/`afterStep` lifecycle — no special trace handling needed. The trace shows the step name, type `"await"`, outcome (EXECUTED on Completed, FAILED on TimedOut/Cancelled), and duration covering the full wait.

### Compiler

Extend `AwaitCompiler` to handle `intervention:` sub-key alongside existing `signal:`/`barrier:` sub-keys. Maps to SWF `ListenTask` with the intervention name as the event source identifier.

### Edge cases

- **No WaitProvider configured:** `NoOpWaitProvider` returns Cancelled — step fails with a clear error message. The playbook does not hang.
- **Timeout decorator absent:** `WaitRequest.timeout` is null. The provider decides whether to wait indefinitely or apply a default.
- **Provider throws:** Exception propagates as `Result.failed(e.getMessage())` — same as other step types.
- **Variable resolution in context:** Context values containing `${var.x}` are resolved before the request is built. Unresolvable variables throw per normal resolver behavior.

## Testing

### Unit tests

1. **AwaitStep Walker parsing** — YAML with `await: { intervention: gate }` resolves to `AwaitStep` with correct fields.
2. **AwaitStep Walker validation** — YAML with `await: {}` (missing `intervention:`) produces an error.
3. **evaluateAwait with Completed** — WaitProvider returns `Completed(payload)` → step result is success with payload as output.
4. **evaluateAwait with TimedOut** — WaitProvider returns `TimedOut` → step result is failure with timeout category.
5. **evaluateAwait with Cancelled** — WaitProvider returns `Cancelled` → step result is failure with cancelled category.
6. **evaluateAwait with NoOpWaitProvider** — default provider returns Cancelled with "no wait provider configured".
7. **Variable resolution in context** — context values with `${var.x}` are resolved before WaitRequest is built.

### Integration test

8. **End-to-end playbook with await intervention** — playbook with an await step, configured WaitProvider that returns Completed with payload. Assert: playbook succeeds, payload available via capture, trace shows await step with EXECUTED outcome.

## References

- `Walker.java:261` — structural key dispatch
- `StructuralStepEvaluator.java:509-596` — `evaluateSelect()` as pattern for wait-based step evaluation
- `ResolvedStep.java:8-22` — sealed interface permits clause
- `UserInputProvider.java` — existing SPI pattern in yaml-step-runtime
- `FailureRecoveryHandler.java` — existing SPI pattern
- `AwaitCompiler.java` — compiler-level await handling
- `PlaybookRunnerCore.java:685` — `resolveStepType()` switch
- GitHub #1026
