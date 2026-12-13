# Decisions — issue-1015-nl-compositional-layer

A structured, schema-like English for business rules and for statements agents exchange at run time. Models write it, people read it, and it is matched deterministically to a typed tree compiled to Drools and to expressions, with no model in execution. Each decision states its evidence and its class: unseen or adversarial, in-sample (developed against, or corpora written by the experimenter), code reading, or argument. Files under **Sources** without a path are in `explorations/`. **Depends on** names only decisions a choice builds on, without cycles.

## D1: Authoring contract — strict, model-authored text

**Choice:** The language is a controlled natural language with a deterministic checker. Text written by a language model against a published schema (outline keywords, clause shapes, the lexicon for the target model) is the design centre. Ambiguous or unparseable input is rejected with a diagnostic and rewritten by the author model; it is never resolved by guessing. Readers are people; writers are models. Rules reach the checker through the authoring pipeline of D23; statements arriving at run time are matched with no model by D24 and D25.
**Alternatives:**
- Tolerant inference over free prose (learned composition, guessed coreference) — one accepted text could then have more than one meaning, or change meaning as learned state changes.
- Direct human editing as a supported authoring path, with the model-authored premise dropped — rejected. No authoring aid or tolerance is designed for human writers, and the design does not depend on one.
**Rationale:** Readable text with mechanical execution underneath holds only if every accepted text has exactly one meaning. A model author can be given the schema and can rephrase after a rejection, so robustness comes from the generate, check, reject, regenerate loop and not from parser tolerance.
**Trade-offs:** No guided editor and no free-text path. The authoring schema is a published artefact that must be generated from the keyword set, the clause shapes and the lexicon. Diagnostics must be good enough to drive a rewrite; today they are weak (Open items).
**Sources:** casehubio/platform#1015; exp3/schema-v1.md; exp3/schema-v2.1.md; experiments-round1.md (experiment 3); experiments-round2.md §A; experiments-round3.md; experiments-round8.md
**Evidence:** In-sample, one run each. A smaller model wrote 36 intents from schema v1 alone, first attempt: 25 expressed, 7 partial, 4 stretched, self-assessed (round 2 §A). Round 3, independent author and judge, prototype checker: rewriting from diagnostics gave correct or minor meaning for 55 of 60 supported requests, none of 66 mis-bound. Round 8 (unseen for the built-in layers): writers given the schema matched 149 of 240 first-choice phrasings (62%), without it 100 of 240 (42%). Reject-and-retry against the real checker has not been run.
**Status:** captured

## D2: Surface form — outline outside, one flat clause per line inside

**Choice:** Three layers.
1. An outline with a small closed keyword set and indentation carries composition, nesting, scope and sequencing. It is parsed line by line. Keywords (as in schema v2.1): `Rule:`; `When all of the following hold:` or `When any of the following hold:`; `then:`; the groups `all of:`, `any of:`, `none of:`, `exactly one of:`, `at least N of:`, which nest; `not: <clause>`, one clause on the same line; `Definition: <term> if all of the following hold:` (or `if any of the following hold:`); and the sequence keywords of D17.
2. Each outline line is exactly one flat clause in schema-like English, matched against registered clause shapes (D4). A clause contains no "and", "or", "if", "unless" or relative clause; groups and extra lines are used instead.
3. Noun phrases inside a clause are resolved against a lexicon derived from the data model (D3, D5).

Within a rule, overall structure must match; clause wording varies only through D20, listed patterns and lexicon synonyms. Rule text is authored: nothing learned at run time (D11) applies to it. Run-time statements outside an outline are rewritten to flat clauses or rejected by D21, D22, D24 and D25. Readers see the canonical outline rendered from the stored tree (D10), with boundary examples (D14). There is no fluent-prose rendering layer.
**Alternatives:**
- A chart parser with a feature-unification grammar — reaches flowing multi-clause English, but requires owning a grammar engine and an English construction grammar (Superseded approaches).
- Flowing prose generated from model-emitted trees, with no parser — the text is no longer an authored artefact, and round-trip checks on fluent text are leaky.
- Outline as a YAML dialect — rejected. YAML plain scalars silently alter authored text (` #` starts a comment; some parsers coerce `no` and `on`), keywords that carry data (`at least 2 of:`) become weakly validated keys, and a keyword parser is still needed for the clause text.
- Drools DSL sentence templates (`.dsl`) — a cautionary precedent, not an option: line-by-line expansion, greedy capture to end of line, and no composition into `accumulate` or across two sentences about one entity.
**Revised:** "only minor variations accepted" for all text — rounds 5 to 11 added run-time layers; unchanged for rules.
**Rationale:** Ambiguity in English lies mostly in how clauses combine and refer to each other; explicit structure removes it. Flat clause matching with variation already exists in the registry. Each layer has precedent (IBM BAL list forms and Logical English indentation for and/or scope; grammar-times-lexicon generation; models writing into a controlled sublanguage).
**Trade-offs:** Rules read as structured outlines, not paragraphs. The schema still lacks several constructs that real rules use (Open items).
**Depends on:** D1
**Sources:** D6-exploration.md; D6-risk-mitigations.md; exp3/schema-v1.md; exp3/schema-v2.1.md; exp3/authored-round1.md; exp3/authored-round2.md; external-rule-corpus.md (§2.4, §4 items 7 and 12)
**Evidence:** In-sample: outline to tree to DRL ran end to end through the real `DroolsGanglion` (experiment 2, 21 tests, small hand-made model); 105 of 116 clauses authored independently, labelled by the experimenter, matched as flat clauses with 0 mis-binds (experiments-round2.md §B). Rejected alternatives are by argument and literature.
**Status:** captured

## D3: Vocabulary — lexicon derived from the data model, grammar domain-independent

