# Cross-Intent Collision Detection

Parent: casehubio/platform#1078
Design: `docs/specs/issue-1052-normalisation-engine/2026-12-08-intent-normaliser-design.md` §5.3

## Problem

When a variation is registered for intent A, it might accidentally match intent B in the mechanical tier. Without collision detection, the learning loop can silently corrupt the variation corpus — a confirmed phrasing for "check balance" could match "transfer funds" on subsequent encounters.

## Design

### Modify TemplateBackedIntentFeedback (intent-normaliser)

Add `UnifiedTemplateRegistry` as a dependency and check for collisions before registering:

```java
@Override
public void confirm(final IntentResolution.Resolved resolved, final String originalText) {
    // ... null checks ...

    String namespace = resolved.intent().namespace();
    String intentName = resolved.intent().name();

    // Collision check: test the original text against all intents
    List<CollisionDetector.Collision> collisions = CollisionDetector.detect(
            List.of(originalText), Map.of(), namespace, intentName, registry);

    if (!collisions.isEmpty()) {
        LOG.warning("Collision detected — variation '" + originalText
                + "' for intent '" + intentName + "' matches '"
                + collisions.get(0).collidingTemplate() + "' in namespace '"
                + collisions.get(0).collidingNamespace() + "' — registration rejected");
        return;
    }

    corpusRegistry.resolve(namespace)
            .ifPresentOrElse(
                    corpus -> corpus.register(intentName, Set.of(originalText)),
                    () -> LOG.warning("No variation corpus for namespace '"
                            + namespace + "' — skipping confirmation"));
}
```

`CollisionDetector.detect()` with `Map.of()` for `sourceVariables` is correct for runtime-confirmed concrete strings — there are no `${variable}` placeholders to substitute.

### Why inline, not a decorator

Collision detection is a safety gate that must always run before variation registration. It's not an optional cross-cutting concern like auto-promotion (which is configurable). Making it intrinsic to `TemplateBackedIntentFeedback` ensures it can't be accidentally disabled or mis-ordered.

## Acceptance criteria

1. Collision check runs before every variation registration
2. Collisions rejected with a warning log — not registered
3. `CollisionDetector` from template-registry-api reused
4. Tests with intentional cross-intent collision scenarios

## References

- `CollisionDetector.java` (template-registry-api:9) — static `detect()` method
- `TemplateBackedIntentFeedback.java` (intent-normaliser) — confirm() implementation from #1076
- `UnifiedTemplateRegistry.java` (template-registry-api) — `matchStructural()` used by CollisionDetector
- `2026-12-08-intent-normaliser-design.md` §5.3 — parent design for collision detection
