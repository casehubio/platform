# Wire RECOVERED trace outcome for recovery steps

**Issue:** casehubio/platform#997
**Depends on:** #986 (recoverable failure mechanism)

## Problem

When a step fails and recovery succeeds, the trace shows two sibling nodes (FAILED + EXECUTED) instead of a single RECOVERED node with the recovery sub-playbook's trace as a child. The infrastructure exists (#986 added `StepOutcome.RECOVERED`, the recovery-aware `StepTraceCollector.exitStep` overload, and `RecoveryOutcome.subResult()`) but isn't wired into the step loop.

The root cause: `StructuralStepEvaluator.evaluateInternal()` unconditionally calls `beforeStep()` and `afterStep()` on the listener. When the step fails, `afterStep` emits a FAILED trace node. If recovery succeeds and the step is re-evaluated, a second `beforeStep`/`afterStep` pair emits an EXECUTED node. The step loop in `PlaybookRunnerCore.executeSteps()` has no way to intercept or suppress these listener calls.

## Design

### Approach: Suppress-and-commit

Three changes, two classes, no new classes.

### 1. StepTraceCollector — one-shot afterStep suppression

Add a `suppressAfterStep` boolean field (default false). When `suppressNextAfterStep()` is called, the next `afterStep()` invocation resets the flag and returns immediately — the Frame stays open on the stack. The step loop then commits the node directly via the existing `exitStep(action, outcome, detail, recoveryTrace)` overload.

```java
private boolean suppressAfterStep = false;

public synchronized void suppressNextAfterStep() {
    this.suppressAfterStep = true;
}
```

In `afterStep()`, check the flag before the existing logic:
```java
if (suppressAfterStep) {
    suppressAfterStep = false;
    return;
}
```

The step completion notifier (`stepCompletionNotifier.accept()`) is NOT called when suppressed — it fires later when the step loop commits the final outcome (RECOVERED or FAILED). The simulation checker is similarly deferred — the step loop derives the action/outcome when committing.

### 2. StructuralStepEvaluator — quiet evaluation

Add `evaluateQuietly(ResolvedStep, VariableResolver, StepRunner)`: same as `evaluate()` but skips `beforeStep`/`afterStep` listener calls. Capture collection and result recording still happen.

Implementation: add a `boolean trace` parameter to `evaluateInternal()`:
```java
private Result evaluateInternal(ResolvedStep step, StepContext ctx, StepRunner runner, boolean trace) {
    if (trace && listener != null) { listener.beforeStep(step); }
    // ... dispatch, decorators (unchanged) ...
    if (trace && listener != null) { listener.afterStep(step, result, Map.of()); }
    // ... capture, recordResult (unchanged) ...
}
```

The existing `evaluate()` calls `evaluateInternal(step, ctx, runner, true)`. The new `evaluateQuietly()` calls `evaluateInternal(step, ctx, runner, false)`.

### 3. PlaybookRunnerCore.executeSteps() — recovery trace wiring

The step loop changes from:

```java
Result result = evaluator.evaluate(step, resolver, stepRunner);
if (!result.isSuccess() && result instanceof Result.Failure failure
        && !failureHandlers.isEmpty()) {
    RecoveryOutcome recovery = attemptRecovery(failure, step, i, recoveryState);
    if (recovery.recovered()) {
        if (!recovery.outputVars().isEmpty()) {
            // ... use output vars
            result = Result.of(recovery.outputVars());
        } else {
            result = evaluator.evaluate(step, resolver, stepRunner);
        }
    } else if (recovery.terminalFailure() != null) {
        result = recovery.terminalFailure();
    }
}
```

To:

