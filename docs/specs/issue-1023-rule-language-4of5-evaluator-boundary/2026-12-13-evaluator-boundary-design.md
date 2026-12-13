# Design: Rule Language 4/5 — Evaluator and Boundary Examples

**Issue:** casehubio/platform#1023
**Branch:** issue-1023-rule-language-4of5-evaluator-boundary
**Date:** 2026-12-13
**Scale:** L / Med
**Parent:** casehubio/platform#1015 (NL compositional layer, sub-project 4 of 5)
**Depends on:** sub-projects 1 (typed clauses) and 2 (outline, DRL)

## 1. Purpose

Readable rule text alone does not expose operator-level errors — "over $10,000" vs "at least $10,000" look similar in prose. This sub-project builds:

1. An **in-process evaluator** of the typed `RuleTree` over synthetic fact sets. Used at authoring time only; never at runtime.
2. A **boundary example generator** that produces the Form D presentation: one typical firing case plus one boundary row per condition, each showing both sides of the threshold.
3. A **mutation set** that checks the generated examples: every killable mutant must be killed by at least one row.
4. Three **lints**: never-fires, dead alternative, redundant condition.
5. An **author-supplied expected case** runner: small fact sets marked `fires` or `does not fire`, verified by the evaluator.

The research basis is `research/decisions.md` D13–D14 and `research/experiments-round2.md §D`. Experiments on 12 rules: 0 killable mutants lost, all three lints found seeded defects with no false positives, ~2 ms per rule at 20 leaves.

## 2. Module

All new code goes in `rule-language` — same module as `ClauseChecker`, `OutlineParser`, and `MvelFilterCompiler`. No new module; no new compile-time dependency edge.

Two new packages:
- `io.casehub.rule.language.evaluation` — `FactObject`, `EvalWorld`, `RuleEvaluator`, `EvalOutcome`
- `io.casehub.rule.language.boundary` — `BoundaryExampleGenerator`, `MutantGenerator`, `RuleLints`, `BoundaryRenderer`

## 3. Evaluator

### 3.1 Fact representation

```java
// evaluation/FactObject.java
public record FactObject(TypeId type,
                         Map<MemberId, Object> props,
                         Map<RelationId, List<FactObject>> relations) {
    public FactObject {
        props = Map.copyOf(props);
        relations = Map.copyOf(relations);
    }
}

// evaluation/EvalWorld.java
public record EvalWorld(FactObject root, Map<BindingId, FactObject> bindings) {
    public EvalWorld { bindings = Map.copyOf(bindings); }
    public FactObject resolve(Thing thing) { ... }
}
```

Property value types by value kind:
- Numeric: `BigDecimal`
- String / text: `String`
- Enum: `EnumValueId`
- Boolean: `Boolean`
- Date: `java.time.LocalDate`
- Duration: `java.time.Duration`
- Integer count: `Long`

### 3.2 EvalOutcome

```java
// evaluation/EvalOutcome.java
public sealed interface EvalOutcome {
    enum Fires implements EvalOutcome { INSTANCE }
    enum DoesNotFire implements EvalOutcome { INSTANCE }
    record Unsupported(String reason) implements EvalOutcome {}

    default boolean fires() { return this == Fires.INSTANCE; }
}
```

### 3.3 RuleEvaluator

```java
// evaluation/RuleEvaluator.java
public final class RuleEvaluator {

    public EvalOutcome evaluate(RuleTree rule, EvalWorld world) {
        return evaluateGroup(rule.conditions(), world);
    }

    public EvalOutcome evaluateGroup(ConditionGroup group, EvalWorld world) {
        // GroupKind.All  → short-circuit AND over items
        // GroupKind.Any  → short-circuit OR over items
        // GroupKind.None → all items must NOT fire
        // GroupKind.ExactlyOne → exactly one fires
        // GroupKind.AtLeast(n) → at least n fire
        // ConditionItem.Intro → always fires (binding is introduced, not tested)
        // ConditionItem.Line  → evaluateClause(item.clause(), world)
        // ConditionItem.Nested → evaluateGroup(item.group(), world)
    }

    EvalOutcome evaluateClause(Clause clause, EvalWorld world) {
        return switch (clause) {
            case Clause.Compare c    -> evaluateCompare(c, world);
            case Clause.Between b    -> evaluateBetween(b, world);
            case Clause.State s      -> evaluateState(s, world);
            case Clause.Exists e     -> evaluateExists(e, world);
            case Clause.Not n        -> invert(evaluateClause(n.clause(), world));
            case Clause.SameThing st -> evaluateSameThing(st, world);
            default                  -> new EvalOutcome.Unsupported("clause type: " + clause.getClass().getSimpleName());
        };
    }
}
```

