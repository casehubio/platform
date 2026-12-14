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

All new methods are `default` methods with no-op bodies, preserving backward
compatibility with existing implementations (`NoOpVariationCorpus`,
test stubs, etc.). Implementations that support template matching override
them.

New default methods on `VariationCorpus`:

```java
sealed interface VariationLookupResult {
    record LiteralMatch(String canonical) implements VariationLookupResult {}
    record TemplateMatch(String canonical,
                         Map<String, String> extractedFields) implements VariationLookupResult {}
}

default Optional<VariationLookupResult> lookupWithTemplates(String input) {
    return lookup(input).map(VariationLookupResult.LiteralMatch::new);
}

default void registerTemplate(String canonical, String templatePattern,
                              Map<String, String> fieldTypes) {}
```

- `lookupWithTemplates` — tries literal lookup first (O(1)), then template
  matching (token-by-token with type validation). Returns a sealed result
  distinguishing `LiteralMatch` (no extracted fields) from `TemplateMatch`
  (with extracted field values). The default implementation delegates to
  `lookup()` and wraps the result as `LiteralMatch`.
- `registerTemplate` — registers a parameterised template. `templatePattern`
  is a string like `"Transfer {amount} from {sourceAccount} to {targetAccount}"`.
  `fieldTypes` maps slot names to `SlotType` names (e.g.
  `{amount: "MONEY", sourceAccount: "TEXT"}`). The default is a no-op.
- Existing `lookup(String)` and `register(String, Set<String>)` are unchanged.

New default methods on `ManagedVariationCorpus`:

```java
default Set<String> allTemplates(String canonical) { return Set.of(); }
default boolean removeTemplate(String canonical, String templatePattern) { return false; }
```

All new API types remain zero-dependency (string-based). `SlotType` names are
passed as strings across the platform-api boundary; the implementation maps
them to `SlotType` enum values internally.

Management API exposure (listing, searching, removing templates) is deferred
to #1134 (Variation corpus management API).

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
   slot values from consumed token spans as space-joined tokens,
   preserving ordering from the input.
4. If multiple templates match, prefer the one with more `Literal` elements
   (more specific).

### Adjacent slot guard

Templates with two adjacent unconstrained slots (`TEXT`, `ANY`, `NAME`,
etc.) and no `Literal` between them are rejected at registration time.
The greedy scan cannot determine the boundary between adjacent
unconstrained slots — the first slot consumes all remaining tokens,
leaving nothing for the second.

This guard complements the over-generalisation guard (minimum 2 fixed
words). Both must pass for a template to be registered.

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
2. If `extractedFields` is non-empty:
   a. Derive template using position-aware substitution: for each field in
      `extractedFields`, locate its value in `originalText` by position (not
      by string search), and replace with `{fieldName}`. When the template
      engine provides the match, field positions are deterministic from the
      pattern alignment. For LLM-resolved intents (`patternIndex == -1`),
      use longest-value-first string replacement as a fallback, which is
      correct when field values do not repeat or overlap.
   b. Count fixed words in the template. If fewer than 2, skip template
      registration (over-generalisation guard).
   c. Check for adjacent unconstrained slots. If found, skip template
      registration (adjacent slot guard).
   d. Look up `TemplateSchema` for the intent via
      `UnifiedTemplateRegistry.schema()`. Resolve each field's `SlotType`
      from `variables()` (see SlotType resolution below).
   e. Run structural collision detection on the template.
   f. If no collision, register the template via `registerTemplate()`.
   g. Fire `VariationTemplateRegisteredEvent` for observability.

### Over-generalisation guard

A parameterised template must contain at least 2 fixed (non-slot) words.
Templates with fewer fixed words are too broad — "Transfer {amount}" with 1
fixed word could match "Transfer denied" or "Transfer pending". When the
guard rejects a template, the literal variation (step 1) is still registered.

### SlotType resolution

At confirmation time, `TemplateBackedIntentFeedback` has access to
`UnifiedTemplateRegistry.schema()`. Each field name in `extractedFields` is
looked up in the schema's `variables()` to obtain its `VariableConstraint`.

`VariableConstraint` does not carry a `SlotType` directly. The mapping is:

