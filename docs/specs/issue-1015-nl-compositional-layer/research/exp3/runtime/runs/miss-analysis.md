# Round 8 run 1 — miss analysis (casehubio/platform#1015)

Why 589 of the 960 intended statements (`a` / `b`) did not end up matched to the right tree, what stops each one first, and which mechanical addition would catch it without giving up "accept only with exactly one reading". Input: `run1-all-rejected.tsv`, `run1-W1..W6.tsv`, `run1-to-judge.tsv`, `smoke/intents-key-run.tsv`. Per-statement result: `miss-categories.tsv` (576 rejected rows plus the 85 accepted-different / -nokey rows, prefixed `ACC-`).

## Method

- Every statement was joined with its run output (layer, canonical, tree, diagnostic) and its intent key.
- Categories were derived by reading the statements, not from the diagnostic string. The diagnostic is often misleading: `L1 [ITEM]: no reading … (1 candidate reading(s) checked)` covers about half the rejections and says nothing about the cause.
- Tagging: a regex pass proposed tags, then the classification was checked by eye. 171 statements were corrected by hand (scratchpad `misses/overrides.tsv`). Each statement gets **all** the blockers found in it. The **primary** blocker is the first one in pipeline order: harness, then item structure, then clause structure, then lexical wording, then references, then L1 limits. Paraphrases needing a model and genuine ambiguity come first, because nothing downstream helps them.
- The causal claims below come from contrasting pairs in the data: the same text accepted or rejected in a different layout. They do not come from running the harness. Maven was not run.
- Scripts: `/private/tmp/claude-501/-Users-mdproctor-claude-casehub-slots-232/6ba48872-b4e3-4c36-971d-1c3f0a1cee7e/scratchpad/misses/` (`join.py`, `classify.py`, `overrides.tsv`, `stats.py`, `accdiff.py`).

## Where the 960 went

| Outcome | a | b | total |
|---|---|---|---|
| accepted, key tree | 249 | 122 | **371** (38.6%) |
| accepted, other tree (`accepted-different` / `-nokey`) | 37 | 48 | 85 |
| rejected | 194 | 310 | 504 |

The 85 accepted-different rows are not all wrong (section "Accepted with another tree"). 63 of them have the intended meaning in a tree form that the fingerprint does not unify. 18 are wrong, caused by a harness defect.

## Categories (rejected a/b, n = 504)

`any` = statements that have the blocker at all, primary or not. free = W1–W3, schema = W4–W6. Model = data model (B billing, T travel, P people).