**Compare:** Compare left and right values numerically/ordinally using `Op` semantics. Both values resolve to `Object` via `resolve(Value, EvalWorld)`. Numeric types compared as `BigDecimal`; enums compared by ordinal only if same type.

**Between:** `low <= value <= high` (inclusive).

**State:** Check `thing.property == enumValue` (or `!=` if `negated`).

**Exists:** Traverse owner's related objects via `RelationId`, apply enum `Filter`, check `Quantity`:
- `Quantity.AtLeast(n)` → at least n matching related objects
- `Quantity.Exactly(n)` → exactly n
- `Quantity.AtMost(n)` → at most n
- No `Window` support → return `Unsupported` if `window` is non-empty.

**Thing resolution:**
- `Thing.Bound(id)` → `world.bindings.get(id)` or `world.root` for the root binding
- `Thing.Nav(from, rel)` → navigate `from` via `rel`, return first related object
- `Thing.Select(owner, rel, filter, order)` → filter related objects by enum filter, apply order if declared
- `Thing.Named` → unsupported at evaluation time (resolved during parsing only)

### 3.4 Unsupported propagation

When any sub-expression returns `Unsupported`, the enclosing group propagates it. The boundary generator skips conditions and rows that contain `Unsupported` clauses, noting them in the output.

## 4. Boundary Example Generator

### 4.1 Output types

```java
// boundary/BoundaryExampleSet.java
public record BoundaryExampleSet(
        String ruleName,
        BoundaryCase typicalCase,
        List<BoundaryCase> otherCases,    // one per extra any_of branch
        List<BoundaryRow> rows,
        List<LintWarning> lints
) {}

public record BoundaryCase(EvalWorld world, String description) {}

public record BoundaryRow(
        String conditionLabel,            // "1", "2a", "2b"
        EvalWorld nonFiringWorld,
        String nonFiringText,             // "$10,000: does not fire"
        EvalWorld firingWorld,
        String firingText                 // "$10,001: fires"
) {}

public record LintWarning(LintKind kind, String detail) {}

public enum LintKind { NEVER_FIRES, DEAD_ALTERNATIVE, REDUNDANT_CONDITION }
```

### 4.2 Typical case construction

Walk the `ConditionGroup` depth-first:
- `Compare(Prop(thing, mem), GT, Literal(v))` → set property to `v + step`
- `Compare(Prop(thing, mem), GE, Literal(v))` → set property to `v`
- `Compare(Prop(thing, mem), LT, Literal(v))` → set property to `v - step`
- `Compare(Prop(thing, mem), LE, Literal(v))` → set property to `v`
- `Compare(Prop(thing, mem), EQ, Literal(v))` → set property to `v`
- `State(thing, prop, enum, false)` → set property to `enum`
- `Exists(owner, rel, filter, _, AtLeast(n))` → add `n` related objects matching filter
- `any_of`: use first branch only; other branches generate "other cases"
- `none_of`: set related collection to empty / condition properties to non-matching values

Typical values for numeric thresholds: `threshold + 25%` rounded to the declared step, or `threshold + 1 step` as fallback. Verify the constructed world fires via `RuleEvaluator.evaluate(rule, world)`.

### 4.3 Boundary row construction

For each leaf `Clause.Compare(Prop(thing, mem), op, Literal(v))`:
- **Non-firing cell:** value at the boundary that just misses (e.g. `v` for `GT`, `v - step` for `GE`)
- **Firing cell:** value at the boundary that just fires (e.g. `v + step` for `GT`, `v` for `GE`)
- **Keep row if:** evaluating with the non-firing value → `DoesNotFire`, and evaluating with the firing value → `Fires` (all other properties held at their typical values). Both must be decided by this condition alone.

For `Clause.State(thing, prop, enum, false)`:
- Non-firing cell: any other enum value
- Firing cell: the target enum value

For `Clause.Exists(owner, rel, filter, _, AtLeast(1))`:
- Non-firing cell: related collection empty
- Firing cell: related collection has one matching object

Rows within an `any_of` branch are anchored to the "other case" for that branch, not the typical case.

### 4.4 Step sizes

Step sizes come from `ModelDescriptor`. Property `PropertyDescriptor.step()` returns the declared granularity. Default: finest storable step for the type (1 for integer, 0.01 for 2-decimal money, 1 day for dates, 1 second for durations). Step too coarse silently misses errors — user is responsible for declaring correct granularity.

## 5. Mutation Set

`MutantGenerator` produces a list of mutant `RuleTree`s from one `RuleTree`:

