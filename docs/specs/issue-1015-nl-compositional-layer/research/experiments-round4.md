# Experiments, round 4 — whole-rule checking on the real matcher

> **Later rounds.** Consequence 3 (variation tolerance only through listed patterns; growth by learned variations) was overtaken: round 5 built standard paraphrase into the matcher by word classes (D20); round 8 found automatic admission of learned variations unsafe; after rounds 10–11 only exact-statement entries are admitted automatically (D11).
> Schema v2.1 has since had changes decided that are not yet written into it (list in `README.md`).

Throwaway. This round changed main sources on the feature branch to find the real size of the change; the changes are exploratory, not reviewed production code.

## Result

The round 3 checker runs on the real `StructuralMatcher` / `SvoMatchingStrategy` with identical outcomes (status, tree, diagnostic text) on every input: authored-r1/r2/r3 (198 sections), negative probes (26), positive probes (10), corpus smoke (30), translated round 2 (10).

## Main-source changes (all additive)

| File | Change |
|---|---|
| template-registry-api `MatchingStrategy` | `CompleteMatch`, `CompleteMatches` records; default `matchAllComplete(index, tokens, surfaceLiterals, maxStepsPerPattern)` (+17 lines) |
| template-registry-nlp-svo `StructuralMatcher` | `LiteralMode {LEMMA, SURFACE}`, `Alignment`, `AlignmentResult`; `matchAllComplete(tokens, mode, maxSteps)` (+77 / −2) |
| template-registry-nlp-svo `SvoMatchingStrategy` | override of `matchAllComplete` (+25) |
| template-registry `NlpTemplateRegistry` | `tokenize(ns, input)`, `matchAllComplete(ns, tokens, …)` (+22) |
| template-registry-nlp-svo `LiteralProtectingTokenizer` (new) | quoted text, money, numbers, percentages, ISO dates, hyphenated terms kept as single tokens in front of OpenNLP |

Existing tests before → after: api 141 → 141; nlp-svo 63 → 66; registry 115 → 116; all pass.

Adaptations needed: adjacent variables still refused at compile (count + noun registered as one slot, split in the binder); possessives split in the rule layer; match order made deterministic (index map order is unspecified); slot names must satisfy the regex tier's naming rule.

## What is reused and what is bypassed

- Reused: pattern syntax, `TemplateDefinition` / `TemplateNamespace`, `StructuralMatcher.compile`, index build, structural summaries, OpenNLP word splitting.
- Bypassed on the rule path: regex tier, keyword filter, discrimination trie, greedy match, scores and threshold, near-miss, `CollisionDetector`, traces, lemmas, part-of-speech tags, `VariableConstraint`.

Measurements behind the bypasses (506 clauses):
- Regex tier: matched 222 of 229 accepted condition clauses but named the rule path's template in only 151, and accepted 17 of 18 clauses the rule path rejects.
- Keyword filter and trie: each dropped the winning pattern once (OpenNLP lemmatised "no" as "nowhere").
- Greedy match and score: the winner tied for top score in 180 of 411 clauses; 22 of 23 rejected clauses scored above the 0.5 threshold.
- `CollisionDetector`: 26 collisions flagged over 46 patterns, all overlaps the type system resolves — not meaningful for typed shapes.
- `traceAll`: agreed with the nearest-form diagnostic in 8–9 of 12 — unreliable for diagnostics.
- Adaptive registry: by code reading, the new methods do not reach its fallback. Variation seeding must not run on rule namespaces.

## Ambiguity and cost

- 46 condition patterns (34 templates) plus action and event forms. Structural matches per clause: mean 1.4, max 3. After resolution and typing: 0 distinct trees for 24 clauses, 1 for 482, more than 1 for none.
- Per clause: mean 237 alignment steps, max 1,092; matcher mean 8.5 µs. Whole rule check mean 178 µs. Tokenizer 509 µs per line (about 60× the matching) for tags and lemmas the rule path does not use. An adversarial 321-token line took 29 ms; a step cap or length limit is a cheap guard.

## Schema v2.1 (exp3/schema-v2.1.md)

Adds "on or before" / "on or after"; inclusive "within … of"; event-anchored windows for counts, absence and presence; a first-class DECLINED outcome for NOTE-only sections; firing sentence reduced to "a rule that matches fires; things an action mentions are acted on individually; everything else only has to exist". The none-of reference diagnostic now suggests a nested `all of:` or a zero count. Re-run of authored-r3: 60 accepted, 5 declined, 1 rejected; no tree changes. Gap found: date comparisons take no literal date.

## Consequences

1. The rule path is a new, small matching mode beside the existing one — about 140 added lines across four files plus a pre-tokeniser — not a change to existing behaviour.
2. "Reuse the existing registry" holds for the template model, pattern syntax, compile step and tokenizer; it does not hold for the matching tiers, scoring, collision detection or traces.
3. Variation tolerance for rules is therefore: listed alternative patterns and optional parts, matched exactly on surface form. The lemma and fuzzy tiers do not take part. Growth by learned variations means adding listed patterns.
4. Open: per-namespace tokenizer selection (or a plain whitespace tokenizer for rule namespaces); adjacent variables in complete-match mode; a registration lint suited to typed shapes; literal dates.
