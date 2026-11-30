# Outline, reference, firing and forward rules to DRL — design (sub-project 2 of casehubio/platform#1015)

Status: draft 2026-11-30. Decisions D1–D26 are in `research/decisions.md`; decisions D27–D34 are appended to that file for this sub-project. Experiment write-ups are in `research/`.

## 1. Summary

A rule is an outline: a small closed keyword set and indentation carry composition, nesting and scope. Each line is one flat clause checked by the existing `ClauseChecker` (sub-project 1, 180 tests). This sub-project adds the outline parser, cross-line reference resolution, firing classification, definitions, the DRL generator, structured diagnostics for author models, a schema generator for the authoring loop, and the missing schema constructs. The rule tree compiles to DRL text passed to the `DroolsGanglion` through `DroolsGanglionConfig.programmaticRules`.

```
input     Rule: escalate large or stale debts
          When all of the following hold:
          - a customer has an overdue invoice
          - any of:
            - the invoice total is over $10,000
            - the customer has had no payment in 90 days
          then:
          - escalate the customer to collections

tree      RuleTree with 2 bindings (customer, invoice), condition group, 1 action
DRL       rule "escalate large or stale debts" when $b0 : Customer() exists(...) then ... end
```

## 2. Scope

**In**
- Rule tree types: `RuleTree`, `Binding`, `BindingId`, `ConditionGroup`, `GroupKind`, `ConditionItem`, `Action`, `ActionArg`, `DefinitionTree`, plus `Thing.Bound` on the existing sealed interface (D27).
- Outline parser: two-pass, structural then resolution (D30).
- Reference and binding: `a`/`an` introduces, `the` refers, letter labels, `another`/`the other`, block scope per D7.
- Firing: derived from actions per D8/D28.
- DRL generator: multi-step pipeline with `DrlPlan` intermediate (D31). Compile rules per D9.
- Actions channel on the Drools ganglion (D15).
- Time forms per D16: ephemeral (date comparison) vs long-lived (declared window).
- Structured diagnostics at three levels: outline, reference, per-clause (D32).
- Schema generator: model-specific schema text from the descriptor (D33).
- Authoring loop protocol: schema → author model → parser → diagnostics → rewrite → repeat (D23).
- `@RuleModelId` annotation for `MemberId` stability (D29).
- Missing constructs: reverse possession, fact statements, name typing, date-to-date distance DRL forms, filtered aggregates, windowed aggregates, recency/superlatives, correlation, numeric change DRL forms (D34).

