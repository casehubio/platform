# PolitenessTextNormaliser Design

**Issue:** casehubio/platform#1072
**Branch:** issue-1072-politeness-text-normaliser
**Date:** 2026-12-13

## Summary

A `PolitenessTextNormaliser` that strips deferential hedging from input text
to produce a canonical direct-request form, and classifies the degree of
politeness present. The normaliser fits into the existing `TextNormaliser` /
`NormalisationChain` SPI with no changes to existing contracts.

---

## New Types

All types live in `platform-api` under `io.casehub.platform.api.nlp`.

### PolitenesDegree (enum)

```
DIRECT       — no hedging; input is already a direct request
POLITE       — mild single hedge ("please", "could you", "would you")
DEFERENTIAL  — compound hedge ("could you possibly", "I'd appreciate if")
EXCESSIVE    — multi-layered hedge ("it would be terribly nice if you could possibly")
```

Pure classification data. No confidence math, no weights. Callers decide
how (if at all) degree influences their confidence scoring.

### PolitenessResult (record)

```java
record PolitenessResult(PolitenesDegree degree, String canonical)
```

Result of `PolitenessTextNormaliser.analyse()`. `canonical` is the stripped
direct-request form (may equal the original if `degree == DIRECT`). The
original text is not stored here — the caller already holds it.

### PolitenessTextNormaliser (class)

Implements `TextNormaliser`. Stateless and thread-safe (regex patterns are
compiled once at construction).

**normalise(String text)**

Null input throws `NullPointerException` — consistent with the behaviour of
all other `TextNormaliser` implementations in this package.

```
canonical  = stripped direct-request form
variants   = { text.toLowerCase() }  when stripping changed the text
                                      AND text.toLowerCase() != canonical,
             Set.of()                 when degree is DIRECT
```

The original lowercased phrasing is included as a variant so corpus matchers
can still hit on the hedged form if needed.

**`normalise()` / `analyse()` consistency:** `normalise(text).canonical()` must
equal `analyse(text).canonical()` for all inputs — the two paths share one
internal implementation.

**analyse(String text)**

```java
PolitenessResult analyse(String text)
```

Returns the full `PolitenessResult` for callers that need the degree.
Callers that only need text normalisation use `normalise()` and can remain
typed as `TextNormaliser`.

**Configurability**

The normaliser accepts a `List<HedgePattern>` at construction:

```java
// static nested record — referenced as PolitenessTextNormaliser.HedgePattern
// equals/hashCode are identity-based (Pattern has no value equality)
record HedgePattern(Pattern regex, PolitenesDegree degree) {}
```

Patterns are tried in order; the first match wins. Each DEFERENTIAL pattern
must require its qualifier word to be present — not just the base verb phrase
— so that `"could you approve"` does not accidentally match a
`"could you possibly …"` pattern.

`withDefaultPatterns()` returns a cached singleton instance (not a new
allocation per call). Callers with cultural-variation needs construct directly
with a custom pattern list.

---

## Default Hedging Patterns

Patterns are matched case-insensitively against the full input. When a
match is found, the captured core request (the non-hedge remainder) becomes
the canonical form. All patterns must capture the essential request in a
named group `core`.

| Degree | Example trigger |
|--------|----------------|
| EXCESSIVE | "it would be terribly nice if you could possibly …" |
| EXCESSIVE | "I'd be ever so grateful if you could possibly …" |
| DEFERENTIAL | "it would be nice if you could …" |
| DEFERENTIAL | "I'd be grateful if you could …" |
| DEFERENTIAL | "I'd appreciate it if you could …" |
| DEFERENTIAL | "would you mind …" |
| POLITE | "could you possibly …" |
| POLITE | "would you …" |
| POLITE | "could you …" |
| POLITE | "please …" |

EXCESSIVE patterns are listed before DEFERENTIAL, DEFERENTIAL before POLITE,
so the most specific match wins.

For "would you mind X-ing": the wrapper is stripped and the gerund form is
preserved as-is in the canonical (e.g., "would you mind approving this" →
canonical "approving this"). Callers that want lemmatisation chain
`LemmaTextNormaliser` after `PolitenessTextNormaliser` in a
`NormalisationChain` — the lemmatiser handles gerund→imperative conversion.

---

