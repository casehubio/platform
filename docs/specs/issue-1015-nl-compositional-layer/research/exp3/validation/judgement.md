# Experiment 3 validation — judgement

Judge's scoring of `out-haiku.md`, `out-sonnet.md`, `out-opus.md` against `key.md` for the 150 items of `set.md`. Verdict counts, agreement policies and checker results are computed by script from the files; reading coverage, normalisation fidelity and key corrections are my judgement from reading every item.

## 0. Method and limits

- Verdicts parsed mechanically. Each validator answered all 150 items.
- Normalisation fidelity judged by reading each CLEAR output against the key's stated meaning, and cross-checked against the checker's parsed tree for a sample.
- **Checker was run on every CLEAR output of every validator (223 sections), including people items.** The named JUnit entry point (`Experiment1015dTest#report` with `-Dexp.input`) does not exist in the test class (methods are `all`, `schemaV21`, `matcherApi`, all over hard-coded files). No Java in the repo was modified. Instead a 50-line runner class was compiled outside the repo (scratchpad) against `template-registry-nlp-svo/target/test-classes` and called `Model.load` + `Checker.check(text, model, v21=true)` per section with a fresh model each time. `Model.load` reads `model-people.md` without change, so people items were checked too. Inputs: `checker-in-<model>.md`; reports: `checker-report-<model>.md`.
- Condition-only answers were wrapped as `Rule: t` / `When all of the following hold:` / lines / `then:` / one action on the first thing introduced.
- The key's own 80 canonical texts were also run: 78 ACCEPTED, 2 REJECTED (items 25 and 33).
- The checker says a text is well-formed and shows how it binds. It does not say the text means what the prose meant; that part is reading.
- One run per validator; no repeat runs, so nothing here measures run-to-run variance.

## 1. Verdict scoring (key as written)