**Choice:** Two separately owned parts. The clause shapes and keywords (comparisons, possession, quantifiers, aggregates, dates, generic navigation such as "the <property> of <entity>") are authored once and are independent of any application. The lexicon (type names, property names, enum values, relations) is derived mechanically from the model descriptor (D6): identifiers are split into words (acronym-aware), enum values are lower-cased, plurals come from rules, an irregular and same-form table and a per-model override. Navigation is type-checked against the model. Number is checked; verb agreement is strict (a closed table of verb pairs plus the model's event verbs). Value aliases are declared in the model; a misspelt value is rejected with the closest value named, never corrected. Optional word-level overrides cover badly named members and synonyms; once registered they are fixed. Action phrases with their preposition frames are authored vocabulary.
**Alternatives:**
- An authored sentence per model member — every member times every access form is hand-maintained and drifts from the model.
- A model-written sentence per member at registration — the same stored artefact with a cheaper author; still N sentences that drift.
- Loose agreement — added 11 wrong accepts on the round 5 probes.
**Rationale:** What is stored per member is a word, not a sentence. Sentences come from shapes combined with the lexicon, so one entry serves every access form (read, possessive, comparison, aggregate). The lexicon is a function of the model, so it is regenerated on model change, not maintained.
**Trade-offs:** The quality of derived words depends on naming in the model. Overrides and action phrases are a small authored vocabulary that needs review. A defined term that equals an enum value ("active") is ambiguous; this is caught by a registration lint (D4).
**Depends on:** D6
**Sources:** experiments-round1.md (experiment 1); experiments-round2.md §B (small items); experiments-round5.md; code-verification.md (no identifier-to-words splitter on the runtime path)
**Evidence:** In-sample, small hand-made models. Derivation needed no word overrides and one type-level override (BigDecimal read as money). Round 5: before the tables, 7 of 26 plural probes and 3 of 35 agreement and number probes were wrongly accepted; after, none, and strict agreement added no wrong accepts. Acronym splitting and irregular plurals on real classes are untested.
**Status:** captured

## D4: Clause matching — complete match over all slot alignments, uniqueness after type-checking

**Choice:** A clause is matched against the registered clause shapes by a complete-match query, then each captured slot is resolved by the phrase resolver (D5).
- **Acceptance and enumeration:** a match is accepted only if all required elements of the shape are matched and all input tokens are consumed; the match score is not used. Every slot alignment is enumerated (each position where a slot's following literal occurs is tried) and the resolver prunes. The registry returns all matches, not the best one.
- **Uniqueness:** all complete matches are resolved, type-checked, normalised and compared as trees. Exactly one distinct tree is acceptance; none is a rejection; two or more different trees is an ambiguity rejection. The same rule applies inside the phrase resolver.
- **Normalisation:** equivalent tree forms become one form before counting or storing (state word as modifier or clause; converse comparisons; `is`/`equals`; zero count and `none`; for whole numbers only, `over n` and `at least n+1`).
- **Literals:** the literal words of a shape are compared on surface form, not lemma; variation in them comes from the closed word classes of D20 and listed patterns. Quoted text, money, numbers, percentages, ISO dates, durations and hyphenated terms are each turned into a single token before matching.
- **Where it lives:** a new matching mode beside the existing one: about 140 added lines across the matching-strategy interface, `StructuralMatcher`, `SvoMatchingStrategy` and `NlpTemplateRegistry`, plus a pre-tokeniser. It reuses the pattern syntax, template and namespace model, compile step and index, and bypasses the regex tier, keyword filter, discrimination trie, greedy match, scores, near-miss, `CollisionDetector`, traces, lemmas and part-of-speech tags, each measured to be wrong or not meaningful for typed shapes. Variation seeding and the adaptive fallback must not run on rule namespaces. A per-clause step cap guards against adversarial input.
- **Shapes:** shapes that overlap structurally are partitioned by subject type, so that type-checking separates them. Registration lints reject a defined term that equals an enum value, and an optional element directly after a variable.
- **Typed nodes:** a post-match binder keyed by (namespace, template name) turns the registry's string-map result into a typed node. The registry's result type is unchanged. Value parsing (numbers, money, durations, dates) is part of the binder.
**Alternatives:**
- The existing best-match matcher with a strict score threshold — rejected. It ignores trailing tokens, treats running out of tokens as a break and not a failure, and captures greedily to the first anchor word.
- Greedy capture plus a lint that bans anchor words in names — forbids 9 to 17 of 63 names in the test model, including "last payment date", and the banned set grows with every shape. A lexicon-first scan before greedy capture breaks on boolean-style names ("is active"), which swallow the shape's own "is".
- Lemma comparison of literals — accepts other tenses and nonsense ("was overdue", "is great than").
- Expanding every model member against every shape into concrete templates — template count multiplies with the model, and each addition risks a collision.
- Changing the registry to return typed nodes — string maps are used by match results, fixtures and generation; a binder costs less.
- No normalisation — 62 or 63 round 8 statements with one meaning and two tree forms would be rejected as ambiguous.
**Rationale:** The template count stays proportional to the grammar, not the model. Silent mis-binding (partial matches, dropped trailing text, greedy capture, first match wins) is closed by requiring complete matches, enumerating alignments, and counting uniqueness over well-typed, normalised results. More than one shape usually matches structurally, so uniqueness after typing is the mechanism, not a safety net.
**Trade-offs:** Small additions to `StructuralMatcher` (alignment enumeration; a `complete` flag on the trace result) and an all-matches query on the registry. Enumeration costs about 455 alignment calls per clause on average (maximum 1,127) in the prototype, mean 237 steps (maximum 1,092) on the real matcher, under 1 ms. Uniqueness relies on shapes being partitioned by subject type; the unpartitioned case was not measured.
**Depends on:** D2, D3, D5
**Sources:** experiments-round1.md (experiment 1); experiments-round2.md §B; experiments-round4.md; experiments-round8.md; code-verification.md; platform/template-registry-nlp-svo/src/main/java/io/casehub/template/registry/nlp/svo/StructuralMatcher.java (`match`, `captureClause`, `matchWithTrace`); platform/template-registry/.../nlp/NlpTemplateRegistry.java (`matchInNamespace`)
**Evidence:** In-sample; corpora and expectations by the experimenter. 100 of 100 on the first corpus (raw matcher 90, 4 wrong accepts); 259 of 263 on a harsh model with 0 wrong accepts and 0 mis-binds; 13 to 30 shapes kept 100 of 100. Round 4, real matcher, 46 patterns, 506 clauses: structural matches mean 1.4, maximum 3; after typing 482 one tree, 24 none, none more than one; existing tests unchanged.
**Status:** captured

## D5: Phrase resolution — one grammar resolved against an expected type

**Choice:** The content of a slot is parsed by one phrase grammar, `article? count? modifier* head label? chain`, where the chain is an of-chain or a possessive chain. It is resolved against the lexicon with the type the slot expects. All parses are produced and exactly one must survive. Two things sit beside the grammar: a relation lookup for window clauses ("has had no payment in 90 days" needs the related fact and its date property), and a sub-grammar for aggregates and "N times <property>". Precedence rules are written down: literal first; a type-anchored parse beats a bare property; uniqueness per slot, with no disambiguation across slots; a state word must belong to exactly one enum property; a property phrase beats the element type in "has"; no navigation through a list; a single capital letter after a noun is a label (D7); a value slot takes its expected type from the subject. A count that precedes a noun ("has at least 3 overdue invoices") is split in the binder, because adjacent variables are refused by the matcher.
**Alternatives:**
- Three separate resolvers (navigation and literals; quantified noun phrases; related facts), as first built — the same behaviour restated as one grammar is smaller and has explicit precedence.
- Conditions embedded in a phrase (relative clauses) — reintroduces the nesting that D2 moved into the outline.
**Rationale:** One grammar with an expected type keeps resolution deterministic and makes ambiguity visible as more than one surviving parse.
**Trade-offs:** The phrase resolver is the main new matching code. The aggregate sub-grammar is not built. Number-to-money coercion is allowed one way only, and only once the descriptor carries currency and unit (D6).
**Depends on:** D3, D6
**Sources:** experiments-round1.md (experiment 1); experiments-round2.md §B
**Evidence:** In-sample: the single grammar reproduced 100 of 100 on the first corpus and 112 of 116 on the independently authored corpus. The relation lookup was exercised; the aggregate sub-grammar is specified, not built.
**Status:** captured

## D6: Model descriptor — platform descriptor, reflection provider first, accessors per consumer context

**Choice:** A platform-owned descriptor of the data model with a provider interface. It holds types, properties with value type, cardinality and nullability, enum values, and relations with their direction. Each member carries a stable identity that the tree refers to (D10). Members also carry a unit or granularity (whole dollars or cents, the finest storable step) and a currency for money. Each entity type declares a stable, comparable identity. The first provider derives the descriptor from Java classes by reflection. It stores no accessor strings: each consumer context derives its own path from the member, because the contexts expose different roots (subscription filters: a map built by reflection over the event; RAS expression rules: the CloudEvent envelope, payload under `data`; RAS Drools: the CloudEvent plus extractor-produced objects).
**Alternatives:**
- The existing `EventTypeDescriptor` / `EventFieldDescriptor` — flat, with free-string type hints, no enum values and no entity links; cannot support navigation.
- JSON Schema as the canonical form — a validation language, not a domain model; entity identity, references and inverse relations would all be extensions.
- Accessor strings stored on the descriptor per expression language — the same language has different roots in different consumers, so the language alone does not determine the path.
**Rationale:** The descriptor is the one structure that lexicon derivation (D3), type-checking (D4, D5), compilation and boundary examples (D14) all read. Units are needed because Java primitives carry none; a comparable entity identity is needed for the ordering chain of D9.
**Trade-offs:** A new descriptor and provider to maintain. Types with no Java class need another provider later. One accessor derivation is needed per consumer context.
**Sources:** code-verification.md; experiments-round1.md (experiments 1 and 4); experiments-round2.md (§B small items, §C.3, §D granularity); experiments-round9-expression.md; platform/subscriptions/.../engine/SubscriptionEngine.java; ras/runtime/.../ExpressionRulesGanglion.java; ras/runtime/.../CloudEventExpressionContext.java; ras/ras-drools/.../DroolsGanglion.java
**Evidence:** Differing fact models by code reading. Unit, currency and comparable identity in-sample (a granularity declared too coarse missed 10 mutants; the ordering chain needs a comparable id); nullability from the round 9 expression probe. The descriptor is not built.
**Status:** captured

## D7: Reference and binding — articles, letter labels, block scope

**Choice:**
- **Introduce and refer.** "a" / "an" introduces a thing; "the" refers back to the single thing of that type in scope. One clause may introduce two things ("a customer has an overdue invoice"). `there is a <type>` introduces a thing and asserts nothing else. A definite with two or more unlabelled candidates is rejected; there is no nearest-wins rule. A second unlettered `a <type>` of a type already introduced is rejected (letters, or `another` for exactly two).
- **Same line.** A reference binds to the thing introduced on its own line (`a car's odometer is over the car's service mileage` is one car).
- **No antecedent.** A definite phrase with no antecedent resolves through the single model relation to a thing already present, or the text is rejected; no unrelated thing is introduced.
- **Labels.** When two or more things of one type are needed, each is introduced with a single capital letter after the noun ("an order A") and referred to by noun and letter ("order A"). A single capital letter directly after a noun is always a label and is never read as the article. Things with different labels are always different things.
- **Scope.** A thing is visible to later lines of its own block and to blocks nested in it. `all of:` shares the scope of its parent. Something introduced inside `any of:`, `none of:`, `exactly one of:`, `at least N of:` or `not:` cannot be referred to outside that item, and each item of such a group is separate: a second item cannot see what the first introduced. An introduction is never moved out of a `none of:` or `not:`. Navigation ("the customer of the invoice") is a path from a thing, not a new thing.
- **Pronouns and names** are accepted only within one item, when exactly one reading remains (D22); never across lines or items.
**Alternatives:**
- Recency-based resolution among several candidates — a guess, which D1 forbids.
- Rejection whenever two things of one type are in scope, with no labels — comparisons between two instances become inexpressible.
- Digits as labels ("invoice 1") — collide with numeric values.
- Free author-chosen names declared in a separate block (IBM BAL `set 'flight1' to …`, DRL `$c1`) — a declaration layer that a letter after the noun avoids.
- Distinctness left to an explicit inequality — the norm elsewhere, and a documented source of rules that fire once per permutation.
- A context rule adding `there is a <type>` for an unintroduced `the <type>` — 20 wrong accepts in round 8 (same-line reference read as a second thing); 4 of 5 wrong accepts on fresh statements in round 11, 8 more hidden.
- No pronouns at all — safe, but pushes ordinary fact statements to a model (D22).
**Revised:** "pronouns are not supported" (round 6); the experimental context rule for definites (rounds 8 to 11, withdrawn).
**Rationale:** Cross-clause reference is the crux named in #1015. The outline makes scope explicit, so the rules reduce to rules about blocks. Every rule system surveyed needs an explicit naming device as soon as two things of one type appear; a letter after the noun (as in Logical English) reads as English without a declaration.
**Trade-offs:** Labels add one surface form. A thing needed both inside and after a group must be introduced before the group. Counts give no handle on individuals. Schema v2.1 has `another` (exactly two), `have the same <property>` and `has no other`; "the only" and same-line reference are not in the schema (Open items).
**Depends on:** D2, D5
**Sources:** exp3/schema-v1.md; exp3/schema-v2.1.md; exp3/authored-round2.md; experiments-round1.md (experiment 2, reference rules); experiments-round2.md (§A, §B); experiments-round8.md; experiments-round9.md; experiments-round11.md; external-rule-corpus.md (§2.2, §4 items 1 and 4)
**Evidence:** In-sample: authors used letters unprompted for 2 to 3 entities; the 3 baseline mis-binds were all a label "A" read as the article, fixed by the label rule; block scope and two-candidate rejection ran in the experiment 2 parser; same-line binding (round 9) removed all 20 round 8 wrong accepts. Adversarial (round 9): a repeated unlettered `a customer` was accepted; its rejection is not built. "No antecedent" resolution is specified, not built.
**Status:** provisional (second-unlettered rejection and no-antecedent resolution not built)

## D8: Firing — a thing is for-each only if an action refers to it

**Choice:** A thing introduced with "a" / "an" is for-each only if an action refers to it. Otherwise it is existential: it constrains the match but does not multiply firings. A rule fires once per combination of the things its actions mention. `any of:` never multiplies firings. For "a customer has an overdue invoice": with the action "escalate the customer" the rule fires once per customer; with an action that mentions the invoice it fires once per invoice. Firing over time is not designed (no "once per" control, per-event against per-account firing, episodes or re-arming); there the engine's match behaviour stands.
**Alternatives:**
- Once per combination of everything the conditions introduce (the wording in schema v1) — "escalate the customer" would fire once per overdue invoice (3 firings against 1 observed for a customer with 3 overdue invoices).
- Left to the engine — Drools splits `or` into sub-rules and runs the consequence once per true branch, so meaning would follow the emitted DRL.
**Rationale:** What the actions act on defines how many times the rule acts. This is readable from the outline and independent of how many things the conditions happen to mention. IBM's guidance records the same distinction (a variable fires per item; a quantifier fires once) as a common authoring error.
**Trade-offs:** Adding an action that mentions another thing changes the firing count. The redundant-condition lint (D14) depends on this rule. The bar at this stage is that an authored rule matches and fires. Rule chaining — rules reacting to facts or state produced by other rules — is out of scope and is not a design or test criterion (Later stages).
**Depends on:** D7
**Sources:** experiments-round1.md (experiment 2, open question); experiments-round2.md §C.2; experiments-round3.md (finding 1); exp3/schema-v1.md; exp3/schema-v2.1.md (Firing); external-rule-corpus.md (§4 items 1 and 3)
**Evidence:** In-sample, observed on hand-written DRL probes (tests log observations rather than assert; experiments-round2.md §C.2). The outline-to-DRL generator has not been extended to emit it.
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
**Evidence:** In-sample, observed on hand-written DRL in a raw KieBase (tests log observations rather than assert). The rules are specified, not implemented in a generator.
**Status:** captured

## D10: Stored form — typed tree is authoritative, minimal lifecycle

**Choice:** The parsed, typed tree is what is stored and compiled. The original text is kept as provenance. Text shown to readers is regenerated from the tree. Tree nodes refer to model members by the member's stable identity in the descriptor (D6) and to clause shapes by registered name. A stored rule has one of three states: active, rejected, or suspended. Loading fails closed: a rule whose tree no longer resolves against the current descriptor or registered shapes, or which no longer compiles, is suspended and reported, and is not run.
**Alternatives:**
- Text authoritative, re-parsed on load — the meaning of a stored rule would depend on the state of the registry at load time.
- A seven-state lifecycle with per-artefact path manifests and load-time checks in every consumer — rejected for now; no experiment or current consumer needs more than the three states.
**Rationale:** Accepted patterns grow (D11) and model changes alter what text is accepted (D22); a later addition could make accepted text ambiguous or bind it differently. With the tree authoritative, meaning is fixed when the rule is accepted. Renamed words change how a rule reads, not what it means.
**Trade-offs:** Removing a clause shape or model member that stored trees refer to suspends those rules until they are rewritten. Rendering tree to text is required in addition to parsing.
**Depends on:** D4, D6
**Sources:** D6-risk-mitigations.md; code-verification.md (variation learning changes the registered patterns); experiments-round6.md
**Evidence:** By argument only; not exercised. Tree-to-text rendering as a component, reload and fail-closed load have not been run. Round 6 (in-sample) observed model additions turning accepted items into rejected ones, the case the authoritative tree guards against.
**Status:** captured

## D11: Learned additions — pluggable admission strategy, automatic only for exact-statement entries

**Choice:** The existing template-registry approach is reused. Matching is deterministic. A run-time statement that no tier matches is unmatched for that occurrence. Normalising it with a model is a separate step outside the match: the model maps the statement to canonical text or proposes an addition; once admitted, the addition is registered and the original text is matched again under D4, so later occurrences match without a model. Whether a consumer may instead wait for that normalisation and use its result for the current occurrence is not decided (Open items). Values extracted by the model are never used as meaning. Learned material (exact-statement entries, aliases, variations) applies to run-time statement namespaces only. Rule text is authored: a rejected rule is rewritten by its author model against the schema (D1), and nothing is learned from it; variation seeding and the adaptive registry stay barred from rule namespaces (D4). Admission is a pluggable strategy, set by how far one wrong judgement spreads:
- **Exact-statement entry** (one statement, literal values free, mapped once by a model to canonical text): admitted automatically by default; an error affects that statement only.
- **Anything that generalises** (a lexicon alias, a pattern with slots): review in every environment, until a re-attack shows a class of them to be safe.
- Governed environments may review exact-statement entries too. Review builds on the work-item product, outside the platform core. A reject-only strategy falls out of the same plug-in point.
Variations are for one-clause synonymy only; structural variety is D24.
**Alternatives:**
- Automatic admission of variations that pass mechanical checks (existing shape, variables preserved, collision check, origin then matches uniquely; in round 8 also critical-word classes, regression corpus, mutation probe), as the default — 5 of 28 learned variations and 10 seed families accepted a wrong meaning under attack (learned: 18 wrong, 9 ambiguous in 172 attacks), all having passed every check.
- Variations as the main source of run-time coverage — 288 of 504 round 8 misses spanned more than one clause; learners declined 282 of 377 as beyond the format; 433 seeds added 22 key-tree matches, 28 learned variations 47.
- The existing fallback behaviour, which returns a match using fields the model extracted — a model would decide meaning.
- Review for everything — hand maintenance for every deployment; available to governed environments.
- Three admission classes, per-slot-type confirmation counters (K = 3) and a re-parse of every stored rule on each admission — no experimental basis.
**Revised:** automatic admission of variations by default — round 8 attack (above).
**Rationale:** Governance needs differ per deployment, so the policy is a plug-in point. An exact-statement entry cannot spread an error beyond its statement; a pattern or alias can. D10 protects rules already accepted from later admissions.
**Trade-offs:** Mechanical checks test form, not meaning (failures seen: words dropped by the rendering, an invented pronoun, one relation mapped to another, a thing in a date slot). Seven further checks are proposed (experiments-round8.md), neither built nor attacked. How far exact-statement entries raise the mechanical share depends on how often run-time statements repeat, which is not measured. A new clause shape is not learned: it needs a typed node and a compile rule and is added as registered data (Constraints).
**Depends on:** D1, D4, D10
**Sources:** code-verification.md (`AdaptiveTemplateRegistry.adaptiveFallback`, `tryRegisterVariation`; `CollisionDetector`); platform/template-registry-llm/.../AdaptiveTemplateRegistry.java; experiments-round7.md; experiments-round8.md; exp3/runtime/adversarial/adversarial-report.md; experiments-round10.md; experiments-round11.md
**Evidence:** Reuse points by code reading. Automatic variation admission: adversarial (round 8, one adversary; the critical-word slot guard held in all 316 attacks). Exact-statement default: rests on round 7 normalisation results (in-sample; 0 meaning changes in 207) and on argument; not built and not attacked.
**Status:** captured

## D12: Persistence — no new durable stores now

**Choice:** No new durable store is introduced. Admitted entries (D11) and rules are held in memory and saved through the registry's existing export. Consumers hold their compiled output.
**Alternatives:**
- A grammar store and a rule store, each with an interface, in-memory and JPA implementations, per-tenant overlays and durable versions — rejected for now; it is a large body of machinery with no experiment or consumer behind it.
**Rationale:** What must be stored, at what scope and with what versioning depends on how admission behaves in practice, which is untested.
**Trade-offs:** Admitted entries do not survive a restart unless exported. Where they are stored, at what tenant and model-version scope, and what happens to them when the model changes are open (Open items; #1022).
**Depends on:** D11
**Sources:** code-verification.md (variation learning and seeding in the registry)
**Evidence:** By argument only; not exercised.
**Status:** captured

## D13: Evaluation — one evaluator of the tree

**Choice:** One evaluator runs a typed tree against a set of facts at authoring time. It serves two uses: generating and checking boundary examples (D14), and running author-supplied expected cases (small fact sets marked fires or does not fire). It never runs at run time.
**Alternatives:**
- A second "reference" interpreter, with every case compared three ways (intent, reference, each compiled artefact) — rejected; a second implementation of the semantics to maintain. One evaluator is needed in any case for boundary examples.
- Expected cases run only against compiled artefacts — boundary enumeration still needs evaluation over the tree.
**Rationale:** Boundary examples need thousands of evaluations per rule in milliseconds, which only an in-process evaluator gives. Readable text alone does not expose operator-level errors, so cases written from intent are a useful mechanical check.
**Trade-offs:** The evaluator and a compiled back end can disagree, and no cross-check between them is defined. When one model writes both the rule and its cases, their errors are correlated.
**Sources:** experiments-round1.md (experiment 4); experiments-round2.md §D; D6-risk-mitigations.md (independent intent check)
**Evidence:** In-sample: an in-process evaluator for boundary enumeration ran in experiment 4 (171 mutants over 12 rules, milliseconds per rule). Running author-supplied expected cases: by argument only; not exercised.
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
**Evidence:** In-sample, 12 rules: 0 killable mutants lost; lints found seeded defects with no false positives. Readability was judged by the experimenter only; no reader test.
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
**Evidence:** In-sample: the second channel was observed preserving all actions in order in a raw session. The ganglion change is specified, not made.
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
**Evidence:** In-sample, hand-written DRL: the inline form fails at 25 days in the executable model and builds with the classic compiler; the declared window, temporal operators, `@expires` and timers compile at 90 days.
**Status:** captured

## D17: Sequencing — a working approximation modelled on Esper's event patterns

**Choice:** Event sequences are written with outline keywords over ordinary event clauses, with scope and meaning modelled on Esper's event pattern language. Followed-by is `in order:`, with a nested `in order:` for a sub-sequence. Logic circuits of events are the group keywords `all of:`, `any of:`, `exactly one of:` and `at least N of:` over event clauses, plus `not all of:`, a sequence-only keyword (not a general group). Schema v2.1's sequence section lists only `all of:` and `any of:` over event items; the other circuit keywords are part of this provisional approximation. Repetition counts are `N or more times:`, `N to M times:`, `exactly N times:` and `optionally:`. A window is `within <duration>`. Absence windows are `with no <event> in between`, and `no <event> within <duration>` for a timeout. The DRL compile rules for the upcoming Drools sequencing feature are deferred until its syntax is final.
**Alternatives:**
- Inline operators in one sentence ("A or B followed by C within 10 minutes") — precedence between or, followed-by and within is ambiguous; Esper's own reference devotes a section to how such patterns are misread.
- Selection and consumption policy fixed now as tree attributes with stored defaults — rejected for now; it fixes semantics before the target feature exists.
**Rationale:** A logic circuit is the grouping the outline already has, applied to events, so no new matching machinery is needed. Esper is the most complete documented model of the required range.
**Trade-offs:** Semantics may shift when Drools sequencing lands. Not fixed: which events a match selects and whether a pattern re-arms (Esper's `every`); contiguity (eventually or immediately followed by); whether a window can scope a single step; how steps are correlated to one entity (schema v2.1 uses `for the same <property>` or the model's default correlation).
**Depends on:** D2, D7, D16
**Sources:** exp3/schema-v1.md; exp3/schema-v2.1.md (Events and sequences); exp3/authored-round2.md; experiments-round2.md §C.6; external-rule-corpus.md (ESP examples; §2.4 sequence, repetition, every; §4 items 10 and 11)
**Evidence:** By argument and corpus survey. One exploratory probe: "A or B, then C within 10 minutes, with no D in between" is expressible today with `before` / `after` and `not`, written from the end event.
**Status:** partially-resolved — open semantics decided in sub-project 5 (casehubio/platform#1024):

| Question | Stage 1 decision |
|----------|-----------------|
| Which events a match selects | First complete sequence match in stream order |
| Re-arming | No re-arming (approximation); revisit with Drools sequencing feature |
| Contiguity | Non-strict (other events may appear between matched events) |
| Window scope | `within` scopes the whole sequence, anchored to the first event |
| NAND / absence inside a window | `with no X in between` only; absence timeout not compiled in approximation |

Compile rules for the Drools sequencing feature remain deferred until that feature's syntax is final.

## D18: Placement and compile targets

**Choice:** The platform repository holds the tree, the outline parser, the clause shapes and complete-match query, the lexicon builder, the model descriptor and its reflection provider, the admission plug-in point with the automatic (exact-statement) and reject-only strategies, the evaluator and the boundary examples, in new framework-neutral modules (`rule-language-api`, `rule-language`; names proposed). The RAS repository holds the Drools back end and the actions channel. The review strategy lives with the work-item product. Rules compile to DRL text, passed through `DroolsGanglionConfig.programmaticRules`. Single clauses compile to MVEL subscription-filter text, with two engine corrections (variable types from getter types; `java.math` and `java.time` imports); reverse navigation, counts over all things of a type and change clauses have no filter form. The tree is not registered as a new engine type and is not interpreted at run time.
**Alternatives:**
- Registering the tree as a new expression-engine type — needs edits to closed switches in RAS and subscriptions, and adds a run-time interpreter.
- Everything in RAS — subscriptions and other platform consumers could not use the layer.
- The Drools executable-model fluent API as the target — takes Java lambdas; DRL text is inspectable and already supported.
- JQ as the filter target — 0 of 129 cases through `publish()`, because the engine's serialiser cannot handle `java.time` values.
**Rationale:** The platform is first in build order and may not depend on other casehub repositories, so anything that needs RAS or the work-item product lives outside it. The filter compiler emits text, so `rule-language` does not depend on `subscriptions`.
**Trade-offs:** Two repositories carry back ends. Each consumer context needs its own accessor derivation (D6). RAS expression rules, multi-clause rules and events are not yet targeted.
**Depends on:** D6
**Sources:** code-verification.md (DRL text target; closed engine switches); experiments-round1.md (experiment 2); experiments-round9-expression.md; platform/CLAUDE.md (build order, dependency rule)
**Evidence:** DRL target in-sample (experiment 2); placement by code reading. Round 9 expression probe (one model, hand-built events with non-null top-level values, one run): 50 of 55 clauses compiled to MVEL; 129 of 129 cases correct through `SubscriptionEngine.publish()`. The engine corrections are not exercised.
**Status:** captured

## D19: Method and decomposition — iterative, experiment-led, five sub-projects

**Choice:** The design is not finalised on paper. Each risky assumption is tested with a small, time-boxed, throwaway experiment before the spec that depends on it is written; results are recorded under `explorations/` and decisions revised from them. Five sub-projects, built in order, each with its own issue: (1) typed clauses and expressions, #1020 (descriptor, lexicon, complete-match mode, shapes, phrase resolver, word classes, tree rendering, single-clause MVEL filter); (2) outline and forward rules, #1021; (3) run-time statement matching and variation admission, #1022 (D21, D22, D24, the tiers and checks of D25 and D26, D11); (4) boundary examples and the evaluator, #1023; (5) sequences and inference, including backward chaining, #1024. The hard design questions are answered before implementation issues are handed over. Where a phase cannot be fully designed now and needs further high-capability design work, the issue says so against that phase.
**Alternatives:**
- One design for the whole epic, completed before any code runs — the experiments so far changed matching, firing, time and action handling; none of that was visible on paper.
- A golden worked-example corpus covering all five sub-projects before any spec is written — rejected; it is the same all-at-once design in another form. Examples are built per sub-project.
**Revised:** sub-project 3 was variation admission only — round 8 showed variations are the smallest part of one run-time matching pipeline.
**Rationale:** The sub-projects share one tree, so the hard questions that shape it are settled first. Everything else is cheaper to learn from a running experiment than to predict.
**Trade-offs:** Later sub-projects may force revisions to earlier specs. Sequencing compile rules cannot be designed until the Drools feature is final.
**Sources:** experiments-round1.md; experiments-round2.md; decision-review-assessment.md; experiments-round8.md
**Evidence:** By argument, supported by the corrections the experiments forced.
**Status:** captured

## D20: Word classes — critical words exact, verb forms generated, no lemma matching

**Choice:** The fixed words of a clause shape fall into three classes.
- **Critical:** comparison words, negation, quantifiers, the copula and "has", modals, active versus passive. Matched exactly, or through a closed set of equivalent phrases ("no fewer than" and "at least"; "is not equal to"; "more than or equal to") and one contraction pattern over the auxiliaries ("isn't", "doesn't have any").
- **Content:** domain verbs. Matched against a closed set of forms generated per verb: base, third person, and past or perfect for events only.
- **Ignorable:** a short closed list ("please", "currently").
Surface noise is accepted: a trailing full stop, repeated spaces, capitalisation, a/an mismatch. Tense and modality outside these sets stay rejected, with a diagnostic naming the present form. A diagnostic never suggests a rewrite that drops a critical word.
**Alternatives:**
- Exact words only — 1 of 27 natural paraphrases accepted.
- Lemma matching on content verbs — 6 wrong accepts ("a transfer is requesting" loses voice); the lemmatiser gave a wrong lemma for 23 of 71 inflected forms.
**Rationale:** Equivalence between standard English forms of the same critical word is closed, small and independent of the domain, so it belongs in the grammar and not in learned variations. It is what lets ordinary phrasing match with no model.
**Trade-offs:** The equivalence table (53 critical words, 20 phrase pairs, 8 event-auxiliary patterns) is authored and must be reviewed as carefully as the shapes. Round 8 found wording outside it ("3 or more", "does not exceed", number words, "different from"); the pre-pass adds closed equivalent wordings (D24).
**Depends on:** D4
**Sources:** experiments-round5.md §A to §C; exp3/probes-morphology.md; normative-layer-probe.md
**Evidence:** In-sample, experimenter's probes: 27 of 27 intended paraphrases accepted, 11 of 11 nonsense and 3 of 3 non-paraphrases rejected, no ambiguity; the 6 wrong accepts all came from lemma matching, which is excluded. (The 1,383 checks with no multi-tree clause belong to the morphology fixes, D3.) Generated verb forms are not separately measured.
**Status:** captured

## D21: Attribute statements — matched by typed constituents, with guards

**Choice:** A clause that matches no shape is accepted as `thing.property = value` when it contains exactly one thing reference, a value that identifies exactly one property of that thing (or a named property that accepts the value), a predicate word, statement word order, only glue words from a closed list, and no critical word. A value after "has" needs its property word. So "the person has brown hair", "the person's hair is brown" and "the person's hair is of the colour brown" are one statement. A value that fits two properties is rejected with both named. Every reading it produces is verified by the checks of D26.
**Alternatives:**
- A registered pattern per phrasing — the number of ways to state an attribute is open-ended.
- Named-property forms only — safe, but rejects "the person has brown hair".
**Rationale:** For an attribute statement the types carry the meaning: thing, property and value identify each other through the model, so word order and glue need not be listed.
**Trade-offs:** Negation, comparison, derived adjectives ("brown-haired") and boolean properties do not pass through it. The glue list must exclude words that can name a property ("type", "kind", "state").
**Depends on:** D3, D5, D20
**Sources:** experiments-round5.md §D
**Evidence:** In-sample: 21 of 21 intended paraphrases accepted, ambiguity rejected with candidates named, no earlier negative probe flipped. 3 wrong accepts set the guards above.
**Status:** provisional (guarded form not re-run on its own)

## D22: Items with several statements, names and pronouns — generate and test within the item

**Choice:** One item may hold several statements about several things, with names and pronouns ("Mark has brown hair, his eyes are blue and his age is 51. He has a pet dog."). Every candidate reading over the things of the item is generated, expanded to canonical flat lines and checked; the item is accepted only if exactly one distinct tree remains. Fixed exclusions: no pronoun reaches outside its item; no "or" or "but" inside an item; one thing keeps one pronoun; a plural pronoun means the maximal set; collective readings always count; bare counts and possessives of things not introduced are rejected; a reading the checker finds ambiguous still counts. No gender or animacy inference, no "respectively". Expansion runs under a time or step cap; every reading is verified by D26.
**Alternatives:**
- A fixed rule that a pronoun means the subject — 8 wrong accepts in 104 probes; a reader often means the more recent thing.
- Candidates drawn from earlier lines — inserting a line changed what "its amount" referred to, accepted both times.
- Pronouns and compound items rejected (the earlier position in D7) — safe, but pushes ordinary fact statements to a model.
- Discarding a reading the checker finds ambiguous — `Rex has a red coat` changed meaning under two model additions.
**Rationale:** This is the no-ambiguity principle applied directly: flexibility is admitted exactly when one reading survives, and the generator, not a preference rule, decides.
**Trade-offs:** The generator must be generous (known gaps: singular "they", further collective readings). A model change can turn an accepted item into a rejected one, so stored text is re-validated on model change; stored trees are unaffected. Mean 4.1 readings per item (maximum 44); label-style items did not finish in round 8. Names after a comparator are handled by the pre-pass (D24).
**Depends on:** D7, D20, D21
**Sources:** experiments-round6.md; exp3/probes-compound.md; experiments-round8.md; experiments-round9.md
**Evidence:** In-sample, 104 probes with expectations written first: 100 correct, 2 wrong accepts, 2 wrong rejects, against 90 / 8 / 6 for the fixed rule; within an item, 336 of 336 insert-a-line variants kept the same tree. The two remaining wrong accepts (`a customer has an overdue invoice and its status is active`; contradictory values `Mark has brown and black hair`) are open; the second is the subject of the D26 consistency check. Adversarial (round 9 attacks): a pronoun bound into a negation or to a related thing, and a gendered pronoun bound against gender, were wrong accepts.
**Status:** captured

## D23: Authoring pipeline — models normalise; ambiguity is caught by triggers and any-flag-asks

**Choice:** Author model → deterministic ambiguity triggers and a validating model → normaliser → deterministic checker → typed tree, with boundary examples and expected cases (D13, D14) as the check on meaning. A flag from any trigger or any model becomes a question to the author; flags are never put to a vote. Triggers are pattern checks on the source text for the causes models miss: boundary words ("up to", "between"), "not" before a conjunction, mixed and / or, a shared modifier over coordinated nouns, a relative clause after "X of / with Y", a plural with a measure predicate.
**Alternatives:**
- One model as the gate — the two smaller models each missed 7 of 55 ambiguous items, the largest 2.
- Majority vote of three — worse than the largest model alone (5 missed, 14 clear items lost, of 80).
- No model validation; the checker alone — the checker cannot see a reading that a writer silently chose.
**Rationale:** Models were reliable at rewriting clear text and at declining what the schema cannot say, and unreliable at noticing ambiguity; when several missed one they chose the same reading, so agreement carries no signal.
**Trade-offs:** More questions to the author. The trigger list is derived from one set of 150 constructed items.
**Depends on:** D1, D13, D14
**Sources:** experiments-round7.md; exp3/validation/
**Evidence:** In-sample, constructed set of 150 items, one run per model: no change of meaning in 207 normalisations; 45 of 45 inexpressible items declined; the checker accepted 219 of 223 outputs and rejected the 4 malformed. Run-to-run variance and real author prose are not measured.
**Status:** provisional (ambiguity triggers not run)

## D24: Text arriving at run time — style guide first, deterministic layers, no model in the match

**Choice:** Run-time statements from agents are matched with no model, by layers in order: the canonical checker (D4); built-in flexibility (D20 to D22); a deterministic structural pre-pass that splits an item into clauses (sentences, `;`, inline `all of:`, relative clauses, `with`, coordination, `one of …`) and rewrites references and closed equivalent wordings; registered variations for one-clause synonymy (D11). Acceptance at every layer is exactly one distinct tree; every reading is verified by D26. The schema is given to every writing agent and is part of the run-time contract: the matcher must accept everything it permits. These layers form the schema tier (D25). No model takes part in the match; a statement no layer matches takes the miss path of D11, outside the match. Rules of construction:
- A rewrite must account for every word; dropping a word outside the closed ignorable list fails it.
- Coordination, negation and attachment generate every scope, so that disagreement rejects; a construct whose rivals are not generated is rejected.
- A definite with no antecedent follows D7; a layer is accepted only under D26.
The schema tier is not established as fit where a wrong reading has consequences.
**Alternatives:**
- Variations as the main source of coverage — they cannot reach statements that span more than one clause (D11).
- A model normalising every statement at run time — contradicts the constraint.
- More wording rules for writers without the schema — did not generalise (unseen 20% → 36%; 108 misses in 24 categories); see D25.
**Rationale:** Round 8 measured where coverage comes from: the style guide first (62% against 42% on first-choice phrasing), then structure (288 of 504 misses span more than one clause, 178 are matcher defects on text the guide permits), and only then synonymy.
**Trade-offs:** Clause splitting is the riskiest deterministic step under the no-ambiguity rule (attachment and scope). Coverage of all unseen statements, all writers and kinds, is 45% (218 of 480, round 9 set) and 49% (175 of 360, round 11 set) with these stages.
**Depends on:** D4, D11, D20, D22
**Sources:** experiments-round8.md; exp3/runtime/runs/miss-analysis.md; experiments-round9.md; exp3/prepass/implementation-report.md; experiments-round11.md
**Evidence:** Unseen conditions from writers given the schema: round 9 set 82 of 168 (49%) without the pre-pass, 153 (91%) with it, 154 (92%) with variations, first choice 83 of 84; round 11 set 104 of 126 (83%), 101 (80%) with the full round 11 stack. In-sample 80.1% overall against 45.4% unseen. Facts about named things: 4 of 144 for want of a name-typing form (added in round 11). Safety: 2 wrong and 1 ambiguous in 274 accepted unseen statements (a rewrite dropped a restricting phrase); under attack 7 new wrong and 3 new ambiguous among 192 accepted; all unique readings. The construction rules are partly built as D26 rules, not re-attacked on this tier.
**Status:** provisional (construction rules not re-attacked)

## D25: Flexibility beyond the schema — type-driven assembly, in strictness tiers

**Choice:** Text from writers who do not hold the schema is handled by type-driven assembly, not by further wording rules. Every word is classified as a model word (or a model alias), a literal, a critical word, a member of a short closed glue list, or unknown. An unknown word rejects the statement and is reported. Otherwise every well-typed tree using each classified item once is generated, and the statement is accepted if exactly one results. Synonyms attach to model members as aliases; an alias may have several targets and the types decide. Matching is offered in tiers that a consumer selects per namespace:
- **Strict:** the canonical form and D20. The only tier established as fit where a wrong reading has consequences.
- **Schema:** strict plus the structural forms the schema permits (D24). Not established as fit for such use.
- **Flexible:** schema, plus assembly and aliases. Not used where a wrong reading has consequences until the D26 additions are built and completed and the tier is re-measured on new unseen statements and a new blind attack set (Open items).
A statement that no tier matches is unmatched for that occurrence. Normalising it with a model is a separate step outside the match (D11); the resulting exact-statement entry makes later occurrences of the same statement match mechanically.
**Alternatives:**
- More wording-keyed rewrite rules — do not converge for these writers; each rule adds wrong-accept risk.
- No flexibility beyond the schema — safe; rejects about two thirds of first-choice phrasing from writers without the schema.
- A model normalising every statement at run time — contradicts the constraint.
**Rationale:** The meaning side is closed (a finite model and set of shapes); wording is open. A mechanism driven by the closed side matched more unseen statements than seven rule stages (fewer parts: argument, not measured) and turns a miss into a named word or construct.
**Trade-offs:** Coverage for these writers does not converge on a list: unseen first-choice conditions about 60% (52 of 84) on one set and 40% (25 of 63) on a harder one; varied phrasing about 20% (18 of 84). Vocabulary entries barely transfer between meanings (25%). The assembler gave wrong unique readings wherever it connected pieces without generating the rival (relation direction, attachment, possessives, names).
**Depends on:** D3, D20, D24
**Sources:** experiments-round10.md; experiments-round11.md; exp3/assembler/concept.md; exp3/assembler/eval/miss-analysis-r10.md; exp3/round11/eval/judgement-r11.md
**Evidence:** Unseen statements and blind attack sets, one run, one judge. Unseen statements matched: 211 → 261 of 480 (44% → 54%, round 9 set), 175 → 213 of 360 (49% → 59%, round 11 set). Attacks: 14 of the assembler's own 33 accepts wrong or ambiguous (round 10); 10 of 41 accepts wrong with the D26 additions (round 11). Fresh statements: 1.8% wrong among accepted with the D26 additions (D26 for why this overstates).
**Status:** provisional (assembler; flexible tier not re-measured after D26)

## D26: Safety — verify the result independently; do not rely on each rule being right

**Choice:** Every reading produced by any layer above the canonical checker is verified by checks that use only the statement text, the lexicon and the final tree. A reading that fails rejects the whole statement; no other layer is asked.
- **Conservation:** every model word, literal and critical word of the text is in the tree, the same number of times, with the same polarity; every name is a name in the tree; an unknown word rejects.
- **Construction rules:** a relation verb has a direction; a modifier attaches to the noun it follows, or both attachments are generated; after a possessive a kind word introduces a related thing; no self-comparison; an indefinite stays inside a negated subject; coordination, negation and attachment generate every scope or are rejected; every part has a verb; questions and `has` + participle are rejected. Name-typing forms (`Globex is a company`, `the pet Max`) are accepted.
- **No invented things:** a definite with no antecedent resolves through the single model relation, or the statement is rejected (D7).
- **Consistency:** a tree that gives one thing two values of a single-valued property is rejected.
- **Acceptance of a layer:** only on unseen statements and a blind attack set, judged from the trees; in-sample results are not evidence.
**Alternatives:**
- Trust "exactly one reading" — every wrong accept found in rounds 8 to 11 was a unique reading.
- Fix each rule as defects are found — three successive layers each produced new ones.
- Discard only the failing reading and accept what is left — 6 new accepts, all wrong on the implementer's reading.
- The context rule for definites with no antecedent — the leading cause of wrong accepts since round 8 (D7).
**Rationale:** A check on the result catches errors without knowing how they arose (in-sample, conservation removed 10 wrong or ambiguous accepts from three layers).
**Trade-offs:** Conservation sees missing and surplus words, not words connected to the wrong thing; it is necessary and not sufficient. Gaps in its word list and tree reading both hide wrong accepts and reject right ones (on fresh statements 19 right accepts lost, 17 through such gaps). Construction rules and naming forms can add readings. Coordination split or collapsed and capitalised names read as value words remain open.
**Depends on:** D4, D7, D25
**Sources:** experiments-round8.md to experiments-round11.md; exp3/round11/safety-rules.md; exp3/round11/implementation-report.md; exp3/round11/eval/judgement-r11.md
**Evidence:** Round 11, unseen statements (420, including 60 near-misses), conservation and construction rules together: wrong accepts 16 → 5 (5.4% → 1.8% of accepted). Only 3 of the 11 removals were by design (dropped names); 8 went because the check's word list lacked `in`, are the context rule, and return if that gap alone is closed; 4 of the remaining 5 are the context rule. Blind attack set: 14 → 10 wrong of 51 → 41 accepted (27% → 24%), 1 wrong added by a construction rule. In-sample: 17 of 97 earlier wrong or ambiguous accepts remain.
**Status:** provisional ("no invented things" and consistency not built; conservation incomplete; not re-attacked)

## Superseded approaches

Two earlier decisions are superseded by D2 and are kept here for the record only.
- **Typed mixfix grammar with a generic chart parser.** Templates declared a return type, slots declared the type they accept, and a chart parser ran over lemmatised tokens with declared precedence. Superseded because recursion is carried by the outline, so no chart parser is needed. Typed slots and a tree-shaped result survive in D4 and D10.
- **A purpose-built grammar engine with feature unification**, borrowing the abstract/concrete split of Grammatical Framework, the construction and anaphora rules of Attempto Controlled English, and the "conclusion if conditions" form of Logical English. Superseded because schema-like English is acceptable and does not need agreement or relative-clause machinery. Adopting Grammatical Framework or the Attempto parser as a run-time dependency was also rejected (a Haskell toolchain and a Prolog runtime respectively). The "conclusion if conditions" form survives as the `Definition:` keyword.

## Constraints

- **No model at run time.** No model takes part in executing a compiled rule or expression, and no model's output decides the meaning of a statement at the moment it is matched. Consumers run compiled output; run-time statements are matched deterministically (D24, D25). A statement that no tier matches is unmatched for that occurrence. Normalising it with a model is a separate step outside the match, whose result (an exact-statement entry, D11) applies to later occurrences; whether a consumer may wait for that result for the current occurrence is not decided (Open items). Models write and normalise rule text at authoring time (D23). A model's extracted values are never used as meaning.
- **Surface style.** Schema-like English. Naturalness of flow is not a goal. Within a rule, overall structure must match (D2); run-time statements are matched by tier (D25). Arbitrary prose is not accepted.
- **Ambition bounded by practicality.** The range of what can be expressed (quantifiers, time windows, negation, cross-clause reference, sequences) is as wide as is practical to implement and maintain, and is built up incrementally. Working test: a new clause shape or keyword is added as registered data (pattern, typed node, compile rule) with no change to the matching engine.
- **Reuse.** The existing template-registry machinery is reused in preference to parallel machinery: the template model, pattern syntax, compile step, index and tokeniser. Round 4 measured the regex tier, scoring, collision detection and traces to be wrong or not meaningful for typed shapes; the rule path bypasses them (D4).
- **Repository rule.** The platform repository has no dependencies on other casehub repositories (D18).
- **Drools sequencing is upcoming.** Known shape: a sequence is one logic circuit followed by another; a circuit is an AND / NAND / OR / XOR combination of event patterns; windows and absence windows are placed over these; sub-sequences nest; repetition counts apply to sequence elements. To confirm when the feature lands: events inside one circuit match in any order; a window can scope a whole sequence or a single step; NAND and absence are meaningful only within a window or between two steps.

## Governing principle

- **Mechanical application at run time.** Model effort is spent ahead of time to make run time mechanical: writing and normalising rules into the canonical form (compiled once, executed with no model); generating shapes and equivalences so that run-time text matches structurally; and, after a run-time miss, an addition under D11, made outside the match, so that later occurrences of the same text match mechanically. The measure of success is the share of run-time matching done with no model call; that it rises over time is an aim, not measured. Deterministic coverage of variation (equivalences, verb forms, typed-constituent paraphrase, single-reading compound items, the pre-pass) is the means of keeping models out of the run-time path, and its measured reach is bounded: 80 to 92% of unseen conditions from writers given the schema; about 40 to 60% of first-choice and 20% of varied phrasing from writers without it, where it does not converge (D24, D25). The remainder takes the miss path. Model-based validation and normalisation belong to authoring.

- **No ambiguity.** A text is accepted only if it has exactly one reading; a text with two or more readings is rejected with the readings shown; nothing is resolved by guessing or by preference order. It is the single acceptance rule behind clause matching, phrase and reference resolution, compound items, pronouns and plurals; flexibility of any kind is admissible only when it leaves one reading. Consequences: the candidate generator must be generous (a reading not generated cannot be detected as a rival); adding text or model members may turn an accepted text into a rejected one but must never change the meaning of a text still accepted. Tested in round 6 (D22). The rule is necessary and not sufficient: every wrong accept in rounds 8 to 11 was a unique reading from a layer that generated no rival, so every layer above the canonical checker is also verified independently and accepted only on unseen statements and a blind attack set (D26).

- **Models at authoring time: creation, validation and normalisation.** A model may write prose, and a model may validate and normalise it: detect ambiguity (for example "it had a dog"), list the readings, and rewrite unambiguous free prose into the canonical form. This is acceptable because the canonical form is still checked deterministically and the typed tree is what is stored and executed. At authoring time wider paraphrase can be left to the normaliser; at run time it is handled by D24 and D25 or takes the miss path. Round 7 (D23; constructed set, one run per model): 0 meaning changes in 207 normalisations; models missed 2 to 7 of 55 ambiguous items, and when several missed one they chose the same reading. Mitigations: canonical text beside the original, deterministic triggers, any flag asks, boundary examples, expected cases.

## Later stages

- **Stage 2 — inference built up over time.** A rule defines a policy; evaluating it establishes something that other rules can use. The first stage already has the surface seed of this: a `Definition:` names a condition and other rules use the term as a clause or modifier. Stage 2 would design what stage 1 leaves out: how established conclusions are held and withdrawn (derived facts with truth maintenance versus queries evaluated on demand); definitions that depend on other definitions, in layers; conclusions that persist or expire over time; recursion; rules reacting to the effects of other rules; and how a reader is shown why a conclusion holds (the chain of policies behind it). Not designed or tested in stage 1. Known inputs: the external corpus has 28 definition examples and 5 recursive ones; the Drools module currently lacks the truth-maintenance dependency (experiments-round2.md §C.1).

- **Relation to the qhorus normative layer.** The normative layer in qhorus is in essence a basic rule engine: it matches agreements and acceptances written as structural sentences. It is the nearest existing relative of this work and shares the matcher. Two consequences to examine: (1) weaknesses found in the matcher for rules (trailing text dropped, tense and modality erased by lemma matching, negation swallowed into slots, score not a completeness signal) apply there (probe: 17 of 100 sentences wrong, 14 at score 1.0; platform#1018, qhorus#549), with higher stakes because its input is free text and a match can record a commitment; (2) the strict matching mode and the critical / content / ignorable word classes may be a shared foundation, and the normative layer is a candidate consumer of typed clause shapes. Under investigation; not yet a decision.

## Open items

These are not decisions. Each needs design or an experiment.
- Schema changes pending (v2.1 not updated): `between` inclusive (fixed in the sub-project 1 spec); a form typing a named thing (`Globex is a company`; built in round 11); a form for stating facts rather than conditions (round 7: 16 items handled three ways); same-line reference (D7).
- Schema wording gaps: an inclusive "at least N ago"; date comparison against a literal date; "the only"; whether an event noun without an event clause denotes the event.
- Change clauses, reverse navigation and counts over all things of a type: trees only in sub-project 1, no filter form; DRL forms not designed.
- Contradictory state words on one thing (`the invoice is overdue paid`) and contradictory values (`brown and black hair`) are accepted (D26 consistency check, not built).
- Tokeniser for rule namespaces: the shared tokeniser costs about 60 times the matching, for tags and lemmas the rule path does not use.
- Adjacent variables in complete-match mode; a registration lint suited to typed shapes.
- Diagnostics for author models (nearest shape, reason, what is available), needed before sub-project 2 relies on reject-and-retry; never suggest dropping a critical word; listing readings is clear at two, unusable at eleven.
- Symmetry detection for the ordering chain (D9).
- Collapsing boundary examples for large rules (D14).
- The structural pre-pass (D24): implement the construction rules and re-attack.
- Flexible tier (D25, D26): build "no invented things" and consistency, close the free-definite weakness before the `in` gap, complete the conservation word list and tree reading, re-measure on new unseen statements and a new blind attack set.
- Further admission checks for generalising entries (D11): the seven proposed in round 8, to be built and attacked. They are not a precondition of the exact-statement default; they are a possible route to widening automatic admission.
- Decision needed: whether a consumer may wait for a missed statement to be normalised and use the result for the current occurrence, or must treat the occurrence as unmatched (D11, Constraints). The existing template registry's adaptive fallback does return a model-derived match for the current occurrence; that is excluded for rule and governance namespaces.
- Where exact-statement entries and aliases are stored, at what tenant and model-version scope, and what happens to them when the model changes (D11, D12; #1022).
- How often run-time statements repeat, which decides how far exact-statement entries (D11) raise the mechanical share: not measured.
- Gender-blind pronoun binding; one-word property matches across types; coordination split or collapsed; names read as value words.
- Experiment not yet run: the authoring loop with reject-and-retry against the real checker (D1).
- Drools defects to report upstream (recorded in #1021): an inline `over window:time(T)` above Integer.MAX_VALUE milliseconds fails to compile in the executable model (the classic compiler builds it); a binding shared across `or` branches of different patterns crashes the executable-model compiler (ArrayIndexOutOfBoundsException).
