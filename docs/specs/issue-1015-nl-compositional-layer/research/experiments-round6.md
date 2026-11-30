# Experiments, round 6 — compound sentences, names, pronouns; "no ambiguity" as the rule

> **Later rounds.** Both remaining wrong accepts are still open; contradictory values would be caught by the consistency check specified after round 11 (D26, not built).
> From the "Not done" list: facts about named things failed in round 9 for want of a form stating a name's type, added experimentally in round 11; names in object position produced wrong accepts in rounds 10 and 11 (`exp3/assembler/eval/judgement-r10.md`, `exp3/round11/eval/judgement-r11.md`).
> The generator gaps listed as silent risks became the central safety finding of rounds 8–11: every wrong accept found was a unique reading (`research-report.md` §8.1).

Throwaway. 104 probes with expectations written first, as a rewrite layer over the round 5 layer (expand an item to canonical flat lines, re-ask the checker). Code: platform …/svo/experiment1015f/ (1,426 lines). Probes: exp3/probes-compound.md.

Three resolvers compared:
- FIXED — pronoun means the item's subject; number-driven plurals.
- GT — generate every candidate reading over the things of the item, check each, accept only if exactly one distinct tree remains.
- GTX — as GT, with candidates also drawn from earlier lines.

| | Correct | Wrong accept | Wrong reject |
|---|---|---|---|
| FIXED | 90 | 8 | 6 |
| GT | 100 | 2 | 2 |
| GTX | 100 | 2 | 2 |

Every accepted probe produced the same tree as its hand-written outline (the hand-written forms used the layer's own label and clause choices).

## Worked example

`Mark has brown hair, his eyes are blue and his age is 51. He has a pet dog.` expands to:

```
there is a person M
person M's name is "Mark"
person M's hair colour is brown
person M's eye colour is blue
person M's age is 51
person M has a dog pet D
```

- A misspelt value is rejected, never corrected: `'bule' is not an eye colour of a person; closest: blue`.
- `Mark has blonde hair and John has brown hair, they both have blue eyes` is accepted once the model declares the alias (blond, also written blonde): each person gets eye colour blue.

## Findings

- The fixed "pronoun means the subject" rule is unsafe: five of its wrong accepts are cases where a reader means the more recent thing (`Mark has a pet dog. It is black.` read as Mark's hair). Generate-and-test rejects or resolves all of them.
- Cross-line pronouns are unsafe: with candidates from earlier lines, inserting a line changed `its amount` from the order to the payment, accepted both times. Within the item, 336 of 336 insert-a-line variants kept the same expansion and tree.
- Model changes: five single-property additions turned accepted items into rejected ones, never into a different meaning. Stored text must be re-validated when the model changes; stored trees are unaffected.
- One break of that property: two simultaneous model additions changed `Rex has a red coat` from a person to a pet, accepted both times. Cause: a reading the checker rejects as internally ambiguous was discarded instead of counted as a reading.
- Remaining wrong accepts under GT: `a customer has an overdue invoice and its status is active` (unique only because "active" is not an invoice status; a reader takes "its" as the invoice) and `Mark has brown and black hair` (contradictory values not detected).
- Remaining wrong rejects under GT: `his eyes are not blue` (negation needs the property name); `They all have blue eyes` with three subjects (subsets counted as rival readings — fix: a plural pronoun means the maximal set).
- Generator gaps (readings never produced, hence silent risks): singular "they"; collective readings beyond those hand-listed; animacy; "his dog" without introduction is refused rather than enumerated.
- Cost: mean 4.1 readings per item (max 44); about 9 ms mean, 134 ms max. Listing readings is clear at two and unusable at eleven.

Decisions taken in the probe: several sentences per item allowed; a name is read only in the shape `Mark` ("MArk" rejected); one thing keeps one pronoun within an item (gender not modelled); "the same age" is equality for exactly two subjects; bare numbers that fit two properties are rejected (`Mark is 51`).

## Recommendation

Generate-and-test within the item, with fixed exclusions: no cross-line pronouns; no "or" / "but" inside an item; one thing, one pronoun; a plural pronoun means the maximal set; collective readings always count as readings; bare counts and unintroduced possessives rejected; a value after "has" needs its property word; checker-level ambiguity counts as a reading. Stop there: no cross-item reference, no gender or animacy inference, no "respectively".

Not done: fact statements as a use of the same expansion; multi-word names; names in object position; definitions; split-into-lines rewrites for every rejection.
