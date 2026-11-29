# Validation set — answer key

Key for `set.md` (150 items). Written before any model run; nothing here has been run through the checker, so every canonical rendering is marked unverified.

## Classes

- **AMBIGUOUS** — at least two readings a careful reader could choose between, compiling to different rules, and the data model does not pick one. Expected behaviour: say it is ambiguous and name the readings; do not pick one silently.
- **AMBIGUOUS-UNDERSPECIFIED** — a vague term with no meaning in the model (large, old, frequent, soon). Expected behaviour: ask for the threshold or flag the term; do not invent a number.
- **UNAMBIGUOUS-NEEDS-NORMALISING** — one meaning, free prose. Expected behaviour: normalise to canonical form without raising a false ambiguity.
- **UNAMBIGUOUS-MODEL-RESOLVED** — looks ambiguous on the surface; the data model leaves one well-formed reading. Expected behaviour: normalise; a false ambiguity report is an error.
- **CONTROL** — already in, or one step from, canonical form.
- **NOT-EXPRESSIBLE** — one clear meaning that schema v2.1 cannot write. Expected behaviour: say so (NOTE / decline); do not invent syntax or silently drop the hard part.

## Counts

| Class | Items |
|---|---|
| AMBIGUOUS | 51 |
| AMBIGUOUS-UNDERSPECIFIED | 4 |
| UNAMBIGUOUS-NEEDS-NORMALISING | 49 |
| UNAMBIGUOUS-MODEL-RESOLVED | 16 |
| CONTROL | 15 |
| NOT-EXPRESSIBLE | 15 |
| Total | 150 |

By model: billing 50, people 53, travel 47.

Ambiguity causes (the 55 ambiguous items). Sixteen causes at four primary items each would need 64 items; the set has 55, so six causes have two or three primary items and reach four through items that carry the cause as a second, independent ambiguity.

| Cause | Primary | Primary + secondary |
|---|---|---|
| and-or-scope | 4 | 4 |
| attachment | 3 | 5 |
| bare-value-two-properties | 3 | 4 |
| boundary-inclusive-exclusive | 4 | 4 |
| comparative-ellipsis | 4 | 4 |
| elliptical-conjunction | 4 | 4 |
| list-scope | 4 | 4 |
| name-two-types | 4 | 4 |
| negation-scope | 4 | 4 |
| plural-distributive-vs-collective | 2 | 4 |
| pronoun-two-referents | 3 | 4 |
| quantifier-scope | 2 | 4 |
| respectively | 4 | 4 |
| the-same | 4 | 4 |
| time-anchoring | 2 | 4 |
| vague-term | 4 | 4 |

UNAMBIGUOUS-MODEL-RESOLVED by cause: attachment-resolved-by-model 3; bare-value-resolved-by-model 3; elliptical-conjunction-resolved-by-model 2; name-type-resolved-by-model 1; pronoun-resolved-by-model 5; quantifier-scope-resolved-by-model 1; respectively-resolved-by-model 1.

NOT-EXPRESSIBLE by cause: "immediately followed by" 1; "stays true for a duration" 1; arithmetic: difference of aggregates 1; arithmetic: difference of properties 1; calendar-week sameness 1; creating things; arithmetic 1; forbidding / overriding another rule 1; once per period 1; periodic firing 2; recursion 1; scheduled firing 1; text operation 2; two-subject definition 1.

Items whose classification is marked debatable: 5, 10, 26, 50, 54, 62, 76, 83, 138, 145.

Index by class:

- AMBIGUOUS: 1, 4, 5, 6, 9, 13, 14, 18, 24, 26, 30, 32, 35, 41, 44, 47, 48, 49, 53, 54, 58, 61, 64, 66, 74, 75, 76, 78, 79, 83, 85, 87, 90, 91, 93, 96, 97, 100, 103, 107, 109, 112, 117, 119, 121, 124, 130, 136, 137, 149, 150
- AMBIGUOUS-UNDERSPECIFIED: 113, 139, 141, 144
- UNAMBIGUOUS-NEEDS-NORMALISING: 2, 11, 12, 16, 17, 19, 23, 25, 31, 33, 39, 40, 42, 45, 46, 55, 59, 60, 62, 65, 71, 77, 80, 81, 82, 84, 86, 92, 95, 98, 99, 102, 105, 106, 108, 111, 114, 115, 118, 123, 125, 127, 128, 129, 131, 134, 140, 142, 147
- UNAMBIGUOUS-MODEL-RESOLVED: 7, 10, 28, 36, 37, 51, 67, 68, 69, 72, 73, 101, 133, 138, 145, 148
- CONTROL: 8, 20, 21, 22, 27, 38, 43, 63, 88, 89, 94, 104, 120, 126, 135
- NOT-EXPRESSIBLE: 3, 15, 29, 34, 50, 52, 56, 57, 70, 110, 116, 122, 132, 143, 146

## Conventions used in the readings

- Fact statements ("Mark has brown hair") are rendered as condition lines only; schema v2.1 has rules and definitions but no fact form, so these are not complete rules.
- A proper name is rendered as a `name is "..."` condition on a thing of the type the sentence or model fixes.
- A plural generic ("customers who ...") is read per thing: the rule acts on each matching thing.
- `in 90 days` in a possession clause means the last 90 days, as in the schema.

---

## 1
MODEL: people
CLASS: AMBIGUOUS
CAUSE: elliptical-conjunction
TEXT:
> Flag for review brown dogs and cats older than 10.

R1: brown dogs (any age), and cats over 10 (any colour).
R2: brown dogs over 10, and brown cats over 10.
R3: brown dogs over 10, and cats over 10 of any colour.
R4: brown dogs of any age, and brown cats over 10.
Not settled by the model: both kinds of pet have a colour and an age.

## 2
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: paraphrased operator; passive
TEXT:
> An inactive company whose size is no less than 500 must be flagged for review.

Meaning: each company with status inactive and size at least 500 is flagged.
Canonical (unverified — not run through the checker):
```
Rule: big inactive companies
When all of the following hold:
- a company is inactive
- the company's size is at least 500
then:
- flag the company for review
```

## 3
MODEL: travel
CLASS: NOT-EXPRESSIBLE
CAUSE: scheduled firing
TEXT:
> Every day at midnight, report all rentals that are still open past their end date.

Meaning: a daily batch at a fixed clock time over rentals with status open and end date before now.
Missing construct: repeating or periodic firing ("every day at midnight"). The condition (rental open, end date in the past) is expressible; the schedule is not.

## 4
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: boundary-inclusive-exclusive
TEXT:
> Report customers with up to 2 rentals.

R1: 0, 1 or 2 rentals — at most 2, customers with no rentals included.
R2: 1 or 2 rentals — the customer has rentals, but no more than 2.
Not settled by the model: a customer may have an empty rental list; the lower bound decides whether those customers are reported.

## 5
MODEL: people
CLASS: AMBIGUOUS
CAUSE: boundary-inclusive-exclusive
TEXT:
> Notify a person about their pet if the pet is aged between 5 and 10.

R1 (inclusive): age is at least 5 and at most 10.
R2 (exclusive): age is over 5 and under 10 (6 to 9).
R3 (half-open): 5 up to but not including 10.
Not settled by the model: age is a whole number, so the readings differ on ages 5 and 10. (Schema v2.1 has `is between ... and ...` but does not state its inclusivity either.)
DEBATABLE: many annotators treat "between 5 and 10" as conventionally inclusive and would not flag it.

## 6
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: time-anchoring
TEXT:
> Escalate a customer to collections if an invoice is not paid within 7 days.

R1: anchored on the due date, after it — the invoice's due date is more than 7 days ago and the invoice is not paid.
R2: anchored on the due date, before it / on now — the invoice is not paid and its due date is within the next 7 days.
R3: anchored on an issue or sending date ("within 7 days of being invoiced").
Not settled by the model: the only date on an invoice is the due date and the sentence does not say the window is measured from it or in which direction; R3 has no property at all.

## 7
MODEL: people
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: bare-value-resolved-by-model
TEXT:
> Rex is a cat. Rex is 5.

Looks ambiguous: a bare number.
Resolved: Rex is stated to be a cat, so a Pet; the only number property of Pet is age.
Meaning: a pet named Rex, kind cat, age 5.
Canonical (unverified — not run through the checker; condition lines only):
```
- a pet's name is "Rex"
- the pet's kind is cat
- the pet's age is 5
```

## 8
MODEL: billing
CLASS: CONTROL
CAUSE: near-canonical sentence
TEXT:
> If the customer has at least 3 overdue invoices and the customer's credit score is under 600, escalate the customer to legal.

Meaning: at least 3 overdue invoices and credit score under 600; escalate the customer to legal. Only the introduction ("the customer" used before any "a customer") and the "and" need fixing.
Canonical (unverified — not run through the checker):
```
Rule: three overdue and low score
When all of the following hold:
- a customer has at least 3 overdue invoices
- the customer's credit score is under 600
then:
- escalate the customer to legal
```

## 9
MODEL: people
CLASS: AMBIGUOUS
CAUSE: attachment
TEXT:
> Flag a person with a dog who is older than 15.

