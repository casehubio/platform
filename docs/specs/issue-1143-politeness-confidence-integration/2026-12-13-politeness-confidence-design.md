# Design: PolitenesDegree → ConfidenceScore integration

**Issue:** casehubio/platform#1143
**Branch:** issue-1143-politeness-confidence-integration
**Date:** 2026-12-13
**Scale:** S / Med
**Depends on:** casehubio/platform#1072 (PolitenessTextNormaliser, PolitenesDegree)

---

## 1. Purpose

Wire the `PolitenesDegree` classification into `TemplateBackedIntentNormaliser` so that
hedged input (POLITE, DEFERENTIAL, EXCESSIVE) produces a lower `ConfidenceScore` than
the same intent expressed directly. The adjustment is opt-in and configurable.

---

## 2. Decision

**Inject `PolitenessTextNormaliser` optionally into `TemplateBackedIntentNormaliser`.**
`resolve(originalText, namespace)` calls `analyse(originalText)` before the registry
match to capture the degree, then multiplies the raw match score before passing it to
`ConfidenceScore.of()`. The policy (four multipliers, one per degree) lives in a new
`PolitenessPenaltyPolicy` record.

**Alternatives considered:**
- Caller supplies degree via overloaded `resolve()` / `ResolveContext` — rejected: breaks
  the `IntentNormaliser` interface and shifts responsibility to every caller.

**Constraint:** `resolve()` must receive the **original** (pre-normalisation) text, not
the already-stripped form. If the caller pre-normalises, `analyse()` always returns
`DIRECT` and the multiplier is 1.0 — a silent no-op. This is documented behaviour, not
a bug.

---

## 3. New type: PolitenessPenaltyPolicy

```java
// platform-api/src/main/java/io/casehub/platform/api/nlp/PolitenessPenaltyPolicy.java
public record PolitenessPenaltyPolicy(
        double direct,
        double polite,
        double deferential,
        double excessive
) {
    public PolitenessPenaltyPolicy {
        validate(direct, "direct");
        validate(polite, "polite");
        validate(deferential, "deferential");
        validate(excessive, "excessive");
    }

    public static PolitenessPenaltyPolicy defaults() {
        return new PolitenessPenaltyPolicy(1.0, 0.97, 0.88, 0.75);
    }

    public double multiplierFor(PolitenesDegree degree) {
        return switch (degree) {
            case DIRECT      -> direct;
            case POLITE      -> polite;
            case DEFERENTIAL -> deferential;
            case EXCESSIVE   -> excessive;
        };
    }

    private static void validate(double v, String name) {
        if (v < 0.0 || v > 1.0)
            throw new IllegalArgumentException(name + " multiplier must be in [0.0, 1.0]");
    }
}
```

Lives in `platform-api` alongside `PolitenesDegree` and `ConfidenceScore`.

---

## 4. Changes to TemplateBackedIntentNormaliser

### 4.1 New fields

```java
@Nullable private final PolitenessTextNormaliser politenessNormaliser;
private final PolitenessPenaltyPolicy penaltyPolicy;
```

### 4.2 CDI constructor

Use `jakarta.enterprise.inject.Instance` for optional injection:

```java
@Inject
public TemplateBackedIntentNormaliser(UnifiedTemplateRegistry registry,
                                       CalibrationStore calibrationStore,
                                       Instance<PolitenessTextNormaliser> politeness) {
    this(registry, DEFAULT_AMBIGUITY_MARGIN, calibrationStore,
         politeness.isResolvable() ? politeness.get() : null,
         PolitenessPenaltyPolicy.defaults());
}
```

### 4.3 Package-private test constructor

```java
TemplateBackedIntentNormaliser(UnifiedTemplateRegistry registry,
                                double ambiguityMargin,
                                CalibrationStore calibrationStore,
                                @Nullable PolitenessTextNormaliser politenessNormaliser,
                                PolitenessPenaltyPolicy penaltyPolicy) {
    this.registry              = Objects.requireNonNull(registry);
    this.ambiguityMargin       = ambiguityMargin;
    this.calibrationStore      = Objects.requireNonNull(calibrationStore);
    this.politenessNormaliser  = politenessNormaliser;
    this.penaltyPolicy         = Objects.requireNonNull(penaltyPolicy);
}
```

The existing two-parameter test constructor delegates to this one with `null` normaliser
and `defaults()` policy.

### 4.4 Score adjustment in resolveMatched

Add a private helper and wire it into `resolveMatched`:

```java
private double adjustedScore(String originalText, double rawScore) {
    if (politenessNormaliser == null) return rawScore;
    PolitenesDegree degree = politenessNormaliser.analyse(originalText).degree();
    return rawScore * penaltyPolicy.multiplierFor(degree);
}
```

In `resolveMatched`, replace `best.score()` with `adjustedScore(text, best.score())`:

```java
// single match
return new IntentResolution.Resolved(
        toIntent(best.templateName(), namespace, best.fields().keySet()),
        ConfidenceScore.of(adjustedScore(text, best.score()),
                           state.autoThreshold(), state.confirmThreshold()),
        best.fields());

// ambiguous candidates: each candidate score is adjusted independently
List<IntentResolution.Resolved> candidates = competing.stream()
        .map(c -> new IntentResolution.Resolved(
                toIntent(c.templateName(), namespace, Set.of()),
                ConfidenceScore.of(adjustedScore(text, c.score()),
                                   state.autoThreshold(), state.confirmThreshold()),
                Map.of()))
        .toList();
```

`resolveMatched` gains the `text` parameter (passed down from `resolve()`).

---

## 5. Module placement

| New type | Module |
|---|---|
| `PolitenessPenaltyPolicy` | `platform-api` (alongside `PolitenesDegree`) |
| Changes to `TemplateBackedIntentNormaliser` | `intent-normaliser` |

No new modules. No new compile-time dependency edges (`platform-api` is already a
dependency of `intent-normaliser`).

---

## 6. Tests

### 6.1 PolitenessPenaltyPolicyTest (new, in platform-api)
- `defaults()` returns expected multipliers
- `multiplierFor(DIRECT)` = 1.0, etc.
- Constructor rejects values outside [0.0, 1.0]

### 6.2 TemplateBackedIntentNormaliserTest (extend existing)
- **Without normaliser:** score unchanged — existing tests must still pass
- **DIRECT input:** score unchanged (multiplier 1.0)
- **POLITE input:** score multiplied by 0.97 — band may flip CONFIRM→ESCALATE
- **DEFERENTIAL input:** score multiplied by 0.88
- **EXCESSIVE input:** score multiplied by 0.75 — likely always ESCALATE
- **Custom policy:** overriding defaults applies correctly
- **Ambiguous case:** both candidate scores are adjusted

---

## 7. Out of scope

- CDI producer for `PolitenessTextNormaliser` (required for the CDI constructor's
  `Instance` injection to resolve — not in this issue)
- Persisting the degree in `IntentResolution` for downstream audit
- Policy loaded from configuration (MicroProfile Config) — deferred

---

## References

- `platform-api/src/main/java/io/casehub/platform/api/nlp/PolitenesDegree.java`
- `platform-api/src/main/java/io/casehub/platform/api/nlp/PolitenessTextNormaliser.java`
- `platform-api/src/main/java/io/casehub/platform/api/nlp/ConfidenceScore.java`
- `intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/TemplateBackedIntentNormaliser.java`
- casehubio/platform#1143 (issue)
- casehubio/platform#1072 (PolitenessTextNormaliser)
