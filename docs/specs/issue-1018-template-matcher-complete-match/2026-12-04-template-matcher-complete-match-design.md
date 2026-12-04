# Template matcher: complete-match mode and critical-word guards

Issue: casehubio/platform#1018

## Problem

The structural template matcher's greedy clause capture produces wrong matches when trailing free-text slots swallow tokens that change the semantic intent — negations, conditions, contradictions, and retractions. In a 100-sentence probe against the qhorus `protocol:review` templates, 17 sentences matched wrongly, 14 at score 1.0.

Root causes:
1. No completeness indication — a match can return with required slots missing or tokens unconsumed
2. Greedy slot capture crosses clause boundaries without detecting them
3. Lemma-based literal comparison is unreliable (the lemmatiser mis-lemmatises ~1/3 of inflected verb forms)
4. The adaptive tier auto-registers variations and returns matches without enforcing variable constraints

## Scope

Additive changes to template-registry-api, template-registry-nlp-svo, template-registry, and template-registry-llm. Existing matching behaviour stays the default — all new features are opt-in.

## Design

### 1. Completeness indication on TemplateMatch.Matched (D1)

Add a `boolean complete` field to `TemplateMatch.Matched`:

```java
record Matched(
    String namespace,
    String templateName,
    int patternIndex,
    Map<String, String> fields,
    double score,
    long version,
    boolean complete   // NEW
) implements TemplateMatch { ... }
```

`complete = true` when every required slot has a non-blank value AND every input token was consumed by some element. The existing `match()` path computes this from its element traversal (required slot count vs matched count, final tokenIdx vs input size). The `matchAllComplete()` path always produces complete matches by definition.

Existing callers that construct `Matched` pass `false` for backward compatibility. The playbook `match` step and `LedgerWriteService.populateTemplateMatch` expose the new field.

### 2. Namespace configuration (D2)

Add `NamespaceMatchConfig` as a nullable field on `TemplateNamespace`:

```java
// In template-registry-api
public record NamespaceMatchConfig(
    boolean completeMatchMode,  // default false — use matchAllComplete + clause boundary filter
    boolean governance,         // default false — blocks auto-registration in adaptive tier
    LiteralMode literalMode     // default LEMMA — SURFACE uses surface form + equivalence sets
) {
    public enum LiteralMode { LEMMA, SURFACE }

    public NamespaceMatchConfig() {
        this(false, false, LiteralMode.LEMMA);
    }
}
```

```java
public record TemplateNamespace(
    String name,
    Map<String, TemplateDefinition> templates,
    String language,
    long version,
    NamespaceMatchConfig config  // NEW — nullable, null = defaults
) { ... }
```

Existing constructors pass `null` for config. `NlpTemplateRegistry` and `AdaptiveTemplateRegistry` read config to route between `match()` and `matchAllComplete()` paths.

The three flags compose independently: `completeMatchMode` controls the matching algorithm (exhaustive alignment + clause boundary filter), `literalMode` controls how literals are compared (lemma vs surface + equivalences), and `governance` controls the adaptive tier. A namespace can enable any combination.

### 3. Complete-match mode with clause boundary detection (D5)

When `NamespaceMatchConfig.completeMatchMode = true`, the matching path is:

1. Tokenize input via the namespace's NlpTokenizer
2. Call `matchAllComplete()` on the index — returns all alignments where every token is consumed
3. Apply the **clause boundary filter** — reject alignments where a slot crosses a clause boundary
4. If any alignments survive, return `Matched` with `complete = true` and `score = 1.0`
5. If no alignments survive, return `Unmatched`

**Clause boundary filter** (the guard mechanism). A slot crosses a clause boundary when, examining the slot's captured tokens:

| Signal | POS tag | Condition |
|--------|---------|-----------|
| Subordinating conjunction | `SCONJ` | After the slot's first token |
| Coordinating conjunction | `CCONJ` | After the slot's first token |
| Finite verb | `AUX` or `VERB` | After the slot has captured noun content (`NOUN`, `PROPN`, or `NUM`) |
| Discourse marker | Surface form | After the slot's first token; closed set: "actually", "however" |

This is contextual, not keyword matching: it uses POS tags already present on every `AnnotatedToken` from the OpenNLP tagger, and detection is position-aware — the same word at position 0 in a slot is content, mid-capture it signals a boundary.

**Evidence:** Spike test (`ClauseBoundarySpikeTest`) validated against 14 should-not-match and 9 should-match sentences. Zero wrong matches, zero missed.

**Multiple alignments.** `matchAllComplete()` can produce multiple alignments for the same input — e.g., `"I approve this design because it looks good"` produces one alignment with `rationale` properly filled and one where `subject` swallows `because`. The clause boundary filter keeps only the structurally valid one.

