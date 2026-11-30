# Schema-like English for rules and agent statements — research report (casehubio/platform#1015)

The design proposed under casehubio/platform#1015 and the evidence from eleven rounds of experiment behind it. File paths are relative to the research folder (`decisions.md` and the `explorations` files, such as `experiments-round8.md` and `exp3/…`, sit at its root); the first sub-project spec is `2026-11-30-typed-clauses-and-expressions-design.md` ("the spec").

Terms used throughout:

- **Canonical form**: the schema-like English that the deterministic checker accepts directly (published as `exp3/schema-v2.1.md`).
- **Tree**: the typed parse of a text; it refers to model members by identity and is what is stored and compiled.
- **Key tree**: the tree an independent key assigns to the intended meaning of a test statement. A **hit** is a statement accepted with its key tree.
- **Wrong accept**: a statement accepted with a tree whose meaning differs from the text. **Ambiguous accept**: a statement accepted with one reading where English allows two.
- **In-sample**: measured on the statements the mechanism was developed against. **Unseen** (or held-out, fresh): measured on statements written after the mechanism, never read while building it. **Blind attack set**: statements written to break the mechanism by an agent that did not see its implementation.
- **SCHEMA / FREE writers**: writing agents given the schema as a style guide, or told only to write "plain schema-like English using the model's vocabulary" (`experiments-round8.md`).
- **First-choice / second phrasing**: each writer wrote phrasing **a** (first choice) and a deliberately different phrasing **b** of every intent.

---

## 1. Summary

**What is proposed.** Language models write business rules, and statements that agents exchange, as readable schema-like English. Execution underneath is mechanical: the text is matched deterministically to a typed tree, and the tree is compiled to Drools rules (DRL) or to expressions. No model runs at execution time. This is not a parser for arbitrary prose (`decisions.md`, D1, D2, Constraints).

The design has four parts (D2–D5, D10, governing principle "No ambiguity"):

1. An **outline** of closed keywords and indentation (`Rule:`, `When all of the following hold:`, `any of:`, `none of:`, `then:` …) carries composition, nesting and scope.
2. **Each outline line is one flat clause**, matched against registered clause shapes by a complete-match query.
3. **Noun phrases resolve against a lexicon derived from the data model**, with type-checking.
4. **One acceptance rule everywhere**: a text is accepted only if it has exactly one reading (necessary, not sufficient: readings above the canonical checker are also verified independently, D26). The typed tree is the stored and executed form; text shown to readers is regenerated from it.

For statements arriving at run time, further deterministic layers sit above the canonical checker (built-in flexibility, a structural pre-pass, type-driven assembly), each subject to the same acceptance rule and, since round 11, to an independent check on the result (D24–D26).

**Headline measurements.**

| # | Measurement | Result | Evidence class | Source |
|---|---|---|---|---|
| 1 | Clause matching on the real matcher | 506 clauses: 482 one tree, 24 none, 0 more than one; on 116 independently authored clauses, 105 correct accepts, 0 mis-binds | in-sample (506); corpus independently authored, labels by the experimenter (116) | `experiments-round4.md`; `experiments-round2.md` §B |
| 2 | Models normalising free prose into the canonical form | 0 meaning changes in 207 normalisations; ambiguity flagged in 44, 45 and 53 of 55 ambiguous items by three models | constructed set of 150 items, one run per model | `experiments-round7.md`; `exp3/validation/judgement.md` |
| 3 | Execution | outline → tree → DRL ran through the real Drools ganglion (21 tests, small hand-made model); 50 of 55 single clauses compiled to subscription filters, 129 of 129 cases evaluated correctly | in-sample; one model; hand-built events with non-null top-level values | `experiments-round1.md` exp 2; `experiments-round9-expression.md` |
| 4 | Run-time conditions from SCHEMA writers | 154 of 168 (92%, round 9 stages plus variations) and 101 of 126 (80%, full round 11 stack) on two unseen sets; first choice 83 of 84 and 55 of 63 | unseen; one run per writer; intents written by a model | `experiments-round9.md`; `experiments-round11.md` |
| 5 | Run-time conditions from FREE writers, first choice | 52 of 84 (62%) and 25 of 63 (40%) with type-driven assembly | unseen | `experiments-round10.md`; `experiments-round11.md` |
| 6 | Wrong accepts after the safety additions | fresh statements (420: 360 a/b and 60 near-misses) 16 of 294 accepted wrong (5.4%) → 5 of 276 (1.8%); only 3 of the 11 removals by design, 8 through a gap in the check's word list (`in`); blind attack set 14 of 51 → 10 of 41 accepts wrong (27% → 24%), with 1 wrong accept added by a construction rule | unseen and blind attack; one judge | `exp3/round11/eval/judgement-r11.md` |
| 7 | In-sample against unseen | pre-pass 769 of 960 (80.1%) on development statements against 218 of 480 (45.4%) on unseen ones | both | `experiments-round9.md` |

**The argument that the core works, in five steps, each with its evidence.**

1. *Ambiguity in English lies mostly in how clauses combine and refer to each other.* The outline makes combination and scope explicit, so what is left to match is one flat clause at a time (D2; of 150 external rule examples surveyed, the constructs that defeated sentence-template systems were composition and cross-sentence reference, `external-rule-corpus.md`).
2. *A flat clause over a known data model can be matched completely and checked by type.* Requiring every token to be consumed, enumerating every alignment and counting distinct well-typed trees gave no clause with more than one tree in 506, and no mis-bind on an independently authored corpus (rows 1; §6.2, §6.4).
3. *The writer can be held to the form.* A model given the schema writes it (§6.3), and models rewrite free prose into it without changing meaning (row 2), so strictness costs the author little; on unseen run-time conditions, writers given the schema matched mechanically 80 to 92% of the time (row 4).
4. *The stored tree, not the text, is what runs.* It compiles to DRL and to filter expressions that existing engines execute (row 3), so meaning is fixed at acceptance and no model is involved at run time.
5. *Little new machinery is needed.* The matching change is about 140 added lines beside the existing matcher; vocabulary is derived from the model; clause shapes and equivalences are registered data (§10).

Where the argument stops: flexibility beyond the schema. There the evidence is that wording rules do not converge, that a meaning-driven assembler does better but still reaches only about half of first-choice phrasing, and that every flexible layer produced wrong readings under attack (rows 5 and 6; §7, §8).

**What the experiments support, for the cases tried.** The canonical layer produced no silent mis-bind on the corpora tried (in-sample, and one independently authored corpus labelled by the experimenter); a model given the schema wrote rules the prototype checker accepted with correct or minor-deviation meaning for 55 of 60 supported requests (one author run, one judge); models rewrote clear constructed prose into the canonical form without changing meaning in 207 of 207 normalisations but missed ambiguity often enough to need deterministic checks (one run per model); a parsed rule ran end to end through Drools on a small hand-made model; single clauses compiled to subscription filters on one model; boundary examples were generated mechanically for 12 rules. For run-time statements, the style guide given to the writing agent was the largest single factor measured in mechanical coverage (three statement sets, one run each).

**What is not established.** The reject-and-retry authoring loop has not run against a real parser. The model descriptor, the outline-to-DRL generator, tree rendering and reload, and the ambiguity triggers are not built. "Exactly one reading" is necessary and not sufficient for safety: every wrong accept found was a unique reading. The flexible tier is not fit for use where a wrong reading has consequences (about a quarter of its accepts under attack are wrong). The schema tier's pre-pass produced 7 new wrong accepts under attack in round 9, and its construction rules have not been re-attacked. Every experiment ran once per writer, judge and adversary, on models and intents constructed by agents.

---

## 2. The problem and the constraints

Rules and agent statements are to be authored and read as English while running with the determinism of compiled code. Issue #1015 names cross-clause reference as the crux (D7). The constraints recorded in `decisions.md` (Constraints) are:

- **No model at run time.** No model takes part in executing a compiled rule or expression, and no model's output decides the meaning of a statement at the moment it is matched; consumers run only compiled output. A statement that no tier matches is unmatched for that occurrence. Normalising it with a model is a separate step outside the match, whose result (an exact-statement entry) applies to later occurrences; whether a consumer may wait for that result for the current occurrence is not decided (`decisions.md`, Open items). A model's extracted values are never used as meaning.
- **Surface style.** Schema-like English; naturalness of flow is not a goal; arbitrary prose is not accepted.
- **Ambition bounded by practicality.** The working test: a new clause shape or keyword is added as registered data (pattern, typed node, compile rule) with no change to the matching engine.
- **Reuse** of the existing template-registry machinery in preference to parallel machinery. Round 4 narrowed this: reuse holds for the template model, pattern syntax, compile step and tokeniser, and not for the tiers, scoring, collision detection or traces (§10).
- **Repository rule.** The platform repository depends on no other casehub repository (D18).
- **Drools sequencing is upcoming**; its syntax is not final (D17).

Two governing principles follow (`decisions.md`, Governing principle):

- **Mechanical application at run time.** Model effort is spent ahead of time (writing and normalising rules, generating shapes and equivalences) so that run-time matching is structural. The measure of success is the share of run-time matching done with no model call. That this share rises over time is stated as an aim; it has no longitudinal measurement.
- **No ambiguity.** A text is accepted only if it has exactly one reading; nothing is resolved by guessing or by preference order. The principle states its own limit: the rule is necessary and not sufficient, because every wrong accept in rounds 8 to 11 was a unique reading, so every layer above the canonical checker is also verified independently (D26).

A third principle allows models at authoring time to write, validate and normalise prose, because the canonical form is still checked deterministically and the tree is what runs.

---

## 3. Prior art and what was taken from it

The survey was done from web sources, and the files grade their own reading depth. `D6-exploration.md` states that it holds "research notes from web search summaries. Primary documents were not read in full; figures should be checked against the papers before being quoted in a spec." `D6-risk-mitigations.md` grades evidence as (a) controlled study, (b) reported in practice, (c) argument only. Read depth is as recorded in `evidence-inventory.md` §1.

### 3.1 Rule languages and engines

- **IBM ODM / Business Action Language (BAL) and IBM Automation Decision Services** (rule structure and condition combination from web search summaries; ADS rule-language reference pages and "how business rules work" read in full; see §13). Taken: a fixed outer structure (definitions, if, then, else) and list forms ("any of the following") for and/or scope, the precedent for the outline (D2). IBM's Decision Server Insights pages record that a variable fires per item while a quantifier fires once, and that "three customers … fire six times" by permutation; these inform D7 (distinct labelled things), D8 (firing) and D9 (ordering chain). ODM's automatic variables break when two things of one type are present, which supports rejecting nearest-wins reference (D7). ODM derives verbalisations by camel-case splitting, and a verbalisation change needs a refactoring pass over text-stored rules (snippet only); this supports a derived lexicon (D3) and storing the tree rather than the text (D10). An IBM Ideas entry ("Extend BAL", status "Future consideration", created 2020) records the absence of a positive universal, the basis by analogy for "every / each / for all" being unsupported in schema v2.1. The classic BAL reference topics and JRules/ILOG documentation were not retrieved and are cited by name only.
- **Drools 7.x examples and Drools 8.44 documentation; Drools 10.1.0 as exercised.** Taken as a cautionary precedent: the Drools DSL (`.dsl`) expands "line by line", captures greedily to the end of a line, and does not compose into `accumulate` or across two sentences about one entity (D2). Drools 10.1.0 was run directly; two defects were found (§5).
- **Esper 8.9.0** (event patterns, match_recognize, solution patterns; partial). Taken: the scope and meaning of sequencing (D17). Its reference devotes a section to how inline patterns combining `every`, `->`, `or` and `where timer:within` are misread, the reason inline operators were rejected.
- **Siddhi 5.1 and Apache Flink CEP 1.20** (partial). Taken: contiguity modes (`->` against `,`; three modes in Flink) as an open question for D17.
- **Camunda FEEL and DMN hit policies; Oracle Policy Automation; Progress Corticon** (partial or full as listed in §13). Taken into the external corpus; Oracle (to-many relations need an explicit quantifier; aliases) and Corticon (a unique alias per collection) support labels (D7).

### 3.2 Controlled languages and standards

