# Aggregate Clause Shapes — Design Spec

**Issue:** casehubio/platform#1030
**Branch:** issue-1030-aggregate-clause-shapes
**Date:** 2026-12-01

## Summary

Expose aggregate clause shapes (count, sum, highest, lowest, average) in the
rule language so natural-language rules can express conditions like "the number
of overdue invoices of the customer is over 5". The tree types
(`Value.Aggregate`, `AggregateKind`) and binder/renderer already exist; this
issue wires them into the full pipeline: shapes, resolver, compiler, and DRL.

## Shape Patterns

20 composite shape keys: 5 aggregate kinds × 4 comparison ops (GT, LT, GE, LE).

### COUNT shapes

```
COUNT_GT: "the number of ${count-things} of ${owner} is over ${value}"
COUNT_LT: "the number of ${count-things} of ${owner} is under ${value}"
COUNT_GE: "the number of ${count-things} of ${owner} is at least ${value}"
COUNT_LE: "the number of ${count-things} of ${owner} is at most ${value}"
```

### SUM shapes

```
SUM_GT: "the sum of the ${count-things} ${property} of ${owner} is over ${value}"
SUM_LT: "the sum of the ${count-things} ${property} of ${owner} is under ${value}"
SUM_GE: "the sum of the ${count-things} ${property} of ${owner} is at least ${value}"
SUM_LE: "the sum of the ${count-things} ${property} of ${owner} is at most ${value}"
```

The `${count-things}` slot captures the qualified collection (e.g., "overdue
invoices") and `${property}` captures the property being summed (e.g.,
"total"). The SUM shapes follow the renderer's existing format: "the sum of
the [things] [property]".

### HIGHEST / LOWEST / AVERAGE shapes

Same structure as SUM, with the aggregate word substituted:

```
HIGHEST_GT: "the highest ${count-things} ${property} of ${owner} is over ${value}"
LOWEST_GT:  "the lowest ${count-things} ${property} of ${owner} is under ${value}"
AVERAGE_GT: "the average ${count-things} ${property} of ${owner} is over ${value}"
...
```

## PhraseResolver — Aggregate Slot Resolution

The resolver must handle two distinct slot patterns:

1. **COUNT slots** (`count-things` only): "overdue invoices" → relation to
   Invoice type + filter (status = overdue). No property needed — COUNT
   counts instances.

2. **Property-aggregate slots** (`count-things` + `property`): "invoice
   total" for SUM/HIGHEST/LOWEST/AVERAGE. The `count-things` slot captures
   the qualified collection, and `property` captures the numeric property
   being aggregated.

The resolver already handles `count-things` for possession shapes (HAS_GE,
HAS_LE) — it resolves to a count + relation + optional filter. For
aggregates, the same resolution applies but the result is wrapped in
`ResolvedPhrase.AggregateAccess` instead of a possession phrase.

**New resolution path in PhraseResolver:**
- When the shape key starts with an aggregate prefix (COUNT_, SUM_, HIGHEST_,
  LOWEST_, AVERAGE_), and the role is `count-things`:
  - Resolve as for possession: find the relation, resolve the qualifier as
    an enum filter
  - Wrap in `AggregateAccess` with the appropriate `AggregateKind`
  - For non-COUNT kinds, the `property` slot is resolved separately as a
    numeric `MemberId` on the target type

## ClauseBinder — Aggregate Binding

The binder already handles `AggregateAccess → Value.Aggregate`. The new shape
keys need routing in the binder's shape-key switch:

- Extract the comparison op from the suffix (e.g., COUNT_GT → GT)
- Build `Clause.Compare(Value.Aggregate(...), Op.GT, Value.Literal(...))`

The left side is the `Value.Aggregate` from the resolved slots; the right side
is the literal value from the `${value}` slot.

## MvelFilterCompiler

No change to compilation. The `NotCompilable` message is updated to:
"Aggregate expressions execute in the rule engine (DRL), not in MVEL event
filters."

## DRL Accumulate Generation

When `DrlPlanner` encounters a `Clause.Compare` with `Value.Aggregate` on the
left side, it emits a Drools `accumulate` block.

### Pattern

```drl
accumulate(
    <TargetType>(<bindings>, <filter-constraints>)
        from $<owner>.<relation>;
    $<resultVar>: <function>(<binding>);
    $<resultVar> <op> <value>
)
```

### Function mapping

| AggregateKind | Drools function | Binding |
|---|---|---|
| COUNT | `count(1)` | — (counts instances) |
| SUM | `sum($prop)` | property binding |
| HIGHEST | `max($prop)` | property binding |
| LOWEST | `min($prop)` | property binding |
| AVERAGE | `average($prop)` | property binding |

### Example: "the number of overdue invoices of the customer is over 5"

```drl
$customer: Customer()
accumulate(
    Invoice(status == InvoiceStatus.OVERDUE) from $customer.invoices;
    $count: count(1);
    $count > 5
)
```

### Example: "the highest invoice total of the customer is over $10,000"

```drl
$customer: Customer()
accumulate(
    Invoice($total: total) from $customer.invoices;
    $max: max($total);
    $max > 10000
)
```

## Testing

Each layer gets tests with the billing test model (Customer/Invoice/Payment):

1. **ClauseShapes registration** — verify 20 shapes are registered
2. **PhraseResolver** — resolve aggregate slots for each kind
3. **ClauseChecker round-trip** — check + render for each example from the issue
4. **ClauseBinder** — verify Value.Aggregate tree construction
5. **DRL compilation** — emitted DRL compiles in a Drools KieBase
6. **DRL integration** — aggregate rules fire correctly on test data

## Scope Boundary

- EQ, NE, BETWEEN comparison ops are deferred
- Windowed aggregates ("the number of invoices in the last 90 days") are deferred
- MVEL compilation stays NotCompilable
- The DRL path generates text; a future programmatic API is out of scope

## References

- `rule-language-api/.../tree/Value.java` — Value.Aggregate record
- `rule-language-api/.../AggregateKind.java` — COUNT/SUM/HIGHEST/LOWEST/AVERAGE
- `rule-language/.../ClauseShapes.java` — existing shape registration
- `rule-language/.../PhraseResolver.java` — existing slot resolution
- `rule-language/.../ClauseBinder.java:273` — existing AggregateAccess handling
- `rule-language/.../ClauseRenderer.java:226-244` — existing aggregate rendering
- `rule-language/.../MvelFilterCompiler.java:231` — existing NotCompilable
- `rule-language-drl/.../DrlPlanner.java` — existing DRL planning
- `rule-language-drl/.../DrlEmitter.java` — existing DRL emission
- casehubio/platform#1030 — issue
- D1–D5 in `wksp/specs/issue-1030-aggregate-clause-shapes/decisions.md`
