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
- *Model members* are referenced by their **wire name**: the serialised property name in the descriptor (D10), which is also the path the compiled jq or DRL uses. It is not the Java member name and not the display word.
- *Grammar rules* are referenced as `(clause namespace, template name)`, plus the durable grammar version the rule was parsed under. #972's version is a monotonic long held in an in-memory ring. That is enough to correlate a match but not to identify stored grammar, so the grammar store keeps its own durable version (see D7 on persistence).
- *Status:* a stored rule carries a lifecycle status: `draft`, `awaiting-admission` (D7), `accepted`, `rejected`.
**Alternatives:**
- Prose authoritative, re-parsed on load — simpler to store and diff, but the meaning of a stored rule would depend on the grammar state at load time (see rationale).
- Java member name as member identity — a rename cannot be told apart from a delete plus an add, so stored trees would break exactly as prose would.
**Rationale:** (1) **The grammar grows.** Under D7, admitted variations and new clause shapes can make previously accepted prose ambiguous (rejected on reload) or rebind it to a different shape. If prose were authoritative, a stored rule's meaning would depend on the registry state at load time. With the tree authoritative, meaning is fixed when the rule is accepted. This is the main reason, and it makes the tree effectively mandatory rather than a preference. (2) **Vocabulary changes.** Changes to lexicon words and overrides change how a rule reads, not whether it loads (D3).
**Model renames:** renaming a Java field while keeping its wire name (`@JsonProperty`) does not affect stored rules. Changing a wire name changes the data contract: the compiled executable breaks too, so it is a migration. Removing a grammar rule or wire name that stored trees reference is blocked until those trees are migrated.
**Drift check:** on grammar or lexicon change, the canonical outline of each stored tree is rendered and re-parsed under the new grammar. A tree that no longer comes back unchanged is reported. This check costs little because D6 already provides both directions.
**Trade-offs:** Removing a grammar rule or model member that stored trees reference must be blocked or migrated. Wire-name changes are migrations, not renames.
**Depends on:** D3, D7, D10
**Sources:** docs/specs/issue-972-atomic-namespace-version/decisions.md (D2 monotonic long, D3 bounded in-memory ring)
**Exploration:** quick
**Status:** revised (decision review R1-08). Changed: rationale now led by grammar growth; member identity is the wire name; grammar identity and durable version defined; lifecycle status and drift check added. The tree-authoritative choice itself is unchanged and still awaits explicit confirmation by the owner.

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
- **Meaning-neutral difference (allowlist).** A variation qualifies for automatic admission only if it differs from an existing pattern of the same shape by tokens from a closed, platform-owned neutral set: determiners, auxiliaries and copula forms, punctuation, optional words, and slot reorderings the grammar declares permissible. Any other difference is non-neutral. That includes introducing or removing a polarity or operator-bearing word (`not`, `no`, `never`, `under`, `below`, `less`, `least`, `most`, `without`, `except`, …) or any word outside the neutral set. The set is an allowlist, so the flip class is closed by construction rather than by listing dangerous words.
- **Semantic regression.** The canonical outline and provenance prose of every stored rule are re-parsed with the candidate admitted. Admission fails if any stored rule now parses to a different tree or becomes ambiguous. The expected cases of the rule that triggered the proposal (D15) must also pass.
- **Collision.** Pattern-against-pattern overlap against every shape in the clause namespace, not one synthetic instance per pattern.

*Routing of non-neutral proposals:* synonyms of an operator or keyword ("exceeds" for "is over") are not clause variations. They are word overrides in the D3 lexicon, keyed to the grammar operator. Non-neutral proposals are never admitted automatically, under any strategy. They go to the governed strategy, or are rejected so the author rewrites.

*Strategies:*
- **Default:** automatic admission of neutral variations that pass the gates; non-neutral proposals are rejected.
- **Governed:** neutral variations are admitted as in the default; non-neutral proposals, including lexicon overrides, are queued for human approval. The SPI lives in platform. The implementation is built on casehub-work and lives in the casehub-work repo (or a downstream integration repo), never in platform, because platform has no casehubio dependencies.
- **Reject-only:** no growth.

