# Design: Rule Language 5/5 — Event Sequences and Layered Definitions

**Issue:** casehubio/platform#1024
**Branch:** issue-1024-rule-language-5of5-event-seque
**Date:** 2026-12-13
**Scale:** XL / High
**Parent:** casehubio/platform#1015 (NL compositional layer, sub-project 5 of 5)
**Depends on:** sub-projects 2 (outline + DRL) and 1 (typed clauses)

---

## 1. Purpose

This sub-project adds two extensions to the rule language:

1. **Event sequences** — `in order:` blocks letting authors write ordered event patterns
   (`A then B within 10 minutes, with no C in between`) using the keywords from schema v2.1.
   The approximation compiles to Drools CEP temporal operators; it will be upgraded to the
   Drools sequencing feature once that syntax is final (D17).

2. **Layered definitions** — definitions whose conditions reference other definitions,
   evaluated correctly in layers. Stage 1 gives inline expansion and evaluator-level withdrawal;
   DRL-level truth maintenance stays deferred to stage 2.

---

## 2. New Diagnostics

Two new `RuleDiagnosticReason` enum values:

- `SEQUENCE_STEP_NOT_COMPILED` — a sequence step (e.g. `Repetition`, `AbsenceTimeout`) has no
  DRL compile path in the current approximation. The rule is still emitted with the remaining patterns.
- `CYCLIC_DEFINITION` — a definition chain contains a cycle. Expansion is halted.

The existing `CYCLE_DETECTED` reason remains for rule-level scope cycles (unchanged).

---

## 3. Module and Package Layout

All new code goes in the existing `rule-language` and `rule-language-api` modules. No new module,
no new compile-time dependency edge.

New types in `rule-language-api/api/tree/`:
- `EventSequence`
- `EventSequenceStep` (sealed)
- `RepeatSpec` (sealed)

New classes in `rule-language`:
- `SequenceCompiler` — compiles `EventSequence` nodes to DRL
- `SequenceParser` — extracts sequence nodes from `StructuralItem.Sequence`

Changes to existing types:
- `StructuralTree.StructuralItem` — add `Sequence` variant
- `ConditionItem` — add `Sequence` variant
- `OutlineParser` — recognise sequence keywords
- `RuleParser` — map structural sequences to typed `ConditionItem.Sequence`
- `DefinitionRegistry.expand()` — recursive inline expansion
- `RuleEvaluator` — handle `ConditionItem.Sequence` (returns `Unsupported` for now;
  sequences are runtime-only, not evaluator-side)

---

## 4. Structural Tree Extension

### 8.1 New StructuralItem.Sequence

```java
// StructuralTree.java (additional permit)
sealed interface StructuralItem {
    record Line(String text, int lineNumber) implements StructuralItem {}
    record Group(StructuralGroup group) implements StructuralItem {}
    record Sequence(List<SequenceStep> steps,
                    String within,          // raw duration string, null if absent
                    String noEventBetween,  // event name, null if absent
                    String forTheSame,      // property name, null if absent
                    int lineNumber) implements StructuralItem {}
}
```

### 8.2 SequenceStep (structural)

```java
// StructuralTree.java (inner)
sealed interface SequenceStep {
    record EventLine(String text, int lineNumber) implements SequenceStep {}
    record EventGroup(String keyword, List<SequenceStep> members) implements SequenceStep {}
    record NestedSequence(List<SequenceStep> steps,
                          String within, String noEventBetween, String forTheSame,
                          int lineNumber) implements SequenceStep {}
    record Repetition(String repeatSpec, String eventText, int lineNumber) implements SequenceStep {}
    record AbsenceTimeout(String eventName, String duration, int lineNumber) implements SequenceStep {}
}
```

### 8.3 OutlineParser changes

New patterns added to `OutlineParser`:

```
IN_ORDER        ^in order:$
REPETITION_STEP ^((?:\d+) or more|\d+ to \d+|exactly \d+|optionally) times?: (.+)$
                (note: "optionally" takes no "times")
ABSENCE_TIMEOUT ^no (.+) within (.+)$
SEQ_MODIFIER_WITHIN       ^within (.+)$    (un-dashed, at sequence body indent)
SEQ_MODIFIER_NO_EVENT     ^with no (.+) in between$
SEQ_MODIFIER_FOR_SAME     ^for the same (.+)$
```

`parseGroupItems` is extended: when it encounters a dashed `in order:` item, it delegates to
`parseSequenceBody` which reads steps (dashed lines at the next indent level) and modifier lines
(un-dashed lines at the same indent as the steps). Modifier lines are distinguished from step lines
by the absence of a leading `- `.

The sequence body parser recognises each step kind by pattern matching the content after the dash.
Un-recognised content defaults to `SequenceStep.EventLine` (resolved later by `RuleParser`).

---

## 5. Typed Tree (API)

### 8.1 EventSequence

