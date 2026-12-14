# Parameterised Variation Templates

**Issue:** casehubio/platform#1141
**Status:** Design
**Date:** 2026-12-14

## Problem

The `VariationCorpus` stores literal strings. When a user confirms "Transfer
£100 from account A to account B" as intent `transfer-funds`, the exact string
is registered. A subsequent "Transfer £250 from C to D" is a different string
and does not match — even though it is structurally identical with different
parameter values.

The confirmation feedback loop (#1076) registers literal strings, so every
distinct set of parameter values requires its own confirmation. This defeats
the purpose of learning: the system never generalises from confirmed examples.

## Approach

When a confirmed resolution has `extractedFields` (parameter name-to-value
mappings from the template engine or LLM-ParameterResolver), derive a
parameterised template by replacing each field value in the original text
with its slot name. Store both the literal and the template. Future
utterances with the same structure but different parameter values match the
template and extract the new values.

### Scope boundary

Only create parameterised templates when `extractedFields` is populated
(Tier 1 — deterministic re-derivation). Both the template engine path and
the LLM path (via LLM-ParameterResolver, #613) populate `extractedFields`,
so this covers the realistic cases. No NLP inference or statistical
parameter discovery.

## API Changes (platform-api)

New types on `VariationCorpus`:

```java
record TemplateLookupResult(String canonical, Map<String, String> extractedFields) {}

Optional<TemplateLookupResult> lookupWithTemplates(String input);

void registerTemplate(String canonical, String templatePattern,
                      Map<String, String> fieldTypes);
```

- `lookupWithTemplates` — tries literal lookup first (O(1)), then template
  matching (token-by-token with type validation). Returns the canonical name
  plus extracted field values.
- `registerTemplate` — registers a parameterised template. `templatePattern`
  is a string like `"Transfer {amount} from {sourceAccount} to {targetAccount}"`.
  `fieldTypes` maps slot names to `SlotType` names (e.g.
  `{amount: "MONEY", sourceAccount: "TEXT"}`).
- Existing `lookup(String)` and `register(String, Set<String>)` are unchanged.
  Full backward compatibility.

New methods on `ManagedVariationCorpus`:

```java
Set<String> allTemplates(String canonical);
boolean removeTemplate(String canonical, String templatePattern);
```

All new API types remain zero-dependency (string-based). `SlotType` names are
passed as strings across the platform-api boundary; the implementation maps
them to `SlotType` enum values internally.

## Internal Representation (variation-corpus module)

`InMemoryManagedVariationCorpus` gains a second data structure:

```java
ConcurrentHashMap<String, List<ParsedTemplate>> canonicalToTemplates;
```

`ParsedTemplate` is an internal record:

```java
record ParsedTemplate(
    String canonical,
    String rawPattern,
    List<PatternElement> elements
) {}
```

The `rawPattern` is kept for display and management. The `elements` list is
the parsed form — `PatternElement.Literal` for fixed words,
`PatternElement.Slot(name, type)` for parameters. Parsing happens once at
registration time.

### Template matching algorithm

1. Tokenise the input (whitespace split, lowercased for comparison).
2. For each registered template, attempt a left-to-right walk:
   - `Literal` element: must match the current token (case-insensitive).
   - `Slot` element: consume tokens until the next `Literal` matches or
     end-of-input. Validate consumed tokens against `SlotType`.
3. All elements consumed AND all input tokens consumed = match. Extract
   slot values from consumed token spans.
4. If multiple templates match, prefer the one with more `Literal` elements
   (more specific).

### SlotType validation

Lightweight heuristics, not full NLP:

| SlotType | Validation |
|----------|-----------|
| `MONEY` | Token starts with currency symbol or contains digits + currency word |
| `NUMBER` | Digit tokens or number words (one, two, three...) |
| `DATE` | Date-like patterns (tomorrow, Monday, 2026-01-15) |
| `DURATION` | Duration patterns (2 hours, 30 minutes) |
| `TEXT`, `ANY`, `NAME`, `STATE`, `THING`, `PROPERTY`, `VALUE` | Match anything — rely on surrounding Literals for boundaries |

Type validation acts as a structural anchor: constrained types (MONEY,
NUMBER, DATE) eliminate false-positive matches. Unconstrained types (TEXT,
ANY) rely entirely on positional boundaries from surrounding Literal
elements.

## Lookup Order

1. Exact literal match — O(1) hash lookup, always correct.
2. Template match — token-by-token with SlotType validation, only if no
   literal matches.

A literal match is a certainty (the exact string was confirmed before). A
template match is an inference (structurally equivalent but not identical).
Certainty takes precedence.

The `lookupWithTemplates` method encapsulates both passes internally.

## Confirmation Flow Changes

`TemplateBackedIntentFeedback.confirm()` gains template derivation after the
existing literal registration:

1. Register literal variation (existing — unchanged).
2. If `extractedFields` is non-empty AND `patternIndex >= 0`:
   a. Derive template: replace each field value in `originalText` with
      `{fieldName}`. Replace longest values first to avoid partial
      replacement (e.g. "account A" before "A").
   b. Count fixed words in the template. If fewer than 2, skip template
      registration (over-generalisation guard).
   c. Look up `TemplateSchema` for the intent via
      `UnifiedTemplateRegistry.schema()`. Resolve each field's `SlotType`
      from `variables()`.
   d. Run structural collision detection on the template.
   e. If no collision, register the template via `registerTemplate()`.
   f. Fire `VariationTemplateRegisteredEvent` for observability.

### Over-generalisation guard

A parameterised template must contain at least 2 fixed (non-slot) words.
Templates with fewer fixed words are too broad — "Transfer {amount}" with 1
fixed word could match "Transfer denied" or "Transfer pending". When the
guard rejects a template, the literal variation (step 1) is still registered.

### SlotType resolution

At confirmation time, `TemplateBackedIntentFeedback` has access to
`UnifiedTemplateRegistry.schema()`. Each field name in `extractedFields` is
looked up in the schema's `variables()` to determine its `VariableConstraint`,
which maps to a `SlotType`. The type is passed as a string in the
`fieldTypes` map to `registerTemplate()`.

If the schema is unavailable (edge case), template registration is skipped
and the confirmation falls back to literal-only.

## Collision Detection

### Template-vs-template collisions

Structural comparison of pattern shapes. Two templates collide when:

1. Their fixed-word skeletons are identical (same `Literal` elements in the
   same positions).
2. Their slot positions are compatible (slots appear at the same boundaries).
3. They belong to different intents.

A `TemplateCollisionDetector` utility extracts the structural signature from
a `List<PatternElement>` and compares a candidate against all registered
templates across all corpora in the namespace. Returns
`List<TemplateCollision>` with the colliding intent name and pattern.

Structural comparison may be slightly over-conservative — two templates with
identical skeletons but incompatible slot types (MONEY vs DATE) cannot
actually collide in practice. False-positive collisions (rejecting a
registration that would not conflict) are safer than false negatives.

### Template-vs-literal collisions

Handled by the existing `CollisionDetector` flow in
`TemplateBackedIntentFeedback.confirm()`. The literal is already checked
against the template engine before registration.

### Literal-vs-template collisions

When registering a new literal variation, run it through
`lookupWithTemplates` — if it matches a different intent's template, that is
a collision.

## Registration Strategy

When confirming a resolved intent with non-empty `extractedFields` and a
valid template (passes over-generalisation guard and collision detection):
register both the literal surface form and the parameterised template.

When `extractedFields` is empty or the template fails the guard: fall back
to literal-only registration (existing behaviour, unchanged).

Both registrations serve distinct purposes:
- The literal is an O(1) exact match for known-good input.
- The template generalises to novel parameter values.

The lookup order (literal-first) ensures they compose correctly: exact
re-encounters hit the literal; novel parameter values fall through to the
template.

## Integration with TemplateBackedIntentNormaliser

The resolution cascade becomes:

1. `UnifiedTemplateRegistry.matchWithTrace()` — authored templates (highest
   priority).
2. `VariationCorpus.lookup()` — exact literal variations (already consulted
   by the registry).
3. `VariationCorpus.lookupWithTemplates()` — parameterised template
   variations (new).
4. LLM fallback — when nothing mechanical matches.

The `TemplateLookupResult.extractedFields()` feeds directly into
`IntentResolution.Resolved.extractedFields`, so downstream code
(ReflexEvaluator, confirmation flow, composition) works unchanged.

## Observability

New CDI event: `VariationTemplateRegisteredEvent(namespace, intentName,
templatePattern, fieldTypes)` — fired on successful template registration.

`IntentMetrics` gains a `recordTemplateMatch(namespace)` counter alongside
the existing `recordPromotion` counter.

## Testing Strategy

- **Unit tests** for template derivation (extractedFields + originalText →
  template pattern, longest-value-first replacement).
- **Unit tests** for `ParsedTemplate` parsing (string pattern → `List<PatternElement>`).
- **Unit tests** for template matching algorithm (tokenise + walk + SlotType
  validation, multi-word slots, boundary cases).
- **Unit tests** for over-generalisation guard (0, 1, 2, 3 fixed words).
- **Unit tests** for structural collision detection (identical skeletons,
  compatible slots, different intents).
- **Integration tests** for the full confirmation → template registration →
  template matching round-trip.
- **Integration test** verifying literal-first lookup order.

## References

- `VariationCorpus.java` — existing SPI (platform-api)
- `ManagedVariationCorpus.java` — managed extension
- `InMemoryManagedVariationCorpus.java` — existing implementation
- `TemplateBackedIntentFeedback.java` — confirmation flow
- `TemplateBackedIntentNormaliser.java` — resolution pipeline
- `PatternElement.java` — pattern vocabulary (rule-language-api)
- `SlotType.java` — slot type enum
- `Variation.java` — existing variation record using PatternElement
- `CollisionDetector.java` — existing collision detection
- `IntentStructure.java` — structural comparison reference
- `TemplateSchema.java` — variable constraint source
- `VariationConfirmedEvent.java` — existing confirmation event
- casehubio/agency#613 — LLM-ParameterResolver (extractedFields in LLM path)
- casehubio/platform#1076 — Confirmation feedback loop
- casehubio/platform#1141 — This issue
