# Rule Validation System: Range Contradictions, Tautological Conditions, Unreachable Branches

**Issue:** casehubio/platform#1041
**Branch:** issue-1041-rule-validation-range
**Date:** 2026-12-07

## 1. Overview

A rule validation system that detects range contradictions, tautological conditions, and unreachable branches in typed condition trees. It operates on `ConditionGroup` from `rule-language-api`, independently of NLP matching. It subsumes `ConsistencyCheck` — both property constraint analysis (new) and relation assertion checking (ported).

**Entry point:** `RuleValidation.validate(ConditionGroup, ModelDescriptor) → VerificationResult`

**Integration:** Called by `RuleParser.parseRule()` and `RuleParser.parseDefinition()` after tree assembly. Errors → `Rejected`. Warnings → carried on `Accepted`.

**Scope:** Single-property, literal-anchored constraints only. Covers `Compare`, `Between`, `State`, and `Exists` clauses. Excludes `Change` (temporal transitions, not static assertions), `DateRelation` (future extension), `SameThing`, `NameType`.

## 2. Constraint Model

Three types form the constraint representation.

### 2.1 ConstraintKey

Identifies the property being constrained. A `(String thingKey, MemberId member)` pair. `thingKey` uses the same derivation as `ConsistencyCheck.thingKey()`:
- `Bound(0)` → `"bound:0"`
- `Nav(from, rel)` → `"bound:0.invoices"`
- `Named("Alice", Customer)` → `"named:Alice"`

### 2.2 PropertyConstraint

The feasible range for a property. Two variants:

**Range(IntervalSet intervals, ValueKind kind)** — for numeric, date, money, duration. IntervalSet is a list of `Interval(Comparable lower, boolean lowerOpen, Comparable upper, boolean upperOpen)`. Supports `intersect(IntervalSet)` and `union(IntervalSet)`. All numeric literals normalised to `BigDecimal` at construction.

**Discrete(Set<String> values, ValueKind kind)** — for enums and booleans. Boolean properties treated as synthetic two-valued enums `{true, false}`. Supports `intersect(Discrete)` and `union(Discrete)`.

Both variants carry a `ValueKind` tag that prevents cross-domain intersection at runtime.

### 2.3 Clause-to-Constraint Mapping

| Clause | Constraint |
|--------|-----------|
| `Compare(Prop(t,m), GT, Literal(100))` | `key(t,m) → Range([100, ∞) open-lower)` |
| `Compare(Prop(t,m), EQ, Literal(100))` | `key(t,m) → Range([100, 100] both closed)` — point interval |
| `Compare(Prop(t,m), NE, Literal(100))` | `key(t,m) → Range((-∞, 100) ∪ (100, ∞))` — two intervals |
| `Compare(Prop(t,m), LE, Literal(50))` | `key(t,m) → Range((-∞, 50] closed-upper)` |
| `Compare(Literal(10), LT, Prop(t,m))` | `key(t,m) → Range((10, ∞) open-lower)` — converse applied |
| `Between(Prop(t,m), Literal(10), Literal(90))` | `key(t,m) → Range([10, 90] both closed)` |
| `State(t, m, val, false)` | `key(t,m) → Discrete({val})` |
| `State(t, m, val, true)` | `key(t,m) → Discrete(allValues - {val})` |
| `Not(Compare(Prop(t,m), GT, Literal(100)))` | `key(t,m) → Range((-∞, 100])` — complement |
| `Not(Between(Prop(t,m), Literal(3), Literal(7)))` | `key(t,m) → Range((-∞, 3) ∪ (7, ∞))` — two intervals |

Clauses where both sides are non-literal (`Prop`-to-`Prop`, `Aggregate`, `Times`) are skipped.

## 3. Group Analysis

Analysis is bottom-up — nested groups are analysed first, then their combined constraint participates in the parent.

### 3.1 All (conjunction)

