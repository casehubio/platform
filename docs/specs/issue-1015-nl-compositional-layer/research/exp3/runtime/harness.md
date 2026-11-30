# Round 8 harness — run-time matching without a language model

Throwaway. Measures how much free-ish schema-like English the deterministic stack matches, with and without seeded variations, and decides mechanically whether a learned variation is safe to admit. Nothing in it calls a language model.

Code: platform clone, branch `issue-1015-nl-compositional-layer`, test package `template-registry-nlp-svo/src/test/java/io/casehub/template/registry/nlp/svo/experiment1015g/` (G facade, H stack and admission, V variations, Fp fingerprint, Shapes catalogue, Experiment1015gTest entry points). The earlier rounds (experiment1015d / e / f) are called by reflection and are unchanged.

Read with: variation-format.md, clause-shapes.md. Smoke inputs and outputs: runtime/smoke/.

## Commands

Always the slot-local wrapper, one line, absolute paths. Output files are written where `-Dexp.out` says; a `<out>.summary.txt` is written next to it and the summary is printed.

Run sentences (variations optional; several files comma-separated):

```
/Users/mdproctor/claude/casehub/slots/232/mvn --batch-mode -q -f /Users/mdproctor/claude/casehub/slots/232/platform/pom.xml -pl template-registry-nlp-svo -am test -Dtest=Experiment1015gTest#run -Dsurefire.failIfNoSpecifiedTests=false -Dexp.sentences=/abs/sentences.tsv -Dexp.variations=/abs/seed.txt,/abs/learned.txt -Dexp.out=/abs/run-out.tsv
```

Optional `-Dexp.strict=false`: also use seeded variations that fail check (b) (default: they are skipped with a warning; check (a) failures are always skipped).

Admit proposals:

```
/Users/mdproctor/claude/casehub/slots/232/mvn --batch-mode -q -f /Users/mdproctor/claude/casehub/slots/232/platform/pom.xml -pl template-registry-nlp-svo -am test -Dtest=Experiment1015gTest#admit -Dsurefire.failIfNoSpecifiedTests=false -Dexp.proposals=/abs/proposals.txt -Dexp.variations=/abs/seed.txt -Dexp.regression=/abs/regression.tsv -Dexp.out=/abs/admit-out.tsv -Dexp.admitted=/abs/admitted.txt
```

Regenerate the clause-shape tables of clause-shapes.md:

```
/Users/mdproctor/claude/casehub/slots/232/mvn --batch-mode -q -f /Users/mdproctor/claude/casehub/slots/232/platform/pom.xml -pl template-registry-nlp-svo -am test -Dtest=Experiment1015gTest#shapes -Dsurefire.failIfNoSpecifiedTests=false -Dexp.out=/abs/shapes.md
```

Speed: 80 sentences without variations take about 1.2 s after start-up (start-up incl. build ≈ 30–60 s); results are cached per process, so admission re-runs regression sentences cheaply. Expect compound fact items to dominate (round 6: mean 9 ms, max 134 ms).

## File formats

All TSV files: tab-separated, one row per line, UTF-8; blank lines and lines starting with `#` ignored; a first row whose first cell is `id` is a header.

