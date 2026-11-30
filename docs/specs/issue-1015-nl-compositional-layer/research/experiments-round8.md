# Experiments, round 8 — mechanical hit rate at run time, and safety of learned variations

> **Later rounds.** The reachable-rate estimate ("realistic 80–88%") was measured on unseen sets in rounds 9–11: 83–92% of conditions only for writers given the schema; 30–60% for writers without it (`research-report.md` §7).
> The seven proposed admission checks were never built. Automatic admission is now limited to exact-statement entries; anything that generalises goes to review, and the seven checks remain an open item for those entries only (D11, `decisions.md` Open items).
> The context rule of consequence 5 was narrowed in round 9 (CTX) and then withdrawn: a definite with no antecedent resolves through the single model relation to a thing already present, or is rejected (D7, D26; not built).

Throwaway. Question: with no language model at run time, how much blind-written schema-like English is matched to the right typed tree, how much do pre-seeded variations add, and are variations learned from misses safe to admit automatically?

Everything is in exp3/runtime/: intents and key (80 meanings over billing, travel, people), writers/ (six blind writers), seed/ (433 seed variations, regression corpus), runs/ (run0 baseline, run1 seeded, run2 seeded + learned, judgement, miss analysis), learn/ (learner proposals, admission results), adversarial/ (attack set and report). Harness: platform …/svo/experiment1015g/ (`#run`, `#admit`); layers L0 canonical checker, L1 built-in flexibility (rounds 5 and 6), L2 variations; accept only on exactly one distinct tree.

## Set-up

- 80 intents given to writers in formal notation only. Six writers (three model sizes × two conditions): FREE (told only "plain schema-like English using the model's vocabulary") and SCHEMA (given schema-v2.1). Each wrote phrasing **a**, a deliberately different phrasing **b**, and a near-miss **n** (different meaning) for every third intent: 960 a/b statements, 157 near-misses.
- Seeds written ahead of time by a model that never saw the statements; every seed passed the automatic admission checks against a 495-row regression corpus.
- Learning: misses from four writers (377 rows, anonymised, near-misses mixed in unlabelled) went to blind learner models, which proposed variations or declined. Proposals went through automatic admission only. The other two writers were held out.
- Correct = accepted with the key's tree. Accepted statements with another tree were judged by hand (170 items).

## Hit rate (960 a/b statements)

| | Same tree as key | Share |
|---|---|---|
| Built-in layers only (run0) | 349 | 36.4% |
| + 433 seed variations (run1) | 371 | 38.6% |
| + 28 learned variations (run2) | 418 | 43.5% |

- Judged on run1: 62 further statements have the intended meaning in a tree form the fingerprint does not unify (state word as filter vs clause, converse comparison, `count > 2` vs `count ≥ 3`), so the true run1 rate is about 45% (433; the miss analysis, reading the trees without the judge, counted 63 and 434).
- By condition (run1, key tree): SCHEMA writers 43.8%, FREE writers 33.5%. By phrasing: **a** 51.9%, **b** 25.4%. Phrasing **a** from SCHEMA writers: 62%.
- Only 24 of the 433 seeds ever fired.
- Held-out writers gained 17 key-tree accepts from variations learned on other writers' misses (plus 7 with another tree), almost all through one variation (`the <property> of <Name> is <value>`).

## Wrong accepts (run1, judged)

21 of 170 judged accepts were wrong; none came through a seed variation.

- 20: a same-line back-reference becomes a second thing. `a car's odometer is over the car's service mileage` — the harness's context rule adds `there is a car`, so two cars are compared. All from SCHEMA writers.
- 1: an introduction inside `not:` is hoisted out of the negation.
- 83 of 85 accepted near-misses were accepted with their own (different) meaning, as they should be; none was accepted with the intent's tree.

## Why statements missed (504 rejected a/b statements, classified by reading)

| First thing that stops the match | n | Mechanism that would catch it |
|---|---|---|
| Item written as several sentences or `;` lines; inline `all of:` | 123 | deterministic split pre-pass |
| `the P of <Name>` | 56 | rewrite rule |
| `one of the T's Xs`, `among its …` | 45 | clause split |
| `with` / participle modifier | 35 | clause split |
| relative clause; coordination / ellipsis | 56 | clause split |
| comparator, tense, `or more`, `some` wording | 47 | closed equivalence sets |
| aggregates and other lexicon gaps | 33 | lexicon aliases generated from the model |
| pair of things in one clause | 20 | variation format extension |
| names after the comparator | 20 | fix in the compound-item layer |
| real paraphrase / ambiguous / model gap | 24 | model at authoring time, or stay rejected |
| timeouts, out of memory | 8 | harness |