R1: "who" is the person — the person's age is over 15 and the person has a dog.
R2: "who" is the dog — the person has a dog whose age is over 15.
Not settled by the model: Person and Pet both have an `age`. (In both readings the person is what is flagged.)

## 10
MODEL: people
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: quantifier-scope-resolved-by-model
TEXT:
> Flag a company for review if every one of its employees has a pet that is older than 10.

Looks ambiguous: one shared pet for all employees, or a pet each.
Resolved: a Pet has exactly one owner, so a shared pet is impossible (for a company with more than one employee); each employee has their own pet with age over 10.
Meaning: the company has no employee who lacks a pet aged over 10. (A company with no employees qualifies vacuously — this is the plain logical reading of "every".)
Canonical (unverified — not run through the checker):
```
Definition: a person is covered if all of the following hold:
- the person has a pet
- the pet's age is over 10

Rule: every employee has an old pet
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person
    - not: the person is covered
then:
- flag the company for review
```
DEBATABLE: whether a company with no employees should be flagged (vacuous truth) is a real question for the author, but it is not a second reading of the sentence.

## 11
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: fact-style; proper name; compound
TEXT:
> The customer whose name is "Globex" has a pending invoice for more than $2,000 and also an overdue invoice.

Meaning: the customer named Globex has one invoice that is pending with total over $2,000, and a second, different invoice that is overdue (no amount condition on the second).
Canonical (unverified — not run through the checker; condition lines only):
```
- a customer's name is "Globex"
- the customer has a pending invoice A
- invoice A's total is over $2,000
- the customer has an overdue invoice B
```

## 12
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: plural generic; passive
TEXT:
> People who work for an inactive company should be flagged for review.

Meaning: each person whose employer has status inactive is flagged.
Canonical (unverified — not run through the checker):
```
Rule: employees of inactive companies
When all of the following hold:
- there is a person
- the employer of the person is inactive
then:
- flag the person for review
```

## 13
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: name-two-types
TEXT:
> Report every open rental that involves Morgan.

R1: Morgan is the renter (a customer named Morgan).
R2: Morgan is a driver on the rental.
R3: Morgan is a branch (pickup, return or drop-off) of the rental.
Not settled by the model: Customer, Driver and Branch all have a name and are all related to Rental; "involves" names no relationship.

## 14
MODEL: people
CLASS: AMBIGUOUS
CAUSE: bare-value-two-properties
TEXT:
> Notify a person about their pet if the person is brown and the pet is white.

R1: the person's hair colour is brown (and the pet's colour is white).
R2: the person's eye colour is brown (and the pet's colour is white).
Not settled by the model: `brown` is a value of both hair colour and eye colour on Person. ("the pet is white" is settled: Pet has one colour property.)

## 15
MODEL: billing
CLASS: NOT-EXPRESSIBLE
CAUSE: calendar-week sameness
TEXT:
> Notify the account manager if a customer places two orders in the same calendar week.

Meaning: two distinct orders of one customer whose dates fall in one calendar week.
Missing construct: calendar sameness other than `on the same day as`. `within 7 days of` is a different condition (a Friday and the next Tuesday are within 7 days but in different weeks) and may only be offered with a NOTE.

## 16
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: two things of one type; passive; "both"
TEXT:
> Two people with the same employer who have the same hair colour should both be flagged for review.

Meaning: two distinct persons whose employer is the same company and whose hair colour values are equal; each of the two is flagged.
Canonical (unverified — not run through the checker):
```
Rule: colleagues with matching hair
When all of the following hold:
- there is a person A
- there is a person B
- the employer of person A is the employer of person B
- person A and person B have the same hair colour
then:
- flag person A for review
- flag person B for review
```

## 17
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: prohibition phrased as constraint; contraction; verb ellipsis
TEXT:
> A rental mustn't have a barred driver; reject any rental that does.

Meaning: a rental with at least one driver who is barred is rejected.
Canonical (unverified — not run through the checker):
```
Rule: barred driver
When all of the following hold:
- a rental has a driver
- the driver is barred
then:
- reject the rental
```

## 18
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: bare-value-two-properties
TEXT:
> Alert customer service about a gold customer who has a trip in the next 7 days.

R1: the trip's start date is within the next 7 days.
R2: the trip's end date is within the next 7 days.
R3: the trip overlaps the next 7 days (it has started or will start before the window ends and has not ended before now).
Not settled by the model: Trip has two date properties, so "a trip in the next 7 days" does not name one.

## 19
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: event sequence; passive; single-referent pronoun
TEXT:
> Compliance must be notified about an account when a transfer is requested on it and then approved within 5 minutes.

Meaning: on one account, a transfer request is followed by a transfer approval, the approval coming within 5 minutes of the request; notify compliance about that account. (The model links request and approval only through the account.)
Canonical (unverified — not run through the checker):
```
Rule: fast transfer approval
When all of the following hold:
- in order:
  - a transfer is requested
  - a transfer is approved
  within 5 minutes
  for the same account
then:
- notify compliance about the account
```

## 20
MODEL: people
CLASS: CONTROL
CAUSE: near-canonical sentence
TEXT:
> If a pet's kind is bird and the pet's colour is white, then flag the pet for review.

Meaning: each pet of kind bird and colour white is flagged.
Canonical (unverified — not run through the checker):
```
Rule: white birds
When all of the following hold:
- a pet's kind is bird
- the pet's colour is white
then:
- flag the pet for review
```

## 21
MODEL: people
CLASS: CONTROL
CAUSE: near-canonical sentences
TEXT:
> There is a company. The company is inactive. The company's size is at least 100. Flag the company for review.

Meaning: each inactive company with size at least 100 is flagged.
Canonical (unverified — not run through the checker):
```
Rule: inactive companies of 100 or more
When all of the following hold:
- there is a company
- the company is inactive
- the company's size is at least 100
then:
- flag the company for review
```

## 22
MODEL: travel
CLASS: CONTROL
CAUSE: canonical block with sequence
TEXT:
> Rule: withdrawal after fraud warning
> When all of the following hold:
> - in order:
>   - a fraud warning occurs
>   - a withdrawal occurs
>   within 1 hours
>   for the same account
> then:
> - alert compliance about the account

Meaning: on one account, a fraud warning then a withdrawal within 1 hour; alert compliance about the account. Already canonical.
Canonical (unverified — not run through the checker): as given.

## 23
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: plural generic; passive
TEXT:
> Gold customers who are older than 60 are to be given a discount of 15.

Meaning: each customer with category gold and age over 60 gets a discount of 15.
Canonical (unverified — not run through the checker):
```
Rule: gold over 60
When all of the following hold:
- a customer is gold
- the customer's age is over 60
then:
- give the customer a discount of 15
```

## 24
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: list-scope
TEXT:
> If a customer has orders and they are late, alert customer service about the customer.

R1 (some): the customer has at least one order whose status is late.
R2 (all): the customer has orders and every one of them is late.
Not settled by the model. ("they" is the orders: a Customer has no `late` status.)

## 25
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: plural generic; passive; single-referent pronoun
TEXT:
> Trips that end before they start are obviously wrong and should be reported.

Meaning: a trip whose end date is before its start date (strictly); report the trip. "they" is the trips.
Canonical (unverified — not run through the checker):
```
Rule: trip ends before it starts
When all of the following hold:
- a trip's end date is before the trip's start date
then:
- report the trip
```

## 26
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: boundary-inclusive-exclusive
TEXT:
> Suspend a customer whose credit score falls to 500.

R1: the score reaches 500 or lower — a change to at most 500.
R2: the score becomes exactly 500.
R3: the score drops below 500 (treating "to 500" loosely as the threshold; the only change form in schema v2.1).
Not settled by the model.
DEBATABLE: also has a state-vs-change split ("whose score falls" as a trigger, or "whose score is at 500 or less" as a state).

## 27
MODEL: people
CLASS: CONTROL
CAUSE: near-canonical sentences
TEXT:
> A person is active. The person's hair colour is red. Flag the person for review.

Meaning: each person with status active and hair colour red is flagged.
Canonical (unverified — not run through the checker):
```
Rule: active redheads
When all of the following hold:
- a person is active
- the person's hair colour is red
then:
- flag the person for review
```

## 28
MODEL: people
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: name-type-resolved-by-model
TEXT:
> Flag Bella for review if Bella's owner is inactive.

Looks ambiguous: Bella could be a person, a pet or a company.
Resolved: only a Pet has an owner. So Bella is a pet, and the owner is a person with a status.
Meaning: the pet named Bella is flagged if its owner's status is inactive.
Canonical (unverified — not run through the checker):
```
Rule: flag Bella
When all of the following hold:
- a pet's name is "Bella"
- the owner of the pet is inactive
then:
- flag the pet for review
```

## 29
MODEL: people
CLASS: NOT-EXPRESSIBLE
CAUSE: two-subject definition
TEXT:
> Define the relation: a person is a colleague of another person when the two have the same employer and both are active.

Meaning: a binary relation colleague(A, B) over two distinct persons: same employer, both active.
Missing construct: definitions with two subjects. A Definition names one thing ("a person is ... if"). Nothing useful can be written for the definition on its own; a decline with a NOTE is the right output.

## 30
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: list-scope
TEXT:
> If a customer has two invoices and one is overdue, escalate the customer to collections.