| Mutant | Description |
|--------|-------------|
| `ThresholdShift(op, dir)` | Shift a `Literal` value ± step per property |
| `OperatorBoundary` | GT→GE, GE→GT, LT→LE, LE→LT (boundary flip only) |
| `DropCondition(item)` | Remove one `ConditionItem` from a group |
| `AndOrSwap(group)` | Flip `all_of`↔`any_of` on a `ConditionGroup` |
| `NotRemove(clause)` | Remove a `Not` wrapper |
| `EnumNegate(state)` | Flip the target enum value to any other value |
| `ExistsNegate(exists)` | Add `Not` wrapper around an `Exists` clause |

Each mutant records its kind and location (`conditionLabel`). The mutation set is used as the checker: a boundary example set kills a mutant if at least one row's firing cell fires under the mutant and the mutant's corresponding non-firing cell does not (or vice versa). Equivalent mutants (which cannot be killed by any fact set) are recorded but not reported as errors.

## 6. Lints

```java
// boundary/RuleLints.java
public final class RuleLints {
    public static List<LintWarning> check(RuleTree rule,
                                          BoundaryExampleSet examples,
                                          RuleEvaluator evaluator) {
        var warnings = new ArrayList<LintWarning>();
        checkNeverFires(rule, examples, warnings);
        checkDeadAlternative(rule, examples, evaluator, warnings);
        checkRedundantCondition(rule, examples, evaluator, warnings);
        return warnings;
    }
}
```

**NeverFires:** No boundary row has a firing cell with `EvalOutcome.Fires`. Triggered when typical case construction fails to produce a firing world.

**DeadAlternative:** For each `any_of` branch, remove it and re-evaluate all rows. If outcomes are unchanged on all rows, the branch never decides — it is dead.

**RedundantCondition:** A condition item for which the `DropCondition` mutant is not killed by any boundary row. Recorded as `REDUNDANT_CONDITION` with the condition label.

## 7. Author-Supplied Expected Cases

```java
// boundary/ExpectedCase.java
public record ExpectedCase(EvalWorld world, boolean expectFires, String description) {}

// boundary/ExpectedCaseRunner.java
public final class ExpectedCaseRunner {
    public List<ExpectedCaseFailure> run(RuleTree rule, List<ExpectedCase> cases,
                                         RuleEvaluator evaluator) { ... }
}

public record ExpectedCaseFailure(ExpectedCase expected, EvalOutcome actual) {}
```

Each case is evaluated; if `actual.fires() != expected.expectFires()`, it is a failure. Failures fail the build.

## 8. Renderer

`BoundaryRenderer` produces Form D text from a `BoundaryExampleSet`:

```
TYPICAL CASE — fires: invoice (status OVERDUE, total $12,000); ...
  1   invoice status   DRAFT: does not fire  |  OVERDUE: fires
  2a  invoice total    $10,000: does not fire  |  $10,001: fires
OTHER CASE (so that condition 2b decides) — fires: ...
  2b  latest payment   90 days ago: does not fire  |  91 days ago: fires
```

Property value formatting follows `ModelDescriptor.unit()`: money properties render as `$12,000`, duration properties render as `90 days ago`, integers render plain.

## 9. Acceptance Criteria (from issue)

- For the 12 experiment rules, the generated examples kill every killable mutant.
- Each lint finds its seeded defect and reports none on the clean rules.
- Generation takes milliseconds per rule at 20 leaves.
- Evaluator and compiled DRL agree on every generated example for every rule in the sub-project 2 fixture set; any disagreement fails the build.

## 10. Out of Scope

- `Clause.DateRelation`, `Clause.Change`, `Clause.NameType` — `Unsupported` returned
- Time-windowed `Exists` — `Unsupported`
- Counts with numeric filters, "last"/"largest" selection, non-linear arithmetic — `Unsupported`
- Collapsing examples for rules beyond ~6 conditions — open item (not designed)
- Run-time statement matching (sub-project 3), sequences (sub-project 5)

## 11. Known Limitations

- Declared step too coarse silently misses mutants (documented in D14)
- Typical values ignore declared min/max domain ranges
- Readability validated only by the experimenter (no reader test)
- Rules with `Unsupported` clause types get partial boundary sets; unsupported rows are skipped with a note

## References

- `docs/specs/issue-1015-nl-compositional-layer/research/decisions.md` — D13 (evaluator), D14 (boundary examples)
- `docs/specs/issue-1015-nl-compositional-layer/research/experiments-round2.md §D` — Form D design and validation
- `docs/specs/issue-1015-nl-compositional-layer/research/experiments-round1.md experiment 4` — boundary enumeration proof of concept
- `rule-language-api/src/main/java/io/casehub/rule/language/api/tree/` — `RuleTree`, `Clause`, `ConditionGroup`, `Value`, `Thing`, `Op`, `GroupKind`
- `rule-language/src/main/java/io/casehub/rule/language/FiringAnalysis.java` — binding classification reference
- casehubio/platform#1023 — issue, acceptance criteria
- casehubio/platform#1015 — parent NL compositional layer issue
