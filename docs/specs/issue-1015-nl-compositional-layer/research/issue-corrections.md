# Issue corrections — casehubio/platform#1015 and sub-project issues

Statements in the filed issues that no longer match `decisions.md` or `research-report.md`, with corrected wording. The issues have not been edited. #1018, #1023 and #1025 need no correction.

## #1015, design and research summary comment

| # | Where | Says | Corrected wording |
|---|---|---|---|
| 1 | What is proposed, last bullet | "a text is accepted if and only if it has exactly one reading" | "a text is accepted only if it has exactly one reading. This is necessary and not sufficient: every reading above the canonical checker is also verified independently (D26)." |
| 2 | What was measured, models normalising | "ambiguity missed in 2 to 11 of 55 items depending on the model" | "ambiguity missed in 2 to 7 of 55 items depending on the model" (round 7: 7, 7, 2) |
| 3 | What was measured, writer given the schema | "83 to 92% matched with no model (first-choice phrasing 55 of 63 and 83 of 84)" | "80 to 92% matched with no model: 92% and 83% with the round 9 stages on the two unseen sets, 80% with the full round 11 stack; first-choice phrasing 83 of 84 (round 9) and 55 of 63 (round 11, full stack)" |
| 4 | What was measured, wrong accepts | "Wrong accepts after an independent conservation check" | "Wrong accepts after the conservation check and construction rules … (one wrong accept under attack was added by a construction rule)" |
| 5 | Conclusion 5 | (missing) | Add: "Learned material applies to run-time statement namespaces only. Rule text is authored: a rejected rule is rewritten by its author model against the schema, and nothing is learned from it. The seven further admission checks proposed in round 8 are not a precondition of the exact-statement default; they are a possible route to widening it." |
| 6 | Conclusion 6 | "A missed statement is normalised once by a model and matches mechanically afterwards." | "A statement that no tier matches is unmatched for that occurrence. Normalising it with a model is a separate step outside the match, whose result (an exact-statement entry) applies to later occurrences. Whether a consumer may instead wait for that normalisation and use it for the current occurrence is not yet decided." |
| 7 | Conclusions | (missing) | Add: "Open: where exact-statement entries and aliases are stored, at what tenant and model-version scope, and what happens to them when the model changes (#1022)." |

## #1020 (1/5 typed clauses and expressions)

| # | Where | Says | Corrected wording |
|---|---|---|---|
| 1 | Context, first paragraph | "a text is accepted if and only if it has exactly one reading" | "a text is accepted only if it has exactly one reading (necessary, not sufficient)" |

## #1021 (2/5 outline, reference, firing and forward rules)

| # | Where | Says | Corrected wording |
|---|---|---|---|
| 1 | Context, decisions line | "Decisions D2, D7, D8, D9, D15, D16, D23" | "Decisions D2, D7, D8, D9, D10, D15, D16, D23, and D26 for "no invented things"" (the stored form and the no-antecedent rule are in scope) |
| 2 | Scope, outline parser | "`Definition: … if …` used as a term" | "`Definition: <term> if all of the following hold:` (or `if any of the following hold:`) used as a term" |
| 3 | Scope, reference and binding | "block scope" | "block scope: something introduced inside `any of:`, `none of:`, `exactly one of:`, `at least N of:` or `not:` cannot be referred to outside that item, each item of such a group is separate, and an introduction is never moved out of `none of:` or `not:`" |

## #1022 (3/5 run-time statement matching)

| # | Where | Says | Corrected wording |
|---|---|---|---|
| 1 | Context, first bullet | "(first-choice phrasing 55 of 63 and 83 of 84)" | "(first-choice phrasing 83 of 84 and 56 of 63 with the round 9 stages; 55 of 63 with the full round 11 stack)" |
| 2 | Context, last bullet | "An independent conservation check on the result … After it, 5 of 276 …" | "An independent conservation check and construction rules … After them, 5 of 276 …; one construction rule added a wrong accept under attack" |
| 3 | Scope, miss path | "The miss path: a model normalises a missed statement once; an exact-statement entry (literal values free) is admitted automatically by default and matches mechanically afterwards." | "The miss path: a statement no tier matches is unmatched for that occurrence. Normalising it with a model is a separate step outside the match; the resulting exact-statement entry (literal values free) is admitted automatically by default and applies to later occurrences." |
| 4 | Scope | (missing) | Add: "Learned material (exact-statement entries, aliases, variations) applies to run-time statement namespaces only; variation seeding and the adaptive registry stay barred from rule namespaces." |
| 5 | Phases that need further design | (missing) | Add: "**Waiting on a miss:** whether a consumer may wait for a missed statement to be normalised and use the result for the current occurrence, or must treat it as unmatched. The existing registry's adaptive fallback returns a model-derived match for the current occurrence; that is excluded for rule and governance namespaces." |
| 6 | Phases that need further design | (missing) | Add: "The seven further admission checks proposed in round 8 are a possible route to admitting some generalising entries automatically; the exact-statement default does not depend on them." |

## #1024 (5/5 sequences and inference)

| # | Where | Says | Corrected wording |
|---|---|---|---|
| 1 | Context, event sequences | "logic circuits of events are the group keywords (`all of:`, `any of:`, `exactly one of:`, `at least N of:`, `not all of:`)" | Add: "`not all of:` is a sequence-only keyword, not a general group. Schema v2.1's sequence section lists only `all of:` and `any of:` over event items; the other circuit keywords belong to the provisional approximation (D17)." |

## Status

All corrections above were applied on 2026-11-30: issue bodies #1020, #1021, #1022 and #1024 were edited, and the summary comment on #1015 was edited in place.