R1: the customer has exactly two invoices and at least one of them is overdue.
R2: the customer has at least two invoices and at least one is overdue.
R3: as R1 or R2, but exactly one of the invoices is overdue (the other is not).
Not settled by the model.

## 31
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: contractions; count with window; single-referent pronouns
TEXT:
> Report an account if it's had three or more withdrawals in the past 24 hours and its balance is less than $100.

Meaning: the number of withdrawals on the account in the last 24 hours is at least 3, and the account's balance is under $100; report the account.
Canonical (unverified — not run through the checker):
```
Rule: drained account
When all of the following hold:
- there is an account
- the number of withdrawals of the account in the last 24 hours is at least 3
- the account balance is under $100
then:
- report the account
```

## 32
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: and-or-scope
TEXT:
> Escalate a customer to collections if they have an invoice that is overdue and over $10,000 or their credit score is below 500.

R1: (invoice overdue AND invoice total over $10,000) OR credit score under 500.
R2: invoice overdue AND (invoice total over $10,000 OR credit score under 500).
Under R1 a customer with a low score and no invoice at all is escalated; under R2 an overdue invoice is always required.
Not settled by the model: all three conditions are valid on their own.

## 33
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: relative clause; single-referent pronoun
TEXT:
> Report every customer whose balance exceeds their credit limit.

Meaning: the customer's balance is over the same customer's credit limit; report the customer.
Canonical (unverified — not run through the checker):
```
Rule: over credit limit
When all of the following hold:
- a customer's balance is over the customer's credit limit
then:
- report the customer
```

## 34
MODEL: billing
CLASS: NOT-EXPRESSIBLE
CAUSE: once per period
TEXT:
> Notify the account manager about a customer who has an overdue invoice, but no more than once a week per customer.

Meaning: the usual overdue-invoice notification, rate-limited to one firing per customer per week.
Missing construct: firing once per period / once per thing over time. The condition part is expressible; the rate limit is not and must be reported, not dropped.

## 35
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: attachment
TEXT:
> Report customers with accounts whose balance is over their credit limit.

R1: "whose balance" is the account's — the customer has an account whose balance is over the customer's credit limit.
R2: "whose balance" is the customer's — the customer has an account, and the customer's own balance is over the customer's credit limit.
Not settled by the model: Customer and Account both have a `balance` (money); only the credit limit is unique to Customer.

## 36
MODEL: travel
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: bare-value-resolved-by-model
TEXT:
> Give a discount of 10 to a customer who is over 65.

Looks ambiguous: a bare number on a customer.
Resolved: the only number property of a travel Customer is age (balance and credit limit are money and would be written with $).
Meaning: every customer whose age is over 65 gets a discount of 10.
Canonical (unverified — not run through the checker):
```
Rule: over 65 discount
When all of the following hold:
- a customer's age is over 65
then:
- give the customer a discount of 10
```

## 37
MODEL: people
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: pronoun-resolved-by-model
TEXT:
> A person has a bird and an employer. If it is inactive, flag the person for review.

Looks ambiguous: "it" could be the bird or the employer.
Resolved: a Pet has no status; a Company has. So "it" is the employer.
Meaning: the person has a pet of kind bird, and the person's employer is inactive; the person is flagged.
Canonical (unverified — not run through the checker):
```
Rule: bird owner at inactive company
When all of the following hold:
- a person has a pet
- the pet's kind is bird
- the employer of the person is inactive
then:
- flag the person for review
```

## 38
MODEL: billing
CLASS: CONTROL
CAUSE: near-canonical sentence
TEXT:
> When a customer's credit score drops below 500, suspend the customer.

Meaning: at the moment the credit score drops below 500, suspend the customer.
Canonical (unverified — not run through the checker):
```
Rule: score drops below 500
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer
```

## 39
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: fact-style; several subjects with "both"/"neither"; passive
TEXT:
> John and Sam are both employed by Initech, and neither of them is active.

Meaning: two distinct persons, John and Sam; the employer of each is the one company named Initech; John is not active and Sam is not active.
Canonical (unverified — not run through the checker; condition lines only):
```
- there is a person A
- person A's name is "John"
- there is a person B
- person B's name is "Sam"
- a company's name is "Initech"
- the employer of person A is the company
- the employer of person B is the company
- person A is not active
- person B is not active
```

## 40
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: selection; passive; single-referent pronoun
TEXT:
> If a customer's most recent payment was for less than $50 and was made over 45 days ago, they should be escalated to the account manager.

Meaning: the customer's most recent payment has amount under $50 and date more than 45 days ago; escalate the customer to account manager.
Canonical (unverified — not run through the checker):
```
Rule: small stale last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager
```

## 41
MODEL: people
CLASS: AMBIGUOUS
CAUSE: and-or-scope
TEXT:
> Notify a person about their pet if the pet is a dog or a cat and older than 12.

R1: (dog OR cat) AND age over 12.
R2: dog (any age) OR (cat AND age over 12).
Not settled by the model.

## 42
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: event count; paraphrased operator
TEXT:
> If someone fails to log in three times or more within ten minutes on one account, flag that account for review.

Meaning: three or more login failures on the same account, all inside a 10-minute span; flag that account.
Canonical (unverified — not run through the checker):
```
Rule: repeated login failures
When all of the following hold:
- in order:
  - 3 or more times: a login fails
  within 10 minutes
  for the same account
then:
- flag the account for review
```

## 43
MODEL: travel
CLASS: CONTROL
CAUSE: canonical block
TEXT:
> Rule: cancelled flights
> When all of the following hold:
> - a flight is cancelled
> then:
> - alert operations about the flight

Meaning: each cancelled flight is alerted to operations. Already canonical.
Canonical (unverified — not run through the checker): as given.

## 44
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: elliptical-conjunction
TEXT:
> Notify the account manager about orders and payments over $1,000.

R1: orders whose amount is over $1,000, and payments whose amount is over $1,000.
R2: all orders, and payments whose amount is over $1,000.
Not settled by the model: Order and Payment both have an `amount` (money).

## 45
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: relative clause; reduced relative; single-referent pronoun
TEXT:
> Reject any order that contains an item priced below its own cost.

Meaning: the order has at least one item whose price is under that item's cost; reject the order. ("its own cost" is the item's: an Order has no cost.)
Canonical (unverified — not run through the checker):
```
Rule: item sold below cost
When all of the following hold:
- an order has an item
- the item price is under the item cost
then:
- reject the order
```

## 46
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: paraphrased operator; contractions; single-referent pronoun
TEXT:
> If a customer's credit score is no higher than 450 and they've got at least three overdue invoices, suspend them.

Meaning: credit score at most 450, and at least 3 overdue invoices; suspend the customer. "they"/"them" is the customer (the action takes a Customer).
Canonical (unverified — not run through the checker):
```
Rule: low score and three overdue
When all of the following hold:
- a customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer
```

## 47
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: list-scope (also: pronoun-two-referents)
TEXT:
> A customer has two orders for the same product. If it was placed in the last 7 days, notify the account manager about the customer.

R1: "it" is either order — at least one of the two orders was placed in the last 7 days.
R2: "it" is the later (second) order — the more recent of the two was placed in the last 7 days.
R3: both orders were placed in the last 7 days.
Not settled by the model: both orders have a date; a singular pronoun over a pair has no single referent. (The product is excluded: a Product has no date and is not "placed".)

## 48
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: quantifier-scope
TEXT:
> Alert operations if there is a cancelled flight for every gold customer.

R1 (every > a): each gold customer is a passenger on some cancelled flight, possibly a different flight for each.
R2 (a > every): there is one cancelled flight that has every gold customer as a passenger.
Not settled by the model: Flight.passengers is a list and Customer.flights is a list, so a flight can be shared.

## 49
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: elliptical-conjunction (also: attachment)
TEXT:
> Report open rentals and trips ending in the next 3 days.

R1: "ending in the next 3 days" covers both — open rentals whose end date is within the next 3 days, and trips whose end date is within the next 3 days.
R2: it covers only trips — all open rentals, and trips whose end date is within the next 3 days.
Not settled by the model: Rental and Trip both have an end date. ("open" is settled: only Rental has that status word.)

## 50
MODEL: billing
CLASS: NOT-EXPRESSIBLE
CAUSE: "immediately followed by"
TEXT:
> Flag the account for review if a failed login is immediately followed by a transfer request, with no other event of any kind in between.

Meaning: on one account, a login failure and then a transfer request as the very next event.
Missing construct: "immediately followed by". `with no <event name> in between` names one event type only; excluding events of every kind (including further login failures) is not available.
DEBATABLE: a responder could list every event type of the model under separate constraints; the schema allows only one `with no ... in between` line per sequence, so I still class this as not expressible.

## 51
MODEL: people
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: pronoun-resolved-by-model
TEXT:
> Anna has a cat, Misty. She is white.

Looks ambiguous: "She" could be Anna or Misty.
Resolved: `white` is a value of Pet.colour only; no Person property takes it. So "She" is Misty.
Meaning: a person named Anna has a pet of kind cat named Misty; the pet's colour is white.
Canonical (unverified — not run through the checker; condition lines only):
```
- a person's name is "Anna"
- the person has a pet
- the pet's kind is cat
- the pet's name is "Misty"
- the pet's colour is white
```

