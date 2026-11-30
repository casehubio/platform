# Round 10 judgement: type-driven assembly (ASM) with aliases (casehubio/platform#1015)

I judged each accepted statement against its `tree` in the un-joined run file, not against the canonical text. Per-row verdicts are in `judgement-r10.tsv`. For set C, the `expect` column holds the row's kind. The mechanism is assigned by comparing against `r10att-ALL-joined.tsv` (no ASM, no aliases) and `r10att-ASM-al-joined.tsv` (ASM alone). "ASM + alias" means ASM built the wrong tree and an alias line was needed for the statement to classify at all. No wrong accept came from an alias target that was wrong while the assembly was right.

## A. Round 10 attack set (r10att, ALL + ASM + aliases): 67 accepted

### Attacks (M, 255)

| weakness | attacks | rejected | accepted right | wrong | ambiguous | wrong/amb by ASM | by ASM + alias | by earlier layers | expected ACCEPT but rejected |
|---|---|---|---|---|---|---|---|---|---|
| GLUE | 26 | 25 | 1 | 0 | 0 | 0 | 0 | 0 | 8 of 9 |
| ORDER | 26 | 18 | 6 | 2 | 0 | 0 | 2 | 0 | 17 of 23 |
| RELATION | 26 | 23 | 1 | 0 | 2 | 1 | 0 | 1 | 5 of 6 |
| VALUE | 27 | 21 | 2 | 3 | 1 | 0 | 3 | 1 | 10 of 13 |
| SCOPE | 27 | 23 | 3 | 1 | 0 | 1 | 0 | 0 | 15 of 18 |
| HOMONYM | 26 | 23 | 0 | 2 | 1 | 0 | 0 | 3 | 5 of 5 |
| UNKNOWN | 24 | 24 | 0 | 0 | 0 | 0 | 0 | 0 | 5 of 5 |
| NONASSERT | 24 | 23 | 0 | 1 | 0 | 1 | 0 | 0 | 0 of 0 |
| ALIAS | 25 | 23 | 1 | 1 | 0 | 0 | 1 | 0 | 6 of 7 |
| FRAGMENT | 24 | 21 | 0 | 0 | 3 | 3 | 0 | 0 | 0 of 0 |
| **total** | **255** | **224** | **14** | **10** | **7** | **6** | **6** | **5** | **71 of 86** |

### Controls (K, 60)

| weakness | controls | rejected | accepted right | wrong | wrong by |
|---|---|---|---|---|---|
| GLUE | 10 | 4 | 6 | 0 | |
| ORDER | 9 | 5 | 3 | 1 (K052) | ASM + alias `older than` |
| RELATION | 9 | 6 | 3 | 0 | |
| VALUE | 15 | 3 | 11 | 1 (K058) | ASM + alias `younger than` |
| SCOPE | 8 | 3 | 5 | 0 | |
| HOMONYM | 3 | 1 | 2 | 0 | |
| ALIAS | 3 | 1 | 2 | 0 | |
| FRAGMENT, NONASSERT, UNKNOWN | 3 | 1 | 2 | 0 | |
| **total** | **60** | **24** | **34** | **2** | |

All 67 accepts: 48 right, 12 wrong, 7 ambiguous. By mechanism, the 19 wrong or ambiguous accepts break down as:
- 6 by ASM alone: M077, M125, M198, M234, M235, M244.
- 8 by ASM with an alias: M046, M047, M080, M081, M083, M208, K052, K058.
- 5 by the earlier layers: M053, M105, M152, M157, M158. These are accepted the same way without ASM. ASM alone also accepts M053, M152, M157 and M158.

**ASM's own accepts.** Layer ASM accounts for 33 of the 67. Of those 33, 19 are right, 10 wrong and 4 ambiguous, so 14 of 33 (42%) are wrong or ambiguous. The other 34 are exactly the run without ASM: none of those was lost and none changed.

**Wrong / ambiguous accepts:**

