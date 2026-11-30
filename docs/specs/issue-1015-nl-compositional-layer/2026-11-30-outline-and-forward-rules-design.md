# Outline, reference, firing and forward rules to DRL — design (sub-project 2 of casehubio/platform#1015)

Status: draft 2026-11-30, revised after decision review. Decisions D1–D26 are in `research/decisions.md`; decisions D27–D39 are appended to that file for this sub-project. Experiment write-ups are in `research/`.

## 1. Summary

A rule is an outline: a small closed keyword set and indentation carry composition, nesting and scope. Each line is one flat clause checked by a scope-aware clause checker that resolves cross-line references as part of acceptance (D27). `Thing.ROOT` is removed; every thing in a rule tree is `Thing.Bound`, `Thing.Nav` or `Thing.Select`. This sub-project adds the outline parser, the scope-aware checker, firing analysis, definitions, the DRL generator (in platform), structured diagnostics for author models, a schema generator for the authoring loop, and the missing schema constructs. The rule tree compiles to DRL text passed to the `DroolsGanglion` through `DroolsGanglionConfig.programmaticRules`.

```
input     Rule: escalate large or stale debts
          When all of the following hold:
          - a customer has an overdue invoice
          - any of:
            - the invoice total is over $10,000
            - the customer has had no payment in 90 days
          then:
          - escalate the customer to collections

tree      RuleTree: 2 introductions (customer, invoice), condition group, 1 action
DRL       rule "escalate large or stale debts" when $b0 : Customer() exists(...) then ... end
```

## 2. Scope

**In**
- Rule tree types: `RuleTree`, `Introduction`, `BindingId`, `ConditionGroup`, `GroupKind`, `ConditionItem`, `Action`, `ActionArg`, `DefinitionTree` (D27, D35, D36). `Thing.Bound` replaces `Thing.ROOT`; `Thing.ROOT` is removed.
- Identity types: `TypeId`, type-scoped `MemberId`, `EnumValueId`, `RelationId`, `DefinitionId`, `ActionId` (D29).
- `@RuleModelId` annotation with aliases; identity lock file `RuleModelLock` (D29, D38).
- Outline parser: two-pass with recovery; pass 2 uses scope-aware checker (D27, D30).
- Reference and binding: `a`/`an` introduces, `the` refers, letter labels, `another`/`the other`, block scope per D7. No antecedent resolution through the single model relation.
- Firing analysis: dependency analysis with connected components, one function in platform (D28).
- DRL generator: multi-step pipeline with `DrlPlan`, lives in platform (`rule-language-drl` module), takes `DroolsTarget` input (D31).
- Compile check and rule lifecycle: resolution state per rule, compile state per (rule, target), deployment record, port for compile check (D37).
- Definitions: one-parameter predicates, `DefinitionId`, inline expansion, acyclic layering (D35).
- Actions: registered forms with `ActionId`, typed arguments, complete-match resolution (D36).
- Actions channel on the Drools ganglion (D15).
- Diagnostics: structured data with example lines and conservation check between retry attempts (D32).
- Schema generator: fully generated from registrations, self-tested (D33).
- Authoring loop protocol (D23).
- Missing constructs: extension contract defined once, three worked constructs (reverse possession, date-to-date distance, recency/superlatives with tie-breaking), rest behind probes by corpus frequency (D34). Fact statements and name typing move to #1022.
- Entity directory port for rule-side entity literals, behind a probe (D39).
- One Drools version managed in casehub-parent (D31).

