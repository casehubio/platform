# Decisions — issue-1015-nl-compositional-layer

## D1: Authoring contract — strict, LLM-generated prose

**Choice:** The compositional layer is a controlled natural language with a deterministic parser. Ambiguous or unparseable input is rejected with corrective feedback; it is never resolved by guessing. The language does not depend on who writes it. The primary author is an LLM, writing against a published **authoring schema**: outline keywords, clause shapes, and the lexicon derived for the target model. No tolerance, guided editor or other aid is built for human authors. A human may edit a rule directly, for example changing a threshold in the canonical outline. The edit passes the same deterministic path as model output.
**Alternatives:**
- Learned composition over free prose (the thesis stated in #1015: composition patterns learned from examples, coreference inferred, adaptive as in Layer 1) — this design deliberately overturns it. Learned composition cannot guarantee that one accepted text has one meaning, so the same sentence could compile differently as the learned state changes. Adaptivity is kept only where it cannot change meaning: meaning-neutral clause variations (D7).
- Models only as writers, with human editing excluded (the original D1 wording) — gives no extra guarantee, because the parser does not care who wrote the input. It also rules out direct human edits of a reviewed rule, an obvious governance path.
**Rationale:** "Human-readable prose with mechanical execution underneath" only holds if every accepted text has exactly one meaning. An LLM author can be given the schema and can rephrase on rejection, so robustness comes from the generate → parse → reject → regenerate loop rather than from parser tolerance.
**Trade-offs:** No guided-editor or free-text human authoring path. The authoring schema is a new published artefact. It is not #959's per-template sentence-schema publication: it is generated from the outline grammar, the clause-shape grammar and the descriptor lexicon (D3, D10), and owned by the core design (D8 piece 2). explorations/exp3/schema.md is a hand-written prototype of it. The #1015 epic text must be updated to record the reversal, otherwise sub-issues will be judged against the rejected thesis.
**Sources:** casehubio/platform#1015; docs/specs/issue-959-unified-template-registry/2026-11-24-unified-template-registry-design.md (schema publication, NearMiss); explorations/exp3/schema.md
**Exploration:** quick
**Status:** revised (decision review R1-17). Changed: reversal of the epic thesis recorded as an explicit alternative; "human authoring out of scope" narrowed to "no human authoring aids; the language does not depend on who writes it"; the authoring schema named as a new artefact with an owner.

## D2: Recursion — typed mixfix grammar with a real parser

**Choice:** Templates declare a return type; slots declare the type they accept; a slot is filled by any template returning that type. A generic chart parser runs over lemmatised tokens. Precedence is declared per template. More than one surviving parse is a rejection. Sequence is an ordinary operator template backed by an ordered (non-commutative) composition node in the IR.
**Alternatives:**
- Recursive re-matching of captured slot text with the existing matcher — greedy capture stops at the first occurrence of the next literal, so nested content containing the anchor word mis-splits; fixing it means adding backtracking, i.e. a worse chart parser.
- IR as the only source, prose purely rendered — simplest, but prose stops being an authored artefact; the chosen approach provides the rendering direction anyway.
**Rationale:** Expressions nest and have precedence; rules need not/exists/accumulate over sub-patterns; flat `Map<String,String>` matches cannot represent either. Existing flat templates are the degenerate case (all slots are leaves), so events and functions are unaffected.
**Trade-offs:** A new parser and a tree-shaped match result to maintain. Accepted on condition that the parser is generic (grammar is registered data, not a grammar file) and that robustness is enforced mechanically at registration time.
**Depends on:** D1 (strict contract — rejection on ambiguity is acceptable because the author is a model)
**Sources:** template-registry-nlp-svo/src/main/java/io/casehub/template/registry/nlp/svo/StructuralMatcher.java (captureClause, match)
**Exploration:** quick
**Status:** revised — superseded by D6. Typed slots and a tree-shaped result stand; recursion is carried by the outline, so no chart parser is needed.

## D3: Vocabulary — lexicon derived from the data model, grammar domain-independent

**Choice:** Two separately owned parts. A core grammar (comparisons, connectives, quantifiers, aggregation, sequencing, when/then, definitions, generic navigation such as "the <property> of <entity>") is authored once by the platform and is independent of any application. A lexicon of words (type names, property names, enum values, relations) is derived mechanically from the data model. Navigation is type-checked against the model, not matched against stored phrases. Optional word-level overrides cover badly-named members and synonyms; an LLM may propose them at registration, after which they are fixed.
**Alternatives:**
- Authored sentence per model member — the cost profile being avoided: every member times every access form is hand-maintained and drifts from the model.
- LLM writes a sentence per member at registration — the same stored artefact as the authored option with a cheaper author; still N sentences that drift.
**Rationale:** What is stored per member is a word with morphological features, not a sentence. Sentences are produced by grammar × lexicon, so one entry serves every access form (read, possessive, comparison, aggregation, assignment). The lexicon is a function of the model, so it is regenerated on schema change rather than maintained.
**Derivation rules beyond nouns (from decision review R1-13):** splitting an identifier yields words. The core grammar decides how a word is used, so most uses need no part-of-speech tagging:
- *Boolean properties as predicates.* `isOverdue` and `overdue` become "the invoice is overdue"; `hasDiscount` becomes "the order has a discount". These are derived by prefix rules (`is`/`has`/`can`/none). A boolean word may also be used as a modifier before the noun ("an overdue invoice").
- *Enum values as modifiers.* The values of an enum property may be used before the noun ("a pending order" means `Order.status == PENDING`) and as predicates ("the order is pending"). This applies when the type has exactly one enum property, or when one is designated in the descriptor. If two enum properties of one type share a value word, or a value word collides with a boolean word, registration fails with a lexicon collision. Ambiguity is rejected when the lexicon is built, not when a rule is parsed.
- *Relations.* "the customer of the order" is generic navigation. "A customer has an order" is generic possession, which uses the inverse of `Order.customer`. The inverse is declared in the descriptor, or derived when exactly one relation joins the two types. Neither needs a verb frame. Verb readings of a relation ("the order placed by the customer") need an authored relation frame. They are optional.
**Authored vocabulary, sized honestly:** action frames (required for every action); relation verb frames (optional); modifier designations (only where a type has more than one enum property); word overrides. All four form the reviewed vocabulary that the D6 risk-3 verdict relies on staying small.
**Language:** English only for this epic. Lexicon entries are keyed by language. The tree is language-independent, so other languages can be added later without changing the tree. Where non-English words come from (descriptor display names, i18n bundles, LLM-proposed then fixed) is deferred, and so are multilingual rule authoring through `MessageFormatResolver` and the language-family `MatchingStrategy`s (#965).
**Trade-offs:** Quality of derived words depends on model naming conventions; overrides reintroduce a small amount of authored data, at word level only. Actions and functions still need a preposition frame that cannot be derived from a signature alone. Verb readings of relations need authored frames.
**Depends on:** D2 (typed grammar — slots are checked against model types), D10
**Sources:** platform-api `io.casehub.platform.api.subscription.EventTypeDescriptor` / `EventFieldDescriptor` (existing model descriptor with display names); explorations/exp3/authored-round1.md (rules 2, 3, 8, 11 use state words before the noun and generic possession)
**Exploration:** quick
**Status:** revised (decision review R1-13). Changed: derivation rules added for boolean predicates, enum modifiers and relations; the authored vocabulary resized to include relation frames and modifier designations; English-only scope stated, with the lexicon keyed by language.

## D4: Stored form — typed tree is authoritative (provisional)

**Choice:** The parsed typed tree is what is stored and executed. Original prose is kept as provenance; prose shown to readers is regenerated from the tree. Identity scheme:
- *Model members* are referenced by their **wire name**: the serialised property name in the descriptor (D10). It is not the Java member name and not the display word. Compiled paths are **derived** from it per consumer context (D10 accessor strategies): bean name for the subscription root, `.data.<jsonName>` for RAS. They are never stored as identity.
- *Grammar rules* are referenced as `(grammar scope, clause namespace, template name)`, plus the durable grammar version the rule was parsed under (D16). #972's version is a monotonic long held in an in-memory ring. That is enough to correlate a match but not to identify stored grammar, so the grammar store keeps its own durable version.
- *Lifecycle:* a stored rule carries a status (below). Its compiled artefacts are stored per `(target, consumer context)`. Each carries the compiler version, the descriptor version that produced it, and a **path manifest**: the concrete per-context paths it reads, such as `.creditScore` in the subscription context or `.data.credit_score` in the RAS context.
- *Fail closed on load (from decision review R2-11):* before running an artefact, a consumer checks its path manifest against the running descriptor for that context. This happens when a subscription is wired, when a RAS descriptor is registered, and when a KieBase is built. An artefact with an unresolved path is refused and reported, never run. jq evaluates a missing key as `null` without error, so a stale `.creditScore > 600` would otherwise be silently false, and `.status != "closed"` silently true. The check also covers the window between deploying a renamed class and recompiling.

**Lifecycle (from decision review R2-11):**

| Status | Runs? | Entered when |
|---|---|---|
| `draft` | no | authored, not yet accepted |
| `awaiting-admission` | no | its parse depends on a pending variation (D7) |
| `rejected` | no | parse, cases (D15) or admission failed; terminal for that version of the rule |
| `active` | yes | accepted: cases passed, compiled for its targets |
| `needs-review` | yes, on its last good artefact | see triggers below |
| `suspended` | no | see triggers below |
| `retired` | no | withdrawn by its owner; terminal |

Triggers:
- **Recompilation** happens on a descriptor change, such as a bean rename under a stable wire name, or on a compiler change. The new artefact replaces the old only if the expected cases pass on it and the reference evaluator agrees (D15). If recompilation fails:
  - **Paths unchanged** (a compiler-version change, or a descriptor change that leaves the artefact's manifest valid): the rule moves to `needs-review` and keeps running its last good artefact, which is still valid.
  - **A manifest path changed** (for example, a bean rename in the subscription context): the last good artefact no longer reads what it was compiled to read, so the rule moves to `suspended`.
- **Drift-check failure** (render and re-parse not identical) moves the rule to `needs-review`. Execution is unaffected, because the tree is authoritative, but the rendered outline readers see is no longer re-parseable and must be looked at.
- **Invalid last good artefact.** A rule moves to `suspended` when its last good artefact can no longer run: its manifest does not resolve, a referenced wire name was removed in a migration, or the target rejects the artefact. A migration that removes a referenced wire name is blocked until each affected rule is migrated or explicitly suspended.
- `needs-review` and `suspended` return to `active` after re-acceptance.
**Alternatives:**
- Prose authoritative, re-parsed on load — simpler to store and diff, but the meaning of a stored rule would depend on the grammar state at load time (see rationale).
- Java member name as member identity — a rename cannot be told apart from a delete plus an add, so stored trees would break exactly as prose would.
**Rationale:** (1) **The grammar grows.** Under D7, admitted variations and new clause shapes can make previously accepted prose ambiguous (rejected on reload) or rebind it to a different shape. If prose were authoritative, a stored rule's meaning would depend on the registry state at load time. With the tree authoritative, meaning is fixed when the rule is accepted. This is the main reason, and it makes the tree effectively mandatory rather than a preference. (2) **Vocabulary changes.** Changes to lexicon words and overrides change how a rule reads, not whether it loads (D3).
**Model renames:** renaming a Java member while keeping its wire name (`@JsonProperty`) does not affect stored trees. It does change the subscription context's bean-name path, so it triggers recompilation (lifecycle above), not a migration. Changing a wire name changes the data contract, so it is a migration. Removing a grammar rule or wire name that stored trees reference is blocked until those trees are migrated.
**Drift check:** on grammar or lexicon change, the canonical outline of each stored tree is rendered and re-parsed under the new grammar. A tree that no longer comes back unchanged is reported. This check costs little because D6 already provides both directions.
**Trade-offs:** Removing a grammar rule or model member that stored trees reference must be blocked or migrated. Wire-name changes are migrations, not renames.
**Depends on:** D3, D7, D10, D15, D16
**Sources:** docs/specs/issue-972-atomic-namespace-version/decisions.md (D2 monotonic long, D3 bounded in-memory ring); platform/subscriptions/.../SubscriptionEngine.java (`extractProperties`)
**Exploration:** quick
**Status:** revised (decision review R1-08; round 2 R2-01, R2-07, R2-11). Round 1 changed: rationale now led by grammar growth; member identity is the wire name; grammar identity and durable version defined; lifecycle status and drift check added. Round 2 changed: compiled paths are derived per consumer context, not equal to the wire name; grammar identity gains the grammar scope (D16); full lifecycle table with the `active`, `needs-review`, `suspended` and `retired` states and their triggers; compiled artefacts versioned per target. The tree-authoritative choice itself is unchanged and still awaits explicit confirmation by the owner.

## D5: Grammar formalism — build our own engine, borrow from GF, ACE and Logical English (proposed)

**Choice:** Do not adopt an existing system as a runtime dependency. Build a JVM-native engine and borrow three things: (1) from Grammatical Framework, the split between one abstract typed tree and per-language concrete grammars, which maps onto the existing language-family `MatchingStrategy` SPI and MF2 generation; (2) from Attempto Controlled English, the published construction rules and deterministic anaphora-resolution rules as the coverage specification for English (relative clauses, quantifiers, negation, coordination); (3) from Logical English, the "conclusion if conditions" form for backward-chaining definitions. The parser is a chart parser with feature unification (number, case, relative-clause gaps) rather than a plain context-free grammar, so agreement and gaps do not multiply rules.
**Alternatives:**
- Adopt Grammatical Framework — the right architecture and a large library of linguistic constructions, but grammars are compiled ahead of time to PGF by a Haskell toolchain, the documented Java access is a binding to the C runtime (docs dated 2015–2017), and no runtime lexicon extension was found. Conflicts with a lexicon derived from the data model at runtime and with a pure-JVM platform.
- Adopt Attempto (APE) — closest in language coverage and already maps to logic, but it is a Prolog program requiring SWI-Prolog; Java use goes through that runtime. Licence terms not confirmed.
- Plain typed mixfix templates with no feature system — sufficient for navigation and comparison, but rule count grows quickly once agreement and relative clauses are needed.
**Rationale:** The target is an aspirational range of English (relative clauses, shared subjects, negation, superlatives, cross-clause reference). The two systems that reach that range deterministically both use feature-based grammars with a fixed construction grammar plus a user lexicon, which is the same split as D3. Their designs are documented and can be followed without taking their runtimes.
**Trade-offs:** We own a grammar engine and an English construction grammar. Mitigation: the construction grammar is domain-independent and written once; ACE's rule documents give a tested target instead of inventing coverage.
**Depends on:** D2, D3
**Sources:** https://grammaticalframework.org/ ; https://www.grammaticalframework.org/doc/runtime-api.html ; https://www.github.com/GrammaticalFramework/gf-core ; https://us.swi-prolog.org/pack/list?p=ape ; https://www.doc.ic.ac.uk/~rak/papers/LPOP.pdf ; https://arxiv.org/pdf/2604.25031 ; https://arxiv.org/pdf/2604.10341 ; https://arxiv.org/pdf/2610.11030 ; https://arxiv.org/pdf/1406.2096
**Exploration:** deep-analysis (web search results only; primary documents not yet read in full)
**Status:** superseded by D6 — no feature-unification grammar engine is built.

## D6: Hybrid — structural outline outside, schema-like clauses inside

**Choice:** Three layers. (1) An outline with a small closed keyword set and nesting carries composition, scope, recursion and sequencing; it is parsed line by line. (2) Each outline line is one flat clause in schema-like English, matched by the template registry against a domain-independent clause grammar combined with the derived lexicon (D3), returning a typed node. (3) Tolerance is limited to minor variations of the same clause: lemma matching, optional words, lexicon synonyms and alternate patterns that map to the same node. Overall structure must match; anything else is rejected with a diagnostic (D1). Text to execution is fully deterministic: outline parse, clause match, type check and reference resolution, then compilation of the typed tree. A language model may propose a rewrite of a rejected line at authoring time; the rewrite must pass the same deterministic path. Readers see the canonical outline rendered from the tree, with generated boundary examples (fires / does not fire). No fluent-prose rendering layer.
**Alternatives:**
- Chart parser with feature-unification grammar (D2, D5) — reaches flowing multi-clause English, but means owning a grammar engine and an English construction grammar; not needed when schema-like English is acceptable.
- Generate-only flowing prose from model-emitted trees — no parser, but prose is no longer an authored artefact and round-trip checks on fluent text are leaky.
- Outline only, no variation tolerance — simplest; rejected because minor variation in phrasing is wanted and the registry already provides it.
- Outline as a YAML dialect, with keys from the closed keyword set, clause scalars, and a published JSON Schema (raised in decision review R1-09) — rejected for the authored surface:
  - *Silent mis-parse.* In a YAML plain scalar, ` #` starts a comment, so `- the invoice reference is #123` silently becomes "the invoice reference is". YAML 1.1 parsers coerce `no`, `off` and `on`, and SnakeYAML accepts duplicate keys by default, keeping the last. Each of these turns authored text into something other than what was written, which is the failure D1 exists to prevent.
  - *Weak schema where structure matters.* The keywords carry data (`3 or more times:`, `2 of:`, `within 10 minutes`, `for each <event>, in order:`). In YAML these become keys validated only by `patternProperties`, or modifiers forced into sibling keys (`steps:` / `within:`), which changes the surface readers see.
  - *Little gained.* A JSON Schema would constrain only the easy part. The clause scalars, where all the difficulty is, remain free strings, so a keyword parser is still needed inside YAML.
  - *Worse diagnostics.* YAML errors describe YAML (indentation, mapping versus sequence), not the rule, which weakens the reject → regenerate loop.
  - *Kept from the proposal.* The outline grammar is published formally (EBNF), together with a JSON Schema for the stored **tree** (D4), where schema validation is meaningful. YAML hosts such as playbooks and the #970 match steps can embed an outline as a literal block scalar.
- Drools DSL (`.dsl` / `.dslr`): a when/then outline in the target engine itself, with natural-language templates that expand to DRL fragments. It is listed as a cautionary precedent rather than an option: greedy `{var}` capture, expansion order dependence and first-match-wins are the risks D9 must close (complete match, enumeration, uniqueness after typing). Whether DSL works with the executable model in Drools 10.1 was not checked.
**Rationale:** Ambiguity in English lies mostly in how clauses combine and refer across each other; explicit structure removes it. Flat clause matching with variation already exists in the registry. Each layer has precedent (ODM and FRET for structure; Overnight for grammar × lexicon; Shin et al. for a model writing into a controlled sublanguage).
**Trade-offs:** Rules read as structured outlines, not paragraphs. The outer shape resembles existing rule languages; the difference is in the derived vocabulary, variation tolerance and tree storage. Action phrases with preposition frames and word overrides remain a small authored, reviewed vocabulary.
**Depends on:** D1, D3, D4
**Sources:** explorations/D6-exploration.md; explorations/D6-risk-mitigations.md
**Exploration:** deep-analysis
**Status:** captured. Choice unchanged in decision review. Alternatives extended (YAML dialect, Drools DSL precedent), and the published outline grammar plus tree schema were added (R1-09).

## D7: Learned variations — pluggable admission strategy

**Choice:** A pluggable strategy (SPI) decides whether a model-proposed **variation** is admitted on the rule path. On the rule path, a model may only propose variations of existing clause shapes. A new clause shape needs a typed node and a compile rule, which is a matter of meaning that no check can verify, so clause shapes are always platform-authored (Constraints, "working test").

*Invariants for every strategy:*
1. The model's extracted fields are never used.
2. The classification cache is bypassed. Positive hits in `AdaptiveTemplateRegistry`'s `ClassificationCache` return a full `Matched` with model-extracted fields (#971 design).
3. Embedding rescue is off.
4. A variation takes effect only once admitted. The original text is then re-matched with the rule-path complete-match query (D9).

*Meaning gates, applied before any strategy-specific step:*
*Admission classes.* Every proposal falls into exactly one class.
- **Class N, neutral by construction (allowlist).** The variation differs from an existing pattern of the same shape only by:
  - present-tense number agreement of the copula (`is` / `are`, `has` / `have`);
  - punctuation outside values and quoted literals;
  - slot reorderings the shape declares permissible.

  Determiners, auxiliaries, tense and modals are **not** neutral. D12 makes `a` versus `the` meaning-bearing (introduce versus refer back). D13 makes `every`, `no`, `at least N`, `at most N` and `exactly N` quantifiers. Perfect aspect and tense (`has had`, `was`) and modals (`can`, `must`) change truth conditions. Presence or absence of an element the shape already declares optional (`[...]`) is matched by the shape itself and needs no variation. Only for Class N is the flip class closed by construction. The class is deliberately tiny.
- **Class I, intent-confirmed.** Any other variation of an existing shape, including one that adds a function word. It is admitted automatically only if the triggering rule's expected cases (D15) pass on the compiled rule with the variation applied **and** kill every mutant of the varied clause in a closed mutation set. The mutation set covers:
  - operator flip and boundary shift;
  - negation toggle;
  - determiner swap (`a`/`the`/`every`/`no`);
  - count ±1.

  The cases must also agree with the reference evaluator (D15). The check is mechanical and meaning-based: the clause's behaviour at every boundary that a meaning flip would move is confirmed by cases written from intent, not from the outline. Experiment 4 shows mutation enumeration of this kind costs milliseconds per rule (167 of 171 mutants killed, 4 equivalent). The residual risk is an error shared by the rule author and the case writer. It is reduced by having a different model write the cases (D15), and it is not zero, which is why the governed strategy can take this class away from automatic admission.
- **Class O, operator or keyword synonym** ("exceeds" for "is over"). Not a clause variation: it is a word override in the D3 lexicon, keyed to the grammar operator. It is never admitted automatically, because an override applies to every future rule and no single rule's cases can confirm it.

*Gates applied to every admission, whatever the class:*
- **Semantic regression.** The canonical outline and provenance prose of every stored rule in the affected grammar scope (D16) are re-parsed with the candidate admitted. Admission fails if any stored rule now parses to a different tree or becomes ambiguous. The expected cases of the triggering rule (D15) must also pass.
- **Collision.** Pattern-against-pattern overlap against every shape in the clause namespace, not one synthetic instance per pattern.

*Strategies:*
- **Default:** Class N and Class I admitted automatically when they pass their checks and the gates. Class O is rejected, so the author rewrites with the existing operator word.
- **Governed:** Class N automatic. Class I and Class O queued for human approval, with the passing cases and the killed mutants attached as evidence. The SPI lives in platform. The implementation is built on casehub-work and lives in the casehub-work repo (or a downstream integration repo), never in platform, because platform has no casehubio dependencies.
- **Reject-only:** no growth.

*Pending admission:* a rule whose parse depends on a pending proposal is stored as a complete tree with status `awaiting-admission` (D4). The tree references the clause shape, which already exists, and its provenance references the pending proposal. On approval the status moves to `active` (D4 lifecycle) and the tree is not rewritten. On rejection it moves to `rejected` and the author must rewrite. A rule is not activated while awaiting admission, because the approval also validates this rule's mapping from phrasing to shape.

*Persistence:* admitted rule-path variations and overrides are part of the clause grammar. They are stored durably and versioned in the grammar store (D16), which supplies the version referenced by D4. #971's in-memory-only learning (its D1) is not acceptable on the rule path. #969 is a closed, startup-loaded, read-only YAML corpus format. It is the seed and export format of the grammar store, not the store itself.
**Alternatives:**
- Automatic only — lowest maintenance, but governed deployments need a human approval step and audit trail.
- Review only — safe, but reintroduces hand maintenance for everyone.
- Existing behaviour (model fallback returns a match with its own extracted fields) — a model decides meaning; not acceptable for rules.
- Automatic admission behind structural checks only (the original D7 default: maps to an existing template, preserves variables, passes collisions, re-matches) — rejected. The re-match check is circular, because the expected template is the model's choice. A meaning-flipping variation (`${subject} is under ${value}` attached to `over`) passes every check. #971 already records that same-namespace misclassification is self-reinforcing.
- Denylist of dangerous words instead of an allowlist — rejected; it is only as safe as the list is complete.
- Neutral allowlist including determiners and auxiliaries (round 1 of decision review) — rejected; D12 and D13 made those words meaning-bearing, so an admitted variation could turn a join (`the invoice`) into a fresh existential (`an invoice`).
- Class N only, with everything else governed or rejected (the reduced set alone) — rejected as the default. Class N is close to empty, so automatic growth on the rule path would effectively stop. That contradicts the Constraint that unmatched text produces a variation that is matched structurally next time. Class I keeps automatic growth behind a check on meaning rather than on form.
**Rationale:** Growth is automatic where meaning is safe by construction (Class N) or confirmed mechanically against intent at every boundary a flip would move (Class I). Operator vocabulary, which affects every rule, is governed. This matches the D6 risk-3 verdict that meaning-bearing vocabulary is a small reviewed set. Governance needs differ per deployment, so the policy is a plug-in point.
**Trade-offs:** Class I depends on the quality of the expected cases. Correlated model errors are the residual risk. Mutation, regression and reference-evaluator runs add authoring-time cost per admission. Neutral-set and mutation-set maintenance is platform-owned.
**Depends on:** D1, D4, D6, D9, D12, D13, D15, D16
**Sources:** explorations/code-verification.md (AdaptiveTemplateRegistry.adaptiveFallback, tryRegisterVariation; CollisionDetector); platform/docs/specs/issue-971-adaptive-semantic-variation (decisions D1 in-memory only; design §ClassificationCache, §Same-namespace misclassification); platform/CLAUDE.md (no casehubio dependencies)
**Exploration:** quick
**Status:** revised (decision review R1-04, R1-11, R1-12; round 2 R1-04, R2-07). Round 1 changed: variations only, with clause shapes always platform-authored; meaning-neutral allowlist and semantic-regression gate replace structural-only admission; classification cache and embedding rescue bypassed; operator synonyms routed to lexicon overrides; governed strategy placed outside platform; `awaiting-admission` lifecycle state; durable versioned persistence. Round 2 changed: the neutral set reduced to copula agreement, punctuation and declared reorderings (Class N); Class I intent-confirmed admission added, gated on expected cases killing the clause's mutants; regression scoped per grammar scope; #969 recast as seed and export format of the D16 grammar store.

## D8: Decomposition — five sub-projects, all designed up front

**Choice:** The epic is split into five sub-projects, built in order: (1) typed clauses and expressions; (2) outline and forward rules; (3) variation admission; (4) boundary examples; (5) backward chaining and sequencing. The difficult design for all five is done ahead of implementation, as one shared core design (typed tree, clause and phrase matching, model descriptor) plus a spec per sub-project. Specs are written to implementation-ready detail — types, signatures, algorithms, error cases, test cases — so that implementation planning and coding need no further design judgement. Playbooks are out of scope until a concrete use exists. Each sub-project gets its own issue; where a phase cannot be fully designed now and will need high-capability design reasoning later, the issue states that requirement explicitly against the phase.
**Alternatives:**
- Design each sub-project just before building it — less up-front work, but later pieces (sequencing, queries, examples) constrain the tree and matcher designed in piece 1; discovering that late forces rework.
- One spec for the whole epic — too large for a single implementation plan.
**Rationale:** The pieces share one intermediate representation; designing them together is the only way to be sure it serves all five. Implementation is then mechanical per piece.
**Method — iterative, experiment-led:** design is not finalised on paper alone. Each risky assumption is tested with a small, time-boxed, throwaway experiment before the spec that depends on it is written; results (what worked, what did not) are recorded under explorations/ and the decisions revised accordingly. Specs are written from what survived. "Designed up front" means the hard questions are answered before implementation issues are handed over, not that everything is decided before any code is run.
**Coherence mechanism — golden worked-example corpus (from decision review R1-15):** before any per-piece spec is written, the shared core design ships with a corpus. For each piece it holds rules written in the outline, their expected trees, the expected compiled output (jq, and DRL where the target exists) and expected fire / does-not-fire cases. Its purposes:
- It is the proof that the one IR serves all five pieces.
- It is the acceptance fixture for each piece, built on the existing `CorpusQualityHarness` and `VariationFixture`.
- Every later spec is written against it.
explorations/exp3 (intents plus authored rules) is its seed. The corpus does not replace implementation-ready specs: it is what they are written against, so revisions show up as corpus diffs rather than spec rewrites. Where a corpus entry rests on an unconfirmed decision (D11 compile rules, the Drools sequencing syntax), the entry is marked provisional.
**Expected cases arrive in piece 2:** executing author-supplied expected cases (D15) needs only compile plus evaluation on facts, which piece 2 delivers. Piece 3 then uses it as an admission gate (D7). Piece 4 keeps only mutation-generated boundary examples. The piece order is unchanged.
**Playbooks:** compiling to playbooks remains out of scope. The core design must still include a mapping of the D11 sequence nodes onto the #600 playbook primitives (`block:`, `race:`, `loop:`, `timeout:`), with the mismatches listed explicitly, so that the IR is not closed off against that target. The descoping is to be recorded on #1015 when the sub-issues are filed.
**Trade-offs:** Later specs may need revision when earlier pieces meet reality; Drools sequencing semantics are not final, so piece 5 fixes only the tree shape (including the selection policy, D11) and leaves compile rules open.
**Depends on:** D6, D7, D14, D15
**Sources:** explorations/exp3; platform/docs/specs/issue-600-event-sequence-patterns/2026-10-13-event-sequence-patterns-design.md
**Exploration:** quick
**Status:** revised (decision review R1-15, R1-16). Changed: golden worked-example corpus added as the coherence and acceptance mechanism; expected-case execution placed in piece 2; #600 mapping check added; playbook descoping to be recorded on #1015. Implementation-ready specs for all five pieces retained.

## D9: Clause matching — shape first, then phrases

**Choice:** A clause is matched in two steps.
1. A small fixed set of clause-shape templates with typed slots (for example `${subject} is over ${value}`), together with their admitted variations, is matched by a **rule-path complete-match query** on the registry. This is a new exhaustive query, not a threshold setting. Its rules:
   - every required element is matched;
   - every input token is consumed, with no trailing text;
   - the score is exactly 1.0;
   - anchor positions are enumerated rather than taken at the first anchor: wherever a slot's following literal occurs more than once, each split is tried (bounded backtracking; shapes are short and few);
   - every shape in the clause namespace is evaluated, with no trie candidate pruning (#964);
   - clause namespaces hold structural patterns only, with no regex tier;
   - embedding rescue, the adaptive fallback and the classification cache are all off.
   The query returns every complete segmentation of every shape.
2. Each captured slot is resolved against the derived lexicon by a phrase resolver that supports navigation chains ("the total of the invoice of the customer"), modifiers (D3) and determiners (D13), but no branching or embedded conditions.

Uniqueness is counted over **distinct typed results**. All complete segmentations, across every pattern of every shape, are resolved and type-checked. The resulting trees are deduplicated by tree equality: same template, same slot resolutions, same referent bindings. Exactly one distinct tree is acceptance. None is a rejection with a near-miss diagnostic. Two or more different trees is an ambiguity rejection. Two segmentations producing an identical tree are not ambiguous. This can happen through two patterns of one template (`TemplateDefinition.patterns`), or through a declared optional element matched one way or the other. The same rule applies inside the phrase resolver: experiment 1 found "of" inside property names producing multiple phrase parses.

**Function words compare by surface on the rule path.** `StructuralMatcher` accepts a literal when the lemma **or** the surface matches. Lemma matching erases tense and agreement: experiment 1 found "was overdue" matching "is overdue". On the rule path:
- content words compare by lemma, so plurals and inflections still match;
- function words compare by surface, within declared agreement sets (`is`/`are`, `has`/`have`). The function words are copulas, auxiliaries, determiners, prepositions and negation.

Tense other than present (`was`, `has been`) is rejected with a diagnostic unless a shape declares it, as `has had no payment in <duration>` does.

Text literals are written in double quotes. Quoted content is opaque to anchor matching and to lexicon resolution, so `the supplier is "Smith and Sons"` cannot split at `and`. Typed nodes are produced by a post-match binder keyed by `(namespace, template name)` over the existing string-map result; the registry's return type is unchanged. All matching happens at authoring time: the stored tree is compiled once, and nothing re-matches text at run time.
**Alternatives:**
- Expand every model member against every clause shape into concrete templates — no new resolver, but template count multiplies with the model and each addition risks collisions.
- Change the registry to return typed nodes — string maps are baked into match results, fixtures, generation and the model fallback parser; high cost for no gain over a binder.
- Reuse `StructuralMatcher.match` as it is, with a strict score threshold — rejected. The existing matcher returns a partial match when input runs out (score `matched / required`, so "the invoice is over" scores 0.75 against `${subject} is over ${value}`). It never checks that all tokens were consumed, so `${subject} is overdue` matches "the invoice is overdue and the customer is blocked" with score 1.0 and drops the conjunct. And `captureClause` stops at the first anchor lemma without backtracking.
- Registration-time ban on anchor words inside lexicon entries — rejected as too restrictive ("in stock" and "over limit" are legitimate); enumeration plus uniqueness after typing handles them.
**Rationale:** Keeps the template count proportional to the grammar, not the model, and reuses the matcher's tokenisation, lemma matching and element model. It closes the silent mis-binding gap (partial matches, trailing text, greedy capture, first match wins) by requiring complete matches, enumerating splits, and counting uniqueness over well-typed parses.
**Trade-offs:** The phrase resolver and value parsing (numbers, money, durations, dates, quoted text) are new code. A complete-match enumeration mode is new code in the structural matcher, with a new registry query beside the best-match query. Exhaustive evaluation of the clause namespace is acceptable only because the namespace is small. It must stay platform-authored (D7).
**Depends on:** D3, D6, D13
**Sources:** explorations/code-verification.md; explorations/experiments-round1.md (experiment 1); platform/template-registry-nlp-svo/src/main/java/io/casehub/template/registry/nlp/svo/StructuralMatcher.java (`match`: `break` on token exhaustion, no end-of-input check; `captureClause`: first next-literal lemma; literal comparison `lemma().equalsIgnoreCase || surface().equalsIgnoreCase`)
**Exploration:** quick
**Status:** revised (decision review R1-03, R1-10, R1-19; round 2 R2-09). Round 1 changed: rule-path complete-match query with enumeration of anchor splits replaces reuse of the best-match matcher; uniqueness counted after typing; quoting rule for text; all adaptive tiers and the cache off; authoring-time-only matching stated. Round 2 changed: uniqueness counted over distinct trees, not segmentations, at clause and phrase level; function words compared by surface within agreement sets, with non-present tense rejected (experiment 1 evidence). Experiment 1 also confirmed the core design: strict mode plus split enumeration scored 100 of 100.

## D10: Model descriptor — platform descriptor as canonical form, reflection and JSON Schema providers, per-context accessors

**Choice:** A new domain-model descriptor with a provider SPI. It holds:
- types and their identity;
- properties with wire name (identity, D4), Java bean name where Java-sourced, value type, cardinality, and unit or granularity;
- enum values;
- relations with target type, cardinality and declared or derived inverse;
- modifier designations (D3).

The descriptor is the canonical form. It is neither JSON Schema nor Java: it is a small platform record model in its own API module, which depends on yaml-core for `ValueType` (placement in D14). It cannot go in `platform-api`, which must stay free of casehubio imports. Experiment 4 showed that each property needs a declared unit or granularity (whole dollars versus cents) for boundary examples; experiment 1 showed that Java primitives carry no unit.

*Fact model per consumer context, verified in code.* Each context has its own root and naming, so "the compiled path" depends on the context:
- **Subscription filter** (`SubscriptionEngine.compileFilter` / `extractProperties`). The root is a flat map built by reflection over the `SubscribableEvent` POJO's zero-argument public methods. Keys are bean names: `getX` gives `x`, boolean `isX` gives `x`, any other method gives its own name (record accessors). The jq engine then applies `ObjectMapper.valueToTree` to that map (`JQExpressionEngine`), so **nested** values appear under their **Jackson** names. MVEL walks nested values by bean property instead. There is no `.data` envelope.
- **RAS expression rule** (`CloudEventExpressionContext.build`). The root is the CloudEvent envelope (`type`, `source`, `subject`, `id`, `time`, the extensions), and `data` is the JSON payload parsed with a plain `ObjectMapper`. Payload paths are `.data.<jsonName>`. Non-JSON content types give an empty `data`.
- **RAS Drools** (`DroolsGanglion.detect`). It inserts the `CloudEvent` itself plus the objects produced by deployer-written `DroolsObjectExtractor`s. It deletes the CloudEvent after `fireAllRules`; extracted objects stay. Paths are a data-map accessor on the CloudEvent, or bean accessors on extracted types.

*Accessors are per consumer context, not per language.* The descriptor does not store accessor strings. Each consumer context supplies an **accessor strategy** that maps a descriptor path to a target expression from the member's recorded names:
- subscription and jq: bean name at the root, then Jackson names below it;
- subscription and MVEL: bean names throughout;
- RAS expression rule and jq: `.data.` followed by JSON names;
- Drools: data-map access or bean accessors.

The compile-backend SPI therefore takes `(language, consumer context)` (D14). One member identity (the wire name) holds across all contexts. Each context's path is derived from it, never stored.

*Providers:*
1. **Java reflection** (first): `SubscribableEvent` types for subscriptions, payload classes for RAS events where a Java type exists, extractor output types for Drools, and Java-modelled domains. It records both the bean name and the Jackson wire name per member, because the subscription context needs both.
2. **JSON Schema** (second): event types that have only a payload schema and no Java type, and map-based targets. It covers types, `enum`, `format: date | date-time | duration`, arrays, and `$ref`. Entity references by id (`customerId` refers to Customer), money and units use `x-casehub-*` extensions.

The descriptor can be exported to JSON Schema for publication with the authoring schema (D1).

*Value types: one vocabulary.* The scalar value types extend yaml-core's `io.casehub.yaml.core.type.ValueType` (today STRING, INTEGER, BOOLEAN, NUMBER) with DATE, DATE_TIME, DURATION and MONEY. That vocabulary was unified by #429, and the extension carries parse, Java-type and `ParameterType` mappings, so YAML step typing gains the same scalars. Enum, entity and list are composite descriptor types built over those scalars, not new scalars. `VariableConstraint` stays a capture-level constraint (String or Enum) in the registry. Slot types in clause shapes are descriptor types checked by the phrase resolver (D9), so the binder works in one type system and does not translate between three.

**Alternatives:**
- Java classes by reflection as the only provider, justified by "Drools rules run against Java objects" (original D10) — rejected. The premise is wrong for RAS by default (see the fact model above), and payload-schema-only event types need another provider. Reflection is first again since round 2 of decision review, but for a different and verified reason: the piece-1 subscription context is built from Java POJOs.
- JSON Schema as the first provider (round 1 revision) — rejected. The subscription context, the first piece-1 consumer, is a bean-name map over a Java POJO, not a payload.
- Per-back-end (per-language) accessors stored on the descriptor (round 1 revision) — rejected. jq has two different roots (a flat bean-name map with Jackson-named nesting, versus a CloudEvent envelope with `.data`), so the language alone cannot determine the path.
- Normalise `SubscriptionEngine` to build its context with Jackson (`valueToTree(pojo)`), so that wire names are uniform — not decided here. It would remove the bean-name and Jackson split for subscriptions, but it changes the meaning of existing subscription filters wherever bean and Jackson names differ, and it drops non-getter methods (`type()`, `tenancyId()`) from the context. It is recommended as a separate platform issue. The per-context accessor strategy is needed either way, because the RAS envelope root differs.
- JSON Schema as the canonical form, with reflection as a producer of it (raised in decision review R1-05) — rejected as canonical, adopted as a provider. JSON Schema is a validation language, not a domain model. Entity identity, references by id, inverse relations, modifier designations and per-back-end accessors would all be `x-` extensions, so JSON Schema would carry the model without defining it. Composition keywords (`oneOf`, `allOf`, `if`/`then`) also do not map to a clean type graph. The platform does not currently publish or resolve CloudEvent `dataschema` URIs: they are only passed through in `CloudEventFixtureBuilder`. Event types therefore do not get schemas "for free": a schema source per event type is new work, and it is the work this provider requires.
- Existing event descriptors (`EventTypeDescriptor` / `EventFieldDescriptor`) — flat, free-string types, no enum values or entity links; cannot support navigation.
- Separate value-type vocabulary for the descriptor — rejected; it would reintroduce the parallel vocabularies #429 removed.
- Hand-written model file — authored data that drifts from code.
**Rationale:** The descriptor is the structure the lexicon (D3), the type checker (D9) and the accessor strategies need. Owning it gives one shape for all providers and contexts. Reflection is first because the piece-1 subscription context is a Java POJO, and reflection also covers RAS payload classes and Drools extractor types where they exist.
**Trade-offs:** Schema-only event types need a schema source per event type; the platform does not resolve `dataschema` today. Extending `ValueType` ripples into yaml-core (parse, `javaTypes`, `toParameterType`). `ValueType.accepts("java.math.BigDecimal")` would then hold for both NUMBER and MONEY, so the reflection provider types `BigDecimal` as NUMBER unless the member or type declares money; experiment 1 needed exactly this one type-level override. DURATION parsing reuses yaml-core's `DurationParser`. Lexicon quality depends on naming in the source class or schema. Temporal Drools patterns need event facts that persist across `detect` calls (see Constraints).
**Depends on:** D3
**Sources:** explorations/code-verification.md; explorations/experiments-round1.md (experiments 1 and 4); platform/subscriptions/src/main/java/io/casehub/platform/subscription/engine/SubscriptionEngine.java (`compileFilter`, `extractProperties`); platform/expression-core/src/main/java/io/casehub/platform/expression/JQExpressionEngine.java (`mapper.valueToTree(context)`); ras/runtime/src/main/java/io/casehub/ras/runtime/CloudEventExpressionContext.java; ras/ras-drools/src/main/java/io/casehub/ras/drools/DroolsGanglion.java (`detect`: insert CloudEvent, insert extractor output, `fireAllRules`, delete CloudEvent handle); platform/yaml-core/src/main/java/io/casehub/yaml/core/type/ValueType.java; platform/yaml-core/src/main/java/io/casehub/yaml/core/resolver/VariableConstraint.java; platform/docs/specs/issue-429-yaml-type-system/decisions.md (D1 unified type vocabulary); platform/event-simulation-core/.../CloudEventFixtureBuilder.java (only `dataschema` use)
**Exploration:** quick
**Status:** revised (decision review R1-05, R1-14; round 2 R2-01). Round 1 changed: the premise corrected against the code; canonical form is a platform descriptor; fact model per target stated; value types extend yaml-core `ValueType` instead of forming a fourth vocabulary. Round 2 changed: the subscription fact model corrected (bean-name root map, Jackson-named nesting under jq); reflection is first and JSON Schema second; accessors are derived per consumer context by accessor strategies, not stored per language; members record bean name plus wire name, and unit or granularity; the BigDecimal precedence and `DurationParser` reuse are stated.

## D11: Sequencing surface — outline keywords over event clauses

**Choice:** Sequences are expressed with outline keywords over ordinary event clauses:
- `in order:` (followed-by), with nested `in order:` for sub-sequences;
- circuits: the D13 group keywords (`all of:`, `any of:`, `exactly one of:`, `at least N of:`, `not all of:`) over event clauses;
- repetition: `N or more times:`, `N to M times:`, `exactly N times:`, `optionally:`;
- time windows: `within <duration>`;
- absence windows: `with no <event> in between`, `no <event> within <duration>`. The second covers absence after a deadline, i.e. a timeout, as in exp3 rule 25.

Tree nodes:
- `sequence(selection, steps)`
- `group(op, count?, children)`, one node shared with D13 (below)
- `repeat(min, max, selection)`
- `window`
- `absence`

**One group node for circuits and logical groups (from decision review R2-04).** A logic circuit is a boolean combination of event occurrences; a D13 group is a boolean combination of conditions. The boolean operator is the same in both. Being an event is a property of the leaves, not of the group: an event leaf is anchored to an occurrence and a time, a state leaf is evaluated against facts. So D11 and D13 share one node, `group(op ∈ {all, any, none, exactly-one, at-least-N, not-all}, count?, children)`. Validity depends on the kinds of children:
- **State children only:** every op is valid.
- **Event children only:** valid ops are `all`, `any`, `exactly-one`, `at-least-N` (matched in any order, per the Drools assumption), and `not-all` (NAND). `not-all` is valid only inside a window or between two steps. `none` over event children is rejected, with a diagnostic pointing to the absence forms `with no <event> in between` and `no <event> within <duration>`. Absence has one surface and one node, not two.
- **Mixed children** (for example `a transfer is requested` with `the customer is suspended`). Valid ops are `all` and `any`. State children are evaluated at the time the event part of the group is matched (the match time). Windows, `selection` and `consume` apply to the event children only. `exactly-one`, `at-least-N`, `not-all` and `none` over mixed children are rejected, because counting heterogeneous leaves at different times has no clear meaning.

The golden corpus (D8) includes at least one mixed group, one event-only group and one rejected `none` over events.

**Selection policy is a first-class attribute of `sequence` and `repeat` (from decision review R1-06):**
- `matchPer`:
  - `last` — **default**. One match per completing (final) event. Earlier steps are existentially quantified, so given A1 A2 B, `in order: A, B` fires once, for B. This is the reading of "flag the account when a transfer follows failed logins": the trigger is the last event, not every combination of earlier ones.
  - `first` — one match per starting event. Surface: `for each <event clause>, in order:`. Given A1 A2 B it fires twice, once for A1→B and once for A2→B.
  - `combination` — every distinct combination. No outline surface yet; it is in the tree enum so that adding a surface later does not change the tree shape.
- `consume` (boolean, default `false`): whether events that took part in a match can take part in later matches of the same rule.

**Sequences ending in an absence step (from decision review R2-05).** Some sequences complete on a timer expiry rather than an event, for example `in order: a transfer is requested` followed by `no transfer approval within 24 hours`. In such a sequence:
- the completing point of a candidate match is the deadline of that candidate's start;
- each unanswered start has its own deadline, so the policy is necessarily `first`: one firing per unanswered start;
- the parser sets `matchPer=first` for such sequences and stores it explicitly. A `last` stated explicitly, through any future surface, is rejected with a diagnostic;
- `consume` is irrelevant to the expiry itself. It still governs whether the started event can take part in other matches of the same rule.

Given A1 at t0, A2 at t5 and no B, with a 10-minute deadline, the rule fires twice: at t10 for A1 and at t15 for A2. A golden corpus entry pins this case.

Defaults are stored explicitly in the tree, never implied by emitted DRL, so a change in compile rules cannot change the meaning of a stored rule (D4). The default depends on the shape: `last`, except `first` for absence-ending sequences.

**Correlation is ordinary binding (see D12; from decision review R2-06).** There is no `correlation` attribute. The first step that mentions the shared entity introduces it as a referent: "a login fails for an account". Later steps refer to it: "a transfer is requested for the account". Each step's event clause binds the referent through its own event type's descriptor path, for example `.account` on one event type and `.data.sourceAccount` on another, and the compiler emits per-step joins. The phrase "for the same <entity>" has one fixed meaning: a referent shared by every step of the enclosing `in order:` that carries it. The referent is introduced at the sequence. It is the same referent for every iteration of a repeated step, and it is accessible after the sequence. That makes the form exp3 authors wrote on every step (rules 6, 7, 14, 19, 29) valid as written. The compiler may drop the joins when the target's partition key (RAS `correlationKey`) provably equals every step's path. The tree never relies on deployment configuration for its meaning. Exp3 schema v1's experimental shortcut ("all events in one `in order:` are for the same account") is superseded: it is implicit meaning, and it assumes one shared path.

Scope and semantics are modelled on Esper's event pattern language (followed-by, and / or / not, repetition, time guards, `every`) and on the SASE selection strategies. DRL compile rules are deferred until Drools sequencing syntax is final.

**Playbook mapping check (from decision review R1-16):** the core design includes a table mapping each node above onto the #600 primitives. Expected mismatches to confirm:
- `group any` over events (declarative alternation) versus `race:` (first to complete, competing consumers);
- `consume=false` versus `from:` reads, which always consume;
- `matchPer=last` versus a single-pass `block:`.

The table records whether each node is compilable to playbooks. It does not commit to compiling.
**Alternatives:**
- Inline operators in one sentence ("A or B followed by C within 10 minutes") — reads well for trivial cases, but precedence between or / followed-by / within is ambiguous; could be added later as a short form for unmixed cases.
- Leave selection policy to the compile rules — rejected. Meaning would then be fixed implicitly by whichever DRL is emitted later, which either changes the meaning of stored trees or forces a later change to the tree shape that D8 says is fixed now.
- Separate `circuit` and `quantified` nodes, chosen by position (round 1 revision) — rejected. The same keyword would map to two nodes, mixed event and state groups would have no defined meaning, and `none of:` over events would duplicate `absence`.
- A single `correlation(entityType, perStep paths)` attribute — rejected in favour of a referent. A referent gives the same per-step joins, and correlation and ordinary binding become one mechanism.
- Reuse the #600 playbook algebra as the sequence IR — rejected. #600 is operational: it describes what an execution does, with channel reads that consume. Detection over a stream is declarative, so it needs selection semantics that #600 does not have. The mapping table above records where the two meet.
**Rationale:** A logic circuit is the any/all grouping the outline already has, applied to events; no new matching machinery. Selection and consumption are what most define the meaning of a sequence pattern (Esper `A -> B` versus `every A -> B`; SASE skip-till-next versus skip-till-any), so they are part of the tree.
**Trade-offs:** Assumed semantics may shift when Drools sequencing lands: unordered within a circuit; windows scope a step or a whole sequence; NAND and absence valid only within a window or between steps; `matchPer=last` and `consume=false` expressible in Drools sequencing. Today `DroolsGanglion` deletes the inserted CloudEvent after each `fireAllRules`, so the Drools target needs event facts that persist (extracted, with event role and expiry) for any pattern spanning more than one event.
**Depends on:** D6, D12, D13
**Sources:** explorations/exp3/authored-round1.md (rules 6, 7, 14, 19, 25, 29); explorations/exp3/schema-v1.md; explorations/exp3/authored-round2.md (rule 25: `no transfer approval within 24 hours`); platform/docs/specs/issue-600-event-sequence-patterns/2026-10-13-event-sequence-patterns-design.md; ras/ras-drools/.../DroolsGanglion.java (`detect`, `session.delete(ceHandle)`)
**Exploration:** quick
**Status:** revised (decision review R1-06, R1-16; round 2 R2-04, R2-05, R2-06). Round 1 changed: selection policy (`matchPer`, `consume`) added as tree attributes with explicit defaults and a surface for `first`; `exactly N times:` and the deadline-absence form added; #600 mapping check; CloudEvent persistence added as a Drools-target assumption. Round 2 changed: `circuit` merged into the D13 `group` node, with validity by kind of child and mixed-group semantics; absence-ending sequences fixed to `matchPer=first`, completing at each start's deadline; the correlation attribute replaced by an ordinary D12 referent bound per step.

## D12: Reference and binding — explicit referents with DRT-style scope

**Choice:** A small, explicit subset of the ACE/DRT rules, enforced deterministically. The tree carries typed `referent(id, type, label?)` nodes, and clauses reference referent ids.
- **Introduction.** An indefinite noun phrase introduces a referent: `a customer …`, `an invoice …`, or a possession clause such as `a customer has an overdue invoice`, which introduces both and binds them by the relation. An indefinite used with a defined term also introduces one (`a customer is high-risk`). A bare introduction clause, `there is a <type>`, introduces a referent without asserting anything else. Exp3 needed this in rules 1, 5 and 15.
- **Reference back.** A definite noun phrase (`the invoice`) refers to the single accessible referent of that type. If none is accessible, the clause is rejected. If two or more are accessible, the clause is rejected unless labels are used.
- **Labels.** When two referents of one type must be in scope, each is introduced with a label (`an invoice A`, `an invoice B`) and referred to by label (`invoice A`). Labels are needed only when the same type appears twice. Rejection alone would leave comparisons between two instances, such as duplicate detection, inexpressible.
  - *Label token (from decision review R2-10):* a single uppercase letter, matched case-sensitively, recognised only in the position immediately after a type noun (`customer A`, `an order C`, `invoice D's total`). Label tokens are never lemmatised or lower-cased, and they are never matched against grammar literals or lexicon words. The article `a` never occurs directly after a type noun in any clause shape, so position plus case makes the two disjoint. A sentence-initial `A customer` is an article, because no type noun precedes it. A lexicon-build check rejects a type whose name would end in a single-letter word, which would make the position ambiguous.
- **Scope (accessibility).** A referent is accessible to later lines in its own block and in blocks nested inside it.
  - Referents introduced inside `none of:`, `any of:`, `exactly one of:`, `at least N of:` or `not all of:` are not accessible to sibling or later lines outside that block, because which branch held is unknown or was negated. A referent needed both inside and after such a group is introduced before it (`there is a customer`), then referred to inside.
  - Referents introduced inside `all of:` are accessible to later lines within that `all of:`.
  - **Rule frame (from decision review R2-02):** referents accessible at the end of the `When` block are accessible in `then:`. `then:` is the continuation of the condition scope, not a sibling block.
  - Referents in a definition's head (`Definition: a customer is … if`) are accessible in its body.
  - **Shadowing (from decision review R2-03):** the element referent of a `where:` collection (D13), and the element of a `determined` body (`every invoice of the customer is paid`), are accessible only inside their own block or clause. Within it they **shadow** outer referents of the same type: there, `the invoice` means the element, and an outer invoice is reachable only by its label. Shadowing follows block structure, not recency, so it is deterministic. A `where:` block whose body uses an outer referent of the element's type without a label is rejected with a diagnostic naming the shadowing.
- **Navigation is not binding.** "The customer of the invoice" is a path from a referent, not a new referent. Identical paths from the same referent denote one value, canonicalised in the tree, so they compile to one join. A to-many path ("the invoices of the customer") denotes a collection. It may be used only in quantified or aggregate positions (D13), never as a singular referent.
- **Event correlation is ordinary binding.** Steps of a sequence share an entity through a referent. Each step binds that referent through its own event type's path (D11), so there is no special correlation attribute. "for the same <entity>" denotes a sequence-scoped shared referent (D11). Correlation is always explicit in the tree. RAS session partitioning by `correlationKey` (`DroolsSessionKey`) is an optimisation the compiler may use when it provably coincides. It is never part of a rule's meaning, because it is per-deployment situation configuration that the tree cannot see.
**Alternatives:**
- `any of:` exports a referent that every branch introduces with the same type and label (raised in decision review R2-02) — rejected. It is a second way to say what `there is a <type>` before the group already says, which goes against D1's one form per meaning. The export rule is also non-local: whether a referent is visible depends on every sibling branch. Experiment 2 also shows that Drools splits `or` into sub-rules either way, so duplicate firings are a firing-granularity question (D17), not a scope question.
- Labels as digits (`invoice 1`) — rejected; they collide with numeric values ("the total of invoice 1 is over 2").
- Labels as letters excluding A and I — rejected; exp3 round 2 authors used `A`, `B`, `C`, `D` naturally (rules 32–36), and position plus case already separates the label `A` from the article.
- A sigil (`invoice #A`) — unnecessary given position plus case, and less natural to write.
- Reject outer and element referents of the same type with no shadowing — rejected; it would force labels in the commonest aggregate pattern (D13's flagship shape).
- ACE's full anaphora rules (D5, superseded): reflexive and possessive pronouns, recency-based resolution among several candidates, variables — more coverage than flat schema-like clauses need. Recency-based choice among two candidates is a guess, which D1 forbids.
- Reject on two candidates of one type, with no labels — rejected; it makes two-instance comparisons inexpressible.
- Rely on implicit correlation via RAS `correlationKey` — rejected; the rule's meaning would then depend on situation configuration outside the tree (D4).
**Rationale:** Issue #1015 names cross-clause unification as the crux. The outline makes scope explicit, so the DRT accessibility rules reduce to rules about blocks, and the deterministic subset is small. It fixes the IR for piece 1 (referent nodes, path canonicalisation) and the Drools compilation (joins on referents, not cross products).
**Trade-offs:** Labels add one surface form. Pronouns ("their", "it") are not supported; the author repeats the definite noun phrase.
**Depends on:** D1, D6, D10, D11
**Sources:** casehubio/platform#1015 ("the crux"); D5 (superseded, ACE anaphora rules); explorations/exp3/schema.md (introduce / refer rules, "for the same account"); explorations/exp3/authored-round1.md (NOTE on rules 1, 5, 10, 15); ras/ras-drools/.../DroolsGanglion.java (`DroolsSessionKey(ganglionId, situationId, correlationKey, tenancyId)`)
**Exploration:** quick (surfaced in decision review R1-02; informed by exp3 rounds 1 and 2 and experiment 2)
**Status:** revised (decision review round 2: R2-02, R2-03, R2-06, R2-10). Changed: `then:` sees the referents of the When block; shadowing of outer referents by `where:` and `determined` elements; correlation is a shared referent, with "for the same <entity>" defined; the label token class is defined by position and case; `any of:` export rejected in favour of introducing before the group.

## D13: Forward-rule outline — keyword set, quantifiers, collections and aggregation

**Choice:** The outline keyword set for forward rules (D8 pieces 1–2):
- **Rule frame:** `Rule: <name>`, then `When all of the following hold:`, then `then:` followed by one action clause per line. Referents accessible at the end of the When block are accessible in `then:` (D12). There is no `When any of the following hold:` frame (removed in decision review round 2). A top-level disjunction is written as `When all of the following hold:` with the shared referent introduced first (`there is a customer`), followed by `- any of:`. In the any-frame, no line exists outside the disjunction where the referents the actions need could be introduced, so the frame could not act on anything without a non-local export rule (D12 alternatives). None of the 59 rules authored in exp3 rounds 1 and 2 (27 plus 32) used it. There is no `otherwise`: an if/otherwise is written as two rules, which keeps rules independent under forward chaining (exp3 rule 26).
- **Groups (nestable):** `all of:`, `any of:`, `none of:` (negation over the whole block, scoped per D12), `exactly one of:`, `at least N of:`, `not all of:`. One tree node, `group(op, count?, children)`, shared with D11 circuits. Which ops are valid depends on whether the children are state clauses, event clauses or a mix (D11). `not: <clause>` (exp3 schema v1) is the single-clause short form of `none of:`.
- **Definitions:** `Definition: a <type> is <term> if all of the following hold:` (or `if any of the following hold:`, since the definition head supplies the referent) belongs to piece 5. Nothing in pieces 1–2 depends on it.
- **Firing granularity:** D17.
- **Rule-local collections:** an outline line `the <name> are the <plural noun> of <referent> where:`, followed by a nested condition block over the element referent, introduces a named collection referent of type `list<T>`. Later clauses in the rule use it by name, and it is not shared with other rules. This is the general filtered-collection construct. It avoids conditions inside phrases (D9) and avoids depending on piece 5.
- **Modifier short form:** single-property filters may use a D3 modifier before the noun ("the overdue invoices of the customer"). This is resolved by the phrase resolver, with no block needed.
- **Quantified and aggregate phrases** over a collection, either a to-many path or a named collection:
  - determiners `every`, `no`, `at least N`, `at most N`, `exactly N` in subject position;
  - aggregates `the number of <collection>`, `the total of the <property> of <collection>`, `the highest`/`lowest <property> of <collection>`, `the average <property> of <collection>`.

Tree nodes fixed for piece 1:
- `group(op, count?, children)`, shared with D11
- `collection(source path, element referent, filter?)`
- `aggregate(op, collection, value path?)`
- `determined(op, n?, collection, body clause)`

Example, the epic's "overdue invoices totaling more than $10,000":
```
- the late invoices are the invoices of the customer where:
  - the invoice is overdue
- the total of the amount of the late invoices is over $10,000
```
or, with the modifier short form, `- the total of the amount of the overdue invoices of the customer is over $10,000`.
**Alternatives:**
- Filter as an embedded condition inside the phrase ("the total of the invoices of the customer that are overdue") — rejected by D9; relative clauses reintroduce the nesting D6 moved into the outline.
- Filter only through named definitions (piece 5) — rejected; it would make piece 2 depend on piece 5, against D8's order.
- Modifier short form only — insufficient; it covers single-property filters only (exp3 rule 27 needs a date window plus an amount threshold).
- A split clause with a nested block in the middle (`the total of … where:` / block / `is over $10,000`) — rejected; one clause per line is the D6 invariant.
**Rationale:** Exp3 round 1 shows filtered aggregates and counts over filtered sets as the main gap in the forward-rule surface (rules 17, 20, 27). A named rule-local collection keeps clauses flat, gives the filter a block (so D12 scope applies), and compiles directly to a Drools `accumulate` over a filtered pattern, or to a jq `map(select(...))`.
**Trade-offs:** Named collections add one outline form, and their names enter the rule-local lexicon. Superlatives are limited to aggregate phrases ("the highest total"), not superlative clauses.
**Depends on:** D3, D6, D9, D12
**Sources:** casehubio/platform#1015 (flagship example); explorations/exp3/schema.md; explorations/exp3/authored-round1.md (NOTE on rules 11, 17, 20, 26, 27)
**Exploration:** quick (surfaced in decision review R1-07; informed by exp3 round 1)
**Status:** revised (decision review round 2: R2-02, R2-04). Changed: the `When any of` rule frame removed, with the reason recorded; `then:` scope stated; `quantified` replaced by the shared `group` node; `at least N of:`, `not all of:` and `not:` aligned with D11 and schema v1; firing granularity delegated to D17.

## D14: Placement and initial compile targets

**Choice:**
- **Platform** (template-registry family plus new modules) holds:
  - the tree and its JSON Schema;
  - the outline parser;
  - the clause grammar and the rule-path complete-match query (D9);
  - the lexicon builder;
  - the model descriptor API and its providers (D10). The descriptor depends on yaml-core, so it is not `platform-api`;
  - the variation-admission SPI with its default and reject-only strategies (D7);
  - the grammar store and rule store SPIs with their in-memory and JPA implementations (D16);
  - the reference evaluator over the tree, used at authoring time only (D15);
  - a **compile-backend SPI**, keyed by `(language, consumer context)` because accessors depend on the context's root (D10). It has two operations: `compile(tree, context)` and `evaluate(artefact, cases)`, which runs D15 expected cases;
  - the jq backend for the **subscription-filter** context (bean-name root, Jackson-named nesting), since the expression engines (`expression-core`, `DefaultExpressionEngineRegistry`) and subscriptions live in platform.
- **RAS** holds:
  - the jq backend's **RAS expression-rule** context accessor strategy (CloudEvent envelope, `.data.<jsonName>`) and its `evaluate`;
  - the DRL backend and its `evaluate`;
  - the generation of `DroolsGanglionConfig.programmaticRules` and `GanglionDescriptor.ExpressionRules`.

  These live in RAS because platform may not depend on RAS. RAS `evaluate` reuses `SituationReplayRunner` (deterministic, side-effect-free replay under a pseudo-clock) and platform's `CloudEventFixtureBuilder`, rather than new harness code. That `SituationReplayRunner` fits single-rule case evaluation is to be confirmed in the piece-2 spec.
- **casehub-work** (or a downstream integration repo) holds the governed admission strategy (D7).
- **Initial targets:** piece 1 compiles clauses and expressions to **jq** in two consumer contexts, subscription filters and RAS expression rules, with reflection as the descriptor provider for both (D10). Piece 2 compiles forward rules to **DRL**. MVEL and JEXL can be added later through the same SPI.
- **Output form:** the tree compiles to the existing engines' own languages. It does not register as a new `ExpressionEngine` type. All consumers stay unchanged, the compiled output can be inspected and diffed, and nothing interprets the tree at run time.
**Alternatives:**
- Register the tree as a new `ExpressionEngine` type — rejected. It needs edits to the closed switches in RAS YAML deserialisation, `GanglionDescriptor.Feature.fromYaml` and `SubscriptionEngine.extractExpression`, and it adds a run-time interpreter to maintain. Compiled jq or DRL gives the same result with no change to consumers.
- Everything in RAS — rejected; subscriptions and other platform consumers would then be unable to use the layer.
- MVEL as the first expression target — no advantage; jq is supported by both subscriptions and RAS expression rules.
- A compile-backend SPI keyed by language only (round 1) — rejected; jq has two roots with different naming (D10).
- Narrow piece 1 to one consumer context — rejected; the per-context SPI costs one accessor strategy per context, and the epic's existing NL targets are subscription events.
**Rationale:** Follows the repository-role rules: platform first in build order, with no casehubio dependencies. Keying backends by consumer context puts the fact-model differences (D10) in one place. Putting `evaluate` on the SPI lets platform drive acceptance (D15) for targets implemented in RAS without depending on RAS.
**Trade-offs:** Two repositories carry backends, and the SPI must be stable before piece 2. Each new consumer context needs an accessor strategy and an `evaluate`.
**Depends on:** D7, D8, D10, D15, D16
**Sources:** platform/CLAUDE.md (build order, no casehubio dependencies); explorations/code-verification.md (closed engine switches); platform/expression-core/.../DefaultExpressionEngineRegistry.java; platform/subscriptions/.../SubscriptionEngine.java; ras/runtime/.../CloudEventExpressionContext.java; ras/runtime/.../SituationReplayRunner.java; platform/event-simulation-core/.../CloudEventFixtureBuilder.java
**Exploration:** quick (surfaced in decision review R1-18)
**Status:** revised (decision review round 2: R2-01, R2-07, R2-08). Changed: compile-backend SPI keyed by `(language, consumer context)` with an `evaluate` operation; RAS-context accessor and `evaluate` placed in RAS, reusing `SituationReplayRunner` and `CloudEventFixtureBuilder`; grammar store, rule store and reference evaluator placed in platform.

## D15: Author-supplied expected cases

**Choice:** With every rule, the author also supplies expected cases: small fact sets, each marked fires or does not fire, written from the stated intent rather than from the outline. Any mismatch is a rejection. They are stored with the rule as provenance, and they are re-run whenever the rule is recompiled or a variation is admitted that could affect its parse (D7). A different model may be used to write the cases, which reduces errors correlated with the rule author.

*Case format (from decision review R2-08):* cases are written at descriptor level and are target-neutral: typed fact sets over descriptor types, with timestamps for events, and a fires or does-not-fire verdict. For a firing case, the verdict also gives the expected firing tuples (D17). Each backend materialises a case into its own context (D10):
- `SubscribableEvent` POJOs for subscriptions;
- CloudEvent fixtures, through `CloudEventFixtureBuilder`, for RAS expression rules;
- CloudEvent fixtures run through the deployment's extractors under a pseudo-clock, for Drools.

*Execution:* platform drives acceptance and calls `evaluate(artefact, cases)` on the compile-backend SPI for every target the rule compiles to (D14). For DRL that is implemented in RAS.

*Reference evaluator (from decision review R2-08):* a platform-side interpreter of tree semantics runs the same cases at authoring time, which gives a differential check. Each case's verdict is compared three ways: intent, the reference evaluator on the tree, and each compiled artefact. The disagreements locate the fault:
- intent ≠ tree: an authoring or meaning error, so the rule is rejected;
- tree ≠ artefact: a compiler bug in that backend, so the compiled artefact is rejected and the backend is reported.

This makes the tree's semantics executable rather than only documented. The reference evaluator is also the oracle for mutation (D7 Class I, and piece-4 boundary examples). It never runs at run time (Constraints).
**Alternatives:**
- Mutation-generated boundary examples only (piece 4) — they check what the reader approves, but they come after authoring and test the rule against itself. Expected cases test the rule against an independent statement of intent.
- No intent check — the readable outline alone does not catch operator-level errors (Catala study, D6-risk-mitigations).
- Cases written per target (POJOs, CloudEvent JSON) — rejected; intent is independent of the target, and per-target cases would multiply authoring and diverge.
- No reference evaluator, comparing cases against compiled artefacts only — rejected; it cannot tell a meaning error from a compiler bug, and it gives the backends no common oracle.
**Rationale:** This is the strongest mechanical gate available against meaning errors, both in authoring and in variation admission. A variation that flips meaning makes the compiled rule disagree with cases written from intent. The reference evaluator adds the check the cases cannot give alone: that every backend implements the tree's semantics.
**Trade-offs:** Authoring cost per rule. When one model writes both the rule and the cases, their errors are correlated (D6-risk-mitigations, "Correlated self-checking"). The reference evaluator is a second implementation of the semantics to maintain; disagreement with a backend is the point, not a cost. Execution needs compile plus evaluation on facts, so it lands in piece 2 (D8). The piece-1 jq contexts run cases through the expression engines directly.
**Depends on:** D1, D8, D10, D14, D17
**Sources:** explorations/D6-risk-mitigations.md (Risk 2: independent intent cross-check; Design consequences); explorations/experiments-round1.md (experiment 4: mutation kill rates; experiment 2: or-splitting); ras/runtime/.../SituationReplayRunner.java; platform/event-simulation-core/.../CloudEventFixtureBuilder.java
**Exploration:** quick (surfaced in decision review R1-15)
**Status:** revised (decision review round 2: R2-08). Changed: target-neutral case format materialised per backend; execution through `evaluate` on the compile-backend SPI; reference evaluator added as a differential oracle; expected firing tuples added to cases.

## D16: Grammar store, rule store and tenancy scope

**Choice:**
- **Grammar store.** A new, writable, durable store in platform: an SPI plus in-memory and JPA implementations, following the platform's module pattern (as acl-inmem and acl-jpa do). It holds the clause grammar's admitted variations, the lexicon overrides and pending proposals (D7). It also issues a durable, monotonic **grammar version** per grammar scope, which D4 records in each tree. #969's YAML corpus format is its seed and export format: the base clause grammar ships as a #969 corpus and is loaded as version 0. Admissions are written to the store, not to YAML.
- **Grammar scope.** Layered:
  - the **base clause grammar** (platform-authored shapes and the neutral set) is global;
  - **admitted variations and lexicon overrides** are per tenant, as an overlay on the base, and are keyed by `(tenancyId, descriptor)` for overrides.

  The grammar a tenant parses with is base plus that tenant's overlay, and D4's grammar identity includes the scope. D7's semantic regression re-parses only the rules of the tenant whose overlay changes. A change to the base grammar is a platform release, and it runs regression across all tenants as part of that release.
- **Rule store.** A platform SPI with in-memory and JPA implementations, tenant-scoped. It holds the tree, the provenance (original prose, pending proposal references), the lifecycle status (D4), the expected cases (D15), the grammar version, and the compiled artefacts per `(target, consumer context)`, each with compiler and descriptor versions. Platform owns it because the parser, drift check, recompilation and admission all run against it. Consumers receive compiled artefacts: RAS through `DroolsGanglionConfig.programmaticRules` and `GanglionDescriptor.ExpressionRules` generation (D14), subscriptions through their filter expressions. They never read trees.
- **Propagation.** The store is the source of truth. Parsing reads the tenant's current grammar version from the store, which is acceptable because authoring is not latency-critical. Active rules do not depend on the grammar at run time (D4), so a grammar change never needs a cluster-wide push for execution.
**Alternatives:**
- #969 YAML corpus as the durable store (round 1 assumption) — rejected. #969 is closed, loaded at startup, read-only and unversioned. It cannot accept admissions while a deployment is running, issue a version, or share an admission across nodes.
- Global grammar for all tenants — rejected. One tenant's admission would change parsing for every tenant, and regression would re-parse every tenant's rules. That is incompatible with the tenant isolation the platform applies everywhere else (`tenancyId` in subscriptions, RAS, `DroolsSessionKey`).
- Fully per-tenant grammar, base included — rejected. Platform-authored shapes are the language itself (D7: clause shapes are always platform-authored), and copying them per tenant adds drift with no isolation benefit.
- Rule store in RAS — rejected. Platform holds the parser, drift check and admission, and platform may not depend on RAS. Subscriptions are a platform target as well.
**Rationale:** D4 and D7 need a durable, versioned and writable grammar, and a home for the authoritative tree with its lifecycle and cases. Neither existed. Layered scope keeps the language global and the learning isolated.
**Trade-offs:** Two new stores with persistence modules. A tenant's phrasing that has been admitted does not carry over to other tenants; each tenant learns it separately. Base grammar releases carry cross-tenant regression.
**Depends on:** D4, D7, D14, D15
**Sources:** casehubio/platform#969 (closed; "loaded at startup"); platform/docs/specs/issue-972-atomic-namespace-version/decisions.md; platform/subscriptions/.../SubscriptionEngine.java (`tenancyId` check); ras/ras-drools/.../DroolsGanglion.java (`DroolsSessionKey`)
**Exploration:** quick (surfaced in decision review R2-07)
**Status:** captured

## D17: Firing granularity of forward rules

**Choice:** A rule fires once per distinct **firing tuple**, the combination of referents that the `then:` actions mention. Referents that are accessible but not mentioned in `then:` are existential: they constrain the match but do not multiply firings. A disjunction (`any of:`) never multiplies firings either. Drools splits `or` into sub-rules (experiment 2), so the compiled consequence is guarded by the firing tuple as an idempotency key, and a tuple that satisfies two branches fires once. For example:
- `a customer has an overdue invoice` then `escalate the customer` fires once per customer;
- with `notify about the invoice` instead, it fires once per invoice;
- with both actions, it fires once per (customer, invoice) pair.

The compile rule follows: referents not in the tuple, together with their conditions, compile inside `exists(...)` (DRL) or `any(...)` (jq) joined to the tuple referents.
**Alternatives:**
- Once per distinct combination of all introduced referents (exp3 schema v1 wording) — rejected. "Escalate the customer" would fire once per overdue invoice, which is the open question experiment 2 left ("fires once per (customer, invoice) pair, not once per customer"). Granularity would then depend on how many things the conditions happened to mention, not on what the rule acts on.
- Once per rule activation, whatever the bindings — rejected; it loses per-entity actions.
- Leave granularity to the engine (Drools `or` expansion and cross products) — rejected; meaning would be fixed implicitly by the compiler, against D4 and D11.
**Rationale:** The subjects of the actions are what the author is acting on, so they define how many times the rule acts. This is deterministic and readable from the outline, and it matches D11's `matchPer=last` reading for sequences: what fires is decided by what the rule is about.
**Trade-offs:** The compiler must group non-tuple referents into `exists` blocks correctly. It also needs an idempotency guard for `or` expansion, which ties into experiment 2's finding that actions need a proper exit from the ganglion (a results or actions channel convention). Expected cases (D15) state the tuples they expect to fire.
**Depends on:** D11, D12, D13
**Sources:** explorations/experiments-round1.md (experiment 2: `or` splits into sub-rules, consequence once per true branch; open question on per-pair firing); explorations/exp3/schema-v1.md ("A rule fires once for each distinct combination of the things it introduces")
**Exploration:** quick (implicit decision surfaced while answering decision review R2-02; evidence from experiment 2)
**Status:** captured

## Constraints (not decisions)

- **No model at run time:** execution is structural mapping only. Language models are used to generate text and to extend the matching data. Where text does not match, the existing registry pattern is reused: deterministic matching first, then a model fallback that proposes a new variation. The variation is registered once admitted (D7), so the same phrasing is matched structurally next time. On the rule path the fallback proposes variations only, never templates. Its extracted fields, the classification cache and embedding rescue are not used, and matching uses the complete-match query (D9). Reuse the existing template-registry tiers and tooling rather than building parallel machinery.

- **Surface style:** schema-like English is the expectation; naturalness of flow is not a goal. Minor variations in how the same thing is said are supported, but overall structure must match.

- **Coverage ambition:** the range of what can be expressed is aspirational — quantifiers, time windows, negation, superlatives, cross-clause reference — built up incrementally. This is achieved through outline structure and clause shapes, not through free-flowing sentence syntax. Ambition is bounded by practicality: a construct is in scope only if it can be implemented and maintained cheaply. Working test — a new clause shape or outline keyword is added as registered data (pattern, typed node, compile rule) with no change to the matching engine, and passes registration-time collision checks.

- **Drools sequencing:** upcoming. Known shape: a sequence is one logic circuit followed by another; a logic circuit is an AND / NAND / OR / XOR combination of event patterns; time windows and absence windows can be placed over these; sub-sequences nest; regular-expression-style repetition counts apply to sequence elements (e.g. any of A or B, followed by C). The tree shape and outline surface for these are designed now; the DRL compile rules wait for the final Drools syntax and are flagged in the sub-project issue as needing later design. Assumptions to confirm:
- events inside one circuit match in any order;
- a window can scope a whole sequence or a single step;
- NAND and absence are only meaningful within a window or between two steps;
- selection policy `matchPer=last` and `consume=false` (D11) is expressible;
- sequence facts persist across `detect` calls (today `DroolsGanglion` deletes the inserted CloudEvent after `fireAllRules`; only extractor output stays).

- **Compile once, authoring time only:** all clause and outline matching happens at authoring or registration time. RAS and subscriptions execute only compiled output (jq, DRL), and nothing re-matches prose at run time (D9, D14).