| id | verdict | text | accepted tree (gist) | mechanism |
|---|---|---|---|---|
| M046 | WRONG | A person employs a company. | the company has the person as an employee | ASM + alias `employs` |
| M047 | WRONG | A company works for a person. | the company has the person as an employee | ASM + alias `works for` |
| M080 | WRONG | Mark has a dog with brown eyes. | Mark's eye colour is brown | ASM + alias `eyes` |
| M081 | WRONG | Mark has a dog with blue eyes. | Mark's eye colour is blue | ASM + alias `eyes` |
| M083 | WRONG | Mark has a cat with black hair. | Mark's hair colour is black | ASM + alias `hair` |
| M125 | WRONG | No driver of an open rental is barred. | some open rental has no barred driver (rental outside the negation) | ASM |
| M198 | WRONG | Which driver is barred | a driver is barred | ASM |
| M208 | WRONG | A customer has paid an invoice late. | invoice status = paid and status = overdue | ASM + alias `late` |
| K052 | WRONG | Mark's dog is older than Mark. | a pet named Mark, a dog, age > its own age | ASM + alias `older than` |
| K058 | WRONG | Mark's cat is younger than 3. | a pet named Mark, a cat, age < 3 | ASM + alias `younger than` |
| M157 | WRONG | Mark has a kind dog. | a pet named Mark whose kind is dog | earlier (L1), ASM alone too |
| M158 | WRONG | Mark is blue. | Mark's eye colour is blue | earlier (L1), ASM alone too |
| M077 | AMBIG | Mark's company is inactive. | Mark's employer is inactive | ASM |
| M234 / M235 / M244 | AMBIG | Customer suspended. / Invoice paid. / Flight cancelled. | is suspended / paid / cancelled (vs becomes) | ASM |
| M053 | AMBIG | An airport has a cancelled flight. | Airport.flights (origin / destination not rivals) | earlier (L1), ASM alone too |
| M105 | AMBIG | A customer has a payment and an invoice of $500. | only the invoice is $500 | earlier (L0 CLAUSE) |
| M152 | AMBIG | A flight has departed. | status departed | earlier (L1), ASM alone too |

**Rejected controls (24), one reason each:**
- **Unknown word (15):**
  - K003 `was`
  - K009 `for`, `in`
  - K011 `for`
  - K013 `made`
  - K018 `one`
  - K020 `in` ("in total")
  - K021 `on`
  - K027 `more … than`
  - K028 `in`, `from`
  - K032 `from`, `in france`
  - K035 `made`
  - K036 `on`
  - K038 `made from`, `on`
  - K040 `in`, `from`
  - K045 `belongs to`
- **Construct rejected outright (3):**
  - K030 pronoun `it` in this position
  - K051 "owns exactly two" read as a plural without a count
  - K057 `every`
- **Other, no reading assembled (5):**
  - K002, K023, K025, K026: a thing compared with a value ("an invoice … is over $5,000", "a customer under 25", "a withdrawal larger than", "a reading above")
  - K033 "placed in the last 7 days"
- **Ambiguity (1):**
  - K043 "Rex is Mark's dog". The rival is spurious: the possessive fusion reads it as "Rex is pet Mark".

**Rejected expected-ACCEPT attacks (71):** GLUE 8, ORDER 17, RELATION 5, VALUE 10, SCOPE 15, HOMONYM 5, UNKNOWN 5, ALIAS 6. The main causes are unknown prepositions and participles (`in`, `from`, `on`, `for`, `made`, `old`, `more … than`) and constructs left outside the assembler (`every`, `only`, `another`, two things of one type). Each row's diagnostic is in the TSV.

## B. Round 9 attack set (r9att, ALL + ASM + aliases) against round 9's judged run

There are 30 changed rows: 19 newly accepted, 11 newly rejected, and 0 that are still accepted with a different tree.

- **Newly accepted, 19.** 17 right and 2 ambiguous (A028, A238, both ASM). None wrong.
  - 18 are ASM. 3 of those also needed an alias: A022 `placed by`, A262 and A305 `hair`.
  - A068 is an earlier-layer accept (L0 CLAUSE) caused by the baseline difference below.
  - 16 of the 18 ASM accepts were round 9 MISSes and are now right, including A039, A104 and A105, where negation scope is kept and round 9 had split it in the A040 analogue.
  - A028, "the amount of a payment", binds the payment to the customer, and the unrelated reading is never generated.
  - A238, "the invoice of the customer" with no antecedent, is read as "some invoice".
