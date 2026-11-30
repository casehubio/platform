# Generic Handler Dispatch Registry — Design Spec

**Issue:** casehubio/platform#1016
**Branch:** issue-1016-handler-dispatch-registry
**Date:** 2026-11-30

## Problem

20 instances across 9 repos reimplement the same command-style dispatch pattern:
a registry of handlers looked up by name or predicate and invoked with a typed
context. Each repo has its own types — `CallbackDispatcher`, `MatcherRegistry`,
`InvokeHandler`, `PlaybookCompiler.registry`, etc.

## Solution

Four types in `platform-api` (`io.casehub.platform.api.handler`), zero
dependencies, pure Java. Three concrete registry classes sharing a common
handler interface.

## Types

### Handler<C, R>

```java
@FunctionalInterface
public interface Handler<C, R> {
    R handle(C context);
}
```

The unifying type. All registries store and dispatch through this interface.
`C` is the context (input), `R` is the result.

### VoidHandler<C>

```java
@FunctionalInterface
public interface VoidHandler<C> extends Handler<C, Void> {

    void accept(C context);

    @Override
    default Void handle(C context) {
        accept(context);
        return null;
    }
}
```

Convenience type for command-style dispatch where handlers return nothing.
Lambda target is `accept(C)`, avoiding the `return null` boilerplate of
`Handler<C, Void>`.

### NamedHandlerRegistry<C, R>

Name-based O(1) dispatch via ConcurrentHashMap.

```java
public class NamedHandlerRegistry<C, R> {

    void register(String name, Handler<C, R> handler);

    R dispatch(String name, C context);

    boolean contains(String name);

    Set<String> names();

    int size();

    boolean isEmpty();
}
```

**Behaviour:**
- `register()` overwrites any existing handler for the same name (last-writer-wins).
  This matches CDI `@Alternative` semantics where a higher-priority bean replaces
  a lower one.
- `dispatch()` throws `IllegalArgumentException` if no handler is registered for
  the name. Callers that need "maybe" semantics check `contains()` first.
- `names()` returns an unmodifiable snapshot.
- Thread-safe via ConcurrentHashMap.

### ScopedHandlerRegistry<C, R, K>

Scoped name-based O(1) dispatch with global fallback.

```java
public class ScopedHandlerRegistry<C, R, K> {

    void register(K scope, String name, Handler<C, R> handler);

    void registerGlobal(String name, Handler<C, R> handler);

    R dispatch(K scope, String name, C context);

    boolean contains(K scope, String name);

    Set<String> names(K scope);
}
```

**Behaviour:**
- `dispatch()` resolves scope-specific first, then global fallback. Throws
  `IllegalArgumentException` if neither exists.
- `contains()` returns true if either scope-specific or global handler exists.
- `names(scope)` returns the union of scope-specific and global names.
- Two-level fallback only (scope → global). No hierarchical scope chains.
- Thread-safe. Internally: `ConcurrentHashMap<K, ConcurrentHashMap<String, Handler>>`
  for scoped, plus a separate `ConcurrentHashMap<String, Handler>` for globals.

### MatchingHandlerRegistry<C, R>

Predicate-based O(n) dispatch with explicit priority ordering.

```java
public class MatchingHandlerRegistry<C, R> {

    void register(Handler<C, R> handler, Predicate<C> matcher);

    void register(Handler<C, R> handler, Predicate<C> matcher, int priority);

    R dispatch(C context);

    List<R> dispatchAll(C context);

    int size();

    boolean isEmpty();
}
```

**Behaviour:**
- `register(handler, matcher)` registers with default priority 0.
- `register(handler, matcher, priority)` — lower number = higher priority.
  Matches with equal priority are ordered by registration sequence.
- `dispatch()` invokes the first matching handler (by priority). Throws
  `IllegalArgumentException` if no handler matches.
- `dispatchAll()` invokes all matching handlers in priority order and returns
  their results. Returns empty list if none match.
- Thread-safe via CopyOnWriteArrayList sorted by priority.

## Package

`io.casehub.platform.api.handler` in the `platform-api` module.

This follows platform-api conventions: zero dependencies, pure Java. The
package holds all four types (Handler, VoidHandler, NamedHandlerRegistry,
ScopedHandlerRegistry, MatchingHandlerRegistry).

## Migration Scope

20 instances across 9 repos. Each repo gets its own child issue:

| Repo | Issue | Instances | Notes |
|------|-------|-----------|-------|
| platform | #1017 | 6 | Build generic types + migrate platform instances |
| connectors | connectors#385 | 2 | |
| engine | engine#1377 | 1 | |
| agency | agency#555 | 3 | |
| claudony | claudony#303 | 1 | |
| iot | iot#155 | 1 | |
| life | life#153 | 1 | |
| casehub-ops | casehub-ops#249 | 1 | |
| neocortex | neocortex#1256 | 1 | Multi-match variant |

**Explicitly excluded:** `CloudEventTypeDispatcher` — uses CDI qualifier
mechanism, different pattern.

## Migration Strategy

Each instance follows the same migration:

1. Identify the existing handler type and dispatch pattern
2. Determine which generic registry fits (Named, Scoped, or Matching)
3. Replace the ad-hoc registry with the generic type, parameterised to
   the existing context and result types
4. Remove the now-redundant local handler interface if the generic
   Handler<C,R> or VoidHandler<C> serves as a drop-in

Some instances will keep their domain-specific handler interface (e.g.,
`StepCompiler` has a richer API than `Handler<C,R>`). In those cases,
the registry infrastructure is replaced but the handler type stays.

## Testing

Each registry class gets unit tests covering:

- Register and dispatch happy path
- Dispatch with missing handler → IllegalArgumentException
- Overwrite semantics (last-writer-wins for Named/Scoped)
- Thread safety (concurrent register + dispatch)
- VoidHandler lambda ergonomics
- ScopedHandlerRegistry scope-then-global fallback
- MatchingHandlerRegistry priority ordering
- MatchingHandlerRegistry dispatchAll with mixed matches
- Empty registry dispatch → IllegalArgumentException

## References

- casehubio/platform#1016 — parent issue
- casehubio/platform#1017 — platform migration child issue
- `PlaybookCompiler.java` — existing name-based dispatch (LinkedHashMap)
- `MatcherRegistry.java` — existing name-based dispatch (static ConcurrentHashMap)
- `CallbackDispatcher.java` — existing two-level name-based dispatch
- `InvokeHandler.java` — existing predicate-based dispatch (supports/create)
- `McpResourceRegistry.java` — existing name-based with builder registration
- `ExpressionEngineRegistry.java` — existing register/resolve SPI
- `EventRouter.java` — existing predicate-based dispatch (MatchPattern + guard)