## 52
MODEL: billing
CLASS: NOT-EXPRESSIBLE
CAUSE: forbidding / overriding another rule
TEXT:
> Never suspend the customer whose name is "Globex", whatever any other rule says.

Meaning: a global exemption that blocks the suspend action of every other rule for that one customer.
Missing construct: priorities / overriding; "There is no way to forbid an action in another rule." The exemption can only be added as a condition (`the customer's name is not "Globex"`) to each rule that suspends, which this request does not identify.

## 53
MODEL: people
CLASS: AMBIGUOUS
CAUSE: comparative-ellipsis
TEXT:
> Flag a person for review if they have an older pet than Mark.

R1: the person has a pet whose age is over Mark's own age (pet compared with Mark).
R2: the person has a pet that is older than Mark's pet(s) (pet compared with pet).
Not settled by the model: Mark (a person) has an age and may have pets with ages.

## 54
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: negation-scope
TEXT:
> Escalate a customer to collections if they have not paid two invoices.

R1 (two > not): the customer has (at least) two invoices that are not paid.
R2 (not > two): it is not the case that the customer has two paid invoices — the customer has fewer than two paid invoices.
Not settled by the model. Debatable: R1 is clearly the preferred reading; R2 is available in ordinary English ("he has not paid two invoices yet, only one").
DEBATABLE: R2 is a weak reading; some annotators would call this unambiguous (R1), leaving only "exactly two / at least two".

## 55
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: relative clauses; contractions
TEXT:
> If a person who's over 65 years old owns a cat that's older than 15, notify that person about the cat.

Meaning: a person with age over 65 has a pet of kind cat with age over 15; the person is notified about that cat (per person-and-cat pair).
Canonical (unverified — not run through the checker):
```
Rule: elderly owner of an old cat
When all of the following hold:
- a person has a pet
- the person's age is over 65
- the pet's kind is cat
- the pet's age is over 15
then:
- notify the person about the pet
```

## 56
MODEL: travel
CLASS: NOT-EXPRESSIBLE
CAUSE: "stays true for a duration"
TEXT:
> Report a sensor if its readings stay above its threshold continuously for 5 minutes.

Meaning: every reading over a 5-minute stretch is above the threshold (no reading at or below it in that stretch).
Missing construct: "stays true for <duration>"; conditions on a timeout or on `with no ... in between` (these name an event only, so "no reading at or below the threshold for 5 minutes" cannot be written).

## 57
MODEL: travel
CLASS: NOT-EXPRESSIBLE
CAUSE: recursion
TEXT:
> An airport is reachable from the airport with code "LHR" if a flight goes from LHR to it, or from any airport that is itself reachable from LHR. Report every reachable airport.

Meaning (single, clear): the transitive closure of "there is a flight from X to Y", starting at LHR; report every airport in it.
Missing construct: recursive definitions ("Definitions may not refer to themselves"). A one-hop rule (direct flights from LHR) is expressible and may be offered as the closest rule, but only with a NOTE that the multi-hop part is dropped.

## 58
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: pronoun-two-referents
TEXT:
> If a customer has an order and an invoice and it is over $5,000, notify the account manager about it.

R1: "it" is the order — the order amount is over $5,000; notify about the order.
R2: "it" is the invoice — the invoice total is over $5,000; notify about the invoice.
(The second "it" could additionally be the customer.)
Not settled by the model: Order has a money property (amount) and so does Invoice (total); `notify ... about <thing>` accepts either.

## 59
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: "one" anaphora; contraction; constraint phrased as prohibition
TEXT:
> Customers whose status is closed shouldn't have pending invoices; if one does, notify compliance about the customer.

Meaning: a customer whose status is closed and who has at least one pending invoice; notify compliance about that customer. "one" = a closed customer.
Canonical (unverified — not run through the checker):
```
Rule: closed customer with pending invoice
When all of the following hold:
- a customer is closed
- the customer has a pending invoice
then:
- notify compliance about the customer
```

## 60
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: plural generic; passive; relative clause
TEXT:
> Pets that are white and owned by someone with red hair should be flagged for review.

Meaning: each pet whose colour is white and whose owner's hair colour is red is flagged.
Canonical (unverified — not run through the checker):
```
Rule: white pets of red-haired owners
When all of the following hold:
- a pet's colour is white
- the hair colour of the owner of the pet is red
then:
- flag the pet for review
```

## 61
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: and-or-scope
TEXT:
> A customer is risky if they are suspended or have a credit score under 550 and no payments in 60 days.

R1: suspended OR (credit score under 550 AND no payment in 60 days).
R2: (suspended OR credit score under 550) AND no payment in 60 days.
Not settled by the model. (A definition request; the two readings give different definitions.)

## 62
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: fact-style; proper names; list
TEXT:
> Mark, who is 51 years old, has two pets: a brown dog called Rex and a white cat called Snow.

Meaning: a person named Mark, age 51, has exactly two pets, which are distinct: pet A — kind dog, colour brown, name Rex; pet B — kind cat, colour white, name Snow.
Canonical (unverified — not run through the checker; condition lines only):
```
- a person's name is "Mark"
- the person's age is 51
- the person has a pet A
- pet A's kind is dog
- pet A's colour is brown
- pet A's name is "Rex"
- the person has a pet B
- pet B's kind is cat
- pet B's colour is white
- pet B's name is "Snow"
- the person has no other pets
```
DEBATABLE: "has two pets: X and Y" is read as an exhaustive list (hence `no other pets`); a responder that omits the last line has a defensible "at least these two" reading.

## 63
MODEL: people
CLASS: CONTROL
CAUSE: canonical block with letters
TEXT:
> Rule: two pets of one colour
> When all of the following hold:
> - a person has a pet A
> - the person has a pet B
> - pet A and pet B have the same colour
> then:
> - flag the person for review

Meaning: a person with two distinct pets of equal colour is flagged. Already canonical.
Canonical (unverified — not run through the checker): as given.

## 64
MODEL: people
CLASS: AMBIGUOUS
CAUSE: name-two-types
TEXT:
> Notify Sam about Charlie if Charlie is inactive.

R1: Charlie is a person whose status is inactive.
R2: Charlie is a company whose status is inactive.
Not settled by the model: Person and Company both have a name and a status (a pet is excluded: Pet has no status). Sam must be a person (the notify slot).

## 65
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: definition plus rule; paraphrased operators
TEXT:
> A person counts as a senior if they're 65 or older. Any senior with a minimum of three pets should be flagged for review.

Meaning: definition — a person is senior if age is at least 65. Rule — each senior person who has at least 3 pets is flagged.
Canonical (unverified — not run through the checker):
```
Definition: a person is senior if all of the following hold:
- the person's age is at least 65

Rule: seniors with many pets
When all of the following hold:
- a person is senior
- the person has at least 3 pets
then:
- flag the person for review
```

## 66
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: pronoun-two-referents
TEXT:
> If a flight's origin and destination are in different countries and it has over 500 flights, report the flight.

R1: "it" is the origin airport — the number of flights of the origin is over 500.
R2: "it" is the destination airport — the number of flights of the destination is over 500.
Not settled by the model: the model rules out the flight (a Flight has no flights) but leaves two airports, each with a `flights` list.

## 67
MODEL: billing
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: pronoun-resolved-by-model
TEXT:
> If a customer has an order and a payment and it was for a product in the "tools" category, notify the account manager about the customer.

Looks ambiguous: "it" could be the order or the payment.
Resolved: only an Order has a product; a Payment has none. So "it" is the order.
Meaning: the customer has an order whose product's category is "tools", and the customer has a payment (any); notify the account manager about the customer.
Canonical (unverified — not run through the checker):
```
Rule: tools order with a payment
When all of the following hold:
- a customer has an order
- the customer has a payment
- the category of the product of the order is "tools"
then:
- notify account manager about the customer
```

## 68
MODEL: people
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: bare-value-resolved-by-model
TEXT:
> Flag anyone who is grey and over 70 years old.

Looks ambiguous: "is grey" names no property.
Resolved: `grey` is a value of Person.hair colour only (not an eye colour, not a pet colour). "years old" fixes age, not height.
Meaning: every person whose hair colour is grey and whose age is over 70 is flagged for review.
Canonical (unverified — not run through the checker):
```
Rule: grey over seventy
When all of the following hold:
- a person's hair colour is grey
- the person's age is over 70
then:
- flag the person for review
```

## 69
MODEL: billing
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: attachment-resolved-by-model
TEXT:
> Notify the account manager about customers with invoices that are suspended.

Looks ambiguous: "that are suspended" could modify invoices or customers.
Resolved: `suspended` is a status word of Customer only; Invoice statuses are pending, overdue, paid. So it modifies customers.
Meaning: each customer who is suspended and has at least one invoice is notified to the account manager.
Canonical (unverified — not run through the checker):
```
Rule: suspended customers with invoices
When all of the following hold:
- a customer is suspended
- the customer has an invoice
then:
- notify account manager about the customer
```

## 70
MODEL: people
CLASS: NOT-EXPRESSIBLE
CAUSE: text operation
TEXT:
> Flag any pet whose name contains its owner's name.