- **OMG SBVR 1.2 and its EU-Rent annex** (partial). Taken: `another` defined with distinctness, letters for several things of one type (D7), and documented article and paraphrase ambiguity.
- **RuleSpeak articles** (brcommunity.com, partial). Taken: missing anchors and permission wording as corpus items; the rationale that explicit structure removes ambiguity (D2).
- **Attempto Controlled English**, "ACE in a Nutshell" (partial). Taken: "and" binds stronger than "or"; scope by surface order. ACE's construction and anaphora rules were borrowed in a superseded design (a purpose-built grammar engine); the Attempto parser was rejected as a run-time dependency because it needs a Prolog runtime (`decisions.md`, Superseded approaches).
- **Logical English** knowledge bases (GitHub; some files in full). Taken: a letter after the noun as a label (`a person X`), indentation for and/or scope (D2, D7), and the "conclusion if conditions" form, which survives as the `Definition:` keyword.
- **Catala examples** (partial). Taken into the corpus.
- **Grammatical Framework** — cited by name only. Its abstract/concrete split was borrowed in a superseded design; it was rejected as a run-time dependency because it needs a Haskell toolchain.
- **Gherkin** — cited by name only for the shared outer/inner shape and step duplication; supports deriving vocabulary and rejecting collisions (D3).
- **JSON Schema and YAML** — cited by name only, as rejected alternatives (D2, D6).
- **CloudEvents** — cited by name only, as the fact model of RAS consumers (D6, D16).

### 3.3 Papers

- **Wang, Berant, Liang 2015, "Building a Semantic Parser Overnight"** (search summary): a domain-general grammar crossed with a seed lexicon generates canonical utterances; supports a domain-independent grammar plus derived lexicon (D3).
- **Shin et al. 2021, "Constrained Language Models Yield Few-Shot Semantic Parsers"** (search summary only): models paraphrase into a controlled sublanguage that a deterministic part handles; supports D1 and D2.
- **Herzig, Berant 2019, "Don't paraphrase, detect!"** (fetch summary). **Correction:** `D6-exploration.md` cited it for canonical forms growing stiff with depth; `D6-risk-mitigations.md` corrects this: the paper measures training-distribution mismatch, not readability, and "No measurement of stiffness growing with depth was found."
- **Catala (Merigoux et al. 2021)**, section 6.1 read directly. Taken: readable is not verified — in an informal study of 18 law graduate students with no programming experience, 2 of the 7 who said they could certify the code in the second round spotted a ⩽ replaced by ⩾; supports pairing text with generated examples (D13, D14). **Correction:** `D6-exploration.md` described them as "2 of the 7 lawyers"; `D6-risk-mitigations.md` records 18 law graduate students, not practising lawyers, and that the authors state the study lacks the rigour of a scientific user study.
- **Mughal et al. 2026 (cukereuse)** preprint (full text via summary): 347 repositories, 1.1 million steps, 80.2% exact duplicates in Gherkin steps. **Correction:** `D6-exploration.md` said identical step text bound to different definitions drifts undetected; `D6-risk-mitigations.md` records that the preprint does not resolve steps to definitions, so it does not measure that drift, and states it has no causal evidence of harm.
- **Binamungu et al. survey** (2018, 75 survey responses; read directly): duplication among eight BDD challenges, which most respondents find manageable (D3).
- **Kuhn 2014, "A Survey and Classification of Controlled Natural Languages"** (partial): classification vocabulary; SBVR and/or and quantifier-scope ambiguity. **Kuhn, grammar for predictive editors** (abstract only): CNLs are "easy to read but hard to write", which supports making models the writers (D1). **Kuhn, CNL evaluation** (N=64, snippet only): a CNL beat a formal syntax; it was not shown to match prose.
- **Prasad et al. ECOOP 2026** (partial, via summary): distinguishing-example accuracy 22–40% rising to 60–72% on small tasks; **Dyer et al. OOPSLA 2022** (abstract and results preview): more instances did not reliably help. Together they support few curated boundary examples (D14).
- **Clover**, **FormalRx** and **Amrollahi et al. 2026** (via summary or related-work passage): model judges skew towards acceptance and miss omissions; round-trip checking is "necessary but not sufficient". They support an independent validator (D13, D23).
- **PlanCompiler** and **Agentic Compilation** (2026 preprints, search summary): a typed plan emitted once and compiled deterministically, by analogy with "no model at run time".
- **NASA FRET / FRETish** (search summary): structured fields with timing and explanation back to the author, by analogy for D17. FRET case studies are cited by name only.
- **SWAT ontology verbaliser** (snippet): deterministic rendering from a tree (D10).
- **"Large language models for generating rules, yay or nay?"**, **RuleArena**, **LLM4CEP** (abstracts): models generate fewer rules and lack thresholds; context for D1.
- **Vessey & Weber 1986** (search summary only): old, indirect evidence for depth in structure.
- Cited by name only, with no content used beyond the quoted figure where given: Kiper et al. 1997 and a centre-embedding contract-recall experiment (old, indirect evidence for depth in structure); an abbreviation-expansion study ("about 59–62% accurate", the residual risk of a derived lexicon); ODM community reports; text paraphrase detectors "F1 0.63–0.82" (no source named); the MacLennan "ReadLaw" experiment and the UK "Loophole" 2014 drafting study (not retrieved, recorded as gaps).

The survey found no benchmark for natural language to Drools DRL, IBM BAL or Esper/Flink, and "No paper was found describing this exact combination" (`D6-exploration.md`).

### 3.4 The external rule corpus

`external-rule-corpus.md` holds 150 rule examples compiled on 2026-11-29 from web sources only: IBM 29, DRL 38, Esper 22, Siddhi 7, Flink 3, SBVR 14, RuleSpeak 6, DMN 7, ACE 3, Logical English 6, Catala 5, Oracle 9, Corticon 1. Intents and tags were assigned by the compiler. Grouped: any join 129; join across types 92; same-type multi-entity 57; temporal or sequence 56; definition or recursion 30 (28 definitions, 5 recursive); aggregates 35; single entity with no join, aggregate or time 13. On this sample, 129 of 150 involve a join and 56 of 150 are temporal or sequential. Round 3 estimated by inspection that schema v2 could express 69 of the 150, awkwardly or partially 42, and not 39 (§6.3).

---

## 4. The design, layer by layer

```mermaid
flowchart TD
    A[Text: outline or run-time statement] --> B[Outline parser: closed keywords and indentation]
    B --> C[Per line: pre-tokeniser, word classes]
    C --> D[Complete-match query: all alignments of all clause shapes]
    D --> E[Phrase resolver against the lexicon, by expected type]
    E --> F[Bind, type-check, normalise trees]
    F --> G{Distinct trees}
    G -- none --> R[Reject with diagnostic]
    G -- two or more --> M[Reject as ambiguous, readings shown]
    G -- exactly one --> T[Typed tree: stored form]
    T --> X[Render canonical text]
    T --> Y[Compile: DRL via programmaticRules]
    T --> Z[Compile: MVEL subscription filter]
    S[Run-time statement] --> L1[Built-in flexibility D20-D22]
    L1 --> L2[Structural pre-pass D24]
    L2 --> L3[Type-driven assembly D25]
    L3 --> V[Independent checks on the result D26]
    V --> C
```

### 4.1 Outline (D2, D7, D8)

**Result.** Outline to tree to DRL ran end to end through the real `DroolsGanglion` in 21 tests on a small hand-made model (`experiments-round1.md`, experiment 2; in-sample).

The outline is parsed line by line. Its keywords, as in schema v2.1, are `Rule:`; `When all of the following hold:` or `When any of the following hold:`; `then:`; the nesting groups `all of:`, `any of:`, `none of:`, `exactly one of:`, `at least N of:`; `not: <clause>`, one clause on the same line; `Definition: <term> if all of the following hold:` (or `if any of the following hold:`); and the sequence keywords of D17, which include the sequence-only `not all of:` (provisional, not in schema v2.1). A clause contains no "and", "or", "if", "unless" or relative clause; groups and extra lines are used instead.

Reference: "a"/"an" introduces a thing; "the" refers to the single thing of that type in scope; a definite with two unlabelled candidates is rejected — there is no nearest-wins rule. A reference binds to the thing introduced on its own line; a definite with no antecedent resolves through the single model relation to a thing already present, or the text is rejected; a second unlettered `a <type>` of a type already introduced is rejected (D7; decided, the last two not built). Several things of one type take a capital letter after the noun ("an order A"), never read as the article; different letters are different things. A thing is visible to later lines of its block and to nested blocks; something introduced inside `any of:`, `none of:`, `exactly one of:`, `at least N of:` or `not:` cannot be referred to outside that item, and each item of such a group is separate (D7).

Firing: a thing is for-each only if an action mentions it; otherwise it is existential (D8).

Worked example (`exp3/schema-v2.1.md`, Example):

```
Rule: escalate large or stale debts
When all of the following hold:
- a customer has an overdue invoice
- any of:
  - the invoice total is over $10,000
  - the customer has had no payment in 90 days
then:
- escalate the customer to collections
```

The action mentions only the customer, so the customer is acted on and the invoice only has to exist (`exp3/schema-v2.1.md`). On hand-written DRL, a customer with three overdue invoices fired three times with the invoice bound and once in the existential form (`experiments-round2.md` §C.2). A schema rule on negation: a negated combination keeps its introduction inside the negation (`none of:` → `all of:` → `the customer has an order` / `the order total is over $200`); "Never move the introduction out of a `none of:` / `not:`; that would require the thing to exist" (`exp3/schema-v2.1.md`).

### 4.2 Clause matching (D4)

**Result.** Complete match over all slot alignments, with uniqueness after typing: 100 of 100 on the first corpus against 90 for the existing matcher (§6.1); 259 of 263 correct with 0 wrong accepts on a harsh model (§6.2); on the real matcher, 482 of 506 clauses with one tree, 24 with none, none with more than one (§6.4). All in-sample; corpora and expectations written by the experimenting agent.

A match is accepted only if every required element of the shape is matched and every input token is consumed; the score is not used. Every slot alignment is enumerated and the phrase resolver prunes. All complete matches are resolved, type-checked and compared as trees: exactly one distinct tree is acceptance, none is rejection, two or more is an ambiguity rejection. Shape literals are compared on surface form with the word classes of §4.4. Quoted text, money, numbers, percentages, ISO dates, durations and hyphenated terms become single tokens first.

Uniqueness is the mechanism, not a safety net: in 83 of 100 clauses more than one shape matched structurally (`experiments-round1.md`); on the real matcher the mean was 1.4 structural matches per clause, maximum 3 (`experiments-round4.md`).

Why the existing matcher fails, from code reading (`code-verification.md`; `StructuralMatcher.java`): it ignores trailing tokens, treats running out of tokens as a break rather than a failure, and captures greedily to the first anchor word. The normative-layer probe shows the effect on real templates (`normative-layer-probe.md`): `I approve this design only if the tests pass` matched `vote` with subject "design only if the tests pass" at score 1.0; `Escalating to the security team is not needed` matched `escalate` at 1.0.

Worked example (the spec §1):

```
input      the customer has at least 3 overdue invoices          (root type: Customer)
tree       Count(Rel(root, Customer.invoices), filter = State(Invoice.status, overdue)) >= 3
canonical  the customer has at least 3 overdue invoices
rejected   "the customer has at least 3 overdue invoice"  ->  diagnostic naming the plural
```

Before the number tables of round 5, the plural mismatch was accepted with the same tree (`experiments-round5.md`).

Shapes that overlap structurally are partitioned by subject type. The unpartitioned case was not measured (D4).

### 4.3 Phrase resolution and the lexicon (D3, D5)

**Result.** One phrase grammar, `article? count? modifier* head label? chain`, resolved against an expected type, reproduced 100 of 100 on the first corpus and 112 of 116 on the independent corpus (`experiments-round2.md` §B). Lexicon derivation by identifier splitting, lower-cased enum values and generated plurals needed no word overrides and one type-level override (BigDecimal read as money) on a small hand-made model (`experiments-round1.md`, experiment 1). In-sample.

The lexicon (type names, property names, enum values, relations) is derived from the model descriptor; the clause shapes and keywords are authored once and are independent of any application. What is stored per member is a word, not a sentence. Precedence rules are explicit: a literal first; a type-anchored parse beats a bare property; a state word must belong to exactly one enum property; a single capital letter after a noun is a label.