**Out, and where it goes**
- Sub-project 3 (#1022): run-time statement matching, variation admission, the structural pre-pass.
- Sub-project 4 (#1023): boundary examples and the evaluator.
- Sub-project 5 (#1024): event sequences, backward chaining, recursive definitions.
- Firing over time (per-event vs per-account, episodes, re-arming): not designed, D8 leaves it to the engine.
- Persistence of rules and admitted entries: D12 defers this.
- JSON Schema model provider: planned but not in this sub-project. The type architecture supports it (D29).

## 3. Rule tree types

All types are in `rule-language-api`, package `io.casehub.rule.language.api.tree` (the existing tree package) or `io.casehub.rule.language.api` for top-level records.

### 3.1 BindingId — stable identity for an introduced thing

```java
package io.casehub.rule.language.api.tree;

import java.util.Objects;

/**
 * Stable identity for a thing introduced in a rule or definition.
 * Analogous to {@link io.casehub.rule.language.api.MemberId} for model members.
 * <p>
 * String-based, not an integer index, because index-based identities are
 * position-dependent — inserting a condition renumbers everything downstream.
 *
 * @param id a unique identifier within the rule, e.g. "b0", "b1"
 */
public record BindingId(String id) {
    public BindingId {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) throw new IllegalArgumentException("id must not be blank");
    }
}
```

### 3.2 Binding — an introduced thing

```java
package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.RelationDescriptor;

import java.util.Objects;

/**
 * A thing introduced somewhere in a rule: a customer, an invoice, etc.
 * <p>
 * A binding is created when the outline parser encounters an indefinite article
 * ("a customer", "an invoice") or the introduction half of an existence clause
 * ("a customer has an overdue invoice" introduces both).
 * <p>
 * Firing classification (for-each vs existential) is NOT stored here — it is
 * derived from whether actions reference this binding (D8, D28). Storing it
 * would create a redundancy: adding an action changes the correct classification,
 * but a stored field would need a separate consistency rule.
 *
 * @param id       stable identity within the rule
 * @param type     the type name, matching {@code TypeDescriptor.name()} (e.g. "Invoice")
 * @param label    the letter label ("A", "B"), or null for unlabelled things
 * @param relation how this thing was introduced: the relation from the owner, or null for root introductions
 *                 ("a customer is active" — customer is a root introduction with no relation)
 * @param owner    the binding that owns this thing via the relation, or null for root introductions
 */
public record Binding(
        BindingId id,
        String type,
        String label,
        RelationDescriptor relation,
        BindingId owner
) {
    public Binding {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
    }

    /** True if this binding was introduced at the top level, not through a relation. */
    public boolean isRoot() { return relation == null; }
}
```

### 3.3 Thing.Bound — the bridge between per-clause and rule-level types

Added to the existing `Thing` sealed interface. This is the **only change** to per-clause tree types that affects the sealed interface's permit list.

```java
// Add to Thing.java's permits:
/**
 * A thing resolved to a specific binding in a rule tree.
 * <p>
 * The outline parser rewires {@link Root} to {@code Bound} once it determines
 * which binding each clause's root refers to. Per-clause checking still uses
 * {@link Root}; rule-level trees use {@code Bound}. All 180 existing tests
 * are unaffected.
 *
 * @param binding the binding this thing refers to
 */
record Bound(BindingId binding) implements Thing {}
```

### 3.4 Clause.Exists modification

The existing `Clause.Exists` gains an optional field for the binding it introduces:

```java
// Updated Clause.Exists:
/**
 * Existence or count: "the customer has an overdue invoice" /
 * "the customer has at least 3 overdue invoices".
 *
 * @param owner       the owning thing
 * @param relation    the relation to the counted things
 * @param filter      optional state/value filter
 * @param window      optional time window
 * @param quantity    how many (SOME, NONE, AtLeast, AtMost, Exactly)
 * @param introduced  if this clause introduces a named thing for cross-line reference,
 *                    the binding id of the introduced thing; null for per-clause use
 *                    or when no later line references the introduced thing
 */
record Exists(Thing owner, RelationDescriptor relation, Filter filter,
              Window window, Quantity quantity, BindingId introduced) implements Clause {

    /** Backward-compatible constructor for per-clause use (no introduced binding). */
    public Exists(Thing owner, RelationDescriptor relation, Filter filter,
                  Window window, Quantity quantity) {
        this(owner, relation, filter, window, quantity, null);
    }
}
```

### 3.5 GroupKind — the kind of a condition group

```java
package io.casehub.rule.language.api.tree;

/**
 * The logical combinator of a condition group.
 * <p>
 * Scope is derivable from the kind (D7): {@code ALL} shares the parent's scope;
 * all other kinds isolate scope (things introduced inside are not visible outside,
 * and each item in the group starts with a fresh scope).
 */
public sealed interface GroupKind {

    /** All items must hold. Shares the parent scope. */
    enum All implements GroupKind { INSTANCE }

    /** At least one item must hold. Isolates scope. */
    enum Any implements GroupKind { INSTANCE }

    /** No item may hold. Isolates scope. */
    enum NoneOf implements GroupKind { INSTANCE }

    /** Exactly one item must hold. Isolates scope. */
    enum ExactlyOne implements GroupKind { INSTANCE }

    /** At least N items must hold. Isolates scope.
     *  @param n the minimum count */
    record AtLeastN(int n) implements GroupKind {
        public AtLeastN { if (n < 1) throw new IllegalArgumentException("n must be >= 1"); }
    }

    /** True if things introduced inside this group are visible after it. */
    default boolean sharesScope() { return this instanceof All; }
}
```

### 3.6 ConditionGroup — a group of condition items

```java
package io.casehub.rule.language.api.tree;

import java.util.List;
import java.util.Objects;

/**
 * A group of condition items combined by a {@link GroupKind}.
 * Corresponds to the outline's group keywords: {@code all of:}, {@code any of:}, etc.
 *
 * @param kind  the logical combinator
 * @param items the items in this group, in outline order
 */
public record ConditionGroup(GroupKind kind, List<ConditionItem> items) {
    public ConditionGroup {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(items, "items");
        items = List.copyOf(items);
    }
}
```

### 3.7 ConditionItem — an item in a group

```java
package io.casehub.rule.language.api.tree;

/**
 * One item in a {@link ConditionGroup}: a resolved clause line, a nested group,
 * or a bare introduction ("there is a customer").
 */
public sealed interface ConditionItem {

    /**
     * A single clause line, resolved against the rule's bindings.
     * The clause's root thing is a {@link Thing.Bound} referring to one of the
     * rule's bindings. Navigation from the root follows the existing
     * {@link Thing.Nav} and {@link Thing.Select} paths.
     *
     * @param clause the per-clause tree with {@code Thing.Bound} references
     */
    record Line(Clause clause) implements ConditionItem {}

    /**
     * A nested condition group ({@code all of:}, {@code any of:}, etc.).
     *
     * @param group the nested group
     */
    record Nested(ConditionGroup group) implements ConditionItem {}

    /**
     * A bare introduction: "there is a customer" or "there is a suspended customer".
     * Introduces a binding but asserts no comparison or count.
     *
     * @param binding     the introduced binding
     * @param stateFilter an optional state word filter ("suspended"), or null
     */
    record Introduction(BindingId binding, String stateFilter) implements ConditionItem {}
}
```

### 3.8 Action and ActionArg

```java
package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.MemberId;

import java.util.List;
import java.util.Objects;

/**
 * An action in a rule's {@code then:} block.
 * Actions are registered forms from the model (D3), e.g. "escalate <Customer> to collections".
 *
 * @param actionId  the registered action form's identity
 * @param arguments the arguments, resolved to bindings and values
 */
public record Action(MemberId actionId, List<ActionArg> arguments) {
    public Action {
        Objects.requireNonNull(actionId, "actionId");
        Objects.requireNonNull(arguments, "arguments");
        arguments = List.copyOf(arguments);
    }
}

/**
 * An argument to an action: a thing reference, a literal value, or a property access.
 */
public sealed interface ActionArg {

    /** A reference to a thing introduced in the rule. */
    record ThingRef(BindingId binding) implements ActionArg {}

    /** A literal value: a number, money amount, text, etc. */
    record Literal(Object value, String text) implements ActionArg {}

    /** A property of a thing: "the customer's name". */
    record Property(BindingId binding, MemberId property) implements ActionArg {}
}
```

### 3.9 RuleTree — the top-level rule

```java
package io.casehub.rule.language.api.tree;

import java.util.List;
import java.util.Objects;

/**
 * A complete rule: outline structure with resolved references.
 * <p>
 * The tree is authoritative (D10): meaning is fixed when the rule is accepted.
 * The source text is kept as provenance. Text shown to readers is regenerated
 * from the tree.
 *
 * @param name       the rule name from the {@code Rule:} line
 * @param bindings   all things introduced in this rule, in introduction order
 * @param conditions the "when" part: a top-level condition group
 * @param actions    the "then" part: the action list
 * @param source     the original rule text (provenance)
 */
public record RuleTree(
        String name,
        List<Binding> bindings,
        ConditionGroup conditions,
        List<Action> actions,
        String source
) {
    public RuleTree {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(conditions, "conditions");
        Objects.requireNonNull(actions, "actions");
        Objects.requireNonNull(source, "source");
        bindings = List.copyOf(bindings);
        actions = List.copyOf(actions);
    }
}
```

### 3.10 DefinitionTree — a named condition

```java
package io.casehub.rule.language.api.tree;

import java.util.Objects;

/**
 * A named condition: "Definition: an order is large if all of the following hold: ...".
 * <p>
 * A definition has no actions and no firing classification. Its term is used as
 * a state word ("a large order") or a clause ("the order is large") in rules.
 *
 * @param term       the defined term (e.g. "large")
 * @param type       the type the term applies to (e.g. "Order")
 * @param binding    the binding for the thing being defined ("the order" inside the definition)
 * @param conditions the condition group
 * @param source     the original text (provenance)
 */
public record DefinitionTree(
        String term,
        String type,
        BindingId binding,
        ConditionGroup conditions,
        String source
) {
    public DefinitionTree {
        Objects.requireNonNull(term, "term");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(binding, "binding");
        Objects.requireNonNull(conditions, "conditions");
        Objects.requireNonNull(source, "source");
    }
}
```

### 3.11 @RuleModelId annotation

```java
package io.casehub.rule.language.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pins the {@link MemberId} of a Java field, getter, or type for the rule language.
 * <p>
 * By default, {@code ReflectionModelProvider} derives the {@code MemberId} from the
 * Java field name. This annotation overrides the derivation, so that renaming the
 * Java member does not change the stored identity in rule trees (D10, D29).
 * <p>
 * Example:
 * <pre>{@code
 * public class Invoice {
 *     @RuleModelId("total")
 *     private BigDecimal amount;   // was 'total', renamed to 'amount'
 * }
 * }</pre>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.TYPE})
public @interface RuleModelId {
    /** The stable identifier used in MemberId and rule trees. */
    String value();
}
```

### 3.12 Worked example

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

**Bindings:**

| BindingId | Type | Label | Relation | Owner |
|-----------|------|-------|----------|-------|
| b0 | Customer | null | null | null |
| b1 | Invoice | null | Customer→invoices | b0 |

**Condition tree:**
```
ConditionGroup(All, [
  Line(Exists(Bound(b0), Customer→invoices, filter=State(Invoice.status, "overdue"), SOME, introduced=b1))
  Nested(ConditionGroup(Any, [
    Line(Compare(Prop(Bound(b1), Invoice.total), GT, Literal(10000, "$10,000", "USD")))
    Line(Exists(Bound(b0), Customer→payments, window=Window(90d, null, LAST), NONE))
  ]))
])
```

**Actions:** `[Action(escalateToCollections, [ThingRef(b0)])]`

**Firing derivation:** Actions reference `b0` (customer) → customer is for-each. `b1` (invoice) is unreferenced → existential. The DRL generator wraps the invoice's pattern in `exists(...)`.

## 4. Outline parser

### 4.1 Architecture

Two passes (D30):

**Pass 1 — structural parsing.** Input: the full rule text as a string. Output: an intermediate structural tree where each node is a keyword, a group, or a raw clause line (unparsed text). This pass:
- Recognises `Rule:`, `When all of the following hold:` / `When any of the following hold:`, `then:`, `Definition:`.
- Recognises group keywords: `all of:`, `any of:`, `none of:`, `exactly one of:`, `at least N of:`, `not: <clause>`.
- Validates indentation (each nested item is 2 spaces deeper than its parent).
- Validates group structure (a group keyword must be followed by at least one indented item).
- Does NOT check clause content — raw text is preserved for pass 2.

Diagnostics from pass 1 are about malformed structure: unrecognised keyword, bad indentation, missing items after a group keyword, dangling `then:` without a `When`, unknown top-level line.

**Pass 2 — clause checking and reference resolution.** Input: the structural tree from pass 1 plus a `ModelDescriptor`. Output: a fully resolved `RuleTree` or a list of diagnostics. This pass:
- Walks the structural tree top-down.
- For each clause line, extracts the article and type information (which tokens are `a`/`an` vs `the`, which are type words), then calls `ClauseChecker.check()` with the appropriate root type.
- Maintains a scope stack of visible bindings. At each line, determines whether a thing is introduced (indefinite article) or referenced (definite article, label).
- Applies D7 scope rules: `all of:` shares parent scope; `any of:`/`none of:`/`exactly one of:`/`at least N of:`/`not:` isolate scope.
- Rewires `Thing.ROOT` in each clause tree to `Thing.Bound(bindingId)`.
- For action lines, resolves thing references against the rule's bindings.
- For definitions, resolves the defined term and creates a `DefinitionTree`.

### 4.2 Reference resolution rules (D7)

| Rule | Example | Action |
|------|---------|--------|
| Indefinite introduces | "a customer is active" | Create Binding(b0, Customer) |
| Existence introduces two | "a customer has an overdue invoice" | Create Binding(b0, Customer) and Binding(b1, Invoice, relation=Customer→invoices, owner=b0) |
| Definite refers | "the invoice total is over $10,000" | Resolve to b1 (the only Invoice in scope) |
| Two candidates rejected | "the customer" with two unlabelled Customers in scope | Reject: ambiguous reference |
| Label introduces | "a customer A has an order C" | Create Binding(b0, Customer, label=A) and Binding(b1, Order, label=C) |
| Label refers | "customer A" / "order C" | Resolve by label |
| Another introduces | "the customer has another order" | Create Binding(b2, Order, label=implicit-other) |
| The other refers | "the other order" | Resolve to the second of exactly two |
| Same-line binding | "a car's odometer is over the car's service mileage" | Both "the car" on the same line bind to the car introduced on that line |
| Scope isolation | A thing introduced inside `any of:` | Not visible outside that group item |
| No antecedent | "the customer" with no Customer introduced | Resolve through the single model relation to a thing in scope, or reject |
| Second unlabelled rejected | A second `a customer` with no label | Reject: use letters |
| Navigation is not introduction | "the customer of the invoice" | Navigates from the invoice; does not create a new binding |

### 4.3 Entry point API

```java
package io.casehub.rule.language;

/**
 * Parses a rule or definition from outline text to a fully resolved tree.
 */
public final class RuleParser {

    private final ModelDescriptor descriptor;
    private final ClauseChecker checker;

    public RuleParser(ModelDescriptor descriptor) { ... }

    /**
     * Parse a rule.
     * @param ruleText the full rule text, including the "Rule:" line
     * @return accepted with a RuleTree, or rejected with diagnostics
     */
    public RuleParseResult parseRule(String ruleText) { ... }

    /**
     * Parse a definition.
     * @param definitionText the full definition text, including the "Definition:" line
     * @return accepted with a DefinitionTree, or rejected with diagnostics
     */
    public DefinitionParseResult parseDefinition(String definitionText) { ... }
}
```

```java
public sealed interface RuleParseResult {
    record Accepted(RuleTree tree) implements RuleParseResult {}
    record Rejected(List<RuleDiagnostic> diagnostics) implements RuleParseResult {}
}

public sealed interface DefinitionParseResult {
    record Accepted(DefinitionTree tree) implements DefinitionParseResult {}
    record Rejected(List<RuleDiagnostic> diagnostics) implements DefinitionParseResult {}
}
```

### 4.4 Error cases

| Error | Level | Diagnostic |
|-------|-------|------------|
| Unrecognised keyword | Outline structure | "line 2: expected 'When all of the following hold:' or 'When any of the following hold:'" |
| Bad indentation | Outline structure | "line 4: expected 2-space indent under group, found 3" |
| Empty group | Outline structure | "line 3: 'any of:' must have at least one indented item" |
| Unknown word in clause | Per-clause | Existing Diagnostic.Reason.UNKNOWN_WORD |
| No shape matched | Per-clause | Enriched with nearest shapes and available alternatives |
| Ambiguous reference | Reference resolution | "line 5: 'the customer' is ambiguous — customer A (line 2) and customer B (line 3) are both in scope; use a label" |
| Reference outside scope | Reference resolution | "line 7: 'the invoice' was introduced inside 'any of:' on line 4 and is not visible here" |
| Second unlabelled introduction | Reference resolution | "line 5: a second 'a customer' — use letter labels (a customer A, a customer B)" |
| No antecedent | Reference resolution | "line 4: 'the payment' has no antecedent — no payment introduced in scope, and no unique relation from customer to payment" |

## 5. DRL generator

### 5.1 Multi-step pipeline (D31)

```
RuleTree ──→ [Step 1: firing scan] ──→ [Step 2: condition partition] ──→ DrlPlan ──→ [Step 3: emit] ──→ DRL text
```

**Step 1 — Firing scan.** Walk the action list. Collect every `BindingId` referenced by any `ActionArg.ThingRef` or `ActionArg.Property`. These are the for-each set. All other bindings are existential.

**Step 2 — Condition partition.** Build a `DrlPlan`:
- For each binding, create a `DrlPattern` with its type, variable name (`$b0`, `$b1`, etc.), and whether it is for-each or existential.
- Walk the condition tree. Assign each `ConditionItem.Line` to the DrlPattern of the binding that the clause's root `Thing.Bound` references.
- For existential bindings: group all conditions into one `exists(... and ...)` block.
- For same-type for-each bindings: add pairwise distinctness constraints (`this != $b1`). Detect symmetry by swapping the variable references in the normalised conditions and comparing — if equal, add an ordering chain (`id > $prev.id`) instead.
- For `ConditionGroup(Any, ...)` groups: emit as `exists ( branch1 or branch2 )` or as `||` within one pattern when all branches constrain the same binding.
- For `ConditionGroup(NoneOf, ...)` groups: emit as `not ( ... )`.
- For `ConditionGroup(ExactlyOne, ...)` groups: emit as the XOR pattern — exactly one of N branches (one `exists` per branch, with `not` around every other combination).
- For `ConditionGroup(AtLeastN, ...)` groups: emit as a count accumulate over the branches.

**Step 3 — DRL text emission.** Render the `DrlPlan` to DRL text. Each pattern becomes a DRL pattern line. Conditions become constraints inside the pattern. Groups become `and`/`or`/`not` nesting. The text is formatted for readability.

### 5.2 DrlPlan types

```java
package io.casehub.rule.language;

/**
 * The DRL generation plan: an intermediate representation between the rule tree
 * and the emitted DRL text. Testable independently of text emission.
 */
public record DrlPlan(
        String ruleName,
        List<DrlPattern> patterns,
        DrlGroup conditions,
        List<DrlAction> actions
) {}

public record DrlPattern(
        BindingId bindingId,
        String drlVariable,       // "$b0", "$b1"
        String drlType,           // "Customer", "Invoice"
        boolean existential,
        List<String> constraints,  // inline constraints for this pattern
        DistinctnessKind distinctness,
        String orderingField       // null unless symmetric ordering needed
) {}

public enum DistinctnessKind { NONE, PAIRWISE, ORDERING_CHAIN }

public sealed interface DrlGroup {
    record And(List<DrlGroup> items) implements DrlGroup {}
    record Or(List<DrlGroup> items) implements DrlGroup {}
    record Not(DrlGroup inner) implements DrlGroup {}
    record Exists(DrlGroup inner) implements DrlGroup {}
    record PatternRef(BindingId binding, String constraint) implements DrlGroup {}
    record Accumulate(BindingId binding, String collectExpr, String sizeConstraint) implements DrlGroup {}
}

public record DrlAction(String channel, String actionName, List<String> drlArgs) {}
```

### 5.3 Compile rules (D9)

| Outline construct | DRL form | Notes |
|-------------------|----------|-------|
| `all of:` | `and` between patterns | default |
| `any of:` | `exists ( b1 or b2 )` | same-binding branches: `\|\|` within one pattern |
| `none of:` | `not ( ... )` | |
| `not: <clause>` | `not ( Pattern(...) )` | |
| `exactly one of:` | XOR: one `exists` per branch, `not` for every other pair | expensive; warn in diagnostics for >3 branches |
| `at least N of:` | count accumulate | |
| Existential thing (D8) | `exists ( PatternType( join, cond1, cond2, ... ) )` | all conditions on that thing fold inside one `exists` |
| For-each thing | top-level `PatternType( $var : ... )` | |
| Same-type distinctness | `this != $other` per pair | |
| Symmetric group | `id > $prev.id` ordering chain | requires comparable identity in descriptor (D6) |
| "At least N distinct" | `Set( size >= N ) from accumulate( ..., collectSet( ... ) )` | preferred when no individual is in an action |
| Window (ephemeral) | date comparison: `dueDate.isBefore(eventTime.minus(...))` | |
| Window (long-lived) | `declare window W ... over window:time(T) end` + `Window(W)` | never inline `over window:time(T)` above `Integer.MAX_VALUE` ms |
| Actions | `channels["actions"].send(actionName, args)` | ordered; one ganglion change (D15) |

### 5.4 Guarded emission

Two Drools executable-model defects that must NEVER be triggered:

1. **Inline `over window:time(T)` above Integer.MAX_VALUE milliseconds (~24.8 days).** The generator must check the duration and use a declared window form instead.
2. **A binding shared across `or` branches of different patterns.** The generator must ensure that each `or` branch uses only bindings local to that branch or bindings declared before the `or`.

Both checks are assertions in Step 2 (plan building). If triggered, the compilation fails with a diagnostic rather than emitting broken DRL.

### 5.5 Entry point API

```java
package io.casehub.rule.language;

/**
 * Compiles a rule tree to DRL text.
 */
public final class DrlCompiler {

    /**
     * Compile a rule tree to DRL text.
     *
     * @param rule    the resolved rule tree
     * @param context compilation context (session mode, model descriptor for accessor derivation)
     * @return DRL text suitable for DroolsGanglionConfig.programmaticRules
     * @throws DrlCompileException if the rule cannot be compiled (e.g. guarded emission failure)
     */
    public static String compile(RuleTree rule, DrlCompileContext context) { ... }
}

public record DrlCompileContext(
        ModelDescriptor descriptor,
        SessionMode sessionMode,
        String packageName
) {
    public enum SessionMode { EPHEMERAL, LONG_LIVED }
}
```

### 5.6 Worked example — full DRL

Input: the "escalate large or stale debts" rule from §3.12.

```drl
package io.casehub.ras.drools.generated;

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

Notes:
- `$b0` (Customer) is for-each because the action references it.
- The invoice pattern is inside `exists(...)` because `b1` is existential.
- The `any of:` compiles to `or` inside the `exists`.
- The window uses `over window:time(90d)` because 90 days < Integer.MAX_VALUE ms. In ephemeral mode, this would be a date comparison instead.

## 6. Diagnostics

### 6.1 Three-level diagnostic model (D32)

```java
package io.casehub.rule.language;

import io.casehub.rule.language.api.tree.BindingId;
import java.util.List;
import java.util.Set;

/**
 * A diagnostic from the outline parser or DRL compiler.
 * Carries structured data for author model rewrites, not pre-built suggestions.
 */
public record RuleDiagnostic(
        int lineNumber,
        Level level,
        RuleDiagnosticReason reason,
        String failingText,
        List<Alternative> alternatives,
        Set<String> criticalWords
) {
    public enum Level { OUTLINE_STRUCTURE, REFERENCE_RESOLUTION, PER_CLAUSE, DRL_COMPILE }
}
```

### 6.2 Extended reason enum

```java
public enum RuleDiagnosticReason {
    // Outline structure
    UNRECOGNISED_KEYWORD,
    BAD_INDENTATION,
    EMPTY_GROUP,
    MISSING_WHEN,
    MISSING_THEN,
    MISSING_RULE_NAME,

    // Reference resolution
    AMBIGUOUS_REFERENCE,
    REFERENCE_OUTSIDE_SCOPE,
    NO_ANTECEDENT,
    SECOND_UNLABELLED_INTRODUCTION,
    LABEL_NOT_FOUND,
    LABEL_WRONG_TYPE,

    // Per-clause (enriched from existing Diagnostic.Reason)
    UNKNOWN_WORD,
    TYPE_MISMATCH,
    VALUE_NOT_FOUND,
    AGREEMENT_MISMATCH,
    TENSE_OR_MODALITY,
    NO_SHAPE_MATCHED,

    // DRL compile
    WINDOW_EXCEEDS_LIMIT,
    SHARED_BINDING_ACROSS_OR,
    NO_COMPARABLE_IDENTITY,
    UNSUPPORTED_CONSTRUCT
}
```

### 6.3 Structured alternatives

```java
/**
 * An alternative the author model could use.
 */
public sealed interface Alternative {
    /** A clause shape that could match, with its pattern text. */
    record Shape(String shapeName, String pattern, String exampleText) implements Alternative {}

    /** A value or state word that is accepted for a property. */
    record AcceptedValue(String value, String propertyName, String typeName) implements Alternative {}

    /** A binding that is in scope and could be referenced. */
    record BindingInScope(BindingId id, String type, String label) implements Alternative {}
}
```

### 6.4 Critical-word mask

The `criticalWords` set in `RuleDiagnostic` contains every token from the failing line that is a critical word per D20 (comparison words, negation, quantifiers, the copula, "has", modals, active/passive markers). These words must NOT be removed or changed in a rewrite. The author model receives this set and constrains its rewrite accordingly.

## 7. Schema generator

### 7.1 Purpose

The schema generator produces a text document in the format of schema v2.1 that describes the available language for a specific model. This is the input to the author model in the authoring loop (D23, D33).

### 7.2 Structure

The generated schema has two parts:
1. **Fixed language description** — the first half of schema v2.1 (outline keywords, clause forms, reference rules, firing, sequences, "not supported", "if something cannot be expressed"). This is authored once and embedded in the generator as a string constant.
2. **Generated data model section** — derived from the `ModelDescriptor`, `Lexicon`, registered clause shapes, and registered action forms:

```
# Data model: <model name>
## Entities
- **<Type>**: <property> (<type>), <property> (<type>), ...
  Relations: <related type> (via <relation name>)
## Events
- **<event name>**: <property> (<type>), ... — clause: `<event clause>`
  Default correlation: <property>
## Actions
- `<action form with <slots>>`
## Defined terms
- **<term>** (<type>): <the definition's condition in canonical text>
```

### 7.3 Entry point

```java
package io.casehub.rule.language;

/**
 * Generates a schema document from a model descriptor.
 */
public final class SchemaGenerator {

    /**
     * Generate the full schema text for the given model.
     *
     * @param descriptor  the model descriptor
     * @param lexicon     the derived lexicon
     * @param shapes      the registered clause shapes (for the "not supported" guidance)
     * @param actions     the registered action forms
     * @param definitions any definitions already accepted
     * @return the schema text, suitable for giving to an author model
     */
    public static String generate(
            ModelDescriptor descriptor,
            Lexicon lexicon,
            List<String> shapes,
            List<String> actions,
            List<DefinitionTree> definitions
    ) { ... }
}
```

## 8. Authoring loop

### 8.1 Protocol (D23)

The authoring loop is not platform library code — it is a protocol for the agent layer. The platform provides the components; the orchestration is external.

```
┌──────────────┐     ┌───────────────┐     ┌──────────────┐     ┌──────────────────┐
│ Schema       │────→│ Author model  │────→│ Outline      │────→│ Structured       │
│ Generator    │     │ (writes rule) │     │ Parser       │     │ Diagnostics      │
└──────────────┘     └───────────────┘     └──────────────┘     └──────────────────┘
                           ↑                                           │
                           └───────────────────────────────────────────┘
                                   (rewrite from diagnostics)
```

**Inputs:**
1. A `ModelDescriptor` and the derived schema text (from `SchemaGenerator`).
2. A request: an intent expressed in natural language (e.g. "escalate customers with overdue invoices over $10,000 or no payment in 90 days").

**Loop:**
1. The author model receives the schema text and the request. It writes a rule in the outline format.
2. The rule text is passed to `RuleParser.parseRule()`.
3. If accepted: the `RuleTree` is stored. Done.
4. If rejected: the `List<RuleDiagnostic>` (with structured alternatives and critical-word mask) is formatted and given back to the author model, along with the original request and schema.
5. The author model rewrites. Go to step 2.
6. After N rounds (default 5) with no acceptance: report as failed.

**Ambiguity triggers (D23).** Before calling the outline parser, pattern-match the source text for known ambiguity causes:
- "not" before a conjunction (`not X and Y`)
- Mixed "and" / "or" without grouping
- Boundary words: "up to", "between", "at least" in ambiguous positions
- A shared modifier over coordinated nouns ("large red orders and invoices")
- A relative clause after "X of / with Y"
- A plural with a measure predicate

Any flag becomes a question to the author model, requesting a rewrite that removes the ambiguity. Flags are never put to a vote.

### 8.2 Measurement

When the authoring loop is run as an experiment:
- **Attempts per rule:** how many rounds until acceptance or failure.
- **Share accepted:** fraction of requests that produce an accepted rule.
- **Share with intended meaning:** fraction judged correct by an independent judge who sees the request and the tree (not the rule text).
- **Independent judge:** a separate model instance that did not write or check the rule. It sees the request, the tree rendered to canonical text, and the boundary examples.

### 8.3 Convergence criteria

- Maximum rounds: 5 (configurable).
- If the author model declines (writes only NOTE lines): report as DECLINED.
- If the diagnostic is unchanged between rounds (same line, same reason): report as stuck.

## 9. Missing constructs

Each construct specifies the language form, the tree type change, the clause shape, the DRL compile form, and a worked example.

### 9.1 Reverse possession

**Form:** "a customer has an order" when only `Order.customer` exists (the relation is from Order to Customer, not the reverse).

**Tree type change:** None — `Clause.Exists` already has a `RelationDescriptor`. The `ReflectionModelProvider` registers both directions: if `Order.customer` exists, an inverse relation `Customer→orders` is registered with `Direction.INVERSE`.

**Clause shape:** The existing "has" shapes already work once the inverse relation is in the lexicon.

**DRL compile form:** The join direction is reversed in the DRL pattern. Instead of `Customer( $b0 : ... )` with `Order( customer == $b0 )`, the generator emits `Order( $b1_customer : customer )` and joins from the Order side.

**Example:**
```
"a customer has an order" (only Order.customer exists)
→ DRL: $b0 : Customer()   exists( Order( customer == $b0 ) )
```

### 9.2 Fact statements

**Form:** "the customer's name is 'Acme'" — an assertion of a property value, not a condition. Used in the `then:` block or as input to the evaluator.

**Tree type change:** New `Clause` variant:

```java
/** A fact assertion: "the customer's name is 'Acme'". */
record Fact(Thing thing, MemberId property, Value value) implements Clause {}
```

**Clause shape:** `<thing> <property> is <value>` in a fact namespace.

**DRL compile form:** Not compiled to DRL conditions. Facts are used by the evaluator (sub-project 4) and in the authoring loop's expected cases. In rules, the `then:` block uses action forms, not fact statements.

### 9.3 Name typing

**Form:** "Globex is a company" / "the pet Max".

**Tree type change:** New `Clause` variant:

```java
/** A name-typing statement: "Globex is a company" or "the pet Max". */
record NameTyping(String name, String type) implements Clause {}
```

**Clause shape:** `<name> is a <type>` / `<name> is an <type>` / `the <type> <name>`.

**DRL compile form:** Becomes a pattern constraint: `Company( name == "Globex" )` where the name property is determined by the type's `@RuleModelId` or a declared identity property.

### 9.4 Date-to-date distance

**Form:** Already in schema v2.1: "the due date is within 7 days of the payment date", "the order date is more than 30 days before the invoice date".

**Tree type change:** Already represented by `Clause.DateRelation` with `other` non-null.

**DRL compile form:**
```drl
// "the due date is within 7 days of the payment date" (inclusive)
eval( Math.abs(java.time.Duration.between($b0_dueDate, $b1_paymentDate).toDays()) <= 7 )

// "the order date is more than 30 days before the invoice date"
eval( java.time.Duration.between($b0_orderDate, $b1_invoiceDate).toDays() > 30
      && $b0_orderDate.isBefore($b1_invoiceDate) )
```

### 9.5 Filtered aggregates

**Form:** "the number of orders of the customer with amount over $1,000".

**Tree type change:** Already represented — `Value.Aggregate` has a `Filter` field. Currently supports one state filter. Extend to support property-comparison filters:

The existing `Filter` record already has `op` and `value` fields alongside `stateWord`. When `op` is non-null and `stateWord` is null, it is a property-comparison filter.

**Clause shape:** `the number of <things> of <owner> with <property> <op> <value>`.

**DRL compile form:**
```drl
// "the number of orders with amount over $1,000"
Set( size >= 0, $count : size ) from accumulate(
    Order( customer == $b0, total.compareTo(new BigDecimal("1000")) > 0, $oid : id ),
    collectSet( $oid )
)
```

### 9.6 Windowed aggregates

**Form:** "the sum of the payment amounts of the customer in the last 30 days".

**Tree type change:** Already represented — `Value.Aggregate` has a `Window` field.

**DRL compile form (ephemeral):**
```drl
Number( $sum : doubleValue ) from accumulate(
    Payment( customer == $b0,
             paymentDate.isAfter(eventTime.minus(java.time.Duration.ofDays(30))),
             $amt : amount ),
    sum( $amt )
)
```

**DRL compile form (long-lived):**
```drl
declare window PaymentWindow
    Payment() over window:time( 30d )
end
Number( $sum : doubleValue ) from accumulate(
    Payment( customer == $b0, $amt : amount ) from window PaymentWindow,
    sum( $amt )
)
```

### 9.7 Recency and superlatives

**Form:** "the most recent payment of the customer" / "the order with the highest amount".

**Tree type change:** Already represented by `Thing.Select` with an `Order` field.

**DRL compile form:** A subselect pattern:
```drl
// "the most recent payment of the customer"
$b2 : Payment( customer == $b0, $b2_date : paymentDate )
not( Payment( customer == $b0, paymentDate.isAfter($b2_date) ) )
```

This emits a pattern that matches one payment such that no other payment of the same customer has a later date. If the selection is on a property (highest amount):
```drl
// "the order with the highest amount"
$b2 : Order( customer == $b0, $b2_amount : amount )
not( Order( customer == $b0, amount.compareTo($b2_amount) > 0 ) )
```

### 9.8 Correlation

**Form:** "order A and order B have the same product" / "for the same customer".

**Tree type change:** `Clause.SameThing` already handles "the product of order A is the product of order B". For property equality ("have the same product"), use the existing `Clause.Compare` with `Op.EQ` where both sides are `Value.Prop` referencing different bindings.

**DRL compile form:**
```drl
// "order A and order B have the same product"
Order( $b0_product : product, ... )   // order A
Order( product == $b0_product, ... )   // order B
```

For "for the same customer" in a sequence context, the correlation becomes a join constraint on the customer field of each event pattern.

### 9.9 Numeric change DRL forms

**Form:** "the customer's credit score drops below 500" / "the account balance rises above $10,000".

**Tree type change:** Already represented by `Clause.Change` (tree only in sub-project 1; no filter or DRL form).

**DRL compile form:** Change clauses require event semantics:
```drl
// "the credit score drops below 500" — requires two facts: before and after
// Option A: PropertyChanged event (if the platform emits these)
PropertyChanged( entityType == "Customer", entityId == $b0.id,
                 propertyName == "creditScore",
                 oldValue.compareTo(new BigDecimal("500")) >= 0,
                 newValue.compareTo(new BigDecimal("500")) < 0 )

// Option B: Two snapshots compared (long-lived session with event stream)
$before : Customer( $cs1 : creditScore )
$after  : Customer( this != $before, this after $before,
                    creditScore.compareTo(new BigDecimal("500")) < 0 )
eval( $cs1.compareTo(new BigDecimal("500")) >= 0 )
```

The choice between these depends on the event model. The generator should support both via the `DrlCompileContext`, with Option A as the default when a `PropertyChanged` event type is registered.

## 10. Actions channel (ras-drools change)

Per D15: a second channel `channels["actions"]` on the `DroolsGanglion`. About 25 lines of change.

**What changes in `DroolsGanglion`:**

1. In `detect()`, register a collecting channel before firing:
```java
var actionChannel = new ActionCollectingChannel();
kieSession.registerChannel("actions", actionChannel);
```

2. After firing, fold the ordered action list into the detection result's evidence:
```java
List<String> actions = actionChannel.getActions();
for (int i = 0; i < actions.size(); i++) {
    evidence.put("action/" + i, actions.get(i));
}
```

3. The `ActionCollectingChannel` is a small inner class implementing `org.kie.api.runtime.Channel`:
```java
private static class ActionCollectingChannel implements Channel {
    private final List<String> actions = new ArrayList<>();
    @Override
    public void send(Object object) { actions.add(String.valueOf(object)); }
    public List<String> getActions() { return Collections.unmodifiableList(actions); }
}
```

**No change** to the RAS API, `DetectionResult`, or `SituationEvent`. Actions arrive downstream as evidence entries with the `action/` prefix, preserving firing order.

## 11. Acceptance criteria

| Criterion from #1021 | Addressed by |
|---|---|
| Every rule the prototype accepted parses to the same tree | §4 (outline parser) + per-rule test suite from round 3 corpus |
| Compiles to DRL that builds in Drools 10.1.0 | §5 (DRL generator) + build test against `DroolsGanglionConfig` |
| Fires as the firing rule specifies on hand-built facts | §5.3 (compile rules) + firing tests from round 2 §C probes |
| Negative probes stay rejected | §4 (outline parser) + reference resolution rejection tests |
| No reference bound to a wrong thing | §4.2 (reference resolution rules) + adversarial reference tests |
| Generator never emits the two broken constructs | §5.4 (guarded emission) + assertion tests |
| Reject-and-retry loop run with author model | §8 (authoring loop) with measurement protocol |
| Blind attack set on reference, scope, negation | Test suite: rules crafted to test scope leaks, wrong bindings, negation inversions |

## 12. References

**Code files** (on branch `issue-1015-nl-compositional-layer`):
- `rule-language-api/src/main/java/io/casehub/rule/language/api/tree/Clause.java` — per-clause tree types
- `rule-language-api/src/main/java/io/casehub/rule/language/api/tree/Thing.java` — thing types
- `rule-language-api/src/main/java/io/casehub/rule/language/api/tree/Value.java` — value types
- `rule-language-api/src/main/java/io/casehub/rule/language/api/MemberId.java` — stable member identity
- `rule-language-api/src/main/java/io/casehub/rule/language/api/ModelDescriptor.java` — model descriptor interface
- `rule-language-api/src/main/java/io/casehub/rule/language/api/RelationDescriptor.java` — relation with direction
- `rule-language-api/src/main/java/io/casehub/rule/language/api/Diagnostic.java` — per-clause diagnostic
- `rule-language-api/src/main/java/io/casehub/rule/language/api/ClauseResult.java` — per-clause result
- `rule-language/src/main/java/io/casehub/rule/language/ClauseChecker.java` — per-clause checker entry point
- `rule-language/src/main/java/io/casehub/rule/language/ClauseRenderer.java` — tree-to-text renderer
- `rule-language/src/main/java/io/casehub/rule/language/MvelFilterCompiler.java` — MVEL compiler pattern
- `ras-drools/src/main/java/io/casehub/ras/drools/DroolsGanglionConfig.java` — DRL injection point

**Decisions:**
- D1 (authoring contract), D2 (surface form), D3 (vocabulary), D4 (clause matching), D5 (phrase resolution), D6 (model descriptor), D7 (reference and binding), D8 (firing), D9 (Drools compile rules), D10 (stored form), D15 (actions), D16 (time), D17 (sequencing — out of scope), D20 (word classes), D23 (authoring pipeline), D26 (safety)
- D27 (rule tree), D28 (firing derived), D29 (MemberId stability), D30 (parser architecture), D31 (DRL generator), D32 (diagnostics), D33 (schema generator), D34 (missing constructs)

**Experiment records:**
- `research/experiments-round1.md` (experiment 2: outline parser prototype; experiment 3: authoring)
- `research/experiments-round2.md` §A (authoring against schema v1), §C (Drools semantics probes)
- `research/experiments-round3.md` (joined prototype, authoring loop, 55 of 60 correct)
- `research/experiments-round7.md` (ambiguity triggers)
- `research/exp3/schema-v2.1.md` (the language schema)
- `research/external-rule-corpus.md` (150 real-rule examples, construct inventory)

**Existing spec:**
- `2026-11-30-typed-clauses-and-expressions-design.md` (sub-project 1 spec, foundation for this work)