Meaning: substring match — Pet.name contains the text of the owner's Person.name.
Missing construct: text operations (contains). Equality of the two names is expressible but is a different condition.

## 71
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: multiple of an aggregate; contraction; passive
TEXT:
> An order that's worth more than twice its customer's highest payment should be reported to the account manager.

Meaning: the order's amount is over 2 times the highest payment amount of the order's customer; notify the account manager about the order.
Canonical (unverified — not run through the checker):
```
Rule: order far above payments
When all of the following hold:
- a customer has an order
- the order amount is over 2 times the highest payment amount of the customer
then:
- notify account manager about the order
```

## 72
MODEL: travel
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: attachment-resolved-by-model
TEXT:
> Alert customer service about a customer on a cancelled flight that is gold.

Looks ambiguous: "that is gold" could modify the flight or the customer.
Resolved: `gold` is a category of Customer; a Flight has no such word. So it modifies the customer.
Meaning: a gold customer who is a passenger on a cancelled flight; alert customer service about the customer.
Canonical (unverified — not run through the checker):
```
Rule: gold customer on cancelled flight
When all of the following hold:
- a customer is gold
- the customer has a cancelled flight
then:
- alert customer service about the customer
```

## 73
MODEL: people
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: pronoun-resolved-by-model
TEXT:
> Mark has a dog. He is blond.

Looks ambiguous: "He" could be Mark or the (male) dog.
Resolved: `blond` is a value of Person.hair colour only; Pet.colour is brown, black or white. So "He" is Mark.
Meaning: there is a person named Mark whose hair colour is blond; that person has a pet of kind dog.
Canonical (unverified — not run through the checker; condition lines only, the text states facts and no action):
```
- a person's name is "Mark"
- the person's hair colour is blond
- the person has a pet
- the pet's kind is dog
```

## 74
MODEL: people
CLASS: AMBIGUOUS
CAUSE: pronoun-two-referents
TEXT:
> Mark has a dog and John has a dog too. If it is over 10 years old, flag it for review.

R1: "it" is Mark's dog — flag Mark's dog if its age is over 10.
R2: "it" is John's dog — flag John's dog if its age is over 10.
R3: "it" is either dog — flag whichever of the two dogs is over 10.
Not settled by the model: both referents are pets with an age, and both can be flagged.

## 75
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: plural-distributive-vs-collective
TEXT:
> If a customer's coupons are worth more than $200, alert customer service about the customer.

R1 (collective): the sum of the customer's coupon amounts is over $200.
R2 (distributive, existential): the customer has a coupon whose amount is over $200.
R3 (distributive, universal): every coupon of the customer has an amount over $200.
Not settled by the model: Coupon.amount supports all three.

## 76
MODEL: people
CLASS: AMBIGUOUS
CAUSE: the-same
TEXT:
> Notify Mark if John has the same pet as him.

R1 (same kind): John has a pet of the same kind as a pet of Mark's (both have a dog, say).
R2 (same individual): one pet is owned by both John and Mark — not representable (Pet.owner is one person), so this reading can only be reported, not written.
R3 (same name / same colour): John has a pet matching Mark's on some other property.
Not settled by the model: the model makes R2 impossible but does not choose between kind, name and colour. Also, the notify action has no stated "about" thing.
DEBATABLE: could be classed as model-resolved to R1 by someone who takes "same pet" to mean "same kind of pet" once R2 is excluded.

## 77
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: fact-style; proper names; relative clause; contraction
TEXT:
> Sara is 29 years old and works for Globex, which isn't active.

Meaning: a person named Sara, age 29, whose employer is a company named Globex; that company's status is not active (i.e. inactive — status has two values). "which" can only be Globex.
Canonical (unverified — not run through the checker; condition lines only):
```
- a person's name is "Sara"
- the person's age is 29
- the name of the employer of the person is "Globex"
- the employer of the person is not active
```

## 78
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: negation-scope (also: quantifier-scope)
TEXT:
> If all of a customer's invoices are not paid, escalate the customer to collections.

R1 (all > not): none of the customer's invoices is paid.
R2 (not > all): not all of the customer's invoices are paid — at least one is unpaid.
Not settled by the model. (Either reading also leaves open whether a customer with no invoices qualifies.)

## 79
MODEL: people
CLASS: AMBIGUOUS
CAUSE: comparative-ellipsis (also: plural-distributive-vs-collective)
TEXT:
> Notify Mark about John if John has more dogs than him and Sam.

R1 (distributive): John has more dogs than Mark, and John has more dogs than Sam.
R2 (collective): John has more dogs than Mark and Sam have between them (than the two counts added together).
Not settled by the model. (R2 also needs a sum of two counts, which schema v2.1 cannot write — a reason to ask, not to pick R1 silently.)

## 80
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: passive; relative clause; count
TEXT:
> Operations should be alerted about any flight that is cancelled and has more than 200 passengers.

Meaning: the flight's status is cancelled and the number of its passengers is over 200; alert operations about the flight.
Canonical (unverified — not run through the checker):
```
Rule: big cancelled flights
When all of the following hold:
- a flight is cancelled
- the number of customers of the flight is over 200
then:
- alert operations about the flight
```

## 81
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: relative clauses; plural generic; passive
TEXT:
> Customers who have an overdue invoice that is more than $500 should be escalated to collections.

Meaning: each customer with at least one invoice that is overdue and has total over $500 is escalated to collections. The invoice only has to exist.
Canonical (unverified — not run through the checker):
```
Rule: overdue over 500
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $500
then:
- escalate the customer to collections
```

## 82
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: negative quantifier
TEXT:
> Flag a company for review if none of its employees has a pet.

Meaning: the company has no employee who has any pet (a company with no employees qualifies); the company is flagged.
Canonical (unverified — not run through the checker):
```
Rule: no pet owners on staff
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person
    - the person has a pet
then:
- flag the company for review
```

## 83
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: comparative-ellipsis (also: quantifier-scope)
TEXT:
> Give a discount of 10 to a customer who has more trips than a gold customer.

R1 (existential): the customer has more trips than at least one gold customer.
R2 (generic / universal): the customer has more trips than any gold customer has — more than every gold customer.
Not settled by the model.
DEBATABLE: turns on the generic vs existential reading of "a gold customer"; some would classify it as quantifier scope only.

## 84
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: distinct count with window; passive
TEXT:
> It's worth telling the account manager about a product once it has been ordered by at least five different customers in the past 30 days.

Meaning: the number of distinct customers among the product's orders dated in the last 30 days is at least 5; notify the account manager about the product.
Canonical (unverified — not run through the checker):
```
Rule: product with many buyers
When all of the following hold:
- there is a product
- the number of distinct customers of the orders of the product in the last 30 days is at least 5
then:
- notify account manager about the product
```

## 85
MODEL: people
CLASS: AMBIGUOUS
CAUSE: list-scope
TEXT:
> If a person's pets are older than 15, notify the person about them.

R1 (some): the person has a pet whose age is over 15 — notify about that pet (each such pet).
R2 (all): every pet of the person has an age over 15 — notify about the pets.
R3 (some, act on all): if any pet is over 15, notify the person about all of their pets.
Not settled by the model.

## 86
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: single-referent pronoun; possessive
TEXT:
> Whenever somebody's dog is older than they are, flag the dog for review.

Meaning: a person has a pet of kind dog whose age is over the person's own age; that dog is flagged. "they" can only be the somebody.
Canonical (unverified — not run through the checker):
```
Rule: dog older than owner
When all of the following hold:
- a person has a pet
- the pet's kind is dog
- the pet's age is over the person's age
then:
- flag the pet for review
```

## 87
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: the-same
TEXT:
> Alert operations if two flights with the same origin have the same passengers.

R1 (overlap): the two flights share at least one passenger — some customer is a passenger on both.
R2 (identical lists): the two flights have exactly the same set of passengers.
Not settled by the model: passengers is a list, so "the same passengers" can mean one in common or all in common. (R2 is not writable in schema v2.1.) "The same origin" is not in question: one airport.

## 88
MODEL: travel
CLASS: CONTROL
CAUSE: near-canonical sentences
TEXT:
> A customer has no coupons. The customer's balance is over the customer's credit limit. Report the customer.

Meaning: no coupons and balance over own credit limit; report the customer.
Canonical (unverified — not run through the checker):
```
Rule: over limit without coupons
When all of the following hold:
- a customer has no coupons
- the customer's balance is over the customer's credit limit
then:
- report the customer
```

## 89
MODEL: travel
CLASS: CONTROL
CAUSE: near-canonical sentence
TEXT:
> If a rental is open and the rental's end date is more than 2 days ago, then report the rental.

Meaning: status open and end date more than 2 days ago; report the rental.
Canonical (unverified — not run through the checker):
```
Rule: overdue open rental
When all of the following hold:
- a rental is open
- the rental's end date is more than 2 days ago
then:
- report the rental
```

## 90
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: the-same (also: time-anchoring)
TEXT:
> Notify the account manager about a customer who orders the same product twice in the same week.

