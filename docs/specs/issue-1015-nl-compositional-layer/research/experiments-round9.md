# Experiments, round 9 — the deterministic structural pre-pass, on held-out statements and under attack

> **Later rounds.** The rules of construction (finding 3) became the conservation check and construction rules of round 11 (D26), measured only as part of the full stack with assembly and aliases; the schema tier on its own has not been re-attacked (D24). The restricted context rule (finding 4) is withdrawn in favour of "no invented things" (D7, D26; not built).
> Writers without the schema moved to type-driven assembly (round 10, D25).
> In-sample results are not evidence for admitting a layer (D26). The held-out set here was the unseen set for round 10 (54% with assembly) and is in-sample for the round 11 fixes (261 → 317 of 480).

Throwaway. Question: do deterministic steps before matching (splitting an item into clauses, reference rewrites, closed equivalent wordings) raise the share of blind-written statements matched with no model, do they still do so on statements the rules were not developed against, and do they stay safe under attack?

Everything is in exp3/prepass/: implementation-report.md (stages, choices, in-sample runs), heldout/ (40 new intents, key, six blind writers, runs, judgement, miss analysis), attacks.tsv and attacks-notes.md (318 attacks, 62 controls, written without sight of the implementation), runs/ (attack runs and judgement). Code: platform …/svo/experiment1015h/. A separate probe on compiling a clause to a subscription filter is in experiments-round9-expression.md.

## Stages

FP (normalise equivalent trees), CTX (a same-line back-reference binds to the thing introduced on that line), SPLIT (sentences, `;`, inline `all of:`), EQ (closed equivalent wordings), REF (`the P of <Name>`, in-clause pronoun when exactly one thing fits), CLAUSE (relative clauses, `with`, coordination, `one of …`, by generate-and-test), L1FIX (names after a comparator). Acceptance is unchanged: exactly one distinct tree.

## Results

**In-sample (the 960 statements of round 8, which the rules were developed against)**

| Stages | Key tree | Share |
|---|---|---|
| none, with variations (round 8) | 371 | 38.6% |
| FP + CTX | 471 | 49.1% |
| + SPLIT | 529 | 55.1% |
| + EQ | 558 | 58.1% |
| + REF | 610 | 63.5% |
| + CLAUSE | 702 | 73.1% |
| + L1FIX | 738 | 76.9% |
| all + variations | 769 | 80.1% |

The 20 wrong accepts of round 8 (same-line back-reference) are gone. No near-miss was accepted with its intent's tree.

**Held-out (40 new intents, 480 a/b statements, never seen while the rules were written)**

| | none + variations | all stages | all + variations |
|---|---|---|---|
| All | 116 (24.2%) | 211 (44.0%) | 218 (45.4%) |
| Conditions, writers given the schema (168) | 82 (49%) | 153 (91%) | 154 (92%) |
| — first-choice phrasing (84) | 56 | 83 | 83 |
| — second phrasing (84) | 26 | 70 | 71 |
| Conditions, writers without the schema (168) | 34 (20%) | 56 (33%) | 60 (36%) |
| Facts about named things (144) | 0 | 2 | 4 |

- For writers given the schema, the rules generalised: 92% on unseen conditions, the same level as in-sample.
- For writers without the schema, they did not: a gain of about 15 points against about 33 in-sample. Their 108 condition misses fall into 24 small categories of wording the development set did not contain (`Whenever`, `belongs to`, `that customer`, `is not under`, `is worth`, `is in France`).
- Facts about named things failed almost entirely for one reason: the held-out facts name pets and companies as well as people, and there is no form for stating which type a name has. Writers wrote `The pet Max is 12 years old`, `Globex is a company.`, `company "Globex" is inactive` (140 statements). Rewritten by hand as labelled lines, nearly all match. This is a schema gap, not a rule gap.
- Variations added 7 statements.
- Misses by group (262): construct new to the development set 156 (140 of them name typing); mechanism not implemented 48; rule did not generalise 49 (40 from writers without the schema); schema-legal text refused 0; paraphrase or writer error 9.

**Wrong accepts on held-out statements (274 accepted, judged)**

- All 40 accepted near-misses were accepted with their own meaning.
- 2 wrong, 1 ambiguous. Both wrong accepts have one cause: a rewrite deleted a restricting phrase and what remained was still valid (`An order placed within the last 7 days is for more than $500` lost the date condition; `the number of distinct customers among the product's orders` lost the product).

**Adversarial set (318 attacks, 62 controls; 192 accepted, judged against the trees)**

| | Accepted, right | Wrong accept | Ambiguous accept |
|---|---|---|---|
| New with the stages | | 7 | 3 |
| Already present without the stages | | 4 | 7 |
| Total | 171 | 11 | 10 |

- 61 of 62 controls accepted, all right. 102 attacks that have one correct reading were rejected (coverage, not safety). The stages removed 2 wrong accepts that occur without them.
- New wrong accepts, by weakness: coordination cut under a negated subject (`No customer is suspended and has …`); `among O's Xs` dropped without a type check; `<Name> has a dog` read as the named thing's own kind; a pronoun bound to something inside a negation, or to a related thing, then filled in by the context rule; coordination and attachment generating one scope where two exist (the ambiguous accepts).
- Already present in the layers beneath: `has departed` read as a state; a gendered pronoun bound against gender; a one-word property match across types; a repeated unlettered `a customer`; a definite phrase filled from context when a related thing was meant.

## Findings

1. The pre-pass works for its intended audience. With the schema given to the writing agent, mechanical matching of unseen conditions rises from 49% to 92%, and first-choice phrasing reaches 83 of 84.
2. It does not rescue writers without the schema, and further rule-writing for them does not converge: each new set of statements brings new wording. The style guide is the mechanism; the pre-pass covers the forms the guide permits plus ordinary structural variety.
3. Every wrong accept, here and in round 8, is a unique reading. The no-ambiguity rule does not catch them. Two rules of construction would have prevented most:
   - **A rewrite must account for every word.** A rewrite that drops a word outside a closed ignorable list fails, and the statement is rejected.
   - **The generator must produce every scope.** Coordination, negation and attachment must each generate their rival readings so that disagreement rejects. Where that is not done, the construct must be rejected.
4. The context rule (adding `there is a <type>` for an unintroduced `the <type>`) is involved in most of the remaining wrong and ambiguous accepts across rounds 8 and 9. It should not apply when the type is reachable by a relation from a thing already in the item, nor to a definite phrase that a rewrite produced.
5. Schema gaps exposed: a form for stating the type of a named thing; whether an event noun without an event clause denotes the event or the thing.
6. Development-set results overstate: 80% in-sample against 45% held-out overall. Only held-out and attack figures should be used for decisions.

## Limits

One run per writer; the held-out intents were written by a model in the style of the first set; the attack key contained debatable rows (three corrected by the judge); the judge and the adversary were single models; no fix proposed here has been implemented or re-attacked; timings depend on load (a 10 s cap per statement was used).