## Confidence Integration

`PolitenesDegree` carries no confidence adjustment. Callers that want to
modulate confidence based on degree use `analyse()` to get the degree, then
apply their own multiplier before `ConfidenceScore.of(score)`.

Example (not built in this issue — illustrative):
```java
double adjusted = switch (result.degree()) {
    case DIRECT      -> matchScore;
    case POLITE      -> matchScore * 0.97;
    case DEFERENTIAL -> matchScore * 0.88;
    case EXCESSIVE   -> matchScore * 0.75;
};
ConfidenceScore.of(adjusted, autoThreshold, confirmThreshold);
```

The specific multipliers are caller policy. This issue delivers the degree
signal; wiring it into `TemplateBackedIntentNormaliser` is deferred to a
follow-up issue.

---

## Module Structure

No new modules. All new files are in `platform-api`:

```
platform-api/src/main/java/io/casehub/platform/api/nlp/
  PolitenesDegree.java
  PolitenessResult.java
  PolitenessTextNormaliser.java

platform-api/src/test/java/io/casehub/platform/api/nlp/
  PolitenessTextNormaliserTest.java
```

---

## Tests

`PolitenessTextNormaliserTest` covers:

| Test | Input | Expected canonical | Expected degree |
|------|-------|--------------------|----------------|
| direct input unchanged | "approve this" | "approve this" | DIRECT |
| please stripped | "please approve this" | "approve this" | POLITE |
| could you stripped | "could you approve this" | "approve this" | POLITE |
| would you stripped | "would you approve this" | "approve this" | POLITE |
| could you possibly stripped | "could you possibly approve this" | "approve this" | DEFERENTIAL |
| I'd appreciate if stripped | "I'd appreciate it if you could approve this" | "approve this" | DEFERENTIAL |
| would you mind gerund | "would you mind approving this" | "approving this" | DEFERENTIAL |
| excessive multi-layer | "it would be terribly nice if you could possibly approve this" | "approve this" | EXCESSIVE |
| original in variants when stripped | "please approve this" | variants contains "please approve this" | — |
| no variants when direct | "approve this" | variants is empty | — |
| case insensitive matching | "Could You Approve This" | "approve this" | POLITE |
| custom patterns | constructor with custom HedgePattern | custom canonical | custom degree |
| empty input | "" | "" | DIRECT |
| null input | null | NullPointerException | — |
| already lowercase input | "please approve this" | variants contains "please approve this" (not empty) | POLITE |

---

## Acceptance Criteria Coverage

| Criterion | Addressed by |
|-----------|-------------|
| Implements TextNormaliser | `normalise()` method |
| Strips deferential hedging | default patterns, canonical output |
| Classifies politeness degree | `PolitenesDegree` enum, `analyse()` method |
| Integrates into NormalisationChain | implements `TextNormaliser` — works directly |
| Degree signal available to confidence scoring | `analyse()` returns `PolitenessResult` with degree |
| Tests covering all 4 input types | `PolitenessTextNormaliserTest` |

---

## Out of Scope

- LLM-assisted pattern recognition for novel phrasings (future issue)
- Wiring degree into `TemplateBackedIntentNormaliser` confidence (follow-up issue)
- Multilingual hedging patterns (English only for now)

---

## References

- `platform-api/src/main/java/io/casehub/platform/api/nlp/TextNormaliser.java`
- `platform-api/src/main/java/io/casehub/platform/api/nlp/NormalisedText.java`
- `platform-api/src/main/java/io/casehub/platform/api/nlp/NormalisationChain.java`
- `platform-api/src/main/java/io/casehub/platform/api/nlp/ConfidenceScore.java`
- `platform-api/src/main/java/io/casehub/platform/api/nlp/CaseFoldingTextNormaliser.java` — precedent for simple normaliser in platform-api
- `template-registry-nlp-svo/src/main/java/io/casehub/template/registry/nlp/svo/LemmaTextNormaliser.java` — precedent for dep-requiring normaliser in own module
- `intent-normaliser/src/main/java/io/casehub/platform/nlp/intent/TemplateBackedIntentNormaliser.java` — future integration point for degree→confidence
- casehubio/platform#1052 — NLP SPI migration parent epic
- casehubio/platform#1071 — preceding NLP SPI issue