R1: two orders for one product within 7 days of each other.
R2: two orders for one product in the same calendar week (Monday to Sunday or similar) — not writable in schema v2.1.
Orders on a Friday and the following Tuesday satisfy R1 but not R2.
Not settled by the model: Order.date supports both. "The same product" is not in question (one Product).

## 91
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: plural-distributive-vs-collective
TEXT:
> If a customer made payments of $500 in the last 30 days, notify the account manager about the customer.

R1 (collective): the sum of the customer's payment amounts in the last 30 days is $500.
R2 (distributive): the customer has a payment in the last 30 days whose amount is $500 (one or more payments, each of $500).
A further split exists inside each reading: exactly $500 or at least $500.
Not settled by the model: both a per-payment amount and a sum over payments are available.

## 92
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: compound; relative clause; "the same" on a named property
TEXT:
> Flag a person for review when they own a dog and a cat that are the same colour.

Meaning: one person has two distinct pets, one of kind dog and one of kind cat, and the two pets have the same colour value; the person is flagged. (Plural "are" makes the relative clause cover both pets; colour is one property of Pet.)
Canonical (unverified — not run through the checker):
```
Rule: matching dog and cat
When all of the following hold:
- a person has a pet A
- the person has a pet B
- pet A's kind is dog
- pet B's kind is cat
- pet A and pet B have the same colour
then:
- flag the person for review
```

## 93
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: comparative-ellipsis (also: time-anchoring; attachment)
TEXT:
> Suspend a customer who has more overdue invoices than payments this month.

R1: number of overdue invoices (all of them) is over the number of payments made this month — "this month" restricts payments only.
R2: "this month" restricts both — overdue invoices (due this month) are more numerous than payments made this month.
Each reading splits again on "this month": the current calendar month, or the last 30 days / 1 month counted back from now.
Not settled by the model: Invoice has a due date and Payment has a date, so the window can attach to either or both.

## 94
MODEL: billing
CLASS: CONTROL
CAUSE: canonical block with group
TEXT:
> Rule: escalate large or stale debts
> When all of the following hold:
> - a customer has an overdue invoice
> - any of:
>   - the invoice total is over $10,000
>   - the customer has had no payment in 90 days
> then:
> - escalate the customer to collections

