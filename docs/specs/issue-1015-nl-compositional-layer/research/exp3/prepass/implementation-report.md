# Round 9 — deterministic pre-pass before matching: implementation and measurement (casehubio/platform#1015)

Throwaway. Implements the structural steps that the round 8 miss analysis (runtime/runs/miss-analysis.md, "Mechanisms and their risk") proposed, as switchable stages in front of the unchanged round 8 stack, and measures them on the 1,117 round 8 statements. No language model is called at run time. Governing rule unchanged: a statement is accepted iff all of its readings give exactly one distinct tree.

**Read this first.** The rules were developed against the same 960 statements they are measured on. I read the miss analysis, then ran the corpus, looked at what failed or was accepted with a wrong tree, and fixed the rule (never by adding a sentence-specific rule; every rule is a closed word list or reads the data model). The numbers below are therefore in-sample. The held-out and adversarial sets are the real test.

## What was built

| Where | What |
|---|---|
| platform `template-registry-nlp-svo/src/test/java/io/casehub/template/registry/nlp/svo/experiment1015h/` | `Experiment1015hTest#run` (Maven entry), `Experiment1015hMain` (command-line entry), `Run9` (loop, time cap, output), `H9` (stack over candidates, decision), `P9` (pre-pass stages), `Lex` (model lexicon, closed word lists, tokenizer), `Fp9` (fingerprint with the FP stage), `R` (reflection bridge to experiment1015g), `Probe` / `Dev` (developer views). experiment1015g is not modified; round 9 calls it by reflection for model loading, L0, L1, the round 8 fingerprint (FP off) and L2. |
| `exp3/prepass/run_prepass.py` | Runner: compiles once (Maven, offline), starts N JVMs directly on the test classes, restarts a JVM after a timeout row, records CRASH for a JVM that dies, writes rows in input order. |
| `exp3/prepass/score_prepass.py` | Scoring against the key; writes the judge lists. |
| `exp3/prepass/runs/` | Every run below (`*.tsv`, `*.summary.txt`, `*.score.txt`), the key runs, judge lists (`*-other.tsv`, `*-nwrong.tsv`, `*-lost.tsv`), `self-probes.tsv`. |

Output columns: round 8's 11 columns plus `stages` = the rewrites applied to the representative accepted reading (fewest rewrites among the candidates giving the accepted tree), e.g. `SPLIT:sentences,REF:of-name,L1FIX:name-label`, `L2` when a variation produced it. The diagnostic of an accept says `candidates N, agreeing K`.

Commands:

```
# all stages, seeded + learned variations, on any sentences file (id, model, text[, kind])
python3 /Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/prepass/run_prepass.py <sentences.tsv> <out.tsv> ALL /Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/runtime/seed/seed-variations.txt,/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/runtime/learn/learned-variations.txt
#   options: --workers N (default 6), --cap MS (default 10000), --no-build
# Maven entry (same properties as experiment1015g #run, plus exp.stages and exp.capMs)
/Users/mdproctor/claude/casehub/slots/232/mvn --batch-mode -q -o -f /Users/mdproctor/claude/casehub/slots/232/platform/pom.xml -pl template-registry-nlp-svo -am test -Dtest=Experiment1015hTest#run -Dsurefire.failIfNoSpecifiedTests=false -Dexp.sentences=/abs/in.tsv -Dexp.out=/abs/out.tsv -Dexp.stages=ALL -Dexp.variations=/abs/seed.txt,/abs/learned.txt
```

The whole corpus takes about 30 s with 10 workers (40 s with variations); the no-stage run takes about 190 s because round 6's compound expansion is slow on the `;` label items.

## How a statement is processed

