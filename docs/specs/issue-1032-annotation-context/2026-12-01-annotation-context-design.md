# AnnotationContext: wire document metadata through Walker

**Issue:** casehubio/platform#1032
**Module:** yaml-step-runtime
**Package:** `io.casehub.yaml.step.catalog`

## Problem

`DomainAnnotationHandler.handle(ResolvedStep)` receives no information about the document being processed. Handlers that need to behave differently for goals, plugins, or playbooks have no way to distinguish them.

## Design

### AnnotationContext record

```java
public record AnnotationContext(String documentType, Map<String, Object> metadata) {
    public static final AnnotationContext UNKNOWN = new AnnotationContext("unknown", Map.of());
}
```

- `documentType`: `"goal"`, `"plugin"`, `"playbook"`, or `"unknown"`
- `metadata`: caller-provided key-value pairs (e.g. goal name, plugin name)
- `UNKNOWN` sentinel for callers that don't have document context

### DomainAnnotationHandler signature change

```java
@FunctionalInterface
public interface DomainAnnotationHandler {
    void handle(ResolvedStep step, AnnotationContext context);
}
```

### Walker.callHandlers overloads

Existing 2-arg overload delegates to 3-arg with `AnnotationContext.UNKNOWN`:

```java
public static void callHandlers(List<ResolvedStep> steps, List<DomainAnnotationHandler> handlers) {
    callHandlers(steps, handlers, AnnotationContext.UNKNOWN);
}

public static void callHandlers(List<ResolvedStep> steps, List<DomainAnnotationHandler> handlers, AnnotationContext context) {
    // existing recursive walk, passes context to handler.handle(step, context)
}
```

### Caller adoption

`PlaybookRunnerCore` can pass `new AnnotationContext("playbook", Map.of())` when it adopts `callHandlers`. Consumer repos (GoalYamlParser, PluginParser) adopt in their own PRs.

## References

- `Walker.java:96-128` — existing callHandlers from #1031
- `DomainAnnotationHandler.java` — current 1-arg handle signature
- `PlaybookRunnerCore.java:547` — primary production caller of Walker.resolve
- [GitHub #1031] — created the handler infrastructure this builds on
- [GitHub #1032] — focal issue
