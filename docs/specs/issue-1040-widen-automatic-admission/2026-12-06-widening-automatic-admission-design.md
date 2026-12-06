# Widening automatic admission — seven further checks from round 8

**Issue:** casehubio/platform#1040
**Decisions:** `wksp/specs/issue-1040-widen-automatic-admission/decisions.md` (D1–D11)
**Date:** 2026-12-06

## 1. Goal

Implement the seven additional admission checks proposed in the round 8 adversarial probe (experiments-round8.md, adversarial-report.md). Re-attack on a new blind set to verify they close the documented weaknesses (W1–W8). The outcome determines whether automatic admission can be widened beyond exact-statement entries to include variations that generalise (aliases, patterns with slots).

Currently (D11): exact-statement entries are admitted automatically; anything that generalises requires review. This issue is not a precondition of #1022 — it is exploratory work on whether the admission default for generalising material can change.

## 2. What the checks catch

| Check | Weakness | Wrong accepts in round 8 |
|-------|----------|-------------------------|
| (g) Literal preservation | W1 dropped noun, W2/W8 dropped property word | 11 |
| (h) Type substitution probe | W1 wrong relation for other types, W5 owns→employer | 5 |
| (i) No invented words | W3 fixed pronoun | 5 + 3 ambiguous |
| (j) Thing-count preservation | W6 belongs→kind collapse | 5 |
| (k) Additional mutations | W4 thing in date slot, W7 `for` vs `in` | 6 |
| Critical-word ASPECT | W7 `for` before duration | 4 |
| Date slot tightening | W4 indefinite thing in date slot | 2 |

Total: 36 wrong accepts and 3 ambiguous accepts from 316 attack statements. Some weaknesses are caught by multiple checks (defense-in-depth).

## 3. Architecture

### 3.1 New types in rule-language-api

A `Variation` record that captures the parsed structure of a variation:

```
Variation(
    String id,
    String scope,                          // model name or "*"
    String shapeId,                        // references ClauseShapes
    List<PatternElement> pattern,          // literals, slots, alternatives, optionals, verb forms
    Map<String, BindingTemplate> bindings, // role → template
    String origin,                         // origin sentence (nullable for seeds)
    List<SlotDefinition> slots             // slot name, type
)
```

Sealed `PatternElement` hierarchy:
- `Literal(String word)` — one normalised token
- `Slot(String name, SlotType type)` — typed placeholder
- `Alternative(List<List<String>> options)` — `(a|b c)`
- `Optional(List<String> words)` — `[x y]`
- `VerbForm(String base)` — `~verb`

`SlotType` enum: `ANY, THING, PROPERTY, DATE, VALUE, NUMBER, MONEY, DURATION, TEXT, STATE, NAME`

`BindingTemplate(List<TemplateElement> elements)` where `TemplateElement` is:
- `SlotRef(String name)` — `<name>`
- `FixedWord(String word)` — literal word in the template
- `Possessive` — `'s`

### 3.2 VariationParser in rule-language

Parses the text format (variation-format.md) into a `Variation` record. The parser is not novel — it implements the documented format. It lives in `rule-language` because it needs the `Lexicon` for slot-type validation (check a).

### 3.3 AdmissionCheckPipeline in rule-language

```java
public final class AdmissionCheckPipeline {
    public AdmissionCheckResult check(
            Variation variation,
            ModelDescriptor model,
            Lexicon lexicon,
            ClauseChecker checker) { ... }
}
```

Returns `AdmissionCheckResult`:
- `Admitted` — all checks passed
- `Refused(String checkId, String reason)` — first failing check with diagnostic

Checks run in order, short-circuit on first failure:

1. **LiteralPreservationCheck (g)** — static. For each literal word in the pattern that is a model lexicon word (type word, property word, relation word), verify it appears in a binding template, or names the type of the property the origin's tree uses.

2. **NoInventedWordsCheck (i)** — static. Scan binding templates for pronouns, possessives, and articles. Each must also appear in the variation's pattern text. Fixed property words (e.g. `age` from `years old`) are allowed.

3. **ThingCountCheck (j)** — semi-static. Count `thing`/`owner`/`name` slots in the pattern. Run the origin through the checker to obtain its tree, then verify the tree contains at least that many distinct things (by `TypeId`). Requires a checker run but no substitution or mutation.

4. **TypeSubstitutionProbe (h)** — dynamic. For each `thing` filler in the origin, replace it with an article + each other type name from the model. Run each substituted origin through the checker. Each result must be rejected, or must use the same relation names as the origin's tree.

5. **ExtendedMutationProbe (k)** — dynamic. Extends the existing mutation probe (check e) with three new mutation types:
   - `the X` → `a X` in date/thing slot fillers
   - `in` → `for` before durations
   - Prepend an introduction of the same type to the origin

### 3.4 Matcher changes (Category C)

**Critical-word ASPECT class (D9):** Add `ASPECT` to the critical-word classification. `for` before a duration unit (`days`, `weeks`, `months`, `years`, `hours`, `minutes`) is classified as ASPECT. This applies at the critical-word check level (check b) — a variation that includes `for` before a duration must have ASPECT in its critical-word class set, matching one registered wording of the shape. The runtime guard also prevents a slot from capturing `for` when it precedes a duration.