Worked examples:

- The three mis-binds in the round 2 baseline were all a label "A" read as the article; the label rule fixed them (`experiments-round2.md` §B).
- `'bule' is not an eye colour of a person; closest: blue` — a misspelt value is rejected and never corrected (`experiments-round6.md`).
- `the person is brown` is rejected with both candidates named (hair colour or eye colour) (`experiments-round5.md` §D).

Not tested: acronym splitting and irregular plurals on real classes (round 1 lists them as untested; spec §12). The descriptor itself is not built (D6).

### 4.4 Word classes (D20)

**Result.** In round 5 (242 probes in all), three-class matching accepted 27 of 27 intended paraphrases (exact matching alone: 1 of 27), kept 11 of 11 nonsense probes and 3 of 3 non-paraphrases rejected, produced no ambiguity, and added 6 wrong accepts, all from lemma matching on content verbs, which is excluded (one of the 6, "a login failed", was accepted by design as the same event) (`experiments-round5.md` §C). Separately, the morphology fixes of round 5 §A/B produced no clause with more than one tree in 1,383 clause checks. Probes written by the experimenter; in-sample.

The fixed words of a shape fall into three classes:

- **Critical** (comparison words, negation, quantifiers, the copula and "has", modals, active against passive): matched exactly or through a closed table of equivalent phrases ("no fewer than" = "at least") and one contraction pattern ("isn't").
- **Content** (domain verbs): matched against generated forms (base, third person, past or perfect for events only).
- **Ignorable**: a short closed list ("please", "currently").

The table holds 53 critical words, 20 phrase pairs, a contraction pattern over 12 auxiliaries, 8 event-auxiliary patterns and 4 ignorable words. Generated verb forms were specified from this result and not separately measured.

Rejections the classes produce: lemma matching accepted `a transfer is requesting` (voice erased), `a login fail` and `escalated the customer …`; the lemmatiser gave "escalates" → "escalat" and wrong lemmas for 23 of 71 inflected forms. Mechanical repair suggestions inverted meaning (`is no less than $500` → suggests `is less than $500`), hence the rule that a diagnostic never suggests dropping a critical word (`experiments-round5.md`).

### 4.5 Built-in flexibility: attribute statements, items, names and pronouns (D21, D22)

**Attribute statements (D21).** A clause that matches no shape is accepted as `thing.property = value` when its typed constituents identify one thing, one property and one value, with only glue words from a closed list and no critical word. 21 of 21 intended paraphrases were accepted and ambiguity was rejected with candidates; 3 wrong accepts (`the invoice type is overdue`, `is the person's hair brown`, `the customer has gold`) set the guards (`experiments-round5.md` §D); the guarded form has not been re-run on its own (D21). Status: provisional.

**Items with several statements (D22).** Every candidate reading over the things of an item is generated and expanded to canonical lines; the item is accepted only if one distinct tree remains. Results on 104 probes (expectations written before running; in-sample): §6.6.

Worked example (`experiments-round6.md`):

```
Mark has brown hair, his eyes are blue and his age is 51. He has a pet dog.
→ there is a person M
  person M's name is "Mark"
  person M's hair colour is brown
  person M's eye colour is blue
  person M's age is 51
  person M has a dog pet D
```

Cost: §10. Round 8 found label-style items on which expansion did not finish, so a step or time cap is required. The generator must be generous: a reading it never produces cannot be detected as a rival (singular "they" and some collective readings are known gaps).

### 4.6 The stored form (D10)

The tree is authoritative; the original text is kept as provenance; reader text is regenerated from the tree. Loading fails closed: a rule whose tree no longer resolves or compiles is suspended and reported. The reason is that learned patterns and new shapes could later make accepted text ambiguous or rebind it; with the tree stored, meaning is fixed at acceptance. **By argument only**: tree-to-text rendering and reload have not been exercised by an experiment (D10; spec §12). Round 6 observed that adding model members can turn an accepted item into a rejected one, so stored text is re-validated on model change while stored trees are unaffected (D22).

### 4.7 Authoring pipeline (D1, D23)

Author model → deterministic ambiguity triggers and a validating model → normaliser → deterministic checker → typed tree, with boundary examples and expected cases as the check on meaning. A flag from any trigger or any model becomes a question to the author; flags are never put to a vote. The triggers ("not" before a conjunction, boundary words such as "up to" and "between", mixed and/or, a plural with a measure predicate, and others) are derived from the round 7 misses and **have not been run**.

Worked example of the shared blind spot (`exp3/validation/judgement.md` §3.3): `Flag a person for review if they are not active and employed by an active company.` All three models called it clear with the same reading (person inactive and employer active), and the checker accepted every output. The judge kept this item as ambiguous only "weakly": the rival reading (not both active and employed by an active company) is "grammatical but strained", and if it is discounted there is no correlated blind spot in the set.

### 4.8 Run-time statements: structural pre-pass (D24)

Statements exchanged by agents at run time are matched with no model by layers in order: the canonical checker; built-in flexibility (D20–D22); a deterministic structural pre-pass; variations for one-clause synonymy (D11). The schema is given to every writing agent and is part of the run-time contract. The pre-pass stages (`experiments-round9.md`) are FP (normalise equivalent trees), CTX (a same-line back-reference binds to the thing introduced on that line), SPLIT (sentences, `;`, inline `all of:`), EQ (closed equivalent wordings), REF (`the P of <Name>`, an in-clause pronoun when one thing fits), CLAUSE (relative clauses, `with`, coordination, `one of …`, by generate-and-test) and L1FIX (names after a comparator).

Worked examples (`exp3/runtime/runs/miss-analysis.md`; `exp3/prepass/implementation-report.md`):

- W6-B01-b `There is an invoice. The total of the invoice exceeds $10,000.` is one of the round 8 SEPARATOR misses: key items written as ` | `-separated lines were accepted, while writers' versions of the same lines separated by `. ` were rejected, because the compound-item path did not rewrite `the <property> of the <type>` in its segments. SPLIT splits sentences, `;` and inline `all of:`.
- `The hair colour of Mark is brown.` failed with `unknown word ['mark']` while `Mark's hair colour is brown.` was accepted; REF rewrites `the P of <Name>`.
- Rejection kept: `Anna is inactive` (8 statements about Anna) and `Oscar is black` (2) stay rejected because the model gives them two readings.

### 4.9 Type-driven assembly (D25)

For writers without the schema, wording rules were replaced by assembly driven by the closed side of the problem (`exp3/assembler/concept.md`). Every word is classified (longest phrase first) as MODEL (a model word or an alias of one), LITERAL, CRITICAL (negation, quantity, comparison, connective, aggregate, change), GLUE (a closed list of 28 meaning-free words in round 10) or UNKNOWN. An UNKNOWN word rejects the statement and is reported. Otherwise every well-typed tree using each MODEL, LITERAL and CRITICAL item exactly once is generated; the statement is accepted if exactly one results. Aliases attach synonyms to model members; an alias may have several targets and the types decide. `or`, `if`, `unless`, `but`, questions, sequences and two things of one type without labels are rejected outright.

Worked example of a wrong accept that led to a construction rule (`exp3/assembler/eval/judgement-r10.md`): `A person employs a company.` was accepted as "the company has the person as an employee", because the relation was applied in whichever direction type-checked. Rule 2.1 of round 11 (a relation verb has a direction) removed it, in-sample: the rule was written after reading this accept (`exp3/round11/implementation-report.md`).

### 4.10 Independent checks on the result (D26)

Every reading produced above the canonical checker is verified from the statement text, the lexicon and the final tree only (`exp3/round11/safety-rules.md`):

- **Conservation (CONS):** every MODEL, LITERAL and CRITICAL item of the text is in the tree the same number of times with the same polarity; every name is a name in the tree; an UNKNOWN word rejects. A tree may contain a member the text did not name only where the model leaves no choice.
- **Construction rules (FIX):** a relation verb has a direction; a modifier attaches to the noun it follows, or both attachments are generated; after a possessive a kind word introduces a related thing; no self-comparison; an indefinite stays inside a negated subject; every part needs a verb; questions and `has` + participle are rejected; forms for stating a name's type (`Globex is a company`, `the pet Max`).
- Decided (D7, D26), specified from the round 11 residue, and **not built** or re-attacked: "no invented things" (a definite with no antecedent resolves through the single model relation to a thing already present, or is rejected) and "consistency" (no two values for one single-valued member).

Implementation finding (`exp3/round11/implementation-report.md`): applying the specification literally ("a reading that fails is discarded") turned ambiguities into accepts: 6 new accepts, all wrong on the implementer's reading (not independently judged) (`Oscar is brown`, `Rex is brown`, `Mark has a dog with Anna`, `Iris, a person, has age 27` twice, A247). The implementation therefore counts a failing reading as a reading: the statement is rejected and no other layer is asked. With this, the conservation check and the FIX tree checks only turn accepts into rejects. The FIX rules built into the assembler and the naming forms can produce new readings: on fresh statements (c) gained 14 right accepts, 13 of them through the naming forms, and under attack FIX 2.3 added one wrong accept (N148, §8.4).

---

## 5. How a rule executes

### 5.1 Tree to DRL

**Result.** The 21 tests of §4.1 ran outline → tree → DRL string → `DroolsGanglionConfig.programmaticRules` → `detect` → `DetectionResult` with no main-source change (`experiments-round1.md`, experiment 2). Boundaries were correct: totals of 10000 and 10000.00 do not fire an "over $10,000" rule; 10000.01 fires. Further compile forms were observed on hand-written DRL in a raw KieBase (Drools 10.1.0, executable model, stream mode, pseudo clock); those tests "log observations rather than assert" (`experiments-round2.md` §C). The generator has not been extended to emit them (D9).

| Construct | Compile form | Observation | Source |
|---|---|---|---|
| `any of:` | `exists ( b1 or b2 )`, or one pattern with `\|\|`; fallback `not ( not b1 and not b2 )` | fires once for 0, 1 or 2 true branches; top-level `or` splits into sub-rules firing per branch | round 2 §C.1; round 1 exp 2 |
| comparison on a bound fact | identity re-match `Invoice( this == $invoice, total > 10000B )` | works inside `or` and `not` | round 1 exp 2 |
| existential thing (D8) | one `exists ( … and … )` with its introducing pattern and every later condition mentioning it | 3 firings bound against 1 existential | round 2 §C.2 |
| labelled things of one type | pairwise `this != $x` | — | D9 |
| symmetric group | ordering chain `id > $prev.id` | triple: 1 firing instead of 6; returns nothing for asymmetric roles | round 2 §C.3 |
| "at least N distinct" | `Set( size >= 3 ) from accumulate( Order( product == $p, $c : customer ), collectSet( $c ) )` | fires once per product; the size constraint written inline on the accumulate fails to compile | round 2 §C.3 |
| actions | second channel `channels["actions"]` folded into evidence | preserves all actions in order in a raw session; the ganglion change (about 25 lines) is not made | round 2 §C.5; D15 |
| trailing window | date comparison against event time (ephemeral session); declared window (long-lived) | declared window, temporal operators, `@expires` and timers compile at 90 days | round 2 §C.4 |
| order and timeouts | temporal operators (`after[0ms,10m]`) | a timeout fires from clock advance alone only in a long-lived session | round 2 §C.4 |

Defects found (D16, D9, Open items; not yet reported):

- An inline `over window:time(T)` above Integer.MAX_VALUE milliseconds (about 24.8 days) fails to compile in the executable model ("literal 7776000000 of type int is out of range" for 90 days); the classic compiler builds it. Reproducer (`experiments-round2.md` §C.4):

  ```
  package repro;
  declare Ping
      @role( event )
      id : String
  end
  rule "window over 24.8 days"
  when
      not ( Ping() over window:time( 25d ) )
  then
  end
  ```

- A binding shared across `or` branches of different patterns crashes the executable-model compiler (ArrayIndexOutOfBoundsException) (§C.6).

Other limits: a rule with a window never fires on an event that carries no time; declaring the CloudEvent as a Drools event with a timestamp expression throws a ClassCastException at run time (§C.4); actions can leave only as evidence on the `results` channel, and only the ACCUMULATE strategy keeps more than one (round 1 exp 2). Symmetry detection is not built. Sequencing (D17) is a provisional approximation modelled on Esper; one exploratory probe expressed "A or B, then C within 10 minutes, with no D in between" with `before`/`after` and `not`, written from the end event.