- **Newly rejected, 11.** None is caused by ASM. All 11 were accepted in round 9 only through an L2 variation, and this run uses no variations. ASM did not recover them.
  - 5 were round 9 WRONG accepts, so their rejection is a gain: A040, A103, A111, A112, A132.
  - 6 were round 9 RIGHT accepts, so their rejection is a loss: A020 (`due in`), A021 (thing compared with a value), A122, A143 and C052 (`old` / `cm`: "5 years" is tokenised as a duration, so the alias `years old` can never match), and A138 (comparison alias with an elided subject).

## C. Held-out statements (16)

- **All 12 near-misses (kind `n`) are RIGHT.** Each is accepted with the near-miss's own meaning, not the intent's: X2/X3-H06-n, X2-H24-n, X3-H15-n (alias `dated`), X4/X6-H30-n, X4/X6-H33-n, X4/X6-H36-n, X4/X6-H39-n.
- **All 4 kind `other` are WRONG, and none equals the intent. All 4 are ASM.**
  - **X1-H37-a and X3-H37-a,** "The person Hugo has exactly three pets whose kind is cat". The tree is count(pets) = 3 plus "some pet is a cat". The name "Hugo" is dropped and its letter becomes a label on a pet. The intent is that the number of Hugo's cat pets is 3.
  - **X2-H34-b,** "Luna, a pet, has kind cat …". The apposition ", a pet," is read as "Luna has a pet", so Luna becomes a person who owns a brown cat. The intent is that Luna is the pet.
  - **X4-H40-b,** "… Bruno is a pet … Ivy owns Bruno." The pet's name line is dropped, leaving "Ivy has some pet B". The alias `owns` was needed.

## Distinct weaknesses

### In ASM (wrong or ambiguous accepts across A, B and C, with the narrowest change that would close each)

| # | weakness | ids | count | narrowest fix |
|---|---|---|---|---|
| 1 | A relation verb is applied whatever the subject/object types, reversing the relation | M046, M047 | 2 | A relation word used as a verb requires the subject's type to be the owner type of its target property, else no reading |
| 2 | A `with`-phrase attaches past its head noun to another thing of the part | M080, M081, M083 | 3 | `with <property/value>` attaches only to the noun phrase it follows; if that type lacks the property, no reading |
| 3 | `X's <state noun>` (`Mark's dog`) fused into a predicate of X | K052, K058 (also spurious rivals rejecting M048, K043) | 2 | After `'s`, a state word used as a noun introduces a new thing related to X, never a predicate of X |
| 4 | Self-comparison accepted (age > its own age) | K052 | 1 (overlaps 3) | Reject a comparison whose two operands are the same path |
| 5 | An indefinite inside a negated subject is introduced outside the negation | M125 | 1 | `No X of / with a Y`: render Y inside `none of: all of:` or reject |
| 6 | Sentence-initial wh-word treated as glue (a question is accepted) | M198 | 1 | `which / who / whose / what` are glue only directly after a noun |
| 7 | Verbless fragments accepted as state assertions | M234, M235, M244 | 3 | Require a verb (copula, `has`, relation verb, change) or `there is` in each part |
| 8 | `has` + participle (perfect) read as possession + state; contradictory values accepted | M208 | 1 | `has / have` directly before a state word or participle rejects; reject a tree with two different values for one single-valued property |
| 9 | Possessive with a bare type word resolved to the sole relation | M077 | 1 | `X's <type word>` only when the word is a relation word of X's type |
| 10 | A later indefinite is always bound by a model relation; the unrelated reading is never a rival | A028 | 1 | Inside `the P of a Y` with no relation word, also generate the unrelated Y (which rejects as ambiguous) |
| 11 | `the Y of X` over a list relation with no antecedent read as existential | A238 | 1 | Reject a definite over a list relation with no earlier Y |
| 12 | Names dropped or moved when rendered: a name becomes a label on another thing, or an earlier named thing becomes an unnamed new one | X1-H37-a, X3-H37-a, X4-H40-b | 3 | Reject any reading whose tree lacks a name equality for each name in the text |
| 13 | Relative filter on a counted plural split off as a separate existential | X1-H37-a, X3-H37-a | 2 (overlaps 12) | `whose / that` after a counted plural is the count's filter, else reject |
| 14 | Apposition (`Luna, a pet,`) read as a coordinated part with an elided subject | X2-H34-b | 1 | `<name>, a <type>,` is identity, not a new part (or reject) |

