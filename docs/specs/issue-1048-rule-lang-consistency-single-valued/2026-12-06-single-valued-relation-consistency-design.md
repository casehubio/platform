# Single-valued relation consistency check

**Issue:** casehubio/platform#1048
**Branch:** issue-1048-rule-lang-consistency-single-valued
**Date:** 2026-12-06

## Problem

The verification pipeline catches contradictory property values on single-valued properties (`ConsistencyCheck`), but has no equivalent check for relations. A tree can assign two different owners to the same thing via a single-valued relation and pass verification.

The attack that exposed this: `"Anna's dog is owned by Mark"` (N148 from round 11). FIX 2.3 reads `Anna's dog` as a pet belonging to Anna. `is owned by Mark` assigns a second owner, producing an unsatisfiable tree. The system accepts it because nothing validates single-valued relation cardinality.

## Scope

Three changes, all in `rule-language-api` and `rule-language`:

1. **Add cardinality to `RelationDescriptor`** — `boolean singleValued` field
2. **Set cardinality in `ReflectionModelProvider`** — from return type, with flipped cardinality on auto-registered inverse relations
3. **Extend `ConsistencyCheck`** — walk `Clause.Exists` nodes to detect conflicting targets on single-valued relations

No changes to `VerificationPipeline`, `StatementMatcher`, or any other module. The check runs at the existing call site.

## Design

### 1. RelationDescriptor — add singleValued

Add a `boolean singleValued` field to the `RelationDescriptor` record, mirroring `PropertyDescriptor.singleValued()`.

```java
public record RelationDescriptor(
        MemberId memberId,
        String sourceType,
        String targetType,
        Direction direction,
        String javaName,
        boolean singleValued   // NEW
) { ... }
```

The existing constructor with 5 parameters continues to work via a secondary constructor that defaults `singleValued` to `false` for backward compatibility.

### 2. ReflectionModelProvider — set cardinality

**Forward relations:**
- `List<Entity>` getter → `singleValued = false` (multi-valued)
- `Entity` getter → `singleValued = true` (single-valued)

**Inverse relations (auto-registered):**
- Inverse of multi-valued forward (`List<Entity>`) → `singleValued = true`
- Inverse of single-valued forward (`Entity`) → `singleValued = false`

This matches standard ORM semantics: one-to-many ↔ many-to-one.

### 3. ConsistencyCheck — extend with relation walking

Add a parallel collection pass alongside the existing property-value pass. For each `Clause.Exists` node:

1. Compute a key: `thingKey(owner) + "→" + relation.owner().name() + "." + relation.name()`
2. Look up the `RelationDescriptor` from the model
3. If `singleValued`, compute a target identifier from the `Clause.Exists` context (the thing on the target side)
4. If the same key maps to multiple distinct targets, emit a `VerificationFailure("consistency", "Conflicting targets for single-valued relation ...")`

Negated clauses (wrapped in `Clause.Not`) do not contribute to assertions, consistent with the existing property check.

**Target identification for Clause.Exists:**

A `Clause.Exists` has `(owner, relation, filter, window, quantity)`. The "target" is determined by:
- If `filter` is non-empty → different filters on the same relation from the same owner imply different targets. Use filter content as the differentiator.
- If `filter` is empty and two `Clause.Exists` nodes have the same owner and relation → they assert existence of the same relation, not conflicting targets. This is not a violation.

The critical case is when two `Clause.Exists` nodes connect **different owners** to the **same target** via a single-valued inverse relation. E.g., `Exists(Anna, pets, ...)` and `Exists(Mark, pets, ...)` where `pets` is multi-valued but the inverse (`owner`) is single-valued. This manifests as:
- `Thing.Nav(pet, owner)` pointing at Anna in one clause
- `Thing.Nav(pet, owner)` pointing at Mark in another clause

The check detects this by collecting `Thing.Nav` destinations: for each `Thing.Nav` with a single-valued relation, record `thingKey(from) + "." + relation` → `thingKey(nav target context)`. Multiple distinct entries mean a conflict.

### Integration point

`VerificationPipeline.verify()` already calls `ConsistencyCheck.check(allTrees, model)`. The extended check requires the model to look up `RelationDescriptor.singleValued()`. No signature change needed — `ModelDescriptor` is already passed.

### What doesn't change

- `VerificationPipeline` — same call, same signature
- `StatementMatcher` — no awareness of the check
- `ConstructionRules` — per-clause structural checks remain separate
- `TreeConservationCheck`, `NoInventedThingsCheck`, `StatementFormCheck` — unaffected
- Other modules — no dependency on `RelationDescriptor.singleValued`

## Test plan

All tests in `ConsistencyCheckTest`:

1. **Single-valued relation with one target passes** — `Clause.Exists` asserting one owner via a single-valued inverse relation
2. **Contradictory single-valued relation fails** — two `Clause.Exists` nodes asserting different owners for the same thing via a single-valued relation
3. **Multi-valued relation with multiple targets passes** — `Clause.Exists` asserting multiple invoices for a customer (multi-valued forward)
4. **Different things with same relation passes** — two things each with one owner
5. **Negated Exists does not contribute** — negated `Clause.Exists` on a single-valued relation should not trigger a conflict
6. **Existing property tests still pass** — no regression in the property consistency check

The existing `Customer/Invoice` test model provides the required cardinality: `Customer.invoices` is `List<Invoice>` (multi-valued forward), so `Invoice→Customer` is single-valued inverse. No new test model classes needed.

## Acceptance criteria (from issue)

- N148 (`"Anna's dog is owned by Mark"`) is rejected
- Statements with consistent single-valued assignments still accepted
- The check integrates into the existing CONS + FIX pipeline without changing their behaviour

## References

- `rule-language-api/.../RelationDescriptor.java` — record to extend
- `rule-language-api/.../PropertyDescriptor.java` — existing singleValued pattern
- `rule-language/.../ConsistencyCheck.java` — extend with relation walking
- `rule-language/.../VerificationPipeline.java` — existing integration point
- `rule-language/.../ReflectionModelProvider.java` — cardinality inference + inverse registration
- `rule-language/src/test/.../ConsistencyCheckTest.java` — existing tests
- casehubio/platform#1048 — issue with N148 analysis
