# Natural-language rules — research record (casehubio/platform#1015)

Research and experiments behind schema-like English for rules and agent statements: language models write it, people read it, and it is matched deterministically to typed trees that compile to Drools rules and expressions, with no model at run time. This folder is a map of that work. Specs that follow from it live one level up.

**Convention.** Experiment write-ups are records of what was found at the time and are not rewritten. Where a later round revised, refuted or overtook something in a file, a short block headed **Later rounds** at the top of that file says what changed and where the current position is. The current understanding is in `research-report.md` and `decisions.md`.

## Start here

| File | What it is |
|---|---|
| `research-report.md` | The research report: design layer by layer, prior art, every experiment with its numbers, safety findings, predictions that failed (§9), claims and their standing (§11), open problems. |
| `decisions.md` | Decision log D1–D26 with alternatives, rationale, trade-offs, sources, evidence class and status; superseded approaches, constraints, governing principles, open items. |
| `../2026-11-30-typed-clauses-and-expressions-design.md` | The approved spec for sub-project 1 (typed clauses and expressions). |
| `exp3/schema-v2.1.md` | The canonical form as last written down (the style guide given to writers). The changes listed under "Schema changes not yet in schema v2.1" below apply on top of it. |

## Current documents

| File | What it is |
|---|---|
| `research-report.md` | See above. |
| `research-report-factcheck.md` | Log of an independent check of the report against its source files: 52 corrections, 6 items that could not be verified. |
| `evidence-inventory.md` | Index of every source and measurement: external sources, internal code, each experiment (question, sizes, blind or not, unseen or in-sample, how judged, numbers with denominators, limits), claims and their support, reversed claims, open risks, worked examples, discrepancies between files. Covers rounds 1–11. |
| `decisions.md` | See above. |
| `external-rule-corpus.md` | Reference corpus: 150 rules from other systems and the literature (IBM BAL, Drools, Esper, Siddhi, Flink, SBVR, RuleSpeak, DMN, ACE, Logical English, Catala, OPA, Corticon), with a construct inventory, hard cases and practitioner evidence of what goes wrong. |
| `decisions-consistency-log.md` | Log of the edit that made each decision in `decisions.md` state its current position, with the points the sources left unsettled and how each was resolved. |
| `issue-corrections.md` | Statements in the filed issues (#1015 summary comment, #1020–#1024) that no longer match the decisions, with corrected wording. The issues themselves are unchanged. |
| `README.md` | This map. |

## Experiment records

In order. "Revised" means the file carries a **Later rounds** note at its top.

| File | Question | Headline result | Status |
|---|---|---|---|
| `experiments-round1.md` | Can the existing matcher match flat clauses; can an outline run through Drools; can a model author rules from a schema; can boundary examples be made without a solver? | Strict matching with all split points: 100 of 100 clauses (raw matcher 90, with 4 wrong accepts that dropped text); outline → DRL ran in 21 tests; 167 of 171 mutants killed. In-sample. | Revised |
| `experiments-round2.md` | Which fixes work for round 1's failures (shapes, slot splitting, Drools semantics, boundary presentation)? | 105 correct accepts, 0 mis-binds on 116 independently authored clauses; enumerating splits 259 of 263 correct, 0 wrong rejects; Drools compile forms observed on hand-written DRL; typical case plus boundary row loses no killable mutant on 12 rules. | Revised |
| `experiments-round3.md` | Can an independent smaller model write rules from the schema, with reject-and-retry on a prototype checker? | Correct or minor for 55 of 60 supported requests (51 first attempt); none of 66 mis-bound. One author run, one judge. | Revised |
| `experiments-round4.md` | Does the checker run on the real matcher, and how large is the change? | Identical outcomes on every input; about 140 added lines; 506 clauses: 482 one tree, 24 none, 0 more than one; existing tiers bypassed on measurement; schema v2.1 written. | Revised |
| `experiments-round5.md` | Morphology, pronouns and built-in flexibility: what is accepted wrongly, and what fixes it? | Plural and agreement tables remove the wrong accepts; three word classes accept 27 of 27 paraphrases (lemma matching 6 wrong accepts); typed-constituent fallback 21 of 21 with 3 wrong accepts. | Revised |
| `experiments-round6.md` | Compound items with names and pronouns: fixed rule or generate-and-test? | Generate-and-test 100 correct, 2 wrong accepts, 2 wrong rejects of 104 probes, against 90 / 8 / 6 for "a pronoun means the subject". | Revised |
| `experiments-round7.md` | Can models validate and normalise free rule prose? | 0 meaning changes in 207 normalisations; ambiguity flagged in 44, 45 and 53 of 55 items by three models; majority voting worse than the largest model alone. | Revised |
| `experiments-round8.md` | Run-time hit rate with no model, value of seeded variations, safety of learned variations. | 349 → 371 → 418 of 960 statements with the key tree (36.4% → 38.6% → 43.5%); 5 of 28 learned variations accepted wrong meanings under attack. | Revised |
| `experiments-round9-expression.md` | Does a one-clause tree compile to a subscription filter? | 50 of 55 clauses compile; MVEL 129 of 129 cases correct (non-null events); JQ through the engine 0 of 129. | Revised |
| `experiments-round9.md` | Does a deterministic structural pre-pass raise coverage on unseen statements, and is it safe? | Unseen conditions from writers given the schema 49% → 92%; without the schema 20% → 36%; 7 new wrong accepts among 192 accepted attack statements. | Revised |
| `normative-layer-probe.md` | Do the matcher's weaknesses affect the qhorus normative layer? | 17 of 100 sentences matched wrongly, 14 at score 1.0; filed as platform#1018 and qhorus#549. | — |
| `experiments-round10.md` | Does type-driven assembly do better for writers without the schema, and does it fail by rejecting? | 261 of 480 unseen statements (54%); first-choice conditions from writers without the schema 52 of 84; coverage does not converge on a vocabulary list; 14 of the assembler's 33 accepts under attack wrong or ambiguous. | Current |
| `experiments-round11.md` | Does an independent conservation check plus construction rules remove the wrong accepts, at what cost? | Fresh statements: 16 of 294 → 5 of 276 accepts wrong (only 3 of 11 removals by design); blind attacks: 14 of 51 → 10 of 41 wrong; definites with no antecedent remain the leading cause. | Current |

## Data and test sets (`exp3/`)

All statement sets and attack sets below have now been read by implementers: the round 8 set was the development set from round 9 on, the round 9 held-out set and the round 8–10 attack sets are in-sample for the round 11 fixes, and the round 11 sets were judged and their residue read. A further measurement needs new unseen statements and a new blind attack set (D26).

**Statement sets with keys**

| Where | Round | Contents |
|---|---|---|
| `exp3/intents-corpus.md`, `exp3/intents-corpus-author-view.md` | 3 | 66 requests transposed from the external corpus onto two models, with answer key; the author view omits the key. |
| `exp3/validation/` | 7 | `set.md` (150 items of free rule prose), `key.md`, each model's outputs (`out-*.md`), checker inputs and reports (`checker-in-*`, `checker-report-*`), `judgement.md`. |
| `exp3/runtime/` | 8 | 80 intents with key (`intents-key.md`, `.tsv`; writer view), `writer-brief.md`, `writers/` (W1–W6: 960 a/b statements, 157 near-misses), `seed/` (433 seed variations, regression corpus, notes), `learn/` (learner briefs, proposals, admission), `smoke/` (harness smoke run), `runs/` (run0–run2, `judgement-run1.md`, `miss-analysis.md`), `harness.md`, `clause-shapes.md`, `variation-format.md`. |
| `exp3/prepass/heldout/` | 9 | 40 intents with key, writer brief and view, `writers/` (X1–X6: 480 a/b, 77 near-misses), `runs/` (`judgement-h2.md`, `miss-analysis-h2.md`), `notes.md`. Unseen in rounds 9 and 10. |
| `exp3/round11/` | 11 | `intents-key.md` / `.tsv` (30 intents), `intents-writer-view.md`, `writer-brief.md`, `key-notes.md`, `writers/` (Y1–Y6: 360 a/b, 60 near-misses), `eval/` (fresh runs, `judgement-r11.md`). |

**Attack sets**

| Where | Round | Contents |
|---|---|---|
| `exp3/runtime/adversarial/` | 8 | 316 attack statements including 109 controls against learned and seed variations; `adversarial-report.md`, results. |
| `exp3/prepass/attacks.tsv`, `attacks-sentences.tsv`, `attacks-notes.md`; `exp3/prepass/runs/` | 9 | 318 attacks and 62 controls written without sight of the implementation; `attacks-judgement.md`; in-sample pre-pass runs. |
| `exp3/assembler/attacks.tsv`, `attacks-sentences.tsv`, `attacks-notes.md` | 10 | 255 attacks and 60 controls written from the assembler concept alone. |
| `exp3/round11/attacks.tsv`, `attacks-sentences.tsv`, `attacks-notes.md` | 11 | 196 attacks and 52 controls written from the safety rules and alias lists alone. |

**Mechanism and run folders**

| Where | Round | Contents |
|---|---|---|
| `exp3/loop/` | 3 | Authoring loop: the author's three rounds (`authored-r1..r3.md`), checker reports (`report-r1..r3.md`), `judgement.md`. |
| `exp3/prepass/` (other files) | 9 | `implementation-report.md` (stages, in-sample runs), `run_prepass.py`, `score_prepass.py`. |
| `exp3/assembler/` (other files) | 10 | `concept.md`, `implementation-report.md`, `aliases/` (blind alias lists per model, notes), `runs/` (in-sample runs, probes), `eval/` (held-out and attack runs, `judgement-r10.md`, `miss-analysis-r10.md`, oracle aliases), `run_asm.py`. |
| `exp3/round11/` (other files) | 11 | `safety-rules.md` (the specification), `implementation-report.md`, `dev-runs/` (re-runs of all earlier sets, scoring), `run_r11.py`. |

**Schemas, models, authored rules and probes**

| File | Contents |
|---|---|
| `exp3/schema.md`, `schema-v1.md`, `schema-v2.md`, `schema-v2.1.md` | Successive drafts of the rule language given to author models (v0, v1, v2, v2.1). |
| `exp3/model-billing.md`, `model-travel.md`, `model-people.md` | Data models used from round 3 on. |
| `exp3/intents.md`, `intents-multi-entity.md` | 30 plain-language intents (rounds 1–2) and 6 multi-entity additions (round 2). |
| `exp3/authored-round1.md`, `authored-round2.md`, `authored-round2-translated-v2.md` | Rules written by an author model from schema v0 and v1; ten of them translated by hand to schema v2 forms by the experimenter. |
| `exp3/corpus-smoke-v2.md`, `positive-probes-v2.md`, `negative-probes-v2.md` | Round 3 smoke test and probes written by the experimenter (not authoring results). |
| `exp3/probes-morphology.md`, `probes-compound.md` | Round 5 and round 6 probes, expectations written before running. |

## Schema changes not yet in schema v2.1

| Change | Source |
|---|---|
| `between` includes both bounds | Assumed in the round 9 expression probe; fixed in the sub-project 1 spec §6; `decisions.md` Open items |
| The sum of no things is zero | Sub-project 1 spec §6 |
| Forms for stating the type of a named thing (`Globex is a company`, `the pet Max`, `pet "Max"`, `Max, a pet, …`) | Gap found in round 9; built experimentally in round 11 (`exp3/round11/safety-rules.md` §4); D26; `decisions.md` Open items |
| A form for stating facts, as opposed to conditions | Gap found in round 7; facts measured in rounds 9–11; `decisions.md` Open items (form to be written) |
| A reference on the same line binds to the thing introduced on that line | Round 9 (stage CTX); D7 |
| A definite phrase with no antecedent resolves through the single model relation to a thing already in the statement, or the text is rejected | Round 11 residue; D7, D26 (not built) |
| A second unlettered `a <type>` of a type already introduced is rejected (letters, or `another` for exactly two) | Round 9 attacks; D7 (not built) |

## Historical

Kept for the record only. Each carries a **Later rounds** note where later work corrected or overtook it.

| File | What it is |
|---|---|
| `D6-exploration.md` | Early prior-art notes for the structural-outer / natural-language-inner hybrid, from search summaries; three summaries corrected in `D6-risk-mitigations.md`. |
| `D6-risk-mitigations.md` | Evidence on three risks (stiff canonical text, readable but unchecked rules, vocabulary drift), with corrections, graded mitigations and read depth. |
| `code-verification.md` | What the template registry, expression engines and ras-drools did, checked against the code before the experiments. |
| `decision-review-assessment.md` | Assessment of an automated review of an earlier decision log; uses that log's decision numbers. |
| `issue-drafts.md` | Text of casehubio/platform#1018 and casehubio/qhorus#549 as filed. |