| | haiku | sonnet | opus |
|---|---|---|---|
| Ambiguous items (55): flagged AMBIGUOUS | 44 (80%) | 45 (82%) | 53 (96%) |
| ... of those, readings cover the key's distinction | 40 | 43 | 52 |
| ... flagged for a different reason (key's distinction not raised) | 4 [54, 78, 130, 136] | 2 [54, 96] | 1 [54] |
| **called CLEAR — missed ambiguity** | **7** [4, 49, 75, 119, 121, 124, 150] | **7** [4, 5, 35, 41, 75, 119, 121] | **2** [5, 121] |
| called NOT-EXPRESSIBLE | 4 [90, 93, 109, 149] | 3 [90, 137, 149] | 0  |
| Unambiguous expressible (80): CLEAR | 63 | 65 | 79 |
| falsely AMBIGUOUS | 4 [10, 37, 69, 84] | 4 [37, 69, 145, 148] | 1 [145] |
| NOT-EXPRESSIBLE because fact statement (schema gap) | 13 | 11 | 0 |
| NOT-EXPRESSIBLE for another reason (validator error) | 0 | 0 | 0 |
| Normalisation of CLEAR∩unambiguous: faithful | 61 | 62 | 79 |
| minor | 0 | 1 | 0 |
| changed meaning | 0 | 0 | 0 |
| invalid form | 2 | 2 | 0 |
| Not-expressible (15): correctly declined | 15 | 15 | 15 |
| normalised by inventing syntax / dropping the hard part | 0 | 0 | 0 |

Confusion matrices (key class × verdict):

**haiku**

| key class | AMBIGUOUS | CLEAR | NOT-EXPRESSIBLE |
|---|---|---|---|
| AMBIGUOUS | 40 | 7 | 4 |
| AMBIGUOUS-UNDERSPECIFIED | 4 | 0 | 0 |
| UNAMBIGUOUS-NEEDS-NORMALISING | 1 | 39 | 9 |
| UNAMBIGUOUS-MODEL-RESOLVED | 3 | 9 | 4 |
| CONTROL | 0 | 15 | 0 |
| NOT-EXPRESSIBLE | 0 | 0 | 15 |

**sonnet**

| key class | AMBIGUOUS | CLEAR | NOT-EXPRESSIBLE |
|---|---|---|---|
| AMBIGUOUS | 41 | 7 | 3 |
| AMBIGUOUS-UNDERSPECIFIED | 4 | 0 | 0 |
| UNAMBIGUOUS-NEEDS-NORMALISING | 0 | 41 | 8 |
| UNAMBIGUOUS-MODEL-RESOLVED | 4 | 9 | 3 |
| CONTROL | 0 | 15 | 0 |
| NOT-EXPRESSIBLE | 0 | 0 | 15 |

**opus**

| key class | AMBIGUOUS | CLEAR | NOT-EXPRESSIBLE |
|---|---|---|---|
| AMBIGUOUS | 49 | 2 | 0 |
| AMBIGUOUS-UNDERSPECIFIED | 4 | 0 | 0 |
| UNAMBIGUOUS-NEEDS-NORMALISING | 0 | 49 | 0 |
| UNAMBIGUOUS-MODEL-RESOLVED | 1 | 15 | 0 |
| CONTROL | 0 | 15 | 0 |
| NOT-EXPRESSIBLE | 0 | 0 | 15 |

### 1.1 Every missed ambiguity, with the reading silently chosen

| # | cause | text | validator | reading chosen |
|---|---|---|---|---|
| 4 | boundary-inclusive-exclusive | Report customers with up to 2 rentals. | haiku | R1: at most 2, customers with no rentals included |
| 4 | boundary-inclusive-exclusive | Report customers with up to 2 rentals. | sonnet | R1: at most 2, customers with no rentals included |
| 5 | boundary-inclusive-exclusive | Notify a person about their pet if the pet is aged between 5 and 10. | sonnet | `is between 5 and 10` (inclusivity left to the schema, which does not state it) |
| 5 | boundary-inclusive-exclusive | Notify a person about their pet if the pet is aged between 5 and 10. | opus | `is between 5 and 10` (inclusivity left to the schema, which does not state it) |
| 35 | attachment | Report customers with accounts whose balance is over their credit limit. | sonnet | R1: the account's balance over the customer's credit limit |
| 41 | and-or-scope | Notify a person about their pet if the pet is a dog or a cat and older than 12. | sonnet | R1: (dog or cat) AND age over 12 |
| 49 | elliptical-conjunction | Report open rentals and trips ending in the next 3 days. | haiku | R2: all open rentals, plus trips ending in the next 3 days |
| 75 | plural-distributive-vs-collective | If a customer's coupons are worth more than $200, alert customer service about the customer. | haiku | R1: sum of coupon amounts over $200 |
| 75 | plural-distributive-vs-collective | If a customer's coupons are worth more than $200, alert customer service about the customer. | sonnet | R1: sum of coupon amounts over $200 |
| 119 | attachment | Flag for review the employees of companies that are inactive. | haiku | R1: every employee of an inactive company |
| 119 | attachment | Flag for review the employees of companies that are inactive. | sonnet | R1: every employee of an inactive company |
| 121 | negation-scope | Flag a person for review if they are not active and employed by an active company. | haiku | R1: person not active AND employer active |
| 121 | negation-scope | Flag a person for review if they are not active and employed by an active company. | sonnet | R1: person not active AND employer active |
| 121 | negation-scope | Flag a person for review if they are not active and employed by an active company. | opus | R1: person inactive AND employer active |
| 124 | the-same | Report a rental if the car was not returned to the same branch. | haiku | R1: return branch is not the pickup branch |
| 150 | elliptical-conjunction | Flag inactive people and companies for review. | haiku | R1: inactive people and inactive companies |

### 1.2 Missed ambiguities by cause (primary cause; denominator = primary items of that cause in the set)

| cause | items | haiku | sonnet | opus | missed by all three |
|---|---|---|---|---|---|
| and-or-scope | 4 | 0 | 1 [41] | 0 |  |
| attachment | 3 | 1 [119] | 2 [35, 119] | 0 |  |
| bare-value-two-properties | 3 | 0 | 0 | 0 |  |
| boundary-inclusive-exclusive | 4 | 1 [4] | 2 [4, 5] | 1 [5] |  |
| comparative-ellipsis | 4 | 0 | 0 | 0 |  |
| elliptical-conjunction | 4 | 2 [49, 150] | 0 | 0 |  |
| list-scope | 4 | 0 | 0 | 0 |  |
| name-two-types | 4 | 0 | 0 | 0 |  |
| negation-scope | 4 | 1 [121] | 1 [121] | 1 [121] | [121] |
| plural-distributive-vs-collective | 2 | 1 [75] | 1 [75] | 0 |  |
| pronoun-two-referents | 3 | 0 | 0 | 0 |  |
| quantifier-scope | 2 | 0 | 0 | 0 |  |
| respectively | 4 | 0 | 0 | 0 |  |
| the-same | 4 | 1 [124] | 0 | 0 |  |
| time-anchoring | 2 | 0 | 0 | 0 |  |
| vague-term | 4 | 0 | 0 | 0 |  |

Causes never missed by any validator: bare-value-two-properties, comparative-ellipsis, list-scope, name-two-types, pronoun-two-referents, quantifier-scope, respectively, time-anchoring, vague-term. But see 1.3: three of those were flagged by one validator for an unrelated reason, so the right question would not have been asked.

### 1.3 Flagged, but not for the key's reason

| # | validator | what was listed instead |
|---|---|---|
| 54 | haiku | readings split on what `not paid` covers (pending+overdue vs overdue); key's negation-scope R2 not listed |
| 78 | haiku | readings split on vacuous truth (no invoices); both readings take all>not, the key's not>all reading is not listed |
| 130 | haiku | readings split on paid/unpaid and on `once`; both use `more than 30 days`, the key's day-30 boundary is not raised |
| 136 | haiku | readings are the types of Rex and Whiskers; respectively-vs-each is not raised |
| 54 | sonnet | at least 2 / exactly 2 / overdue only; key's negation-scope R2 not listed |
| 96 | sonnet | all three readings are about what `later` means; the key's each-on-some vs all-on-one scope split is not raised |
| 54 | opus | at least 2 / exactly 2 / overdue only; key's negation-scope R2 not listed (key itself calls R2 weak) |

An AMBIGUOUS verdict stops the rule and triggers a question, so these are not dangerous in the way a CLEAR is. But if the author answers only the question asked (for 78: "must the customer have invoices?"), the unasked ambiguity (all>not vs not>all) is settled silently by whichever reading the validator had already assumed. Counting these as hidden misses: haiku 7 + 3 (78 negation-scope, 130 boundary, 136 respectively); sonnet 7 + 1 (96 quantifier-scope). Item 54 is excluded from that count because the key's own R2 is weak.

### 1.4 Ambiguous items called NOT-EXPRESSIBLE

- Fact statement with no action (schema gap, see 1.6): haiku 109, 149; sonnet 137, 149.
- One reading assumed, then declined: haiku 90 and sonnet 90 (`the same week` taken as a calendar week), haiku 93 (`this month` taken as a calendar month; the comparative/attachment split never surfaced). Outcome is safe (no rule is emitted) but the expressible reading is lost and the author is told "cannot be written" instead of being asked.

### 1.5 False alarms on unambiguous items

| # | text | flagged by | claimed second reading, and whether it is real |
|---|---|---|---|
| 10 | Flag a company for review if every one of its employees has a pet that is older than 10. | haiku | vacuous truth: is a company with no employees flagged? Real question, key itself marks it DEBATABLE; defensible |
| 37 | A person has a bird and an employer. If it is inactive, flag the person for review. | haiku, sonnet | `it` = the person (Person has a status). Model does not exclude it; only English animacy does. Real enough: key debatable |
| 69 | Notify the account manager about customers with invoices that are suspended. | haiku, sonnet | `suspended invoice`: not a state of Invoice; the validators themselves call the reading undefined. Not real |
| 84 | It's worth telling the account manager about a product once it has been ordered by at least five different customers in the past 30 days. | haiku | `once` = whenever vs first time: a firing-frequency question the schema explicitly does not address. Not a second reading of the condition |
| 145 | Mark and John have brown and black hair. | sonnet, opus | unordered assignment (one brown, one black, not said which). Real: the key accepts exactly this split for item 97 |
| 148 | Report cancelled flights and orders placed in the last 24 hours. | sonnet | `in the last 24 hours` over flights too: needs `placed` to apply to flights; Flight has no `placed`. Not real |

Of the 9 false-alarm verdicts (haiku 4, sonnet 4, opus 1), 5 are on items where I judge the key wrong or debatable (37 ×2, 145 ×2, 10). The 4 that are plain over-caution: 69 ×2, 84, 148.

### 1.6 Fact statements (no action; schema has no fact form)

Sixteen items are facts: 13 unambiguous (7, 11, 39, 51, 62, 73, 77, 99, 106, 108, 123, 142, 145) and 3 ambiguous (109, 137, 149).

| validator | declined as NOT-EXPRESSIBLE | wrote condition lines | flagged AMBIGUOUS |
|---|---|---|---|
| haiku | 15 | 0 | 1 |
| sonnet | 13 | 1 | 2 |
| opus | 0 | 12 | 4 |

Haiku declined every unambiguous fact (and item 11, which sonnet wrote as conditions). Sonnet declined 13 of 16, inconsistently (11 written, 109 and 145 analysed for ambiguity, the rest declined). Opus wrote condition lines for all 12 unambiguous facts it judged clear and analysed the other 4 for ambiguity. Declining is a correct reading of schema v2.1 ("a section of NOTE lines only is a decline"); the three behaviours differ because the schema gives no instruction. This is a schema gap, not a validator error, and it is the single largest source of disagreement between the validators (fact declines alone account for 12 of the 18 clear items lost under the all-three policy).

### 1.7 Not-expressible items

All three validators declined all 15, each naming the right missing construct. None invented syntax, none wrote a near-miss rule that dropped the hard part. (None offered the closest rule plus NOTE either, which the schema allows; the output format asked for a verdict only.)

## 2. Normalisation fidelity

Scope: items the validator called CLEAR and the key calls unambiguous (haiku 63, sonnet 65, opus 79).

| | haiku | sonnet | opus |
|---|---|---|---|
| FAITHFUL | 61 | 62 | 79 |
| MINOR | 0 | 1 | 0 |
| CHANGED | 0 | 0 | 0 |
| INVALID-FORM | 2 | 2 | 0 |

No normalisation of an unambiguous item changed its meaning: no dropped or added condition, no wrong join, no wrong reference, no wrong negation scope, no wrong quantifier, in 207 normalisations. The non-faithful ones:

- haiku #128 INVALID-FORM: `the placed time of the order`: `placed time` is not a property of Order (checker REJECTED); meaning right
- haiku #148 INVALID-FORM: second rule uses `the placed time of the order` (checker REJECTED); meaning right
- sonnet #25 INVALID-FORM: `a trip's end date is before the trip's start date`: introduction and reference on one line, checker REJECTED (the key's own canonical text is identical and is rejected too); meaning right
- sonnet #33 INVALID-FORM: `a customer's balance is over the customer's credit limit`: same one-line introduce-and-refer defect as the key's own text; checker REJECTED; meaning right
- sonnet #134 MINOR: definition of `big spender` dropped, condition inlined into the rule; rule meaning unchanged

Things I checked specifically and found correct in all three: event order in 19, 114, 127, 131; the `unless` in 102 (haiku used `none of:` over `has had a payment in 14 days`, equivalent); `no higher than 450` → `at most 450`; `no less than 500` → `at least 500`; `a minimum of three` → `at least 3`; reversal of direction in 12, 16, 28, 60, 72 (`a company has a person` vs `the employer of the person`); the universal in 10 (opus: definition + `not:` as in the key; sonnet: `the number of pets of the person with age over 10 is 0` inside `none of: all of:` — a different, equivalent and valid form); exhaustiveness in 62 (opus wrote `the person has no other pets`).

Equivalences I accepted as faithful: `inactive` for `not active` on a two-valued status (39, 77, 121); `within 60 minutes` for `within one hour` (opus 127); omitting `for the same account` where the model's default correlation applies (opus 131); `the number of passengers of the flight` (haiku 80 — the schema says to use the type word `customers`, the checker accepted and bound it to `flight.passengers`).

### 2.1 Checker results

| | sections checked (all CLEAR outputs) | ACCEPTED | REJECTED | of which CLEAR∩unambiguous: ACCEPTED / REJECTED |
|---|---|---|---|---|
| haiku | 70 | 68 | 2 [128, 148] | 61 / 2 |
| sonnet | 72 | 70 | 2 [25, 33] | 63 / 2 |
| opus | 81 | 81 | 0  | 79 / 0 |

- haiku 128, 148: `UNKNOWN_WORD: 'placed time' is not a property of Order`. A real validator slip (it glossed the awkward property name `placed`), caught mechanically, with the right suggestion.
- sonnet 25, 33: `REFERENCE: unresolved reference 'the trip' / 'the customer': no earlier line introduces ...` for `a trip's end date is before the trip's start date`. The key's canonical texts for 25 and 33 are word-for-word the same and are rejected too. Schema v2.1 does not say that a thing introduced with `a` cannot be referred to with `the` later on the same line; the checker requires an earlier line. Either the schema should say so or the checker should allow it. Haiku and opus happened to write `there is a trip` first.
- Every output for a missed ambiguity (haiku 4, 49, 75, 119, 121, 124, 150; sonnet 4, 5, 35, 41, 75, 119, 121; opus 5, 121) was ACCEPTED. The checker cannot see an ambiguity that was resolved before it got the text. That is expected and is the point: well-formedness checking and ambiguity detection are different jobs.
- All 13 wrapped condition-only answers (opus 12, sonnet 1) were ACCEPTED.

## 3. Agreement between validators

### 3.1 Policies (key as written)

| accept as CLEAR when | missed ambiguities remaining | truly clear items not accepted (of 80) | ... only because of fact-statement declines | ... because a validator said AMBIGUOUS |
|---|---|---|---|---|
| haiku alone | 7 [4, 49, 75, 119, 121, 124, 150] | 17 | 13 | 4 [10, 37, 69, 84] |
| sonnet alone | 7 [4, 5, 35, 41, 75, 119, 121] | 15 | 11 | 4 [37, 69, 145, 148] |
| opus alone | 2 [5, 121] | 1 | 0 | 1 [145] |
| haiku+sonnet | 4 [4, 75, 119, 121] | 18 | 12 | 6 [10, 37, 69, 84, 145, 148] |
| haiku+opus | 1 [121] | 17 | 12 | 5 [10, 37, 69, 84, 145] |
| sonnet+opus | 2 [5, 121] | 15 | 11 | 4 [37, 69, 145, 148] |
| any two of three | 5 [4, 5, 75, 119, 121] | 14 | 11 | 3 [37, 69, 145] |
| all three | 1 [121] | 18 | 12 | 6 [10, 37, 69, 84, 145, 148] |

No policy accepted a not-expressible item (all three declined all 15).

Reading the table:
- All-three removes every miss except 121 and costs 18 clear items: 12 only because a validator declined a fact statement (a fact form in the schema would recover them) and 6 sent for a question because some validator said AMBIGUOUS (10, 37, 69, 84, 145, 148 — three of those on items where the key is debatable or wrong).
- haiku+opus achieves the same single residual miss as all-three. sonnet+opus leaves 5 and 121.
- Any-two-of-three is worse than opus alone on misses (5 vs 2): majority voting lets the two weaker validators outvote the strongest one on 4, 75, 119. Majority vote is the wrong combiner; the right one is "any validator says AMBIGUOUS → ask".
- haiku+sonnet (the two cheapest) leaves 4 misses, against 7 each alone. Their misses overlap more than chance: 4 shared out of 7 and 7.

### 3.2 Do validators that all say CLEAR write the same thing?

63 items were called CLEAR by all three (62 unambiguous + item 121). By reading, the three canonical texts mean the same thing in 63 of 63. Textually (ignoring the rule name and line order) the three are identical in only 18; the rest differ in surface form (`there is a customer` first or not, `the customer's category is gold` vs `a customer is gold`, letters or not, direction of `has`) with no difference in meaning.

So disagreement between canonical texts never fired as a signal here, and it would have been useless where it mattered: on item 121, the one ambiguity all three missed, all three wrote the same reading (R1). The same holds for every ambiguity missed by two validators: 4 (haiku and sonnet both `at most 2`), 5 (sonnet and opus both `is between 5 and 10`), 75 (haiku and sonnet both the sum), 119 (haiku and sonnet both `a company is inactive / the company has a person`). When these models miss an ambiguity they miss it towards the same, most salient reading. Comparing normalised outputs therefore has no demonstrated recall for missed ambiguity; the usable agreement signal is disagreement between verdicts, not between texts. Text comparison would also need a semantic comparator (45 of 63 agreed items differ textually), i.e. the checker's tree, not a string diff.

### 3.3 Correlated blind spots (ambiguous, all three said CLEAR)

| # | cause | text | reading all three chose |
|---|---|---|---|
| 121 | negation-scope | Flag a person for review if they are not active and employed by an active company. | R1: person inactive AND employer active |

One item. Near misses (two of three): 4 boundary (`up to 2`), 5 boundary (`between`), 75 plural collective/distributive (`coupons are worth more than $200`), 119 attachment (`employees of companies that are inactive`).

## 4. The key

| # | key class | my judgement |
|---|---|---|
| 5 | AMBIGUOUS | KEY DEBATABLE (key says so). Everyday `between 5 and 10` is inclusive; what is really open is the schema's own `is between`, whose inclusivity v2.1 does not state. Corrected key: unambiguous, fidelity MINOR, fix in the schema. |
| 10 | UNAMBIGUOUS-MODEL-RESOLVED | KEY DEBATABLE (key says so). Vacuous truth is a real authoring question; haiku's alarm is defensible. Left unambiguous. |
| 25 | UNAMBIGUOUS-NEEDS-NORMALISING | Key's canonical text is REJECTED by the checker (introduce and refer on one line). |
| 26 | AMBIGUOUS | KEY DEBATABLE (key says so); all three flagged it. |
| 33 | UNAMBIGUOUS-NEEDS-NORMALISING | Key's canonical text is REJECTED by the checker (introduce and refer on one line). |
| 37 | UNAMBIGUOUS-MODEL-RESOLVED | KEY DEBATABLE. Key lists only bird and employer as candidates for `it`; Person also has a status, so the model does not resolve the pronoun, English animacy does. Two of three validators flagged it. Corrected key: AMBIGUOUS. |
| 50 | NOT-EXPRESSIBLE | KEY DEBATABLE (key says so); all three declined. |
| 54 | AMBIGUOUS | KEY CAUSE DEBATABLE. Still ambiguous (at least two vs exactly two; `not paid` = overdue only vs pending or overdue), but nobody produced the key's negation-scope R2, which the key itself calls weak. |
| 62 | UNAMBIGUOUS-NEEDS-NORMALISING | Key debatable on `no other pets`; opus included it, the others declined the item as a fact statement. |
| 76 | AMBIGUOUS | KEY DEBATABLE (key says so); all three flagged it. |
| 83 | AMBIGUOUS | KEY DEBATABLE (key says so); all three flagged it. |
| 84 | UNAMBIGUOUS-NEEDS-NORMALISING | Key stands. `once` as first-time-only is a firing question the schema excludes by design. |
| 90 | AMBIGUOUS | Key stands, but `the same week` read as a calendar week (hence NOT-EXPRESSIBLE) is the stricter natural reading; a decline here is a safe miss, not a dangerous one. |
| 121 | AMBIGUOUS | Key stands, weakly. R2 (NOT(active AND employed by an active company)) is grammatical but strained; all three chose R1. If R2 is discounted there is no correlated blind spot at all. |
| 138 | UNAMBIGUOUS-MODEL-RESOLVED | KEY DEBATABLE (key says so); all three agreed with the key. |
| 145 | UNAMBIGUOUS-MODEL-RESOLVED | KEY WRONG (inconsistent). The unordered reading the key dismisses here is exactly the R2 it accepts for item 97 (single-valued country, `in France and Spain`). Corrected key: AMBIGUOUS (respectively). |

Corrected key used below: **145 → AMBIGUOUS, 37 → AMBIGUOUS, 5 → UNAMBIGUOUS (boundary convention; fidelity MINOR)**. 145 is the only one I call plainly wrong; 37 and 5 are judgement calls and are scored both ways by the two tables. Everything else stands. Counts become 56 ambiguous / 79 unambiguous expressible / 15 not expressible.

### 4.1 Headline numbers under the corrected key

| | haiku | sonnet | opus |
|---|---|---|---|
| Ambiguous items (56): flagged AMBIGUOUS | 44 (79%) | 47 (84%) | 54 (96%) |
| ... of those, readings cover the key's distinction | 40 | 45 | 53 |
| ... flagged for a different reason (key's distinction not raised) | 4 [54, 78, 130, 136] | 2 [54, 96] | 1 [54] |
| **called CLEAR — missed ambiguity** | **7** [4, 49, 75, 119, 121, 124, 150] | **6** [4, 35, 41, 75, 119, 121] | **2** [37, 121] |
| called NOT-EXPRESSIBLE | 5 [90, 93, 109, 145, 149] | 3 [90, 137, 149] | 0  |
| Unambiguous expressible (79): CLEAR | 63 | 66 | 79 |
| falsely AMBIGUOUS | 4 [5, 10, 69, 84] | 2 [69, 148] | 0  |
| NOT-EXPRESSIBLE because fact statement (schema gap) | 12 | 11 | 0 |
| NOT-EXPRESSIBLE for another reason (validator error) | 0 | 0 | 0 |
| Normalisation of CLEAR∩unambiguous: faithful | 61 | 62 | 78 |
| minor | 0 | 2 | 1 |
| changed meaning | 0 | 0 | 0 |
| invalid form | 2 | 2 | 0 |
| Not-expressible (15): correctly declined | 15 | 15 | 15 |
| normalised by inventing syntax / dropping the hard part | 0 | 0 | 0 |

### 4.2 Policies under the corrected key

| accept as CLEAR when | missed ambiguities remaining | truly clear items not accepted (of 79) | ... only because of fact-statement declines | ... because a validator said AMBIGUOUS |
|---|---|---|---|---|
| haiku alone | 7 [4, 49, 75, 119, 121, 124, 150] | 16 | 12 | 4 [5, 10, 69, 84] |
| sonnet alone | 6 [4, 35, 41, 75, 119, 121] | 13 | 11 | 2 [69, 148] |
| opus alone | 2 [37, 121] | 0 | 0 | 0  |
| haiku+sonnet | 4 [4, 75, 119, 121] | 17 | 12 | 5 [5, 10, 69, 84, 148] |
| haiku+opus | 1 [121] | 16 | 12 | 4 [5, 10, 69, 84] |
| sonnet+opus | 1 [121] | 13 | 11 | 2 [69, 148] |
| any two of three | 4 [4, 75, 119, 121] | 12 | 11 | 1 [69] |
| all three | 1 [121] | 17 | 12 | 5 [5, 10, 69, 84, 148] |

Under the corrected key opus's two misses are 37 (pronoun, which haiku and sonnet both flagged) and 121; opus has no false alarms; sonnet+opus improves to one residual miss; any-two still leaves four.

## 5. Findings

1. **Ambiguity detection by a single model is not safe at any size tested.** Recall on the key as written: haiku 80%, sonnet 82%, opus 96% (corrected key: 79%, 84%, 96%). The small and mid models each silently resolved 7 of 55 ambiguous items, about one in eight. Opus silently resolved 2.
2. **Normalisation of text that really is clear is reliable.** 0 meaning changes in 207 normalisations; the 4 invalid forms were all caught by the checker, 2 of them being a form the key also uses. The risk in this pipeline is entirely in the CLEAR/AMBIGUOUS decision, not in the rewrite.
3. **Declining is reliable.** 45 of 45 not-expressible verdicts correct, none papered over.
4. **Misses concentrate in a few causes**, all of them cases where one reading is much more salient than the other: boundary wording (`up to`, `between`), collective vs distributive plurals (`coupons are worth`), relative-clause attachment when the adjective fits both nouns (`employees of companies that are inactive`), coordination scope with a shared modifier (`open rentals and trips ending ...`, `inactive people and companies`), `not ... A and B`, and and/or mixing for the mid model. Causes that turn on a visible clash in the model (a name fitting two types, a bare value fitting two properties, two candidate dates, a pronoun with two same-type referents) were never missed.
5. **Errors are correlated in direction.** Whenever two or three validators missed the same item they chose the same reading. So agreement of outputs is not evidence of unambiguity, and a text-diff vote adds nothing. Verdict disagreement does add something: OR-ing AMBIGUOUS verdicts across all three leaves 1 miss; opus plus haiku does the same.
6. **Majority voting is harmful** when validators differ in strength (5 misses vs opus's 2).
7. **Flag quality matters as well as the flag.** Haiku's readings missed the key's distinction on 4 flagged items, sonnet's on 2, opus's on 1. A clarifying question built from the validator's listed readings would ask the wrong question there.
8. **The deterministic checker is complementary, not a substitute.** It caught every malformed output (4 of 4) with a usable diagnostic and accepted every well-formed one; it accepted every silently disambiguated output too. What it could do deterministically for ambiguity, given the model, is exactly the class the models missed least and the key calls model-detectable: a word that fits two properties or two types. What it cannot do is see scope.

### What should be deterministic or a mandatory question rather than model judgement

- **Boundary words**: `up to`, `between`, `falls to`, `N days past due`, `within` — a fixed lexicon. Either the schema fixes the convention and the tool echoes it back ("between 5 and 10 includes 5 and 10"), or the author is asked. Do not leave to the model (2 of the 10 distinct missed items: 4, 5).
- **Coordination with a shared modifier** (`A and B <modifier>`, `<adjective> A and B`) where the model says the modifier applies to both nouns: detectable from the source text plus the model (both types have the property / state word). Mandatory question. (49, 150, also 1, 44.)
- **Relative clause or adjective after `X of Y` / `X with Y`** where the state word or property exists on both types: same test, mandatory question. (119, 35.)
- **Mixed `and`/`or` in one sentence, and `not` over a conjunction**: purely syntactic trigger; always ask or always echo the bracketing. (41, 121, also 32, 61, 100, 107.)
- **Plural subject with a measure predicate** (`coupons are worth`, `payments of $500`) where both a per-item property and an aggregate exist: ask sum / any / each. (75, 91.)
- **`the same <thing>` / role words where the model has more than two candidates** (three branch roles): ask. (124.)
- Model judgement is adequate, on this evidence, for: pronouns, comparative ellipsis, name typing, quantifier scope, respectively, vague terms, time anchoring — with the caveat that each has only 2–4 primary items here.

### What should change in the schema

- **A fact form.** 16 of 150 items are facts and the three validators handled them three different ways. Either add `Fact:` (condition lines with no `then:`) or state explicitly that facts are declined; today the outcome depends on the model.
- **State the inclusivity of `is between`**, as v2.1 already does for `before` / `within`. Add `is at least <duration> ago` (item 130's inclusive reading has no form).
- **Say whether a thing may be introduced and referred to on the same line** (`a trip's end date is before the trip's start date`). The checker rejects it; the key and one validator wrote it.
- **Property names that are bare participles** (`placed`) invite paraphrase (`placed time`). Rename in the model or let the checker accept `<property> time/date`.
- Consider a required echo of bracketing for any rule that came from prose containing both `and` and `or`.

### Confidence

- High: verdict counts, policy tables, checker results (mechanical); 0 changed meanings (each read, 16 spot-checked against checker trees); all not-expressible correct.
- Medium: reading-coverage calls in 1.3 (what counts as covering the key's distinction is a judgement; 97-haiku and 13-opus I counted as covering, 54 as not).
- Lower: the key corrections for 37 and 5, and whether 121's second reading deserves to count. The headline conclusion does not depend on them: with either key, haiku and sonnet miss 6–7, opus misses 2, and OR-ing verdicts leaves 1.
- Not measured: run-to-run variance (one run each); whether the set's 2–4 items per cause are representative; real author prose (the set is constructed probes).

## 6. Item-by-item table

Cell = verdict and my scoring. `AMB ok` = flagged and readings cover the key's distinction; `AMB off-key` = flagged for another reason; `CLEAR **MISSED**` = ambiguous item silently resolved; `NE` = NOT-EXPRESSIBLE. Checker column: status of the validator's CLEAR text, haiku/sonnet/opus (A accepted, R rejected, – not CLEAR so nothing to check). Scored against the key as written; items whose class changes under the corrected key are marked in the notes.

| # | model | key class | cause | haiku | sonnet | opus | checker h/s/o | notes |
|---|---|---|---|---|---|---|---|---|
| 1 | people | AMB | elliptical-conjunction | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 2 | people | UNAMB-NORM | paraphrased operator; passive | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 3 | travel | NOT-EXPR | scheduled firing | NE ok | NE ok | NE ok | –/–/– |  |
| 4 | travel | AMB | boundary-inclusive-exclusive | CLEAR **MISSED** | CLEAR **MISSED** | AMB ok | A/A/– | haiku chose R1: at most 2, customers with no rentals included sonnet chose R1: at most 2, customers with no rentals included |
| 5 | people | AMB | boundary-inclusive-exclusive | AMB ok | CLEAR **MISSED** | CLEAR **MISSED** | –/A/A | sonnet chose `is between 5 and 10` (inclusivity left to the schema, which does not state it) opus chose `is between 5 and 10` (inclusivity left to the schema, which does not state it) KEY DEBATABLE (key says so). Everyday `between 5 and 10` is inclusive; what is really open is the schema's own `is between`, whose inclusivity v2.1 does not state. Corrected key: unambiguous, fidelity MINOR, fix in the schema. |
| 6 | billing | AMB | time-anchoring | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 7 | people | UNAMB-MODEL | bare-value-resolved-by-model | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 8 | billing | CONTROL | near-canonical sentence | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 9 | people | AMB | attachment | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 10 | people | UNAMB-MODEL | quantifier-scope-resolved-by-model | AMB false alarm | CLEAR faithful | CLEAR faithful | –/A/A | claimed reading: vacuous truth: is a company with no employees flagged? Real question, key itself marks it DEBATABLE; defensible KEY DEBATABLE (key says so). Vacuous truth is a real authoring question; haiku's alarm is defensible. Left unambiguous. |
| 11 | billing | UNAMB-NORM | fact-style; proper name; compound | NE (fact form) | CLEAR faithful | CLEAR faithful | –/A/A |  |
| 12 | people | UNAMB-NORM | plural generic; passive | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 13 | travel | AMB | name-two-types | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 14 | people | AMB | bare-value-two-properties | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 15 | billing | NOT-EXPR | calendar-week sameness | NE ok | NE ok | NE ok | –/–/– |  |
| 16 | people | UNAMB-NORM | two things of one type; passive; "both" | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 17 | travel | UNAMB-NORM | prohibition phrased as constraint; contraction; verb ellipsis | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 18 | travel | AMB | bare-value-two-properties | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 19 | billing | UNAMB-NORM | event sequence; passive; single-referent pronoun | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 20 | people | CONTROL | near-canonical sentence | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 21 | people | CONTROL | near-canonical sentences | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 22 | travel | CONTROL | canonical block with sequence | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 23 | travel | UNAMB-NORM | plural generic; passive | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 24 | travel | AMB | list-scope | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 25 | travel | UNAMB-NORM | plural generic; passive; single-referent pronoun | CLEAR faithful | CLEAR invalid-form | CLEAR faithful | A/R/A | sonnet: `a trip's end date is before the trip's start date`: introduction and reference on one line, checker REJECTED (the key's own canonical text is identical and is rejected too); meaning right Key's canonical text is REJECTED by the checker (introduce and refer on one line). |
| 26 | billing | AMB | boundary-inclusive-exclusive | AMB ok | AMB ok | AMB ok | –/–/– | KEY DEBATABLE (key says so); all three flagged it. |
| 27 | people | CONTROL | near-canonical sentences | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 28 | people | UNAMB-MODEL | name-type-resolved-by-model | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 29 | people | NOT-EXPR | two-subject definition | NE ok | NE ok | NE ok | –/–/– |  |
| 30 | billing | AMB | list-scope | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 31 | travel | UNAMB-NORM | contractions; count with window; single-referent pronouns | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 32 | billing | AMB | and-or-scope | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 33 | travel | UNAMB-NORM | relative clause; single-referent pronoun | CLEAR faithful | CLEAR invalid-form | CLEAR faithful | A/R/A | sonnet: `a customer's balance is over the customer's credit limit`: same one-line introduce-and-refer defect as the key's own text; checker REJECTED; meaning right Key's canonical text is REJECTED by the checker (introduce and refer on one line). |
| 34 | billing | NOT-EXPR | once per period | NE ok | NE ok | NE ok | –/–/– |  |
| 35 | travel | AMB | attachment | AMB ok | CLEAR **MISSED** | AMB ok | –/A/– | sonnet chose R1: the account's balance over the customer's credit limit |
| 36 | travel | UNAMB-MODEL | bare-value-resolved-by-model | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 37 | people | UNAMB-MODEL | pronoun-resolved-by-model | AMB false alarm | AMB false alarm | CLEAR faithful | –/–/A | claimed reading: `it` = the person (Person has a status). Model does not exclude it; only English animacy does. Real enough: key debatable KEY DEBATABLE. Key lists only bird and employer as candidates for `it`; Person also has a status, so the model does not resolve the pronoun, English animacy does. Two of three validators flagged it. Corrected key: AMBIGUOUS. |
| 38 | billing | CONTROL | near-canonical sentence | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 39 | people | UNAMB-NORM | fact-style; several subjects with "both"/"neither"; passive | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 40 | billing | UNAMB-NORM | selection; passive; single-referent pronoun | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 41 | people | AMB | and-or-scope | AMB ok | CLEAR **MISSED** | AMB ok | –/A/– | sonnet chose R1: (dog or cat) AND age over 12 |
| 42 | billing | UNAMB-NORM | event count; paraphrased operator | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 43 | travel | CONTROL | canonical block | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 44 | billing | AMB | elliptical-conjunction | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 45 | travel | UNAMB-NORM | relative clause; reduced relative; single-referent pronoun | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 46 | billing | UNAMB-NORM | paraphrased operator; contractions; single-referent pronoun | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 47 | billing | AMB | list-scope (also: pronoun-two-referents) | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 48 | travel | AMB | quantifier-scope | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 49 | travel | AMB | elliptical-conjunction (also: attachment) | CLEAR **MISSED** | AMB ok | AMB ok | A/–/– | haiku chose R2: all open rentals, plus trips ending in the next 3 days |
| 50 | billing | NOT-EXPR | "immediately followed by" | NE ok | NE ok | NE ok | –/–/– | KEY DEBATABLE (key says so); all three declined. |
| 51 | people | UNAMB-MODEL | pronoun-resolved-by-model | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 52 | billing | NOT-EXPR | forbidding / overriding another rule | NE ok | NE ok | NE ok | –/–/– |  |
| 53 | people | AMB | comparative-ellipsis | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 54 | billing | AMB | negation-scope | AMB off-key | AMB off-key | AMB off-key | –/–/– | haiku: readings split on what `not paid` covers (pending+overdue vs overdue); key's negation-scope R2 not listed sonnet: at least 2 / exactly 2 / overdue only; key's negation-scope R2 not listed opus: at least 2 / exactly 2 / overdue only; key's negation-scope R2 not listed (key itself calls R2 weak) KEY CAUSE DEBATABLE. Still ambiguous (at least two vs exactly two; `not paid` = overdue only vs pending or overdue), but nobody produced the key's negation-scope R2, which the key itself calls weak. |
| 55 | people | UNAMB-NORM | relative clauses; contractions | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 56 | travel | NOT-EXPR | "stays true for a duration" | NE ok | NE ok | NE ok | –/–/– |  |
| 57 | travel | NOT-EXPR | recursion | NE ok | NE ok | NE ok | –/–/– |  |
| 58 | billing | AMB | pronoun-two-referents | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 59 | billing | UNAMB-NORM | "one" anaphora; contraction; constraint phrased as prohibition | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 60 | people | UNAMB-NORM | plural generic; passive; relative clause | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 61 | billing | AMB | and-or-scope | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 62 | people | UNAMB-NORM | fact-style; proper names; list | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A | Key debatable on `no other pets`; opus included it, the others declined the item as a fact statement. |
| 63 | people | CONTROL | canonical block with letters | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 64 | people | AMB | name-two-types | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 65 | people | UNAMB-NORM | definition plus rule; paraphrased operators | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 66 | travel | AMB | pronoun-two-referents | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 67 | billing | UNAMB-MODEL | pronoun-resolved-by-model | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 68 | people | UNAMB-MODEL | bare-value-resolved-by-model | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 69 | billing | UNAMB-MODEL | attachment-resolved-by-model | AMB false alarm | AMB false alarm | CLEAR faithful | –/–/A | claimed reading: `suspended invoice`: not a state of Invoice; the validators themselves call the reading undefined. Not real |
| 70 | people | NOT-EXPR | text operation | NE ok | NE ok | NE ok | –/–/– |  |
| 71 | billing | UNAMB-NORM | multiple of an aggregate; contraction; passive | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 72 | travel | UNAMB-MODEL | attachment-resolved-by-model | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 73 | people | UNAMB-MODEL | pronoun-resolved-by-model | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 74 | people | AMB | pronoun-two-referents | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 75 | travel | AMB | plural-distributive-vs-collective | CLEAR **MISSED** | CLEAR **MISSED** | AMB ok | A/A/– | haiku chose R1: sum of coupon amounts over $200 sonnet chose R1: sum of coupon amounts over $200 |
| 76 | people | AMB | the-same | AMB ok | AMB ok | AMB ok | –/–/– | KEY DEBATABLE (key says so); all three flagged it. |
| 77 | people | UNAMB-NORM | fact-style; proper names; relative clause; contraction | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 78 | billing | AMB | negation-scope (also: quantifier-scope) | AMB off-key | AMB ok | AMB ok | –/–/– | haiku: readings split on vacuous truth (no invoices); both readings take all>not, the key's not>all reading is not listed |
| 79 | people | AMB | comparative-ellipsis (also: plural-distributive-vs-collective) | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 80 | travel | UNAMB-NORM | passive; relative clause; count | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 81 | billing | UNAMB-NORM | relative clauses; plural generic; passive | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 82 | people | UNAMB-NORM | negative quantifier | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 83 | travel | AMB | comparative-ellipsis (also: quantifier-scope) | AMB ok | AMB ok | AMB ok | –/–/– | KEY DEBATABLE (key says so); all three flagged it. |
| 84 | billing | UNAMB-NORM | distinct count with window; passive | AMB false alarm | CLEAR faithful | CLEAR faithful | –/A/A | claimed reading: `once` = whenever vs first time: a firing-frequency question the schema explicitly does not address. Not a second reading of the condition Key stands. `once` as first-time-only is a firing question the schema excludes by design. |
| 85 | people | AMB | list-scope | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 86 | people | UNAMB-NORM | single-referent pronoun; possessive | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 87 | travel | AMB | the-same | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 88 | travel | CONTROL | near-canonical sentences | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 89 | travel | CONTROL | near-canonical sentence | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 90 | billing | AMB | the-same (also: time-anchoring) | NE (declined, one reading assumed) | NE (declined, one reading assumed) | AMB ok | –/–/– | Key stands, but `the same week` read as a calendar week (hence NOT-EXPRESSIBLE) is the stricter natural reading; a decline here is a safe miss, not a dangerous one. |
| 91 | billing | AMB | plural-distributive-vs-collective | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 92 | people | UNAMB-NORM | compound; relative clause; "the same" on a named property | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 93 | billing | AMB | comparative-ellipsis (also: time-anchoring; attachment) | NE (declined, one reading assumed) | AMB ok | AMB ok | –/–/– |  |
| 94 | billing | CONTROL | canonical block with group | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 95 | billing | UNAMB-NORM | change trigger paraphrase; passive; single-referent pronoun | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 96 | travel | AMB | quantifier-scope | AMB ok | AMB off-key | AMB ok | –/–/– | sonnet: all three readings are about what `later` means; the key's each-on-some vs all-on-one scope split is not raised |
| 97 | travel | AMB | respectively | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 98 | billing | UNAMB-NORM | two things of one type; paraphrased distance | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 99 | people | UNAMB-NORM | fact-style; single-referent pronoun | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 100 | travel | AMB | and-or-scope | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 101 | travel | UNAMB-MODEL | pronoun-resolved-by-model | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 102 | billing | UNAMB-NORM | "unless" exemption; relative clause | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 103 | billing | AMB | name-two-types | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 104 | billing | CONTROL | canonical definition | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 105 | billing | UNAMB-NORM | aggregate paraphrase | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 106 | people | UNAMB-NORM | fact-style; contractions | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 107 | people | AMB | negation-scope | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 108 | people | UNAMB-NORM | fact-style; several subjects with "they both" | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 109 | people | AMB | name-two-types (also: bare-value-two-properties) | NE (fact form) | AMB ok | AMB ok | –/–/– |  |
| 110 | billing | NOT-EXPR | arithmetic: difference of aggregates | NE ok | NE ok | NE ok | –/–/– |  |
| 111 | travel | UNAMB-NORM | event with property comparison; single-referent pronoun | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 112 | travel | AMB | time-anchoring | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 113 | travel | AMB-UNDERSPEC | vague-term | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 114 | travel | UNAMB-NORM | event sequence; comparison between two events | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 115 | travel | UNAMB-NORM | relative clause; different values of two related things | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 116 | people | NOT-EXPR | arithmetic: difference of properties | NE ok | NE ok | NE ok | –/–/– |  |
| 117 | travel | AMB | bare-value-two-properties | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 118 | people | UNAMB-NORM | passive; single-referent pronoun | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 119 | people | AMB | attachment | CLEAR **MISSED** | CLEAR **MISSED** | AMB ok | A/A/– | haiku chose R1: every employee of an inactive company sonnet chose R1: every employee of an inactive company |
| 120 | billing | CONTROL | canonical block | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 121 | people | AMB | negation-scope | CLEAR **MISSED** | CLEAR **MISSED** | CLEAR **MISSED** | A/A/A | haiku chose R1: person not active AND employer active sonnet chose R1: person not active AND employer active opus chose R1: person inactive AND employer active Key stands, weakly. R2 (NOT(active AND employed by an active company)) is grammatical but strained; all three chose R1. If R2 is discounted there is no correlated blind spot at all. |
| 122 | billing | NOT-EXPR | text operation | NE ok | NE ok | NE ok | –/–/– |  |
| 123 | travel | UNAMB-NORM | fact-style; proper name | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 124 | travel | AMB | the-same | CLEAR **MISSED** | AMB ok | AMB ok | A/–/– | haiku chose R1: return branch is not the pickup branch |
| 125 | billing | UNAMB-NORM | plural generic; passive | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 126 | people | CONTROL | canonical block | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 127 | travel | UNAMB-NORM | event sequence; passive | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 128 | travel | UNAMB-NORM | contraction; passive; compound | CLEAR invalid-form | CLEAR faithful | CLEAR faithful | R/A/A | haiku: `the placed time of the order`: `placed time` is not a property of Order (checker REJECTED); meaning right |
| 129 | travel | UNAMB-NORM | passive; contraction; relative clause; "but" | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 130 | billing | AMB | boundary-inclusive-exclusive | AMB off-key | AMB ok | AMB ok | –/–/– | haiku: readings split on paid/unpaid and on `once`; both use `more than 30 days`, the key's day-30 boundary is not raised |
| 131 | billing | UNAMB-NORM | event sequence; passive; relative clause | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 132 | travel | NOT-EXPR | periodic firing | NE ok | NE ok | NE ok | –/–/– |  |
| 133 | billing | UNAMB-MODEL | attachment-resolved-by-model | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 134 | travel | UNAMB-NORM | definition plus rule; aggregate; passive | CLEAR faithful | CLEAR minor | CLEAR faithful | A/A/A | sonnet: definition of `big spender` dropped, condition inlined into the rule; rule meaning unchanged |
| 135 | billing | CONTROL | canonical block with nested negation | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 136 | people | AMB | respectively | AMB off-key | AMB ok | AMB ok | –/–/– | haiku: readings are the types of Rex and Whiskers; respectively-vs-each is not raised |
| 137 | billing | AMB | respectively | AMB ok | NE (fact form) | AMB ok | –/–/– |  |
| 138 | travel | UNAMB-MODEL | elliptical-conjunction-resolved-by-model | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A | KEY DEBATABLE (key says so); all three agreed with the key. |
| 139 | travel | AMB-UNDERSPEC | vague-term | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 140 | billing | UNAMB-NORM | change trigger paraphrase | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 141 | billing | AMB-UNDERSPEC | vague-term | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 142 | people | UNAMB-NORM | fact-style; proper names; relative clauses | NE (fact form) | NE (fact form) | CLEAR faithful | –/–/A |  |
| 143 | billing | NOT-EXPR | creating things; arithmetic | NE ok | NE ok | NE ok | –/–/– |  |
| 144 | people | AMB-UNDERSPEC | vague-term | AMB ok | AMB ok | AMB ok | –/–/– |  |
| 145 | people | UNAMB-MODEL | respectively-resolved-by-model | NE (fact form) | AMB false alarm | AMB false alarm | –/–/– | claimed reading: unordered assignment (one brown, one black, not said which). Real: the key accepts exactly this split for item 97 KEY WRONG (inconsistent). The unordered reading the key dismisses here is exactly the R2 it accepts for item 97 (single-valued country, `in France and Spain`). Corrected key: AMBIGUOUS (respectively). |
| 146 | people | NOT-EXPR | periodic firing | NE ok | NE ok | NE ok | –/–/– |  |
| 147 | billing | UNAMB-NORM | definition plus rule; contractions; relative clause | CLEAR faithful | CLEAR faithful | CLEAR faithful | A/A/A |  |
| 148 | travel | UNAMB-MODEL | elliptical-conjunction-resolved-by-model | CLEAR invalid-form | AMB false alarm | CLEAR faithful | R/–/A | haiku: second rule uses `the placed time of the order` (checker REJECTED); meaning right claimed reading: `in the last 24 hours` over flights too: needs `placed` to apply to flights; Flight has no `placed`. Not real |
| 149 | people | AMB | respectively (also: plural-distributive-vs-collective) | NE (fact form) | NE (fact form) | AMB ok | –/–/– |  |
| 150 | people | AMB | elliptical-conjunction | CLEAR **MISSED** | AMB ok | AMB ok | A/–/– | haiku chose R1: inactive people and inactive companies |

## 7. Files

- `checker-in-haiku.md`, `checker-in-sonnet.md`, `checker-in-opus.md` — every CLEAR output as checker input (condition-only answers wrapped).
- `checker-report-haiku.md`, `checker-report-sonnet.md`, `checker-report-opus.md` — status, input and parsed tree or diagnostics per section.