```java
boolean mayRecover = !failureHandlers.isEmpty();
if (mayRecover) {
    traceCollector.suppressNextAfterStep();
}

Result result = evaluator.evaluate(step, resolver, stepRunner);

if (!mayRecover) {
    // No recovery handlers — afterStep ran normally, nothing to do
} else if (result.isSuccess()) {
    // Step succeeded on first try — commit trace as normal
    String action = step instanceof ResolvedStep.PluginStep ps ? ps.actionName() : null;
    StepOutcome outcome = deriveOutcome(step, result, simChecker);
    traceCollector.exitStep(action, outcome, Map.of());
    notifyStepCompletion(step, result, stepNotifier);
} else if (result instanceof Result.Failure failure) {
    RecoveryOutcome recovery = attemptRecovery(failure, step, i, recoveryState);
    if (recovery.recovered()) {
        StepTraceNode subTrace = recovery.subResult() != null
                                 ? recovery.subResult().trace() : null;
        String action = step instanceof ResolvedStep.PluginStep ps
                        ? ps.actionName() : null;
        if (!recovery.outputVars().isEmpty()) {
            traceCollector.exitStep(action, StepOutcome.RECOVERED, Map.of(), subTrace);
            // ... accumulate output vars, update resolver, result ...
        } else {
            result = evaluator.evaluateQuietly(step, resolver, stepRunner);
            StepOutcome outcome = result.isSuccess()
                                  ? StepOutcome.RECOVERED : StepOutcome.FAILED;
            traceCollector.exitStep(action, outcome, Map.of(), subTrace);
            notifyStepCompletion(step, result, stepNotifier);
        }
    } else {
        // Recovery failed — commit as FAILED
        String action = step instanceof ResolvedStep.PluginStep ps
                        ? ps.actionName() : null;
        traceCollector.exitStep(action, StepOutcome.FAILED, Map.of());
        if (recovery.terminalFailure() != null) {
            result = recovery.terminalFailure();
        }
    }
} else {
    // Non-Failure failure (shouldn't happen) — commit as FAILED
    traceCollector.exitStep(null, StepOutcome.FAILED, Map.of());
}
```

`deriveOutcome()` and `notifyStepCompletion()` are private helpers extracted from the existing `afterStep()` logic (simulation checking, step completion notification). ~10 lines each.

### Trace shape

**Before (current):**
```
playbook
├── step-a  EXECUTED
├── step-b  FAILED      ← first evaluation
├── step-b  EXECUTED    ← re-evaluation after recovery
├── step-c  EXECUTED
```

**After:**
```
playbook
├── step-a  EXECUTED
├── step-b  RECOVERED
│   └── recovery-playbook  EXECUTED  ← sub-playbook trace
│       └── fix-step  EXECUTED
├── step-c  EXECUTED
```

### Edge cases

- **No failure handlers configured:** `mayRecover` is false, `suppressNextAfterStep()` is never called. Zero behavioral change — the existing path runs unchanged.
- **Step succeeds on first try with handlers configured:** Suppress fires, step succeeds, step loop commits as EXECUTED. Same trace as before.
- **Recovery fails:** Suppress fires, step fails, recovery fails, step loop commits as FAILED. Same trace as if no recovery was attempted.
- **Re-evaluation after recovery also fails:** `evaluateQuietly()` returns failure, step loop commits as FAILED with the sub-playbook trace still attached (shows the recovery was attempted).
- **PromptUser recovery (output vars provided):** No re-evaluation needed. Single RECOVERED node, no sub-playbook trace (subResult is null for PromptUser).

## Testing

### Unit tests (StepTraceCollectorTest)

1. **suppressAndCommitRecovered** — `suppressNextAfterStep()`, `enterStep()`, `exitStep(action, RECOVERED, detail, subTrace)`. Assert: single root child with outcome RECOVERED and sub-trace as child.
2. **suppressThenFailed** — suppress, enter, commit as FAILED. Assert: single FAILED root child.
3. **suppressWithSuccessfulStep** — suppress, enter via `beforeStep()`, call `afterStep()` (suppressed), then `exitStep(EXECUTED)`. Assert: single EXECUTED root child.
4. **suppressIsOneShot** — suppress, first `afterStep()` suppressed, second `afterStep()` runs normally. Assert: flag resets after first suppression.

### Integration test (PlaybookRunnerCoreTest)

5. **recoveryProducesRecoveredTraceWithSubPlaybook** — configure a `FailureRecoveryHandler` returning `RunPlaybook`, run a playbook where step fails and recovery sub-playbook succeeds. Assert: trace has single RECOVERED node with sub-playbook trace as child, no FAILED or EXECUTED siblings.

## References

- `StepTraceCollector.java:92-108` — recovery-aware `exitStep` overload (added by #986)
- `StepOutcome.java:9` — `RECOVERED` enum value (added by #986)
- `PlaybookRunnerCore.java:302-321` — step loop recovery block (wiring target)
- `PlaybookRunnerCore.java:357-417` — `attemptRecovery()` method
- `RecoveryOutcome.java` — `subResult()` carries sub-playbook trace
- `StructuralStepEvaluator.java:111-139` — `evaluateInternal()` with listener calls
