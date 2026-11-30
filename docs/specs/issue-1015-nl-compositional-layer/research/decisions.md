# Decisions — issue-1015-nl-compositional-layer

A structured, schema-like English for business rules (forward rules, backward-chaining definitions, event sequences). Language models write it, people read it, and it is compiled deterministically to Drools and to expressions, with no model at run time. This log records what has been agreed and what has been tested. Each decision states its evidence. Files named under **Sources** without a path are in `explorations/`.

## D1: Authoring contract — strict, model-authored text

**Choice:** The language is a controlled natural language with a deterministic parser. Text written by a language model against a published schema (outline keywords, clause shapes, the lexicon for the target model) is the design centre. Ambiguous or unparseable input is rejected with a diagnostic and rewritten by the author model. It is never resolved by guessing. Readers are people; writers are models.
**Alternatives:**
- Tolerant inference over free prose (learned composition, guessed coreference) — one accepted text could then have more than one meaning, or change meaning as learned state changes.
- Direct human editing as a supported authoring path, with the model-authored premise dropped — rejected. No authoring aid or tolerance is designed for human writers, and the design does not depend on one.
**Rationale:** Readable text with mechanical execution underneath holds only if every accepted text has exactly one meaning. A model author can be given the schema and can rephrase after a rejection, so robustness comes from the generate, parse, reject, regenerate loop and not from parser tolerance.
**Trade-offs:** No guided editor and no free-text path. The authoring schema is a published artefact that must be generated from the keyword set, the clause shapes and the lexicon. Diagnostics must be good enough to drive a rewrite; today they are weak (Open items).
**Sources:** casehubio/platform#1015; exp3/schema-v1.md (prototype schema); experiments-round1.md (experiment 3); experiments-round2.md §A
**Evidence:** Partly confirmed by experiment. A smaller model wrote 36 intents from schema v1 alone on the first attempt (25 expressed, 7 partial, 4 stretched, self-assessed). Round 8: writers given the schema matched mechanically on 62% of first-choice phrasings against 42% without it. The reject-and-retry loop against a real parser has not been run.
**Amended by:** D20 to D22 (what "minor variation" means inside a clause and an item), D23 (the authoring pipeline), D24 (text arriving at run time).
**Status:** captured

## D2: Surface form — outline outside, one flat clause per line inside

**Choice:** Three layers.
1. An outline with a small closed keyword set and indentation carries composition, nesting, scope and sequencing. It is parsed line by line. Keywords: `Rule:`, `When all of the following hold:`, `then:`, the groups `all of:`, `any of:`, `none of:`, `exactly one of:`, `at least N of:`, `not all of:`, the single-clause `not:`, `Definition: … if …`, and the sequence keywords of D17.
2. Each outline line is exactly one flat clause in schema-like English, matched against registered clause shapes (D4). A clause contains no "and", "or", "if", "unless" or relative clause; groups and extra lines are used instead.
3. Noun phrases inside a clause are resolved against a lexicon derived from the data model (D3, D5).

Only minor variations of the same clause are accepted (listed alternate patterns, optional words, lexicon synonyms). Overall structure must match. Readers see the canonical outline rendered from the stored tree (D10), with boundary examples (D14). There is no fluent-prose rendering layer.
**Alternatives:**
- A chart parser with a feature-unification grammar — reaches flowing multi-clause English, but requires owning a grammar engine and an English construction grammar (Superseded approaches).
- Flowing prose generated from model-emitted trees, with no parser — the text is no longer an authored artefact, and round-trip checks on fluent text are leaky.
- Outline as a YAML dialect — rejected. YAML plain scalars silently alter authored text (` #` starts a comment; some parsers coerce `no` and `on`), keywords that carry data (`at least 2 of:`) become weakly validated keys, and a keyword parser is still needed for the clause text.
- Drools DSL sentence templates (`.dsl`) — a cautionary precedent, not an option: line-by-line expansion, greedy capture to end of line, and no composition into `accumulate` or across two sentences about one entity.
**Rationale:** Ambiguity in English lies mostly in how clauses combine and refer to each other; explicit structure removes it. Flat clause matching with variation already exists in the registry. Each layer has precedent (IBM BAL list forms and Logical English indentation for and/or scope; grammar-times-lexicon generation; models writing into a controlled sublanguage).
**Trade-offs:** Rules read as structured outlines, not paragraphs. The schema still lacks several constructs that real rules use (Open items).
**Depends on:** D1
**Sources:** D6-exploration.md; D6-risk-mitigations.md; exp3/schema-v1.md; exp3/authored-round1.md; exp3/authored-round2.md; external-rule-corpus.md (§2.4, §4 items 7 and 12)
**Evidence:** Confirmed by experiment for the cases tried: outline to tree to DRL ran end to end through the real `DroolsGanglion` (experiment 2, 21 tests), and 105 of 116 independently authored clauses matched as flat clauses with 0 mis-binds (experiments-round2.md §B). Rejected alternatives are by argument and literature.
**Status:** captured

## D3: Vocabulary — lexicon derived from the data model, grammar domain-independent

**Choice:** Two separately owned parts. The clause shapes and keywords (comparisons, possession, quantifiers, aggregates, dates, generic navigation such as "the <property> of <entity>") are authored once and are independent of any application. The lexicon (type names, property names, enum values, relations) is derived mechanically from the model descriptor (D6): identifiers are split into words, enum values are lower-cased, plurals are generated. Derivation uses acronym-aware splitting and an irregular-plural table. Navigation is type-checked against the model, not matched against stored phrases. Optional word-level overrides cover badly named members and synonyms; once registered they are fixed. Action phrases with their preposition frames are authored vocabulary.
**Alternatives:**
- An authored sentence per model member — every member times every access form is hand-maintained and drifts from the model.
- A model-written sentence per member at registration — the same stored artefact with a cheaper author; still N sentences that drift.
**Rationale:** What is stored per member is a word, not a sentence. Sentences come from shapes combined with the lexicon, so one entry serves every access form (read, possessive, comparison, aggregate). The lexicon is a function of the model, so it is regenerated on model change, not maintained.
**Trade-offs:** The quality of derived words depends on naming in the model. Overrides and action phrases are a small authored vocabulary that needs review. A defined term that equals an enum value ("active") is ambiguous; this is caught by a registration lint (D4).
**Depends on:** D6
**Sources:** experiments-round1.md (experiment 1); experiments-round2.md §B (small items); code-verification.md (no identifier-to-words splitter on the runtime path)
**Number and agreement (round 5):** singular and plural are checked. Plural forms come from derivation plus a table of irregular and same-form nouns and a per-model override. Verb agreement uses a closed table of verb pairs plus the model's event verbs, in strict mode (a plural verb only with a plural subject). Value aliases are declared in the model (blond, also written blonde); a misspelt value is rejected with the closest value named, never corrected.
**Evidence:** Confirmed by experiment on a small hand-made model: derivation needed no word overrides and one type-level override (BigDecimal read as money). Round 5: before the tables, 7 of 26 plural probes and 3 of 35 agreement and number probes were wrongly accepted; after, none, and strict agreement added no wrong accepts (loose mode added 11).
**Status:** captured

## D4: Clause matching — complete match over all slot alignments, uniqueness after type-checking

