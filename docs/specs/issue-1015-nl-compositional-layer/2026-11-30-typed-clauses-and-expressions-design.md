# Typed clauses and expressions — design (sub-project 1 of casehubio/platform#1015)

Status: approved 2026-11-30. Decisions referred to as D1 to D26 are in `research/decisions.md`; experiment write-ups are in `research/`.

## 1. Purpose

One line of schema-like English about one thing is checked deterministically against a data model and turned into a typed tree. The tree can be rendered back to canonical English and compiled to a filter for the subscription engine. No language model takes part.

```
input      the customer has at least 3 overdue invoices          (root type: Customer)
tree       Count(Rel(root, Customer.invoices), filter = State(Invoice.status, overdue)) >= 3
canonical  the customer has at least 3 overdue invoices
filter     MVEL text evaluated by SubscriptionEngine over a Customer event
rejected   "the customer has at least 3 overdue invoice"  ->  diagnostic naming the plural
```

This is the foundation the other four sub-projects build on. It contains no outline, no reference between lines, no Drools, no learned variations and no paraphrase beyond standard English equivalences.

## 2. Scope

**In**
- A model descriptor and a provider that derives it from Java classes (D6).
- A lexicon derived from the descriptor (D3).
- A complete-match mode in the structural matcher, beside the existing mode (D4).
- The condition clause shapes of schema v2.1 that concern one root thing (section 6).
- A phrase resolver (D5) and the word classes (D20).
- Acceptance by uniqueness over normalised trees (D4).
- Tree types, a binder from match results to trees, and rendering of a tree to canonical text (D10).
- A compiler from a tree to an MVEL subscription filter, with the two subscription-engine corrections it needs (section 9).
- Diagnostics sufficient to say which part of a line was not understood (section 8).

**Out, and where it goes**
- Sub-project 2: the outline, groups other than a single `not:`, labels, things shared between lines, definitions, actions, firing, DRL.
- Sub-project 3: attribute paraphrase by typed constituents (D21), items with several statements, names and pronouns (D22), the structural pre-pass (D24), variations and their admission (D11).
- Sub-project 4: boundary examples and the evaluator (D13, D14).
- Sub-project 5: definitions used for backward chaining, event sequences.
- Change clauses (`becomes`, `drops below`), reverse navigation and quantities over all things of a type are parsed to trees in this sub-project but have no filter form (section 9).

## 3. Entry point

```java
ClauseChecker checker = ClauseChecker.forModel(descriptor);      // builds lexicon and shape namespace once

ClauseResult r = checker.check("the invoice total is over $10,000", descriptor.type("Invoice"));

switch (r) {
    case ClauseResult.Accepted a  -> { a.tree(); a.canonicalText(); }
    case ClauseResult.Rejected x  -> { x.diagnostic(); }               // nothing matched
    case ClauseResult.Ambiguous m -> { m.readings(); }                 // two or more distinct trees
}

String filter = new MvelFilterCompiler(descriptor).compile(tree);   // throws NotCompilable with the reason
String text   = new ClauseRenderer(descriptor).render(tree);
```

`check` takes the root type: the type of the one thing the line is about. `the invoice`, `an invoice` and `the invoice's …` with the root type all denote the root. Any other thing must be reached from the root by a relation named in the model, or be introduced inside the clause (`has an overdue invoice`), where it is existential.

## 4. Components

| Component | Responsibility | New or existing |
|---|---|---|
| Model descriptor | Types, properties (value type, cardinality, unit, currency, nullability), enum values with their words and aliases, relations and their direction, stable member ids, entity identity | new |
| Reflection provider | Builds a descriptor from Java classes | new |
| Lexicon builder | Words for types, properties and values: identifier splitting (acronym-aware), plurals (rules, irregular table, per-model override), value aliases | new |
| Pre-tokeniser | Quoted text, money, numbers, percentages, ISO dates, durations and hyphenated terms become single tokens; trailing full stop, repeated spaces and capitalisation are removed | new (round 4 prototype) |
| Complete-match query | All alignments of all patterns that consume every token; surface-form literals; step cap | addition to `StructuralMatcher`, `SvoMatchingStrategy`, `MatchingStrategy`, `NlpTemplateRegistry` |
| Clause shapes | The registered patterns of section 6, grouped by subject kind | new data |
| Word classes | Critical-word equivalences, contraction pattern, generated verb forms, ignorable words | new data and a small matcher over it |
| Phrase resolver | Resolves slot text to a typed phrase against an expected type; returns every surviving parse | new |
| Binder | (shape name, resolved slots) to tree node; value parsing | new |
| Normaliser | Rewrites equivalent trees to one form (section 7) | new |
| Renderer | Tree to canonical text | new |
| MVEL filter compiler | Tree to filter text for `SubscriptionEngine` | new |