*Pending admission:* a rule whose parse depends on a pending proposal is stored as a complete tree with status `awaiting-admission` (D4). The tree references the clause shape, which already exists, and its provenance references the pending proposal. On approval the status moves to `accepted` and the tree is not rewritten. On rejection it moves to `rejected` and the author must rewrite. A rule is not activated while awaiting admission, because the approval also validates this rule's mapping from phrasing to shape.

*Persistence:* admitted rule-path variations and overrides are part of the clause grammar. They are stored durably and versioned in the grammar store, which supplies the version referenced by D4. #971's in-memory-only learning (its D1) is not acceptable on the rule path. #969 (YAML corpus persistence) is the expected carrier, to be confirmed in the core spec.
**Alternatives:**
- Automatic only — lowest maintenance, but governed deployments need a human approval step and audit trail.
- Review only — safe, but reintroduces hand maintenance for everyone.
- Existing behaviour (model fallback returns a match with its own extracted fields) — a model decides meaning; not acceptable for rules.
- Automatic admission behind structural checks only (the original D7 default: maps to an existing template, preserves variables, passes collisions, re-matches) — rejected. The re-match check is circular, because the expected template is the model's choice. A meaning-flipping variation (`${subject} is under ${value}` attached to `over`) passes every check. #971 already records that same-namespace misclassification is self-reinforcing.
- Denylist of dangerous words instead of an allowlist — rejected; it is only as safe as the list is complete.
**Rationale:** Growth in phrasing that cannot change meaning stays automatic and cheap. Anything that might change meaning is governed or rejected, which matches the D6 risk-3 verdict that meaning-bearing vocabulary is a small reviewed set. Governance needs differ per deployment, so the policy is a plug-in point.
**Trade-offs:** Less automatic growth than the original default: operator synonyms need governance or a rewrite. Semantic regression costs one re-parse of stored rules per admission. Neutral-set maintenance is platform-owned.
**Depends on:** D1, D4, D6, D9, D15
**Sources:** explorations/code-verification.md (AdaptiveTemplateRegistry.adaptiveFallback, tryRegisterVariation; CollisionDetector); platform/docs/specs/issue-971-adaptive-semantic-variation (decisions D1 in-memory only; design §ClassificationCache, §Same-namespace misclassification); platform/CLAUDE.md (no casehubio dependencies)
**Exploration:** quick
**Status:** revised (decision review R1-04, R1-11, R1-12). Changed: variations only, with clause shapes always platform-authored; meaning-neutral allowlist and semantic-regression gate replace structural-only admission; classification cache and embedding rescue bypassed; operator synonyms routed to lexicon overrides; governed strategy placed outside platform; `awaiting-admission` lifecycle state; durable versioned persistence.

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

