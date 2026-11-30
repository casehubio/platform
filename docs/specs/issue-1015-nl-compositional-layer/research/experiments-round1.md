# Experiments, round 1 — results

> **Later rounds.** Decision numbers here are from an earlier log: D9 is the current D4 (clause matching), D10 the current D6 (model descriptor).
> Lemma matching was ruled out (round 5 §C, D20). Per-pair against per-subject firing was settled in round 2 §C.2 (D8).
> The proposed "baseline plus neighbours" presentation was tested in round 2 §D: one at-limit neighbour per condition lost killable mutants on 11 of 12 rules; replaced by a typical case plus a boundary row per condition (D14).
> "Not yet run": the authoring loop ran on a prototype in round 3 (not yet on the real parser, D1); variation safety ran in round 8.

Throwaway code; each ran once, on a small hand-made model, with corpus and expectations written by the same agent that wrote the code. Evidence for these cases, not guarantees.

## Experiment 1 — clause matching with the existing matcher (D9)

Code: platform/template-registry-nlp-svo/src/test/java/io/casehub/template/registry/nlp/svo/experiment1015/
Corpus: 100 clauses (16 canonical, 30 variations, 28 must-reject, 26 adversarial), 36 patterns, real `StructuralMatcher` called directly (registry not used).

| Mode | Correct | Wrongly rejected | Wrongly accepted | Silent mis-bind |
|---|---|---|---|---|
| Raw matcher, score >= 0.5 | 90 | 6 | 4 | 0 |
| Strict: all required elements matched and all tokens consumed | 96 | 4 | 0 | 0 |
| Strict + enumerate all slot split points | 100 | 0 | 0 | 0 |

Verdict: D9 holds with changes.

Findings:
- `StructuralMatcher.match` ignores trailing tokens (lines 190-197) and treats running out of tokens as a break, not a failure (150-153). Score is not a completeness signal. The four raw wrong accepts all dropped text silently (e.g. a second clause after "and").
- Greedy capture to the first anchor (309-313) caused the four strict wrong rejects — slots containing an anchor word ("tax and fees", "bill to"). They fail closed. Enumerating all split points and letting resolution prune fixed all four with no new ambiguity (about 25 lines).
- An optional literal directly after a variable kills the pattern (299-305).
- In 83 of 100 clauses more than one shape matched structurally; resolution and type-checking chose the winner. Uniqueness after type-checking is essential, not a safety net.
- The phrase resolver (211 lines + 60 of binders) is three resolvers: navigation paths and literals; subject-relative quantified noun phrases ("an overdue invoice" -> Customer.invoices[status=OVERDUE]); related-fact resolution for windows (reverse navigation, single date property).
- Needed rules: type word wins over bare property word; state word on an entity needs exactly one enum property containing it; bare properties allowed only if a single owner; all-parses plus uniqueness inside the resolver too ("of" inside property names).
- Tokeniser splits "$10,000" into "$ 10,000"; possessive stays one token.
- Lemma matching erases tense ("was overdue" = "is overdue") — to be decided deliberately.
- Number vs money was rejected strictly ("total is over 10000").
- Lexicon derivation by camelCase split, lower-cased enums and "+s" plurals needed no word overrides; one type-level override (BigDecimal read as money). Untested: irregular plurals, acronyms. Primitive types carry no unit (money, durations).

## Experiment 2 — outline to Drools end to end

Code: ras/ras-drools/src/test/java/io/casehub/ras/drools/experiment1015/
21 tests pass through the real `DroolsGanglion` with no main-source change (outline -> tree -> DRL string -> programmaticRules -> detect -> DetectionResult). Boundary cases correct (10000 and 10000.00 do not fire; 10000.01 fires).

Verdict: works end to end.