**Date slot tightening (D10):** In the slot-type validation logic, a `date` slot filler must end in a date/time property phrase from the model lexicon, or be a definite thing (`the` + type word). An indefinite thing (`a payment`) is no longer accepted. This is a validation rule on the `SlotType.DATE` type, enforced by `VariationParser` during parsing and by any future variation matching at match time. It does not change `StatementMatcher` or the existing tiers.

### 3.5 Re-attack harness

A test harness that:
1. Loads the round 8 model, seed variations, and learned variations
2. Runs the admission checks on all loaded variations — reports which are now refused by the new checks
3. Accepts a fresh attack set (TSV: id, statement, expected_variation, expected_result)
4. Runs each attack through the matcher with admitted variations
5. Reports: safe-rejected, safe-accepted-right, wrong-accept, ambiguous-accepted
6. Compares with round 8 baselines

The harness runs as a JUnit test gated by `@EnabledIfEnvironmentVariable` — the attack set must be generated by a blind adversary before the test can run.

## 4. Module placement

| Artifact | Module | New/Modified |
|----------|--------|-------------|
| `Variation`, `PatternElement`, `SlotType`, `BindingTemplate` | `rule-language-api` | New |
| `AdmissionCheckResult` | `rule-language-api` | New |
| `VariationParser` | `rule-language` | New |
| `AdmissionCheckPipeline` | `rule-language` | New |
| `LiteralPreservationCheck` | `rule-language` | New |
| `NoInventedWordsCheck` | `rule-language` | New |
| `ThingCountCheck` | `rule-language` | New |
| `TypeSubstitutionProbe` | `rule-language` | New |
| `ExtendedMutationProbe` | `rule-language` | New |
| Critical-word ASPECT class | `rule-language` | Modified (ClauseShapes or critical-word table) |
| Date slot tightening | `rule-language` | Modified (slot-type validation) |
| Re-attack harness | `rule-language` test | New |

## 5. Testing strategy

Each check gets its own test class with cases derived from the round 8 adversarial report:

- **LiteralPreservationCheck:** Test with LB-L004-1 (dropped "passenger" → refused), LB-L233-1 (dropped "status" → refused), LC-L096-1 ("company" names the type → kept).
- **NoInventedWordsCheck:** Test with LC-L333-1 (invented "his" → refused), LB-L058-1 (text "a", rendering "the" → refused).
- **ThingCountCheck:** Test with S-has.belongs.p (two slots, one pet → refused). Test that all 28 learned variations pass (none failed this in round 8).
- **TypeSubstitutionProbe:** Test with LB-L004-1 (rental gives `renter`, not `passengers` → refused), S-has.owns2.p (`a dog` gives pets, `a company` gives employer → refused). Test with LA-L169-1 (substitutions change type but use the named relation → kept).
- **ExtendedMutationProbe:** Test with LA-L232-1 (`the payment` → `a payment` → meaning changes → refused). Test `in` → `for` before durations. Test prepended introduction.
- **ASPECT class:** Test that `for 30 days` is classified as ASPECT for HAD shapes. Test that `for` without a following duration is not classified.
- **Date slot:** Test that `a payment` is refused, `the payment` is accepted, `the customer's last payment date` is accepted.

Integration test: load the full round 8 variation set, run all checks, verify that the 15 known-unsafe variations (5 learned + 10 seed) are refused and the safe ones are kept.

## 6. What this does NOT include

- Integration of variation matching into `StatementMatcher` — that is #1022's concern
- Rebuilding the full admission pipeline (checks a-f) in production code — only the new checks (g-k plus Category C)
- Changes to `template-registry` to call the new checks — the SPI is provided, integration is a follow-up
- Actually changing the admission default (D11) — that requires the re-attack to pass

## 7. Success criteria

1. All seven checks implemented with tests
2. The 15 known-unsafe variations from round 8 are refused by at least one new check
3. No safe variation from round 8 is wrongly refused (zero over-refusal on the existing corpus)
4. Re-attack on a fresh blind set shows zero wrong accepts through the remaining admitted variations
5. Category C changes (ASPECT class, date slot) pass the existing 253+ tests with no regressions

## References

- `wksp/specs/issue-1015-nl-compositional-layer/explorations/experiments-round8.md` — round 8 experiments
- `wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/runtime/adversarial/adversarial-report.md` — adversarial probe, all seven checks specified
- `wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/runtime/variation-format.md` — variation syntax, checks a-f, critical-word classes
- `wksp/specs/issue-1015-nl-compositional-layer/decisions.md` D11 — admission strategy
- `rule-language-api/src/main/java/io/casehub/rule/language/api/ExactStatementEntry.java` — current admission type
- `rule-language/src/main/java/io/casehub/rule/language/matching/StatementMatcher.java` — current matcher
- `rule-language/src/main/java/io/casehub/rule/language/verification/VerificationPipeline.java` — existing verification checks
