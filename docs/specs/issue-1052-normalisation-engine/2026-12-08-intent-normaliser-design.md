# IntentNormaliser — Unified Intent Resolution Pipeline

Parent: casehubio/platform#1052 (Phases 1–2)

## 1. Problem

casehub has a working 3-tier text matching cascade in `AdaptiveTemplateRegistry` (regex → structural NLP → LLM fallback) with learning behaviour. But intents are implicit in template names, confidence is raw doubles with hardcoded thresholds, variation learning uses an internal `VariationStore` instead of the shared `VariationCorpus` SPI, and no other repo can consume the pipeline without depending on the template registry implementation.

This design extracts the intent resolution contract into shared SPIs in `platform-api`, makes `AdaptiveTemplateRegistry` one implementation of that contract, and adds a learning loop that grows mechanical coverage from confirmed LLM resolutions.

## 2. Layering

```
IntentNormaliser           ← domain: intents, confidence bands, learning
  └─ TemplateRegistry      ← generic: text → pattern match with variables
       └─ TextNormaliser, SimilarityFunction, NliClassifier  ← building blocks
```

IntentNormaliser consumes TemplateRegistry. TemplateRegistry is infrastructure — it matches text to patterns without knowing what the patterns represent. IntentNormaliser adds: what the match means (`AtomicIntent`), how confident the system is (`ConfidenceScore` with execution-tier bands), and how confirmed matches feed back into the mechanical tier (`VariationCorpus`).

Other TemplateRegistry consumers (qhorus governance pattern matching, message extraction) continue using the registry directly without intent semantics.

## 3. SPI types (platform-api)

All types in `io.casehub.platform.api.nlp`. Zero new dependencies.

### 3.1 AtomicIntent

```java
record AtomicIntent(String name, String namespace, Set<String> parameters) {}
```

Lightweight identity. The name is the canonical intent identifier (`"check-balance"`, `"transfer-funds"`). The namespace scopes intents to a domain (`"banking"`, `"household"`). Parameters declare what fields the intent expects (`{"accountId"}`, `{"amount", "toAccountId"}`).

Variations (the phrasings that map to this intent) are managed externally by `VariationCorpus`, not carried inside the record. Execution concerns (authority, side effects, parameter types) belong to the execution tier, not the resolution type.

### 3.2 IntentResolution

Four-valued sealed hierarchy. Each permit drives a distinct caller action — exhaustive pattern matching makes missing a case a compile error.

```java
sealed interface IntentResolution {

    record Resolved(AtomicIntent intent, ConfidenceScore confidence,
                    Map<String, String> extractedFields) implements IntentResolution {}

    // Logically a subtype of Resolved — the system knows the candidates (Known).
    // Exists as a separate permit for computational efficiency: one exhaustive
    // pattern match at the call site vs a nested size check inside Resolved.
    record Ambiguous(List<Resolved> candidates) implements IntentResolution {}

    record Unresolved(String originalText) implements IntentResolution {}

    record OutOfScope(String originalText, String reason) implements IntentResolution {}
}
```

| Permit | Epistemic state | Caller action |
|--------|----------------|---------------|
| `Resolved` | Known | Execute — `ConfidenceBand` determines autonomy (AUTO_EXECUTE / CONFIRM / ESCALATE) |
| `Ambiguous` | Known, underdetermined | Present candidates for disambiguation |
| `Unresolved` | Unknown | Escalate to next tier (NLP → NLI → LLM) |
| `OutOfScope` | Unknowable | Stop trying — respond conversationally, not executionally |

The four states map to known/unknown/unknowable from epistemic logic, with `Ambiguous` as a computationally motivated fourth value. In three-valued logic terms, Ambiguous collapses into Known — the system resolved the input, it just found multiple readings. The separate permit avoids a nested conditional at every call site.

### 3.3 IntentNormaliser

```java
@FunctionalInterface
interface IntentNormaliser {
    IntentResolution resolve(String text, String namespace);
}
```

The entry point. Takes raw text and a namespace, returns one of the four resolution states. Implementations decide which tiers to try and in what order.

### 3.4 IntentRegistry

```java
interface IntentRegistry {
    void register(AtomicIntent intent);
    Optional<AtomicIntent> resolve(String name, String namespace);
    Set<AtomicIntent> allIntents(String namespace);
}
```

What intents exist. Separate from what phrasings match them (`VariationCorpus`) and which phrasing matches this text (`TemplateRegistry` via `IntentNormaliser`). An intent can be registered before it has any mechanical phrasings — it starts in the LLM tier and gains phrasings through the learning loop.

## 4. Implementation module

New `intent-normaliser` module in platform. Depends on `template-registry-llm` (for `AdaptiveTemplateRegistry`) and `platform-api` (for the SPI types).

### 4.1 TemplateBackedIntentNormaliser

```java
class TemplateBackedIntentNormaliser implements IntentNormaliser {

    IntentResolution resolve(String text, String namespace) {
        TemplateMatch match = registry.match(text, namespace);
        return switch (match) {
            case Matched m when singleCandidate(m) ->
                new Resolved(toIntent(m), ConfidenceScore.of(m.score()), m.fields());
            case Matched m ->
                new Ambiguous(toCandidates(m));
            case NearMiss n ->
                new Unresolved(text);
            case Unmatched u ->
                new OutOfScope(text, u.reason());
        };
    }
}
```