```java
// rule-language-api/api/tree/EventSequence.java
public record EventSequence(
    List<EventSequenceStep> steps,
    Duration within,          // null if absent
    TypeId noEventBetween,    // event type, null if absent
    MemberId correlation      // for the same X → member id, null if absent
) {
    public EventSequence { steps = List.copyOf(steps); }
}
```

### 8.2 EventSequenceStep

```java
// rule-language-api/api/tree/EventSequenceStep.java
public sealed interface EventSequenceStep {

    /** A single event occurrence, optionally with a binding label (A, B, ...). Binding is null when no letter is given. */
    record EventStep(TypeId eventType, @Nullable BindingId binding) implements EventSequenceStep {}

    /** A logic circuit of event steps (all of / any of / exactly one of / at least N). */
    record Circuit(GroupKind kind, List<EventSequenceStep> members) implements EventSequenceStep {
        public Circuit { members = List.copyOf(members); }
    }

    /** A nested in-order sub-sequence. */
    record Nested(EventSequence inner) implements EventSequenceStep {}

    /** A repetition count over a single event type. */
    record Repetition(RepeatSpec repeat, TypeId eventType) implements EventSequenceStep {}

    /** An absence timeout: no event of this type within the given window. */
    record AbsenceTimeout(TypeId eventType, Duration window) implements EventSequenceStep {}
}
```

### 8.3 RepeatSpec

```java
// rule-language-api/api/tree/RepeatSpec.java
public sealed interface RepeatSpec {
    record AtLeast(int n) implements RepeatSpec {}
    record Range(int from, int to) implements RepeatSpec {}
    record Exactly(int n) implements RepeatSpec {}
    enum Optional implements RepeatSpec { INSTANCE }
}
```

### 8.4 ConditionItem extension

```java
// ConditionItem.java
public sealed interface ConditionItem {
    record Intro(Introduction introduction) implements ConditionItem {}
    record Line(Clause clause) implements ConditionItem {}
    record Nested(ConditionGroup group) implements ConditionItem {}
    record Sequence(EventSequence sequence) implements ConditionItem {}   // NEW
}
```

### 8.5 RuleParser changes

`RuleParser.buildConditionItem` gains a branch for `StructuralItem.Sequence`. It calls a new
`SequenceParser.parse(StructuralItem.Sequence, ModelDescriptor)` which:

1. Resolves each `SequenceStep.EventLine` text against the model's registered event clauses
   (via `TypeDescriptor.eventClauses()`). Emits a diagnostic if the event name is not found.
2. Parses the `within` string as a `Duration` (same parser used for window expressions).
3. Resolves `noEventBetween` and `forTheSame` against the model.
4. Recursively processes circuits and nested sequences.

Conditions on events (properties of matched events) go in ordinary `ConditionItem.Line` nodes
after the sequence item, as the schema specifies. `RuleParser` groups them by binding label.

---

## 6. DRL Compilation

### 8.1 SequenceCompiler

```java
// rule-language/SequenceCompiler.java
public final class SequenceCompiler {

    /**
     * Compile an EventSequence to DRL LHS patterns.
     * Returns List<String> — one DRL pattern line per step.
     * Uncompilable steps (Repetition, AbsenceTimeout) are omitted with a warning.
     */
    public List<String> compile(EventSequence seq, CompileContext ctx) { ... }
}
```

### 8.2 Compilation rules

**Two-step sequence (A then B within T):**
```drl
$a : EventA()
$b : EventB(this after[0ms, T] $a)
```

**Three-step chain (A → B → C within T):**
```drl
$a : EventA()
$b : EventB(this after $a)
$c : EventC(this after $b, this after[0ms, T] $a)
```
The `within` window is anchored to the first event and constrained only on the final step.

**Absence between (with no C in between):**
```drl
not EventC(this after $a, this before $b)
```
Emitted after both `$a` and `$b` patterns.

**Entity correlation (for the same account):**
Each step gets an equality guard on the correlation member:
```drl
$b : EventB(this after $a, account == $a.account)
```

**Any-of circuit at sequence level:**
```drl
$b : (EventX(this after $a) or EventY(this after $a))
```

**All-of circuit at sequence level:**
Each member is emitted as a separate pattern — all must match, any order,
each anchored to the previous named step.

**Uncompilable variants (Repetition, AbsenceTimeout):** emit a `RuleDiagnostic` with
reason `SEQUENCE_STEP_NOT_COMPILED` and omit the step. The rule is still emitted with
the remaining patterns.

### 8.3 Semantic decisions (documented)

| Question | Stage 1 answer |
|----------|---------------|
| Re-arming | No. Fires once per unique sequence start. |
| Contiguity | Non-strict. Intervening events are allowed unless `with no X in between` is used. |
| Window scope | `within` applies to the whole sequence (first event to last). |
| Entity correlation | `for the same X` adds equality guards; `the account` resolves to the correlated entity. |
| Event selection | The first matching event in the stream that starts a complete sequence. |

These are documented open semantics to be re-evaluated when the Drools sequencing feature lands.

---

## 7. Layered Definitions

### 8.1 Inline expansion