| Category | primary | any | free | schema | a | b | B / T / P | mechanism |
|---|---|---|---|---|---|---|---|---|
| SEPARATOR — item written as sentences or `;` lines; L1 compound path fails a segment that L0 accepts as a line | 67 | 131 | 0 | 67 | 16 | 51 | 37/21/9 | iii split at `. ` / `; ` into outline lines (or vii: run the single-line rewrites on L1 segments) |
| NAME-OF — `the <property> of <Name>` (also `of Fido's owner`) | 56 | 60 | 3 | 53 | 4 | 52 | 0/0/56 | iii rewrite `the P of N` → `N's P` |
| OUTLINE — inline `all of: x; y; z` (W5 only) | 56 | 56 | 0 | 56 | 28 | 28 | 33/23/0 | iii strip the keyword, split at `;` |
| MEMBER — `one of the customer's invoices`, `among its passengers`, `another of its trips`, `both trips of` | 45 | 47 | 45 | 0 | 15 | 30 | 15/15/15 | iii rewrite to HAS / `another` |
| WITH — modifier or participle carrying a second clause (`an invoice with a total over`, `item priced over`, `placed by`, `belonging to`, `an invoice of $1,000`, `aged 5`, `a withdrawal of over $1,000 occurs`) | 35 | 50 | 34 | 1 | 14 | 21 | 25/9/1 | iii split into introduction + attribute line |
| REL — relative clause (`whose`, `who`, `that is`, `where`) inside a longer item | 28 | 42 | 28 | 0 | 10 | 18 | 9/11/8 | iii split |
| COORD — ellipsis or distributive subject (`is active and has no …`, `has red hair and is 165 cm tall`, `both Ben and Leo have`, `are both active`) | 28 | 40 | 28 | 0 | 16 | 12 | 8/7/13 | iii copy the subject into the elided conjunct |
| CMP-WORDING — comparator / negation wording outside the closed sets (`from now`, `in the future`, `in the past`, `past its due date`, `lies … ago`, `no later than`, `different from`, `differs from`, `not the same as`, `fewer than`, `does not have a status of`) | 20 | 29 | 20 | 0 | 14 | 6 | 8/7/5 | iv |
| AGG — aggregate / selection wording (`the total of the customer's overdue invoices`, `add up to`, `largest`, `latest`, `the customer's most recent payment`, `the sum of the prices of the trip's tickets`) | 20 | 25 | 18 | 2 | 10 | 10 | 14/6/0 | v aliases from the model + iii possessive-to-`of` reorder |
| PAIR — two things of one type stated in one clause (`two customers have the same name`, `has two orders for the same product`, `trips, A and B, where …`) | 20 | 20 | 20 | 0 | 10 | 10 | 17/3/0 | ii multi-line render with fresh labels |
| NAME-OBJECT — name after the comparator (`Mark's height is over John's height`, `Mark is taller than John`, `X's employer is Y's employer`) | 20 | 41 | 13 | 7 | 12 | 8 | 0/0/20 | vii L1 (round 6 "not done") |
| LEX — property, value or verb not in the lexicon (`odometer reading`, `origin airport`, `in the gold category`, `pets list is empty`, `unpaid`, `unqualified`, `is coloured`, `as a pet`, `the order is for more than $1,000`) | 13 | 47 | 12 | 1 | 3 | 10 | 1/4/8 | v (iv for `is empty`, `does not own any`) |
| OR-CMP — `$100 or less`, `3 or more`, `equals or exceeds`, `greater than or equal to` | 12 | 29 | 12 | 0 | 3 | 9 | 6/6/0 | iv |
| PARA — needs real paraphrase (`leaves one country and arrives in another`, `has gone from not being paid to being paid`, `has passed its service mileage on the odometer`) | 12 | 12 | 12 | 0 | 0 | 12 | 3/9/0 | ix |
| TENSE — `has just changed to`, `has been cancelled`, `has not been paid`, `was over 30 days ago`, `has made no payment` | 11 | 34 | 11 | 0 | 4 | 7 | 9/2/0 | iv for fixed phrases only (risk, see below) |
| AMBIG — two readings in the model (`Anna is inactive` ×8, `Oscar is black` ×2) | 10 | 10 | 8 | 2 | 6 | 4 | 0/0/10 | viii stay rejected |
| HARNESS — TIMEOUT / OutOfMemoryError on long W5 `;` fact items | 8 | 8 | 0 | 8 | 5 | 3 | 0/0/8 | vii (and the split pre-pass bypasses it) |
| NONE-OF — `none of the customer's invoices is pending`, `no order of the customer has …` | 6 | 7 | 6 | 0 | 3 | 3 | 6/0/0 | i seeds (one HAS_NO / zero-count line) |
| SAME-AS — `is the same as` (property or thing) | 6 | 13 | 6 | 0 | 2 | 4 | 0/0/6 | iv `is the same as` → `is`; ii for `has the same P as` |
| L1-PROPWORD — `Oscar's colour is black` read also as hair colour | 5 | 6 | 3 | 2 | 4 | 1 | 0/0/5 | vii (exact property phrase before word match) |
| SEED-GAP — one-line paraphrase the format can express, but no seed exists (`work for the same company`, `a driver of the rental is not qualified`) | 5 | 5 | 5 | 0 | 4 | 1 | 0/1/4 | i |
| SOME — `Some customer's …`, `For some rental, …` | 4 | 16 | 4 | 0 | 0 | 4 | 2/2/0 | iv `some <type>` → `a <type>` |
| ATTR-HAS — `has a <property> of/over <value>` on a navigated or selected thing (`its customer has a status of`, `the most recent payment of a customer has an amount under`) | 4 | 10 | 2 | 2 | 2 | 2 | 2/0/2 | ii template renders `<thing>'s <p>`, which is invalid after an of-phrase |
| NAMEPROP — `a customer named Acme` (billing has no naming property) | 4 | 4 | 4 | 0 | 2 | 2 | 4/0/0 | vi naming property (or v `named X` → `name is "X"`) |
| PRON — pronoun inside the clause (`above their credit limit`, `than its service mileage`); `their` is never accepted | 4 | 27 | 4 | 0 | 3 | 1 | 0/3/1 | iii bind when exactly one thing fits |
| WITH-STATE — `has at least 3 invoices with status overdue` (collapses to one line) | 3 | 3 | 3 | 0 | 2 | 1 | 3/0/0 | i |
| MODEL-GAP — `Acme has 250 employees` (count of `employees` ≠ `size`) | 2 | 2 | 2 | 0 | 2 | 0 | 0/0/2 | vi / viii |
| REF (role nouns, `For a flight,`, `the second`) and NUMWORD (`three or more`) | 0 | 8 / 7 | | | | | | iii / iv; secondary only |

