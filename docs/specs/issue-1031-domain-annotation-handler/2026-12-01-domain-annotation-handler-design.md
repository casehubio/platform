# DomainAnnotationHandler: recursive step walking

**Issue:** casehubio/platform#1031
**Module:** yaml-step-runtime
**Package:** `io.casehub.yaml.step.catalog`

## Problem

After Walker resolves YAML steps into a `List<ResolvedStep>`, there is no mechanism for external code to process annotations attached to resolved steps. Annotations on nested steps (inside `block`, `parallel`, `try/catch`, `if-else`, `match`, `select`, `race`) are particularly inaccessible — any flat iteration of the top-level list misses them entirely.

## Design

### DomainAnnotationHandler (SPI)

A `@FunctionalInterface` that receives each annotated step:

```java
@FunctionalInterface
public interface DomainAnnotationHandler {
    void handle(ResolvedStep step);
}
```

**Contract:** Called once per step where `step.annotations()` is non-empty. The handler reads annotations from the step itself.

### Walker.callHandlers (recursive visitor)

```java
public static void callHandlers(List<ResolvedStep> steps, List<DomainAnnotationHandler> handlers)
```

Walks the resolved step tree depth-first. For each step:
1. If `annotations()` is non-empty, invoke every handler
2. Recurse into child steps via exhaustive `switch` on the sealed `ResolvedStep` hierarchy

**Structural containers and their children:**

| Step type | Children |
|-----------|----------|
| `BlockStep` | `steps()` |
| `ParallelStep` | `steps()` |
| `RaceStep` | `branches()` |
| `IfElseStep` | `thenSteps()`, `elseSteps()` |
| `TryCatchFinallyStep` | `trySteps()`, `catchSteps()`, `finallySteps()` |
| `MatchStep` | `cases()` → each `ResolvedMatchCase.steps()` |
| `SelectStep` | `branches()` → each `SelectBranch.steps()` |

**Leaf steps** (no recursion): `PluginStep`, `InvokeStep`, `BarrierStep`, `QuorumStep`, `ControlStep`, `AwaitStep`, `FusedPipelineStep`, `ErrorStep`.

### Tests

Two tests in `WalkerAnnotationTest`:

1. **`#@audit` inside `block:`** — resolve a block containing an annotated step, call handlers, verify the handler receives it
2. **`#@audit` inside `try:/catch:`** — resolve a try/catch with annotated steps in both branches, verify the handler receives both

## References

- `Walker.java` — existing resolution and `withAnnotations()` machinery
- `ResolvedStep.java` — sealed interface hierarchy with `annotations()` default method
- `WalkerAnnotationTest.java` — existing annotation test infrastructure