Uniqueness is counted after typing: of all complete segmentations, exactly one must resolve and type-check in every slot. None is a rejection with a near-miss diagnostic; two or more is an ambiguity rejection. Text literals are written in double quotes. Quoted content is opaque to anchor matching and to lexicon resolution, so `the supplier is "Smith and Sons"` cannot split at `and`. Typed nodes are produced by a post-match binder keyed by `(namespace, template name)` over the existing string-map result; the registry's return type is unchanged. All matching happens at authoring time: the stored tree is compiled once, and nothing re-matches text at run time.
**Alternatives:**
- Expand every model member against every clause shape into concrete templates — no new resolver, but template count multiplies with the model and each addition risks collisions.
- Change the registry to return typed nodes — string maps are baked into match results, fixtures, generation and the model fallback parser; high cost for no gain over a binder.
- Reuse `StructuralMatcher.match` as it is, with a strict score threshold — rejected. The existing matcher returns a partial match when input runs out (score `matched / required`, so "the invoice is over" scores 0.75 against `${subject} is over ${value}`). It never checks that all tokens were consumed, so `${subject} is overdue` matches "the invoice is overdue and the customer is blocked" with score 1.0 and drops the conjunct. And `captureClause` stops at the first anchor lemma without backtracking.
- Registration-time ban on anchor words inside lexicon entries — rejected as too restrictive ("in stock" and "over limit" are legitimate); enumeration plus uniqueness after typing handles them.
**Rationale:** Keeps the template count proportional to the grammar, not the model, and reuses the matcher's tokenisation, lemma matching and element model. It closes the silent mis-binding gap (partial matches, trailing text, greedy capture, first match wins) by requiring complete matches, enumerating splits, and counting uniqueness over well-typed parses.
**Trade-offs:** The phrase resolver and value parsing (numbers, money, durations, dates, quoted text) are new code. A complete-match enumeration mode is new code in the structural matcher, with a new registry query beside the best-match query. Exhaustive evaluation of the clause namespace is acceptable only because the namespace is small. It must stay platform-authored (D7).
**Depends on:** D3, D6, D13
**Sources:** explorations/code-verification.md; platform/template-registry-nlp-svo/src/main/java/io/casehub/template/registry/nlp/svo/StructuralMatcher.java (`match`: `break` on token exhaustion, no end-of-input check; `captureClause`: first next-literal lemma)
**Exploration:** quick
**Status:** revised (decision review R1-03, R1-10, R1-19). Changed: rule-path complete-match query with enumeration of anchor splits replaces reuse of the best-match matcher; uniqueness counted after typing; quoting rule for text; all adaptive tiers and the cache off; authoring-time-only matching stated.

## D10: Model descriptor — platform descriptor as canonical form, JSON Schema as first provider

**Choice:** A new domain-model descriptor with a provider SPI. It holds:
- types and their identity;
- properties with wire name, value type and cardinality;
- enum values;
- relations with target type, cardinality and declared or derived inverse;
- modifier designations (D3);
- per-back-end accessors.

The descriptor is the canonical form. It is neither JSON Schema nor Java: it is a small platform record model in its own API module, which depends on yaml-core for `ValueType` (placement in D14). It cannot go in `platform-api`, which must stay free of casehubio imports.

*Fact model per compile target, verified in code:*
- **RAS Drools:** `DroolsGanglion.detect` inserts the `CloudEvent` itself plus the objects produced by deployer-written `DroolsObjectExtractor`s. It deletes the CloudEvent after `fireAllRules`; extracted objects stay.
- **RAS expression rules and subscription filters:** jq, MVEL or JEXL over maps or JSON.

On the default path, then, the data model is the event payload schema, not a Java class.

*Providers:*
1. **JSON Schema** (first): event payload schemas and map-based targets. It covers types, `enum`, `format: date | date-time | duration`, arrays, and `$ref`. Entity references by id (`customerId` refers to Customer) and money or units use `x-casehub-*` extensions.
2. **Java reflection** (second): types produced by extractors for Drools, and Java-modelled domains. Wire names come from the Jackson serialisation names.

The descriptor can be exported to JSON Schema for publication with the authoring schema (D1). Per-back-end accessors compile descriptor paths to a jq path, an MVEL or JEXL path, or a Drools accessor on the CloudEvent data map or on an extracted type.

*Value types: one vocabulary.* The scalar value types extend yaml-core's `io.casehub.yaml.core.type.ValueType` (today STRING, INTEGER, BOOLEAN, NUMBER) with DATE, DATE_TIME, DURATION and MONEY. That vocabulary was unified by #429, and the extension carries parse, Java-type and `ParameterType` mappings, so YAML step typing gains the same scalars. Enum, entity and list are composite descriptor types built over those scalars, not new scalars. `VariableConstraint` stays a capture-level constraint (String or Enum) in the registry. Slot types in clause shapes are descriptor types checked by the phrase resolver (D9), so the binder works in one type system and does not translate between three.

