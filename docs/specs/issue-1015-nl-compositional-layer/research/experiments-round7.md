# Experiments, round 7 — language models as validators and normalisers

> **Later rounds.** Three of the schema gaps in consequence 4 have since been settled: `between` includes both bounds (sub-project 1 spec §6); a reference on the same line binds to the thing introduced on that line (round 9 CTX, D7); a form for stating facts is listed as a pending schema change (`decisions.md` Open items). None is yet written into schema v2.1; see the schema-changes list in `README.md`.

150 items of free-English rule prose (exp3/validation/set.md) with an answer key written beforehand (key.md): 55 ambiguous, 80 clear (49 needing normalising, 16 clear only because the data model settles them, 15 controls), 15 clear but not expressible. Three models of different sizes each acted alone: verdict AMBIGUOUS with readings, CLEAR with a canonical rewrite, or NOT-EXPRESSIBLE. An independent judge scored them (judgement.md) and ran all 223 CLEAR outputs through the deterministic checker. One run per model; constructed probes, not real author prose.

## Results (key as written)

| | small | medium | large |
|---|---|---|---|
| Ambiguous items flagged (of 55) | 44 | 45 | 53 |
| Ambiguous items called clear (missed) | 7 | 7 | 2 |
| False alarms on clear items | 4 | 4 | 1 |
| Clear items declined as fact statements | 13 | 11 | 0 |
| Normalisations: faithful / minor / changed / invalid form | 61 / 0 / 0 / 2 | 62 / 1 / 0 / 2 | 79 / 0 / 0 / 0 |
| Not-expressible items correctly declined (of 15) | 15 | 15 | 15 |

- Normalising clear text was reliable: no change of meaning in 207 normalisations; no invented syntax for inexpressible items (45 of 45 declined).
- Detecting ambiguity was not reliable enough for a single model as gate: the two smaller models silently resolved about one ambiguous item in eight, the largest about one in 27.
- Missed ambiguities by cause: inclusive / exclusive boundaries ("up to 2", "between 5 and 10"); attachment of a modifier or relative clause; negation over a conjunction ("not active and employed by …"); and/or mixing; plural with a measure (sum, each or any); elliptical conjunction; "the same".
- One item was missed by all three (negation scope). On every ambiguity missed by two or three models, they chose the same reading, so comparing their canonical texts gave no signal.
- The deterministic checker accepted 219 of 223 CLEAR outputs and rejected the 4 malformed ones with usable diagnostics. It cannot detect a silently chosen reading: every missed ambiguity was accepted.

## Combining models

| Accept as clear when | Missed ambiguities left | Clear items lost (of 80) |
|---|---|---|
| Largest model alone | 2 | 1 |
| Any two of three (majority) | 5 | 14 |
| All three | 1 | 18 |
| Largest + smallest both | 1 | 17 |

Majority voting is worse than the largest model alone. The useful combination is to treat any model's AMBIGUOUS verdict as a question to the author (never a vote).

## Consequences

1. Model normalisation at authoring time is supported by the evidence; model ambiguity detection needs backing.
2. Deterministic triggers for the causes models missed — a mandatory clarifying question whenever the text contains: boundary words ("up to", "between", "falls to", "N days past due"); "not" before a conjunction; mixed and / or; a shared modifier over coordinated nouns when the model fits both; a relative clause after "X of / with Y" when the state fits both; a plural with a measure predicate. These are cheap pattern checks on the source text, applied before or alongside the model.
3. Where models were dependable in this set (few items each): pronouns, typing of names, comparative ellipsis, quantifier scope, "respectively", vague terms, time anchoring.
4. Schema gaps exposed: no form for stating facts (16 items handled three different ways); inclusivity of "between" unstated; no inclusive "at least N ago"; whether a thing may be introduced and referred to on one line.
5. Pipeline indicated: author model → deterministic ambiguity triggers and model validator (any flag becomes a question) → normaliser → deterministic checker → typed tree; boundary examples and expected cases as the check on meaning.

## Corrections to the key

Three items reclassified by the judge (one plainly wrong, two judgement calls); under the corrected key the largest model misses 2 of 56 with no false alarms.
