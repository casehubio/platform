# Experiments, round 2 — working through what failed in round 1

> **Later rounds.** "Literals match on surface form; variants are listed as patterns" was replaced by three word classes: critical words exact with closed equivalence sets, generated content-verb forms, an ignorable list (round 5 §C, D20).
> "All-matches from the registry": round 4 kept the template model, pattern syntax and compile step but bypassed the registry's tiers, scores, collision detection and traces (`experiments-round4.md`).

Throwaway code. Each experiment compared alternative fixes. Limits are stated per section; gold labels and harsh-model corpora were written by the experimenting agent.

## A. Authoring against schema v1 (exp3/schema-v1.md, authored-round2.md)

A smaller model than the designer wrote 36 intents (30 original + 6 multi-entity) from the schema alone, first attempt. Self-assessment: 25 expressed, 7 partial, 4 stretched (round 1: 16 / 8 / 6 of 30). Not a parse result.

- Subject introduction: mostly `a customer is <state>` and `a customer's credit score …`; `there is a customer` when the first condition sat inside a group.
- Multi-entity: letters used unprompted wherever two things of a kind were compared; natural for 2–3 entities. Counts the only sensible form for "ten different customers", but give no handle on individuals.
- Remaining gaps: comparing two dates to each other ("within 7 days of each other"); aggregates over a filtered or windowed sublist; selecting by recency ("the most recent order"); change in a numeric property ("drops below"); action targets beyond the listed ones; definitions only described for customers.
- Joins were written as property equality ("the product of order A is the product of order B"); no dedicated correlation clause exists.
- The author itself flagged duplicate firing per ordering of letters.

## B. Clause matching alternatives (platform …/svo/experiment1015b/)

Independent corpus: 116 unique clauses extracted from both authored files (102 conditions, 14 actions; 19 event clauses counted, not matched).

| Configuration | Correct accept | Correct reject | Wrong reject | Mis-bind | Ambiguous | Known gap |
|---|---|---|---|---|---|---|
| Round 1 shapes (13) and resolver | 45 | 7 | 57 | 3 | 0 | 4 |
| 30 shapes + resolver additions | 105 | 7 | 0 | 0 | 0 | 4 |

- The 3 mis-binds: a label letter "A" was lower-cased into the article and dropped (`payment A's amount …` bound without the label). Fixed by treating a single capital letter after a noun as a label.
- Baseline rejections: 37 shapes promised by the schema but missing; 22 resolver gaps (labels 13, aggregates 4, entity equality 3, quoted text 2); 9 author strays; 0 genuinely ambiguous.
- Growing from 13 to 30 shapes: round 1 corpus stays 100/100, no ambiguity. Structural overlap grows (typically 4 shapes match structurally, up to 7+); uniqueness held because overlapping shapes were partitioned by type when written. Unpartitioned case not measured.
- Collisions found by probe: a defined term equal to an enum value ("active") is ambiguous (fails closed). `the customer is the customer` is accepted as a type-valid equality.
- "has at least N overdue invoices" cannot be two slots (adjacent variables are refused); count split in the binder.
- Reverse possession ("a customer has an order" when only Order.customer exists) wanted by 5 clauses — open decision.

Slot splitting, 263 clauses on a harsh model (18 awkward properties, 63 names); all alternatives had 0 wrong accepts and 0 mis-binds:

| Strategy | Correct | Wrong reject | Notes |
|---|---|---|---|
| Greedy capture + name lint | 249 | 10 | Lint would forbid 9–17 of 63 names, including the schema's own "last payment date"; the forbidden set grows as shapes are added |
| Enumerate all splits, resolver prunes | 259 | 0 | ~22 lines; avg 455 alignment calls per clause, max 1127; under 1 ms |
| Lexicon-first scan, then greedy | 254 | 5 | Breaks on boolean-style names ("is active") — swallows the shape's own "is" |
| Lexicon-first + raw greedy | 259 | 0 | Two mechanisms to reach the same result |

Recommendation: enumerate all splits. It also removes the optional-literal-after-variable defect.

Phrase resolver: restates as one grammar — `article? count? modifier* head label? (of-chain | possessive-chain)` resolved against an expected type, all parses then exactly one — reproducing round 1 100/100 and 112/116 on the independent corpus. Not enough alone: window relations need a separate relation lookup; aggregates and "N times <property>" need a sub-grammar (not built). Eight precedence rules written down (literal first; type-anchored parse beats bare property; per-slot uniqueness with no cross-slot disambiguation; state word must belong to exactly one enum property; property phrase beats element type in "has"; no navigation through a list; capital letter after a noun is a label; value slot takes its expected type from the subject).