Findings:
- A comparison on an already-bound fact prints as an identity re-match: `Invoice( this == $invoice, total > 10000B )`. Works inside `or` and `not`.
- Drools splits `or` into sub-rules: the consequence runs once per true branch. Actions need an idempotent key or dedup.
- Bindings introduced inside an any-of / none-of branch are scoped to that branch; use in actions rejected by the parser.
- "No X in N days" printed as a `not` with a date comparison against the inserted CloudEvent's time. A rule with a window never fires on an event without a time.
- The CEP sliding-window form fails to compile for 90 days in the executable model: "literal 7776000000 of type int is out of range". 20 days works. Apparent cap near 24.8 days (int milliseconds). Possible Drools defect worth reporting.
- Actions can only leave as `DetectionResult` evidence through channels["results"]; only the ACCUMULATE strategy keeps more than one, merged by key. A real feature needs an actions channel or a documented evidence convention.
- History gap: "no payment in 90 days" needs facts one event does not carry — snapshot extractor per event, or a long-lived session (which currently never retracts extractor facts).
- The executable-model fluent API is on the classpath and a hand-written rule worked, but it takes Java lambdas; DRL text remains the recommended target.
- Reference rules needed: all-of shares parent scope; each any-of / none-of item has its own scope; one clause can introduce two bindings; a second indefinite of the same type gets a fresh binding and a later definite reference with two candidates is rejected (no nearest-wins); existence clauses introduce nothing.
- Open: "a customer has an overdue invoice" binds, so the rule fires once per (customer, invoice) pair, not once per customer.

## Experiment 3 (authoring half) — a model writes 30 rules from the schema alone

Inputs and output: explorations/exp3/ (schema.md v0, intents.md, authored-round1.md). Author: a smaller model than the designer, first attempt, no revision.

Self-assessment: 16 expressed, 8 partial, 6 stretched. Not yet run through a parser.

Schema gaps, most frequent first:
- No way to introduce an entity without a possession verb (7 intents): wanted "a customer whose credit score is under 500" / first-mention comparison.
- Aggregates and arithmetic: sum, filtered count, "twice".
- Absence over a window after an event (timeout), and transitions ("becomes paid", "drops below").
- Future dates ("within the next 7 days").
- Prohibitions; actions on other subject types.
Ambiguities: whether a definition body may be any-of; whether a defined term can be a first clause; where "for the same account" goes; exact counts; duration units; whether a branch can introduce an entity; no plain "not" for a single clause.

## Experiment 4 — boundary examples without a solver

Code: platform/experiments/issue-1015/boundary-examples/ (standalone, not in the reactor)
Ten rules plus two extras: 171 mutants, 167 killed, 4 equivalent (all on a deliberately redundant condition), 0 unreachable. Milliseconds per rule. Stress: 10 independent comparisons = 59,049 candidates, 197 ms; growth is 3^n.

Verdict: solver-free boundary enumeration is sufficient within limits (comparison to constant, enum, between, exists / not-exists with a window, single property-to-property comparison).

Findings:
- A surviving "drop this condition" mutant is a redundancy warning worth showing.
- Example count is about leaves + 1 for conjunctions; a 5-leaf rule needed 7.
- Readability problem: greedy set cover picks corner cases where every value sits on a boundary. Better: one baseline firing example plus one-value-changed neighbours shown as diffs.
- Enum-replacement mutants are noise. Operator-boundary, threshold-shift, window-shift and drop-condition carry the value.
- Each property needs a declared unit / granularity (whole dollars vs cents).
- Aggregates, arithmetic and property-to-property chains would need bounded search or a solver.
- Not tested with human readers.

## Consequences for the design

1. D9 stands, amended: clause acceptance = all required elements matched + full consumption (score unused); all-matches API; enumerate slot splits; uniqueness after type-checking at both clause and phrase level.
2. The phrase resolver is larger than assumed (three roles) and needs written precedence rules.
3. The model descriptor (D10) must carry units / granularity and a money type; Java primitives are not enough.
4. Schema v1 needs an entity-introduction clause with a condition, a single-clause negation, and decisions on aggregates, future dates and timeouts.
5. Rule semantics to decide: per-pair vs per-subject firing; once-per-branch firing under `or`.
6. Actions need a proper exit from the ganglion.
7. Time windows: date comparison against event time for now; CEP window limit to be raised with Drools.
8. Boundary examples: baseline + neighbours presentation; drop-survivor redundancy lint.

## Not yet run

- Experiment 3, second half: authored rules through a real parser, with retry on diagnostics.
- Experiment 5: variation learning safety.
Both need the experiment 1 and 2 code joined into one prototype against a revised schema.