### 5.2 Tree to expression

**Result.** 55 single-clause lines (schema v2.1, billing model plus `Customer.vip`), all accepted by the round 4 checker, were compiled by a test-scope compiler and evaluated through the real `SubscriptionEngine.publish()` with fixtures written before running, on both sides of every limit. 50 of 55 compiled; MVEL evaluated 129 of 129 cases correctly (`experiments-round9-expression.md`). One model, hand-built events, one run.

- The 5 not compiled cannot be expressed in a filter over one event in any engine language: reverse navigation (1), counts or absence over all things of a type (2), change clauses (2).
- The MVEL result holds "only for event objects whose top-level values are non-null and whose lists have a public runtime class (`ArrayList`)". MVEL types each variable from the first event's runtime values; a null used value fails to compile; a later event with another list class fails; the engine passes no imports, so `BigDecimal` literals must be written fully qualified; `map` + `reduce` and method references fail, so aggregates compile to loops; a failed block compile followed by a successful one corrupts an on-disk lambda registry for later processes.
- JQ through `publish()`: 0 of 129, because the engine's `ObjectMapper` cannot serialise `LocalDate`. The same JQ texts over a JsonNode built with the JSR-310 module: 129 of 129 (language coverage only).
- Assumed in expected values: `between` inclusive; text case-sensitive; the sum of nothing is 0; highest and average of nothing make the clause false.
- Not tried: RAS expression rules, Drools, JEXL, multi-clause rules, events, `$me`, time zones, whether a throwing filter stops other subscriptions.

The spec includes two engine corrections (declare variable types from getter types; add `java.math` and `java.time` imports). They have not been exercised (spec §12).

---

## 6. The evidence, experiment by experiment

Common limits: throwaway code; one run per writer, author, judge, learner and adversary; models and intents constructed by agents.

### 6.1 Round 1 (`experiments-round1.md`)

Stated limit: "each ran once, on a small hand-made model, with corpus and expectations written by the same agent that wrote the code." In-sample, not blind.

**Experiment 1 — can the existing matcher match flat clauses?** 100 clauses (16 canonical, 30 variations, 28 must-reject, 26 adversarial), 36 patterns, real `StructuralMatcher` called directly.

| Mode | Correct | Wrongly rejected | Wrongly accepted | Silent mis-bind |
|---|---|---|---|---|
| Raw matcher, score ≥ 0.5 | 90 | 6 | 4 | 0 |
| Strict (all required matched, all tokens consumed) | 96 | 4 | 0 | 0 |
| Strict + all split points | 100 | 0 | 0 | 0 |

Findings: the score is not a completeness signal (the 4 raw wrong accepts all dropped text); greedy capture fails closed; enumeration (about 25 lines) fixes it. Phrase resolver 211 lines plus 60 of binders. Not tested: irregular plurals, acronyms.

**Experiment 2 — outline to Drools.** See §5.1.

**Experiment 3 — authoring.** A smaller model wrote 30 rules from schema v0 alone, first attempt: self-assessed 16 expressed, 8 partial, 6 stretched. Not run through a parser.

**Experiment 4 — boundary examples without a solver.** Ten rules plus two: 171 mutants, 167 killed, 4 equivalent (all on a deliberately redundant condition), 0 unreachable; milliseconds per rule. The full product grows as 3^n: 10 comparisons gave 59,049 candidates in 197 ms. Not tested with readers.

### 6.2 Round 2 (`experiments-round2.md`)

Stated limit: gold labels and harsh-model corpora written by the experimenting agent.

- **§A Authoring against schema v1:** 36 intents, first attempt, self-assessed 25 expressed, 7 partial, 4 stretched. "Not a parse result." Letters used unprompted for 2–3 entities.
- **§B Clause matching on an independent corpus:** 116 unique clauses extracted from the authored files (102 conditions, 14 actions).

| Configuration | Correct accept | Correct reject | Wrong reject | Mis-bind | Ambiguous | Known gap |
|---|---|---|---|---|---|---|
| Round 1 shapes (13) + resolver | 45 | 7 | 57 | 3 | 0 | 4 |
| 30 shapes + resolver additions | 105 | 7 | 0 | 0 | 0 | 4 |

Slot splitting on 263 clauses over a harsh model (18 awkward properties, 63 names): greedy plus a name lint 249 correct (the lint would forbid 9–17 of 63 names); enumeration 259 correct, 0 wrong rejects, average 455 alignment calls per clause, maximum 1,127, under 1 ms. All alternatives had 0 wrong accepts and 0 mis-binds. Strict completeness computed from traces gave 0 false accepts in 14,202 clause × pattern pairs but was judged fragile.
- **§C Drools semantics:** §5.1.
- **§D Boundary presentation** on 12 rules: greedy set cover, boundary table, and typical case plus a boundary row lost 0 killable mutants; typical case plus one at-limit neighbour lost mutants on 11 of 12 rules (up to 9). 20 leaves: 61 candidates, about 2 ms. Declaring cents as dollars missed 10 mutants. Lints had no false positives on 12 rules. "Readability judged by the experimenter only; no reader test." Worked example:

```
TYPICAL CASE - fires: invoice (status OVERDUE, total $12,000); latest payment by the customer 67 days ago
  1   invoice status                   DRAFT: does not fire  |  OVERDUE: fires (as above)
  2a  invoice total                    $10,000: does not fire  |  $10,001: fires
OTHER CASE (so that condition 2b decides) - fires: as typical, but invoice total $7,500; no payment by the customer
  2b  latest payment by the customer   90 days ago: does not fire  |  91 days ago: fires
```

### 6.3 Round 3 — joined prototype and authoring loop (`experiments-round3.md`)

A prototype `check(ruleText, model)` with 53 clause patterns and its own tokeniser (not the real matcher; no Drools output). 66 requests were transposed from the external corpus onto two models by an agent that had not seen the rule syntax (60 supported, 6 deliberately unsupported). An independent smaller author model saw only schema, models and requests and rewrote from diagnostics over three rounds (accepted/rejected: 56/10, 60/6, 60/6). An independent judge scored against the key:

| Verdict | Final | First attempt |
|---|---|---|
| Correct | 36 | 34 |
| Minor | 19 | 17 |
| Wrong meaning | 3 | 3 |
| Declined rightly | 6 | 6 |
| Declined wrongly | 1 | 1 |
| Rejected | 1 | 5 |

Correct or minor for 55 of 60 supported requests (51 first attempt); none of 66 mis-bound; for three diagnostics the suggested rewrite "would have inverted a negation". Stated limits: one author run, one judge, a prototype matcher, a key written by an agent. Corpus coverage by inspection: 69 expressible, 42 awkward or partial, 39 not, of 150.

### 6.4 Round 4 — real matcher (`experiments-round4.md`)

The round 3 checker on the real `StructuralMatcher` / `SvoMatchingStrategy` gave identical outcomes on every input (198 authored sections, 26 negative and 10 positive probes, 30 corpus smoke, 10 translated). Main-source changes were additive (§10). Measurements over 506 clauses behind bypassing the existing tiers: the regex tier matched 222 of 229 accepted condition clauses but named the right template in 151 and accepted 17 of 18 clauses the rule path rejects; the keyword filter and trie each dropped the winning pattern once (OpenNLP lemmatised "no" as "nowhere"); the winner tied for top score in 180 of 411; 22 of 23 rejected clauses scored above 0.5; `CollisionDetector` flagged 26 collisions over 46 patterns, all resolved by typing. Uniqueness and cost: §4.2 and §10. Schema v2.1 re-run of the round 3 final set: 60 accepted, 5 declined, 1 rejected, no tree changes. In-sample.

### 6.5 Round 5 — morphology and word classes (`experiments-round5.md`)

242 probes over five models, written by the experimenter; in-sample.

| Category | n | Before: ok / wrong reject / wrong accept | After |
|---|---|---|---|
| Noun plurals | 26 | 19 / 0 / 7 | 26 / 0 / 0 |
| Verb agreement | 18 | 16 / 1 / 1 | 18 / 0 / 0 |
| Pronouns | 24 | 24 / 0 / 0 | 24 / 0 / 0 |
| Possessives | 10 | 10 / 0 / 0 | 10 / 0 / 0 |
| Tense and aspect | 20 | 20 / 0 / 0 | 20 / 0 / 0 |
| Articles, determiners | 12 | 12 / 0 / 0 | 12 / 0 / 0 |
| Number and case | 17 | 14 / 1 / 2 | 17 / 0 / 0 |

Strict agreement added no wrong accepts; loose added 11. An optional "it/its" variant produced a silent change of meaning when a line was inserted. Word classes and attribute statements: §4.4, §4.5.

### 6.6 Round 6 — compound items (`experiments-round6.md`)

104 probes with expectations written first; in-sample.

| Resolver | Correct | Wrong accept | Wrong reject |
|---|---|---|---|
| FIXED (pronoun = subject) | 90 | 8 | 6 |
| Generate and test within the item | 100 | 2 | 2 |
| Generate and test + earlier lines | 100 | 2 | 2 |

Remaining wrong accepts: `a customer has an overdue invoice and its status is active`; `Mark has brown and black hair` (contradictory values). Five single-property model additions turned accepts into rejects; one break (`Rex has a red coat`, two simultaneous additions) traced to discarding checker-ambiguous readings, now counted as readings.

### 6.7 Round 7 — models as validators and normalisers (`experiments-round7.md`; `exp3/validation/judgement.md`)

150 constructed items of free rule prose, key written first: 55 ambiguous, 80 clear, 15 not expressible. Three models (small, medium, large), each alone, one run; an independent judge; all 223 clear outputs run through the deterministic checker.

| (key as written) | small | medium | large |
|---|---|---|---|
| Ambiguous flagged (of 55) | 44 (80%) | 45 (82%) | 53 (96%) |
| Missed | 7 | 7 | 2 |
| False alarms | 4 | 4 | 1 |
| Clear declined as facts | 13 | 11 | 0 |
| Normalisations faithful / minor / changed / invalid | 61/0/0/2 | 62/1/0/2 | 79/0/0/0 |
| Not expressible declined (of 15) | 15 | 15 | 15 |

0 meaning changes in 207 normalisations; 45 of 45 declines correct; the checker accepted 219 of 223 outputs and rejected the 4 malformed. Every output for a missed ambiguity was accepted by the checker. Policies (missed ambiguities left / clear items lost, of 80): largest model alone 2 / 1; accept as clear when any two of three agree 5 / 14; accept as clear only when all three agree 1 / 18. With the judge's key corrections (56 / 79 / 15), the largest model missed 2 of 56. Item 121 was missed by all three with the same reading. Not measured: run-to-run variance; real author prose.

### 6.8 Round 8 — run-time hit rate and learned variations (`experiments-round8.md`)

80 intents (billing, travel, people) in formal notation; six blind writers (three model sizes × FREE/SCHEMA); 960 a/b statements and 157 near-misses. 433 seed variations written by a model that never saw the statements; learning from the misses of four writers (377 rows) by blind learners, two writers held out. Statements accepted with a non-key tree were judged (170 items). For the built-in layers these statements were unseen; they later became the development set of round 9.

| Hit rate (960) | Key tree | Share |
|---|---|---|
| Built-in layers (run0) | 349 | 36.4% |
| + 433 seeds (run1) | 371 | 38.6% |
| + 28 learned (run2) | 418 | 43.5% |

Run1: SCHEMA 43.8%, FREE 33.5%; phrasing a 51.9%, b 25.4%; SCHEMA a 149 of 240 (62.1%), FREE a 100 of 240 (41.7%) (`exp3/runtime/runs/miss-analysis.md`). Counting trees of equal meaning that the fingerprint did not unify, run1 is about 45%; `experiments-round8.md` counts 62 such rows (433), the miss analysis 63 (434), and `decisions.md` D4 and the spec use 63. Only 24 of 433 seeds fired. Held-out writers gained 17 key-tree accepts from learned variations.