Small items:
- Tense: lemma matching accepts was/were/had/exceeded and also nonsense ("is great than", "is no long pending"). Surface-form matching of literals rejects all of them and changes only 2 corpus clauses. Recommendation: literals match on surface form; variants are listed as patterns.
- Strict completeness is computable from `matchWithTrace` alone (0 false accepts in 14,202 clause × pattern pairs) but relies on fragile assumptions; a `complete` field on the trace result is the minimal API.
- Number-to-money coercion changes 1 of 263 clauses; recommend one-way coercion only once the descriptor carries currency and unit.
- Tokeniser: `$10,000` splits; `15%` splits; `€500`, `USD 500`, `10k` not recognised; ISO dates break; hyphenated terms split inconsistently; quoted text loses inner spacing. Recommendation: pre-tokenise quoted text, money, percentages and ISO dates into single placeholder tokens.
- Lexicon derivation needs acronym-aware splitting and an irregular-plural table.
- Diagnostics are weak: unranked per-shape failures, sometimes misleading, empty when no shape matches structurally.

## C. Drools semantics (ras …/drools/experiment1015b/)

Hand-written DRL probes in a raw KieBase built as the ganglion builds it (executable model, stream mode, pseudo clock), Drools 10.1.0. The round 1 parser and printer were not extended; compile rules below are specified, not implemented. Tests log observations rather than assert.

1. Any-of firing once: `exists ( b1 or b2 )` fires once for 0/1/2 true branches, nested groups, and a negated time-constrained branch. Same-fact comparisons can be one pattern with `||`. Fallback `not ( not b1 and not b2 )` also works. No new restriction, since branch bindings are already branch-scoped.
2. Per-subject vs per-pair: a thing introduced with a/an is for-each only if an action refers to it; otherwise its introducing pattern and every later condition mentioning it go inside one `exists ( … and … )`. Observed: 3 firings bound vs 1 existential for a customer with 3 overdue invoices; later conditions, joins, any-of and none-of all fold inside the exists. Consequence: adding an action that mentions the invoice changes the firing count.
3. Several entities of one type:
   - Distinctness: pairwise `this != $x` (n(n-1)/2 constraints).
   - Symmetry: an `id > $prev.id` chain gives one firing per unordered combination (triple: 1 instead of 6) and implies distinctness, but returns nothing for asymmetric roles when the ids fall the wrong way. Use only when the group is symmetric (detectable by swapping variables and comparing the normalised tree — not built). Requires a stable comparable id in the model descriptor.
   - Count form: `Set( size >= 3 ) from accumulate( Order( product == $p, $c : customer ), collectSet( $c ) )` fires once per product. The inline accumulate constraint on the set fails to compile. Preferred whenever no individual is referenced in an action.
4. Time windows:
   - Executable-model defect: inline `over window:time(T)` fails to compile for T above Integer.MAX_VALUE milliseconds (about 24.8 days), whatever the unit spelling; the classic compiler builds it. A declared window (`declare window … over window:time(90d)`) compiles and behaves correctly. Temporal operators, `@expires` and timers compile at 90 days. Minimal reproducer recorded below.
   - Trailing window ("no payment in 90 days"): date comparison against event time in an ephemeral session; declared window in a long-lived session.
   - "X then Y within N" and timeouts: temporal operators (`after[0ms,10m]`); sliding windows do not enforce order and must not be used for sequences. A timeout fires from clock advance alone only in a long-lived session with temporal operators.
   - CloudEvent declared as an event with a timestamp expression throws ClassCastException at run time; "now" must be a date comparison or a dedicated tick event.
5. Actions: the evidence convention (one entry per action, key `action/<rule>/<index>/<name>/<args>`) keeps all actions only under the ACCUMULATE strategy and does not order firings. A second channel (`channels["actions"]`) preserves everything in order in a raw session but needs a ganglion change of about 25 lines (register a collecting channel in detect, fold the ordered list into evidence independent of strategy). Inserted action facts lose firing order and linger in working memory.
6. Sequences without the sequencing feature (exploratory): "A or B, then C within 10 minutes, with no D in between" is expressible with `before`/`after` and `not` when written from the end event with the start inside an `exists`. A shared binding across `or` branches of different patterns crashes the executable-model compiler (ArrayIndexOutOfBoundsException).