**Alternatives:**
- Java classes by reflection as the first and primary provider (original D10) — rejected. Its premise, "Drools rules run against Java objects", is wrong for RAS by default (see the fact model above). It serves the narrowest consumer and leaves the event and map targets, which piece 1 and D11 need, to an unspecified later provider.
- JSON Schema as the canonical form, with reflection as a producer of it (raised in decision review R1-05) — rejected as canonical, adopted as first provider. JSON Schema is a validation language, not a domain model. Entity identity, references by id, inverse relations, modifier designations and per-back-end accessors would all be `x-` extensions, so JSON Schema would carry the model without defining it. Composition keywords (`oneOf`, `allOf`, `if`/`then`) also do not map to a clean type graph. The platform does not currently publish or resolve CloudEvent `dataschema` URIs: they are only passed through in `CloudEventFixtureBuilder`. Event types therefore do not get schemas "for free": a schema source per event type is new work, and it is the work this provider requires.
- Existing event descriptors (`EventTypeDescriptor` / `EventFieldDescriptor`) — flat, free-string types, no enum values or entity links; cannot support navigation.
- Separate value-type vocabulary for the descriptor — rejected; it would reintroduce the parallel vocabularies #429 removed.
- Hand-written model file — authored data that drifts from code.
**Rationale:** The descriptor is the structure the lexicon (D3), the type checker (D9) and the accessors need. Owning it gives one shape for all providers and targets. JSON Schema is the first provider because the default fact model of every current target is the event payload.
**Trade-offs:** A schema source per event type must exist; the platform does not resolve `dataschema` today. Extending `ValueType` ripples into yaml-core (parse, `javaTypes`, `toParameterType`) and YAML typed declarations. Lexicon quality depends on naming in the source schema or class. Drools rules over CloudEvents need a data-map accessor; temporal patterns need event facts that persist across `detect` calls (see Constraints).
**Depends on:** D3
**Sources:** explorations/code-verification.md; ras/ras-drools/src/main/java/io/casehub/ras/drools/DroolsGanglion.java (`detect`: insert CloudEvent, insert extractor output, `fireAllRules`, delete CloudEvent handle); platform/yaml-core/src/main/java/io/casehub/yaml/core/type/ValueType.java; platform/yaml-core/src/main/java/io/casehub/yaml/core/resolver/VariableConstraint.java; platform/docs/specs/issue-429-yaml-type-system/decisions.md (D1 unified type vocabulary); platform/event-simulation-core/.../CloudEventFixtureBuilder.java (only `dataschema` use)
**Exploration:** quick
**Status:** revised (decision review R1-05, R1-14). Changed: the premise corrected against the code; canonical form is a platform descriptor; JSON Schema is the first provider and reflection the second; fact model per target stated; value types extend yaml-core `ValueType` instead of forming a fourth vocabulary.

## D11: Sequencing surface — outline keywords over event clauses

**Choice:** Sequences are expressed with outline keywords over ordinary event clauses:
- `in order:` (followed-by), with nested `in order:` for sub-sequences;
- circuits: `all of:`, `any of:`, `exactly one of:`, `N of:`, `not all of:`;
- repetition: `N or more times:`, `N to M times:`, `exactly N times:`, `optionally:`;
- time windows: `within <duration>`;
- absence windows: `with no <event> in between`, `no <event> within <duration>`. The second covers absence after a deadline, i.e. a timeout, as in exp3 rule 25.

Tree nodes:
- `sequence(selection, correlation?, steps)`
- `circuit(operator, count?)`
- `repeat(min, max, selection)`
- `window`
- `absence`

**Selection policy is a first-class attribute of `sequence` and `repeat` (from decision review R1-06):**
- `matchPer`:
  - `last` — **default**. One match per completing (final) event. Earlier steps are existentially quantified, so given A1 A2 B, `in order: A, B` fires once, for B. This is the reading of "flag the account when a transfer follows failed logins": the trigger is the last event, not every combination of earlier ones.
  - `first` — one match per starting event. Surface: `for each <event clause>, in order:`. Given A1 A2 B it fires twice, once for A1→B and once for A2→B.
  - `combination` — every distinct combination. No outline surface yet; it is in the tree enum so that adding a surface later does not change the tree shape.
- `consume` (boolean, default `false`): whether events that took part in a match can take part in later matches of the same rule.

Defaults are stored explicitly in the tree, never implied by emitted DRL, so a change in compile rules cannot change the meaning of a stored rule (D4).

