# Natural-language rules — research record (issue #1015)

Research and experiments behind the natural-language compositional layer: schema-like English for expressions and Drools rules (forward chaining, backward chaining, event sequences), written by language models, read by people, and executed by deterministic structural mapping with no model at run time.

This folder is the record of how the design was reached. The specs that follow from it live one level up.

## Summary of the approach

- **Outline outside, clauses inside, phrases from the model.** An outline with a closed keyword set and indentation carries composition, nesting, scope and sequencing. Each outline line is one flat clause matched by the template registry. Noun phrases inside a clause are resolved against a lexicon derived from the data model.
- **No grammar engine.** Recursion lives in the outline, so the existing structural matcher is reused for clause shapes; a small phrase resolver is the only new matching code.
- **Strict contract.** Structure must match; minor variations of the same clause are accepted; anything else is rejected with a diagnostic and rewritten by the author model.
- **Typed tree is the stored form.** Nodes reference model members by identity; text is rendered from the tree; each back end has one compile rule per node type.
- **Vocabulary grows by learned variations**, admitted through a pluggable strategy (automatic behind mechanical checks by default; human approval for governed deployments). A model's extracted values are never used as meaning.
- **Review support.** Rules are shown with mechanically generated boundary examples (fires / does not fire), because readable text alone does not expose operator errors.
- **Method.** Iterative and experiment-led: each risky assumption is tested with a small throwaway experiment before the spec that depends on it is written.

## Documents

| File | What it is |
|---|---|
| decisions.md | Decision log D1–D19: the agreed and tested positions, each with alternatives (rejected proposals are recorded with the reason), rationale, trade-offs, sources, evidence (experiment, code reading, or argument only) and status. Ends with a short note on superseded approaches, standing constraints and open items. |
| D6-exploration.md | Prior art for the structural-outer / natural-language-inner hybrid (IBM ODM, Overnight, constrained language models as parsers, NASA FRET, Catala, Gherkin studies, CNL survey). Contains two summaries later corrected in D6-risk-mitigations.md. |
| D6-risk-mitigations.md | Evidence on three risks — stiff canonical text, readable-but-unchecked rules, vocabulary proliferation — with corrections to the earlier summaries, graded mitigations and source read-depth. |
| code-verification.md | What the existing template registry, expression engines and ras-drools actually do, checked against the code; gaps and risks for this design. |
| experiments-round1.md | Results of the first four experiments and their consequences for the design. |
| exp3/schema.md | Draft v0 of the rule language as given to an author model. |
| exp3/intents.md | Thirty plain-language intents used as the authoring test. |
| exp3/authored-round1.md | The rules an author model wrote from the schema alone, first attempt. |

## Experiment code

Throwaway spikes, kept on the feature branch as evidence; not production code.

| Experiment | Location |
|---|---|
| 1 — clause matching on the existing matcher | template-registry-nlp-svo/src/test/java/io/casehub/template/registry/nlp/svo/experiment1015/ |
| 2 — outline to DRL through DroolsGanglion | casehub ras repository: ras-drools/src/test/java/io/casehub/ras/drools/experiment1015/ |
| 4 — boundary examples without a solver | experiments/issue-1015/boundary-examples/ (standalone Maven project, not in the reactor) |

## Status

- Round 1 complete: clause matching holds with changes; outline-to-Drools works end to end; solver-free boundary examples work within stated limits; the draft schema is too thin in specific, listed places.
- Not yet run: the authoring loop with rejection and retry against a real parser; variation-learning safety.
- Evidence limits: each experiment ran once on a small hand-made model, with corpus and expectations written alongside the code. Much of the literature evidence is from abstracts or summaries; read depth is recorded per source.

## Open questions

- Per-pair or per-subject firing for "a customer has an overdue invoice".
- Whether tense variations are accepted as the same clause.
- Aggregates, arithmetic, future dates and timeouts in the surface language.
- How actions leave the Drools integration.
- Sliding time windows above roughly 24.8 days fail to compile in the Drools executable model; date comparison against event time is used meanwhile.
- DRL compile rules for sequencing, pending final Drools syntax.
- experiments-round8.md — run-time mechanical hit rate on blind-written statements (36% built-in, 39% with 433 seed variations, 44% after a learning round; about 45% by meaning), why statements miss, and safety of automatically admitted variations (not safe with the present checks). Data in exp3/runtime/.
- experiments-round9.md — the deterministic structural pre-pass measured on held-out statements and an attack set: unseen conditions from writers given the schema 49% to 92%; writers without the schema 20% to 36%; 2 wrong accepts in 274 held-out accepts, 7 new under attack; construction rules that follow. Data in exp3/prepass/.
- experiments-round9-expression.md — compiling a single-clause tree to a subscription filter: 50 of 55 clauses compile, 129 of 129 cases correct in MVEL; engine findings.
- research-report.md — START HERE. The full research report: design, prior art, every experiment with its numbers, safety findings, claims and their standing, open problems, references. research-report-factcheck.md is the log of an independent check of it against the source files; evidence-inventory.md is the index of sources and measurements it was built from.
- experiments-round10.md — type-driven assembly for writers without the schema: beats the rule stages on unseen statements, does not converge, produces wrong readings under attack. Data in exp3/assembler/.
- experiments-round11.md — independent conservation check and construction rules on fresh statements and a fresh attack set: wrong accepts 5.4% to 1.8% on ordinary statements, about a quarter of accepts still wrong under attack; what remains. Data in exp3/round11/.
