# Conditional Composition Dependencies

**Issue:** casehubio/platform#1092
**Branch:** `issue-1092-conditional-composition`
**Scale:** S | **Complexity:** Med
**Dependencies:** #1083 (composition promotion — closed), #1086 (promotion pipeline — closed)

## Problem

The composition model supports SEQUENTIAL ("then") and UNORDERED ("and") modes.
Conditional dependencies — "transfer if balance sufficient" — represent a third
relationship where one clause's execution depends on a predicate evaluated against
a prior clause's result. This cannot be expressed in the current model.

## Design

### Guard Annotations on ClauseDecision

Guards are optional annotations on `ReflexDecision.ClauseDecision` (in
`intent-normaliser-core`). They are NOT placed on `ClauseResolution` (in
`platform-api`) — `platform-api` is a zero-dep L1 tier that carries only
the normaliser's resolution output. Guard semantics (what guard text means,
what evaluates it) belong to the evaluator layer.

Guards are valid for SEQUENTIAL mode only. UNORDERED clauses have no ordered
execution relationship, making position-based guard predicates undefined.

```java
// In intent-normaliser-core
public record Guard(int dependsOnClause, String guardText) {
    public Guard {
        if (dependsOnClause < 0)
            throw new IllegalArgumentException("dependsOnClause must be >= 0");
        Objects.requireNonNull(guardText, "guardText");
    }
}
```

`ClauseDecision` gains an optional `Guard`:

```java
record ClauseDecision(String clauseText, ReflexDecision decision, Guard guard) {
    public ClauseDecision {
        Objects.requireNonNull(clauseText, "clauseText");
        Objects.requireNonNull(decision, "decision");
    }

    public ClauseDecision(String clauseText, ReflexDecision decision) {
        this(clauseText, decision, null);
    }
}
```

### Guard Text Format

Structured field comparison using `{fieldName}` template syntax:

```
{balance} >= 500
{status} == "active"
{count} > 0
```

`{fieldName}` references resolve exclusively against the prerequisite clause's
tool result. Comparison values (thresholds, amounts) are embedded as literals
by the normaliser at detection time from the guarded clause's extracted
parameters. Supported operators: `>=`, `>`, `<=`, `<`, `==`, `!=`.

Implicit semantic conditions ("if balance is sufficient", "if I can afford it")
are out of scope — they fall through to the LLM path via `Fallthrough`.

### Guard Detection — GuardVocabulary and ClauseGuardDetector

Guard detection is structurally different from clause splitting: it operates
within already-split clause text (prefix pattern matching), not between clauses
(conjunction boundary detection). A separate `GuardVocabulary` and
`ClauseGuardDetector` handle this.

**`GuardVocabulary`** (in `platform-api`):

```java
public interface GuardVocabulary {
    String language();
    List<GuardPattern> guardPatterns();

    record GuardPattern(String pattern) {
        public GuardPattern {
            Objects.requireNonNull(pattern, "pattern");
        }
    }
}
```

**`EnglishGuardVocabulary`** (in `intent-normaliser`):

Provides patterns: `\\s+if\\s+`, `\\s+only\\s+when\\s+`, `\\s+provided\\s+that\\s+`.

**`ClauseGuardDetector`** (in `intent-normaliser`):

```java
public class ClauseGuardDetector {
    record DetectionResult(String strippedText, String conditionText) {}

    Optional<DetectionResult> detect(String clauseText, String language);
}
```

Scans clause text for guard vocabulary patterns. Returns the stripped clause
text (for resolution) and the condition text (for guard annotation).

### Data Flow

For "check balance and then transfer $500 if balance >= $500":

1. `SyntacticClauseSplitter` splits on "and then" →
   `["check balance", "transfer $500 if balance >= $500"]` (SEQUENTIAL)

2. In `DecomposingIntentNormaliser.trySyntacticSplit()`:
   `ClauseGuardDetector` runs on each clause text. Detects "if" prefix on
   clause 1 → stripped text: "transfer $500", condition text: "balance >= $500"