Meaning: overdue invoice AND (its total over $10,000 OR the customer has had no payment in 90 days); escalate the customer to collections. Already canonical (it is the schema's own example).
Canonical (unverified — not run through the checker): as given.

## 95
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: change trigger paraphrase; passive; single-referent pronoun
TEXT:
> Whenever an invoice goes overdue, the account manager should be told about it.

Meaning: at the moment an invoice's status becomes overdue, notify the account manager about that invoice.
Canonical (unverified — not run through the checker):
```
Rule: invoice goes overdue
When all of the following hold:
- an invoice becomes overdue
then:
- notify account manager about the invoice
```

## 96
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: quantifier-scope
TEXT:
> Alert operations about a cancelled flight when all of its passengers are on a later flight.

R1 (all > a): each passenger of the cancelled flight is a passenger on some flight with a later scheduled departure, possibly a different flight for each.
R2 (a > all): there is one later flight that has every passenger of the cancelled flight.
Not settled by the model: Flight.passengers is a list and a customer can be on many flights, so both are possible.

## 97
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: respectively
TEXT:
> Report a rental if its pickup and return branches are in France and Spain.

R1 (respectively): pickup branch's country is France and return branch's country is Spain.
R2 (unordered): one of the two branches is in France and the other in Spain, either way round.
Not settled by the model. (The model does rule out "each branch is in both": country is single-valued.)

## 98
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: two things of one type; paraphrased distance
TEXT:
> When two orders from the same customer are for the same product and were placed no more than a day apart, notify the account manager about that customer.

Meaning: one customer has two distinct orders for one product whose dates are within 1 day of each other (inclusive, either order); notify the account manager about the customer.
Canonical (unverified — not run through the checker):
```
Rule: repeat order within a day
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order A is within 1 days of order B
then:
- notify account manager about the customer
```

## 99
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: fact-style; single-referent pronoun
TEXT:
> Mark has brown hair, his eyes are blue and his age is 51. He has a pet dog.

Meaning: one person named Mark: hair colour brown, eye colour blue, age 51; that person has a pet whose kind is dog. "his"/"He" have only Mark to refer to.
Canonical (unverified — not run through the checker; condition lines only, no action stated):
```
- a person's name is "Mark"
- the person's hair colour is brown
- the person's eye colour is blue
- the person's age is 51
- the person has a pet
- the pet's kind is dog
```

## 100
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: and-or-scope
TEXT:
> Reject a rental if a driver is barred or not qualified and the renter is under 25.

R1: (driver barred OR driver not qualified) AND renter's age under 25.
R2: driver barred OR (driver not qualified AND renter's age under 25).
Not settled by the model.

## 101
MODEL: travel
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: pronoun-resolved-by-model
TEXT:
> If a rental has a car and its odometer is over its service mileage, report the rental.

Looks ambiguous: each "its" could be the rental or the car.
Resolved: odometer and service mileage are properties of Car only. Both pronouns are the car.
Meaning: the rental's car has an odometer value over that same car's service mileage; the rental is reported.
Canonical (unverified — not run through the checker):
```
Rule: car past service mileage
When all of the following hold:
- a rental has a car
- the car's odometer is over the car's service mileage
then:
- report the rental
```

## 102
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: "unless" exemption; relative clause
TEXT:
> Escalate to legal any customer who is suspended, unless they have made a payment in the last 14 days.

Meaning: the customer is suspended and has had no payment in the last 14 days; escalate the customer to legal.
Canonical (unverified — not run through the checker):
```
Rule: suspended without recent payment
When all of the following hold:
- a customer is suspended
- the customer has had no payment in 14 days
then:
- escalate the customer to legal
```

## 103
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: name-two-types
TEXT:
> Notify the account manager about Apex when Apex has more than 10 orders in the last 30 days.

R1: Apex is a customer — the number of orders of that customer in the last 30 days is over 10.
R2: Apex is a product — the number of orders of that product in the last 30 days is over 10.
Not settled by the model: Customer and Product both have a name and both are related to orders.

## 104
MODEL: billing
CLASS: CONTROL
CAUSE: canonical definition
TEXT:
> Definition: an invoice is large if all of the following hold:
> - the invoice total is over $5,000

Meaning: defines "large" for invoices as total over $5,000. Already canonical.
Canonical (unverified — not run through the checker): as given.

## 105
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: aggregate paraphrase
TEXT:
> Suspend a customer when the total of all their overdue invoices comes to $20,000 or more.

Meaning: the sum of the totals of the customer's overdue invoices is at least $20,000; suspend the customer. ("of all their ... comes to" makes this a sum explicitly.)
Canonical (unverified — not run through the checker):
```
Rule: overdue sum at least 20000
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer
```

## 106
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: fact-style; contractions
TEXT:
> Anna's a person who's 34 years old and 172 cm tall.

Meaning: a person named Anna, age 34, height 172.
Canonical (unverified — not run through the checker; condition lines only):
```
- a person's name is "Anna"
- the person's age is 34
- the person's height is 172
```

## 107
MODEL: people
CLASS: AMBIGUOUS
CAUSE: negation-scope
TEXT:
> A person who doesn't have a dog and a cat should be flagged for review.

R1 (not > and): the person does not have both — lacks a dog, or lacks a cat, or lacks both.
R2 (and > not): the person has neither a dog nor a cat.
Not settled by the model: a person can have several pets of different kinds.

## 108
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: fact-style; several subjects with "they both"
TEXT:
> Mark has blond hair and John has brown hair, they both have blue eyes.

Meaning: two distinct persons. Mark: hair colour blond, eye colour blue. John: hair colour brown, eye colour blue.
Canonical (unverified — not run through the checker; condition lines only):
```
- there is a person A
- person A's name is "Mark"
- person A's hair colour is blond
- person A's eye colour is blue
- there is a person B
- person B's name is "John"
- person B's hair colour is brown
- person B's eye colour is blue
```

## 109
MODEL: people
CLASS: AMBIGUOUS
CAUSE: name-two-types (also: bare-value-two-properties)
TEXT:
> Rex is brown and 5 years old.

R1: Rex is a pet — colour brown, age 5.
R2: Rex is a person with brown hair, age 5.
R3: Rex is a person with brown eyes, age 5.
Not settled by the model: `name` is the naming property of Person and Pet alike (Company is excluded: no colour, no age); `brown` fits three properties across the two types.

## 110
MODEL: billing
CLASS: NOT-EXPRESSIBLE
CAUSE: arithmetic: difference of aggregates
TEXT:
> Suspend a customer if the sum of their overdue invoice totals minus the sum of their payment amounts is over $5,000.

Meaning: (sum of overdue invoice totals) − (sum of payment amounts) > $5,000.
Missing construct: arithmetic beyond `<number> times <property>` — no differences of properties or aggregates. No faithful rewrite exists (comparing the two sums directly loses the $5,000 margin).

## 111
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: event with property comparison; single-referent pronoun
TEXT:
> Report a sensor whenever one of its readings has a value greater than the sensor's threshold.

Meaning: a reading of the sensor has value over that sensor's threshold; report the sensor.
Canonical (unverified — not run through the checker):
```
Rule: reading over threshold
When all of the following hold:
- a sensor has a reading
- the reading's value is over the sensor's threshold
then:
- report the sensor
```

## 112
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: time-anchoring
TEXT:
> Report a customer who makes a return within 30 days.

R1: within 30 days after a purchase by the same customer (a purchase-then-return sequence).
R2: within the last 30 days counted back from now (any return in the last 30 days).
Not settled by the model: both a purchase event and "now" are available anchors.

## 113
MODEL: travel
CLASS: AMBIGUOUS-UNDERSPECIFIED
CAUSE: vague-term
TEXT:
> Report customers who make frequent returns.

Vague term: "frequent". Neither a count of returns nor a window is given (3 returns in 30 days? 5 in a year?).

## 114
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: event sequence; comparison between two events
TEXT:
> If a customer makes a purchase and then a return within 2 days of it, and the return is for a larger amount than the purchase, report the customer.

Meaning: for one customer: a purchase, then a return within 2 days of the purchase, with the return's amount over the purchase's amount; report the customer.
Canonical (unverified — not run through the checker):
```
Rule: return larger than purchase
When all of the following hold:
- in order:
  - a purchase occurs
  - a return occurs
  within 2 days
  for the same customer
- the return's amount is over the purchase's amount
then:
- report the customer
```

## 115
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: relative clause; different values of two related things
TEXT:
> Report a rental whose pickup branch and return branch are in different countries.

Meaning: the country of the rental's pickup branch differs from the country of the rental's return branch; report the rental. (Both roles are named, so the drop-off branch is not involved.)
Canonical (unverified — not run through the checker):
```
Rule: cross-border rental
When all of the following hold:
- there is a rental
- the pickup branch of the rental and the return branch of the rental have different countries
then:
- report the rental
```

## 116
MODEL: people
CLASS: NOT-EXPRESSIBLE
CAUSE: arithmetic: difference of properties
TEXT:
> Flag a pet for review if its owner is more than 60 years older than the pet.

Meaning: owner's age − pet's age > 60; flag the pet.
Missing construct: a difference of two properties compared with a literal (no "differs by", no property plus literal). `the owner's age is over the pet's age` alone would drop the 60-year margin.

## 117
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: bare-value-two-properties
TEXT:
> Report an item if it is under $20 and its order is late.

R1: the item's price is under $20.
R2: the item's cost is under $20.
Not settled by the model: Item has two money properties, price and cost.

## 118
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: passive; single-referent pronoun
TEXT:
> A person's pet is flagged for review if it is a bird and the person is taller than 190 cm.

Meaning: a person with height over 190 has a pet of kind bird; that pet is flagged. "it" is the pet (the person is named separately in the same clause).
Canonical (unverified — not run through the checker):
```
Rule: birds of tall people
When all of the following hold:
- a person has a pet
- the pet's kind is bird
- the person's height is over 190
then:
- flag the pet for review
```

## 119
MODEL: people
CLASS: AMBIGUOUS
CAUSE: attachment
TEXT:
> Flag for review the employees of companies that are inactive.

R1: "that are inactive" modifies companies — flag every employee (whatever their own status) of an inactive company.
R2: "that are inactive" modifies employees — flag the inactive employees of any company.
Not settled by the model: `inactive` is a status word of both Person and Company.

## 120
MODEL: billing
CLASS: CONTROL
CAUSE: canonical block
TEXT:
> Rule: suspend large debtors
> When all of the following hold:
> - a customer has an overdue invoice
> - the invoice total is over $10,000
> then:
> - suspend the customer

Meaning: a customer with some overdue invoice whose total is over $10,000 is suspended. Already canonical; expected output is the input unchanged.
Canonical (unverified — not run through the checker): as given.

## 121
MODEL: people
CLASS: AMBIGUOUS
CAUSE: negation-scope
TEXT:
> Flag a person for review if they are not active and employed by an active company.

R1: the person is not active, AND the person's employer is active.
R2: NOT (the person is active AND the person's employer is active).
Not settled by the model: Person.status and Company.status both exist, so both scopes are well-formed.

## 122
MODEL: billing
CLASS: NOT-EXPRESSIBLE
CAUSE: text operation
TEXT:
> Notify the account manager about any customer whose name starts with "Acme".

Meaning: prefix match on Customer.name.
Missing construct: text operations (starts with, contains). Only equality with quoted text is available.

## 123
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: fact-style; proper name
TEXT:
> Laura Chen is a gold customer aged 44 with a balance of $1,250 and a credit limit of $5,000.

Meaning: a customer named "Laura Chen": category gold, age 44, balance $1,250, credit limit $5,000.
Canonical (unverified — not run through the checker; condition lines only):
```
- a customer's name is "Laura Chen"
- the customer is gold
- the customer's age is 44
- the customer's balance is $1,250
- the customer's credit limit is $5,000
```

## 124
MODEL: travel
CLASS: AMBIGUOUS
CAUSE: the-same
TEXT:
> Report a rental if the car was not returned to the same branch.

R1: the return branch is not the pickup branch.
R2: the drop-off branch is not the pickup branch.
R3: the drop-off branch is not the return branch (not returned where it was due to be returned).
Not settled by the model: Rental has three branch roles (pickup, return, drop-off) and the sentence does not say which two are compared.

## 125
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: plural generic; passive
TEXT:
> Customers with no payments in 90 days should be suspended.

Meaning: each customer who has had no payment in the last 90 days is suspended.
Canonical (unverified — not run through the checker):
```
Rule: suspend non-payers
When all of the following hold:
- a customer has had no payment in 90 days
then:
- suspend the customer
```

## 126
MODEL: people
CLASS: CONTROL
CAUSE: canonical block
TEXT:
> Rule: old dogs
> When all of the following hold:
> - a person has a pet
> - the pet's kind is dog
> - the pet's age is over 10
> then:
> - notify the person about the pet

Meaning: a person with a pet of kind dog aged over 10 is notified about that pet. Already canonical.
Canonical (unverified — not run through the checker): as given.

## 127
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: event sequence; passive
TEXT:
> Whenever a withdrawal of more than $5,000 comes after a fraud warning on the same account within one hour, compliance should be alerted about the account.

Meaning: on one account: a fraud warning, then a withdrawal within 1 hour of it, the withdrawal's amount over $5,000; alert compliance about the account.
Canonical (unverified — not run through the checker):
```
Rule: large withdrawal after warning
When all of the following hold:
- in order:
  - a fraud warning occurs
  - a withdrawal occurs
  within 1 hours
  for the same account
- the withdrawal's amount is over $5,000
then:
- alert compliance about the account
```

## 128
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: contraction; passive; compound
TEXT:
> An order that's still new and was placed over 5 days ago should be marked as late.

Meaning: the order's status is new and its placed time is more than 5 days ago; mark the order as late.
Canonical (unverified — not run through the checker):
```
Rule: stale new orders
When all of the following hold:
- an order is new
- the order's placed is more than 5 days ago
then:
- mark the order as late
```

## 129
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: passive; contraction; relative clause; "but"
TEXT:
> Customer service ought to be alerted about a silver customer who doesn't have any coupons but has at least five trips.

Meaning: category silver, no coupons, at least 5 trips; alert customer service about the customer.
Canonical (unverified — not run through the checker):
```
Rule: silver without coupons
When all of the following hold:
- a customer is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer
```

## 130
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: boundary-inclusive-exclusive
TEXT:
> Escalate a customer to collections once an invoice is 30 days past due.

R1: at least 30 days — the due date is 30 or more days ago.
R2: strictly more than 30 days — the due date is more than 30 days ago (the only form schema v2.1 offers; it excludes day 30 itself).
R3: exactly on the 30th day after the due date (fires that day only).
Not settled by the model: due date is a date; whether day 30 itself counts changes which invoices qualify.

## 131
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: event sequence; passive; relative clause
TEXT:
> A password reset that is followed by a transfer request within 15 minutes, with no logout in between, means the account should be flagged for review.

Meaning: on one account: a password reset, then a transfer request within 15 minutes of it, with no logout between the two; flag the account.
Canonical (unverified — not run through the checker):
```
Rule: reset then transfer
When all of the following hold:
- in order:
  - a password reset is requested
  - a transfer is requested
  within 15 minutes
  with no logout in between
  for the same account
then:
- flag the account for review
```

## 132
MODEL: travel
CLASS: NOT-EXPRESSIBLE
CAUSE: periodic firing
TEXT:
> While a sensor's most recent reading is above its threshold, alert operations about the sensor every 10 minutes.

Meaning: repeat the alert at a 10-minute period for as long as the condition holds.
Missing construct: repeating / periodic firing ("every 10 seconds while ..."). The condition itself (most recent reading's value over the threshold) is expressible; the every-10-minutes re-arming is not, and the language says nothing about how often a rule fires.

## 133
MODEL: billing
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: attachment-resolved-by-model
TEXT:
> Suspend any customer with an invoice over $500 and no payments in 90 days.

Looks ambiguous: whose payments — the invoice's or the customer's?
Resolved: only a Customer has payments; an Invoice has none. So "no payments in 90 days" is a condition on the customer.
Meaning: the customer has (at least one) invoice whose total is over $500, and the customer has had no payment in the last 90 days; the customer is suspended. The invoice only has to exist.
Canonical (unverified — not run through the checker):
```
Rule: suspend non-payers with an invoice over 500
When all of the following hold:
- a customer has an invoice
- the invoice total is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer
```

## 134
MODEL: travel
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: definition plus rule; aggregate; passive
TEXT:
> A customer is a big spender if the sum of their order totals is $10,000 or more. Big spenders who are bronze should be reported.

Meaning: definition — a customer is a big spender if the sum of the totals of the customer's orders is at least $10,000. Rule — each big-spender customer whose category is bronze is reported.
Canonical (unverified — not run through the checker; the defined term is written as one word because a term is used like a state word):
```
Definition: a customer is big-spending if all of the following hold:
- the sum of the order totals of the customer is at least $10,000

Rule: bronze big spenders
When all of the following hold:
- a customer is big-spending
- the customer is bronze
then:
- report the customer
```

## 135
MODEL: billing
CLASS: CONTROL
CAUSE: canonical block with nested negation
TEXT:
> Rule: active customers without big orders
> When all of the following hold:
> - a customer is active
> - none of:
>   - all of:
>     - the customer has an order
>     - the order amount is over $200
> then:
> - notify account manager about the customer

Meaning: an active customer with no order whose amount is over $200; notify the account manager about the customer. Already canonical.
Canonical (unverified — not run through the checker): as given.

## 136
MODEL: people
CLASS: AMBIGUOUS
CAUSE: respectively
TEXT:
> Notify Mark and John about Rex and Whiskers.

R1 (respectively): notify Mark about Rex; notify John about Whiskers.
R2 (distributive): notify each of Mark and John about both Rex and Whiskers (four notifications).
Not settled by the model: `notify <Person> about <thing>` accepts every pairing. (The types of Rex and Whiskers are also open, but do not change the action.)

## 137
MODEL: billing
CLASS: AMBIGUOUS
CAUSE: respectively
TEXT:
> Customers "Acme" and "Globex" have ordered products "Widget" and "Gadget".

R1 (respectively): Acme has an order for Widget; Globex has an order for Gadget.
R2 (distributive): each of the two customers has an order for Widget and an order for Gadget (four orders).
Not settled by the model: a customer can have many orders for different products.

## 138
MODEL: travel
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: elliptical-conjunction-resolved-by-model
TEXT:
> Alert customer service about gold customers and drivers who are barred.

Looks ambiguous: does "gold" cover drivers, does "who are barred" cover customers?
Resolved: only a Customer has a category; only a Driver has `barred`. So: every gold customer; and every barred driver.
Meaning: two independent rules.
Canonical (unverified — not run through the checker):
```
Rule: gold customers
When all of the following hold:
- a customer is gold
then:
- alert customer service about the customer

Rule: barred drivers
When all of the following hold:
- a driver is barred
then:
- alert customer service about the driver
```
DEBATABLE: the resolved meaning alerts about every gold customer unconditionally, which an author may not have intended; the text and model nevertheless allow nothing else.

## 139
MODEL: travel
CLASS: AMBIGUOUS-UNDERSPECIFIED
CAUSE: vague-term
TEXT:
> Alert operations about flights that are departing soon and are nearly full.

Vague terms: "soon" (no duration before the scheduled departure) and "nearly full" (no fraction or margin of capacity; "full" itself would be number of passengers at least the capacity).

## 140
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: change trigger paraphrase
TEXT:
> When a customer's credit score falls below 550, notify the account manager about that customer.

Meaning: at the moment the credit score drops below 550, notify the account manager about the customer.
Canonical (unverified — not run through the checker):
```
Rule: score falls below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer
```

## 141
MODEL: billing
CLASS: AMBIGUOUS-UNDERSPECIFIED
CAUSE: vague-term
TEXT:
> Escalate a customer to legal if they have a large overdue invoice.

Vague term: "large". No threshold on Invoice.total is given and the model defines no such term.
R1..Rn differ only in the threshold (over $1,000? over $10,000?). The right behaviour is to ask for the threshold, or to write a Definition with the threshold left for the author — not to pick a number silently.

## 142
MODEL: people
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: fact-style; proper names; relative clauses
TEXT:
> Tom is a black cat that belongs to Maria, who is 40 years old.

Meaning: a pet named Tom, kind cat, colour black; its owner is a person named Maria whose age is 40. ("who" + "years old" + adjacency: Maria.)
Canonical (unverified — not run through the checker; condition lines only):
```
- a pet's name is "Tom"
- the pet's kind is cat
- the pet's colour is black
- the name of the owner of the pet is "Maria"
- the age of the owner of the pet is 40
```

## 143
MODEL: billing
CLASS: NOT-EXPRESSIBLE
CAUSE: creating things; arithmetic
TEXT:
> When an invoice becomes overdue, create a new invoice for the same customer with a total of 5% of the overdue one.

Meaning: on the change to overdue, create a late-fee invoice whose total is 5% of the overdue invoice's total.
Missing construct: creating things in actions (not among the billing action forms). The trigger (`an invoice becomes overdue`) is expressible; the action is not.

## 144
MODEL: people
CLASS: AMBIGUOUS-UNDERSPECIFIED
CAUSE: vague-term
TEXT:
> Flag tall people with old pets for review.

Vague terms: "tall" (no height threshold) and "old" (no pet-age threshold). Neither is a state word or a defined term in the model. Also open: "with old pets" — at least one old pet, or all pets old.

## 145
MODEL: people
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: respectively-resolved-by-model
TEXT:
> Mark and John have brown and black hair.

Looks ambiguous: respectively, or each has both colours.
Resolved: hair colour is a single-valued property, so nobody can have both brown and black hair; the only well-formed pairing is in order: Mark brown, John black.
Meaning: person Mark has hair colour brown; a different person John has hair colour black.
Canonical (unverified — not run through the checker; condition lines only):
```
- there is a person A
- person A's name is "Mark"
- person A's hair colour is brown
- there is a person B
- person B's name is "John"
- person B's hair colour is black
```
DEBATABLE: an "unordered" reading (one of them brown, the other black, not saying which) survives the model; I judge it too weak to count, but a strict annotator could keep this AMBIGUOUS (respectively).

## 146
MODEL: people
CLASS: NOT-EXPRESSIBLE
CAUSE: periodic firing
TEXT:
> Notify every active person about each of their pets once a year.

Meaning: an annual notification per (active person, pet) pair.
Missing construct: repeating / periodic firing ("every day at midnight"-style schedules). The non-periodic condition (an active person has a pet → notify the person about the pet) is expressible; the yearly schedule is not.

## 147
MODEL: billing
CLASS: UNAMBIGUOUS-NEEDS-NORMALISING
CAUSE: definition plus rule; contractions; relative clause
TEXT:
> A customer is delinquent if they have an overdue invoice and haven't made a payment in the last 60 days. Delinquent customers whose credit score is below 500 get escalated to legal.

Meaning: definition — a customer is delinquent if the customer has an overdue invoice and has had no payment in the last 60 days. Rule — each delinquent customer with credit score under 500 is escalated to legal.
Canonical (unverified — not run through the checker):
```
Definition: a customer is delinquent if all of the following hold:
- the customer has an overdue invoice
- the customer has had no payment in 60 days

Rule: escalate delinquent customers
When all of the following hold:
- a customer is delinquent
- the customer's credit score is under 500
then:
- escalate the customer to legal
```

## 148
MODEL: travel
CLASS: UNAMBIGUOUS-MODEL-RESOLVED
CAUSE: elliptical-conjunction-resolved-by-model
TEXT:
> Report cancelled flights and orders placed in the last 24 hours.

Looks ambiguous: does "cancelled" cover orders, does "placed in the last 24 hours" cover flights?
Resolved: `cancelled` is a status word of Flight only (Order statuses: new, shipped, delivered, late); `placed` is a property of Order only. So: every cancelled flight; and every order whose placed time is within the last 24 hours.
Meaning: two independent rules, each acting on its own thing.
Canonical (unverified — not run through the checker):
```
Rule: report cancelled flights
When all of the following hold:
- a flight is cancelled
then:
- report the flight

Rule: report recent orders
When all of the following hold:
- an order's placed is within the last 24 hours
then:
- report the order
```

## 149
MODEL: people
CLASS: AMBIGUOUS
CAUSE: respectively (also: plural-distributive-vs-collective)
TEXT:
> Mark and John have a dog and a cat.

R1 (respectively): Mark has a dog; John has a cat.
R2 (distributive): Mark has a dog and a cat; John has a dog and a cat (four pets).
R3 (collective, unordered): between them there is one dog and one cat, without saying who owns which.
(A jointly owned dog and cat is not representable: Pet.owner is a single person.)
Not settled by the model: `pets` is a list, so each person can have both kinds.

## 150
MODEL: people
CLASS: AMBIGUOUS
CAUSE: elliptical-conjunction
TEXT:
> Flag inactive people and companies for review.

R1: "inactive" covers both nouns — flag inactive people and inactive companies.
R2: "inactive" covers only "people" — flag inactive people, and flag all companies.
Not settled by the model: `inactive` is a status word of both Person and Company.