Reproducer for the window defect (fails with ExecutableModelProject, builds with the classic compiler):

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

## D. Boundary example presentation (platform experiments/issue-1015/boundary-examples, package exp.boundary.v2)

Readability judged by the experimenter only; no reader test. Four presentations compared on the 12 round 1 rules:

| Presentation | Killable mutants lost | Notes |
|---|---|---|
| A — greedy set cover (round 1) | 0 | No stable reference; all values on limits; up to 10 explanation bullets on one example |
| B — typical case + one at-the-limit neighbour per condition | lost on 11 of 12 rules (up to 9) | Shows only one side of each limit; inclusive operators never shown failing |
| C — boundary table (both sides of each limit) + structure rows | 0 | No concrete case to anchor on |
| D — typical case + boundary row per condition, anchored to it | 0 | Recommended |

Form D, for "overdue and (total over $10,000 or no payment in 90 days)":

```
TYPICAL CASE - fires: invoice (status OVERDUE, total $12,000); latest payment by the customer 67 days ago
  1   invoice status                   DRAFT: does not fire  |  OVERDUE: fires (as above)
  2a  invoice total                    $10,000: does not fire  |  $10,001: fires
OTHER CASE (so that condition 2b decides) - fires: as typical, but invoice total $7,500; no payment by the customer
  2b  latest payment by the customer   90 days ago: does not fire  |  91 days ago: fires
```

- Typical values: threshold + about 25% or window midpoint, rounded. Each row is kept only if that condition decides the outcome at both cells. Any-of branches get an "other case" where the branch is the deciding one.
- Item count stays about leaves + 1 (plus one case per extra any-of branch); the gain is one short row per item with exactly one value changed. Collapsing for rules beyond about 6 conditions not attempted.
- The shown set is built from rule structure; mutants become a checker and the source of on-request wording ("would fire if condition 2a said 'at least' instead of 'over'"). Conditions are referred to by positional label.
- Mutation set: keep both threshold shifts, operator-boundary (for wording), drop-condition, and/or swap, not-remove, enum-negate, exists-negate, window-shift, window-drop; plus count-filter-drop, sum-to-any, factor-drop where those features exist. Drop enum-replace and operator-flip.
- Scalability: one-value-at-a-time around the reference cases, pairs only for surviving mutants — linear in leaves (20 leaves: 61 candidates, about 2 ms; full product infeasible). No loss against the full product where comparable, except one mutant on a cyclic property chain.
- Granularity: declared step per property works. Declared too coarse silently misses errors (10 mutants missed with cents declared as dollars); too fine only shows values that cannot occur. Default to the finest storable step.
- Reach: count with an enum filter, sum, one arithmetic factor and a two-step property chain all get distinguishing examples by bounded enumeration with hand-written fact construction. When constraints interact across dimensions (tight or cyclic chains, several aggregates over the same facts) examples are still found but the base case is no longer typical. Not covered: counts with numeric filters, "last"/"largest" selection, non-linear arithmetic. Each new aggregate form needs its own fact construction.
- Lints: never-fires, dead alternative and redundant condition detected on seeded defects with no false positives on the 12 rules. The redundant-condition lint depends on the per-subject vs per-match firing decision.
- Known flaws: date phrasing still awkward; typical values ignore domain ranges (needs declared min/max); hour granularity gives ugly values.

## Consequences for the design

1. Matching: enumerate all slot alignments; accept only complete matches; all-matches from the registry; literals on surface form; pre-tokenised literals. Requires small additions to `StructuralMatcher` and the registry.
2. Shapes must be partitioned by subject type; registration lints: defined term vs enum value; no optional element directly after a variable (if greedy survives anywhere).
3. Labels (single capital letter) are part of the phrase grammar.
4. The model descriptor needs: units and currency, a stable comparable id per entity, irregular plurals and acronym handling.
5. Compile rules: any-of -> exists(or) or `||`; existential unless referenced by an action; distinctness always, ordering chain when symmetric; count node for "at least N distinct"; window form by session mode; temporal operators for sequences.
6. New tree nodes: distinct-count; quantified possession ("has at least N …"); entity equality / "the same"; date-to-date distance.
7. Ganglion: an actions channel is the one main-code change the Drools side needs.
8. Surface language still lacks: date-to-date comparison, filtered and windowed aggregates, recency selection, numeric change, a correlation clause.
9. Diagnostics need design of their own: nearest shape, reason, and what is available.