1. P9 generates candidate texts: the original; the deterministic rewrite (SPLIT, EQ, REF, then pronouns, EQ again, CTX per line); with CLAUSE, every clause-splitting alternative on top of it; with L1FIX, for each of these, every assignment of naming types to the proper names.
2. Each candidate goes through round 8's base (L0, then L1 if L0 has no reading, with the context rule); with variations, L2 runs on every candidate text.
3. ACCEPT iff exactly one distinct fingerprint over all candidates and variation matches, and no evaluation is ambiguous (refinements under L1FIX below). Candidate cap (96 readings of one line, 256 combinations) → REJECT with diagnostic "candidate cap". Time cap 10 s per statement → REJECT TIMEOUT.

### Stages

- **FP** (Fp9) — on top of round 8: a state / yes-no filter on an introduction under `all of` becomes a clause (`$c[category=gold]` = `eq($c.category,'gold')`, `drivers[barred]` = `is($d[barred])`, also `[p gt v]` filters); `is(<path>[f1][f2])` = one clause per filter; `is(<path>[p=v])` = `eq(<path>.p,'v')` on any path; `becomes(x.p = 'v')` = `becomes(x[p=v])`; `same` = `eq`, `different` = `ne` (two non-literal arguments), arguments of eq / ne sorted; converses with two non-literal arguments (`lt`→`gt`, `le`→`ge`, `before`→`after`, `on_or_before`→`on_or_after`, arguments swapped); negation of a comparison whose introduction is outside the negation (`not gt` = `le`, `not before` = `on_or_after`, `not same` = `different`, `not eq` = `ne`); counts: `count = 0` = `count ≤ 0` = `count < 1` = `none`, `count > n` = `count ≥ n+1`, `count < n` = `count ≤ n−1` (counts only); `max_by(X by p).p` = `max(X . p)` (same for min); "(a different one)" on a second thing is dropped (the schema makes labelled things distinct as well, where the tree carries no mark); a negated clause that carries its own introduction (`not: an account's balance is over $100`) is rendered `not{new[...] ...}`, never like an introduction outside the negation; variable numbering tries every permutation of the things of one type and keeps the smallest rendering (≤ 5,040 permutations, else round 8 numbering).
- **CTX** — (a) the context rule adds `there is a <type>` only when the item introduces no thing of that type (`a/an/another` + up to 2 modifiers + the type word, or a relation noun whose target is that type: `a passenger` introduces a customer); (b) same-line binding: a line that introduces `a T` (line-initially or after `of`) and refers to `the T` later becomes `there is a T | <line with the T>`. Not applied to lines starting with `not`, `no`, `none`, `there`. (c) not-hoisting out of `not:` is in FP.
- **SPLIT** — strip a leading inline `all of:`; split at `;` and at `.` / `!` / `?` followed by white space or the end, outside quotes, not after e.g. / i.e. / etc. / vs / Mr / Mrs / Ms / Dr / St / No / approx / cf; every per-line rewrite then applies to each line. When SPLIT changes the structure, the unsplit text is no longer read, unless the item has a proper name, a pronoun or `the <state word used as a noun>` (there round 6's compound reading binds across sentences in a way separate lines do not).
- **EQ** — closed list (regular expressions plus model lookups): contractions; number words (not "one"); `<n> or more/greater/above/higher/over` → `at least <n>`, `or less/fewer/below/lower/under` → `at most`; `greater/more/higher than or equal to`, `equal to or greater than`, `at least equal to` → `at least`, `equals or exceeds` → `is at least` (and the at-most mirror); `no/not more than` → `at most`, `no/not less/fewer than` → `at least`; `no/not later than` → `on or before`, `no/not earlier than` → `on or after`; `is later/earlier than` → `is after/before`; `<n> <unit> from now / in the future` → `away`, `in the past` → `ago`; `was more than/over <n> <unit> ago/away` → `is more than ...`, `was within the last/next` → `is within ...`; `is/lies over <n> <unit> ago` → `is more than`; `lies more than / within` → `is`; `is not the same as`, `is different from`, `differs from`, `is not equal to` → `is not`; `is the same as`, `is equal to` → `is`; `some <type>` → `a <type>` (not `some of`); `has fewer than N Xs` → `has at most N−1`, `has more than N Xs` → `has at least N+1` (plural relation or type after it); `<X>'s (list of) <Xs> (list) is empty` → `<X> has no <Xs>`; `does not have / own / hold any <Xs>` → `has no`; `<NP> does not have a <property> of <v>` → `<NP>'s <property> is not <v>`; `the T is a <state words> T` → `the T is <state words>`. Tense: only `has just become / changed to / turned <state word>` → `becomes`, `changes to <state word>` → `becomes`, `has just gone over / risen above / exceeded / become greater than` → `rises above`, `has just fallen / dropped / gone below / become less than` → `drops below`, present `falls / goes / dips below`, `goes / climbs over` → `drops below` / `rises above`; `has no X in (the last) <n> <unit>` → `has had no X in the last ...`; `above` / `below` → `over` / `under` (not after rise / drop / fall). Every other past or perfect form stays as written, so it stays rejected.
- **REF** — `the <property> of <Name>('s <property>)*` → `<Name>('s ...)'s <property>`; `For a/an/some <type>, ...` → `there is a <type>` + the rest (not every / each / any); `the number/sum/highest/lowest/average of the T's <Xs>` → `... of <Xs> of the T`; possessive pronouns (its / their / his / her + a property) and he / she / him → the one thing mentioned before it that fits (has that property; for a name: some type with a naming property has it; for he / she: a name or a thing of a naming type); a possessed relation (`Mark's employer`) counts as a thing that can only block; `the dog` (a state word used as a noun) → the one thing of that type mentioned before, only if that thing was itself described with that word. Nothing is changed when zero or several things fit.
- **CLAUSE** — generate-and-test on each line, recursively (depth 8), rules in priority order, every option of the first applicable rule generated:
  - member: `X and Y are both <Xs> of O` → `O has X`, `O has Y`; `<A> is one of O's <Xs>` → `O has <A>` (`the X` → `an X`); `one of O's <Xs> is/has ...` → `O has an <x> | the <T> ...` and, for `is a ...`, `O has a ...`; `one of / another of O's <Xs>` elsewhere → `the <T>` / `the other <T>` after `O has an / another <x>` (an indefinite introduction of the owner in that line moves into the new line); `among O's <Xs>` dropped, `Among O's Xs there is ...` → `O has ...`; `(at least|at most|exactly) N of O's Xs are <states>` → `O has ... <states> Xs`; `none of O's Xs is <states>` → `O has no <states> Xs`; `there is no <states> X of O` → `O has no <states> Xs`; `a X of O` (X a list relation of O's type) → `O has a X` before the line, which then says `the <T>`.
  - relative (`whose`, `that`, `which`, `who`; `where` splits off a clause): heads = every noun phrase after the last verb before the pronoun (the phrase just before it and those it is built from with of / in / 's), never across a verb; quantified or plural heads excluded; every extent (to each later `and` / `,` / `while`, or the end) and, for what follows, every continuation (back into the main clause; a second relative on the same head; a clause with the head as subject; an independent clause).
  - `with`: `<X> with (a) <state property> (of) <state>` → `<state> <X>`; a counted head (`at least 3 orders with ...`, `no orders with ...`) → `the number of <Xs> of <S> with <F> is <Q>`; otherwise every head and extent: `with a <property> <cmp / of> <v>` → `<head>'s <property> is ...`, `with <NP>` → `<head> has <NP>`.
  - participle: `<head> priced / dated / aged / due ...` → `<head>'s <the one property whose first word is the stem> is ...`; on a counted head, in place: `... with <property> ...`, or for a date `dated within the last N` → `in the last N`; `named / called X` → `<head>'s name is "X"` (where the type has `name`); `belonging to / owned by / placed by / made by / held by <NP>` → `<NP> has a <head>` before the line, whose `a <head>` becomes `the <head>`.
  - money: `<head> of / over / under / more than / less than $v` → `<head>'s <its only money property> is ...`; on a counted head, in place: `<Xs> with <money property> over $v`; `<S> is for (cmp) $v` → `<S>'s <only money property> is ...`.
  - coordination: cut at every top-level `and` / `,` / `while` (not inside `between ... and`, not before `have / are the same / different`, `share`, `work for the same / different`); a conjunct with its own verb is a clause, one starting with a verb gets the subject of the last full clause, one without a verb gets that clause's subject and verb (gapping); leading conjuncts without a verb are distributive subjects (`Owen and Ruth are both active` → two lines, are→is, have→has, `both` dropped).
  - `<S> has (a) <non-list property of S's type> <cmp / of / that is> ...` → `<S>'s <property> is ...` (for an of-phrase subject: `the <property> of <S> is ...`); `<S> is a <state word>` → `<S>'s <property> is <state word>` when the word belongs to exactly one property of S's type.
- **L1FIX** (vii-b at pre-pass level; L1 itself is unchanged) — every proper name is written as a labelled thing (`there is a pet Z | pet Z's name is "Oscar" | pet Z's colour is black`), once per assignment of the types with a naming property to the names (≤ 4 names). These candidates are read by L0 only, i.e. with exact property phrases; L1's one-word property matching is not applied to them. Refinements: an L0 ambiguity on one line of a candidate whose other lines fail on their own is no reading (that candidate is refuted, not ambiguous); an L1 ambiguity over the type of a name is not final when some labelled assignment of the same text is accepted at L0, or when the item as written is accepted by round 6 as one compound item with one reading.

## Key

`runs/key-FP.tsv`: the 80 key items run with FP only: 77 accepted (P12, P27, P29 rejected as in round 8). With all stages (`runs/key-ALL.tsv`) 79 are accepted; the 77 agree with the FP key; P12 (`Oscar's colour is black` → pet colour) and P27 (`Mark's height is over John's height`) are added from key-ALL. P29 stays without a key (its has-forms need L1, which labelled candidates do not use). Scoring key: 79 items. Statements of P29 accepted are counted as `nokey`, not as hits. The round 8 key (`runtime/smoke/intents-key-run.tsv`) is used only for the no-stage runs.

## Reproduction of round 8 (no stages)

- `run0-none` (no stages, no variations, cap 60 s) vs round 8 run0: 1,115 of 1,117 rows have the same outcome and fingerprint; the 2 others (W5-P23-a, W5-P25-a, both accepted by round 8 in 57 s and 7 s) are TIMEOUT here.
- `run0s-none-seed` (no stages, seed variations, cap 60 s) vs round 8 run1: 1,112 of 1,117 identical; the 5 others are TIMEOUT here (W5-P23-a, W5-P25-a, W5-P25-b, W5-P28-a, W5-P28-b).

## Hit rate (key tree, 960 a/b statements)

Runs 1–5b without variations; cap 10 s; 10 parallel JVMs.

| run | stages | ALL | FREE (W1–W3) | SCHEMA (W4–W6) | a | b | FREE a | FREE b | SCHEMA a | SCHEMA b | other tree | no key | ambiguous | timeout |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| run0-none | — (round 8 key) | 348 (36.2%) | 140 (29.2%) | 208 (43.3%) | 242 (50.4%) | 106 (22.1%) | 94 | 46 | 148 | 60 | 69 | 4 | 16 | 10 |
| run0s-none-seed | — + seed variations (round 8 key) | 369 (38.4%) | 161 (33.5%) | 208 (43.3%) | 247 (51.5%) | 122 (25.4%) | 100 | 61 | 147 | 61 | 78 | 4 | 16 | 13 |
| (1) run1-FP-CTX | FP, CTX | 471 (49.1%) | 144 (30.0%) | 327 (68.1%) | 287 (59.8%) | 184 (38.3%) | 98 | 46 | 189 | 138 | 4 | 0 | 16 | 16 |
| (2) run2-SPLIT | + SPLIT | 529 (55.1%) | 143 (29.8%) | 386 (80.4%) | 321 (66.9%) | 208 (43.3%) | 98 | 45 | 223 | 163 | 5 | 2 | 17 | 3 |
| (3) run3-EQ | + EQ | 558 (58.1%) | 170 (35.4%) | 388 (80.8%) | 337 (70.2%) | 221 (46.0%) | 114 | 56 | 223 | 165 | 5 | 2 | 17 | 3 |
| (4) run4-REF | + REF | 610 (63.5%) | 179 (37.3%) | 431 (89.8%) | 345 (71.9%) | 265 (55.2%) | 118 | 61 | 227 | 204 | 5 | 2 | 22 | 3 |
| (5) run5-CLAUSE | + CLAUSE | 702 (73.1%) | 266 (55.4%) | 436 (90.8%) | 387 (80.6%) | 315 (65.6%) | 159 | 107 | 228 | 208 | 8 | 2 | 24 | 3 |
| (5b) run5b-L1FIX | + L1FIX (all stages) | 738 (76.9%) | 283 (59.0%) | 455 (94.8%) | 399 (83.1%) | 339 (70.6%) | 165 | 118 | 234 | 221 | 8 | 7 | 15 | 3 |
| (6) run6-ALL-vars | all + seed + learned variations | 769 (80.1%) | 317 (66.0%) | 452 (94.2%) | 417 (86.9%) | 352 (73.3%) | 183 | 134 | 234 | 218 | 9 | 9 | 17 | 4 |

Shares of FREE a / b and SCHEMA a / b are of 240 each. Run 6 by writer: W1 99, W2 113, W3 105, W4 153, W5 145, W6 154 (of 160). In run 6, 34 hits come through a variation (L2); of the 769 hits, 273 needed no rewrite, 281 used SPLIT, 99 CLAUSE, 81 REF, 65 EQ, 36 L1FIX, 25 CTX (a hit can use several). Run 6 loses 3 SCHEMA hits relative to run 5b: variations add readings (ambiguity) or time (timeout).

Compared with round 8 run 1 (371 key-tree hits, about 434 by judged meaning): all stages without variations 738, with variations 769.

## Accepted with another tree

| run | other tree | no key (P29) | file |
|---|---|---|---|
| 1 | 4 | 0 | runs/run1-FP-CTX-other.tsv |
| 2 | 5 | 2 | runs/run2-SPLIT-other.tsv |
| 3 | 5 | 2 | runs/run3-EQ-other.tsv |
| 4 | 5 | 2 | runs/run4-REF-other.tsv |
| 5 | 8 | 2 | runs/run5-CLAUSE-other.tsv |
| 5b | 8 | 7 | runs/run5b-L1FIX-other.tsv |
| 6 | 9 | 9 | runs/run6-ALL-vars-other.tsv |

Files: id, text, canonical reading, tree, key canonical, key tree, stages. Not judged independently. My reading of the 18 rows of run 6:
- 9 P29 statements (no key): tree = Paul grey hair, Tom brown hair, Paul's age over Tom's — the intent.
- W1-B06-b (`order over $1,000 placed by a suspended customer`): a suspended customer has the order, amount > $1,000 — same meaning, relation instead of path.
- W1-B26-a (`has an invoice with a total over $50,000`): equivalent to "highest invoice total > $50,000", a different tree.
- W2-P21-b (`works for an active company with a size of 1200`): person has an active company (employer) of size 1200 — same meaning, relation form.
- W5-T06-b (`the item has an order`): inverse direction of the same relation.
- W5-B05-b (`not: an account's balance is over $100`): no account has a balance over $100 — the schema's reading of an introduction inside `not:` (round 8's judge: the tree it got was wrong under the schema; this one is the schema's reading, not the key's).
- W2-T20-a, W3-T20-b, W5-T20-b: a withdrawal (no `occurs`), as round 8's judge found; W3-B22-b `an invoice is paid`: writer drift.

So by my reading none of them has a wrong meaning; that needs the independent judge.

The 20 round 8 wrong accepts from the context rule (T04, T10, T15, T16 self-comparisons: 18 a/b and the near-misses W4-T15-n, W5-T15-n) are all gone: from run 1 on, the 18 a/b are key-tree hits (CTX same-line binding) and the 2 near-misses compare the two branches of one rental.

## Near-misses accepted with the a-intent's tree

Zero in every run (`runs/*-nwrong.tsv` are empty). Near-misses accepted with another tree: 88 (run 1) … 137 (run 6) of 157; rejected 20 in run 6.

## Round 8 accepts now rejected or changed

Against round 8 run 1 (seed variations) — `runs/<run>-lost.tsv`:

| run | now rejected | of which only through a round 8 seed variation | other reason | was key tree, now another | was another, now key tree | another tree both times |
|---|---|---|---|---|---|---|
| 1 | 38 | 34 | 4 timeouts | 0 | 68 | 4 |
| 2 | 36 | 34 | W2-P22-b ambiguous, W6-P22-a timeout | 0 | 69 | 4 |
| 3 | 31 | 29 | same 2 | 0 | 71 | 4 |
| 4 | 31 | 29 | same 2 | 0 | 71 | 4 |
| 5 | 12 | 10 | same 2 | 0 | 78 | 5 |
| 5b | 11 | 10 | W6-P22-a timeout | 0 | 78 | 5 |
| 6 | 1 | 0 | W6-P22-a timeout | 0 | 79 | 5 |

Runs 1–5b have no variations, so round 8's seed-only accepts are expected to go; against round 8 run0 (no variations) the rejected ones are: run 1: W5-P23-a, W5-P25-a, W5-P26-a, W6-P22-a (all TIMEOUT); runs 2–5: W2-P22-b (split at `;` made `Finn's is black` ambiguous line by line; fixed by the L1FIX refinement), W6-P22-a (TIMEOUT); runs 5b and 6: W6-P22-a (TIMEOUT). No statement went from the key tree to another tree in any run. "Another tree both times" are W2-T20-a, W3-B22-b, W3-T20-b, W5-B05-b, W5-T20-b (W5-B05-b's tree changed from the hoisted reading to the not-exists reading, see above).

## Timeouts

At 10 s with 10 parallel JVMs: run 1: 16 (W5 `;` label items in round 6's compound expansion), runs 2–5b: 3, run 6: 4 (W1-P22-a, W4-P22-b, W5-P22-b, W6-P22-a). The cap is load dependent: run alone with no cap, W6-P22-a is accepted in 8 s, W4-P22-b accepted in 47 s, W1-P22-a rejected in 70 s, W5-P22-b rejected in 0.1 s.

## Self-made probes (not tuned on, not a measurement)

`runs/self-probes.tsv`: 34 statements written to attack the rules (quantified heads, relative attachment, pronouns, tense, `or`, `every`, name type ambiguity). With all stages: 9 accepted, each with the meaning I would give it (e.g. `A customer has an invoice and a payment, and its amount is over $100` → the payment); 25 rejected, among them every genuinely ambiguous one (`Rex is black`, `Anna and Ben are inactive`, `The age of Rex is 5`) and every past / perfect form. Several rejections are misses I would want accepted (`A customer has no order over $200`, `A customer has at least 3 orders over $1,000`).

## Not implemented, and why

- **Mechanism v (lexicon aliases from the model)**: `largest` / `latest`, `odometer reading`, `origin airport`, `unpaid` / `unqualified`, `younger / older / taller than`, `cm tall`, `in the machinery category`, `add up to`, `the total of the Xs`, `named X` in billing outside a participle position. Not in the assigned stage list; the biggest remaining FREE category.
- **Mechanism i (more seeds) and ii (format extensions: pairs, `has the same P as`)**: not in the assigned list. PAIR statements (`two customers have the same name`, `has two orders for the same product`) stay rejected.
- **Parts of iii-c**: relative clauses on attribute nouns (`a status that is not paid`); `with` after the verb (`a withdrawal occurs with an amount ...`); prepositional attachment without a relative (`a driver on a rental`, `an item in an order` as a head is supported only as a relative head); a count with two filters; `another of its trips` only when the owner is a simple noun phrase; `the second` / `the first`; `X has the Y` where Y was introduced earlier (L0 has no shape for `has the`).
- **vii-b inside L1**: L1 is unchanged; it still matches a property by one word on unlabelled texts. L1FIX works around it at the pre-pass level (labelled candidates read by L0 only). Names in object position therefore work only where the whole labelled text is L0-readable.
- **Tense**: only the fixed `has just ...` / `changes to` and `was ... ago` forms, as specified. `has been cancelled`, `has not been delivered`, `was due`, `has made no payment` stay rejected.

## Every place where accepting and rejecting had to be traded off

| # | Where | Choice |
|---|---|---|
| 1 | SPLIT drops the unsplit text from the readings when the item has no name, pronoun or state-noun reference | accept-side (an L1 misreading of the unsplit text can no longer cause a rejection); taken because the split text is the same conjunction by definition and round 6's expansion of such text did not terminate |
| 2 | CTX blocks context when the item introduces the type anywhere, including through a relation noun | reject-side |
| 3 | FP: `same` = `eq` and `different` = `ne` also on thing-valued paths; "(a different one)" dropped; integer rules only for counts | accept-side for the first two (true equivalences under the schema's "different letters are different things"); the count restriction is reject-side |
| 4 | FP: a negated clause with its own introduction is "there is no such thing" | reject-side relative to round 8 (W5-B05-b now has the schema's tree, not the key's) |
| 5 | Always keep the original text as a candidate (except #1); every candidate that parses must agree | reject-side |
| 6 | Candidate caps (96 readings per line, 256 combinations) and the 10 s cap | reject |
| 7 | CLAUSE: modifiers of a quantified, negated or plural head are never split off (only rewritten into the count's filter) | reject-side |
| 8 | CLAUSE: relative / with / participle heads only after the last verb before the modifier (never the subject across the verb) | accept-side: fewer attachments are generated, so fewer chances of disagreement; follows English attachment, not a test |
| 9 | CLAUSE coordination: one reading per conjunct (own verb → clause; starts with verb → ellipsis; no verb → gapping); no alternative and-scopes generated | accept-side |
| 10 | CLAUSE: `<A> is one of O's Xs` with `the X` written as `an X` | accept-side (if the X was introduced earlier, L0 then sees two and rejects) |
| 11 | REF pronouns: exactly one thing mentioned before fits; no gender; a name fits any property of any naming type; possessed relations block | reject-side for gender (no guess), accept-side for "before only" (a later thing is never considered) |
| 12 | REF `the dog` → the one pet, only if that pet was described with "dog" | reject-side |
| 13 | EQ `has more than N Xs` → `at least N+1` (the schema lists `has more than` as unsupported; counts are integers) | accept-side |
| 14 | EQ `has no X in the last N` → `has had no X in the last N` | accept-side |
| 15 | L1FIX: labelled candidates read by L0 only; their L1 readings ignored (vii-b "exact phrase first"); P12 `Oscar's colour is black` accepted as a pet | accept-side |
| 16 | L1FIX: an L0 ambiguity on a line is no reading when another line of the same candidate fails independently (not "may be a consequence") | accept-side |
| 17 | L1FIX: an L1 ambiguity over a name's type is not final when a labelled assignment of the same text is accepted at L0, or when the item as written is accepted by round 6 with one reading | accept-side |
| 18 | Variations (L2) run on every candidate text, not only the original | both: more accepts and more ambiguities (run 6 loses 3 SCHEMA hits) |
| 19 | Tense limited to the listed fixed forms | reject-side |
| 20 | Key extended with P12 and P27 from the all-stage key run; P29 without key | affects scoring only |