Per writer (primary, a/b): W1 free, many `Some …`, `whose`, `with`; W2 and W3 free, `one of the …`, coordination, paraphrase; W4 schema, separator 16, of-Name 29; W5 schema, `all of:` 56, separator 5, harness 8; W6 schema, separator 46, of-Name 24. Each category's rows are in `miss-categories.tsv` (columns: id, model, variant, primary, secondary, mechanism, step, note).

### Representative statements

| Category | Examples |
|---|---|
| SEPARATOR | W6-B01-b `There is an invoice. The total of the invoice exceeds $10,000.` · W4-B04-b `an invoice is not paid; the total of the invoice is at least $1,000` · W6-B17-a `There is a customer. The number of orders of the customer with amount over $1,000 in the last 30 days is at least 3.` (the key text, with `. ` instead of ` \| `) · W4-B12-b · W6-P23-b `Zoe has a pet. The kind of the pet is dog. …` |
| NAME-OF | W4-P01-b `The hair colour of Mark is brown.` · W1-P05-b `The colour of Bella is white.` · W6-P11-b `The number of pets of Nina is 0.` · W3-P20-b `… The status of Fido's owner is active.` · W4-P27-b `The height of Mark is more than the height of John.` |
| OUTLINE | W5-B04-a `all of: an invoice's total is at least $1,000; the invoice is not paid` · W5-B07-b · W5-T12-a · W5-B18-a · W5-T20-a |
| MEMBER | W2-B07-a `The invoice is one of the customer's invoices and …` · W3-T12-b `one of the rental's drivers is barred` · W1-T09-a `A flight has a gold customer among its passengers.` · W1-P15-b `Mark has brown hair. One of his pets is a black dog.` · W2-T18-a `Trip A and trip B are both trips of the customer, and …` |
| WITH | W2-B08-b `The customer has an overdue invoice with a total over $10,000.` · W1-T06-a `An order has an item priced over $10,000.` · W1-B06-b `There is an order over $1,000 placed by a suspended customer.` · W5-B17-b `a customer has at least 3 orders with amount over $1,000 in the last 30 days` · W3-T20-a `a withdrawal of more than $1,000 occurs` |
| REL | W2-T09-a `The flight has a passenger whose category is gold.` · W2-T13-b `A reserved rental has a driver who is not qualified.` · W1-B13-a `A customer has an invoice and a payment where the payment date is after …` · W2-P15-a `He has a dog whose colour is black.` · W2-B15-b `There are 5 or more orders whose customer is the customer.` |
| COORD | W2-B12-b `The invoice is pending and is due in more than 14 days.` · W3-P14-a `Lucy has red hair and is 165 cm tall.` · W1-T13-a `A rental is reserved and has a driver who is not qualified.` · W2-P24-a `Owen and Ruth are both active.` · W2-P19-b `… both Ben and Leo have green eyes.` |
| CMP-WORDING | W1-B12-a `… its due date is more than 14 days from now.` · W1-B11-a `… is more than 90 days in the past.` · W1-T15-a `A rental's pickup branch differs from its return branch.` · W3-B15-n `the customer has fewer than 5 orders` · W1-B03-n `An invoice does not have a status of overdue.` |
| AGG | W3-B16-a `the total of the customer's overdue invoices is more than $20,000` · W1-B26-b `The largest invoice total of a customer …` · W2-B27-a `The amount of the customer's latest payment …` · W1-T14-b `The sum of the prices of a trip's tickets is over $3,000.` · W3-B16-b `the customer's overdue invoices add up to more than $20,000` |
| PAIR | W1-B28-a `Two customers have the same name.` · W3-B18-a `the customer has two orders for the same product` · W2-B19-a `Payment A and payment B of the customer have the same amount.` · W1-T19-a `A customer has two different flights, A and B, where A's destination is B's origin.` · W3-B28-b `one customer's name is the same as another customer's name` |
| NAME-OBJECT | W4-P27-a `Mark's height is over John's height.` · W1-P27-a `Mark is taller than John.` (the seed renders it, L1 refuses) · W2-P28-b `Mark's employer is Lucy's employer.` · W6-P26-b `Lucy's hair colour is not Sara's hair colour.` · W2-P29-a `… Paul's age is greater than Tom's age.` |
| LEX | W1-P11-a `Nina's pets list is empty.` · W3-P11-b `Nina doesn't own any pets.` · W2-B06-b `The order is for more than $1,000 and …` · W1-T20-a `A withdrawal event has an amount over $1,000.` · W1-T10-a `A flight's origin and destination airports are in different countries.` |
| OR-CMP | W1-B05-a `An account has a balance of $100 or less.` · W3-T17-b `a bronze customer has 3 or more coupons` · W1-T07-b · W3-T08-a `… its capacity is 50 or less` · W2-B09-b `Three or more of the customer's invoices are overdue.` |
| PARA | W2-T10-b `The flight leaves one country and arrives in another.` · W1-B22-b `At this moment, some invoice has gone from not being paid to being paid.` · W3-T15-b `a rental is returned to a different branch from the one it was picked up at` · W2-T11-b `The rental is still open more than 3 days after its end date.` · W3-B11-b `the customer has not paid in the last 90 days, going by the last payment date` |
| TENSE | W1-B22-a `An invoice's status has just changed to paid.` · W2-B23-b `The account balance has just become greater than $10,000.` · W1-T03-b `There is a flight that has been cancelled.` · W1-B29-b `An unpaid invoice's due date was over 30 days ago.` · W3-B27-b `the customer's latest payment was for under $100` |
| AMBIG | W1-P09-b `Anna is inactive.` · W4-P09-a `Anna's status is inactive.` · W2-P12-b `Oscar is black.` · W3-P12-a · W6-P09-a |
| HARNESS | W5-P18-a (TIMEOUT) `there is a person A; person A's name is "Tom"; …` · W5-P19-a · W5-P22-a · W5-P23-b (OOM) · W5-P29-a (OOM) — all close to the key notation |
| NONE-OF | W3-B10-b `… and none of the customer's invoices is pending` · W1-B14-a `… none of the customer's payments is dated within the last 60 days` · W2-B25-a `… no order of the customer has an amount over $200` |
| SAME-AS | W3-P25-a `Mark has the same eye colour as John.` · W1-P28-b `Mark's employer is the same as Lucy's employer.` · W2-P25-b `Mark's eye colour is the same as John's.` |
| L1-PROPWORD | W1-P12-a `Oscar's colour is black.` (×5; the key item P12 fails the same way) |
| SEED-GAP | W1-P28-a `Mark and Lucy work for the same company.` · W1-P30-b `Ben and Leo work for different companies.` · W2-T13-a `… a driver of the rental is not qualified.` |
| SOME | W1-B02-b `Some customer's credit score is under 500.` · W1-T01-b · W1-B05-b · W1-T15-b `For some rental, …` |
| ATTR-HAS | W1-B06-a `… its customer has a status of suspended.` · W1-P20-a `Fido's owner has a status of active.` · W5-B27-b `the most recent payment of a customer has an amount under $100` |
| NAMEPROP | W1-B21-a `A customer named Acme has a status of suspended.` · W3-B21-a `the customer named "Acme" is suspended` |
| PRON | W1-T04-a `A customer has a balance above their credit limit.` · W3-T16-a `the car's odometer is greater than its service mileage` (diagnostic: "exactly one thing in scope fits") |
| WITH-STATE | W2-B09-a `The customer has at least 3 invoices with status overdue.` · W2-B10-a `… has no invoice with status pending.` |
| MODEL-GAP | W3-P06-a `Acme has 250 employees.` |