- `EnumConstraint` → `STATE` (a fixed set of allowed values)
- `StringConstraint` with metadata key `"slotType"` → the named `SlotType`
- `StringConstraint` without metadata → `ANY` (unconstrained)

The `"slotType"` metadata convention allows template authors to declare
typed slots (e.g. `metadata: {slotType: "MONEY"}`) without changing the
`VariableConstraint` SPI. When no type is derivable, the slot falls back
to `ANY`, which matches any token sequence. This weakens type validation
for that slot but preserves positional matching from surrounding Literals.

The resolved type is passed as a string in the `fieldTypes` map to
`registerTemplate()`.

If the schema is unavailable (edge case), template registration is skipped
and the confirmation falls back to literal-only.

## Collision Detection

### Template-vs-template collisions

Structural comparison of pattern shapes. Two templates collide when:

1. Their fixed-word skeletons are identical (same `Literal` elements in the
   same positions).
2. Their slot positions are compatible (slots appear at the same boundaries).
3. They belong to different intents.

A `TemplateCollisionDetector` utility in the `variation-corpus` module
extracts the structural signature from a `List<PatternElement>` and compares
a candidate against all registered templates. It takes
`VariationCorpusRegistry` to discover all corpora, filters to the target
namespace, and scans each corpus's templates via `allTemplates()`. Returns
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
   by the registry internally).
3. `VariationCorpus.lookupWithTemplates()` — parameterised template
   variations (new).
4. LLM fallback — when nothing mechanical matches.

**Wiring:** `TemplateBackedIntentNormaliser` gains a `VariationCorpusRegistry`
dependency. In its `resolve()` method, when `matchWithTrace()` returns
`NearMiss` or `Unmatched`, the normaliser resolves the namespace's corpus
from `VariationCorpusRegistry` and calls `lookupWithTemplates(text)`. If the
result is a `TemplateMatch`, it constructs an `IntentResolution.Resolved`
with the extracted fields and a confidence score from the calibration store.
If no template matches, it falls through to the existing `Unresolved` /
`OutOfScope` return.

The `VariationLookupResult.TemplateMatch.extractedFields()` feeds directly
into `IntentResolution.Resolved.extractedFields`, so downstream code
(ReflexEvaluator, confirmation flow, composition) works unchanged.

## Persistence

Learned templates are stored in-memory (`InMemoryManagedVariationCorpus`).
They are lost on application restart. This is a known gap, consistent with
how literal variations behave in the in-memory implementation.

The JPA deployment path (`JpaVariationStore`) persists literal variations
via `AdaptiveTemplateRegistry.asyncStore()`. Extending this to persist
learned templates (a new column or table in the existing schema) is a
follow-up concern outside the scope of this issue. A follow-up issue should
be filed after this implementation lands.

## Observability

New CDI event: `VariationTemplateRegisteredEvent(namespace, intentName,
templatePattern, fieldTypes)` — fired on successful template registration.

`IntentMetrics` gains a `recordTemplateMatch(namespace)` counter alongside
the existing `recordPromotion` counter.

## Testing Strategy

- **Unit tests** for template derivation — position-aware substitution,
  longest-value-first fallback, repeated field values, overlapping values.
- **Unit tests** for `ParsedTemplate` parsing (string pattern →
  `List<PatternElement>`).
- **Unit tests** for template matching algorithm — tokenise + walk + SlotType
  validation, multi-word slots, boundary cases, multi-token slot value
  reconstruction (space-joined).
- **Unit tests** for over-generalisation guard (0, 1, 2, 3 fixed words).
- **Unit tests** for adjacent slot guard — reject templates with adjacent
  unconstrained slots, allow adjacent constrained slots.
- **Unit tests** for structural collision detection — identical skeletons,
  compatible slots, different intents.
- **Unit tests** for `VariableConstraint` → `SlotType` mapping — enum
  constraint, string with metadata, string without metadata.
- **Integration tests** for the full confirmation → template registration →
  template matching round-trip (both template engine and LLM paths).
- **Integration test** verifying literal-first lookup order.
- **Integration test** verifying sealed `VariationLookupResult` distinguishes
  `LiteralMatch` from `TemplateMatch`.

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