**Score convention.** Complete-match results use `score = 1.0` — there is no partial scoring. A complete match either fully aligns or it doesn't.

**Implementation placement.** The clause boundary filter is a static method on a new utility class `ClauseBoundaryFilter` in template-registry-nlp-svo (it depends on POS tag semantics). `SvoMatchingStrategy` applies it after `matchAllComplete()` when the namespace config has `completeMatchMode = true`.

### 4. Critical-word surface matching with equivalence sets (D3)

A `CriticalWordTable` in template-registry-api holds:

```java
public record CriticalWordTable(
    Map<String, Set<String>> equivalences,  // "greater than" → {"more than", "over", "exceeding"}
    Map<String, String> contractions,       // "isn't" → "is not", "doesn't" → "does not"
    Map<String, Set<String>> verbForms      // "approve" → {"approves", "approved"}
) {
    public static CriticalWordTable loadDefault() { ... }  // from classpath resource
}
```

When `NamespaceMatchConfig.literalMode = SURFACE`, `matchAllComplete()` uses this table for literal comparison instead of lemma matching. The comparison logic:

1. Surface form equals (case-insensitive) — exact match
2. Equivalence set contains input surface — equivalent match (bidirectional lookup)
3. Contraction expansion — expand input, re-check
4. Verb form set contains input surface — inflected match

The table is loaded once and passed into the matching path via the `SvoIndex` (built during `buildIndex()`). This is the same word classification data validated in experiments-round5.md §C (53 critical words, 20 equivalent phrase pairs, 12 contraction patterns). The rule language can share the same table.

### 5. Adaptive tier: constraint enforcement and governance guard (D4)

Two changes in `AdaptiveTemplateRegistry.adaptiveFallback()`:

**Variable constraint enforcement.** After the LLM returns a `ClassificationResult.Matched`, validate extracted fields against the template's `VariableConstraint` map before returning:

- `EnumConstraint`: field value must be in the allowed set (case-insensitive)
- `StringConstraint(required=true)`: field value must be non-blank

If any constraint fails, return `Unmatched` instead of the LLM's result.

**Governance guard.** When `NamespaceMatchConfig.governance = true` (from D2), skip `tryRegisterVariation()` entirely. The LLM can still classify (useful for structured field extraction), but no patterns are auto-registered. This prevents the probe's finding where a negated sentence auto-registered a pattern that then matched other negated sentences at 1.0.

**Interaction with complete-match mode.** When `completeMatchMode = true` and the structural complete-match returns `Unmatched`, the adaptive fallback is still available. However, the LLM's returned fields are validated against variable constraints (above), and the result carries `complete = false` — the LLM classification did not go through the clause boundary filter. Callers in governance namespaces that require `complete = true` will see this and can act accordingly.

## Module impact

| Module | Changes |
|--------|---------|
| template-registry-api | `TemplateMatch.Matched` gains `boolean complete`; new `NamespaceMatchConfig` record; new `CriticalWordTable` record; `TemplateNamespace` gains nullable config field |
| template-registry-nlp-svo | New `ClauseBoundaryFilter` utility; `SvoMatchingStrategy` routes to complete-match + filter when config says so; `SvoIndex` holds `CriticalWordTable` |
| template-registry | `NlpTemplateRegistry` reads namespace config to route matching |
| template-registry-llm | `AdaptiveTemplateRegistry.adaptiveFallback()` validates constraints; governance guard on `tryRegisterVariation()` |

## Testing

- **New test class** in template-registry-nlp-svo: registers qhorus vote/escalate templates with complete-match mode and guards on, runs the 100-sentence normative probe set, asserts zero wrong matches and nine correct matches
- **Existing tests** pass unchanged with new modes off (backward compatibility)
- Known nonsense list from experiments-round5.md stays rejected; 27 natural paraphrases accepted
- Adaptive tier: a match returned by the adaptive tier never carries a value outside its variable constraint

## Out of scope

- Changes to the existing `match()` path — it stays lemma-based
- The rule language itself (#1015)
- Changes to qhorus

## References

- normative-layer-probe.md — 17 wrong matches in 100 sentences, root cause analysis
- experiments-round5.md §C — 53 critical words, 20 equivalent phrase pairs, three-class matching validation
- ClauseBoundarySpikeTest — POS-tag clause boundary detection spike (14/14 filtered, 9/9 retained)
- TemplateMatch.java, StructuralMatcher.java, SvoMatchingStrategy.java, AdaptiveTemplateRegistry.java — current implementation
- casehubio/platform#1015 — related rule language work, source of matchAllComplete() exploratory code