The cascade (regex → structural NLP → LLM fallback) stays inside `AdaptiveTemplateRegistry`. This class translates the generic match result into intent semantics.

### 4.2 IntentRegistry implementation

Scans `TemplateDefinition` registrations on startup for mechanically matchable intents. Also accepts explicit `register()` calls for intents that exist only in the LLM tier (no templates yet — they gain mechanical coverage through the learning loop).

## 5. Learning loop

### 5.1 Confirmation feedback

When a caller confirms a `Resolved` intent was correct:

```java
intentNormaliser.confirm(resolved, originalText);
// → variationCorpus.register(resolved.intent().name(), Set.of(originalText));
```

The confirmed phrasing becomes a variation for mechanical matching. Next time the same phrasing arrives, the mechanical tier (regex or structural NLP) handles it without an LLM call.

### 5.2 LLM-to-mechanical promotion

When the LLM tier resolves an `Unresolved` text with high confidence (`AUTO_EXECUTE` band), the resolution is auto-confirmed. The phrasing registers as a variation automatically. Coverage grows with use — cost curve drops as the mechanical tier absorbs LLM-validated phrasings.

Configurable: `casehub.intent.auto-promote.enabled` and `casehub.intent.auto-promote.min-band` (default: `AUTO_EXECUTE`).

### 5.3 Collision detection

Before registering any variation (from confirmation or auto-promotion):

1. Test the variation against all intents in the namespace via `TemplateRegistry`
2. If it matches a different intent → reject the registration, log the collision
3. Reuse `CollisionDetector` from `template-registry-api`

This prevents a confirmed phrasing for intent A from accidentally matching intent B in the mechanical tier.

### 5.4 Confidence calibration

Track precision per confidence band per namespace:

```java
interface CalibrationStore {
    void recordOutcome(String namespace, ConfidenceBand band, boolean correct);
    CalibrationState current(String namespace);
}

record CalibrationState(double autoThreshold, double confirmThreshold) {}
```

When a band's observed precision drops below its implied accuracy, the thresholds adjust upward. `ConfidenceScore.of(score, autoThreshold, confirmThreshold)` already supports dynamic thresholds — calibration feeds updated thresholds from observed data.

## 6. What stays where it is

| Code | Why it stays |
|------|-------------|
| `AdaptiveTemplateRegistry` cascade logic | Generic matching infrastructure — IntentNormaliser consumes it, doesn't replace it |
| `CorpusVariationGenerator`, `LlmVariationSeeder` | Design-time variation generation — orthogonal to runtime learning loop |
| `CollisionDetector` in template-registry-api | Reused by collision detection (§5.3), not duplicated |
| Qhorus governance corpus matching | Direct TemplateRegistry consumer — no intent semantics needed |

## 7. What migrates

| Current code | Migration |
|-------------|-----------|
| `AdaptiveTemplateRegistry` internal VariationStore | Consumers migrate to `VariationCorpus` SPI (#1071) for variation persistence |
| Hardcoded confidence thresholds (0.3, 0.5) | Replaced by `ConfidenceScore.of()` with dynamic thresholds from calibration |
| In-memory synonym learning (`learnSynonyms()`) | Migrates to `VariationCorpus.register()` — same concept, shared SPI |

## 8. Not in scope

**Composition promotion (Phase 3):** Compound intents becoming new atoms — the composition validator, dependency analysis, and safety boundary checking. The types support it (a promoted AtomicIntent is indistinguishable from a manually registered one) but the promotion logic is not designed here.

**Cross-repo integration (Phase 4):** Wiring IntentNormaliser into life (user intent → mechanical action), agency (confidence-gated dispatch), and governance (detect-and-apply). Building-block SPI migration is complete; full IntentNormaliser integration depends on this design landing.

## 9. Implementation issues

| # | Title | Scale | Phase |
|---|---|---|---|
| platform#1074 | Define IntentNormaliser SPI types in platform-api | S/Low | 1 |
| platform#1075 | Implement TemplateBackedIntentNormaliser | M/Med | 1 |
| platform#1076 | Confirmation feedback loop | S/Med | 2 |
| platform#1077 | LLM-to-mechanical promotion | S/Med | 2 |
| platform#1078 | Cross-intent collision detection | S/Med | 2 |
| platform#1079 | Confidence calibration | M/Med | 2 |

Dependency order: #1074 → #1075 → {#1076, #1079} → {#1077, #1078}

## References

- D1–D6 in `wksp/specs/issue-1052-normalisation-engine/decisions.md`
- `AdaptiveTemplateRegistry.java` — existing 3-tier cascade implementation
- `VariationCorpus` SPI (platform-api, #1065) and `ManagedVariationCorpus` (#1071)
- `ConfidenceScore` (platform-api, #1064) — band classification with dynamic thresholds
- `CollisionDetector` (template-registry-api) — cross-template collision safety
- life#137 — confidence calibration design (3-tier model)
- platform#1052 epic — vision and phase structure