**Sentences** (`#run`): `id  model  text  [kind]`. model = `billing` | `travel` | `people`. text = one item: a condition line, a short conjunction, or a fact item of one or more sentences. ` | ` inside text separates canonical flat lines of one conjunction (the intent key's notation); each part becomes its own outline line. kind = `cond` | `fact`, optional, recorded and counted only (see "Conditions and facts").

**Run output**: `id  outcome  layer  variations  canonical  fingerprint  readings  diagnostic  ms  kind  tree`

| Column | Content |
|---|---|
| outcome | ACCEPT \| REJECT |
| layer | first layer that produced the accepted reading: L0 \| L1 \| L2; `-` when rejected |
| variations | ids of the variations that produced the accepted reading (L2), or the variations involved in an ambiguity; `-` otherwise |
| canonical | canonical flat lines joined with ` | `; lines marked `[context]` were supplied by the harness; `[round 5: ...]` names the round 5 rewrite used |
| fingerprint | `fp:` + 12 hex digits (definition below); `-` when rejected |
| readings | number of distinct readings (0 = none; ≥ 2 = ambiguous) |
| diagnostic | why it was rejected (first diagnostic of the last layer tried), the readings of an ambiguity, the context used, or `also matched (same tree) by <ids>` when a variation agreed with L0 / L1 |
| ms | wall time for this sentence (cache hits are near 0) |
| tree | the normalised tree string the fingerprint hashes |

**Variations / proposals**: variation-format.md.

**Regression** (`#admit`): `id  model  text  expected`, expected = a fingerprint (`fp:...`, must stay accepted with that tree) or `REJECT` (must stay rejected). Easiest way to build one: run the sentences through `#run` without the proposals and copy outcome / fingerprint (runtime/smoke/regression.tsv was made that way).

**Admit output**: `id  verdict  check  detail`; verdict ADMIT | REFUSE, check = the first failing check (a–f) or `-`. `-Dexp.admitted` receives the admitted proposals in variation format (with their origin lines), ready to be passed to `#run` as a variation file.

## The stack

For each sentence:

1. **L0** — the round 4 checker as is (schema v2.1), on a rule `Rule: item / When all of the following hold: / - <line>... / then: / - probe`.
2. **L1** — only if L0 has no reading: the round 6 compound layer (policy GT: generate every reading, keep the item only if exactly one distinct tree remains) over the round 5 layer in its recommended configuration (three-class matching, attribute fallback, strict agreement, surface noise). This is the stack round 6 measured, called unchanged.
3. **L2** — always: every complete match of every active variation on the whole item and on each segment (variation-format.md), rendered as canonical lines and judged by L0 / L1.
4. **Decision** — ACCEPT iff exactly one distinct fingerprint over L0-or-L1 on the sentence and all L2 matches, and no evaluation was ambiguous. An L0 or L1 ambiguity is final (REJECT, layer `-`). A variation that yields a different tree from an earlier layer or from another variation makes the sentence REJECT; it never overrides.

**Context.** A condition line normally follows the line that introduced its things. A single item `the customer is suspended` therefore fails L0 with "unresolved reference". The harness adds `there is a <type>` (or `there is a <type> <letter>`) before the item for each type the checker reports unresolved and checks again (at most 4 rounds per layer); if the unresolved reference is hidden behind another error (e.g. `the customer isn't suspended`, which needs a round 5 rewrite first), a second attempt introduces every `the <type>` the item mentions and then removes each context line the item is accepted without. The fingerprint treats a context introduction like an in-line one, so `the customer is suspended` and `a customer is suspended` have the same fingerprint.

**Conditions and facts.** The schema has no fact form (round 7 finding); round 6 read fact items as conditions in a rule's When block and expanded them into introductions plus attribute lines. Both readings of an item produce the same typed tree: a fact item is the same conjunction, asserted instead of tested. So there is nothing to tell apart mechanically and no ambiguity can arise between the two: every item is checked as a condition item, and the optional `kind` column is only reported (per-kind counts in the summary).

**Models.** The harness loads exp3/model-billing.md, model-travel.md and model-people.md (the authoritative .md files; the people model is the one with Company, employer, `status` on Person and Company, `age` on Person and Pet, no coat colour — not the round 6 probe model). Each is copied to `platform/template-registry-nlp-svo/target/experiment1015g/model-<name>.md` with two mechanical changes and then loaded by the round 6 loader:
1. an action `- \`probe\`` (no slots) is added, so a rule wrapping one item needs no action that refers to anything; the action and the "fires when matched" line are excluded from the fingerprint;
2. the people model's prose naming line `Naming property: name — on Person, Pet and Company. ...` is rewritten to the form the round 6 loader reads, `Naming property: Person.name, Pet.name, Company.name` (without this, names are not read at all). Billing and travel declare no naming property, so names never work there.
`-Dexp.modelDir=<dir>` points the harness at another folder of model-*.md files.

## Tree fingerprint

Computed from the checker's tree text of the accepted rule (Fp.java):

1. Keep only the condition part: drop the `Rule:` line, the `fires when matched ...` line and the `then` section.
2. Parse the indented tree into groups (`all of`, `any of`, `none of`, `exactly one of`, `at least N of`, `in order`, ...) and clause lines.
3. Split each clause line `new $a, $b in ... | body` into introductions and body. Introductions of clauses directly under an `all of` are hoisted into that group's declaration set (where in a conjunction a thing is introduced does not matter); under other groups they stay with their clause.
4. Drop a clause `exists($x)` when `$x` is used by another clause (its declaration stays): `there is a customer / the customer is suspended` = `a customer is suspended`.
5. One form per meaning for state words: `is($x[status=overdue])` → `eq($x.status, 'overdue')`; `not` + `eq` → `ne`.
6. Rename variables: labels, counters and `_other` are removed (`$person_M`, `$customer2` → `$person`, `$customer`), children of every group except `in order` are sorted, variables are numbered by first appearance in the sorted tree (`$customer#1`, `$customer#2`), and the tree is sorted again with the numbered names.
7. Render as one string (`all of{new[$customer#1] eq($customer#1.status, 'suspended')}`) and hash: `fp:` + first 12 hex digits of SHA-256.

Independent of: labels and variable names, clause order inside unordered groups, where in a conjunction a thing is introduced, context lines. Not independent of: other surface-equivalent tree forms the checker produces that step 5 does not unify (none other seen in the smoke runs, but not searched for systematically); ties in step 6 between two things of one type with identical clauses (then numbering follows sort order, which is stable but could in principle separate two equal trees).

## Smoke results (round 8, by the harness author; not a measurement)

runtime/smoke/: 20 sentences, 5 seed variations (one deliberately bad), 7 proposals, 8 regression sentences.

- `#run`: L0 5, L1 4, L2 5, REJECT ambiguous 2, REJECT no reading 4 (run-out.tsv). The bad seed `V-bad` (`tops`) is skipped by check b.
- `#admit`: P-lower ADMIT; P-tops REFUSE b; P-well REFUSE d; P-asof REFUSE e; P-star and P-slot REFUSE a; P-lower2 REFUSE f (admit-out.tsv). Each check was seen to fire.

Intent key (exp3/runtime/intents-key.tsv, 80 canonical items, no variations; output smoke/intents-key-run.tsv): 77 accepted (L0 51, L1 26); every `cond` item accepted at L0; 3 `fact` items refused, all by L1 (round 6 code):
- P12 `Oscar's colour is black` — REJECT ambiguous: L1 reads `colour` also as Person's `hair colour` (it matches a property by one of its words), so Oscar can be a person (black hair) or a pet (black colour). The model intends only Pet.colour.
- P27 `Mark's height is over John's height` and P29 `Paul has grey hair, Tom has brown hair and Paul's age is over Tom's age` — no reading: a name in object position (`John's height` after the comparator) is not handled by round 6 ("not done: names in object position").
These were not tuned.

## Known limitations and things that distort a hit rate

1. **Context is supplied.** Lone `the <type>` items are accepted by adding an introduction; without it nearly every `the ...` item would be rejected. Report results with this in mind; the canonical column shows `[context]`.
2. **Shape coverage differs by model.** The condition shapes are the same for every model, but people has no date / time property and no events (no date shapes, no HAD / HAD_NO, no event clauses); travel has fixed clauses for only two events (`a bag is loaded`, `a flight is rescheduled`), every other travel event only as `a <event> occurs`; billing has five event clauses.
3. **Facts and names live in L1 only, and only where a naming property exists.** Names (`Mark`), pronouns and multi-sentence items are the round 6 layer, built and tuned on the people probes. Billing and travel declare no naming property, so `Acme is suspended` can never be accepted there.
4. **L1 is not lemma-free.** The round 5 three-class layer maps content verbs by OpenNLP lemma (round 5 measured 6 wrong accepts from it); it is used as is because L1 is round 5 + 6 unchanged. Variations (L2) use no lemmas. Accepts that went through it say `[round 5: three-class]` in the canonical column.
5. **L1 runs only when L0 has no reading** (the earlier rounds' design: rewrite only rejected lines). So "every layer enabled" means L0-or-L1 on the sentence plus all variation matches; an L1 rewrite of an L0-accepted sentence is never computed.
6. **L1 matches a property by one of its words** (`colour` → `hair colour`), which makes some people items ambiguous that the model does not make ambiguous (P12).
7. **Check (b) compares classes, not words.** A variation that swaps a critical word for another of the same class (`is under` as a wording of GT) passes (b) and is stopped by (c) — its origin becomes ambiguous — or (d). Conversely, comparator verbs that are not in the class lists (`tops`, `beats`) can never be admitted.
8. **Check (e) is mostly subsumed by the slot guard.** Inserted negation, swapped comparators and appended `unless` / `only if` cannot be absorbed by a slot, so mutants mostly fail to match at all; (e) in practice catches truncation-tolerant patterns (optional tails, long alternatives).
9. **`~verb` includes the past form**, so a variation can accept a past tense that round 5 rejects (smoke s18 `a login attempt failed`). Use `~` only on event shapes, as round 5 recommended.
10. **Rendering goes through L1.** A variation's canonical line is judged by L0 and, if needed, L1 (needed for names and pronouns in segments). L1 could in principle rewrite a rendered line; the reading is still counted and must agree with all others.
11. **Ambiguity of the checker is final.** An L0 / L1 ambiguity is not rescued by any variation; a REJECT ambiguous with layer `-` may have no variation involved.
12. **Caps.** 40 alignments per variation and text, 200,000 match steps, 64 segment combinations per item, 4 context rounds. A sentence that hits a cap may lose readings silently (not reported).
13. **Fingerprint** — see its limits above. Equal fingerprints are reliable evidence of equal trees; unequal fingerprints could in rare cases be equal meanings in two tree forms.
14. **Regression baseline rule.** A regression sentence whose current result already differs from its expectation is not blamed on a proposal unless the proposal changes it again.