`DefinitionRegistry.expand(DefinitionId id, BindingId argument)` is extended to recursively
inline any definition references found in the conditions of the named definition.

A definition reference in a clause is a `Clause` whose shape matches a known definition adjective
(e.g. "is large" resolves to definition `large-order`). The expander substitutes the definition's
`ConditionGroup` in place of the reference clause, with the argument binding threaded through.

The existing `hasCycle()` guard is called before expansion; a cycle emits a
`RuleDiagnostic(CYCLIC_DEFINITION)` and halts expansion.

### 8.2 Evaluator support

`RuleEvaluator` already evaluates `ConditionGroup` trees recursively. Layered definitions
work automatically once `expand()` is called before evaluation: the evaluator sees the
fully-inlined condition tree and evaluates it from scratch. Withdrawal is therefore automatic —
a premise that becomes false withdraws its conclusion because nothing is cached.

### 8.3 DRL compilation

At DRL compile time, `DefinitionRegistry.expand()` is called for any rule clause that references
a definition. The expanded conditions are inlined into the rule's LHS. Deep chains inflate
the generated DRL; this is acceptable for stage 1.

DRL-level truth maintenance (live withdrawal in the running engine) is deferred to stage 2.

---

## 8. Tests

### 8.1 Sequence parsing

Unit tests in `OutlineParserTest` and `SequenceParserTest`:
- `in order:` with two event steps parses correctly
- Modifier lines (`within`, `with no ... in between`, `for the same ...`) are captured
- Nested `in order:` inside a step parses
- Repetition and absence-timeout steps parse to their structural forms
- Unknown event name in a step produces a diagnostic

### 8.2 DRL compilation

`SequenceCompilerTest`:
- Two-step sequence compiles to `after[0ms,T]`
- Three-step chain threads the window to the final step
- `with no X in between` emits a `not` pattern
- `for the same account` emits equality guards
- Uncompilable step produces `SEQUENCE_STEP_NOT_COMPILED` diagnostic

### 8.3 Corpus firing tests

End-to-end tests against hand-built event streams, covering the corpus examples that fall
within the approximation:

| Corpus example | Pattern | Expected behaviour |
|---|---|---|
| ESP-02 | RFID A → RFID B (same asset) | Fires when second reading arrives |
| ESP-03 | A → B → C (same id, within 1 hour) | Fires on C; misses if order wrong |
| ESP-06 | ERROR → ERROR within 10 seconds | Fires; does not fire if gap > 10s |
| ESP-08 | A → B with no further A | Fires; superseded by newer A |
| (AML variants from corpus) | Transfer → Alert within 30s | Fires; timeout via clock advance |

Each test uses a long-lived Drools session with `PseudoClock` for clock-advance tests.

### 8.4 Layered definition tests

- Definition D references definition E; E's conditions are expanded into D's LHS
- Cycle detection: circular reference produces `CYCLIC_DEFINITION` diagnostic
- Evaluator: changing E's conditions (by rebuilding the registry) changes D's evaluation result

---

## 9. Semantic decisions to document in research/decisions.md

The following open items from D17 are decided here and must be recorded:

| Item | Decision |
|---|---|
| Which events a match selects | First complete sequence match in stream order |
| Re-arming | No re-arming in approximation; to revisit with Drools sequencing feature |
| Contiguity | Non-strict (other events may appear between matched events) |
| Window scoping | `within` scopes the whole sequence, not individual steps |
| NAND / absence inside a window | `with no X in between` only (no generalised NAND) |

---

## 10. Out of Scope

- DRL compile rules for the Drools sequencing feature (deferred; D17)
- Stage 2 inference: truth maintenance against on-demand queries, persistence and expiry of
  conclusions, recursion, explanation chains (D17 open items; not designed)
- Rule chaining in stage 1 (the bar is that an authored rule matches and fires)
- `no <event> within <duration>` timeout step — DRL compilation deferred

---

## 11. References

- `docs/specs/issue-1015-nl-compositional-layer/research/decisions.md` — D16 (time/window), D17 (sequencing approximation)
- `docs/specs/issue-1015-nl-compositional-layer/research/exp3/schema-v2.1.md` — §Events and sequences
- `docs/specs/issue-1015-nl-compositional-layer/research/external-rule-corpus.md` — §ESP-01 through ESP-11
- `rule-language/src/main/java/io/casehub/rule/language/OutlineParser.java`
- `rule-language/src/main/java/io/casehub/rule/language/StructuralTree.java`
- `rule-language-api/src/main/java/io/casehub/rule/language/api/tree/ConditionItem.java`
- `rule-language-api/src/main/java/io/casehub/rule/language/api/tree/GroupKind.java`
- `rule-language/src/main/java/io/casehub/rule/language/DefinitionRegistry.java`
- `rule-language/src/main/java/io/casehub/rule/language/evaluation/RuleEvaluator.java`
- `docs/specs/issue-1023-rule-language-4of5-evaluator-boundary/2026-12-13-evaluator-boundary-design.md`
- casehubio/platform#1024 (issue)
- casehubio/platform#1015 (parent epic)