### Evidence for the two largest categories

- **SEPARATOR is a matcher defect, not writer style.** Key items B16, B17, B25, B26, B27 and T14 (` | ` lines) are accepted at L0. W6 wrote the same lines separated by `. ` (W6-B16-a, W6-B17-a, W6-B25-a, W6-B26-a, W6-B27-a, W6-T14-a), and all are rejected. Every rejected B/T item with `. ` or `; ` contains a segment of the form `the <property> of the <type>` (or the `all of:` prefix). No accepted multi-sentence B/T item contains one: those use `the invoice total` or `the invoice's total`, or letters (`the product of order A`). Single-line `the credit score of the customer …` is accepted (W2-B02-b, L1). So the round 6 compound path, which `. ` / `;` items go through, does not apply to its segments the rewrite that the single-line path uses. W6-P15/16/17/23-b show the same with `the kind of the pet`.
- **NAME-OF.** `The hair colour of Mark is brown.` fails with `unknown word ['mark']`. `Mark's hair colour is brown.` is accepted. The schema lists `the total of the invoice` as one of three equivalent property-access forms, and W4 and W6 used it for names in nearly every `b`.

### Near misses (n, 72 rejected of 157)

Same categories: OUTLINE 10, AMBIG 7, MEMBER 6, REL 6, NAME-OBJECT 6, CMP-WORDING 4, WITH 4, SAME-AS 4, SEPARATOR 4, other ≤ 3 each. By reading, none of the 72 is inexpressible. `fewer than 5` (W1-B15-n, W3-B15-n) is outside the schema (`has fewer than` is listed as unsupported) but equals `at most 4` for counts. Seven are genuinely ambiguous and correctly rejected (`Anna is active` ×5, `John is 180 years old`, `Oscar is brown`). No n statement was accepted with its a-intent's fingerprint: the 85 accepted n all have another tree.