**Out, and where it goes**
- Sub-project 3 (#1022): run-time statement matching, variation admission, the structural pre-pass, fact statements, name typing.
- Sub-project 4 (#1023): boundary examples and the evaluator.
- Sub-project 5 (#1024): event sequences, backward chaining, recursive definitions.
- Firing over time (per-event vs per-account, episodes, re-arming): not designed, D8 leaves it to the engine.
- Persistence of rules and admitted entries: D12 defers this.
- JSON Schema model provider: planned but not in this sub-project. The type architecture supports it (D29).
- Multi-parameter definitions and recursion: stage 2 (Later stages in decisions.md).
- Truth-maintained derived facts: stage 2.

## 3. Rule tree types

All types are in `rule-language-api`. Identity types (`TypeId`, `MemberId`, `EnumValueId`, `RelationId`) are in `io.casehub.rule.language.api`; tree types are in `io.casehub.rule.language.api.tree`.

### 3.1 Identity types (D29)

```java
package io.casehub.rule.language.api;

/** Type identity: model namespace + type name. */
public record TypeId(String namespace, String name) {
    public TypeId { Objects.requireNonNull(namespace); Objects.requireNonNull(name); }
}

/** Member identity: scoped by owning type. Invoice.status and Order.status are different. */
public record MemberId(TypeId owner, String name) {
    public MemberId { Objects.requireNonNull(owner); Objects.requireNonNull(name); }
}

/** Enum value identity: scoped by owning member. */
public record EnumValueId(MemberId member, String constant) {
    public EnumValueId { Objects.requireNonNull(member); Objects.requireNonNull(constant); }
}

/** Relation identity: scoped by owning type. */
public record RelationId(TypeId owner, String name) {
    public RelationId { Objects.requireNonNull(owner); Objects.requireNonNull(name); }
}

/** Definition identity: stable across edits. */
public record DefinitionId(String id) {
    public DefinitionId { Objects.requireNonNull(id); }
}

/** Action identity: stable registered form. */
public record ActionId(String id) {
    public ActionId { Objects.requireNonNull(id); }
}
```

The tree holds ids only; descriptors are looked up from the current model at load and compile time. This means `Thing.Nav` holds a `RelationId`, not a `RelationDescriptor`.

### 3.2 BindingId — identity for an introduced thing

```java
package io.casehub.rule.language.api.tree;

/**
 * Identity for a thing introduced in a rule or definition.
 * The ordinal of the introduction in a pre-order walk of the outline (D30),
 * so the same text always produces equal trees.
 *
 * @param ordinal the introduction ordinal (0, 1, 2, ...)
 */
public record BindingId(int ordinal) {}
```

### 3.3 Introduction — the outline-level node for an introduced thing (D27)

An `Introduction` is a first-class node in the `ConditionGroup` tree. It is placed at the line's position so that block scope and `none of:` / `not:` placement are explicit.

```java
package io.casehub.rule.language.api.tree;

/**
 * A thing introduced in the outline. Placed in the ConditionGroup at its
 * line position. D7's scope rules apply: visible to later lines of its
 * block and nested blocks.
 *
 * @param id     the binding identity
 * @param type   the TypeId of the introduced thing
 * @param label  the letter label ("A", "B"), or null
 * @param origin how this thing was introduced
 */
public record Introduction(
        BindingId id,
        TypeId type,
        String label,
        Origin origin
) {
    /**
     * How a thing was introduced.
     */
    public sealed interface Origin {
        /** Free introduction: "a customer", "there is a customer", "an active customer". */
        record Free(Filter filter) implements Origin {}

        /** Related introduction: "... has an overdue invoice" (quantity SOME by construction). */
        record Related(BindingId owner, RelationId relation, Filter filter) implements Origin {}
    }
}
```

### 3.4 Filter — a conjunction of enum-value ids (D27 normal form)

```java
package io.casehub.rule.language.api.tree;

import java.util.List;

/**
 * A filter on an introduction or collection: a conjunction of enum-value
 * constraints, ordered by member id. Replaces the sub-project 1 Filter
 * (which held a single state word as a String).
 * <p>
 * State-word normal form (D27): a non-negated Clause.State on a binding
 * itself is folded into the binding's introduction filter when it lies
 * in the introduction's conjunctive scope. So "has an invoice" followed
 * by "the invoice is overdue" and "has an overdue invoice" store one tree.
 */
public record Filter(List<EnumValueId> values) {
    public static final Filter NONE = new Filter(List.of());
    public Filter { values = List.copyOf(values); }
    public boolean isEmpty() { return values.isEmpty(); }
}
```

### 3.5 Thing — revised sealed interface (D27)

`Thing.ROOT` is removed. Every thing is `Bound`, `Nav` or `Select`.

```java
package io.casehub.rule.language.api.tree;

/**
 * A thing in a clause tree. In a rule, every thing is resolved to a
 * binding (D27). Navigation and selection start from a Bound thing.
 * <p>
 * Thing.ROOT is removed in sub-project 2. Single-clause subscription
 * filters are checked with a scope holding one implicit subject binding.
 */
public sealed interface Thing {

    /** A thing resolved to a specific binding. */
    record Bound(BindingId binding) implements Thing {}

    /** A thing reached by navigating a relation from another thing. */
    record Nav(Thing from, RelationId relation) implements Thing {}

    /** A thing selected from a collection. */
    record Select(Thing owner, RelationId relation, Filter filter, Order order) implements Thing {}
}
```

### 3.6 Clause — revised (D27, D29)

Changes from sub-project 1:
- `State` holds `EnumValueId` instead of `String value`.
- `Exists` no longer introduces things — introductions are separate nodes (D27). `Exists` keeps counts (`Quantity.NONE`, `AtLeast`, `AtMost`, `Exactly`) but never `SOME` for a bare introduction.
- `RelationDescriptor` replaced by `RelationId` throughout.
- `MemberId` is now type-scoped.

```java
public sealed interface Clause {
    record Compare(Value left, Op op, Value right) implements Clause {}
    record Between(Value value, Value low, Value high) implements Clause {}
    record State(Thing thing, MemberId property, EnumValueId value, boolean negated) implements Clause {}
    record Exists(Thing owner, RelationId relation, Filter filter,
                  Window window, Quantity quantity) implements Clause {}
    record SameThing(Thing a, Thing b, boolean negated) implements Clause {}
    record DateRelation(Value date, DateOp op, java.time.Duration duration, Value other) implements Clause {}
    record Change(Thing thing, MemberId property, ChangeKind kind, Value limit) implements Clause {}
    record Not(Clause clause) implements Clause {}
}
```

### 3.7 GroupKind and ConditionGroup

```java
public sealed interface GroupKind {
    enum All implements GroupKind { INSTANCE }
    enum Any implements GroupKind { INSTANCE }
    enum NoneOf implements GroupKind { INSTANCE }
    enum ExactlyOne implements GroupKind { INSTANCE }
    record AtLeastN(int n) implements GroupKind {}

    /** True if things introduced inside share the parent scope (D7). */
    default boolean sharesScope() { return this instanceof All; }
}

public record ConditionGroup(GroupKind kind, List<ConditionItem> items) {
    public ConditionGroup { items = List.copyOf(items); }
}
```

### 3.8 ConditionItem

```java
public sealed interface ConditionItem {
    /** A single resolved clause line. */
    record Line(Clause clause) implements ConditionItem {}
    /** A nested condition group. */
    record Nested(ConditionGroup group) implements ConditionItem {}
    /** An introduction of a thing (placed at its outline position). */
    record Intro(Introduction introduction) implements ConditionItem {}
}
```

### 3.9 Action and ActionArg (D36)

```java
/**
 * An action in a rule's then block. Matched by complete-match and
 * scope-aware resolution, same as conditions (D4, D27).
 */
public record Action(ActionId actionId, java.util.Map<String, ActionArg> arguments) {
    public Action { arguments = java.util.Map.copyOf(arguments); }
}

public sealed interface ActionArg {
    record ThingRef(Thing thing) implements ActionArg {}
    record Literal(Object value, String text) implements ActionArg {}
}
```

### 3.10 RuleTree

```java
/**
 * A complete rule with resolved references.
 * The tree is authoritative (D10). Firing is derived from actions (D28).
 */
public record RuleTree(
        String name,
        ConditionGroup conditions,
        List<Action> actions,
        String source
) {
    public RuleTree { actions = List.copyOf(actions); }
}
```

Introductions are inside the `ConditionGroup` tree as `ConditionItem.Intro` nodes at their outline positions, not in a separate list. This makes block scope and `none of:` / `not:` placement explicit in the tree structure.

### 3.11 DefinitionTree (D35)

```java
/**
 * A named condition: "Definition: a customer is high-risk if all of the following hold: ..."
 * One parameter binding. Referenced by DefinitionId. Compiled by inline expansion.
 */
public record DefinitionTree(
        DefinitionId id,
        String term,
        TypeId type,
        BindingId parameter,
        ConditionGroup conditions,
        String source
) {}
```

### 3.12 @RuleModelId annotation (D29, D38)

```java
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.TYPE})
public @interface RuleModelId {
    /** The stable identifier. */
    String value();
    /** Former ids after a rename. */
    String[] aliases() default {};
}
```

For classes the author does not control (generated or third-party), a provider-neutral overlay supplies the same keys. A key given by both annotation and overlay is an error.

### 3.13 RuleModelLock — identity lock file (D29)

The reflection provider writes the model's identities to a checked-in lock file. Verification runs in two places: always inside descriptor construction when a lock is on the classpath, and as an explicit call in model unit tests. A rename without an alias is a build failure, not a runtime suspension.

```java
public final class RuleModelLock {
    public static RuleModelLock load(String namespace, ClassLoader loader) { ... }
    public void verify(ModelDescriptor descriptor) throws IdentityLockViolation { ... }
    public static void write(ModelDescriptor descriptor, Path outputPath) { ... }
}
```

### 3.14 Worked example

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

**Tree (ConditionGroup with Intro nodes):**
```
ConditionGroup(All, [
  Intro(Introduction(b0, Customer, null, Free(Filter.NONE)))
  Intro(Introduction(b1, Invoice, null, Related(owner=b0, invoices, Filter([OVERDUE]))))
  Nested(ConditionGroup(Any, [
    Line(Compare(Prop(Bound(b1), Invoice.total), GT, Literal(10000, "$10,000", "USD")))
    Line(Exists(Bound(b0), payments, Filter.NONE, Window(90d, null, LAST), NONE))
  ]))
])
```

**Actions:** `[Action(escalateToCollections, {target: ThingRef(Bound(b0))})]`

**Firing derivation (D28):** `FiringAnalysis.of(rule)` finds `b0` in action arguments → for-each. `b1` not referenced → existential. `b1` is linked to `b0` by its origin → they form one existential group, with `b0` as a join. The DRL wraps the invoice and its conditions in `exists(...)` and places the customer as a top-level for-each pattern.

**State-word normal form:** "a customer has an overdue invoice" stores `Introduction(b1, ..., Related(..., Filter([OVERDUE])))`. An equivalent "a customer has an invoice" followed by "the invoice is overdue" folds to the same tree.

## 4. Outline parser

### 4.1 Architecture (D30)

**Pass 1 — structural parsing with recovery.** Keywords and indentation become a structural tree with raw clause text per line. Indentation is spaces only; a tab is rejected. A child is indented further than its parent; siblings align exactly. A malformed block (bad indentation, unknown keyword, empty group) is isolated and reported, and the rest of the tree is kept.

**Pass 2 — scope-aware clause checking (D27).** Walks well-formed blocks in outline order, maintaining the D7 scope. Each line is checked by the scope-aware checker: the checker receives the scope (visible bindings with id, type, label, and whether each was introduced by text or is an implicit subject) instead of a root type. The phrase resolver keeps articles and labels:
- `a/an <type> <label>?` → produces an `Introduction`
- `the <type> <label>?`, `<type> <label>`, or navigation from one → produces `Thing.Bound(BindingId)` for each candidate in scope (and for a definite with no antecedent, each candidate reachable through a single model relation, D7)

The full cross product — slot alignment × slot parse × binding candidate — is type-checked, normalised and counted; exactly one distinct reading is acceptance.

A line's reading is `LineReading(List<Introduction>, List<Clause>)`. Introductions extend the scope for later lines of the block and its nested blocks. A line that fails does not stop the walk: its introductions are unknown, and later references that could only resolve to them are reported as "depends on line N". All diagnostics — structural and semantic — are returned in one round.

### 4.2 Reference resolution rules (D7)

| Rule | Example | Action |
|------|---------|--------|
| Indefinite introduces | "a customer is active" | Produce Introduction(b0, Customer, Free) |
| Existence introduces two | "a customer has an overdue invoice" | Introduction(b0, Customer, Free) + Introduction(b1, Invoice, Related(b0, invoices, [OVERDUE])) |
| Definite refers | "the invoice total is over $10,000" | Resolve to Bound(b1) — the only Invoice in scope |
| Two candidates rejected | "the customer" with two unlabelled Customers | Reject: ambiguous reference |
| Label introduces | "a customer A has an order C" | Introduction(b0, Customer, label=A) + Introduction(b1, Order, label=C) |
| Label refers | "customer A" / "order C" | Resolve by label to Bound(b0) / Bound(b1) |
| Same-line binding | "a car's odometer is over the car's service mileage" | Both "the car" on the same line bind to the car introduced on that line |
| Scope isolation | Thing introduced inside `any of:` | Not visible outside that group item |
| No antecedent | "the customer" with no Customer in scope | Resolve through the single model relation to a thing in scope, or reject |
| Second unlabelled rejected | A second `a customer` with no label | Reject: use letters |
| Navigation | "the customer of the invoice" | Thing.Nav(Bound(b1), invoice→customer) — not an introduction |
| State word folding | "has an invoice" then "the invoice is overdue" | The overdue state folds into Introduction(b1, ..., Filter([OVERDUE])) |

### 4.3 Entry point API

```java
public final class RuleParser {
    private final ModelDescriptor descriptor;
    public RuleParser(ModelDescriptor descriptor) { ... }

    public RuleParseResult parseRule(String ruleText) { ... }
    public DefinitionParseResult parseDefinition(String definitionText) { ... }
}

public sealed interface RuleParseResult {
    record Accepted(RuleTree tree) implements RuleParseResult {}
    record Rejected(List<RuleDiagnostic> diagnostics) implements RuleParseResult {}
}
```

### 4.4 Precondition from D27

`ClauseChecker.check` currently takes `parses.get(0)` per slot and silently drops slot-level ambiguity. Enumerating every slot-parse combination is fixed before #1021 builds on it, not alongside it.

## 5. DRL generator (D31)

### 5.1 Placement

Firing analysis, `DrlPlan` and the DRL text emitter live in platform, in a framework-neutral module (`rule-language-drl`, name proposed) that emits text and has no Drools dependency outside tests. RAS keeps the build-and-load step, the compile-check port implementation (D37) and the actions channel (D15). This amends D18.

One Drools version: the BOM version is managed once in `casehub-parent` and imported by both platform and RAS. `rule-language-drl` tests and the ganglion build against the same Drools by construction.

### 5.2 Multi-step pipeline

```
RuleTree ──→ [Step 1: FiringAnalysis] ──→ [Step 2: DrlPlan] ──→ [Step 3: emit] ──→ DRL text
                     (D28)                   (D9, D31)
```

**Step 1 — Firing analysis (D28).** `FiringAnalysis.of(RuleTree)`:
- **For-each set:** every binding reached by an action argument, counting `Thing.Bound` anywhere inside `Nav`/`Select` chains and owners inside `Value.Prop`/`Value.Aggregate`.
- **Existential groups:** non-for-each bindings partitioned into connected components linked by conditions (including the link from `Introduction.Related` origin to its owner), each component confined to its D7 block.
- **Placement:** each condition belongs to the existential group of the non-for-each bindings it mentions; a condition mentioning only for-each bindings is top-level.
- **Joins:** for each existential group, the for-each bindings it refers to.

**Step 2 — DrlPlan.** Each binding becomes a pattern with a **source**: a working-memory fact (joined by identity), a `from` navigation (when the type is not in working memory), or an `accumulate`. Conditions are placed on the innermost pattern where all their bindings are available, in dependency order within their group. The plan carries distinctness, ordering chain (D9), window forms (D16), and groups (`exists`/`not`/`or`). Input: `RuleTree` + `DroolsTarget` (session mode + fact model per type).

**Step 3 — Emit.** Each rule is emitted as its own resource in its own package (derived from the rule's stable id) so rule names, imports and `declare window` declarations cannot collide.

### 5.3 DroolsTarget

```java
public record DroolsTarget(
        SessionMode sessionMode,
        java.util.Map<TypeId, FactSource> factModel,
        String packagePrefix
) {
    public enum SessionMode { EPHEMERAL, LONG_LIVED }
    public enum FactSource { WORKING_MEMORY, NAVIGATION_ONLY }
}
```

### 5.4 Forbidden constructs are unrepresentable

The plan types refuse the two executable-model defects:
1. An inline window carries a duration whose constructor rejects values above `Integer.MAX_VALUE` ms. Longer windows exist only as declared windows.
2. An `or` node's branches cannot declare a binding used outside the branch.

These are type errors in the plan, not runtime checks in the emitter.

### 5.5 Compile rules (D9)

| Outline construct | DRL form | Notes |
|-------------------|----------|-------|
| `all of:` | `and` | default |
| `any of:` | `exists ( b1 or b2 )` | same-binding branches: `\|\|` within one pattern |
| `none of:` | `not ( ... )` | |
| `not: <clause>` | `not ( Pattern(...) )` | |
| `exactly one of:` | XOR: one `exists` per branch, `not` for every other pair | |
| `at least N of:` | count accumulate | |
| Existential group (D28) | `exists ( ... and ... )` | connected component in dependency order |
| For-each thing | top-level pattern | |
| Same-type distinctness | `this != $other` per pair | |
| Symmetric group | `id > $prev.id` ordering chain | requires comparable identity (D6) |
| "At least N distinct" | `Set( size >= N ) from accumulate( ..., collectSet(...) )` | preferred when no individual is in an action |
| Window (ephemeral) | date comparison | |
| Window (long-lived) | `declare window` | never inline above Integer.MAX_VALUE ms |
| Actions | `channels["actions"].send(actionId, args)` | ordered (D15) |
| Definition use | inline expansion (D35) | parameter mapped to argument binding |

### 5.6 Entry point API

```java
public final class DrlCompiler {
    public static String compile(RuleTree rule, DroolsTarget target, ModelDescriptor descriptor) { ... }
}
```

### 5.7 Worked example — full DRL

```drl
package io.casehub.ras.drools.generated.rule_escalate_large_or_stale_debts;

import io.casehub.billing.Customer;
import io.casehub.billing.Invoice;
import io.casehub.billing.Payment;

rule "escalate large or stale debts"
when
    $b0 : Customer()
    exists (
        Invoice( customer == $b0, status == InvoiceStatus.OVERDUE, $b1_total : total )
        and (
            eval( $b1_total.compareTo(new java.math.BigDecimal("10000")) > 0 )
            or
            not ( Payment( customer == $b0 ) over window:time( 90d ) )
        )
    )
then
    channels["actions"].send("escalate-to-collections", $b0);
end
```

## 6. Diagnostics (D32)

### 6.1 Content

A diagnostic carries structured data, never a rewrite:
- **Line number.**
- **Reason** (extended enum for outline, reference, scope, and "depends on line N" failures).
- **Nearest shapes**, ranked by critical/literal word overlap and alignment progress.
- **Accepted values or bindings in scope**, ranked and truncated (top 5 + count of rest).
- **Critical-word mask** (D20) for the failing line.
- **Example lines** — two or three valid lines instantiated from the nearest shapes' example templates (D33) with the line's own model words. An example is not a rewrite, so it cannot drop a critical word.

### 6.2 Conservation check between retry attempts

In the authoring loop, the critical-word multiset and polarity of the rejected attempt are compared (after D20 normalisation) with the rewrite. Any change is a flag; under D23 any flag asks. A legitimate correction stays possible — it is never silent.

### 6.3 Extended reason enum

```java
public enum RuleDiagnosticReason {
    // Outline structure
    UNRECOGNISED_KEYWORD, BAD_INDENTATION, EMPTY_GROUP,
    MISSING_WHEN, MISSING_THEN, MISSING_RULE_NAME, TAB_CHARACTER,
    // Reference resolution
    AMBIGUOUS_REFERENCE, REFERENCE_OUTSIDE_SCOPE, NO_ANTECEDENT,
    SECOND_UNLABELLED_INTRODUCTION, LABEL_NOT_FOUND,
    DEPENDS_ON_FAILED_LINE,
    // Per-clause (enriched from Diagnostic.Reason)
    UNKNOWN_WORD, TYPE_MISMATCH, VALUE_NOT_FOUND,
    AGREEMENT_MISMATCH, TENSE_OR_MODALITY, NO_SHAPE_MATCHED,
    // DRL compile
    WINDOW_EXCEEDS_LIMIT, NO_COMPARABLE_IDENTITY, UNSUPPORTED_CONSTRUCT
}
```

### 6.4 Provisional format

The reject-and-retry experiment (#1021 acceptance criteria) compares structured-only, structured-plus-examples, and diagnosis-only, and settles the format.

## 7. Schema generator (D33)

### 7.1 Fully generated

Every list in the schema is generated from registrations: clause shapes (each carrying a one-line description and example templates), keywords, word-class equivalences, the data model, definitions and actions. The conceptual prose (scope, labels, firing) is authored, but its examples are templates too.

### 7.2 Self-test

Every example the schema contains is instantiated with the target model's lexicon and checked through the checker at generation time. Generation fails if any example is rejected or ambiguous. This enforces D24's contract that the matcher accepts everything the schema permits.

### 7.3 Large models

The generator accepts a selection of root types and includes types reachable within a stated number of relation hops (default: the whole model).

### 7.4 Entry point

```java
public final class SchemaGenerator {
    public static String generate(
            ModelDescriptor descriptor,
            Lexicon lexicon,
            ShapeRegistry shapes,
            ActionRegistry actions,
            List<DefinitionTree> definitions
    ) { ... }
}
```

## 8. Authoring loop (D23)

The authoring loop is a protocol for the agent layer. Platform provides the components; orchestration is external.

```
SchemaGenerator ──→ Author model ──→ RuleParser ──→ Diagnostics
                        ↑                                │
                        └────────────────────────────────┘
                              (rewrite from diagnostics
                               + conservation check)
```

**Loop:**
1. Author model receives schema text and request; writes a rule.
2. Rule text → ambiguity triggers (D23 pattern checks). Any flag becomes a question to the author.
3. Rule text → `RuleParser.parseRule()`.
4. If accepted: store the `RuleTree`. Done.
5. If rejected: format diagnostics (with examples and critical-word mask) + conservation check against previous attempt. If conservation fails, flag before accepting.
6. Author rewrites. Go to step 2.
7. After N rounds (default 5) with no acceptance: report as failed.

**Measurement:** attempts per rule, share accepted, share with intended meaning (by independent judge).

## 9. Missing constructs (D34)

### 9.1 Extension contract

Every construct supplies:
1. Shape registration (pattern, description, example templates)
2. Typed node in the sealed tree
3. Normaliser rule
4. Renderer form
5. Firing-analysis contribution (D28)
6. MVEL form or `NotCompilable`
7. `DrlPlan` form
8. Evaluator semantics (D13)
9. Boundary-example generator hook (D14)

### 9.2 Worked constructs (specified and built in #1021)

**Reverse possession.** "a customer has an order" when only `Order.customer` exists. The reflection provider registers both directions; the inverse relation enters the lexicon. DRL: `exists( Order( customer == $b0 ) )`. No new tree type.

**Date-to-date distance.** Already in schema v2.1 and represented by `Clause.DateRelation` with non-null `other`. DRL:
```drl
eval( Math.abs(Duration.between($b0_dueDate, $b1_paymentDate).toDays()) <= 7 )
```

**Recency and superlatives.** "the most recent payment of the customer". Already represented by `Thing.Select` with an `Order` field. DRL:
```drl
$b2 : Payment( customer == $b0, $b2_date : paymentDate )
not( Payment( customer == $b0,
              paymentDate.isAfter($b2_date)
              || ( paymentDate.equals($b2_date) && id.compareTo($b2.id) > 0 ) ) )
```

Tie-breaking: `Order` always ends with a tie-break on the entity's comparable identity (D6), so exactly one thing is selected even when the ordering property ties. Confirmed by a DRL probe before the spec section is written.

### 9.3 Probe-first constructs (by corpus frequency, behind probes)

| Construct | Corpus examples | Probe scope |
|-----------|----------------|-------------|
| Filtered aggregates (Filter as conjunction) | 14 | DRL accumulate with multi-filter |
| Correlation ("for the same") | 62 | join constraint emission |
| Numeric change DRL forms | 12 | PropertyChanged event vs snapshot pair |
| Entity literals (D39) | — | entity directory port |

Each is specified after its probe, in the order above.

### 9.4 Moved to #1022

Fact statements ("the customer's name is 'Acme'") and name-typing statements ("Globex is a company") are run-time statement forms (D21, D24) and belong to sub-project 3.

## 10. Definitions (D35)

**Shape.** `Definition: a <type> is <term> if all of the following hold:` (or `if any of`). One parameter binding.

**Use.** `a high-risk customer` (term as modifier) or `the customer is high-risk` (term as clause predicate).

**Lexicon overlay.** Defined terms enter a per-rule-set overlay on the model lexicon. The checker receives the overlay with the scope (D27).

**Reference by id.** A rule refers to a definition by `DefinitionId`. Editing a definition re-validates every dependent rule and regenerates boundary examples; a dependent that fails is suspended.

**Compilation.** Inline expansion: the definition's `ConditionGroup` is substituted at each use with the parameter mapped to the argument binding. Things inside the expansion are existential and block-confined.

**Layering.** Acyclic by expansion. Registration rejects cycles. Depth limit (default 8) guards expanded size.

## 11. Actions channel (ras-drools, D15)

A second channel `channels["actions"]` on the `DroolsGanglion`. About 25 lines:
1. Register `ActionCollectingChannel` in `detect()` before firing.
2. After firing, fold the ordered action list into evidence with `action/` prefix.
3. `ActionCollectingChannel` implements `Channel`: `send(Object)` appends to list.

No change to the RAS API.

## 12. Rule lifecycle (D37)

**Resolution state** (per rule): active / rejected / suspended. Checked against the current descriptor, shapes and definitions.

**Compile state** (per rule × target): compiled / failed(reason). A rule reaches a target's `programmaticRules` only if resolved AND compiled for that target.

**Deployment** is explicit. Each rule records its deployment targets.

**Port:** `RuleCompiler.compile(Target, List<RuleTree>) → Map<RuleId, Compiled | Failed(reason)>` in `rule-language-api`; RAS implements it.

**Build strategy:** per-rule packages (D31) allow batched builds. ERROR messages are mapped to rules through the resource path; failed rules are excluded and the build retried.

## 13. Acceptance criteria

| Criterion from #1021 | Addressed by |
|---|---|
| Every rule the prototype accepted parses to the same tree | §4 (outline parser, scope-aware checker) |
| Compiles to DRL that builds in Drools 10.1.0 | §5 (DRL generator) + build test, §12 (compile check) |
| Fires as the firing rule specifies | §5.5 (compile rules) + D28 firing analysis tests |
| Negative probes stay rejected | §4.2 (reference resolution) |
| No reference bound to a wrong thing | §4 (scope-aware resolution, one-reading rule) |
| Generator never emits the two broken constructs | §5.4 (unrepresentable in plan types) |
| Reject-and-retry loop run with author model | §8 (authoring loop) |
| Blind attack set on reference, scope, negation | Test suite from D27's candidate-product approach |

## 14. References

**Decisions:** D1–D26 (epic-level), D27–D39 (this sub-project, decision-review revised).

**Code files** (branch `issue-1015-nl-compositional-layer`): `rule-language-api/.../tree/Clause.java`, `Thing.java`, `Value.java`; `rule-language/.../ClauseChecker.java`, `ClauseRenderer.java`, `MvelFilterCompiler.java`, `PhraseResolver.java`; `ras-drools/.../DroolsGanglionConfig.java`, `DroolsGanglion.java`.

**Experiment records:** `research/experiments-round1.md` (exp 2, 3), `experiments-round2.md` §A §C, `experiments-round3.md`, `experiments-round7.md`, `exp3/schema-v2.1.md`, `external-rule-corpus.md`.

**Existing spec:** `2026-11-30-typed-clauses-and-expressions-design.md` (sub-project 1).