Accumulate constraints per ConstraintKey via intersection. If any key's IntervalSet becomes empty or Discrete set becomes empty → **ERROR: contradiction** ("property X must be > 100 and < 50 — impossible range"). If a new constraint doesn't narrow the existing interval → **WARNING: tautology** ("property X > 30 is redundant given X > 50"). Combined constraint to parent: intersection of all children.

### 3.2 Any (disjunction)

Each branch analysed independently. If a branch is internally contradictory → **WARNING: unreachable branch** ("branch 3 can never be satisfied"). If branch A's constraints are a subset of branch B's → **WARNING: subsumed branch** ("branch A is always covered by branch B"). Combined constraint to parent: union of all branches.

### 3.3 None (negated conjunction)

Each branch analysed independently. If the union of all branches covers the entire domain → **ERROR: contradiction** ("no value can satisfy 'none of' — the branches cover all possibilities"). Combined constraint to parent: complement of branch union.

Domain coverage: for ENUM, the domain is `PropertyDescriptor.enumValues()`; for unbounded types (NUMBER, MONEY, DATE, TIME, DURATION), the domain is `(-∞, ∞)`. Nullable properties: if `PropertyDescriptor.nullable()`, the None group is satisfiable by null even when intervals cover the domain — WARNING, not ERROR.

### 3.4 ExactlyOne (exclusive disjunction)

Each branch analysed independently (contradictory → unreachable, same as Any). Pairwise overlap check: if two branches can be simultaneously satisfiable → **WARNING: overlap violation** ("branches 2 and 4 can both be true, violating exactly-one"). Combined constraint to parent: union of branches.

### 3.5 AtLeast(n) (at-least-n disjunction)

Count satisfiable branches (non-contradictory). If count < n → **ERROR: structurally unsatisfiable** ("only 2 of 5 branches are satisfiable, but at-least-3 required"). Combined constraint to parent: union of branches.

### 3.6 ConditionItem Handling

- `Line(Clause)` — extract constraint from the clause
- `Nested(ConditionGroup)` — recurse, use combined constraint
- `Intro(Introduction)` — no constraint, establishes binding scope

## 4. Diagnostic Output and Pipeline Integration

### 4.1 VerificationResult Changes

Current: `VerificationResult(boolean passed, List<VerificationFailure> failures)`

New: `VerificationResult(List<VerificationFailure> errors, List<VerificationFailure> warnings)` with computed `boolean passed() { return errors.isEmpty(); }`.

Factory methods: `allPassed()`, `withErrors(errors)`, `withWarnings(warnings)`, `of(errors, warnings)`.

`VerificationFailure(String verifier, String message)` unchanged — classification is structural (which list), not data.

### 4.2 Verifier Names

`RuleValidation` uses `"rule-validation"` as the verifier string. Diagnostic messages include the ConstraintKey and the conflicting bounds for traceability (e.g., `"Range contradiction on bound:0.amount: (100, ∞) ∩ (-∞, 50] = ∅"`).

### 4.3 Pipeline Integration

1. `VerificationPipeline.verify()` — per-clause checks unchanged (StatementFormCheck, TreeConservationCheck, ConstructionRules, NoInventedThingsCheck). **ConsistencyCheck call removed.**
2. `RuleParser.parseRule()` — after assembling `RuleTree`, calls `RuleValidation.validate(tree.conditions(), model)`. Errors → `RuleParseResult.Rejected` with diagnostics. Warnings → `RuleParseResult.Accepted` gains a `VerificationResult validations` field.
3. `RuleParser.parseDefinition()` — same pattern for `DefinitionTree`.
4. `RuleParseResult.Accepted` — new field: `VerificationResult validations` (default: `VerificationResult.allPassed()`).
5. `DefinitionParseResult.Accepted` — same new field.
6. `ConsistencyCheck.java` — deleted after all its logic is verified as present in `RuleValidation`.

### 4.4 Existing Callers Impacted

- `VerificationPipeline.verify()` — remove ConsistencyCheck call
- All constructors/callers of `VerificationResult` — updated to two-list API
- Tests constructing `VerificationFailure` — unchanged (record stays the same)
- `RuleParseResult.Accepted` consumers — gain access to warnings via `.validations()`