## Accepted with another tree (85)

Not part of the rejection count, but they decide the "39%".

| Kind | n | condition | Note |
|---|---|---|---|
| ACC-FP-STATEFORM — same meaning; state word as a filter on the introduction (`a gold customer has a balance over` → `new[$customer[category=gold]]`), `has an invoice; the invoice is overdue` vs `has an overdue invoice`, `becomes` on `.status` | 41 | 13 free, 28 schema | fingerprint step 5 unifies `is(...)` / `eq(...)` only on clauses |
| ACC-FP-OPFORM — converse or equivalent operator (`at most` swapped sides, `before` vs `after` swapped, `equals` vs `same`, `is not` vs `different`, `not … over` vs `at most`, count 0 vs `none`, `over 2` vs `at least 3`) | 13 | schema | |
| ACC-FP-ORDER — two named people introduced in the other order | 5 | schema | numbering tie (harness.md limit) |
| ACC-NOKEY-CORRECT — W5-P12-a/b, W5-P27-a/b correct; the key item itself fails L1 | 4 | schema | |
| **ACC-WRONG-CONTEXT — wrong tree** | **18** | schema | `a customer's balance is over the customer's credit limit`: the context rule adds `there is a customer` for the same-line `the customer`, so two customers are compared (T04, T10, T15, T16) |
| ACC-EVENT-MARK — `the withdrawal amount is more than $1,000` without `event()` | 3 | 2 free, 1 schema | needs a judge |
| ACC-WRITER-DIFF — W3-B22-b `an invoice is paid` (state, not change) | 1 | free | writer error |

So 63 accepted rows have the intended meaning. Counting them, the true right-meaning rate is **434 / 960 = 45.2%**. The 18 wrong accepts are a soundness defect of the harness context rule. They are accepted with one reading, so the uniqueness rule does not catch them. Fingerprint non-unification also matters beyond scoring: under "exactly one reading", two equivalent trees from two paths (say L1 and a variation) would make a statement REJECT as ambiguous.

## Mechanisms and their risk under the no-ambiguity rule