**Correlation is explicit (see D12):** "for the same <entity>" sets the `correlation` attribute to a descriptor path. The compiler may drop the join when the target's partition key (RAS `correlationKey`) provably equals that path. The tree never relies on deployment configuration for its meaning.

Scope and semantics are modelled on Esper's event pattern language (followed-by, and / or / not, repetition, time guards, `every`) and on the SASE selection strategies. DRL compile rules are deferred until Drools sequencing syntax is final.

**Playbook mapping check (from decision review R1-16):** the core design includes a table mapping each node above onto the #600 primitives. Expected mismatches to confirm:
- `circuit any` (declarative alternation) versus `race:` (first to complete, competing consumers);
- `consume=false` versus `from:` reads, which always consume;
- `matchPer=last` versus a single-pass `block:`.

The table records whether each node is compilable to playbooks. It does not commit to compiling.
**Alternatives:**
- Inline operators in one sentence ("A or B followed by C within 10 minutes") — reads well for trivial cases, but precedence between or / followed-by / within is ambiguous; could be added later as a short form for unmixed cases.
- Leave selection policy to the compile rules — rejected. Meaning would then be fixed implicitly by whichever DRL is emitted later, which either changes the meaning of stored trees or forces a later change to the tree shape that D8 says is fixed now.
- Reuse the #600 playbook algebra as the sequence IR — rejected. #600 is operational: it describes what an execution does, with channel reads that consume. Detection over a stream is declarative, so it needs selection semantics that #600 does not have. The mapping table above records where the two meet.
**Rationale:** A logic circuit is the any/all grouping the outline already has, applied to events; no new matching machinery. Selection and consumption are what most define the meaning of a sequence pattern (Esper `A -> B` versus `every A -> B`; SASE skip-till-next versus skip-till-any), so they are part of the tree.
**Trade-offs:** Assumed semantics may shift when Drools sequencing lands: unordered within a circuit; windows scope a step or a whole sequence; NAND and absence valid only within a window or between steps; `matchPer=last` and `consume=false` expressible in Drools sequencing. Today `DroolsGanglion` deletes the inserted CloudEvent after each `fireAllRules`, so the Drools target needs event facts that persist (extracted, with event role and expiry) for any pattern spanning more than one event.
**Depends on:** D6, D12
**Sources:** explorations/exp3/authored-round1.md (rules 6, 7, 14, 19, 25, 29); platform/docs/specs/issue-600-event-sequence-patterns/2026-10-13-event-sequence-patterns-design.md; ras/ras-drools/.../DroolsGanglion.java (`detect`, `session.delete(ceHandle)`)
**Exploration:** quick
**Status:** revised (decision review R1-06, R1-16). Changed: selection policy (`matchPer`, `consume`) added as tree attributes with explicit defaults and a surface for `first`; explicit correlation attribute; `exactly N times:` and the deadline-absence form added; #600 mapping check; CloudEvent persistence added as a Drools-target assumption.

## D12: Reference and binding — explicit referents with DRT-style scope

**Choice:** A small, explicit subset of the ACE/DRT rules, enforced deterministically. The tree carries typed `referent(id, type, label?)` nodes, and clauses reference referent ids.
- **Introduction.** An indefinite noun phrase introduces a referent: `a customer …`, `an invoice …`, or a possession clause such as `a customer has an overdue invoice`, which introduces both and binds them by the relation. An indefinite used with a defined term also introduces one (`a customer is high-risk`). A bare introduction clause, `there is a <type>`, introduces a referent without asserting anything else. Exp3 needed this in rules 1, 5 and 15.
- **Reference back.** A definite noun phrase (`the invoice`) refers to the single accessible referent of that type. If none is accessible, the clause is rejected. If two or more are accessible, the clause is rejected unless labels are used.
- **Labels.** When two referents of one type must be in scope, each is introduced with a label (`an invoice A`, `an invoice B`) and referred to by label (`invoice A`). Labels are needed only when the same type appears twice. Rejection alone would leave comparisons between two instances, such as duplicate detection, inexpressible.
- **Scope (accessibility).** A referent is accessible to later lines in its own block and in blocks nested inside it.
  - Referents introduced inside `none of:`, `any of:`, `exactly one of:`, `N of:` or `not all of:` are not accessible to sibling or later lines outside that block, because which branch held is unknown or was negated.
  - Referents introduced inside `all of:` are accessible to later lines within that `all of:`.
  - Referents in a definition's head (`Definition: a customer is … if`) are accessible in its body.
  - The element referent of a `where:` collection (D13) is accessible only inside its `where:` block.
