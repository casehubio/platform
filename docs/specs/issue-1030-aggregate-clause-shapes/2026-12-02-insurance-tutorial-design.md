# Insurance Claims Tutorial — Design Spec

**Issue:** casehubio/platform#1030 (follow-up)
**Branch:** issue-1015-nl-compositional-layer
**Date:** 2026-12-02

## Summary

A self-contained tutorial test class demonstrating end-to-end NLP rule
authoring for insurance claims. Domain model → natural language rules →
ClauseChecker acceptance → DRL compilation → Drools execution with
business-outcome assertions.

Lives in `rule-language-drl/src/test/` alongside existing DRL tests.
Compiled and run with `mvn test`.

## Domain Model

Four entities, all with 1-hop relations from the root type (Policyholder).

### Policyholder (root)

```java
public class Policyholder {
    String name;
    int riskScore;
    List<Policy> policies;
    List<Claim> claims;
    List<Coverage> coverages;
}
```

### Policy

```java
public class Policy {
    BigDecimal premium;
    LocalDate expiryDate;
    PolicyStatus status;  // ACTIVE, EXPIRED, CANCELLED
}
```

### Claim

```java
public class Claim {
    BigDecimal amount;
    LocalDate filingDate;
    ClaimStatus status;  // OPEN, APPROVED, DENIED, UNDER_REVIEW
}
```

### Coverage

```java
public class Coverage {
    CoverageType type;  // LIABILITY, COLLISION, COMPREHENSIVE, MEDICAL
    BigDecimal limit;
    BigDecimal deductible;
}
```

### Relations

| From | To | Java accessor | Relation word |
|---|---|---|---|
| Policyholder | Policy | `getPolicies()` | "policies" |
| Policyholder | Claim | `getClaims()` | "claims" |
| Policyholder | Coverage | `getCoverages()` | "coverages" |

## Rules

Five rules covering five clause kinds. Each rule maps to a business
decision an insurance domain expert would recognise.

### Rule 1: Suspicious claimant (COUNT aggregate)

```
Rule: flag suspicious claimant
When all of the following hold:
- the number of denied claims of the policyholder is over 3
then:
- flag-suspicious
```

**Business meaning:** A claimant with repeated denied claims warrants
investigation for potential fraud.

### Rule 2: High-value claim review (HIGHEST aggregate)

```
Rule: high value claim review
When all of the following hold:
- the highest claim amount of the policyholder is over $50,000
then:
- require-manual-review
```

**Business meaning:** Claims above $50k cannot be auto-adjudicated —
senior adjuster must review.

### Rule 3: Expired policy (possession + enum filter)

```
Rule: expired policy alert
When all of the following hold:
- the policyholder has an expired policy
then:
- block-new-claims
```

**Business meaning:** No new claims accepted on expired policies.

### Rule 4: Under-insured (SUM aggregate)

```
Rule: under insured warning
When all of the following hold:
- the sum of the coverage limit of the policyholder is under $100,000
then:
- coverage-gap-warning
```

**Business meaning:** Policyholder's total coverage is below the
recommended minimum — flag for coverage review.

### Rule 5: Risk score escalation (simple comparison)

```
Rule: risk score escalation
When all of the following hold:
- the risk score is over 800
then:
- escalate-to-senior
```

**Business meaning:** High-risk policyholders are routed to the senior
underwriting team.

## Test Structure

One test class: `InsuranceRulesTutorialTest` in package
`io.casehub.rule.language.tutorial`. Model classes in
`io.casehub.rule.language.tutorial.model`.

### Test methods (8, in reading order)

**Setup and checking:**

1. `buildModelAndChecker` — `ReflectionModelProvider.build()` →
   `ClauseChecker.forModel()`. Assert the checker is built, model has
   the expected types.

2. `checkClausesAreAccepted` — Each rule's condition string checked
   individually via `checker.check()`. Assert `Accepted` for each. This
   is the reader's first "it works" moment — their natural language is
   understood by the machine.

3. `compileRulesToDrl` — Full rules through `RuleParser` →
   `DrlCompiler.compile()`. Assert the DRL text contains `accumulate`
   for aggregate rules. Print the DRL so the reader sees what their
   English becomes.

**Business-outcome assertions (positive + negative each):**

4. `suspiciousClaimantIsFlagged` — Insert policyholder with 5 denied
   claims → assert "flag-suspicious" triggered. Insert policyholder with
   2 denied claims → assert NOT triggered.

5. `highValueClaimRequiresReview` — Insert policyholder with a $75k
   claim → assert "require-manual-review". Insert with $30k max → assert
   NOT triggered.

6. `expiredPolicyBlocksClaims` — Insert policyholder with an expired
   policy → assert "block-new-claims". Insert with all active → assert
   NOT triggered.

7. `underInsuredWarning` — Insert policyholder with $50k total coverage
   → assert "coverage-gap-warning". Insert with $200k → assert NOT
   triggered.

8. `riskScoreEscalation` — Insert policyholder with score 900 → assert
   "escalate-to-senior". Insert with score 600 → assert NOT triggered.

### Assertion pattern

```java
// Business outcome: Alice has 5 denied claims → flagged for investigation
kieSession.insert(alice);
kieSession.fireAllRules();
assertTrue(actions.contains("flag-suspicious"),
    "Policyholder with 5 denied claims should be flagged for investigation");

// Business outcome: Bob has 2 denied claims → NOT flagged
kieSession.insert(bob);
kieSession.fireAllRules();
assertFalse(actions.contains("flag-suspicious"),
    "Policyholder with only 2 denied claims should not be flagged");
```

Actions captured via a Drools `Channel` registered as `"actions"`.
Each `kieSession` is fresh per assertion to avoid cross-contamination.

### Comments as tutorial

Every test method opens with a block comment explaining:
- What this step demonstrates
- Why it matters in the insurance domain
- What the reader should notice in the output

The class-level Javadoc explains the full pipeline and reading order.

## Files

| File | Purpose |
|---|---|
| `tutorial/model/Policyholder.java` | Root entity |
| `tutorial/model/Policy.java` | Policy entity |
| `tutorial/model/PolicyStatus.java` | Enum: ACTIVE, EXPIRED, CANCELLED |
| `tutorial/model/Claim.java` | Claim entity |
| `tutorial/model/ClaimStatus.java` | Enum: OPEN, APPROVED, DENIED, UNDER_REVIEW |
| `tutorial/model/Coverage.java` | Coverage entity |
| `tutorial/model/CoverageType.java` | Enum: LIABILITY, COLLISION, COMPREHENSIVE, MEDICAL |
| `tutorial/InsuranceRulesTutorialTest.java` | Tutorial test class |

All under `rule-language-drl/src/test/java/io/casehub/rule/language/`.

## Scope Boundary

- One domain only (insurance). Further domains (healthcare, supply chain) follow the same pattern once this one is proven.
- No SchemaGenerator integration — the tutorial shows the checker and compiler, not the LLM authoring loop.
- No REST/service wiring — "deploy as a service" is a future tutorial concern, not this one.

## References

- `rule-language-drl/src/test/.../testmodel/` — existing billing model pattern
- `rule-language-drl/src/test/.../DrlIntegrationTest.java` — existing KieBase compilation pattern
- `rule-language/.../ClauseCheckerTest.java` — clause checking pattern
- D1–D5 in `wksp/specs/issue-1030-aggregate-clause-shapes/tutorial/decisions.md`