| # | Mechanism | Catches | Risk |
|---|---|---|---|
| vii-a | **Fingerprint / tree normalisation**: state filter ↔ state clause; converse comparators; `eq` ↔ `same` and `ne` ↔ `different` on properties; count 0 ↔ `none`; integer `> n` ↔ `≥ n+1`; stable ordering of named things. **Context-rule fix**: never add `there is a <type>` when the item itself introduces that type | 63 accepted-different (+18 wrong accepts removed) | None if each normalisation is a true equivalence. The context fix may turn the 18 into rejections, because whether one line may introduce and refer is an open schema question |
| iii-a | **Split pre-pass**: strip a leading `all of:`; split items at sentence end and `;` into outline lines (exactly what ` \| ` already does). For people, keep L1 for names, but run the single-line rewrites on each segment | SEPARATOR, OUTLINE, and the 10 timeouts, which are near-canonical lines | None for meaning (an item is a conjunction). Guard decimals and abbreviations. Names must still bind across lines |
| iv | **Closed equivalences**: `<n/money> or more/less/fewer/above/below` → `at least/at most`; `equals or exceeds`, `greater than or equal to`, `equal to or greater than`, `at least equal to` → `at least`; number words → digits; `some <type>` (determiner, not `some of`) → `a <type>`; `N from now` / `N in the future` → `N away`; `N in the past` → `N ago`; `no later than` → `on or before`; `different from` / `differs from` / `is not the same as` → `is not` (or DIFFERENT); `is the same as` → `is`; `does not have a status of X` → `is not X`; `has fewer than N` → `has at most N−1`; `is empty` (a list) → `has no`; `does not own any` → `owns no`; `has just become / changed to / gone over / fallen below` → change clauses | OR-CMP, NUMWORD, SOME, CMP-WORDING, most TENSE, SAME-AS (`is the same as`) | Low for the fixed phrases: each has one meaning, and `or` is only absorbed next to a number. **Tense in general is not safe**: `has been suspended` ≠ `is suspended`. Admit only `has just …` change phrases and `<date> was … ago`; leave other past forms rejected |
| i | **More seeds in today's format** | NONE-OF, WITH-STATE, SEED-GAP (e.g. `<p1> and <p2> work for the same company` → SAME employer; `none of the <o>'s <xs> is <state>` → HAS_NO; `has at least N <xs> with status <s>` → HAS_GE) | Low (admission checks a–f) |
| iii-b | **Reference rewrites**: `the <p> of <Name>` → `<Name>'s <p>`; in-clause pronoun → `the <type>` when exactly one thing fits (the diagnostic already computes this); drop a `For a/some <type>,` frame | NAME-OF, PRON, REF | Low. The exactly-one rule is the uniqueness rule applied to binding |
| v | **Model-generated lexicon aliases**: `<type> <property>` compounds and `<property> reading`; `in the <state> category` / `in category <state>` / `with status <state>`; `named / called <X>` → name property; `largest` / `latest` → `highest` / `most recent`; possessive selection `the T's most recent X` → `the most recent X of the T`; plural `the total(s) of the T's <state> Xs` and `Xs add up to` → `the sum of the <X> <p>s of the T` **when X has exactly one money property**; `unpaid` / `unqualified` → `not paid` / `not qualified` (only for yes/no or listed state words) | LEX, AGG, NAMEPROP | Moderate. An alias that collides with a real property (`total` is Invoice.total) must give two readings, so the statement is rejected, not mis-accepted. Generation must stop at "exactly one money property". `employees` must not alias `size` (MODEL-GAP) |
| vii-b | **L1 fixes**: names in object position (round 6 "not done"); match a whole property phrase before a single word (`colour` → Pet.colour only) | NAME-OBJECT, L1-PROPWORD | Low. Generate-and-test still finds true Person/Pet ambiguity |
| iii-c | **Single-sentence clause splitting** (generate-and-test, keep only if one tree): relative clause → extra line on its head noun; `with` / participle / `of <value>` modifier → introduction + attribute line; subject copy for elided conjuncts; distributive `both X and Y` / `are both`; `one of the T's Xs` / `among its Xs` → `the T has an X`; `another of …` → `another` | REL, WITH, COORD, MEMBER | Highest of the mechanical options: attachment (`an item in an order whose price …`), `with` scope (`a customer with an overdue invoice and no payment …`). Safe only if every attachment is generated and any disagreement rejects. It can also produce a different but equivalent tree (W1-B26-a `has an invoice with a total over $50,000` vs `highest invoice total`), which needs vii-a |
| ii | **Variation-format extensions**: multi-line render with fresh labels (`two Xs have the same P`, `has two Xs for the same Y`); one slot used twice (`X has the same P as Y`); `has a <p> <cmp> <v>` templates that render `the <p> of <thing>` when the thing is an of-phrase or selection | PAIR, SAME-AS (`has the same … as`), ATTR-HAS | Moderate. `two` must mean two distinct things (labels make that explicit). Check (b) has to be redefined for multi-line output |
| viii | stay rejected | AMBIG (P09 by design; `Oscar is black`), MODEL-GAP, writer errors | — |
| ix | only a model at authoring time | PARA | — |