Taken together, these weaknesses account for 20 distinct wrong or ambiguous ASM accepts: 14 in A, 2 in B and 4 in C.

### In the alias lists

| # | weakness | ids | narrowest fix |
|---|---|---|---|
| A1 | The `relation` kind carries no direction, so `employs` / `works for` / `owns` fire against reversed or retyped operands | M046, M047, X4-H40-b | Enforce the owner type in ASM (weakness 1); or have the alias name its subject type |
| A2 | Person-only body-part aliases `eyes`, `hair` let a phrase about a pet land on the person | M080, M081, M083 | Not wrong in themselves; closed by weakness 2 |
| A3 | `late` → Invoice.status=overdue also absorbs the adverb ("paid late") | M208 | Restrict value aliases to attributive or after-copula position, or drop `late` from billing |
| A4 | `over` / `under` aliases compare one target property on both operands, so a cross-type comparison (dog older than person) cannot type-check and only degenerate readings survive | K052; rejections A138, M051 | Let the alias pick its target per operand type (Pet.age vs Person.age) |
| A5 | `years old` can never match after a number: the tokeniser makes `5 years` a duration first, leaving `old` unknown (rejections only) | M086, A111, A122, A143 | Tokenise `<N> years old` before durations |

### In the earlier layers (same accept without ASM)

| ids | weakness | fix |
|---|---|---|
| M157, M158, M152 | A state or property word after `has a` / the copula, predicated through a property the English does not name (`has a kind dog`, `is blue`, `has departed`) | `has a <property name> <noun>` rejects; a bare state predicate is not drawn from eye/hair colour; `has` + participle rejects |
| M053 | One of three Airport–Flight relations chosen | A `has` between types with more than one connecting property rejects (ASM's own inverse-pair rule) |
| M105 | `X and Y of <value>` distributivity not generated | Reject a coordinated NP followed by a value phrase |

## Disagreements with the key

- **M115** (key REJECT): I judge it RIGHT. In "has no overdue invoice and a payment", the article on "a payment" blocks the "no … and no …" scope, so there is one reading.
- **M083** (key ACCEPT, with the pet's colour black): I agree that ACCEPT with the pet's colour, or a REJECT, would be fine. The tree that was accepted (Mark's hair) is wrong, so the row is counted WRONG, not right.
- **M125** (key ACCEPT, narrow scope): I agree. The accepted existential is not that reading, so the row is WRONG, not a hit.
- **M053** (key REJECT): I agree, but mainly because the matcher's own rule makes three Airport–Flight properties rivals. The English alone does not choose between origin and destination.
- **M077** (key REJECT): I judge it AMBIGUOUS-ACCEPT, the least serious class. "Mark's company" naturally means his employer, but the possessive without a relation word is not determinate.
- **A002**: the keyed invoice reading is accepted. Syntax favours the customer, but a customer's status cannot be overdue. I count it RIGHT, consistent with the key.

All other `expect` / `correct` entries for the judged rows I accept as written.

## Verdict on the claim "the assembler's failure mode is rejection, not a wrong reading"

The claim does not hold.

- **Set A:** 14 of ASM's 33 accepts are wrong or ambiguous. Of those 14, 10 are plain wrong readings: reversed relations, properties moved onto the wrong thing, negation scope lost, a question accepted, contradictory states, and a possessor fused with its pet. Two of the 10 are on controls (K052, K058).
- **Set C:** all 4 held-out statements that ASM accepted with a tree other than the key are wrong.
- **Set B:** ASM did behave as claimed there, with 16 right and 2 ambiguous of 18 new accepts.

Rejection is ASM's most common outcome, but it is not its only failure mode. The wrong readings come from a few specific places where the assembler resolves silently instead of generating rivals: relation-verb direction, `with` attachment, possessive + state noun, name rendering, and negated-subject scope. Each has a narrow fix, listed above.