- **Navigation is not binding.** "The customer of the invoice" is a path from a referent, not a new referent. Identical paths from the same referent denote one value, canonicalised in the tree, so they compile to one join. A to-many path ("the invoices of the customer") denotes a collection. It may be used only in quantified or aggregate positions (D13), never as a singular referent.
- **Event correlation.** "for the same <entity>" on a step of a sequence sets the `correlation` attribute of the `sequence` node (D11) to a descriptor path. Correlation is always explicit in the tree. RAS session partitioning by `correlationKey` (`DroolsSessionKey`) is an optimisation the compiler may use when it provably coincides. It is never part of a rule's meaning, because it is per-deployment situation configuration that the tree cannot see.
**Alternatives:**
- ACE's full anaphora rules (D5, superseded): reflexive and possessive pronouns, recency-based resolution among several candidates, variables — more coverage than flat schema-like clauses need. Recency-based choice among two candidates is a guess, which D1 forbids.
- Reject on two candidates of one type, with no labels — rejected; it makes two-instance comparisons inexpressible.
- Rely on implicit correlation via RAS `correlationKey` — rejected; the rule's meaning would then depend on situation configuration outside the tree (D4).
**Rationale:** Issue #1015 names cross-clause unification as the crux. The outline makes scope explicit, so the DRT accessibility rules reduce to rules about blocks, and the deterministic subset is small. It fixes the IR for piece 1 (referent nodes, path canonicalisation) and the Drools compilation (joins on referents, not cross products).
**Trade-offs:** Labels add one surface form. Pronouns ("their", "it") are not supported; the author repeats the definite noun phrase.
**Depends on:** D1, D6, D10, D11
**Sources:** casehubio/platform#1015 ("the crux"); D5 (superseded, ACE anaphora rules); explorations/exp3/schema.md (introduce / refer rules, "for the same account"); explorations/exp3/authored-round1.md (NOTE on rules 1, 5, 10, 15); ras/ras-drools/.../DroolsGanglion.java (`DroolsSessionKey(ganglionId, situationId, correlationKey, tenancyId)`)
**Exploration:** quick (surfaced in decision review R1-02; informed by exp3 round 1)
**Status:** captured

## D13: Forward-rule outline — keyword set, quantifiers, collections and aggregation

**Choice:** The outline keyword set for forward rules (D8 pieces 1–2):
- **Rule frame:** `Rule: <name>`, then `When all of the following hold:` or `When any of the following hold:`, then `then:` followed by one action clause per line. There is no `otherwise`: an if/otherwise is written as two rules, which keeps rules independent under forward chaining (exp3 rule 26).
- **Groups (nestable):** `all of:`, `any of:`, `none of:` (negation over the whole block, scoped per D12), `exactly one of:`, `N of:` (at least N).
- **Definitions:** `Definition: a <type> is <term> if all of the following hold:` belongs to piece 5. Nothing in pieces 1–2 depends on it.
- **Rule-local collections:** an outline line `the <name> are the <plural noun> of <referent> where:`, followed by a nested condition block over the element referent, introduces a named collection referent of type `list<T>`. Later clauses in the rule use it by name, and it is not shared with other rules. This is the general filtered-collection construct. It avoids conditions inside phrases (D9) and avoids depending on piece 5.
- **Modifier short form:** single-property filters may use a D3 modifier before the noun ("the overdue invoices of the customer"). This is resolved by the phrase resolver, with no block needed.
- **Quantified and aggregate phrases** over a collection, either a to-many path or a named collection:
  - determiners `every`, `no`, `at least N`, `at most N`, `exactly N` in subject position;
  - aggregates `the number of <collection>`, `the total of the <property> of <collection>`, `the highest`/`lowest <property> of <collection>`, `the average <property> of <collection>`.