## 5. Relation Assertion Checking (ported from ConsistencyCheck)

`ConsistencyCheck` currently detects two types of conflicts that are ported to `RuleValidation`:

1. **Single-valued relation ownership:** If a relation's inverse is single-valued (one owner), two `Clause.Exists` nodes claiming different owners for the same relation is a contradiction. E.g., "Alice has invoices" AND "Bob has invoices" where an invoice can only belong to one customer.

2. **Negated Exists exclusion:** `Not(Exists(...))` does not contribute to relation assertions (same logic as today).

These checks are group-aware in `RuleValidation`: they participate in the same bottom-up analysis as property constraints. Within an `All` group, two conflicting relation assertions are an ERROR. Within an `Any` group, they're independent branches (no conflict). The key derivation is `(RelationId) → Set<String thingKey>` — same pattern as `ConsistencyCheck.collectRelationAssertions()`, but scoped to the current group.

## 6. Testing Strategy

### 6.1 Constraint Model Unit Tests

- **IntervalSet:** intersection produces empty for contradictory bounds, intersection narrows for compatible bounds, union produces disjoint intervals, complement of Between produces two intervals
- **Discrete:** intersection produces empty for contradictory enum sets, complement of single value with model descriptor
- **BigDecimal normalisation:** Integer and Long literals promoted correctly
- **ValueKind:** cross-domain intersection rejected

### 6.2 Group Analysis Unit Tests

- **All group:** contradiction (amount > 100 AND amount < 50), tautology (amount > 50 AND amount > 30), multi-property (no false interaction between independent properties)
- **Any group:** unreachable branch (branch internally contradictory), subsumed branch, valid disjunction passes
- **None group:** domain coverage contradiction (enum values exhausted), non-covering passes, nullable property warning
- **ExactlyOne:** overlap violation (two branches satisfiable simultaneously), valid exclusive passes
- **AtLeast(n):** insufficient satisfiable branches, sufficient passes
- **Nested groups:** bottom-up analysis, combined constraint propagates to parent

### 6.3 Pipeline Integration Tests

- RuleParser.parseRule() rejects contradictory rule, carries warnings on accepted rule
- RuleParser.parseDefinition() same pattern
- VerificationPipeline no longer calls ConsistencyCheck
- All existing ConsistencyCheck tests pass via RuleValidation (ported relation assertion logic)

### 6.4 Test Model

Reuse the existing `Customer`/`Invoice` test model from `ConsistencyCheckTest`. Add numeric properties (amount, price) to support range tests.

## 7. Scope Boundary

The constraint analysis is limited to single-property constraints with at least one literal anchor. Cross-property constraints (`Compare(Value.Prop(a), Op.GT, Value.Prop(b))`) are out of scope.

The interval-per-property design is not a dead end — it handles the most common class of rule errors. Cross-property constraints are a complementary analysis that would work alongside interval maps, not replace them. If cross-property analysis is needed in future, a constraint graph adds inter-property edges; the per-property intervals remain the nodes.

## References

- `rule-language-api/.../tree/Clause.java` — sealed clause type hierarchy
- `rule-language-api/.../tree/ConditionGroup.java` — condition group with GroupKind
- `rule-language-api/.../tree/Op.java` — comparison operators with converse()
- `rule-language-api/.../tree/Value.java` — Literal, Prop, Aggregate, Times
- `rule-language/.../verification/ConsistencyCheck.java` — existing enum/relation checks (subsumed)
- `rule-language/.../verification/VerificationPipeline.java` — per-clause verification pipeline
- `rule-language/.../verification/ConstructionRules.java` — structural checks (unchanged)
- `rule-language/.../RuleParser.java` — rule/definition parsing (integration point)
- `MatchResult.java` — VerificationResult, VerificationFailure records
- casehubio/platform#1022 D50 — ConsistencyCheck with rule-validation integration point
- casehubio/platform#1041 — this issue