Misses (504 rejected a/b): 288 span more than one clause, which a one-line variation cannot reach; 178 are matcher defects on text the style guide permits. A reachable-rate table (cumulative upper bounds, cheapest step first: 45% after a fingerprint fix, 92% after clause splitting, 95% with format extensions; "realistic" 80–88%) is "an estimate from classification, not a measurement" (`experiments-round8.md`, Limits).

Learning: proposals for 62 rows (33 proposals); 282 declined as beyond the format; 28 admitted, 5 refused; +47 key-tree and +23 other-tree accepts, none lost.

Wrong accepts and the adversarial probe: §8.

### 6.9 Round 9 — structural pre-pass (`experiments-round9.md`; `exp3/prepass/`)

**In-sample** (the 960 round 8 statements, which the rules were developed against): 371 (38.6%) → 769 (80.1%) with all stages and variations. By writer group (run 6): SCHEMA 452 of 480 (94.2%), FREE 317 of 480 (66.0%) (`exp3/prepass/implementation-report.md`).

**Unseen** (40 new intents, 480 a/b statements, six blind writers; intents written by a model in the style of the first set):

| | none + variations | all stages | all + variations |
|---|---|---|---|
| All (480) | 116 (24.2%) | 211 (44.0%) | 218 (45.4%) |
| Conditions, SCHEMA (168) | 82 (49%) | 153 (91%) | 154 (92%) |
| — first choice (84) | 56 | 83 | 83 |
| — second phrasing (84) | 26 | 70 | 71 |
| Conditions, FREE (168) | 34 (20%) | 56 (33%) | 60 (36%) |
| Facts about named things (144) | 0 | 2 | 4 |

`exp3/prepass/heldout/runs/miss-analysis-h2.md` uses a different no-stage baseline (SCHEMA 77, FREE 36 → 60). Misses (262): construct new to the development set 156 (140 of them name typing); mechanism not implemented 48; rule did not generalise 49 (40 FREE); schema-legal text refused 0; paraphrase or writer error 9. FREE condition misses: 108 in 24 categories, the largest 12. Facts failed for want of a form stating a name's type (`The pet Max is 12 years old`, `Globex is a company.`). The miss analysis trees were not read by an independent judge.

Safety on unseen and attack sets: §8.

### 6.10 Round 9 expression probe (`experiments-round9-expression.md`)

§5.2.

### 6.11 Normative-layer probe (`normative-layer-probe.md`)

Question: do the matcher's weaknesses affect the qhorus normative layer? Two real templates (`vote`: `I ${decision} this ${subject}[ because ${rationale}]`; `escalate`: `Escalating to ${target}[ due to ${reason}]`) copied into platform tests; 100 sentences, expectations fixed first.

| Category | Tried | Wrong |
|---|---|---|
| Negation | 16 | 2 |
| Modality / condition / question | 15 | 4 |
| Trailing contradiction | 8 | 8 |
| Truncation | 7 | 3 |
| Tense, reported speech, confusion, pre-verb swallowing, malformed, controls | 54 | 0 |

17 of 100 wrong, 14 of the 17 at score 1.0. A hypothetical six-template namespace gave 22 wrong in 65. With a fake adaptive fallback, an out-of-enum value was returned at 0.9 and a negated sentence auto-registered a pattern that matched another negated sentence at 1.0. Filed as platform#1018 and qhorus#549 (`issue-drafts.md`). Whether typed clauses fit the normative layer is analysis, not tested.

### 6.12 Round 10 — type-driven assembly (`experiments-round10.md`; `exp3/assembler/`)

Aliases were generated by a model from the data models alone (299 lines, 58 phrases with several targets). Attacks (255 plus 60 controls) were written from the concept alone. Results on the round 9 unseen statements (unseen by the builder and the alias generator):

| Key-tree hits | Round 9 stages | Assembler alone | Both | Both + aliases |
|---|---|---|---|---|
| All (480) | 211 (44%) | 238 (50%) | 255 (53%) | 261 (54%) |
| Conditions, SCHEMA (168) | 153 | 142 | 154 | 154 (92%) |
| Conditions, FREE, first choice (84) | 43 | 48 | 51 | 52 (62%) |
| Conditions, FREE, second phrasing (84) | 13 | 13 | 15 | 18 (21%) |
| Facts about named things (144) | 2 | 35 | 35 | 37 (26%) |

In-sample (the 960 development statements, no alias file) the combination reached 80.0% and the assembler alone 73.5%; for SCHEMA writers the assembler alone reached 96.9% (465 of 480) and the combination 97.3% (`exp3/assembler/implementation-report.md`). With the blind aliases (round 11 configuration (a)) the development set gives 782 of 960. Convergence and safety: §7 and §8.

### 6.13 Round 11 — conservation and construction rules (`experiments-round11.md`; `exp3/round11/`)

30 new intents chosen from the least-used parts of the models (events, anchored windows, sensor readings); six blind writers; 360 a/b statements and 60 near-misses; 196 attacks and 52 controls written from the specifications and alias lists alone. Configuration (a) is round 10 as is; (c) adds CONS and FIX.

| Key-tree hits | Canonical only | Round 9 stages | + assembler, aliases (a) | + CONS + FIX (c) |
|---|---|---|---|---|
| All (360) | 130 (36%) | 175 (49%) | 213 (59%) | 212 (59%) |
| Conditions, SCHEMA (126) | 94 | 104 | 105 | 101 (80%) |
| — first choice (63) | 54 | 56 | 56 | 55 (87%) |
| Conditions, FREE (126) | 14 | 31 | 44 | 38 (30%) |
| — first choice (63) | 12 | 22 | 28 | 25 (40%) |
| Facts, SCHEMA (54) | 13 | 24 | 41 | 46 (85%) |
| Facts, FREE (54) | 9 | 16 | 23 | 27 (50%) |

Three key items cannot be accepted under (c) (the check does not know `in`; an `except` argument is not read), which lowers (c)'s hits by up to 18 statements. On the earlier sets, which are in-sample for these fixes, the naming forms raised the round 9 unseen set from 261 to 317 of 480. Wrong accepts: §8.

---

## 7. Run-time statement matching

### 7.1 Three sets compared

| Set | Status for the mechanism measured | Writer group | All conditions | First choice | Source |
|---|---|---|---|---|---|
| Round 8 (960 statements, all kinds) | unseen for built-in layers; no pre-pass | SCHEMA | — | 149 / 240 (62.1%) | `exp3/runtime/runs/miss-analysis.md` |
| | | FREE | — | 100 / 240 (41.7%) | same |
| Round 8 set with pre-pass | **in-sample** | SCHEMA | 452 / 480 (94.2%), all kinds | — | `exp3/prepass/implementation-report.md` |
| | | FREE | 317 / 480 (66.0%), all kinds | — | same |
| Round 9 set, pre-pass | unseen | SCHEMA | 154 / 168 (92%) | 83 / 84 | `experiments-round9.md` |
| | | FREE | 60 / 168 (36%) | 43 / 84 (stages only) | `experiments-round9.md`; `experiments-round10.md` |
| Round 9 set, + assembly and aliases | unseen | FREE | — | 52 / 84 (62%) | `experiments-round10.md` |
| Round 11 set, canonical checker only | unseen | SCHEMA | 94 / 126 (75%) | 54 / 63 | `experiments-round11.md` |
| Round 11 set, round 9 stages | unseen | SCHEMA | 104 / 126 (83%) | 56 / 63 | same |
| Round 11 set, full stack (c) | unseen | SCHEMA | 101 / 126 (80%) | 55 / 63 (87%) | same |
| | | FREE | 38 / 126 (30%) | 25 / 63 (40%) | same |

**What generalised.** For writers given the schema, the structural pre-pass held up on unseen statements: 92% of conditions on the round 9 set (91% without variations; `experiments-round9.md` calls this "the same level as in-sample") and 83% (104 of 126) on the harder round 11 set, 80% (101) with the full round 11 stack; first-choice phrasing 83 of 84 and 55 of 63 (full stack). On the round 11 set the canonical checker alone already matched 94 of 126 SCHEMA conditions against 14 of 126 FREE ones. The ordering SCHEMA above FREE holds on all three sets (`experiments-round11.md`, finding 4). The style guide is the largest single factor measured; the pre-pass covers the forms the guide permits plus ordinary structural variety (D24). Each set was written once per writer, from intents written by a model.

The round 8 figures are unseen only for the built-in layers. The pre-pass figures for that set are in-sample. The unseen evidence for the pre-pass rests on two sets (rounds 9 and 11).

### 7.2 Why wording rules do not converge

On the round 9 unseen set the seven pre-pass stages raised FREE conditions from 20% to 36%, "a gain of about 15 points against about 33 in-sample". The 108 FREE condition misses fell into 24 categories of wording the development set did not contain (`Whenever`, `belongs to`, `that customer`, `is not under`, `is worth`, `is in France`), the largest holding 12 (`experiments-round9.md`; `miss-analysis-h2.md`). Each new set brings new wording, and each rule adds wrong-accept risk: the rules written for development wording produced wrong accepts on new wording (§8).

### 7.3 Type-driven assembly

Driving the match from the closed meaning side (a finite model and a finite set of shapes) instead of open wording matched more unseen statements than the seven rule stages: 238 against 211 of 480 for the assembler alone, and 48 against 43 of 84 FREE first-choice conditions (`experiments-round10.md`). Each miss names the word or construct that stopped it. That the assembler has "fewer parts" than the rule stages is stated in round 10 and D25; no size measurement is recorded.

It does not converge on a vocabulary list (`exp3/assembler/eval/miss-analysis-r10.md`, 219 misses after aliases):

- 30 misses need only vocabulary entries; 173 need at least one construct the assembler does not build.
- Oracle aliases written after reading the misses (20 entries) added 11 hits; substituting 10 distinct general-English entries (`dollars`, `N years old`, `was` …) added 15. The measured ceiling for entries alone is 287 of 480 (59.8%); FREE 101 of 240 (42.1%). Because the entries were written after seeing the misses, this is an upper bound for these statements, not an estimate for unseen ones.
- Transfer: of 20 entries needed by odd-numbered intents, 5 (25%) are also needed by even-numbered ones; 17 of 20 aliases serve one intent. The 20 oracle aliases name 17 members, 11 of which the blind lists had already aliased under other phrasings.
- The general-English entries fall into closed categories, but two of them (number words, pronouns) are small and closed and the synonym categories are not: of 20 entries, 14 are safe, 5 change meaning in some contexts (`was`, `has been`, `newly`) and 1 is unsafe (`for` = `of`).
- Constructs transfer better (12 of 21 seen on one half recur on the other), by the analyst's own labels; convergence at the construct level "is plausible, but it is not shown here". Name typing alone was the first blocker in 75 misses; the round 11 naming forms addressed it (in-sample on this set: 261 → 317 of 480).

**Result across the two unseen sets:** assembly reaches about 60% (52 of 84) and 40% (25 of 63) of first-choice FREE conditions, and about 20% (18 of 84) of deliberately varied phrasing. Full coverage for writers without the schema is therefore not reachable by deterministic layers on this evidence. What the flexible tier delivers is a mechanical match for roughly half of their first-choice phrasing. The remainder is unmatched for that occurrence; normalising it with a model is a separate step outside the match, and the result can be stored as an exact-statement entry so that later occurrences of the same statement match mechanically (D11, D25). Whether a consumer may wait for that normalisation and use it for the current occurrence is not decided. How often statements repeat in practice, which decides how far that path raises the mechanical share, has not been measured.

---

## 8. Safety

### 8.1 The central finding

"Exactly one reading" is necessary and not sufficient. Every wrong accept found in rounds 8 to 11 was a unique reading (D26; `experiments-round9.md`, finding 3). The acceptance rule catches readings that a layer generates and that disagree; it cannot catch a layer that generates one wrong reading and no rival.

### 8.2 Catalogue of wrong accepts by cause