Tree nodes fixed for piece 1:
- `quantified(op, children)`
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
**Status:** captured

## D14: Placement and initial compile targets

**Choice:**
- **Platform** (template-registry family plus new modules) holds:
  - the tree and its JSON Schema;
  - the outline parser;
  - the clause grammar and the rule-path complete-match query (D9);
  - the lexicon builder;
  - the model descriptor API and its providers (D10). The descriptor depends on yaml-core, so it is not `platform-api`;
  - the variation-admission SPI with its default and reject-only strategies (D7);
  - a **compile-backend SPI**;
  - the jq backend, since the expression engines (`expression-core`, `DefaultExpressionEngineRegistry`) and subscriptions live in platform.
- **RAS** holds the DRL backend and the generation of `DroolsGanglionConfig.programmaticRules` and `GanglionDescriptor.ExpressionRules`, because platform may not depend on RAS.
- **casehub-work** (or a downstream integration repo) holds the governed admission strategy (D7).
- **Initial targets:** piece 1 compiles clauses and expressions to **jq**, for subscription filters and RAS expression rules. Piece 2 compiles forward rules to **DRL**. MVEL and JEXL can be added later through the same SPI.
- **Output form:** the tree compiles to the existing engines' own languages. It does not register as a new `ExpressionEngine` type. All consumers stay unchanged, the compiled output can be inspected and diffed, and nothing interprets the tree at run time.
**Alternatives:**
- Register the tree as a new `ExpressionEngine` type — rejected. It needs edits to the closed switches in RAS YAML deserialisation, `GanglionDescriptor.Feature.fromYaml` and `SubscriptionEngine.extractExpression`, and it adds a run-time interpreter to maintain. Compiled jq or DRL gives the same result with no change to consumers.
- Everything in RAS — rejected; subscriptions and other platform consumers would then be unable to use the layer.
- MVEL as the first expression target — no advantage; jq is supported by both subscriptions and RAS expression rules.
**Rationale:** Follows the repository-role rules: platform first in build order, with no casehubio dependencies. It also feeds D10 directly, since jq over maps and DRL over CloudEvents plus extracted facts are the fact models the accessors must cover.
**Trade-offs:** Two repositories carry backends, and the SPI must be stable before piece 2.
**Depends on:** D7, D8, D10
**Sources:** platform/CLAUDE.md (build order, no casehubio dependencies); explorations/code-verification.md (closed engine switches); platform/expression-core/.../DefaultExpressionEngineRegistry.java
**Exploration:** quick (surfaced in decision review R1-18)
**Status:** captured

## D15: Author-supplied expected cases

**Choice:** With every rule, the author also supplies expected cases: small fact sets, each marked fires or does not fire, written from the stated intent rather than from the outline. They are run through the compiled rule at acceptance, and any mismatch is a rejection. They are stored with the rule as provenance, and they are re-run whenever the rule is recompiled or a variation is admitted that could affect its parse (D7 semantic regression). A different model may be used to write the cases, which reduces errors correlated with the rule author.
**Alternatives:**
- Mutation-generated boundary examples only (piece 4) — they check what the reader approves, but they come after authoring and test the rule against itself. Expected cases test the rule against an independent statement of intent.
- No intent check — the readable outline alone does not catch operator-level errors (Catala study, D6-risk-mitigations).
**Rationale:** This is the strongest mechanical gate available against meaning errors, both in authoring and in variation admission. A variation that flips meaning makes the compiled rule disagree with cases written from intent. The design consequence was already stated in D6-risk-mitigations but had not been carried into a decision.
**Trade-offs:** Authoring cost per rule. When one model writes both the rule and the cases, their errors are correlated (D6-risk-mitigations, "Correlated self-checking"). Execution needs compile plus evaluation on facts, so it lands in piece 2 (D8).
**Depends on:** D1, D8, D14
**Sources:** explorations/D6-risk-mitigations.md (Risk 2: independent intent cross-check; Design consequences)
**Exploration:** quick (surfaced in decision review R1-15)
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