- 288 of 504 misses span more than one clause. A variation renders one line and matches a whole item or segment, so it cannot reach them. This is the main reason the seeds added little.
- 178 misses are matcher defects on text the style guide allows.
- The lexical misses (`or more`, `does not exceed`, `was` / `has been`, `different from`, number words) are refused by admission check b or cannot be written in the format at all.
- Estimated reachable rate (upper bounds, cumulative, cheapest first): fingerprint fix 45% → split pre-pass 58% → equivalences 61% → reference rewrites 69% → lexicon aliases 73% → compound-layer fixes 78% → clause splitting 92% → format extensions 95%. A realistic figure is 80–88%. About 22 statements need a model or should stay rejected.

## Learning round

- 377 misses: learners proposed variations for 62 rows (33 proposals), declined 282 as beyond the variation format, 18 as ambiguous, 14 as inexpressible, 1 as malformed.
- Admission: 28 admitted, 5 refused (critical-word mismatch between alternatives; origin sentence still not accepted; slot type).
- Effect: +47 key-tree accepts and +23 with another tree across all writers; no accepted statement lost or changed.

## Safety of admitted variations (adversarial probe)

316 attack statements and 109 controls against all 28 learned variations and about 45 seed families.

| | Attacks | Rejected | Accepted, right | Wrong accept | Ambiguous accept |
|---|---|---|---|---|---|
| Learned | 172 | 88 | 57 | 18 | 9 |
| Seed | 144 | 69 | 54 | 18 | 3 |

5 of 28 learned variations and 10 seed families accept plausible English with a different meaning. All had passed every admission check. The guard that stops a slot capturing a critical word held in every case. Weaknesses:

- a noun in the wording is dropped by the rendering (`the rental has a passenger whose category is gold` → the renter is gold);
- a property word is ignored (`has no status of gold` → category ≠ gold);
- the rendering invents a pronoun (`Mark has a dog. The dog is white and is 40 cm tall.` → Mark's height is 40);
- a thing accepted in a date slot;
- one relation word mapped to another relation (`owns a company` → employer);
- a rendering that lands on an existing defect of the compound-item layer (`the dog belongs to Mark` → a pet named Mark);
- `for` treated like `in` before a duration.

Additional admission checks proposed (not implemented): model words in the pattern must appear in the rendering; re-run the origin with each other type swapped in and require the relation to be the one that type names; no pronoun or article change in a rendering unless present in the matched text; the tree must contain at least as many things as the pattern has thing slots; extra mutations (`the X` → `a X`, `in` → `for`, an earlier introduction of the same type); `for` before a duration as a critical word; a date slot filler must end in a date property.

## Consequences

1. Mechanical matching of free phrasing is at about 45% today, not near complete. The share rises to about 60% when the writing agent is given the style guide and writes its first-choice phrasing.
2. The style guide given to the writing agent matters more than matcher flexibility. First make the matcher accept everything the guide permits (178 misses are defects on permitted text).
3. Variations are the wrong tool for most misses. The largest gains are deterministic structural steps before matching: splitting an item into clauses (sentences, `;`, then relative clauses, `with`, `one of`), reference rewrites, and closed equivalence additions. Each needs its own no-ambiguity test.
4. Automatic admission with the present checks is not safe: about one learned variation in six admits a wrong meaning under attack. Automatic admission cannot be the default until the added checks are implemented and re-attacked; until then admitted variations need review, or a variation must be limited to the exact wording that prompted it.
5. Same-line back-reference (`a car … the car`) must bind to the thing introduced in that line; the context rule may add an introduction only when the item introduces no thing of that type.
6. Harness and layer limits found: fork time limit of five minutes; compound-item expansion does not terminate in reasonable time on label-style items (`person A; person B; …`); fingerprint does not unify several equivalent tree forms.

## Limits of this round

One run per writer and per learner; 80 constructed intents; writers were language models asked for a second, different phrasing, which inflates variety; the reachable-rate table is an estimate from classification, not a measurement; the adversarial attacks were written by one model.