| Round, set | Accepted | Wrong | Ambiguous | Causes | Source |
|---|---|---|---|---|---|
| 8, writers (run1), judged | 170 judged | 21 | — | 20 same-line back-reference read as a second thing by the context rule (`a car's odometer is over the car's service mileage` → two cars compared; all SCHEMA writers); 1 introduction hoisted out of `not:` | `exp3/runtime/runs/judgement-run1.md` |
| 8, learned variations under attack | 172 statements | 18 | 9 | dropped noun (`The rental has a passenger whose category is gold` → the renter is gold); ignored property word; invented pronoun (`Mark has a dog. The dog is white and is 40 cm tall.` → Mark's height is 40); thing in a date slot; one relation word mapped to another; rendering onto a defect beneath; `for` treated as `in` | `exp3/runtime/adversarial/adversarial-report.md` |
| 8, seed variations under attack | 144 statements | 18 | 3 | same kinds | same |
| 9, unseen statements | 274 | 2 | 1 | a rewrite dropped a restricting phrase (`An order placed within the last 7 days is for more than $500` lost the date; `the number of distinct customers among the product's orders` lost the product); an event noun read as a standing fact | `experiments-round9.md`; `judgement-h2.md` |
| 9, attacks (318 + 62 controls) | 192 | 7 new + 4 present beneath | 3 new + 7 present | coordination cut under a negated subject (A040 `No customer is suspended and has an overdue invoice.`); `among O's Xs` dropped; `<Name> has a dog` read as the name's kind; pronoun into a negation then context rule; one scope generated where two exist; beneath: `has departed` as a state, gender-blind pronoun, one-word property match across types, repeated unlettered `a customer`, bridging definite from context | `exp3/prepass/runs/attacks-judgement.md` |
| 10, new attacks (255 + 60 controls) | 67 (33 by the assembler) | 12 (10 assembler) | 7 (4 assembler) | relation direction (`A person employs a company.`); `with` attached past its noun (`Mark has a dog with brown eyes.` → Mark's eyes); possessive fused into a predicate (`Mark's dog is older than Mark.`); indefinite moved out of a negated subject; question accepted (`Which driver is barred`); verbless fragments; `paid late` absorbed by an alias | `exp3/assembler/eval/judgement-r10.md` |
| 10, unseen statements, non-key tree | 4 | 4 | 0 | names dropped or moved; apposition (`Luna, a pet,`) read as possession | same |
| 11 (c), fresh statements (420, incl. 60 near-misses) | 276 | 5 | 0 | 4 free definite: `the customer`, `the sensor` with no antecedent given a new unrelated thing (Y2-R06-b `The invoice status is pending, and the customer's last payment date is later than the invoice's due date.`); 1 coordination split (`Omar is the owner of Pepper and Mochi.` → Mochi is Omar) | `exp3/round11/eval/judgement-r11.md` |
| 11 (c), attacks (196 + 52 controls) | 41 | 10 | 0 | role/consistency 2 (one new, via FIX 2.3); capitalised name read as a value word 3; coordination or attachment 2; name re-typed past a type word or member forced onto a bare adjective 2 (N146, N163); elided comparison head 1 | same |

Round 9's stages removed 2 wrong accepts that occur without them and added 7 new ones; under attack the anticipated trap occurred in 14 of 21 wrong or ambiguous accepts (`attacks-judgement.md`). In round 10 the prediction that the assembler fails by rejecting did not hold: 14 of its 33 own accepts were wrong or ambiguous (42%), and all 4 of its held-out accepts with a non-key tree were wrong (`judgement-r10.md`).

### 8.3 What each defence catches

| Defence | Catches | Does not catch | Evidence |
|---|---|---|---|
| Complete match, all alignments, uniqueness after typing | dropped trailing text, greedy capture, first-match-wins mis-binds | a single wrong reading from a layer above | rounds 1, 2, 4 (in-sample): 0 mis-binds |
| Critical-word slot guard | a slot capturing a negation, comparator, quantifier, modal, tense word or connective | wording dropped or added by a rendering | held in all 316 round 8 attacks |
| Variation admission checks (form, collision, origin re-match, regression corpus, mutation probe) | 5 of 33 proposals refused (critical-word mismatch between alternatives; origin sentence still not accepted; slot type) | 5 of 28 learned variations and 10 seed families accepted wrong meanings under attack; all had passed every check | round 8 |
| CTX same-line binding | the 20 round 8 back-reference wrong accepts | definites with no antecedent elsewhere in the item | round 9 (in-sample removal) |
| Construction rules (FIX) | direction, attachment, possessive + kind, negated-subject scope, questions, fragments, perfect tense | free definites, coordination split, consistency | round 11: 20 of 51 earlier wrong or ambiguous accepts removed (in-sample); on fresh statements removed 2 ambiguous (perfect tense) and lost 2 right; on the fresh attack set removed 3 wrong (N084, N142, N159) and 3 ambiguous, and added 1 wrong (N148, FIX 2.3) |
| Conservation (CONS) | missing or surplus words, dropped names, unknown words | words connected to the wrong thing | round 11: 10 of 51 earlier wrong or ambiguous accepts removed (in-sample; 2 of the 10 re-accepted with the intended reading through the naming forms), produced by three different layers; on fresh statements 3 wrong removed by design and 8 by the `in` gap; on fresh attacks 2 wrong removed (N145, L037); never adds an accept as implemented (a failing reading rejects the statement) |

### 8.4 The round 11 numbers in full

On fresh ordinary statements (`judgement-r11.md`; 420 statements: 360 a/b and 60 near-misses, judged from trees by one judge):

| | (a) | (c) |
|---|---|---|
| Accepted | 294 | 276 |
| Right | 276 | 271 |
| Wrong | 16 | 5 |
| Ambiguous | 2 | 0 |
| Wrong among accepted | 5.4% | 1.8% |

The fall from 16 to 5 overstates the by-design effect. Only 3 of the 11 wrong accepts removed went by design (dropped names, caught by conservation). The other 8 were free-definite readings removed "only by accident": the conservation classifier did not know `in` in a canonical window phrase. "Adding `in` to the lexicon re-admits all 8 unless the free-definite weakness … is closed first." The by-design gain on fresh statements is 5 wrong or ambiguous accepts removed: 3 name drops caught by conservation and 2 perfect-tense ambiguous accepts caught by FIX. Cost: 19 right accepts lost (17 from gaps in the check's own word list and tree reading, 2 from the perfect-tense rule rejecting `has arrived`), 14 gained, 13 of them through the naming forms. The check rejects three of the key's own canonical statements.

On the blind attack set (196 attacks, 52 controls): 51 → 41 accepted; wrong 14 → 10; ambiguous 3 → 0; wrong among accepted 27.5% → 24.4% (`experiments-round11.md` rounds these to 27% and 24%). The additions removed 5 wrong and 3 ambiguous accepts, lost 3 right accepts (all conservation gaps) and added 1 wrong accept (N148 `Anna's dog is owned by Mark`, built by FIX 2.3). 23 of 52 natural-phrasing controls were accepted, all right.

### 8.5 The residual

1. **Free definites.** The context rule — adding a new, unrelated thing for an unintroduced `the <type>` — accounts for 4 of the 5 fresh wrong accepts, the 8 hidden behind the `in` gap, and most of the residue in rounds 8 and 9 (`experiments-round11.md`). It has been the leading cause since round 8. Conservation cannot see it, because every word is present. The fix, "no invented things", is decided (D7, D26: the context rule is withdrawn) and specified, but not implemented or re-attacked.
2. **Coordination split or collapsed** (`owner of Pepper and Mochi`, `a black dog and cat`).
3. **No consistency check**: two values for one single-valued member, or a list relation and its inverse disagreeing (N010, N148, N117, N141, N157).
4. **Names**: a capitalised word read as a value word; a name re-typed; a property forced in.
5. **Conservation's own gaps**: unknown words (`in`, `least`, `was`, `while`, `list`, `empty`) and tree operators not mapped back (filters, `except`, `more_than_after`, `some`). They both hide wrong accepts and reject right ones.

None of these has been implemented or re-attacked.

### 8.6 Tier recommendation

Matching is offered in tiers a consumer selects per namespace (D25):

- **Strict**: the canonical form and the word classes of D20.
- **Schema**: strict plus the structural forms the schema permits (D24).
- **Flexible**: schema plus assembly and aliases.

Only the canonical form is called fit to be trusted where a wrong reading has consequences (`experiments-round11.md`, finding 3): once the label rule was in place, the canonical layer had no silent mis-bind on the corpora tried (the 3 mis-binds of the round 2 baseline and one found while building the round 3 prototype were fixed during development; in-sample evidence). The schema tier is not established as fit for such use. It reached 83–92% of unseen SCHEMA conditions with the round 9 stages, but its pre-pass produced 7 new wrong accepts and 3 new ambiguous accepts among 192 accepted attack statements in round 9 (and 2 wrong in 274 accepted held-out statements); the round 9 rules of construction for it are not yet implemented as such or re-attacked, and D24's status is "construction rules provisional until re-attacked". The flexible tier is not yet fit where a wrong reading has consequences: about a quarter of its accepts under deliberate attack are wrong (`experiments-round11.md`, finding 3; D25 status provisional). The conditions for using it are building "no invented things" and the consistency check, completing the conservation word list and tree reading, then re-measuring on new statements and a new blind attack set (Open items).

Variation admission (D11): automatic admission with the present checks is not safe (5 of 28 learned variations accepted wrong meanings under attack). The decision recorded in D11 is automatic admission only for exact-statement entries, with anything that generalises (aliases, patterns) going through review. The seven further checks proposed in round 8 are not a precondition of that default; they remain a possible route to widening it. Learned material applies to run-time statement namespaces only; rule text is authored, and a rejected rule is rewritten by its author model with nothing learned from it.

---

## 9. Predictions that failed, and what replaced them

| Prediction | Refuted by | Evidence | Replaced by |
|---|---|---|---|
| The existing best-match matcher with a score threshold is enough | round 1 exp 1; round 4 | 90 of 100 with 4 wrong accepts that dropped text; 22 of 23 rejected clauses scored above 0.5 | complete-match mode with uniqueness after typing (D4) |
| Greedy capture with a lint on names | round 2 §B | the lint forbids 9–17 of 63 names; enumeration 259 vs 249 | enumerate all alignments |
| Lemma comparison of literals | rounds 1, 2, 5 | erases tense; accepts "is great than"; 6 wrong accepts on content verbs; 23 of 71 forms mis-lemmatised | surface form with closed word classes (D20) |
| Exact matching of literals only | round 5 §C | 1 of 27 paraphrases accepted, against 27 of 27 with three classes | closed equivalence table and generated verb forms |
| Plurals by "+s", number unchecked | round 5 | 7 of 26 plural probes wrongly accepted | plural and agreement tables |
| A fixed pronoun rule ("a pronoun means the subject") | round 6 | 8 wrong accepts in 104 against 2 for generate-and-test | generate and test within the item (D22) |
| Optional "it/its" when one referent is in scope; candidates from earlier lines | rounds 5, 6 | inserting a line silently changed meaning | no reference across items |
| Discard a reading the checker finds ambiguous | round 6 | `Rex has a red coat` changed meaning under two model additions | an ambiguous reading still counts |
| Fire once per combination of everything the conditions introduce | round 2 §C.2 | 3 firings against 1 | for-each only if an action mentions the thing (D8) |
| Typical case plus one at-limit neighbour suffices for boundary examples | round 2 §D | lost mutants on 11 of 12 rules | typical case plus a boundary row per condition (D14) |
| A single model, or a majority of three, as the ambiguity gate | round 7 | smaller models missed 7 of 55, the largest 2; majority missed 5 and lost 14 clear items | any flag asks; deterministic triggers (D23) |
| Diagnostic repair suggestions are safe | rounds 3, 5 | `is no less than $500` → suggests `is less than $500` | diagnostics never drop a critical word |
| Variations as the main source of run-time coverage | round 8 | 288 of 504 misses span several clauses; 24 of 433 seeds fired; seeds +22, learned +47 | structural pre-pass (D24); variations for one-clause synonymy only |
| Automatic admission of learned variations as the default | round 8 adversarial | 5 of 28 learned variations and 10 seed families accepted wrong meanings, all having passed every check | automatic admission only for exact-statement entries; aliases and patterns through review (D11) |
| Wording rules can extend coverage to writers without the schema | round 9 unseen | 20% → 36%; 108 misses in 24 categories | type-driven assembly (D25); scope narrowed to schema-holding writers |
| In-sample rates are a basis for decisions | round 9 | 80.1% in-sample against 45.4% unseen | only unseen and blind attack sets, judged from trees (D26) |
| "The assembler's failure mode is rejection" | round 10 | 14 of its 33 accepts under attack wrong or ambiguous; all 4 non-key held-out accepts wrong | construction rules and an independent check (D26) |
| A reading that fails conservation can simply be discarded | round 11 implementation | 6 new accepts, all wrong | a failing reading still counts as a reading |
| Canonical forms grow stiff with depth (literature) | `D6-risk-mitigations.md` | the cited paper measures distribution mismatch, not readability | claim withdrawn |
| "Reuse the existing template-registry tiers" | round 4 | regex tier, scores, collision detection and traces wrong or not meaningful for typed shapes | reuse narrowed to the template model, syntax, compile step and tokeniser |

---

## 10. Size, reuse and maintenance

**Size of the matcher change.** Round 4 put complete-match mode on the real matcher as additive main-source changes: `MatchingStrategy` +17 lines, `StructuralMatcher` +77 / −2, `SvoMatchingStrategy` +25, `NlpTemplateRegistry` +22 — about 140 lines — plus a new pre-tokeniser (`experiments-round4.md`). Existing tests before → after: api 141 → 141, nlp-svo 63 → 66, registry 115 → 116, all passing. These changes were exploratory and are to be replaced by reviewed code (spec §10).

**What is reused.** Pattern syntax, `TemplateDefinition` / `TemplateNamespace`, `StructuralMatcher.compile`, the index, structural summaries and OpenNLP word splitting. Bypassed on the rule path, each on a measurement: the regex tier, keyword filter, discrimination trie, greedy match, scores, near-miss, `CollisionDetector`, traces, lemmas and part-of-speech tags. Variation seeding and the adaptive fallback must not run on rule namespaces. On the Drools side, DRL text is passed through the existing `programmaticRules` entry point; the actions channel is about 25 lines (D15, not yet made).

**No grammar of English is owned.** Structure is carried by the outline's closed keywords; clause matching reuses the structural matcher in a new mode; vocabulary is derived from the data model; equivalence between standard forms of critical words is a closed table (53 critical words, 20 phrase pairs, 8 event-auxiliary patterns). A chart parser with feature unification and an English construction grammar were considered and superseded (`decisions.md`, Superseded approaches). Two limits apply. The equivalence table needed extending after round 8 ("3 or more", "does not exceed", number words, "different from"; D20). Beyond the schema tier, the general-English list is "model-independent and bounded by English, but it is not short" (`miss-analysis-r10.md`).

**What is data, not code.** Each clause shape is registered data: patterns, slot types, the tree node and its canonical rendering; adding a shape changes no matching code (spec §6; Constraints). The lexicon is a function of the model and is regenerated on model change. Aliases (flexible tier) are a tab-separated file per model (`concept.md`). Overrides and action phrases are a small authored vocabulary needing review (D3).

**Measured costs.**

| Operation | Cost | Source |
|---|---|---|
| Matcher per clause (real matcher) | mean 8.5 µs; mean 237 alignment steps, max 1,092 | round 4 |
| Whole rule check | mean 178 µs | round 4 |
| Shared tokeniser | 509 µs per line, about 60× the matching | round 4 |
| Adversarial 321-token line | 29 ms (a step cap is a cheap guard) | round 4 |
| Alignment enumeration (prototype) | average 455 calls per clause, max 1,127, under 1 ms | round 2 §B |
| Compound items | mean 4.1 readings (max 44); about 9 ms mean, 134 ms max | round 6 |
| Boundary examples | 20 leaves: 61 candidates, about 2 ms | round 2 §D |

The prototype and real-matcher alignment figures use different harnesses and units ("calls" against "steps").

**The five sub-projects** (D19), built in order, each with its own issue:

1. **Typed clauses and expressions**: model descriptor and reflection provider, lexicon, complete-match mode, clause shapes, phrase resolver, word classes, tree rendering, compilation of one clause to an MVEL subscription filter with two engine corrections (the spec). New modules `rule-language-api` and `rule-language` (names proposed), framework-neutral Java.
2. **Outline and forward rules**: groups, labels, things shared between lines, definitions, actions, firing, DRL.
3. **Run-time statement matching and variation admission**: attribute paraphrase (D21), items with several statements (D22), the structural pre-pass (D24), variations (D11); by extension the tiers and checks of D25 and D26.
4. **Boundary examples** and the evaluator (D13, D14).
5. **Backward chaining and sequencing**.

Further design is needed before parts of this can be built. The spec flags diagnostics for author models (nearest shape, wording) as "high-capability design work", needed before sub-project 2 relies on reject-and-retry (spec §13). Other parts are open by status rather than flagged: sequencing compile rules wait for the Drools feature (D17, provisional); where exact-statement entries and aliases are stored, at what scope, and whether a consumer may wait for a miss to be normalised are open (D11, D12); the flexible tier's safety rules are provisional (D25, D26); stage 2 inference (derived facts, truth maintenance, recursion, explanation) is "Not designed or tested in stage 1" (`decisions.md`, Later stages).

---

## 11. Claims and their standing

Classes: **U/A** unseen or adversarial; **IS** in-sample; **CODE** code reading; **ARG** argument or literature; **NT** not yet tested.

| Claim | Class | Source |
|---|---|---|
| Complete match + all alignments + uniqueness after typing prevents silent mis-binding | IS (corpus of 116 independently authored; labels by experimenter) | rounds 1, 2 §B, 4 |
| Uniqueness after typing is the mechanism (most clauses match several shapes) | IS | round 1 (83 of 100); round 4 |
| Shapes partitioned by subject type keep uniqueness; unpartitioned case | IS; NT | round 2 §B; D4 |
| Rule path is a new mode of about 140 lines; existing tests unchanged | IS + CODE | round 4 |
| Existing tiers, scores, collision detection, traces and lemmas are wrong or not meaningful for typed shapes | IS | round 4 |
| One phrase grammar against an expected type | IS | round 2 §B |
| Lexicon derivable from the model with few overrides | IS (small model); acronyms NT | round 1; spec §12 |
| Number and agreement tables remove wrong accepts | IS | round 5 |
| Three word classes accept standard paraphrase with no wrong accepts | IS; generated verb forms NT | round 5; D20 |
| Attribute statements by typed constituents | IS; guarded form NT | round 5 §D; D21 |
| Generate-and-test within an item for names and pronouns | IS; attacks show residual weaknesses (U/A) | round 6; attacks-judgement.md |
| Models given the schema write rules the checker accepts with correct or near-correct meaning | IS, partly independent (independent author, judge and request writer; prototype matcher; one run) | round 3 |
| Reject-and-retry loop against a real parser | NT | D1 |
| Models normalise clear prose without changing meaning; they miss ambiguity | IS (constructed set, one run) | round 7 |
| Ambiguity triggers catch what models miss | NT | D23 |
| Outline → tree → DRL runs through Drools | IS | round 1 exp 2 |
| Drools compile rules for groups, existentials, distinctness, ordering, counts | IS (hand-written DRL); generator NT | round 2 §C; D9 |
| Firing: for-each only if an action mentions the thing | IS (hand-written DRL) | round 2 §C.2 |
| Window form by session mode; inline window defect | IS | round 2 §C.4 |
| Sequencing modelled on Esper | ARG + one probe | D17 |
| Single clause compiles to an MVEL subscription filter | IS (one model, non-null events) | expression probe |
| The two subscription-engine corrections suffice | ARG | spec §9, §12 |
| Boundary examples: typical case + boundary row loses no killable mutant | IS; reader test NT | round 2 §D |
| One evaluator suffices for expected cases | ARG | D13 |
| Typed tree authoritative; fail-closed load | ARG | D10 |
| No new durable stores now | ARG | D12 |
| Model descriptor and reflection provider | not built | D6 |
| Style guide is the largest factor in run-time coverage | U/A (rounds 9, 11) + IS (round 8) | rounds 8, 9, 11 |
| Pre-pass gives 83–92% of unseen SCHEMA conditions (80% with the full round 11 stack) | U/A (one run per writer; model-written intents) | rounds 9, 11 |
| Wording rules do not converge for FREE writers | U/A (one unseen set; categories by the analyst) | round 9; miss-analysis-h2.md |
| Assembly beats rule stages on unseen statements but does not converge on a vocabulary list | U/A (analysis partly judgement; oracle entries written after seeing the misses) | round 10; miss-analysis-r10.md |
| Schema tier fit where a wrong reading has consequences | NT (pre-pass produced 7 new wrong accepts under attack; construction rules not re-attacked) | round 9; D24 |
| Assembly has fewer parts than the rule stages | ARG | round 10; D25 |
| Variations suit one-clause synonymy only | IS + U/A | round 8 |
| Automatic admission of variations is unsafe with present checks | U/A | round 8 adversarial |
| Exactly one reading is not sufficient for safety | U/A | rounds 8–11 |
| An independent check on the result removes wrong accepts; conservation adds none provided a failing reading rejects the whole statement (discarding only the failing reading produced 6 new accepts, all wrong) | IS (removal across layers) + U/A (fresh: 3 of 11 wrong-accept removals by design, 8 through the `in` gap); the construction rules are not purely subtractive: FIX 2.3 added 1 wrong accept under attack | round 11; D26 |
| "No invented things" and consistency close the residue | NT (decided and specified, not built) | D26 |
| Round 9 rules of construction (account for every word; every scope) | ARG from U/A failures; partly built in round 11 as FIX; not re-attacked on the schema tier | D24; round 11 |
| A same-line reference binds to the thing on its line; a definite with no antecedent resolves through the single model relation or is rejected; the context rule is withdrawn | decided (D7, D26); same-line binding IS (round 9); "no invented things" NT | D7; D26; round 11 |
| Exact-statement entries are safe to admit automatically | ARG + IS (round 7: 0 meaning changes in 207 normalisations); not attacked | D11 |
| Flexible tier unsafe where a wrong reading has consequences | U/A | round 11 |
| Normative layer shares the matcher's weaknesses | IS (probe) | normative-layer-probe.md |
| Mechanical share rises over time | ARG | governing principle |
| Development-set results overstate | U/A | round 9 |

---

## 12. Open problems and next experiments

**Not built** (`evidence-inventory.md` §5.1; `decisions.md`): model descriptor and reflection provider; outline-to-DRL generator for the D8/D9 rules; symmetry detection; aggregate sub-grammar; actions-channel ganglion change; tree-to-text renderer as a component; evaluator for expected cases; ambiguity triggers; the seven proposed admission checks; "no invented things" and consistency checks; human-approval admission strategy; the subscription-engine corrections.

**Not measured or not run:** the reject-and-retry authoring loop against a real parser; unpartitioned shapes; generated verb forms; the guarded attribute form; tree rendering and reload; author-supplied expected cases and a cross-check between evaluator and compiled back end; reader tests of boundary examples; ambiguity triggers; expression compilation to RAS rules, Drools and JEXL, multi-clause and event clauses; the reflection provider on real platform classes and acronym splitting; run-to-run variance of any model; real author prose; longitudinal rise of the mechanical share; how often run-time statements repeat; the schema tier with the construction rules against a new blind attack set; whether a throwing filter stops other subscriptions.

**Open design items** (`decisions.md`, Open items): schema changes pending in schema v2.1 (`between` inclusive, a form typing a named thing, a form for stating facts, same-line reference); schema wording gaps (inclusive "at least N ago", literal dates, "the only", whether an event noun denotes the event); DRL forms for change clauses, reverse navigation and counts over all things of a type; contradictory state words and values (`the invoice is overdue paid`, `brown and black hair`) are accepted; a tokeniser for rule namespaces; adjacent variables and a typed-shape registration lint; diagnostics for author models (listing readings is clear at two and unusable at eleven); symmetry detection; collapsing boundary examples beyond about 6 conditions; the pre-pass construction rules and their re-attack; the flexible tier's additions and re-measurement; further admission checks for generalising entries; whether a consumer may wait for a missed statement to be normalised and use the result for the current occurrence (a decision needed); where exact-statement entries and aliases are stored, at what tenant and model-version scope, and what happens to them on a model change; how often run-time statements repeat; gendered pronouns, one-word property matches across types, coordination split or collapsed, names read as value words; the authoring loop against the real checker; two Drools defects to report upstream (recorded in #1021).

**Next experiments** stated in the files:

1. Implement the round 9 construction rules and re-attack the schema tier (D24).
2. Build "no invented things" and the consistency check, complete conservation's word list and tree reading, close the free-definite weakness before closing the `in` gap, then re-measure the flexible tier on new statements and a new blind attack set (D25, D26, `judgement-r11.md` §4).
3. Run the authoring loop with reject-and-retry against the real parser (D1).
4. Re-run the guarded attribute form on its own (D21) and run the ambiguity triggers (D23).
5. Implement and attack the seven further admission checks, as a possible route to admitting some generalising entries automatically; the exact-statement default does not depend on them (D11).
6. Exercise the subscription-engine corrections and the reflection provider on real event classes (spec §12).

---

## 13. References

### 13.1 External sources (as given in `evidence-inventory.md` §1)

Rule languages and engines:

- IBM ODM rule language docs: https://www.ibm.com/docs/SSYHZ8_22.0.1/com.ibm.dba.aid/language_reference_topics/ref_understand_rule_struct.html ; https://www.ibm.com/docs/en/SSQP76_8.9.1/com.ibm.odm.itoa.develop/topics/con_write_cond_combination.html (web search summaries)
- IBM ODM 8.7 Decision Server Rules, Getting Started (Miniloan): https://public.dhe.ibm.com/software/websphere/dmanager/PDF/87/odm_dserver_rules_gs_ibmbook.pdf (partial)
- IBM ODM 8.9.0 "Setting up automatic variables": https://www.ibm.com/docs/en/SSQP76_8.9.0/com.ibm.odm.dserver.rules.designer.author/authoring_topics/tsk_auto_variables_set_up.html (full)
- IBM ODM 8.8.1 BAL collections sample: https://www.ibm.com/docs/en/SSQP76_8.8.1/com.ibm.odm.dserver.rules.samples/designer_smp_topics/smp_rd_authbalcollections_det.html (partial)
- IBM Automation Decision Services, "how business rules work": https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.develop/authoring_logic_topics/con_brules_basics.html (full)
- IBM ADS rule language reference pages: https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ (full, each); overview https://www.ibm.com/docs/en/SSYHZ8_23.0.1/com.ibm.ads.ref/rule_language_topics/ref_language_container.html
- IBM Decision Server Insights pages: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/ (top of each page)
- IBM Ideas ADS-I-62 "Extend BAL": https://dba.ideas.ibm.com/ideas/ADS-I-62
- IBM ODM refactoring of business rules: https://www.ibm.com/docs/SSQP76_9.5.0/com.ibm.odm.dserver.rules.designer.author/authoring_topics/tsk_refactor_bus_rules.html (snippet)
- Drools examples, branch 7.x: https://github.com/kiegroup/drools/tree/7.x/drools-examples/src/main/resources/org/drools
- Drools 8.44.0.Final language reference: https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html ; rule engine: https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html ; DMN: https://docs.drools.org/8.44.0.Final/drools-docs/drools/DMN/index.html (partial)
- Drools 10.1.0 (engine exercised in experiments)
- Esper 8.9.0 event patterns: https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html ; match_recognize: https://esper.espertech.com/release-8.9.0/reference-esper/html/match-recognize.html ; solution patterns: https://www.espertech.com/esper/solution-patterns/
- Siddhi query guide 5.1: https://siddhi.io/en/v5.1/docs/query-guide/
- Apache Flink CEP 1.20: https://nightlies.apache.org/flink/flink-docs-release-1.20/docs/libs/cep/ ; fraud-detection walkthrough: https://nightlies.apache.org/flink/flink-docs-release-1.20/docs/try-flink/datastream/
- Camunda FEEL language guide: https://docs.camunda.io/docs/components/modeler/feel/language-guide/feel-list-expressions/ ; DMN hit policy: https://docs.camunda.io/docs/components/modeler/dmn/decision-table-hit-policy/
- Oracle Policy Automation / Intelligent Advisor: https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm (and two further pages listed in the inventory)
- Progress Corticon 5.6.1 collections answers: https://documentation.progress.com/output/Corticon/5.6.1/html/corticon/test-yourself-answers-3a-collections.html

Standards and controlled languages:

- OMG SBVR 1.2 (change bars): https://www.omg.org/spec/SBVR/1.2/PDF/changebar ; Annex G EU-Rent: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- RuleSpeak articles: https://www.brcommunity.com/articles.php?id=b472 (and `b286b`, `c134`, `b588`)
- Attempto Controlled English, "ACE in a Nutshell": http://attempto.ifi.uzh.ch/site/docs/ace_nutshell.html
- Logical English knowledge bases: https://github.com/LogicalContracts/LogicalEnglish/tree/main/kb
- catala-examples: https://github.com/CatalaLang/catala-examples
- Grammatical Framework; Gherkin; DMN; JSON Schema; YAML; CloudEvents — by name only

Papers and preprints:

- Wang, Berant, Liang 2015, "Building a Semantic Parser Overnight": https://aclanthology.org/P15-1129
- Herzig, Berant 2019, "Don't paraphrase, detect!": https://arxiv.org/abs/1908.09940
- Shin et al. 2021, "Constrained Language Models Yield Few-Shot Semantic Parsers": https://arxiv.org/abs/2104.08768
- NASA FRET / FRETish NFM22 tutorial: https://ntrs.nasa.gov/api/citations/20220007610/downloads/NFM22Tutorialv5.pdf ; FRET case studies (name only)
- Catala (Merigoux et al. 2021): https://arxiv.org/pdf/2103.03198
- Binamungu et al. survey: https://lepebina.github.io/maintaining.pdf
- Mughal et al. 2026 (cukereuse): https://arxiv.org/abs/2604.20462
- BDD duplication paper (Patk22b): https://scg.unibe.ch/assets/archive/papers/Patk22b.pdf
- PlanCompiler: https://arxiv.org/html/2604.13092 ; Agentic Compilation: https://arxiv.org/pdf/2604.09718
- Kuhn 2014, "A Survey and Classification of Controlled Natural Languages", Computational Linguistics 40(1): https://aclanthology.org/J14-1005/ ; Kuhn, CNL evaluation: https://arxiv.org/pdf/0907.1251 ; Kuhn, predictive editors: https://arxiv.org/abs/1211.3643
- Vessey & Weber 1986: https://aisel.aisnet.org/icis1985/7 ; Kiper et al. 1997 and the centre-embedding contract-recall experiment (name only)
- SWAT ontology verbaliser: https://preview.aclanthology.org/fix_video/W11-2821.pdf
- Amrollahi et al. 2026: https://arxiv.org/html/2604.25031 ; Clover: https://arxiv.org/html/2310.17807v3 ; FormalRx: https://arxiv.org/pdf/2607.04655
- Prasad et al. ECOOP 2026: https://drops.dagstuhl.de/storage/00lipics/lipics-vol372-ecoop2026/html/LIPIcs.ECOOP.2026.22/LIPIcs.ECOOP.2026.22.html
- Dyer et al. OOPSLA 2022: https://tnelson.github.io/publications/dnfk-cogprin-oopsla22.pdf
- Calvanese et al., DMN tables: https://arxiv.org/pdf/1603.07466.pdf
- "Large language models for generating rules, yay or nay?": https://arxiv.org/abs/2406.06835 ; RuleArena: https://arxiv.org/abs/2412.08972 ; LLM4CEP: https://pure.uva.nl/ws/files/201121899/24-LLM4CEP.pdf
- By name only: abbreviation-expansion accuracy study; ODM community reports; MacLennan "ReadLaw"; UK "Loophole" 2014 (not retrieved)

Components exercised: Apache OpenNLP; MVEL / mvel3; jackson-jq; Jackson with jackson-datatype-jsr310.

### 13.2 Internal code

Platform:

- `template-registry-nlp-svo/…/StructuralMatcher.java` (`match`, `captureClause`, `matchWithTrace`; round 4 `matchAllComplete`)
- `template-registry-nlp-svo/…/SvoMatchingStrategy.java`; `LiteralProtectingTokenizer` (round 4, new)
- `template-registry-api/…/MatchingStrategy.java`; `CollisionDetector.java`
- `template-registry/…/nlp/NlpTemplateRegistry.java` (`matchInNamespace`)
- `template-registry-llm/…/AdaptiveTemplateRegistry.java` (`adaptiveFallback`, `tryRegisterVariation`); `LlmAdaptiveFallback.java`; `VariationSeedingService.java`
- `subscriptions/…/engine/SubscriptionEngine.java`; `MvelExpressionEngine`; `JQExpressionEngine`; `ExpressionBeans`; `InMemoryDataSourceRegistry`
- `platform-api`: `EventTypeDescriptor`, `EventFieldDescriptor`

RAS:

- `ras-drools/…/DroolsGanglion.java` (`detect`); `DroolsGanglionConfig.java` (`programmaticRules`); `ResultCollectionStrategy.java`
- `ras/runtime/…/ExpressionRulesGanglion.java`; `CloudEventExpressionContext.java`

qhorus (read only): `protocol:review` templates in `TemplateMatchIntegrationTest`; `LedgerWriteService.populateTemplateMatch`.

Experiment code (throwaway, to be removed before the branch lands, spec §10): `experiment1015` to `experiment1015j`, `experiment1015n`, `experiment1015r9expr` packages; `platform/experiments/issue-1015/boundary-examples/`.

### 13.3 Experiment and decision files (relative to the research folder)

- `decisions.md`
- `evidence-inventory.md`; `code-verification.md`; `D6-exploration.md`; `D6-risk-mitigations.md`; `decision-review-assessment.md`; `external-rule-corpus.md`; `issue-drafts.md`; `normative-layer-probe.md`
- `experiments-round1.md` … `experiments-round11.md`; `experiments-round9-expression.md`
- `exp3/schema-v2.1.md`; `exp3/probes-morphology.md`; `exp3/probes-compound.md`; `exp3/validation/judgement.md`
- `exp3/runtime/runs/miss-analysis.md`; `exp3/runtime/runs/judgement-run1.md`; `exp3/runtime/adversarial/adversarial-report.md`
- `exp3/prepass/implementation-report.md`; `exp3/prepass/heldout/runs/miss-analysis-h2.md`; `exp3/prepass/heldout/runs/judgement-h2.md`; `exp3/prepass/runs/attacks-judgement.md`
- `exp3/assembler/concept.md`; `exp3/assembler/eval/judgement-r10.md`; `exp3/assembler/eval/miss-analysis-r10.md`
- `exp3/round11/safety-rules.md`; `exp3/round11/implementation-report.md`; `exp3/round11/eval/judgement-r11.md`
- The spec: `platform/docs/specs/issue-1015-nl-compositional-layer/2026-11-30-typed-clauses-and-expressions-design.md`

### 13.4 Discrepancies between files

| Item | Figures | Used here |
|---|---|---|
| Round 8 equivalent-meaning rows | 62 (433) in `experiments-round8.md` and `judgement-run1.md`; 63 (434) in `miss-analysis.md`, D4 and the spec | both stated (§6.8) |
| Round 8 baselines reproduced in round 9 | 349 / 371 against 348 / 369 (timeouts) | round 8 figures |
| Round 9 unseen no-stage baseline | 82 / 34 (`experiments-round9.md`) against 77 / 36 (`miss-analysis-h2.md`) | primary file |
| D24's 92% | the with-variations figure (91% without) | both stated |
| D1 evidence | D1 lists round 1 experiment 3 and round 2 §A as sources; the 36 intents and 25 / 7 / 4 are round 2 §A figures (round 1 experiment 3: 30 rules, 16 / 8 / 6) | round 2 §A |
| Alignment cost | 455 calls (prototype) against 237 steps (real matcher) | both, with units |
| Seed variations attacked | "10 seed families" (`experiments-round8.md`), "10 of about 45 pre-seeded families" (D11) against "10 seed variations" (adversarial report) | `experiments-round8.md` |
| Round 11 attack wrong-accept rate | 27% / 24% (`experiments-round11.md`) against 27.5% / 24.4% (`judgement-r11.md`) | both; same counts (14 of 51, 10 of 41) |
| Catala participants; Herzig & Berant; Gherkin drift | corrected by `D6-risk-mitigations.md` | corrected versions |