**Choice:** A clause is matched against the registered clause shapes by a complete-match query, then each captured slot is resolved by the phrase resolver (D5).
- **Acceptance and enumeration:** a match is accepted only if all required elements of the shape are matched and all input tokens are consumed; the match score is not used. Every slot alignment is enumerated (each position where a slot's following literal occurs is tried) and the resolver prunes. The registry returns all matches, not the best one.
- **Uniqueness:** all complete matches are resolved and type-checked, and the results are compared as trees. Exactly one distinct tree is acceptance; none is a rejection; two or more different trees is an ambiguity rejection. The same rule applies inside the phrase resolver.
- **Literals:** the literal words of a shape are compared on surface form, not lemma, with the word classes of D20. Accepted variants are listed as patterns of the same shape. Quoted text, money, numbers, percentages, ISO dates and hyphenated terms are each turned into a single token before matching.
- **Where it lives (round 4):** a new matching mode beside the existing one, not a change to it: about 140 added lines across the matching-strategy interface, `StructuralMatcher`, `SvoMatchingStrategy` and `NlpTemplateRegistry`, plus a pre-tokeniser. The rule path reuses the pattern syntax, template and namespace model, compile step and index. It bypasses the regex tier, keyword filter, discrimination trie, greedy match, scores, near-miss, `CollisionDetector`, traces, lemmas and part-of-speech tags; each was measured to be wrong or not meaningful for typed shapes. Variation seeding and the adaptive fallback must not run on rule namespaces. A per-clause step cap guards against adversarial input.
- **Shapes:** shapes that overlap structurally are partitioned by subject type, so that type-checking separates them. Registration lints reject a defined term that equals an enum value, and an optional element directly after a variable.
- **Typed nodes:** a post-match binder keyed by (namespace, template name) turns the registry's string-map result into a typed node. The registry's result type is unchanged. Value parsing (numbers, money, durations, dates) is part of the binder.
**Alternatives:**
- The existing best-match matcher with a strict score threshold — rejected. It ignores trailing tokens, treats running out of tokens as a break and not a failure, and captures greedily to the first anchor word.
- Greedy capture plus a lint that bans anchor words in names — forbids 9 to 17 of 63 names in the test model, including "last payment date", and the banned set grows with every shape. A lexicon-first scan before greedy capture breaks on boolean-style names ("is active"), which swallow the shape's own "is".
- Lemma comparison of literals — accepts other tenses and nonsense ("was overdue", "is great than").
- Expanding every model member against every shape into concrete templates — template count multiplies with the model, and each addition risks a collision.
- Changing the registry to return typed nodes — string maps are used by match results, fixtures and generation; a binder costs less.
**Rationale:** The template count stays proportional to the grammar, not the model. Silent mis-binding (partial matches, dropped trailing text, greedy capture, first match wins) is closed by requiring complete matches, enumerating alignments, and counting uniqueness over well-typed results. More than one shape usually matches structurally, so uniqueness after typing is the mechanism, not a safety net.
**Trade-offs:** Small additions to `StructuralMatcher` (alignment enumeration; a `complete` flag on the trace result) and an all-matches query on the registry. Enumeration costs about 455 alignment calls per clause on average (maximum 1127), under 1 ms. Uniqueness relies on shapes being partitioned by subject type; the unpartitioned case was not measured. Which accepted variants cover tense is undecided (Open items).
**Depends on:** D2, D3, D5
**Sources:** experiments-round1.md (experiment 1); experiments-round2.md §B; code-verification.md; platform/template-registry-nlp-svo/src/main/java/io/casehub/template/registry/nlp/svo/StructuralMatcher.java (`match`, `captureClause`, `matchWithTrace`); platform/template-registry/.../nlp/NlpTemplateRegistry.java (`matchInNamespace`)
**Evidence:** Confirmed by experiment. Complete match plus alignment enumeration scored 100 of 100 on the first corpus (raw matcher 90, with 4 wrong accepts). On 263 clauses over a harsh model, enumeration scored 259 correct with 0 wrong rejects, 0 wrong accepts and 0 mis-binds. Growing from 13 to 30 shapes kept 100 of 100 with no ambiguity. Surface-form literals changed 2 corpus clauses. Round 4, on the real matcher with 46 condition patterns over 506 clauses: structural matches per clause mean 1.4, maximum 3; after resolution and typing 482 clauses had one tree, 24 none, none more than one; existing module tests unchanged. Round 8 added a requirement: equivalent trees reached by different routes must be normalised to one form before they are counted, or a statement with one meaning is rejected as ambiguous (63 such cases).
**Status:** captured

## D5: Phrase resolution — one grammar resolved against an expected type

**Choice:** The content of a slot is parsed by one phrase grammar, `article? count? modifier* head label? chain`, where the chain is an of-chain or a possessive chain. It is resolved against the lexicon with the type the slot expects. All parses are produced and exactly one must survive. Two things sit beside the grammar: a relation lookup for window clauses ("has had no payment in 90 days" needs the related fact and its date property), and a sub-grammar for aggregates and "N times <property>". Precedence rules are written down: literal first; a type-anchored parse beats a bare property; uniqueness per slot, with no disambiguation across slots; a state word must belong to exactly one enum property; a property phrase beats the element type in "has"; no navigation through a list; a single capital letter after a noun is a label (D7); a value slot takes its expected type from the subject. A count that precedes a noun ("has at least 3 overdue invoices") is split in the binder, because adjacent variables are refused by the matcher.
**Alternatives:**
- Three separate resolvers (navigation and literals; quantified noun phrases; related facts), as first built — the same behaviour restated as one grammar is smaller and has explicit precedence.
- Conditions embedded in a phrase (relative clauses) — reintroduces the nesting that D2 moved into the outline.
**Rationale:** One grammar with an expected type keeps resolution deterministic and makes ambiguity visible as more than one surviving parse.
**Trade-offs:** The phrase resolver is the main new matching code. The aggregate sub-grammar is not built. Number-to-money coercion is allowed one way only, and only once the descriptor carries currency and unit (D6).
**Sources:** experiments-round1.md (experiment 1); experiments-round2.md §B
**Evidence:** Confirmed by experiment: the single grammar reproduced 100 of 100 on the first corpus and 112 of 116 on the independent corpus. The relation lookup was exercised; the aggregate sub-grammar is specified, not built.
**Status:** captured

## D6: Model descriptor — platform descriptor, reflection provider first, accessors per consumer context

**Choice:** A platform-owned descriptor of the data model with a provider interface. It holds types, properties with value type and cardinality, enum values, and relations. Each member carries a stable identity that the tree refers to (D10). Members also carry a unit or granularity (whole dollars or cents, the finest storable step) and a currency for money. Each entity type declares a stable, comparable identity. The first provider derives the descriptor from Java classes by reflection. The descriptor does not store accessor strings: each consumer context derives the path it needs from the member, because the contexts expose different roots and names: subscription filters evaluate over a flat map built by reflection over the event object; RAS expression rules evaluate over the CloudEvent envelope, with the payload under `data`; RAS Drools sees the CloudEvent plus the objects that deployer-written extractors produce.
**Alternatives:**
- The existing `EventTypeDescriptor` / `EventFieldDescriptor` — flat, with free-string type hints, no enum values and no entity links; cannot support navigation.
- JSON Schema as the canonical form — a validation language, not a domain model; entity identity, references and inverse relations would all be extensions.
- Accessor strings stored on the descriptor per expression language — the same language has different roots in different consumers, so the language alone does not determine the path.
**Rationale:** The descriptor is the one structure that lexicon derivation (D3), type-checking (D4, D5), compilation and boundary examples (D14) all read. Units are needed because Java primitives carry none; a comparable entity identity is needed for the ordering chain of D9.
**Trade-offs:** A new descriptor and provider to maintain. Types with no Java class need another provider later. One accessor derivation is needed per consumer context.
**Sources:** code-verification.md; experiments-round1.md (experiments 1 and 4); experiments-round2.md (§B small items, §C.3, §D granularity); platform/subscriptions/.../engine/SubscriptionEngine.java; ras/runtime/.../ExpressionRulesGanglion.java; ras/runtime/.../CloudEventExpressionContext.java; ras/ras-drools/.../DroolsGanglion.java
**Evidence:** The differing fact models are by code reading. The need for unit, currency and comparable identity is confirmed by experiment (a granularity declared too coarse missed 10 mutants; the ordering chain needs a comparable id). The descriptor itself has not been built.
**Status:** captured

## D7: Reference and binding — articles, letter labels, block scope

**Choice:**
- **Introduce and refer.** "a" / "an" introduces a thing; "the" refers back to the single thing of that type in scope. One clause may introduce two things ("a customer has an overdue invoice"). `there is a <type>` introduces a thing and asserts nothing else. A definite reference with no candidate, or with two or more unlabelled candidates, is rejected; there is no nearest-wins rule.
- **Labels.** When two or more things of one type are needed, each is introduced with a single capital letter after the noun ("an order A") and referred to by noun and letter ("order A"). A single capital letter directly after a noun is always a label and is never read as the article. Things with different labels are always different things.
- **Scope.** A thing is visible to later lines of its own block and to blocks nested in it. `all of:` shares the scope of its parent. Things introduced inside `any of:`, `none of:` or `exactly one of:` are not visible outside that block. Navigation ("the customer of the invoice") is a path from a thing, not a new thing. Pronouns are not supported.
**Alternatives:**
- Recency-based resolution among several candidates — a guess, which D1 forbids.
- Rejection whenever two things of one type are in scope, with no labels — comparisons between two instances become inexpressible.
- Digits as labels ("invoice 1") — collide with numeric values.
- Free author-chosen names declared in a separate block (IBM BAL `set 'flight1' to …`, DRL `$c1`) — a declaration layer that a letter after the noun avoids.
- Distinctness left to an explicit inequality — the norm elsewhere, and a documented source of rules that fire once per permutation.
**Rationale:** Cross-clause reference is the crux named in #1015. The outline makes scope explicit, so the rules reduce to rules about blocks. Every rule system surveyed needs an explicit naming device as soon as two things of one type appear; a letter after the noun (as in Logical English) reads as English without a declaration.
**Trade-offs:** Labels add one surface form. A thing needed both inside and after a group must be introduced before the group. Counts ("at least 3 distinct customers") give no handle on individuals. "another", "the same" and "no other" have no surface yet (Open items).
**Depends on:** D2, D5
**Sources:** exp3/schema-v1.md; exp3/authored-round2.md; experiments-round1.md (experiment 2, reference rules); experiments-round2.md (§A, §B); external-rule-corpus.md (§2.2, §4 items 1 and 4)
**Evidence:** Confirmed by experiment: authors used letters unprompted for 2 to 3 entities; the 3 mis-binds in the matching baseline were all a label "A" read as the article, fixed by the label rule; block scope and two-candidate rejection ran in the experiment 2 parser.
**Amended by:** D22 (pronouns and names are accepted within one item when exactly one reading remains; never across lines).
**Not settled:** whether one line may introduce a thing and refer back to it (`a car's odometer is over the car's service mileage`). Round 8: the experimental context rule read the reference as a second thing, giving 20 wrong accepts. Round 9: binding the reference to the thing introduced on that line removed all 20 and the statements then matched their intended meaning. A second unlettered `a <type>` on a line that already introduced one is still accepted as a second thing and should be rejected unless `another` is used.
**Status:** captured

## D8: Firing — a thing is for-each only if an action refers to it

**Choice:** A thing introduced with "a" / "an" is for-each only if an action refers to it. Otherwise it is existential: it constrains the match but does not multiply firings. A rule fires once per combination of the things its actions mention. `any of:` never multiplies firings. For "a customer has an overdue invoice": with the action "escalate the customer" the rule fires once per customer; with an action that mentions the invoice it fires once per invoice.
**Alternatives:**
- Once per combination of everything the conditions introduce (the wording in schema v1) — "escalate the customer" would fire once per overdue invoice (3 firings against 1 observed for a customer with 3 overdue invoices).
- Left to the engine — Drools splits `or` into sub-rules and runs the consequence once per true branch, so meaning would follow the emitted DRL.
**Rationale:** What the actions act on defines how many times the rule acts. This is readable from the outline and independent of how many things the conditions happen to mention. IBM's guidance records the same distinction (a variable fires per item; a quantifier fires once) as a common authoring error.
**Trade-offs:** Adding an action that mentions another thing changes the firing count. The redundant-condition lint (D14) depends on this rule. The sentence in schema v1 must be changed to match.
**Scope for now:** The bar at this stage is that an authored rule matches and fires. Firing semantics are not designed further: no explicit "once per" control, no definition of firing over time for event rules (per event versus per account), no episode or re-arming semantics. Where the compiled rule's granularity differs from a reader's expectation in these respects, the engine's match behaviour stands. Rule chaining — rules reacting to facts or state produced by other rules — is out of scope for now and is not a design or test criterion.
**Depends on:** D7
**Sources:** experiments-round1.md (experiment 2, open question); experiments-round2.md §C.2; experiments-round3.md (finding 1); exp3/schema-v1.md; external-rule-corpus.md (§4 items 1 and 3)
**Evidence:** Confirmed by experiment on hand-written DRL probes (experiments-round2.md §C.2). The outline-to-DRL generator has not been extended to emit it.
**Status:** captured

## D9: Drools compile rules for groups and same-type entities

**Choice:** The forward-rule compile rules observed to work in Drools 10.1.0 (executable model, stream mode):
- `any of:` compiles to `exists ( b1 or b2 )`, or to one pattern with `||` when the branches compare the same fact. `not ( not b1 and not b2 )` is an equivalent fallback.
- An existential thing (D8) compiles to one `exists ( … and … )` holding its introducing pattern and every later condition that mentions it, including joins, any-of and none-of. A comparison on an already-bound fact is an identity re-match: `Invoice( this == $invoice, total > 10000B )`.
- Labelled things of one type always get pairwise distinctness constraints (`this != $x`).
- An ordering chain on the entity identity (`id > $prev.id`) is added only when the group is symmetric. It gives one firing per unordered combination and requires a stable comparable identity (D6).
- "At least N distinct" compiles to a count node: `Set( size >= N ) from accumulate( …, collectSet( … ) )`. It is preferred whenever no individual is referred to by an action. The size constraint written inline on the accumulate result fails to compile and is not used.
**Alternatives:**
- Top-level `or` — splits into sub-rules and fires once per true branch.
- The ordering chain applied always — returns nothing for asymmetric roles when the identities fall the wrong way.
**Rationale:** These forms give the firing behaviour of D8 and the distinctness of D7 from Drools' own semantics, with no deduplication state.
**Trade-offs:** Pairwise distinctness is n(n-1)/2 constraints. Symmetry detection (swap the variables and compare the normalised tree) is not built. A binding shared across `or` branches of different patterns crashes the executable-model compiler and must not be emitted.
**Depends on:** D6, D7, D8
**Sources:** experiments-round1.md (experiment 2); experiments-round2.md (§C.1, §C.2, §C.3, §C.6); ras/ras-drools/src/test/java/io/casehub/ras/drools/experiment1015b/
**Evidence:** Confirmed by experiment on hand-written DRL. The rules are specified, not yet implemented in a generator.
**Status:** captured

## D10: Stored form — typed tree is authoritative, minimal lifecycle

**Choice:** The parsed, typed tree is what is stored and compiled. The original text is kept as provenance. Text shown to readers is regenerated from the tree. Tree nodes refer to model members by the member's stable identity in the descriptor (D6) and to clause shapes by registered name. A stored rule has one of three states: active, rejected, or suspended. Loading fails closed: a rule whose tree no longer resolves against the current descriptor or registered shapes, or which no longer compiles, is suspended and reported, and is not run.
**Alternatives:**
- Text authoritative, re-parsed on load — the meaning of a stored rule would depend on the state of the registry at load time.
- A seven-state lifecycle with per-artefact path manifests and load-time checks in every consumer — rejected for now; no experiment or current consumer needs more than the three states.
**Rationale:** The set of accepted patterns grows (D11). A variation or shape added later could make previously accepted text ambiguous, or bind it to a different shape. With the tree authoritative, meaning is fixed when the rule is accepted. Renamed words change how a rule reads, not what it means.
**Trade-offs:** Removing a clause shape or model member that stored trees refer to suspends those rules until they are rewritten. Rendering tree to text is required in addition to parsing.
**Depends on:** D4, D6, D11
**Sources:** D6-risk-mitigations.md; code-verification.md (variation learning changes the registered patterns)
**Evidence:** By argument only. Tree to text rendering and reload have not been exercised by an experiment.
**Status:** captured

## D11: Learned variations — pluggable admission strategy, automatic by default

**Choice:** The existing template-registry approach is reused. Matching is deterministic first. On a miss, a model may propose a new variation of an existing clause shape. Once admitted it is registered, and the original text is matched again structurally under D4, so the same phrasing matches without a model next time. Values extracted by the model are never used as meaning. Whether a proposal is admitted is decided by a pluggable admission strategy:
- **Automatic (default):** admitted when it passes mechanical checks. The checks available today are: the proposal maps to an existing shape, preserves that shape's variables, passes the collision check, and the original text then matches completely and uniquely.
- **Human approval:** for governed environments. It builds on the separate work-item product and lives outside the platform core. A reject-only strategy (no growth) falls out of the same plug-in point.
**Alternatives:**
- The existing fallback behaviour, which returns a match using fields the model extracted — a model would decide meaning.
- Human approval for every variation — reintroduces hand maintenance for every deployment.
- Three admission classes (neutral by construction, confirmed by killed mutants, operator synonym), per-slot-type confirmation counters (K = 3), and a re-parse of every stored rule on each admission — rejected for now. None of it has an experimental basis; to be revisited after the variation-safety experiment.
**Rationale:** Governance needs differ per deployment, so the policy is a plug-in point. Automatic admission keeps maintenance low, which is the purpose of learning variations. D10 protects rules already accepted from later admissions.
**Trade-offs:** The mechanical checks test form, not meaning: a variation that reverses meaning (an "is under" wording attached to an "over" shape) can pass them. The existing collision check tests one synthetic instance per pattern. How often this happens, and which further checks are needed, is the subject of the variation-safety experiment (Open items). A new clause shape is not learned: it needs a typed node and a compile rule and is added as registered data (Constraints).
**Depends on:** D1, D4, D10
**Sources:** code-verification.md (`AdaptiveTemplateRegistry.adaptiveFallback`, `tryRegisterVariation`; `CollisionDetector`); platform/template-registry-llm/.../AdaptiveTemplateRegistry.java
**Evidence:** The reuse points are by code reading. Round 8 ran the variation-safety experiment with a fuller check set than listed above (well-formed; critical-word classes of wording and rendering equal; origin sentence then accepted uniquely; regression corpus unchanged; mutation probe; joint check) and a guard that stops a slot capturing a critical word.
- 28 of 33 model-proposed variations were admitted. Under 172 attack statements, 5 of the 28 accepted a wrong meaning (18 wrong accepts, 9 ambiguous accepts); 10 of about 45 pre-seeded families did the same. All had passed every check. The slot guard held in all 316 attacks.
- Failure kinds: a noun or property word in the wording dropped by the rendering; an invented pronoun; one relation word mapped to another relation; a thing accepted in a date slot; a rendering that lands on a defect of the layer beneath.
- Reach: a variation rewrites one line. 288 of 504 run-time misses spanned more than one clause and learners declined 282 of 377 misses as beyond the format. 433 seeds added 22 correct matches; 28 learned variations added 47.
**Revision after round 8:** the plug-in point stands. Automatic admission as the default does not stand with the present checks. Seven further checks are proposed (experiments-round8.md) and are neither built nor attacked. Until they are, the default is one of: review, or a variation limited to the exact wording that prompted it. Variations are kept for one-clause synonymy only; structural variety is handled by D24.
**Default admission, decided after rounds 10 and 11:** what may be admitted automatically is set by how far one wrong judgement spreads.
- **Exact-statement entry** (one statement, its literal values free, mapped to canonical text by a model once): admitted automatically by default. An error affects that statement only; normalisation of this kind changed meaning in 0 of 207 cases (round 7).
- **Anything that generalises** (a lexicon alias, a pattern with slots): goes through the review strategy in every environment, until a re-attack shows a class of them to be safe.
- Governed environments may put exact-statement entries through review as well.
**Status:** captured

## D12: Persistence — no new durable stores now

**Choice:** No new durable store is introduced. Admitted variations and rules are held in memory and saved through the registry's existing export. Consumers hold their compiled output. Persistence is revisited in the variation-admission sub-project (D19).
**Alternatives:**
- A grammar store and a rule store, each with an interface, in-memory and JPA implementations, per-tenant overlays and durable versions — rejected for now; it is a large body of machinery with no experiment or consumer behind it.
**Rationale:** What must be stored, at what scope and with what versioning depends on how variation admission behaves in practice, which is untested.
**Trade-offs:** Learned variations do not survive a restart unless exported. Tenant scope for variations is undecided.
**Sources:** code-verification.md (variation learning and seeding in the registry)
**Evidence:** By argument only.
**Status:** captured (to be revisited in the variation-admission sub-project)

## D13: Evaluation — one evaluator of the tree

**Choice:** One evaluator runs a typed tree against a set of facts at authoring time. It serves two uses: generating and checking boundary examples (D14), and running author-supplied expected cases (small fact sets marked fires or does not fire). It never runs at run time.
**Alternatives:**
- A second "reference" interpreter, with every case compared three ways (intent, reference, each compiled artefact) — rejected; a second implementation of the semantics to maintain. One evaluator is needed in any case for boundary examples.
- Expected cases run only against compiled artefacts — boundary enumeration still needs evaluation over the tree.
**Rationale:** Boundary examples need thousands of evaluations per rule in milliseconds, which only an in-process evaluator gives. Readable text alone does not expose operator-level errors, so cases written from intent are a useful mechanical check.
**Trade-offs:** The evaluator and a compiled back end can disagree, and no cross-check between them is defined. When one model writes both the rule and its cases, their errors are correlated.
**Sources:** experiments-round1.md (experiment 4); experiments-round2.md §D; D6-risk-mitigations.md (independent intent check)
**Evidence:** An in-process evaluator for boundary enumeration is confirmed by experiment 4 (171 mutants over 12 rules, milliseconds per rule). Running author-supplied expected cases is by argument only.
**Status:** captured

## D14: Boundary examples — typical case plus a boundary row per condition

**Choice:** Each rule is shown with mechanically generated examples, built without a solver.
- **Presentation:** one typical firing case, then one row per condition that changes exactly one value and shows both sides of the limit ("$10,000: does not fire | $10,001: fires"). An any-of branch gets an "other case" in which that branch decides. A row is kept only if its condition decides the outcome in both cells.
- **Construction:** the shown set is built from the rule's structure. Mutants are the checker of that set and the source of on-request wording ("would fire if condition 2a said 'at least' instead of 'over'").
- **Mutation set:** threshold shifts in both directions, operator-boundary, drop-condition, and/or swap, not-remove, enum-negate, exists-negate, window-shift, window-drop. Operator-flip and enum-replace are not used.
- **Search and granularity:** one value at a time around the reference cases, with pairs only for surviving mutants. Values move by a declared step per property (D6), defaulting to the finest storable step.
- **Lints:** never fires, dead alternative, redundant condition.
**Alternatives:**
- Greedy set cover over mutants — every value sits on a limit and there is no stable reference case. A boundary table with no concrete case has nothing to anchor on.
- Typical case plus one at-the-limit neighbour per condition — loses killable mutants on 11 of 12 rules.
- The full product of boundary values, or a constraint solver — the product grows as 3^n (10 comparisons: 59,049 candidates); a solver is not needed within the limits tested.
**Rationale:** The typical-case form lost no killable mutant, keeps the item count near leaves plus one, and changes one value per row. The neighbourhood search is linear in the number of leaves (20 leaves: 61 candidates, about 2 ms).
**Trade-offs:** Each new aggregate form needs its own fact construction. A granularity declared too coarse silently misses errors. Not covered: counts with numeric filters, "last" / "largest" selection, non-linear arithmetic. Typical values ignore domain ranges. Collapsing for rules beyond about 6 conditions is not designed (Open items).
**Depends on:** D6, D8, D13
**Sources:** experiments-round1.md (experiment 4); experiments-round2.md §D; platform/experiments/issue-1015/boundary-examples/
**Evidence:** Confirmed by experiment on 12 rules (0 killable mutants lost; lints found seeded defects with no false positives). Readability was judged by the experimenter only; no reader test.
**Status:** captured

## D15: Actions — an actions channel on the ganglion, folded into evidence in order

**Choice:** Action clauses leave Drools through a second channel, `channels["actions"]`. The ganglion registers a collecting channel in `detect` and folds the ordered list of actions into the result's evidence, independent of the result-collection strategy. This is one small change to the ganglion (about 25 lines) and no change to the RAS API.
**Alternatives:**
- An evidence key convention on the existing `results` channel — keeps all actions only under the ACCUMULATE strategy and does not preserve firing order.
- Inserted action facts — lose firing order and linger in working memory.
- A typed intent record added to `DetectionResult` and `SituationEvent` — rejected; an API change across RAS with no experimental need. The underlying need (actions must have a proper exit) stands and is met by the channel.
**Rationale:** Today an action can leave only as evidence on the `results` channel, and only one collection strategy keeps more than one. A dedicated channel preserves every action in order.
**Trade-offs:** Actions arrive downstream as evidence entries, not as a typed structure. One main-source change in ras-drools.
**Sources:** experiments-round1.md (experiment 2); experiments-round2.md §C.5; ras/ras-drools/.../DroolsGanglion.java (`detect`); ras/ras-drools/.../ResultCollectionStrategy.java
**Evidence:** The second channel was observed preserving all actions in order in a raw session. The ganglion change is specified, not yet made.
**Status:** captured

## D16: Time — window form chosen by session mode, temporal operators for sequences

**Choice:**
- **Trailing windows** ("no payment in 90 days"): a date comparison against the event time in an ephemeral session; a declared window (`declare window … over window:time(90d)`) in a long-lived session. "Now" is a date comparison against the event time, or a dedicated tick event.
- **Order and timeouts** ("X then Y within N", "no Y within N after X"): temporal operators (`after[0ms,10m]`). Sliding windows do not enforce order and are not used for sequences.
- **Inline sliding windows** (`over window:time(T)` inside a pattern) are never emitted above Integer.MAX_VALUE milliseconds (about 24.8 days), because the executable model fails to compile them.
**Alternatives:**
- Epoch-millisecond comparisons for every window, absence and deadline, with temporal operators never used — rejected. Only the inline window form is defective, and a timeout fires from clock advance alone only with temporal operators in a long-lived session.
- Inline sliding windows throughout — fail to compile above the limit.
**Rationale:** Each form is used where it was observed to work, and the choice follows the session mode, which the compiler knows.
**Trade-offs:** Two compile forms for trailing windows. A rule with a window never fires on an event that carries no time. A timeout needs a long-lived session. Declaring the CloudEvent as a Drools event with a timestamp expression throws at run time. History ("no payment in 90 days") needs facts that one event does not carry: either a snapshot extractor per event, or a long-lived session, which today never retracts extractor facts.
**Sources:** experiments-round1.md (experiment 2); experiments-round2.md §C.4 and reproducer; ras/ras-drools/.../DroolsGanglion.java
**Evidence:** Confirmed by experiment on hand-written DRL: the inline form fails at 25 days in the executable model and builds with the classic compiler; the declared window, temporal operators, `@expires` and timers compile at 90 days.
**Status:** captured

## D17: Sequencing — a working approximation modelled on Esper's event patterns

**Choice:** Event sequences are written with outline keywords over ordinary event clauses, with scope and meaning modelled on Esper's event pattern language. Followed-by is `in order:`, with a nested `in order:` for a sub-sequence. Logic circuits of events are the group keywords `all of:`, `any of:`, `exactly one of:`, `at least N of:` and `not all of:` over event clauses. Repetition counts are `N or more times:`, `N to M times:`, `exactly N times:` and `optionally:`. A window is `within <duration>`. Absence windows are `with no <event> in between`, and `no <event> within <duration>` for a timeout. This is a working approximation. The DRL compile rules for the upcoming Drools sequencing feature are deferred until its syntax is final.
**Alternatives:**
- Inline operators in one sentence ("A or B followed by C within 10 minutes") — precedence between or, followed-by and within is ambiguous; Esper's own reference devotes a section to how such patterns are misread.
- Selection and consumption policy fixed now as tree attributes with stored defaults — rejected for now; it fixes semantics before the target feature exists.
**Rationale:** A logic circuit is the grouping the outline already has, applied to events, so no new matching machinery is needed. Esper is the most complete documented model of the required range.
**Trade-offs:** Semantics may shift when Drools sequencing lands. Not fixed: which events a match selects and whether a pattern re-arms (Esper's `every`); contiguity (eventually or immediately followed by); whether a window can scope a single step; how steps are correlated to one entity (schema v1 assumes one account per `in order:`).
**Depends on:** D2, D7, D16
**Sources:** exp3/schema-v1.md (event sequences); exp3/authored-round2.md; experiments-round2.md §C.6; external-rule-corpus.md (ESP examples; §2.4 sequence, repetition, every; §4 items 10 and 11)
**Evidence:** By argument and corpus survey. One exploratory probe: "A or B, then C within 10 minutes, with no D in between" is expressible today with `before` / `after` and `not`, written from the end event.
**Status:** provisional

## D18: Placement and compile targets

**Choice:** The platform repository holds the tree, the outline parser, the clause shapes and complete-match query, the lexicon builder, the model descriptor and its reflection provider, the admission plug-in point with the automatic and reject-only strategies, the evaluator and the boundary examples. The RAS repository holds the Drools back end and the actions channel. The human-approval strategy lives with the work-item product. Rules compile to DRL text, passed through `DroolsGanglionConfig.programmaticRules`. Expressions compile to the language of an existing expression engine. The tree is not registered as a new engine type and is not interpreted at run time.
**Alternatives:**
- Registering the tree as a new expression-engine type — needs edits to closed switches in RAS and subscriptions, and adds a run-time interpreter.
- Everything in RAS — subscriptions and other platform consumers could not use the layer.
- The Drools executable-model fluent API as the target — takes Java lambdas; DRL text is inspectable and already supported.
**Rationale:** The platform is first in build order and may not depend on other casehub repositories, so anything that needs RAS or the work-item product lives outside it.
**Trade-offs:** Two repositories carry back ends. Each consumer context needs its own accessor derivation (D6).
**Sources:** code-verification.md (DRL text target; closed engine switches); experiments-round1.md (experiment 2); platform/CLAUDE.md (build order, dependency rule)
**Evidence:** The DRL text target is confirmed by experiment 2. Placement is by code reading. Compilation to an expression language was exercised in the round 9 expression probe: 50 of 55 single-line clauses compiled to MVEL subscription filters and 129 of 129 cases evaluated correctly through `SubscriptionEngine` (experiments-round9-expression.md).
**Status:** captured

## D19: Method and decomposition — iterative, experiment-led, five sub-projects

**Choice:** The design is not finalised on paper. Each risky assumption is tested with a small, time-boxed, throwaway experiment before the spec that depends on it is written. Results are recorded under `explorations/` and the decisions are revised from them. The work is split into five sub-projects, built in order: (1) typed clauses and expressions; (2) outline and forward rules; (3) variation admission; (4) boundary examples; (5) backward chaining and sequencing. The hard design questions are answered before implementation issues are handed over. Each sub-project gets its own issue. Where a phase cannot be fully designed now and will need further high-capability design work, the issue says so against that phase.
**Alternatives:**
- One design for the whole epic, completed before any code runs — the experiments so far changed matching, firing, time and action handling; none of that was visible on paper.
- A golden worked-example corpus covering all five sub-projects before any spec is written — rejected; it is the same all-at-once design in another form. Examples are built per sub-project.
**Rationale:** The sub-projects share one tree, so the hard questions that shape it are settled first. Everything else is cheaper to learn from a running experiment than to predict.
**Trade-offs:** Later sub-projects may force revisions to earlier specs. Sequencing compile rules cannot be designed until the Drools feature is final.
**Revision after round 8:** sub-project 3 is broadened from variation admission to run-time statement matching and variation admission. It holds attribute paraphrase (D21), items with several statements, names and pronouns (D22), the structural pre-pass (D24) and variations (D11), because these form one matching pipeline and variations are the smallest part of it. Sub-project 1 holds the model descriptor, the lexicon, complete-match mode, the clause shapes, the phrase resolver, the word classes (D20), tree rendering, and compilation of a single clause to an existing expression engine if the round 9 probe shows it works.
**Sources:** experiments-round1.md; experiments-round2.md; decision-review-assessment.md; experiments-round8.md
**Evidence:** By argument, supported by the corrections the experiment sets forced.
**Status:** captured

## D20: Word classes — critical words exact, verb forms generated, no lemma matching

**Choice:** The fixed words of a clause shape fall into three classes.
- **Critical:** comparison words, negation, quantifiers, the copula and "has", modals, active versus passive. Matched exactly, or through a closed set of equivalent phrases ("no fewer than" and "at least"; "is not equal to"; "more than or equal to") and one contraction pattern over the auxiliaries ("isn't", "doesn't have any").
- **Content:** domain verbs. Matched against a closed set of forms generated per verb: base, third person, and past or perfect for events only.
- **Ignorable:** a short closed list ("please", "currently").
Surface noise is accepted: a trailing full stop, repeated spaces, capitalisation, a/an mismatch. Tense and modality outside these sets stay rejected, with a diagnostic naming the present form. A diagnostic never suggests a rewrite that drops a critical word.
**Alternatives:**
- Exact words only — 1 of 27 natural paraphrases accepted; every contraction and "no fewer than" would need a registered variation.
- Lemma matching on content verbs — 6 wrong accepts ("a transfer is requesting" loses voice); the lemmatiser gave a wrong lemma for 23 of 71 inflected forms.
**Rationale:** Equivalence between standard English forms of the same critical word is closed, small and independent of the domain, so it belongs in the grammar and not in learned variations. It is what lets ordinary phrasing match with no model.
**Trade-offs:** The equivalence table (53 critical words, 20 phrase pairs, 8 event-auxiliary patterns) is authored and must be reviewed as carefully as the shapes. Round 8 found wording still outside it ("3 or more", "does not exceed", number words, "different from"); extending it is part of D24.
**Depends on:** D4
**Sources:** experiments-round5.md §A to §C; exp3/probes-morphology.md; normative-layer-probe.md
**Evidence:** Confirmed by experiment on 242 probes: three-class matching accepted 27 of 27 intended paraphrases, kept 11 of 11 nonsense probes rejected, and produced no clause with more than one tree in 1,383 checks. The 6 wrong accepts all came from lemma matching, which this decision excludes. Generated verb forms were specified from that result, not separately measured.
**Status:** captured

## D21: Attribute statements — matched by typed constituents, with guards

**Choice:** A clause that matches no shape is accepted as `thing.property = value` when it contains exactly one thing reference, a value that identifies exactly one property of that thing (or a named property that accepts the value), a predicate word, statement word order, only glue words from a closed list, and no critical word. A value after "has" needs its property word. So "the person has brown hair", "the person's hair is brown" and "the person's hair is of the colour brown" are one statement. A value that fits two properties is rejected with both named.
**Alternatives:**
- A registered pattern per phrasing — the number of ways to state an attribute is open-ended.
- Named-property forms only — safe, but rejects "the person has brown hair".
**Rationale:** For an attribute statement the types carry the meaning: thing, property and value identify each other through the model, so word order and glue need not be listed.
**Trade-offs:** Negation, comparison, derived adjectives ("brown-haired") and boolean properties do not pass through it. The glue list must exclude words that can name a property ("type", "kind", "state").
**Depends on:** D3, D5, D20
**Sources:** experiments-round5.md §D
**Evidence:** Confirmed by experiment: 21 of 21 intended paraphrases accepted, ambiguity rejected with candidates named, no earlier negative probe flipped. 3 wrong accepts set the guards above; the guarded form has not been re-run on its own.
**Status:** provisional (guards to be re-tested)

## D22: Items with several statements, names and pronouns — generate and test within the item

**Choice:** One item may hold several statements about several things, with names and pronouns ("Mark has brown hair, his eyes are blue and his age is 51. He has a pet dog."). Every candidate reading over the things of the item is generated and expanded to canonical flat lines; each is checked; the item is accepted only if exactly one distinct tree remains. Fixed exclusions: no pronoun reaches outside its item; no "or" or "but" inside an item; one thing keeps one pronoun; a plural pronoun means the maximal set; collective readings always count as readings; bare counts and possessives of things not introduced are rejected; a reading the checker rejects as ambiguous still counts as a reading. No gender or animacy inference, no "respectively", no reference across items.
**Alternatives:**
- A fixed rule that a pronoun means the subject — 8 wrong accepts in 104 probes; a reader often means the more recent thing.
- Candidates drawn from earlier lines — inserting a line changed what "its amount" referred to, accepted both times.
- Pronouns and compound items rejected (the earlier position in D7) — safe, but pushes ordinary fact statements to a model.
**Rationale:** This is the no-ambiguity principle applied directly: flexibility is admitted exactly when one reading survives, and the generator, not a preference rule, decides.
**Trade-offs:** The generator must be generous; a reading it never produces cannot be detected as a rival (known gaps: singular "they", collective readings beyond those listed). Changing the model can turn an accepted item into a rejected one, so stored text is re-validated on model change; stored trees are unaffected. Cost is a mean of 4.1 readings per item (maximum 44), and round 8 found label-style items on which expansion did not finish, so a time or step cap is required. Names after a comparator ("Mark's height is over John's height") are not handled yet.
**Depends on:** D7, D20, D21
**Sources:** experiments-round6.md; exp3/probes-compound.md
**Evidence:** Confirmed by experiment on 104 probes: 100 correct, 2 wrong accepts, 2 wrong rejects, against 90 / 8 / 6 for the fixed rule; within an item, 336 of 336 insert-a-line variants kept the same tree. The two remaining wrong accepts (a pronoun resolved only because the model excludes the reader's choice; contradictory values) are open.
**Status:** captured

## D23: Authoring pipeline — models normalise; ambiguity is caught by triggers and any-flag-asks

**Choice:** Author model → deterministic ambiguity triggers and a validating model → normaliser → deterministic checker → typed tree, with boundary examples and expected cases (D13, D14) as the check on meaning. A flag from any trigger or any model becomes a question to the author; flags are never put to a vote. Triggers are pattern checks on the source text for the causes models miss: boundary words ("up to", "between"), "not" before a conjunction, mixed and / or, a shared modifier over coordinated nouns, a relative clause after "X of / with Y", a plural with a measure predicate.
**Alternatives:**
- One model as the gate — the two smaller models silently resolved about one ambiguous item in eight, the largest about one in 27.
- Majority vote of three — worse than the largest model alone (5 missed, 14 clear items lost).
- No model validation; the checker alone — the checker cannot see a reading that a writer silently chose.
**Rationale:** Models were reliable at rewriting clear text and at declining what the schema cannot say, and unreliable at noticing ambiguity; when several missed one they chose the same reading, so agreement carries no signal.
**Trade-offs:** More questions to the author. The trigger list is derived from one set of 150 constructed items.
**Depends on:** D1
**Sources:** experiments-round7.md; exp3/validation/
**Evidence:** Confirmed by experiment for normalisation (no change of meaning in 207 normalisations; 45 of 45 inexpressible items declined; checker accepted 219 of 223 outputs). The triggers are derived from the misses and have not been run.
**Status:** captured (triggers provisional)

## D24: Text arriving at run time — style guide first, deterministic layers, model only on a miss

**Choice:** Statements that agents exchange at run time are matched with no model, by layers in order: the canonical checker (D4); built-in flexibility (D20 to D22); a deterministic structural pre-pass that splits an item into clauses and rewrites references and closed equivalent wordings; registered variations for one-clause synonymy (D11). Acceptance at every layer is the same rule: exactly one distinct tree. The schema is given to every agent that writes statements, and is part of the run-time contract: the matcher must accept everything the schema permits. A model is called only on a miss, to propose an addition for admission.
**Alternatives:**
- Variations as the main source of coverage — measured: they cannot reach statements that span more than one clause.
- A model normalising every statement at run time — contradicts the constraint.
**Rationale:** Round 8 measured where coverage comes from: the style guide (62% against 42% on first-choice phrasing), then structure (288 of 504 misses span more than one clause, 178 are matcher defects on text the guide permits), and only then synonymy.
**Trade-offs:** Mechanical coverage today is about 45% of blind-written statements, and about 60% for first-choice phrasing from writers given the schema. Clause splitting is the riskiest deterministic step under the no-ambiguity rule (attachment and scope), and must generate every attachment and reject on disagreement.
**Depends on:** D4, D11, D20, D22
**Sources:** experiments-round8.md; exp3/runtime/runs/miss-analysis.md
**Evidence:** The layering and the measurements are from round 8. Round 9 built the pre-pass and measured it on 480 held-out statements and 318 attacks.
- Unseen conditions from writers given the schema: 49% without the pre-pass, 92% with it (83 of 84 first-choice phrasings). Writers without the schema: 20% to 36%, and their misses do not converge on a finite set of rules.
- Facts about named things other than people failed (4 of 144) for want of a form that states a name's type.
- Safety: 2 wrong accepts in 274 accepted held-out statements; 7 new wrong accepts and 3 new ambiguous accepts in 192 accepted attack statements. All are unique readings.
**Rules of construction added after round 9** (not yet implemented or re-attacked):
- A rewrite must account for every word of its input. Dropping a word outside the closed ignorable list fails the rewrite.
- Coordination, negation and attachment must each generate every scope, so that disagreement rejects; a construct whose rival readings are not generated is rejected.
- The context rule (adding `there is a <type>` for an unintroduced `the <type>`) does not apply when that type is reachable by a relation from a thing already in the item, nor to a definite phrase produced by a rewrite.
- Each rewriting layer is accepted only on held-out and attack results; results on the statements it was developed against overstate (80% against 45%).
**Scope after round 9:** the pre-pass targets writers that hold the schema. Writers without it are the subject of D25.
**Status:** captured (construction rules provisional until re-attacked)

## D25: Flexibility beyond the schema — type-driven assembly, in strictness tiers

**Choice:** Text from writers who do not hold the schema is handled by type-driven assembly, not by further wording rules. Every word is classified as a model word (or a model alias), a literal, a critical word, a member of a short closed glue list, or unknown. An unknown word rejects the statement and is reported. Otherwise every well-typed tree using each classified item once is generated, and the statement is accepted if exactly one results. Synonyms attach to model members as aliases; an alias may have several targets and the types decide. Matching is offered in tiers that a consumer selects per namespace:
- **Strict:** the canonical form and the word classes of D20.
- **Schema:** strict, plus the structural forms the schema permits (D24).
- **Flexible:** schema, plus assembly and aliases. Not for use where a wrong reading has consequences until the conditions under D26 are met.
Only the strict tier is established as fit where a wrong reading has consequences. The schema tier's pre-pass produced 7 new wrong accepts under attack in round 9 and its construction rules have not been re-attacked (D24). A statement that no tier matches takes the miss path of D11: a model normalises it once, and an exact-statement entry makes the same statement match mechanically afterwards.
**Alternatives:**
- More wording-keyed rewrite rules — measured: do not converge for these writers; each rule adds wrong-accept risk.
- No flexibility beyond the schema — safe; rejects about two thirds of first-choice phrasing from writers without the schema.
- A model normalising every statement at run time — contradicts the constraint.
**Rationale:** The meaning side is closed (a finite model, a finite set of clause shapes); wording is open. A mechanism driven by the closed side has fewer parts, matched more unseen statements than seven rule stages, and turns a miss into a named word or construct.
**Trade-offs:** Coverage for these writers does not converge on a list: on unseen conditions it is about 60% for first-choice phrasing on one set and 40% on a harder one, and 20% for deliberately varied phrasing. Vocabulary entries barely transfer between meanings (25%). The assembler produced wrong unique readings wherever it connected pieces without generating the rival (relation direction, attachment, possessives, names).
**Depends on:** D3, D20, D24, D26
**Sources:** experiments-round10.md; experiments-round11.md; exp3/assembler/concept.md; exp3/assembler/eval/miss-analysis-r10.md
**Evidence:** Measured on two unseen statement sets and two blind attack sets. Unseen statements matched: 44% → 54% (round 9 set), 49% → 59% (round 11 set). Attack sets: 14 of the assembler's 33 own accepts wrong or ambiguous in round 10; 10 of 41 accepts wrong in round 11 after the D26 additions.
**Status:** captured for the three tiers and for the flexible tier being off for consequential use until re-attacked; the assembler itself is provisional

## D26: Safety — verify the result independently; do not rely on each rule being right

**Choice:** Every reading produced by any layer above the canonical checker is verified by checks that use only the statement text, the lexicon and the final tree.
- **Conservation:** every model word, literal and critical word of the text is in the tree, the same number of times, with the same polarity; every name is a name in the tree; an unknown word rejects. The check can only remove an accept.
- **Construction rules:** a relation verb has a direction; a modifier attaches to the noun it follows, or both attachments are generated; coordination, negation and attachment generate every scope or the construct is rejected; every part of a statement has a verb; questions, commands and perfect-tense forms are rejected.
- **No invented things:** a definite phrase with no antecedent is resolved through the single model relation to a thing already in the statement, or the statement is rejected. The earlier context rule, which introduced a new unrelated thing, is withdrawn.
- **Consistency:** a tree that gives one thing two values of a single-valued property is rejected.
- **Acceptance of a layer:** a rewriting layer is admitted to a tier only on unseen statements and a blind attack set, judged from the trees. Results on the statements it was developed against are not evidence.
**Alternatives:**
- Trust "exactly one reading" — every wrong accept found in rounds 8 to 11 was a unique reading.
- Fix each rule as defects are found — three successive layers each produced new ones.
**Rationale:** A check on the result catches errors without knowing how they arose. On the earlier sets (in-sample for these fixes) conservation removed 10 wrong or ambiguous accepts produced by three different layers. It adds none provided a failing reading rejects the whole statement: discarding only the failing reading and accepting what was left produced 6 new accepts, all wrong, so that form is excluded.
**Trade-offs:** Conservation sees missing and surplus words, not words connected to the wrong thing; it is necessary and not sufficient. Its own word list and tree reading must be complete: gaps both hide wrong accepts and reject right ones (19 right accepts lost on fresh statements, 17 through such gaps). "No invented things" and "consistency" are specified from the round 11 residue and are not yet built.
**Depends on:** D4, D7, D25
**Sources:** experiments-round8.md; experiments-round9.md; experiments-round10.md; experiments-round11.md; exp3/round11/safety-rules.md; exp3/round11/eval/judgement-r11.md
**Evidence:** Round 11, fresh statements, conservation and construction rules together: wrong accepts 16 → 5 (5.4% → 1.8% of accepted). Only 3 of the 11 removals were by design (dropped names); 8 went because the check's word list lacked `in`, and are the context rule again, as are 4 of the remaining 5. Fresh attack set: 14 → 10 wrong of 51 → 41 accepted, with 1 wrong accept added by a construction rule. In-sample: of 97 earlier wrong or ambiguous accepts, 17 remain.
**Status:** captured for conservation and the construction rules; provisional for "no invented things" and consistency

## Superseded approaches

Two earlier decisions are superseded by D2 and are kept here for the record only.
- **Typed mixfix grammar with a generic chart parser.** Templates declared a return type, slots declared the type they accept, and a chart parser ran over lemmatised tokens with declared precedence. Superseded because recursion is carried by the outline, so no chart parser is needed. Typed slots and a tree-shaped result survive in D4 and D10.
- **A purpose-built grammar engine with feature unification**, borrowing the abstract/concrete split of Grammatical Framework, the construction and anaphora rules of Attempto Controlled English, and the "conclusion if conditions" form of Logical English. Superseded because schema-like English is acceptable and does not need agreement or relative-clause machinery. Adopting Grammatical Framework or the Attempto parser as a run-time dependency was also rejected (a Haskell toolchain and a Prolog runtime respectively). The "conclusion if conditions" form survives as the `Definition:` keyword.

## Constraints

- **No model at run time.** Execution is structural mapping only. All clause and outline matching happens at authoring or registration time; consumers run only compiled output. Models write text and propose variations (D11). A model's extracted values are never used as meaning.
- **Surface style.** Schema-like English. Naturalness of flow is not a goal. Minor variations of the same clause are accepted; overall structure must match. Arbitrary prose is not accepted.
- **Ambition bounded by practicality.** The range of what can be expressed (quantifiers, time windows, negation, cross-clause reference, sequences) is as wide as is practical to implement and maintain, and is built up incrementally. Working test: a new clause shape or keyword is added as registered data (pattern, typed node, compile rule) with no change to the matching engine.
- **Reuse.** The existing template-registry tiers, variation learning, trace output and corpus tooling are reused in preference to parallel machinery.
- **Repository rule.** The platform repository has no dependencies on other casehub repositories (D18).
- **Drools sequencing is upcoming.** Known shape: a sequence is one logic circuit followed by another; a circuit is an AND / NAND / OR / XOR combination of event patterns; windows and absence windows are placed over these; sub-sequences nest; repetition counts apply to sequence elements. To confirm when the feature lands: events inside one circuit match in any order; a window can scope a whole sequence or a single step; NAND and absence are meaningful only within a window or between two steps.

## Governing principle

- **Mechanical application at run time.** The aim is as much mechanical application as possible at run time, when data is matched. Model effort is spent ahead of time to make run time mechanical: writing and normalising rules into the canonical form (compiled once, executed with no model); generating shapes, equivalences and variations in advance so that text arriving at run time matches structurally; and, when run-time text misses, proposing a variation that is admitted and registered so the same phrasing matches mechanically from then on. The measure of success is the share of run-time matching done with no model call, and that share should rise over time. Consequence: deterministic coverage of variation (built-in equivalences, generated verb forms, typed-constituent paraphrase, single-reading compound sentences) is not a convenience — it is what keeps models out of the run-time path for text data such as normative statements; model-based validation and normalisation belong to authoring.

- **No ambiguity.** A text is accepted if and only if it has exactly one reading; a text with two or more readings is rejected with the readings shown; nothing is resolved by guessing or by preference order. This is the single rule behind clause matching (uniqueness after type-checking), phrase resolution, reference resolution, compound sentences, pronouns and plurals. Flexibility of any kind — paraphrase, pronouns, several statements or subjects in one item — is admissible exactly when it leaves one reading. Consequences: the candidate generator must be generous (a reading that is not generated cannot be detected as a rival); adding text or model members may turn an accepted text into a rejected one but must never change the meaning of a text that is still accepted; specific discourse rules are implementation of this principle, not additions to it. Tested in round 6 (D22). It does not protect against a layer that produces one wrong reading: round 8's wrong accepts were all unique readings, so each rewriting layer also needs an attack test.

- **Models at authoring time: creation, validation and normalisation.** A language model may write the prose, and a language model may validate and normalise prose: detect ambiguity (for example "it had a dog"), list the readings, and rewrite unambiguous free prose into the canonical form. This is acceptable because it happens at authoring time; the canonical form is still checked deterministically, the typed tree is what is stored and executed, and no model runs at run time. It relaxes the earlier position that the deterministic layer alone must carry all tolerance: the deterministic layer needs to accept the canonical form and cheap built-in equivalences; wider paraphrase, pronouns and compound sentences can be handled by the normaliser. Risks to measure: a normaliser that changes meaning while rewriting; ambiguity that the model fails to flag (published results report model judges skewing towards acceptance and missing omissions); correlated errors when the same model writes and validates. Mitigations available: canonical text shown beside the original, an independent validating model, boundary examples and author-supplied expected cases. Tested in round 7 (D23).

## Later stages

- **Stage 2 — inference built up over time.** A rule defines a policy; evaluating it establishes something that other rules can use. The first stage already has the surface seed of this: a `Definition:` names a condition and other rules use the term as a clause or modifier. Stage 2 would design what stage 1 leaves out: how established conclusions are held and withdrawn (derived facts with truth maintenance versus queries evaluated on demand); definitions that depend on other definitions, in layers; conclusions that persist or expire over time; recursion; rules reacting to the effects of other rules; and how a reader is shown why a conclusion holds (the chain of policies behind it). Not designed or tested in stage 1. Known inputs: the external corpus has 28 definition examples and 5 recursive ones; the Drools module currently lacks the truth-maintenance dependency (experiments-round2.md §C.1).

- **Relation to the qhorus normative layer.** The normative layer in qhorus is in essence a basic rule engine: it matches agreements and acceptances written as structural sentences. It is the nearest existing relative of this work and shares the matcher. Two consequences to examine: (1) weaknesses found in the matcher for rules (trailing text dropped, tense and modality erased by lemma matching, negation swallowed into slots, score not a completeness signal) may apply there, with higher stakes because its input is free text and a match can record a commitment; (2) the strict matching mode and the critical / content / ignorable word classes may be a shared foundation, and the normative layer is a candidate consumer of typed clause shapes. Under investigation; not yet a decision.

## Open items

These are not decisions. Each needs design or an experiment.
- Date-to-date comparison ("within 7 days of each other").
- Filtered and windowed aggregates.
- Recency and superlatives: "most recent", "the only", "no other". Each hides a negated self-join.
- A correlation clause: "the same product", navigation-style joins, "another".
- Numeric change ("drops below").
- Reverse possession ("a customer has an order" when only the order refers to the customer).
- A form for stating facts, as opposed to conditions (round 7: 16 items handled three different ways; rounds 6 and 8 used fact items for named people without a schema form).
- Schema wording gaps: inclusivity of "between"; an inclusive "at least N ago"; date comparison against a literal date; whether one line may introduce and refer (D7).
- Two contradictory state words stacked on one thing ("the invoice is overdue paid") and contradictory values ("brown and black hair") are accepted.
- Tokeniser for rule namespaces: the shared tokeniser costs about 60 times the matching, for tags and lemmas the rule path does not use.
- Adjacent variables in complete-match mode; a registration lint suited to typed shapes.
- Diagnostics design: nearest shape, the reason for rejection, and what is available. Round 5: a diagnostic must never suggest a rewrite that drops a critical word. Round 6: listing readings is clear at two and unusable at eleven.
- Symmetry detection for the ordering chain (D9).
- Collapsing boundary examples for large rules (D14).
- Default admission strategy for variations (D11): review, or exact-wording variations only, until the further checks are built and attacked.
- The structural pre-pass (D24): implement the construction rules and re-attack.
- Flexible tier (D25, D26): build "no invented things" and the consistency check, complete the conservation word list and tree reading, then re-measure on new statements and a new blind attack set. Until then the flexible tier is not used where a wrong reading has consequences.
- How often run-time statements repeat, which decides how far exact-statement entries (D11) raise the mechanical share: not measured.
- A form for stating the type of a named thing (`Globex is a company`); whether an event noun without an event clause denotes the event.
- Perfect tense read as a state (`has departed`); a gendered pronoun bound against gender; a one-word property match across types.
- Subscription-engine findings from the round 9 expression probe (MVEL variable typing from first event, missing imports, lambda cache corruption, JQ and `java.time`, a throwing filter failing `publish`): to be raised as issues.
- Experiment not yet run: the authoring loop with reject-and-retry against a real parser (D1).
- Drools defect to report: an inline `over window:time(T)` above Integer.MAX_VALUE milliseconds fails to compile in the executable model; the classic compiler builds it.
- Drools defect to report: a binding shared across `or` branches of different patterns crashes the executable-model compiler (ArrayIndexOutOfBoundsException).