The existing matching path (regex tier, keyword filter, trie, greedy match, scores, near-miss, `CollisionDetector`, traces, lemmas, adaptive fallback, variation seeding) is neither used nor changed. Rule namespaces must be excluded from variation seeding and the adaptive registry.

## 5. Check procedure

1. Pre-tokenise the line.
2. Apply word-class normalisation to the fixed words: equivalent phrases for critical words map to one representative; contractions expand; ignorable words drop. Words in slot positions are untouched.
3. Ask the registry for every complete match in the clause namespace.
4. For each match, resolve each slot with the phrase resolver against the type the shape expects. A slot with no parse discards the match. A slot with several parses multiplies the match.
5. Bind each surviving combination to a tree and type-check it (operator against value type; state word against the property's values; number agreement).
6. Normalise the trees and compare. One distinct tree: accepted. None: rejected. Two or more: ambiguous, with the readings returned.

There is no score, no preference order and no best match. A reading the resolver finds ambiguous inside a slot counts as more than one reading; it is never dropped.

## 6. Clause shapes in this sub-project

From schema v2.1, section "Clauses", restricted to one root thing.

| Kind | Example |
|---|---|
| Comparison | `the invoice total is over $10,000` (`is over`, `is under`, `is at least`, `is at most`, `is`, `is not`, `is between … and …`) |
| State and yes/no | `the invoice is overdue`, `the invoice is not paid` |
| Property access | `the invoice total`, `the total of the invoice`, `the invoice's total` |
| Navigation | `the customer of the invoice`, `the invoice's customer`, chains of these |
| Possession and counts | `has an overdue invoice`, `has no pending invoices`, `has at least 3 overdue invoices` |
| Windowed possession | `has had no payment in 90 days`, `has had a payment in the last 30 days` |
| Dates against now | `is more than 30 days ago`, `is within the next 7 days` |
| Dates against dates | `is before`, `is on or after`, `is within 7 days of`, `is on the same day as` |
| Selection | `the most recent payment of the customer`, `the order of the customer with the highest amount` |
| Counts and aggregates | `the number of overdue invoices of the customer`, `the sum of the invoice totals of the customer`, with one property filter and one window |
| Arithmetic | `<number> times <property>` |
| Same or different | `the product of the order is the product of the invoice` (things reached from the root) |
| Change | `the invoice becomes paid`, `the customer's credit score drops below 500` (tree only) |
| Negation | `not: <clause>` on the same line |

Word classes applied to these shapes (D20): 53 critical words with 20 equivalent phrase pairs and the contraction pattern; the ignorable list; verb forms generated per model verb. Tense and modality outside those sets are rejected.

Two schema points are fixed here because experiments had to assume them: `between` includes both bounds; the sum of no things is zero.

Each shape is registered data: patterns, the expected type of each slot, the tree node it binds to, and its canonical rendering. Adding a shape changes no matching code.

## 7. Tree

Sealed types; every reference to the model is by stable member id.

```
Clause      = Compare(Value left, Op op, Value right)
            | Between(Value v, Value low, Value high)
            | State(Thing t, Member property, EnumValue value, boolean negated)
            | Exists(Thing owner, Relation r, Filter? f, Window? w, Quantity q)     // q: some | none | atLeast n | atMost n | exactly n
            | SameThing(Thing a, Thing b, boolean negated)
            | DateRelation(Value a, DateOp op, Duration? d, Value b | Now)
            | Change(Thing t, Member property, ChangeKind kind, Value? limit)
            | Not(Clause c)

Thing       = Root | Nav(Thing from, Relation r) | Select(Thing owner, Relation r, Filter? f, Order by)
Value       = Literal(type, value, unit) | Prop(Thing t, Member p)
            | Aggregate(Kind k, Thing owner, Relation r, Member? p, Filter? f, Window? w)
            | Times(number n, Value v)
```

**Normal form.** Before trees are compared or stored:
- a state word used as a modifier and the same word used as a clause on the same thing are one form;
- a comparison is stored with the property on the left; a converse comparison is flipped;
- `is` / `equals` are one operator, as are `is not` and "different";
- a count of zero and `none` are one form;
- for whole-number values only, `over n` and `at least n+1` are one form (never for money or measures).

Each rule is a true equivalence. Round 8 found 62 statements (63 by a second count) with one meaning and two tree forms; without this step they would be rejected as ambiguous.

## 8. Diagnostics

Minimum for this sub-project:
- the tokens no shape could account for, or the slot whose text did not resolve, with the reason (unknown word; known word of the wrong type; value not among the property's values, with the closest value named; singular or plural mismatch);
- for an ambiguous line, the readings as canonical text;
- for tense or modality, the present form;
- a diagnostic never proposes a rewrite that removes or changes a critical word.

Ranking of nearest shapes and wording for author models is not designed here (section 13).

## 9. Compilation to a subscription filter

Round 9 probe: 55 single-line clauses on a billing model, all accepted by the checker; 50 compiled; MVEL evaluated 129 of 129 hand-built cases correctly through `SubscriptionEngine.publish`, on both sides of every limit.

**Compiles:** comparison (number, money, text), between, state and yes/no, `not:`, forward navigation, possession and counts, windowed possession, dates against now and against dates, selection, aggregates with filter and window, `N times`, a property against an aggregate, same property of two related things.

**Does not compile, by nature of a filter over one event** (the compiler reports the reason):
- reverse navigation (the related things are not in the event);
- counts or absence over all things of a type;
- change clauses (the previous value is not in the event).

**What the compiler emits.** MVEL only. Money literals as `new java.math.BigDecimal("…")`; enum values as fully qualified constants; list elements cast to their element type; selection and aggregates as statement blocks with loops; null guards on every navigated member the descriptor marks nullable.

**What the descriptor must carry for this consumer:** the event type string per root type; Java name, Java type and list element type per member; the enum constant per state word; relation direction; nullability.

**Subscription-engine corrections included in this sub-project**
1. MVEL variables are typed from the first event's run-time values: an immutable list, a null value, or a later event with a different list class fails. Change: declare variable types from the event class's getter types.
2. The engine passes no imports to MVEL. Change: add `java.math` and `java.time`.

**Known engine risks, not corrected here** (each to be raised as its own issue)
- MVEL3 writes a lambda cache under `target/generated-classes/mvel`; a failed block compile followed by a successful one corrupts it for later processes.
- A filter that throws makes `publish()` throw; the effect on other subscriptions was not tested.
- JQ filters fail on any event containing a `java.time` value (serialiser without the time module). JQ is not a target of this sub-project.

## 10. Placement

| Module | Content | Depends on |
|---|---|---|
| `rule-language-api` (new) | Descriptor types and provider interface, tree types, `ClauseResult`, diagnostics types | nothing (pure Java) |
| `rule-language` (new) | Reflection provider, lexicon builder, pre-tokeniser, shapes, word classes, phrase resolver, binder, normaliser, renderer, `ClauseChecker`, `MvelFilterCompiler` | `rule-language-api`, `template-registry-api`, `template-registry`, `template-registry-nlp-svo` |
| `template-registry-api`, `template-registry`, `template-registry-nlp-svo` | Complete-match query (about 140 lines, additive) | unchanged |
| `subscriptions` | The two corrections of section 9; an integration test that runs compiled filters | test scope on `rule-language` |

The filter compiler emits text, so `rule-language` does not depend on `subscriptions`. `platform-api` is not touched. Module names are a proposal.

Both new modules are framework-neutral Java with constructor injection, in the manner of the repository's `-core` modules: no CDI and no Spring imports. Quarkus and Spring wiring modules are added when a consumer needs a bean, not in this sub-project. The existing `EventTypeDescriptor` / `EventFieldDescriptor` in `platform-api` are left as they are; a provider that builds a model descriptor from registered event types is a possible later addition.

The exploratory main-source changes on the feature branch (round 4) are replaced by reviewed implementation, and every `experiment1015*` test package and the boundary-examples experiment are removed before the branch lands. `docs/guides/contributor-guide.md` gains the new modules and the complete-match query.

## 11. Testing

Tests are written with the code, shape by shape.

- **Regression corpora from the experiments,** converted to fixtures with expected trees: authored rounds 1 to 3 (single-line clauses), the 26 negative and 10 positive probes, the corpus smoke set, the 242 morphology probes of round 5, the 55 clauses and 129 cases of the round 9 probe.
- **Complete-match query:** all alignments returned; trailing text never dropped; step cap; existing matcher tests unchanged (141, 63 and 115 before the change).
- **Uniqueness:** for every fixture, the number of distinct trees is asserted (0, 1 or more), not only acceptance.
- **Word classes:** each equivalence pair both ways; each excluded form (other tenses, passive for active, lemma-only matches) rejected.
- **Lexicon:** acronyms, irregular and same-form plurals, per-model override, value alias, misspelt value rejected with closest value.
- **Normaliser:** each equivalence, and each non-equivalence that must stay distinct (`over $2` against `at least $3`).
- **Round trip:** render(tree) is accepted and yields the same tree, for every accepted fixture.
- **Filter compiler:** every compilable kind against hand-built objects on both sides of each limit, through `SubscriptionEngine.publish`; null and empty-list cases; each non-compilable kind reports its reason.
- **Descriptor:** a model change that removes a member makes a stored tree unresolvable and is reported.

## 12. Evidence and its limits

- Matching, resolution and uniqueness: rounds 1, 2 and 4 (506 clauses on the real matcher: 482 with one tree, 24 with none, none with more).
- Word classes: round 5 (27 of 27 intended paraphrases; wrong accepts only from lemma matching, which is excluded). Generated verb forms are specified from that result and have not been measured.
- Filter compilation: round 9 probe, one model, hand-built events without null top-level values.
- Not exercised by any experiment: the reflection provider on real platform event classes; acronym splitting; rendering as a separate component (experiments compared trees, and rendered through the checker's own forms); the two engine corrections.

## 13. Open points

- Diagnostics for author models (nearest shape, wording). Needs design before sub-project 2 relies on reject-and-retry; flagged as high-capability design work.
- A tokeniser for rule namespaces: the shared tokeniser costs about 60 times the matching for output this path does not use.
- Adjacent variables in complete-match mode (count plus noun is one slot split in the binder today).
- A registration lint for typed shapes (a term equal to a state word; an optional element directly after a variable).
- Two contradictory state words on one thing (`is overdue paid`) are accepted today and must be rejected.
- Date comparison against a literal date; an inclusive `at least N ago`.
- Whether `rule-language` is the right name.

## References

- `research/decisions.md` — D1, D3 to D6, D10, D18 to D20, D24; governing principles
- `research/experiments-round1.md`, `experiments-round2.md` — matching, phrase grammar, lexicon derivation
- `research/experiments-round4.md` — complete-match mode on the real matcher; reused and bypassed parts
- `research/experiments-round5.md` — plurals, agreement, word classes
- `research/experiments-round8.md` — tree forms that must be unified
- `research/experiments-round9-expression.md` — filter compilation probe and engine findings
- `research/exp3/schema-v2.1.md` — clause forms
- `research/code-verification.md` — registry and engine code reading
- `template-registry-nlp-svo/…/StructuralMatcher.java`, `SvoMatchingStrategy.java`; `template-registry-api/…/MatchingStrategy.java`; `template-registry/…/nlp/NlpTemplateRegistry.java`; `subscriptions/…/engine/SubscriptionEngine.java`
- casehubio/platform#1018 (matcher hardening), casehubio/qhorus#549 (adoption of complete-match mode)