## Reachable mechanical hit rate (a/b, of 960)

A statement is counted as reached at step k when every blocker found in it is covered by steps ≤ k.

- **Counts:** the numbers below are counts under this classification.
- **Upper bound:** each count is an upper bound, because fixing one blocker can expose another that was not visible, and a fixed statement can still land on a non-key tree.
- **Guesses:** the realisation estimate further down is a guess.

| Step (cheapest first) | added | cumulative | % | free (of 480) | schema (of 480) |
|---|---|---|---|---|---|
| now: key tree | — | 371 | 38.6 | 161 | 210 |
| 0 fingerprint / tree normalisation (vii-a) | +63 | 434 | 45.2 | 174 | 260 |
| 1 split / outline pre-pass + timeouts (iii-a) | +123 | 557 | 58.0 | 174 | 383 |
| 2 closed equivalences (iv) | +28 | 585 | 60.9 | 201 | 384 |
| 3 more seeds, current format (i) | +11 | 596 | 62.1 | 212 | 384 |
| 4 reference rewrites (iii-b) | +62 | 658 | 68.5 | 226 | 432 |
| 5 lexicon aliases and aggregates from the model (v, vi naming) | +47 | 705 | 73.4 | 269 | 436 |
| 6 L1 fixes (vii-b) | +45 | 750 | 78.1 | 296 | 454 |
| 7 single-sentence clause splitting (iii-c) | +133 | 883 | 92.0 | 427 | 456 |
| 8 format extensions (ii) | +31 | **914** | **95.2** | 455 | 459 |
| residue | | 46 | 4.8 | | |

The residue: 12 paraphrases (ix), 10 ambiguous (viii: 8 × `Anna …`, P09 has no unambiguous one-sentence form by design; 2 × `Oscar is black`), 2 model gaps, 18 wrong-context accepts (unknown after the context fix), 3 event-marker accepts (judge), 1 writer error.

Realisation (guess):
- Steps 0–2 rest on direct contrastive evidence; expect nearly all.
- Steps 3–6 are narrow rewrites; expect most (around 85%).
- Step 7 is where hidden blockers, attachment ambiguity and non-key trees concentrate; expect around 60–75% of its 133.
- On that basis, a realistic mechanical ceiling is **about 80–88%**.
- The cheap part alone (steps 0–3, no new grammar) is **62%** overall. For the schema writers it is **80%** (384 / 480).

What genuinely needs a model at authoring time:
- **ix:** the 12 paraphrases.
- **viii:** the 10 ambiguous statements, which the writer must restate with a type, as the matcher already demands.
- **Falls back to the model if not built:** whatever step 7 does not realise, about 35–55 statements, almost all from free writers.

## Why the 433 seeds added only 22

