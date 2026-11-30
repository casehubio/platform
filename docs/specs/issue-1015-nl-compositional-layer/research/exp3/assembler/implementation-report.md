# Round 10 — type-driven assembly (stage ASM): implementation and measurement (casehubio/platform#1015)

Throwaway. Implements concept.md: every word of a statement is classified (MODEL, LITERAL, CRITICAL, GLUE, UNKNOWN; any UNKNOWN rejects), the typed pieces are assembled into every reading the data model allows, each reading is written as canonical outline lines and checked by the canonical checker (L0), and the statement is accepted iff exactly one distinct normalised tree results. No language model is called at run time.

**Read this first.** Every number below is in-sample: the mechanism was developed against the same 1,117 statements it is measured on (I ran the set, read what failed or was accepted wrongly, and changed the mechanism — never by adding a sentence-specific rule; every rule reads the data model or a closed list in the code). The held-out and adversarial sets are the real test. No alias file was used for any number here; the alias files are being produced separately.

## Results (development set, no alias file)

Key: the 80 intent-key items run through this harness with FP + CTX (`runs/key-FP-CTX.tsv`; identical fingerprints to round 9's `prepass/runs/key-FP.tsv` for all 80 items), items it rejects taking their tree from the all-stage run (`runs/key-ALL.tsv`: P12, P27). P29 has no key (as in round 9). 79 scoring keys. Hits = a/b statements accepted with their intent's key tree. FREE = W1–W3 (no style guide), SCHEMA = W4–W6 (style guide); 240 statements in each of FREE a, FREE b, SCHEMA a, SCHEMA b. Cap 10 s per part, 10 parallel JVMs.

| run | stages | ALL (960) | FREE (480) | SCHEMA (480) | a (480) | b (480) | FREE a | FREE b | SCHEMA a | SCHEMA b | other tree | no key (P29) | ambiguous | timeout |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| (1) | FP, CTX (baseline) | 471 (49.1%) | 144 (30.0%) | 327 (68.1%) | 287 | 184 | 98 | 46 | 189 | 138 | 4 | 0 | 16 | 13 |
| (2) | ASM alone (on L0 with FP + CTX) | 706 (73.5%) | 241 (50.2%) | 465 (96.9%) | 376 | 330 | 141 | 100 | 235 | 230 | 5 | 7 | 15 | 0 |
| (3) | ALL (round 9) | 738 (76.9%) | 283 (59.0%) | 455 (94.8%) | 399 | 339 | 165 | 118 | 234 | 221 | 8 | 7 | 15 | 3 |
| (4) | ALL, then ASM on round 9's rejections | 768 (80.0%) | 301 (62.7%) | 467 (97.3%) | 411 | 357 | 176 | 125 | 235 | 232 | 8 | 7 | 13 | 1 |

By writer, run 2: W1 74, W2 85, W3 82, W4 155, W5 156, W6 154 (of 160). Run 4: W1 97, W2 105, W3 99, W4 156, W5 155, W6 156. Run 1 reproduces round 9's run 1 (round 9: 471); run 3 reproduces round 9's run 5b exactly (738, the same per-cell counts). Timeouts in runs 1, 3 and 4 are round 9's (L1 on long `;` items, load dependent); ASM itself took at most 0.66 s for one statement (cold start included) and never timed out; the whole set runs in about 2 s.

**Near-misses accepted with their intent's tree: 0 in every run** (`runs/*-nwrong.tsv` are empty). Near-misses accepted with another tree: run 2 126 of 157, run 4 136 of 157. I read all 126 accepted near-misses of run 2 against their text: each tree is the near-miss's own meaning (for example `A customer has fewer than 5 orders` → `has at most 4 orders`, `An invoice does not have a status of overdue` → `status is not overdue`, `Acme has more than 250 employees` → `has at least 251 employees`).

**Accepted with another tree** (for judging; files `runs/run2-ASM-other.tsv`, `runs/run4-ALL-ASM-other.tsv` with text, reading, tree, key reading, key tree):

| id | text | ASM reading | key reading |
|---|---|---|---|
| W1-B26-a | A customer has an invoice with a total over $50,000. | `there is a customer \| the customer has an invoice \| the invoice's total is over $50,000` | `... the highest invoice total of the customer is over $50,000` (equivalent meaning, other tree) |
| W2-T20-a | The withdrawal amount is more than $1,000. | `there is a withdrawal \| the withdrawal's amount is over $1,000` | `a withdrawal occurs \| ...` (no `occurs` written; the literal reading) |
| W3-T20-b | there is a withdrawal with an amount over $1,000 | same as above | same as above |
| W5-T20-b | the amount of a withdrawal is more than $1,000 | same as above | same as above |
| W3-B22-b | an invoice is paid | `there is an invoice \| the invoice's status is paid` | `an invoice becomes paid` (writer drift; the literal reading) |

plus 7 statements of P29 (no key; each read as Paul grey hair, Tom brown hair, Paul's age over Tom's — the intent). Run 4 adds no other-tree accept: its 8 other-tree rows are round 9's own (W1-B06-b, W1-B26-a, W2-P21-b, W2-T20-a, W3-B22-b, W3-T20-b, W5-B05-b, W5-T20-b).

**Statements accepted in (3) with a different result in (4): none** (`runs/run4-ALL-ASM-changed.tsv` is empty), as expected: ASM only acts on round 9's rejections. **Accepted in (4) but not in (3): 33** (`runs/run4-ALL-ASM-added.tsv`): 30 key-tree hits and 3 near-misses each accepted with its own meaning (W1-P21-n employer inactive, W2-B27-n and W3-B27-n most recent payment over $100). The 30 hits include W1-B25-b `There is an active customer with no order whose amount is more than $200` (→ count of such orders is 0), W2-B14-a `... none of the customer's payments has a date in the last 60 days` (→ `has had no payment in the last 60 days`), W3-T14-a `the total price of the trip's tickets is more than $3,000` (→ sum), W5-T12-b `all of: a driver is barred; a rental has the driver`, W6-P22-a (two labelled pets).

**Key items through ASM alone** (`runs/key-ASM.tsv`): 64 of 80 accepted, all 64 with the key's tree. The 16 rejected: 15 people facts written with `hair` / `eyes` / `them` (`Mark has brown hair`; UNKNOWN without an alias) and P23 (`Zoe has a dog and a cat`: two pets without labels).

**Why ASM (run 2) rejects** the a/b statements it rejects:

| | FREE (234) | SCHEMA (8) |
|---|---|---|
| an UNKNOWN word | 185 | 2 |
| a construct rejected outright | 22 | 1 |
| no reading (pieces assemble into nothing L0 accepts, or not every piece used) | 16 | 1 |
| ambiguous (two or more trees) | 11 | 4 |

So for writers without the style guide, four in five misses are vocabulary: exactly what an alias file is meant to hold. The constructs rejected outright among FREE: 7 connectives / quantifiers outside the assembler (`both`, `another`, `none` not as `none of X's Ys`, `one of` not before a possessed plural), 4 bare counts (`two customers`, `250 employees`), 4 plural things without a count (`the total of a customer's overdue invoices`), 4 two things of one type without labels, 1 a count without an owner, 1 two comparisons in one clause, 1 `same` outside `X and Y have the same P`. The 11 FREE ambiguities are real model ambiguities: `Anna is inactive` (person or company), `Oscar is black` (person's hair or pet), `her status` with two people before it (no gender), `Payment A and payment B of the customer` (the `of` attaches to B only or to both).

**The 30 most frequent UNKNOWN words / phrases over rejected statements of run 2** (consecutive UNKNOWN words count as one phrase; one count per statement):

| n | phrase | n | phrase | n | phrase |
|---|---|---|---|---|---|
| 45 | hair | 5 | starts | 3 | departs from |
| 22 | eyes | 5 | work for | 3 | list |
| 16 | in | 4 | placed | 3 | empty |
| 16 | for | 4 | unpaid | 3 | as |
| 9 | old | 4 | older than | 3 | taller than |
| 8 | among | 4 | cm tall | 3 | made |
| 6 | dated | 4 | them | 3 | works for |
| 6 | owns | 3 | at this moment | 2 | placed by |
| 5 | add up to | 3 | past | 2 | lies |
| 5 | been | 3 | was | 2 | due |

Most are alias material (`hair` → property Person.hair colour, `eyes` → Person.eye colour, `owns`, `works for`, `placed by` → relations, `older than` / `taller than` → over, `unpaid` → notvalue, `dated` → a date property). `in` and `for` are meaning-changing prepositions (not glue by the brief); they can only enter as part of an alias phrase (`in the category` is not an alias form: a value would have to carry it). `been`, `was`, `at this moment`, `them`, `as`, `list`, `empty` are tense, deixis or constructs, not vocabulary.

## What was built

| Where | What |
|---|---|
| platform `template-registry-nlp-svo/src/test/java/io/casehub/template/registry/nlp/svo/experiment1015i/` | `Lx` (tokens, closed CRITICAL and GLUE lists, model + alias lexicon, classification), `Asm` (assembly, rendering, decision), `Chk` (one candidate through L0 with the CTX rule and round 9's FP fingerprint; round 9's H9.base restricted to L0, re-implemented only so that a candidate may contain nested `none of` / `all of` groups), `Aliases` (alias files), `Run10` (runner: round 9 stages, ASM, time caps, output), `B` (reflection bridge to the unchanged experiment1015h / 1015g), `Experiment1015iMain` (command line), `Experiment1015iTest` (`#run`, `#aliasFixture`), `Probe10` (developer probe with a full trace: `asm <file> [aliases]`). experiment1015g and 1015h are not modified. |
| `exp3/assembler/run_asm.py` | Runner (from run_prepass.py): compiles once, runs N JVMs on the compiled test classes, restarts a JVM after a timeout row, records CRASH, writes rows in input order. |
| `exp3/assembler/runs/` | The four runs (`run1-FP-CTX`, `run2-ASM`, `run3-ALL`, `run4-ALL-ASM`: `.tsv`, `.summary.txt`, `.score.txt`, `-other.tsv`, `-nwrong.tsv`, run 4 also `-changed.tsv`, `-added.tsv`), the key runs (`key-FP-CTX`, `key-ALL`, `key-ASM`), `score_asm.py` (scoring), `self-probes-in.tsv` / `self-probes.tsv` (77 statements I wrote to attack the mechanism; not a measurement), `fixture-aliases.tsv` (the three-line alias fixture) with `fixture-probes-in.tsv` / `fixture-probes.tsv`. |

Output columns: round 9's 12 columns, plus `classes` (every word or phrase with its class, `M` model / alias, `L` literal, `C` critical, `G` glue, `U` unknown; several meanings joined by `|`, e.g. `total/M|C`) and `unknown` (the UNKNOWN words or phrases). Both are filled for every row, also where round 9 decided. ASM rows have layer `ASM`; the diagnostic of a rejection by ASM names the reason (`unknown: ...`, `not assembled: <construct>`, `ambiguous: <fp> <reading> || ...`, `no reading assembled: ...`) followed, in ALL,ASM, by `|| round 9: <round 9's diagnostic>`.

Commands:

```
# ALL then ASM, with alias files, on a new sentences file (id <TAB> model <TAB> text [<TAB> kind])
python3 /Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/assembler/run_asm.py <sentences.tsv> <out.tsv> ALL,ASM --aliases <aliases1.tsv>,<aliases2.tsv>
#   other stage lists: ASM (the mechanism alone), FP,CTX, ALL; options --variations f1,f2 (round 9 only), --workers N (default 6), --cap MS (default 10000, per part), --no-build
# scoring against the intent key (development set only)
python3 .../exp3/assembler/runs/score_asm.py <out.tsv> --list <prefix> [--unknown 30] [--base <run3.tsv>]
# Maven entry
/Users/mdproctor/claude/casehub/slots/232/mvn --batch-mode -q -o -f /Users/mdproctor/claude/casehub/slots/232/platform/pom.xml -pl template-registry-nlp-svo -am test -Dtest=Experiment1015iTest#run -Dsurefire.failIfNoSpecifiedTests=false -Dexp.sentences=/abs/in.tsv -Dexp.out=/abs/out.tsv -Dexp.stages=ALL,ASM -Dexp.aliases=/abs/a1.tsv,/abs/a2.tsv
```

An alias line that does not parse, names an unknown type / property / value, or puts a CRITICAL word in a phrase whose kind does not state the logic is left out and reported as a warning in the summary; it never widens what is accepted.

## How a statement is processed

1. **Classify** (Lx). Tokens: quoted text, money, numbers, percentages, words, `'s`, `n't` (`isn't` → `is n't`), punctuation. At each position the longest phrase found in any of the tables wins; all meanings of that phrase are kept:
   - MODEL — type words and plurals; property phrases (and their plurals); relation words (an entity property phrase, a list property phrase and its singular: `passenger`, `employer`, `owner`, `pets`); state values; a yes/no property phrase is a state word (`barred`); fixed event clauses without their article (`login fails`, `transfer is requested`); `occurs`. Alias phrases, by kind: `type` → a type word (and its plural), `property` / `relation` → as the model property they name (a yes/no property → a state word), `value` / `notvalue` → a state word (negated), `over` / `under` → a comparison of that property. Several targets of one phrase, or an alias equal to a model word, merge into one meaning with several targets when the kind agrees (each target is tried in assembly), and become separate meanings otherwise.
   - LITERAL — quoted text, money, percentages, numbers and number words two to twenty (not `one`), a number followed by a unit is one duration, a name (capitalised, not a known word; only in a model with a naming property), a label (one capital letter; a sentence-initial `A` before a word is the article).
   - CRITICAL and GLUE — the closed lists below. `in` followed by a duration is the window `in the last`.
   - UNKNOWN — anything else; **the statement is rejected**, the unknown words are recorded.
   Each combination of meanings (at most 64) is assembled separately; every combination contributes its readings.
2. **Split**: `.` `;` `!` (and ` | `) end a sentence; `,` and `and` separate parts (not the `and` of `between ... and ...` or of `X and Y have the same / different P`). A leading `all of:` is dropped (it is the conjunction every item already is). Any other connective rejects.
3. **Chunk** each part into terms: noun phrases (determiner, state words before the noun, head, label), properties, state words, literals, aggregates, selections and operators; possession is read from `X's`, `the P of X` (nested right to left), `belonging to`, possessive pronouns and `whose`, and compounds (`the invoice total`, `the rental pickup branch`).
4. **Assemble** each part over every partial reading of the parts before it (at most 400 partial readings, else REJECT "candidate cap"):
   - a part with no subject of its own takes one (`and has no pending invoices`, `and a payment`, `which is not paid`): every thing mentioned before it in the same sentence is a candidate;
   - things: a name is a thing of every type with a naming property; `the T` is every earlier thing of type T (labelled and named ones too), and if there is none, a context thing **and** every thing related to one already mentioned; `its / his / her / their / whose P` and `he / she / it` stand for every thing mentioned before; `X's Y`, `the Y of X` is Y related to X; an indefinite thing after the first thing of its part is connected to a thing of the part by **every relation of the model between the two types** (a relation word, when present, must be the one used; an inverse pair counts once); a predicate nominal (`who is a gold customer`, `is a dog`) is the same thing as an earlier one of its part;
   - properties: owned by their possessor, else by every thing of the part whose type has them;
   - state words: on every thing of the part with a property that takes them, one reading per such property;
   - the predicate: comparison (left operand from before the comparison word, right operand after it), time phrase, change, same / different, relation word as a verb, a property with its value or literal, things identified by the copula;
   - every piece must be used, and every negation must have been written into the reading; a part whose things are not all tied together by a relation or a line of that part is joined by every relation of the model between its two groups (`a rental has the driver`), or rejected.
5. **Render** each reading as canonical outline lines (introductions in dependency order, labels for named things, nested `none of: / all of:` for a negated thing with more than a one-line form) and **check** it with L0 plus the CTX rule (Chk). The fingerprint is round 9's FP fingerprint.
6. **Decide**: ACCEPT iff exactly one distinct fingerprint over all candidates of all meaning combinations and no candidate is ambiguous to the checker. A construct whose rival readings are not generated (marked "not assembled") rejects the statement even if another meaning would assemble.

## CRITICAL list (as implemented, `Lx.CRIT`)

| class | phrases → meaning |
|---|---|
| negation | `no`, `not`, `n't`, `without`; `none` (only `none of X's Ys`); `never` (rejects) |
| quantity | `at least`, `no less than`, `no fewer than`, `not less than`, `not fewer than`, `greater than or equal to`, `more than or equal to`, `equal to or greater than`, `equal to or more than`, `equals or exceeds`, `at least equal to` → ≥; `at most`, `no more than`, `not more than`, `less than or equal to`, `equal to or less than` → ≤; after a number: `or more`, `or greater`, `or higher`, `or above`, `or over` → ≥, `or less`, `or fewer`, `or below`, `or under`, `or lower` → ≤; `exactly`; `one of` (only `one of X's Ys`); `every`, `each`, `all`, `any` (only `not ... any`), `only`, `both`, `another`, `other`, `either`, `neither` (reject) |
| comparison | `over`, `above`, `more than`, `greater than`, `higher than`, `larger than`, `exceeds`, `exceed` → >; `under`, `below`, `less than`, `fewer than`, `lower than`, `smaller than` → <; `equals`, `equal to`, `the same as`, `same as` → =; `different from`, `differs from` → ≠; `before`, `earlier than`; `after`, `later than`; `on or before`, `no later than`, `not later than`; `on or after`, `no earlier than`, `not earlier than`; `between`; `the same`, `same`, `different` (in `have the same / different P`) |
| time | `ago`, `in the past` → before now; `away`, `from now`, `in the future` → after now; `in the last`, `within the last`, `in the past <duration>`, `in <duration>` → window back from now; `in the next`, `within the next`; `within`, `last`, `next` alone (reject) |
| connective | `and`; `all of:` (leading only); `or`, `but`, `if`, `unless`, `when`, `whenever`, `nor` (reject) |
| aggregate / selection | `number of`, `sum of`, `total` (also a model word: both meanings tried), `average`, `highest`, `largest`, `greatest`, `maximum`, `lowest`, `smallest`, `minimum`; `most recent`, `latest`, `earliest` |
| change | `becomes`, `become`, `changes to`, `turns` → becomes; `rises above`, `rises over`, `goes over`, `goes above`, `climbs above`, `climbs over` → rises above; `drops below`, `drops under`, `falls below`, `falls under`, `dips below`, `goes below`, `goes under` → drops below; past / perfect forms (`became`, `changed to`, `turned`, `rose above`, `risen above`, `gone over`, `went over`, `fell below`, `fallen below`, `dropped below`, ...) only with `just`; `just`; `has had`, `have had` (a count over a window) |
| other | `?` (a question: reject) |

The list extends the concept's examples with comparative synonyms and fixed phrases whose meaning is a comparison, a quantity or a time direction; it adds no word whose meaning depends on context.

## GLUE list (as implemented, `Lx.GLUE`) and why each member is meaning-free once the typed pieces are known

| member | why |
|---|---|
| `a`, `an`, `some` | introduce a thing (the existing introduction rule); `some <type>` is the same existential as `a` |
| `the` | refers back (to every earlier thing of the type; with none, context and every related thing are generated) |
| `is`, `are` | copula: says that a value, state or identity holds, which the typed piece after it carries; tense other than present is not glue (`was`, `were`, `been` are UNKNOWN) |
| `has`, `have` | possession / attribute: the relation or property it stands for is chosen by type, every candidate generated (`has had` is CRITICAL) |
| `does`, `do` | do-support of a present-tense verb (`does not have`); the negation is the CRITICAL `not` (`did` is UNKNOWN) |
| `there` | only in `there is / are`: introduction |
| `of`, `'s`, `belonging to` | mark possession; the relation is chosen by type, every candidate generated |
| `with` | attaches a property, state or related thing to a thing; every attachment generated |
| `whose`, `that`, `which`, `who`, `where` | relative markers: what follows is attached by type to every thing it fits (`whose` as a possessive pronoun) |
| `its`, `his`, `her`, `their` | possessive pronouns: the possessor is every earlier thing that fits (no gender) |
| `he`, `she`, `it` | subject pronouns: every earlier thing that fits |
| `also` | adds nothing to a conjunction |
| `,` `.` `;` `!` `\|` | separators (`,` coordinates like `and`) |

Prepositions that can change meaning (`for`, `from`, `to`, `in`, `by`, `on`, `per`, `since`, `among`, `as`) are not glue: they are UNKNOWN unless part of a CRITICAL phrase (`from now`, `in the last`, `different from`) or of an alias phrase.

## Constructs assembled

- Introduction and reference: `a / an / some <type>`, `there is / are`, `the <type>` (back-reference or context or related thing), labels (`order A`, `A's destination`), names, `its / his / her / their / whose`, `he / she / it`.
- Possession and relations: `X's Y`, `the Y of X` (nested), `Y belonging to X`, compounds, `X has / with a Y`, relation words (`passenger`, `employer`, `owner`, from the model or an alias, also as a verb between two noun phrases: `Mark works for Acme`), `X has the Y` for an earlier Y, `one of X's Ys`.
- State words: predicate (`is overdue`, `that is not paid`), modifier (`an overdue invoice`), with their property (`a status of overdue`, `with status overdue`, `brown hair colour` / with an alias `brown hair`), state word used as a noun (`a dog`, `is a dog`), yes/no properties, negated states, `notvalue` aliases.
- Comparisons: all comparison words, negated (`is not over` → `is at most`, complement operators), property against literal / property / aggregate, thing against thing (`is`, `is not`, dates), a thing with exactly one date standing for it, `between`, comparison aliases (`taller than`).
- Time against now: `more than <d> ago / away`, `within the last / next <d>`.
- Counts and negated things: `has at least / at most / exactly / more than / fewer than N <things>`, `N or more <things>`, `N or more of X's Ys`, `no / without / not any / none of X's Ys / does not have a`, with one property filter (`with an amount over $200`, `whose amount is ...`), state words, a window (`in the last 60 days`), `has had (no) <thing> in <d>`, `there is no <thing>`; rendered as `has no ...`, `has had no ...`, `there is no ...`, a count `... is 0`, or `none of: all of: ...`.
- Aggregates and selections: `the number of <things> of X [with <filter>] [in the last <d>] is / <comparison> N`, `the sum / average / highest / lowest <property> of X's <things>`, `the total price of ...`, `the most recent / latest / earliest <thing> of X`.
- Change: `becomes <state>`, `rises above / drops below` (present forms; past and perfect forms with `just`; `becomes greater / less than`).
- Events: the model's fixed clauses (`a login fails`), `a <event> occurs`.
- `X and Y have the same / different <property or single-valued relation>`, `X's P is the same as / different from Y's P`.
- Coordination with `and` / `,` and sentences, with elided subjects (`and has no ...`, `and a payment`, `which is not paid`).

## Constructs rejected outright

`or`, `but`, `if`, `unless`, `when`, `whenever`, `nor`, `either`, `neither`, `every`, `each`, `all` (except leading `all of:`), `any` (except `not ... any`), `only`, `both`, `another`, `other`, `never`, `none` (except `none of X's Ys`), questions; two things of one type without labels; bare counts (`two customers`, `has 3 coupons`); a plural thing outside a count, negation or aggregate (`the customer's invoices are overdue`); `no / without` not before a thing; `not between`; negated time phrases (`not more than 90 days ago`); negated changes, same / different, comparison aliases and predicate nominals (`is not a dog`); a negation followed by a coordinated part without its own verb (`is not suspended and active`, `has no invoices and a payment`: the wide scope is not generated); two comparisons in one clause; a count with two filters; a sum / average / highest / lowest with a filter or window; a negated thing with a window and further conditions; an aggregate without an owner (`the number of gold customers`); a selection without an owner; `within <d> of <date>`; `last` / `next` alone; a past or perfect change form without `just`; `just` without a change; `has had` without a window; a pronoun `he / she / it` not before a verb; a relation that cannot be written as canonical lines (a list property of a thing that already has an owner); two things of one clause that no relation of the model joins; a relation alias whose negation cannot be written.

## Every place where accepting and rejecting had to be traded off

| # | Where | Choice |
|---|---|---|
| 1 | A part without a subject of its own takes every thing of the same sentence as candidate (not only the subject of the last clause) | reject-side |
| 2 | An indefinite thing that opens a part with its own subject (`... and an invoice is overdue`) is a new, unrelated thing; no relation to earlier parts is generated | accept-side (English reading) |
| 3 | An indefinite thing after the first thing of its part is connected to every earlier thing of the part by every relation (an inverse pair once; a relation word fixes the relation) | reject-side |
| 4 | Inverse pairs: when exactly one property leads each way between two types, the two are one relation, written once (list side `X has a Y`, or `X's p` after a possessive) | accept-side (without it every customer–invoice statement would have two trees); a third property between the types makes each its own relation |
| 5 | The rendering of a relation depends on the wording (`its customer` → path `the order's customer`; `a customer ... an order` → `the customer has an order`): one rendering per reading, so not a rival; it can give the key's tree or an equivalent other tree | neither (affects scoring only) |
| 6 | `the <type>` with no antecedent: context thing and every related thing (round 9, finding 4) | reject-side (`An invoice is overdue and the customer is suspended` is rejected) |
| 7 | `the <type>` refers back to labelled and named things too | reject-side where several fit |
| 8 | State words and free properties attach to every thing of their part, but not to a possessor (`Mark's dog that is black` is not tried on Mark) | accept-side |
| 9 | A predicate nominal (`who is a gold customer`) is identity with an earlier thing of the part, never a second thing | accept-side (follows the copula) |
| 10 | Possession by `'s` / `of` / compound is taken as written (no other owner tried) | accept-side |
| 11 | Negation scope: `not` covers its own predicate; extends over a following coordinated part only when that part has no verb, subject or relative marker of its own — and then the statement is rejected (the wide scope is not generated) | reject-side for verbless parts; accept-side for `is not X and has Y` (narrow scope only) |
| 12 | `no X` covers X and what its part attaches to it; a later part's predicate may attach to X as well (generated as a rival) | reject-side |
| 13 | Every negation must be written into the reading, else the statement is rejected | reject-side |
| 14 | A clause whose things are not tied together: joined by every relation between its two groups, else rejected | reject-side |
| 15 | `more than N <things>` → `at least N+1`, `fewer than N` → `at most N−1` (counts are integers) | accept-side |
| 16 | Negated comparison → complement operator (`not over` = `at most`) | accept-side (exact for ordered values; the FP stage makes the same equivalence) |
| 17 | `no X with <filter>` → `the number of Xs ... is 0` (the key's form), `none of: all of:` otherwise | neither (one rendering) |
| 18 | `in the last <d>` after a counted / negated thing is its window; if a date property precedes it, only when that property belongs to the counted thing and is its only date (else it is a comparison of the other thing) | reject-side |
| 19 | A thing with exactly one date may stand for it in before / after comparisons (schema rule) | accept-side |
| 20 | Names: every type with a naming property is tried; a name's type is decided only by what is said of it | reject-side (`Anna is inactive` rejected) |
| 21 | Pronouns: no gender; every earlier thing that fits | reject-side |
| 22 | `total` is both a property and an aggregate; both tried | reject-side |
| 23 | `some` = `a`; `also` ignored; `does / do` ignored | accept-side |
| 24 | Leading `all of:` dropped | accept-side (schema keyword) |
| 25 | `one of X's Ys` = a Y that X has; `none of X's Ys` = no Y of X | accept-side |
| 26 | `X has the Y` (Y earlier): Y becomes X's (`X has a y`) when Y has no owner yet; else `X's p is Y` for a single-valued property; else rejected | accept-side for the rendering, every relation generated |
| 27 | A relation word between two noun phrases: the object is the subject's related thing by that property (direction: owner = the subject's type) | accept-side (no reversed reading generated) |
| 28 | A checker-level ambiguity of any candidate rejects | reject-side |
| 29 | Meaning combinations capped at 64, partial readings at 400, 10 s per statement | reject |
| 30 | A failure of one meaning combination that is a construct outside the assembler rejects the statement, even if another combination assembles | reject-side |

## Not implemented

- `another` / `the other`, `two different Xs, A and B` (labels introduced in apposition), `the second`; things of one type without labels.
- `within <d> of <date>`, `in the <d> before <event>`, `on the same day as`, sequences (`in order`), definitions, `not:` / `none of:` / `any of:` groups typed by a writer (`:` is UNKNOWN except in a leading `all of:`).
- Elliptical possessives (`Mark's eye colour is the same as John's`), collective and coordinated subjects (`Mark and Lucy are active`, `both have status active`), `respectively`.
- A thing standing for its only money or number property (`an order over $1,000`, `a payment that exceeds the total`): not in the schema, rejected.
- `the X with the highest Y` (selection by a property), `the largest of the totals` with a possessed plural property, `the total of the invoices` (sum without a property word).
- Relative clauses with their own subject (`the order that the customer placed`), participles (`placed by`, `dated`) except through alias phrases.
- Pronoun gender, animacy; cross-item reference.
- A relation alias in the reverse direction (`Acme employs Mark` needs its own alias on Company.employees).
- Alias kinds were exercised only on the three-line fixture (`runs/fixture-aliases.tsv`: a `notvalue`, a `relation` used as a verb, an `over`; `Experiment1015iTest#aliasFixture` checks each gives the same tree as the canonical wording); `type`, `property` and `value` aliases go through the same code paths as model words.

## Self-probes (not a measurement; `runs/self-probes.tsv`)

77 statements written to attack the mechanism; 44 accepted, each with the meaning I would give it; 33 rejected. Rejected as intended, among others: `No customer is suspended and has an overdue invoice` (negation without an owner), `A customer is not suspended and active` (scope), `A customer has no invoices and a payment` (scope), `An invoice is overdue and the customer is suspended` (context or the invoice's customer), `A flight has an airport` (origin, destination or the airport's flights), `A trip has a ticket whose price is over the customer's balance` (context or the trip's customer), `Rex is black`, `Mark has a dog and it is black` (Mark or the dog), `Mark and Lucy have the same age` (people or pets), `A rental has a driver who is not barred and not qualified` (scope). Accepted: `A customer has an invoice and a payment, and its amount is over $100` (the payment: the only thing with an amount), `There is no customer whose credit score is over 500 and whose status is active` (`none of: all of: there is an active customer | the customer's credit score is over 500`), `A customer doesn't have any overdue invoices`, `Mark's employer is Acme` (Acme typed by the relation). Two bugs found this way and on the development set were fixed before the runs above: a negation written before a property (`does not have a status of overdue`) was dropped, and a relation said with `has` between two earlier things (`a person has the pet`) was dropped; both now either written (rules 13, 14, 26) or rejected.

## Limits

In-sample development; one run; the near-miss and other-tree judgements above are mine, not an independent judge's; the alias mechanism has only been exercised on a three-line fixture; the key is round 9's (its own limits apply); timings of the round 9 part are load dependent.
