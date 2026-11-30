# Experiments, round 3 — joined prototype and the first authoring loop

> **Later rounds.** Changes 2, 5, 8 and part of 4 (DECLINED outcome, the none-of diagnostic, event-anchored windows, "on or before / after", inclusive "within … of") went into schema v2.1 (`experiments-round4.md`).
> Change 1 (an explicit `once per` control, firing defined over time for event rules) was not adopted: D8 leaves firing over time undesigned.
> The prototype's outcomes were reproduced on the real matcher in round 4.

Throwaway code. Inputs and outputs under explorations/exp3/ (schema-v2.md, model-billing.md, model-travel.md, intents-corpus.md with key, loop/).

## Prototype (platform …/svo/experiment1015c/)

`check(ruleText, model)` returns ACCEPTED with a typed tree or REJECTED with a diagnostic (line, text, nearest form, reason, available alternatives, suggested rewrite). Covers every surface form in schema v2: outline, definitions for any type, sequences and timeouts (structure only), labels and "another", navigation joins, date-to-date, selections, filtered and windowed aggregates, numeric change, scope and firing. Data model is swappable (billing, travel). 53 clause patterns.

Limits: re-implements strict + all-alignments matching with its own tokeniser — does not call the real `StructuralMatcher`; no Drools output; no distinctness or symmetry constraints emitted; ambiguity not re-measured at 53 patterns; one silent mis-bind (window attached to the wrong collection's date) found and fixed during development.

Coverage of the 150-rule external corpus, estimated by inspection: 69 expressible as written, 42 awkwardly or partially, 39 not. Weakest: same-type entities (15 / 18 / 24 of 57), arithmetic (1 / 2 / 11 of 14), recursion (0 of 5), sequences (10 / 11 / 11 of 32).

Deliberately unsupported in schema v2: recursion and two-subject definitions; arithmetic beyond "N times"; priorities, overrides, truth maintenance; periodic re-arming; "all different" over a group; "N of which M"; conditions on counted or absent events; calendar sameness beyond same day; list membership, text operations, null tests.

## Test set

66 requests transposed from the external corpus onto the two models by an agent that had not seen the rule syntax, with an answer key. 60 supported (joins 43, date/window 30, sequence/timeout 20, same-type 19, aggregates 10, definitions 10, simple controls 8) and 6 deliberately unsupported.

## Authoring loop

An independent, smaller author model saw only the schema, the models and the requests; three rounds; rejected rules rewritten from diagnostics only.

| Round | Accepted | Rejected |
|---|---|---|
| 1 | 56 | 10 |
| 2 | 60 | 6 |
| 3 | 60 | 6 |

Five of the six final rejections are deliberate declines (NOTE only). One rejection was fixed by following a diagnostic's suggestion verbatim; for three the suggestion was wrong (it would have inverted a negation) and the author found a count-based form instead.

## Independent judgement against the key

| Verdict | Final | First attempt |
|---|---|---|
| Correct | 36 | 34 |
| Minor (boundary, inclusivity, or ambiguity in the request) | 19 | 17 |
| Wrong meaning | 3 | 3 |
| Declined rightly | 6 | 6 |
| Declined wrongly | 1 | 1 |
| Rejected | 1 | 5 |

- No mis-bind found (no case where the checker bound text to something the text does not plausibly say).
- Wrong meaning: one by author wording ("in a row" lost — the in-between clause was available); two by schema gaps disclosed in a NOTE ("same calendar week"; a timeout that cannot carry a condition).
- All six unsupported requests handled acceptably (clean decline, stated partial, or an acceptable alternative).
- Retries improved acceptance for four sections and fixed no meaning problem.

Findings:
1. Firing granularity is the largest source of "minor" verdicts: for event rules it is undefined over time (per account vs per event), and the checker keys firing on the root variable of a navigation phrase rather than the thing mentioned ("the customer of the account of withdrawal A" fires per withdrawal).
2. Windows on counts and absence are anchored on now, not on the triggering event (two rules); time-vs-date comparison and inclusivity of "within" are unspecified.
3. Same-type pairs: distinctness held everywhere; equal-value edge cases and per-ordering firing remain.
4. Checker more permissive than the schema in five small ways (e.g. "a flight has an origin" binding an unused variable; zero durations; time-vs-date). No schema form wrongly rejected. NOTE-only sections are reported as rejections.
5. The diagnostic for a reference into a none-of group suggests a rewrite that inverts the meaning.

Most valuable changes, by number of the 66 affected:
1. Define firing for event rules, with an explicit `once per` control, and key firing on the thing mentioned.
2. A first-class DECLINED outcome; action-slot diagnostics that say when to decline.
3. Wider definitions: numeric terms, "has <term>", two subjects.
4. Time semantics: time vs date, inclusivity, "at least <duration> after", "on or before / after", "is in the past".
5. Correct the none-of reference diagnostic (suggest nested all-of or a zero count).
6. Lint same-type sequences lacking an in-between clause and symmetric unordered groups.
7. Conditions or defined terms on timeouts and in-between clauses.
8. Event-anchored windows for counts and absence.
9. Require a NOTE when flattening or renaming.
10. A thing-less action, calendar-unit sameness, a missing-value test.

## Reading of the result

On requests derived from other systems' rules, a smaller model writing from the schema alone produced a rule judged correct or minor for 55 of 60 supported requests on the first or later attempt (51 on the first), with 3 wrong meanings, and none of the 66 mis-bound. Limits: one author run, one judge, a prototype matcher rather than the production one, a key written by an agent, and judgements that depend on semantics the schema leaves undefined (firing over time, inclusivity).