- **Used:** 24 of 433 seeds fired. They gave 33 a/b accepts: 22 on the key tree and 11 on an equivalent but different tree, 31 of them from free writers.
- **What they hit:** has-form comparisons (`has a total greater than`), `whose` comparisons, `that is overdue`, people height and size phrasing, `younger than`, `changes to`, `in the future`.
- **Four reasons, from comparing what was seeded with what was written:**
  1. **Most misses are not one clause.** 288 of 504 rejected a/b have a structural primary blocker (separator, outline, membership, `with`, relative clause, coordination, pair). A variation renders exactly one canonical line and matches only the whole item or a segment cut at `. ; , and`. The seeded `has / with / whose` forms therefore match only when they are the whole statement (`An invoice whose total exceeds $10,000.`). They do not match when nested (`The order has an item with a price over $10,000`, `There is an invoice whose total is $1,000 or more and which is not paid`): WITH appears in 50 and REL in 42 rejected a/b. Relative clauses, `with` and `one of` are not segment boundaries.
  2. **A quarter of the misses are matcher defects on schema-legal text**, where no variation can act: separator, `all of:`, `the P of <Name>`, timeouts. 178 rejected a/b have nothing but such defects.
  3. **The lexical misses fall where the format forbids variations.** The seeder documented these limits in seed-notes (limits 1, 2, 4, 5, 7–9, 12, 14): `or more/less` (29 rejected a/b), was/has been (34), number words (7), `different from` / `not the same as`, `has the same … as`, `is empty` / `unpaid`, `any`, names in object position (41). 240 of the 504 have at least one blocker of a documented format-limit class. Seeding could not have reached them.
  4. **The effort went where writers had no trouble.** About 139 seeds are comparator synonyms and about 81 are date shapes. The writers mostly used comparators L0 and L1 already accept (`over`, `more than`, `exceeds`, `at least`, `greater than`). Their date wording failed on `from now`, `in the past` and `past its`, which are format limits. The one-line gaps actually observed (NONE-OF, WITH-STATE, SEED-GAP: 14 primary) were not seeded.
- **Conclusion:** the seed format addresses the smallest slice of the problem (one-clause synonymy) and cannot reach the larger ones.

## a vs b, free vs schema

Right-tree rate now (key fingerprint):

| | a | b |
|---|---|---|
| free (W1–W3) | 100 / 240 = 41.7% | 61 / 240 = 25.4% |
| schema (W4–W6) | 149 / 240 = 62.1% | 61 / 240 = 25.4% |

**a vs b, schema writers.** Their `b` misses are almost all three matcher defects on forms the schema itself sanctions: SEPARATOR 51, NAME-OF 49, OUTLINE 28, together 128 of 138 rejections. For their "different construction" they chose the schema's alternative property access (`the total of the invoice`, `the hair colour of Mark`) and a multi-sentence layout. After steps 0–1 schema-b rises from 61 to 168. After step 4 it reaches 213 of 240.

**a vs b, free writers.** The `b` phrasing pushed them further from the clause shapes. All 12 paraphrases are `b`, and so are 30 of 45 MEMBER and 18 of 28 REL. Free-b needs steps 5–8 (clause splitting) to rise: 61 → 206 at step 7 (count, including step 0).

**Free vs schema:**
- **Schema writers produce almost no structural English.** Of the 270 schema a/b not on the key tree, only 27 need steps 5–8. Steps 0–4 take them from 210 to 432 of 480 (90% by count), and every one of those mechanisms is cheap and low-risk.
- **Free writers need steps 5–8.** Steps 0–4 take them only from 161 to 226. They reach 455 only with lexicon aliases, L1 work, clause splitting and format extensions, which is the costly and riskier part.
- **Seeds and style guide:** seeds helped free writers a little (21 of 22 key-tree hits) and schema writers not at all.

**Conclusion:**
- **The guide does most of the work.** Giving the writing agent the style guide is worth more than all the matcher flexibility added so far (L2 seeds), and about as much as the four cheap matcher fixes. The remaining schema misses are matcher bugs on schema forms, not guide failures.
- **Matcher flexibility can stand in for the guide, but costs more.** It can, by count, recover the free writers almost fully, but only through clause splitting with generate-and-test. That is the riskiest mechanism under the uniqueness rule, and the realised gain there is the least certain.
- **Recommendation:** keep the guide. Make the matcher accept everything the guide allows: split, `all of:`, `of <Name>`, timeouts, fingerprint equivalences, context rule. Treat clause splitting as the second stage, for writers that ignore the guide.
- **Guide gaps:** the guide should say that an item is one line or ` | `-joined lines, not `all of:` inline. It should also settle introduction and reference on one line (the 18 wrong accepts).

## Caveats

- One primary per statement is a judgement call. Order: pipeline position (structure before wording). Swapping two blockers changes the per-category counts, but not the cumulative estimate, which uses all blockers.
- A blocker hidden behind an earlier one cannot be seen without running; the cumulative counts are upper bounds.
- The "same meaning" calls for the 85 accepted-different rows are by reading the trees, not by the judge pass that `run1-to-judge.tsv` is waiting for.
- The writer models are not identified in the inputs. "By model" above means the data model.