3. Normaliser resolves the STRIPPED text "transfer $500" →
   `Resolved(intent=transfer, fields={amount: "500"})`

4. `ClauseResolution` constructed with the ORIGINAL clause text:
   `ClauseResolution("transfer $500 if balance >= $500", Resolved(...))`

5. In `ReflexEvaluator.evaluateComposed()`: evaluator runs
   `ClauseGuardDetector` on `clause.clauseText()` to re-detect the guard
   prefix and extract condition text "balance >= $500"

6. Evaluator constructs `ClauseDecision` with the guard annotation:
   `Guard(dependsOnClause=0, guardText="{balance} >= 500")`

The `ClauseGuardDetector` runs twice — once in the normaliser (to strip
before resolution) and once in the evaluator (to extract condition text for
annotation). This is a lightweight regex prefix match.

### Evaluator Guard Logic

`ReflexEvaluator.evaluateComposed()` applies guard-aware decision logic:

- If a guarded clause's dependency resolved to ESCALATE → abort (Fallthrough)
- If a guarded clause's dependency resolved to CONFIRM → the whole composition
  needs CONFIRM (can't auto-execute when a guard dependency needs confirmation)
- Guards are propagated to `ClauseDecision` for the engine execution layer

### Guard Failure at Execution Time

Guard failure is an engine-tier concern, not a `ReflexDecision` concern.
`GuardFailed` is an engine execution outcome, NOT a `ReflexDecision` variant.
The sealed `ReflexDecision` hierarchy is unchanged — no new permits.

The engine receives `ComposedExecute` data, orchestrates SEQUENTIAL tool calls,
evaluates guards between clauses, and produces execution outcomes in its own
type hierarchy. `ReflexChatModel` is unchanged — it continues to delegate
`ComposedExecute` to the LLM delegate.

### Composition Validation

`CompositionValidator` gains a new check — `checkGuardSafety`:

- Guard dependency indices are within bounds (0 ≤ dependsOnClause < clause index)
- No circular guard dependencies
- Guards only appear on SEQUENTIAL compositions
- For two-clause compositions: guard must reference clause 0 (the prerequisite)

### Naming Disambiguation

Composition clause guards are explicitly distinct from:
- `GuardrailResult` (agent-api) — agent input/output content filtering
- `EventTransition.Guarded` (yaml-step-runtime) — state machine transition conditions

The naming collision is accepted; disambiguation is by namespace (`nlp.intent`
package) and documentation.

### Scope Constraints

- Initial design targets two-clause SEQUENTIAL compositions only
- N > 2 guard semantics (dependency graphs, partial execution) are deferred
- Implicit semantic conditions are out of scope (explicit structured only)
- Guard execution and predicate evaluation are engine-side (casehub-engine)
- `platform-api` types are unchanged (no new fields on `ClauseResolution`,
  `CompositionMode`, or `IntentResolution`)

## Changes by Module

| Module | Changes |
|--------|---------|
| `platform-api` | New `GuardVocabulary` interface, `GuardPattern` record |
| `intent-normaliser-core` | New `Guard` record. `ClauseDecision` gains optional `Guard` field. `ReflexEvaluator.evaluateComposed()` guard-aware logic |
| `intent-normaliser` | New `ClauseGuardDetector`, `EnglishGuardVocabulary`. Updated `DecomposingIntentNormaliser.trySyntacticSplit()`. Updated `CompositionValidator` |

## References

- `CompositionMode.java` — existing enum, unchanged
- `ClauseResolution.java` — existing record, unchanged
- `ReflexDecision.java:ClauseDecision` — extended with optional Guard
- `ReflexEvaluator.java:evaluateComposed` — guard-aware logic added
- `DecomposingIntentNormaliser.java:trySyntacticSplit` — guard stripping before resolution
- `SyntacticClauseSplitter.java` — unchanged (guard detection is post-split)
- `ConjunctionVocabulary.java` — unchanged (guard patterns are separate)
- `CompositionValidator.java` — new checkGuardSafety
- `GuardrailResult.java` — distinct concept, naming disambiguation
- casehubio/platform#1083, #1086 — resolved dependencies
