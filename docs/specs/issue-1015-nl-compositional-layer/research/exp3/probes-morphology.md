# Morphology probes (round 5)

Probe rules for plurals, verb agreement, pronouns, possessives, tense, determiners and surface variants. Each section is one minimal rule. `expect` is the outcome a sensible checker should give, written before any run; it is not a prediction of current behaviour. Default model: billing. The probe model `morph` is defined below (the `Plural forms:` line is the per-model override read by the experiment1015e layer; the experiment1015d loader ignores it).

MODEL-DEF: morph

```
# Data model: morph

## Entities

- **Person**: name (text), age (number), children (list of Child), addresses (list of Address), categories (list of Category), equipment (list of Equipment), series (list of Series), criteria (list of Criterion)
- **Child**: name (text), age (number), parent (Person)
- **Address**: city (text), person (Person)
- **Category**: name (text), person (Person)
- **Equipment**: value (money), person (Person)
- **Series**: name (text), person (Person)
- **Criterion**: name (text), person (Person)
- **Bus**: capacity (number), statuses (list of Status)
- **Status**: code (text), bus (Bus)

Plural forms: criterion/criteria

## Actions

- `report <thing>`
```

MODEL-DEF: person

```
# Data model: person

## Entities

- **Person**: name (text), hair colour (brown | black | blond | red | grey), eye colour (brown | blue | green), status (active | inactive), height (number)

## Actions

- `report <thing>`
```

## N01
> cat: 1 noun plurals
> expect: ACCEPT — regular plural after 'no'
MODEL: billing
Rule: n01
When all of the following hold:
- a customer has no invoices
then:
- suspend the customer

## N02
> cat: 1 noun plurals
> expect: ACCEPT — regular plural after a count
MODEL: billing
Rule: n02
When all of the following hold:
- a customer has at least 3 overdue invoices
then:
- suspend the customer

## N03
> cat: 1 noun plurals
> expect: ACCEPT — plural property in an aggregate
MODEL: billing
Rule: n03
When all of the following hold:
- there is a customer
- the sum of the invoice totals of the customer is over $10,000
then:
- suspend the customer

## N04
> cat: 1 noun plurals
> expect: ACCEPT — -y / -ies plural
MODEL: morph
Rule: n04
When all of the following hold:
- a person has at least 2 categories
then:
- report the person

## N05
> cat: 1 noun plurals
> expect: ACCEPT — -s / -es plural (addresses)
MODEL: morph
Rule: n05
When all of the following hold:
- a person has at least 2 addresses
then:
- report the person

## N06
> cat: 1 noun plurals
> expect: ACCEPT — -s / -es plural (statuses, buses)
MODEL: morph
Rule: n06
When all of the following hold:
- a bus has at least 2 statuses
- the number of buses is at least 2
then:
- report the bus

## N07
> cat: 1 noun plurals
> expect: ACCEPT — singular of -es / -ies nouns
MODEL: morph
Rule: n07
When all of the following hold:
- a person has an address
- the person has a category
- a bus has a status
then:
- report the person

## N08
> cat: 1 noun plurals
> expect: ACCEPT — irregular plural children
MODEL: morph
Rule: n08
When all of the following hold:
- a person has at least 2 children
then:
- report the person

## N09
> cat: 1 noun plurals
> expect: REJECT — 'childs' is not a word; rewrite to 'children'
MODEL: morph
Rule: n09
When all of the following hold:
- a person has at least 2 childs
then:
- report the person

## N10
> cat: 1 noun plurals
> expect: ACCEPT — irregular plural people as a global count
MODEL: morph
Rule: n10
When all of the following hold:
- there is a person A
- the number of people is at least 3
then:
- report person A

## N11
> cat: 1 noun plurals
> expect: ACCEPT — singular of an irregular noun
MODEL: morph
Rule: n11
When all of the following hold:
- a person has a child
- the child's age is under 5
then:
- report the child

## N12
> cat: 1 noun plurals
> expect: ACCEPT — per-model irregular (criterion / criteria)
MODEL: morph
Rule: n12
When all of the following hold:
- a person has at least 2 criteria
- the person has a criterion
then:
- report the person

## N13
> cat: 1 noun plurals
> expect: ACCEPT — uncountable noun after a count
MODEL: morph
Rule: n13
When all of the following hold:
- a person has at least 2 equipment
then:
- report the person

## N14
> cat: 1 noun plurals
> expect: REJECT — 'equipments' is not a word
MODEL: morph
Rule: n14
When all of the following hold:
- a person has at least 2 equipments
then:
- report the person

## N15
> cat: 1 noun plurals
> expect: ACCEPT — same-form plural (series)
MODEL: morph
Rule: n15
When all of the following hold:
- a person has at least 2 series
then:
- report the person

## N16
> cat: 1 noun plurals
> expect: ACCEPT — same-form singular (a series)
MODEL: morph
Rule: n16
When all of the following hold:
- a person has a series
- the series's name is "X"
then:
- report the person

## N17
> cat: 1 noun plurals
> expect: REJECT — plural where singular is required; rewrite 'an overdue invoice'
MODEL: billing
Rule: n17
When all of the following hold:
- a customer has an overdue invoices
then:
- suspend the customer

## N18
> cat: 1 noun plurals
> expect: REJECT — singular after a count of 3; rewrite 'invoices'
MODEL: billing
Rule: n18
When all of the following hold:
- a customer has at least 3 overdue invoice
then:
- suspend the customer

## N19
> cat: 1 noun plurals
> expect: ACCEPT — count of 1 with singular
MODEL: billing
Rule: n19
When all of the following hold:
- a customer has exactly 1 overdue invoice
then:
- suspend the customer

## N20
> cat: 1 noun plurals
> expect: REJECT — count of 1 with plural; rewrite 'invoice'
MODEL: billing
Rule: n20
When all of the following hold:
- a customer has exactly 1 overdue invoices
then:
- suspend the customer

## N21
> cat: 1 noun plurals
> expect: REJECT — plural type as subject: no plural reference; advise none of / has no
MODEL: billing
Rule: n21
When all of the following hold:
- a customer has an invoice
- the invoices are overdue
then:
- suspend the customer

## N22
> cat: 1 noun plurals
> expect: REJECT — universal over a plural subject; advise the negation
MODEL: billing
Rule: n22
When all of the following hold:
- there is a customer
- all invoices of the customer are paid
then:
- suspend the customer

## N23
> cat: 1 noun plurals
> expect: ACCEPT — singular after 'no' is also grammatical
MODEL: billing
Rule: n23
When all of the following hold:
- a customer has no invoice
then:
- suspend the customer

## N24
> cat: 1 noun plurals
> expect: REJECT — singular in 'the number of'; rewrite 'invoices'
MODEL: billing
Rule: n24
When all of the following hold:
- there is a customer
- the number of invoice of the customer is over 3
then:
- suspend the customer

## N25
> cat: 1 noun plurals
> expect: REJECT — list as subject of a state; advise a count or none of
MODEL: billing
Rule: n25
When all of the following hold:
- there is a customer
- the customer's invoices are overdue
then:
- suspend the customer

## N26
> cat: 1 noun plurals
> expect: REJECT — singular of an irregular noun after a count of 2; rewrite 'children'
MODEL: morph
Rule: n26
When all of the following hold:
- a person has at least 2 child
then:
- report the person

## V01
> cat: 2 verb agreement
> expect: REJECT — have with a singular subject; rewrite 'has'
MODEL: billing
Rule: v01
When all of the following hold:
- a customer have an overdue invoice
then:
- suspend the customer

## V02
> cat: 2 verb agreement
> expect: REJECT — are with a singular subject; rewrite 'is'
MODEL: billing
Rule: v02
When all of the following hold:
- there is an invoice
- the invoice total are over $500
then:
- notify account manager about the invoice

## V03
> cat: 2 verb agreement
> expect: ACCEPT — 'there are no' with a plural noun is correct English
MODEL: billing
Rule: v03
When all of the following hold:
- there is an account
- there are no suspended customers
then:
- flag the account for review

## V04
> cat: 2 verb agreement
> expect: REJECT — 'there are a'; rewrite 'there is a'
MODEL: billing
Rule: v04
When all of the following hold:
- there are a customer
then:
- suspend the customer

## V05
> cat: 2 verb agreement
> expect: REJECT — 'there is no' with a plural noun; rewrite
MODEL: billing
Rule: v05
When all of the following hold:
- there is an account
- there is no suspended customers
then:
- flag the account for review

## V06
> cat: 2 verb agreement
> expect: REJECT — exceed with a singular subject; rewrite 'exceeds'
MODEL: billing
Rule: v06
When all of the following hold:
- there is an invoice
- the invoice total exceed $500
then:
- notify account manager about the invoice

## V07
> cat: 2 verb agreement
> expect: REJECT — equal with a singular subject; rewrite 'equals'
MODEL: billing
Rule: v07
When all of the following hold:
- there is an invoice
- the invoice total equal $500
then:
- notify account manager about the invoice

## V08
> cat: 2 verb agreement
> expect: REJECT — event verb fail; rewrite 'a login fails'
MODEL: billing
Rule: v08
When all of the following hold:
- in order:
  - a login fail
  - a transfer is requested
then:
- flag the account for review

## V09
> cat: 2 verb agreement
> expect: REJECT — plural event subject; rewrite 'a login fails'
MODEL: billing
Rule: v09
When all of the following hold:
- in order:
  - 3 or more times: logins fail
  - a transfer is requested
then:
- flag the account for review

## V10
> cat: 2 verb agreement
> expect: ACCEPT — have with a coordinated subject (existing form)
MODEL: billing
Rule: v10
When all of the following hold:
- there is a payment A
- there is a payment B
- payment A and payment B have different dates
then:
- notify compliance about payment A

## V11
> cat: 2 verb agreement
> expect: REJECT — has with a coordinated subject; rewrite 'have'
MODEL: billing
Rule: v11
When all of the following hold:
- there is a payment A
- there is a payment B
- payment A and payment B has the same customer
then:
- notify compliance about payment A

## V12
> cat: 2 verb agreement
> expect: REJECT — do not with a singular subject; rewrite 'does not'
MODEL: billing
Rule: v12
When all of the following hold:
- there is an invoice
- the invoice total do not equal $500
then:
- notify account manager about the invoice

## V13
> cat: 2 verb agreement
> expect: ACCEPT — does not equal (existing form)
MODEL: billing
Rule: v13
When all of the following hold:
- there is an invoice
- the invoice total does not equal $500
then:
- notify account manager about the invoice

## V14
> cat: 2 verb agreement
> expect: REJECT — are with a singular thing; rewrite 'is'
MODEL: billing
Rule: v14
When all of the following hold:
- a customer are active
then:
- suspend the customer

## V15
> cat: 2 verb agreement
> expect: ACCEPT — plural noun after 'has had no'
MODEL: billing
Rule: v15
When all of the following hold:
- there is a customer
- the customer has had no payments in 90 days
then:
- suspend the customer

## V16
> cat: 2 verb agreement
> expect: REJECT — have had with a singular subject; rewrite 'has had'
MODEL: billing
Rule: v16
When all of the following hold:
- there is a customer
- the customer have had no payment in 90 days
then:
- suspend the customer

## V17
> cat: 2 verb agreement
> expect: REJECT — 'there are' with a singular noun after no; rewrite 'there is no' or the plural
MODEL: billing
Rule: v17
When all of the following hold:
- there is an account
- there are no suspended customer
then:
- flag the account for review

## V18
> cat: 2 verb agreement
> expect: REJECT — become with a singular subject; rewrite 'becomes'
MODEL: billing
Rule: v18
When all of the following hold:
- an invoice become paid
then:
- notify account manager about the invoice

## P01
> cat: 3 pronouns
> expect: REJECT — it, one possible referent: suggest 'the invoice is overdue'
MODEL: billing
Rule: p01
When all of the following hold:
- there is an invoice
- it is overdue
then:
- notify account manager about the invoice

## P02
> cat: 3 pronouns
> expect: REJECT — it, two things in scope but one of a compatible type: suggest 'the invoice'
MODEL: billing
Rule: p02
When all of the following hold:
- a customer has an invoice
- it is overdue
then:
- notify account manager about the invoice

## P03
> cat: 3 pronouns
> expect: REJECT — its, two compatible referents (order, payment): list both, no guess
MODEL: billing
Rule: p03
When all of the following hold:
- a customer has an order
- the customer has a payment
- its amount is over $500
then:
- notify account manager about the customer

## P04
> cat: 3 pronouns
> expect: REJECT — its, one referent: suggest 'the invoice's total'
MODEL: billing
Rule: p04
When all of the following hold:
- there is an invoice
- its total is over $500
then:
- notify account manager about the invoice

## P05
> cat: 3 pronouns
> expect: REJECT — their (singular they): suggest 'the customer's credit score'
MODEL: billing
Rule: p05
When all of the following hold:
- a customer has an invoice
- their credit score is under 500
then:
- notify account manager about the customer

## P06
> cat: 3 pronouns
> expect: REJECT — they are: suggest 'the customer is suspended'
MODEL: billing
Rule: p06
When all of the following hold:
- a customer has an invoice
- they are suspended
then:
- notify account manager about the customer

## P07
> cat: 3 pronouns
> expect: REJECT — them in an action: suggest 'suspend the customer'
MODEL: billing
Rule: p07
When all of the following hold:
- a customer has an overdue invoice
then:
- suspend them

## P08
> cat: 3 pronouns
> expect: REJECT — this alone: suggest 'the invoice'
MODEL: billing
Rule: p08
When all of the following hold:
- there is an invoice
- this is overdue
then:
- notify account manager about the invoice

## P09
> cat: 3 pronouns
> expect: REJECT — that + noun: suggest 'the invoice'
MODEL: billing
Rule: p09
When all of the following hold:
- there is an invoice
- that invoice is overdue
then:
- notify account manager about the invoice

## P10
> cat: 3 pronouns
> expect: REJECT — those + plural noun, two candidates: list invoice A, invoice B
MODEL: billing
Rule: p10
When all of the following hold:
- a customer has an invoice A
- the customer has an invoice B
- those invoices are overdue
then:
- notify account manager about the customer

## P11
> cat: 3 pronouns
> expect: REJECT — his: suggest 'the customer's credit score'
MODEL: billing
Rule: p11
When all of the following hold:
- a customer has a payment
- his credit score is under 500
then:
- notify account manager about the customer

## P12
> cat: 3 pronouns
> expect: REJECT — her (possessive): suggest 'the customer's last payment date'
MODEL: billing
Rule: p12
When all of the following hold:
- a customer has a payment
- her last payment date is more than 90 days ago
then:
- notify account manager about the customer

## P13
> cat: 3 pronouns
> expect: REJECT — he / she: suggest 'the customer'
MODEL: billing
Rule: p13
When all of the following hold:
- a customer has a payment
- she is suspended
then:
- notify account manager about the customer

## P14
> cat: 3 pronouns
> expect: REJECT — itself: name the thing
MODEL: billing
Rule: p14
When all of the following hold:
- there is an order A
- the product of order A is not itself
then:
- notify compliance about order A

## P15
> cat: 3 pronouns
> expect: REJECT — the former / the latter: list candidates, never pick by order
MODEL: billing
Rule: p15
When all of the following hold:
- a customer has an invoice A
- the customer has an invoice B
- the former is overdue
- the latter is paid
then:
- notify account manager about the customer

## P16
> cat: 3 pronouns
> expect: REJECT — another one: suggest 'another order'
MODEL: billing
Rule: p16
When all of the following hold:
- a customer has an order
- the customer has another one
then:
- notify account manager about the customer

## P17
> cat: 3 pronouns
> expect: REJECT — such: advise a Definition
MODEL: billing
Rule: p17
When all of the following hold:
- a customer has an overdue invoice
- the customer has no other such invoices
then:
- notify account manager about the customer

## P18
> cat: 3 pronouns
> expect: REJECT — the same without a noun: name the property
MODEL: billing
Rule: p18
When all of the following hold:
- there is a payment A
- there is a payment B
- payment A and payment B have the same
then:
- notify compliance about payment A

## P19
> cat: 3 pronouns
> expect: REJECT — both: one line per thing
MODEL: billing
Rule: p19
When all of the following hold:
- a customer has an invoice A
- the customer has an invoice B
- both are overdue
then:
- notify account manager about the customer

## P20
> cat: 3 pronouns
> expect: REJECT — each: unsupported universal (existing advice)
MODEL: billing
Rule: p20
When all of the following hold:
- there is a customer
- each invoice of the customer is paid
then:
- notify account manager about the customer

## P21
> cat: 3 pronouns
> expect: REJECT — either / neither: advise any of / none of
MODEL: billing
Rule: p21
When all of the following hold:
- a customer has an invoice A
- the customer has an invoice B
- either invoice is overdue
- neither invoice is paid
then:
- notify account manager about the customer

## P22
> cat: 3 pronouns
> expect: REJECT — it in an action, one referent: suggest 'flag the account for review'
MODEL: billing
Rule: p22
When all of the following hold:
- an account's balance rises above $10,000
then:
- flag it for review

## P23
> cat: 3 pronouns
> expect: REJECT — it with nothing in scope: say so
MODEL: billing
Rule: p23
When all of the following hold:
- it is overdue
then:
- suspend the customer

## P24
> cat: 3 pronouns
> expect: REJECT — it, two referents of compatible type (customer and invoice both have a status): list both
MODEL: billing
Rule: p24
When all of the following hold:
- a customer has an invoice
- it becomes closed
- its status is not pending
then:
- notify account manager about the customer

## S01
> cat: 4 possessives
> expect: ACCEPT — possessive on an introduction (schema form)
MODEL: billing
Rule: s01
When all of the following hold:
- a customer's credit score is under 500
then:
- suspend the customer

## S02
> cat: 4 possessives
> expect: ACCEPT — possessive on a labelled thing
MODEL: billing
Rule: s02
When all of the following hold:
- a customer A has an order C
- customer A's credit score is under 500
then:
- suspend customer A

## S03
> cat: 4 possessives
> expect: ACCEPT — chained possessive
MODEL: billing
Rule: s03
When all of the following hold:
- there is an invoice
- the invoice's customer's name is "Acme"
then:
- notify account manager about the invoice

## S04
> cat: 4 possessives
> expect: REJECT — plural possessive: no plural reference; suggest 'the customer's'
MODEL: billing
Rule: s04
When all of the following hold:
- there is a customer
- the customers' credit score is under 500
then:
- suspend the customer

## S05
> cat: 4 possessives
> expect: REJECT — 'of the customer's invoices': rewrite 'the number of invoices of the customer'
MODEL: billing
Rule: s05
When all of the following hold:
- there is a customer
- the number of the customer's invoices is at least 3
then:
- suspend the customer

## S06
> cat: 4 possessives
> expect: ACCEPT — of + possessive mixed
MODEL: billing
Rule: s06
When all of the following hold:
- there is an invoice
- the credit score of the invoice's customer is under 500
then:
- notify account manager about the invoice

## S07
> cat: 4 possessives
> expect: REJECT — missing apostrophe; suggest 'the customer's credit score'
MODEL: billing
Rule: s07
When all of the following hold:
- there is a customer
- the customers credit score is under 500
then:
- suspend the customer

## S08
> cat: 4 possessives
> expect: REJECT — possessive into a list ('a customer's invoice'): advise 'a customer has an overdue invoice'
MODEL: billing
Rule: s08
When all of the following hold:
- a customer's invoice is overdue
then:
- suspend the customer

## S09
> cat: 4 possessives
> expect: ACCEPT — typographic apostrophe
MODEL: billing
Rule: s09
When all of the following hold:
- there is a customer
- the customer’s credit score is under 500
then:
- suspend the customer

## S10
> cat: 4 possessives
> expect: ACCEPT — possessive after a selection
MODEL: billing
Rule: s10
When all of the following hold:
- there is a customer
- the most recent payment of the customer's amount is under $100
then:
- suspend the customer

## T01
> cat: 5 tense and aspect
> expect: REJECT — was: name 'is'
MODEL: billing
Rule: t01
When all of the following hold:
- there is an invoice
- the invoice was overdue
then:
- notify account manager about the invoice

## T02
> cat: 5 tense and aspect
> expect: REJECT — has been: name 'is'
MODEL: billing
Rule: t02
When all of the following hold:
- there is an invoice
- the invoice has been overdue
then:
- notify account manager about the invoice

## T03
> cat: 5 tense and aspect
> expect: REJECT — had: name 'has' (and 'has had ... in <duration>' for the past)
MODEL: billing
Rule: t03
When all of the following hold:
- a customer had an overdue invoice
then:
- suspend the customer

## T04
> cat: 5 tense and aspect
> expect: REJECT — will be: no future; name 'is'
MODEL: billing
Rule: t04
When all of the following hold:
- there is an invoice
- the invoice will be overdue
then:
- notify account manager about the invoice

## T05
> cat: 5 tense and aspect
> expect: REJECT — would be: name 'is'
MODEL: billing
Rule: t05
When all of the following hold:
- there is an invoice
- the invoice total would be over $500
then:
- notify account manager about the invoice

## T06
> cat: 5 tense and aspect
> expect: REJECT — should be: obligation; name 'is'
MODEL: billing
Rule: t06
When all of the following hold:
- there is an invoice
- the invoice should be paid
then:
- notify account manager about the invoice

## T07
> cat: 5 tense and aspect
> expect: REJECT — must be: obligation; name 'is'
MODEL: billing
Rule: t07
When all of the following hold:
- there is an invoice
- the invoice must be paid
then:
- notify account manager about the invoice

## T08
> cat: 5 tense and aspect
> expect: REJECT — can / may be: name 'is'
MODEL: billing
Rule: t08
When all of the following hold:
- there is an invoice
- the invoice can be overdue
- the invoice may be paid
then:
- notify account manager about the invoice

## T09
> cat: 5 tense and aspect
> expect: REJECT — is being: name 'becomes' or 'is'
MODEL: billing
Rule: t09
When all of the following hold:
- there is an invoice
- the invoice is being paid
then:
- notify account manager about the invoice

## T10
> cat: 5 tense and aspect
> expect: REJECT — has become: name 'becomes'
MODEL: billing
Rule: t10
When all of the following hold:
- an invoice has become paid
then:
- notify account manager about the invoice

## T11
> cat: 5 tense and aspect
> expect: ACCEPT — becomes (schema form)
MODEL: billing
Rule: t11
When all of the following hold:
- an invoice becomes paid
then:
- notify account manager about the invoice

## T12
> cat: 5 tense and aspect
> expect: REJECT — failed: name 'a login fails'
MODEL: billing
Rule: t12
When all of the following hold:
- in order:
  - a login failed
  - a transfer is requested
then:
- flag the account for review

## T13
> cat: 5 tense and aspect
> expect: ACCEPT — fails (model form)
MODEL: billing
Rule: t13
When all of the following hold:
- in order:
  - a login fails
  - a transfer is requested
then:
- flag the account for review

## T14
> cat: 5 tense and aspect
> expect: REJECT — no longer: suggest 'not: the customer is active' / 'is not active'
MODEL: billing
Rule: t14
When all of the following hold:
- there is a customer
- the customer is no longer active
then:
- suspend the customer

## T15
> cat: 5 tense and aspect
> expect: REJECT — still: suggest the line without it
MODEL: billing
Rule: t15
When all of the following hold:
- there is an invoice
- the invoice is still overdue
then:
- notify account manager about the invoice

## T16
> cat: 5 tense and aspect
> expect: REJECT — already: suggest the line without it
MODEL: billing
Rule: t16
When all of the following hold:
- there is an invoice
- the invoice is already paid
then:
- notify account manager about the invoice

## T17
> cat: 5 tense and aspect
> expect: REJECT — never: suggest 'the customer has no payments'
MODEL: billing
Rule: t17
When all of the following hold:
- there is a customer
- the customer has never had a payment
then:
- suspend the customer

## T18
> cat: 5 tense and aspect
> expect: REJECT — dropped: name 'drops below'
MODEL: billing
Rule: t18
When all of the following hold:
- a customer's credit score dropped below 500
then:
- suspend the customer

## T19
> cat: 5 tense and aspect
> expect: ACCEPT — has had ... in <duration> (schema form of the past)
MODEL: billing
Rule: t19
When all of the following hold:
- there is a customer
- the customer has had a payment in 30 days
then:
- suspend the customer

## T20
> cat: 5 tense and aspect
> expect: REJECT — were: name 'is'
MODEL: billing
Rule: t20
When all of the following hold:
- there is an invoice
- the invoice total were over $500
then:
- notify account manager about the invoice

## D01
> cat: 6 articles and determiners
> expect: REJECT — missing article on an introduction; suggest 'a customer'
MODEL: billing
Rule: d01
When all of the following hold:
- customer has an overdue invoice
then:
- suspend the customer

## D02
> cat: 6 articles and determiners
> expect: REJECT — any: suggest 'an'
MODEL: billing
Rule: d02
When all of the following hold:
- there is a customer
- the customer has any overdue invoice
then:
- suspend the customer

## D03
> cat: 6 articles and determiners
> expect: REJECT — some: suggest 'an overdue invoice'
MODEL: billing
Rule: d03
When all of the following hold:
- there is a customer
- the customer has some overdue invoices
then:
- suspend the customer

## D04
> cat: 6 articles and determiners
> expect: REJECT — every: unsupported universal (existing advice)
MODEL: billing
Rule: d04
When all of the following hold:
- every customer has an invoice
then:
- suspend the customer

## D05
> cat: 6 articles and determiners
> expect: REJECT — all: unsupported universal (existing advice)
MODEL: billing
Rule: d05
When all of the following hold:
- all customers are active
then:
- suspend the customer

## D06
> cat: 6 articles and determiners
> expect: REJECT — no as subject determiner; suggest 'there is no suspended customer'
MODEL: billing
Rule: d06
When all of the following hold:
- there is an account
- no customer is suspended
then:
- flag the account for review

## D07
> cat: 6 articles and determiners
> expect: ACCEPT — a / an mismatch is harmless noise
MODEL: billing
Rule: d07
When all of the following hold:
- there is a invoice
- an customer is active
then:
- notify account manager about the invoice

## D08
> cat: 6 articles and determiners
> expect: ACCEPT — 'the' before a labelled thing is harmless noise
MODEL: billing
Rule: d08
When all of the following hold:
- a customer A has an order C
- the customer A is active
then:
- suspend customer A

## D09
> cat: 6 articles and determiners
> expect: REJECT — bare plural; suggest 'an overdue invoice'
MODEL: billing
Rule: d09
When all of the following hold:
- a customer has overdue invoices
then:
- suspend the customer

## D10
> cat: 6 articles and determiners
> expect: REJECT — missing article on a reference; suggest 'the invoice'
MODEL: billing
Rule: d10
When all of the following hold:
- a customer has an invoice
- invoice is overdue
then:
- suspend the customer

## D11
> cat: 6 articles and determiners
> expect: REJECT — bare number: at least or exactly? ask, never guess
MODEL: billing
Rule: d11
When all of the following hold:
- a customer has 3 overdue invoices
then:
- suspend the customer

## D12
> cat: 6 articles and determiners
> expect: REJECT — 'one' as article; suggest 'a customer'
MODEL: billing
Rule: d12
When all of the following hold:
- there is one customer
then:
- suspend the customer

## C01
> cat: 7 number and case variants
> expect: ACCEPT — capitalised first word
MODEL: billing
Rule: c01
When all of the following hold:
- There is an invoice
- The invoice is overdue
then:
- notify account manager about the invoice

## C02
> cat: 7 number and case variants
> expect: ACCEPT — state word in capitals
MODEL: billing
Rule: c02
When all of the following hold:
- there is an invoice
- the invoice is OVERDUE
then:
- notify account manager about the invoice

## C03
> cat: 7 number and case variants
> expect: ACCEPT — trailing full stop
MODEL: billing
Rule: c03
When all of the following hold:
- there is an invoice.
- the invoice is overdue.
then:
- notify account manager about the invoice.

## C04
> cat: 7 number and case variants
> expect: ACCEPT — repeated spaces
MODEL: billing
Rule: c04
When all of the following hold:
- there is an  invoice
- the  invoice   is overdue
then:
- notify account manager about the invoice

## C05
> cat: 7 number and case variants
> expect: ACCEPT — money without separator
MODEL: billing
Rule: c05
When all of the following hold:
- there is an invoice
- the invoice total is over $10000
then:
- notify account manager about the invoice

## C06
> cat: 7 number and case variants
> expect: ACCEPT — money with separator
MODEL: billing
Rule: c06
When all of the following hold:
- there is an invoice
- the invoice total is over $10,000
then:
- notify account manager about the invoice

## C07
> cat: 7 number and case variants
> expect: REJECT — '10,000 dollars'; rewrite '$10,000'
MODEL: billing
Rule: c07
When all of the following hold:
- there is an invoice
- the invoice total is over 10,000 dollars
then:
- notify account manager about the invoice

## C08
> cat: 7 number and case variants
> expect: REJECT — '10k' / '$10k'; rewrite '$10,000'
MODEL: billing
Rule: c08
When all of the following hold:
- there is an invoice
- the invoice total is over $10k
then:
- notify account manager about the invoice

## C09
> cat: 7 number and case variants
> expect: REJECT — duration in words; rewrite '90 days'
MODEL: billing
Rule: c09
When all of the following hold:
- there is a customer
- the customer has had no payment in ninety days
then:
- suspend the customer

## C10
> cat: 7 number and case variants
> expect: ACCEPT — 1 day
MODEL: billing
Rule: c10
When all of the following hold:
- there is a customer
- the customer has had no payment in 1 day
then:
- suspend the customer

## C11
> cat: 7 number and case variants
> expect: REJECT — 1 days; rewrite '1 day' (same policy as N20)
MODEL: billing
Rule: c11
When all of the following hold:
- there is a customer
- the customer has had no payment in 1 days
then:
- suspend the customer

## C12
> cat: 7 number and case variants
> expect: ACCEPT — whole line in capitals must not be mis-parsed
MODEL: billing
Rule: c12
When all of the following hold:
- A CUSTOMER HAS AN OVERDUE INVOICE
then:
- suspend the customer

## C13
> cat: 7 number and case variants
> expect: REJECT — malformed digit grouping
MODEL: billing
Rule: c13
When all of the following hold:
- there is an invoice
- the invoice total is over $10,00
then:
- notify account manager about the invoice

## C14
> cat: 7 number and case variants
> expect: REJECT — count in words; rewrite '3'
MODEL: billing
Rule: c14
When all of the following hold:
- a customer has at least three overdue invoices
then:
- suspend the customer

## C15
> cat: 7 number and case variants
> expect: ACCEPT — quoted text keeps its case
MODEL: billing
Rule: c15
When all of the following hold:
- there is a customer
- the customer's name is "ACME Corp"
then:
- suspend the customer

## C16
> cat: 7 number and case variants
> expect: REJECT — 90 day (singular unit after 90); rewrite '90 days'
MODEL: billing
Rule: c16
When all of the following hold:
- there is a customer
- the customer has had no payment in 90 day
then:
- suspend the customer

## C17
> cat: 7 number and case variants
> expect: ACCEPT — capitalised type word mid-line
MODEL: billing
Rule: c17
When all of the following hold:
- there is an Invoice
- the Invoice total is over $500
then:
- notify account manager about the invoice

## Q01
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — contraction isn't = is not
MODEL: billing
Rule: q01
When all of the following hold:
- there is an invoice
- the invoice isn't paid
then:
- notify account manager about the invoice

## Q02
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — greater than = more than = over
MODEL: billing
Rule: q02
When all of the following hold:
- there is an invoice
- the invoice total is greater than $500
then:
- notify account manager about the invoice

## Q03
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — doesn't have any = has no
MODEL: billing
Rule: q03
When all of the following hold:
- there is a customer
- the customer doesn't have any overdue invoices
then:
- suspend the customer

## Q04
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — does not have any = has no
MODEL: billing
Rule: q04
When all of the following hold:
- there is a customer
- the customer does not have any payments
then:
- suspend the customer

## Q05
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — does not have an = has no
MODEL: billing
Rule: q05
When all of the following hold:
- there is a customer
- the customer does not have an overdue invoice
then:
- suspend the customer

## Q06
> cat: 8 paraphrases (Part C)
> expect: REJECT — 'not yet' is aspect, like still / already: reject, suggest 'is not paid'
MODEL: billing
Rule: q06
When all of the following hold:
- there is an invoice
- the invoice is not yet paid
then:
- notify account manager about the invoice

## Q07
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — event verb, perfect passive: same event
MODEL: billing
Rule: q07
When all of the following hold:
- in order:
  - a transfer has been approved
  - a transfer is requested
then:
- flag the account for review

## Q08
> cat: 8 paraphrases (Part C)
> expect: REJECT — passive action with the object as subject: word order differs, not inflection
MODEL: billing
Rule: q08
When all of the following hold:
- a customer has an overdue invoice
then:
- the customer gets escalated to collections

## Q09
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — more than or equal to = at least
MODEL: billing
Rule: q09
When all of the following hold:
- there is an invoice
- the invoice total is more than or equal to $500
then:
- notify account manager about the invoice

## Q10
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — no fewer than = at least
MODEL: billing
Rule: q10
When all of the following hold:
- there is a customer
- the customer has no fewer than 3 overdue invoices
then:
- suspend the customer

## Q11
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — no more than = at most
MODEL: billing
Rule: q11
When all of the following hold:
- there is a customer
- the customer has no more than 2 overdue invoices
then:
- suspend the customer

## Q12
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — no less than = at least
MODEL: billing
Rule: q12
When all of the following hold:
- there is an invoice
- the invoice total is no less than $500
then:
- notify account manager about the invoice

## Q13
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — fewer than = less than
MODEL: billing
Rule: q13
When all of the following hold:
- there is a customer
- the number of invoices of the customer is fewer than 3
then:
- suspend the customer

## Q14
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — action verb inflection
MODEL: billing
Rule: q14
When all of the following hold:
- a customer has an overdue invoice
then:
- escalates the customer to collections

## Q15
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — action verb inflection (-ing)
MODEL: billing
Rule: q15
When all of the following hold:
- a customer has an overdue invoice
then:
- escalating the customer to legal

## Q16
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — ignorable 'please'
MODEL: billing
Rule: q16
When all of the following hold:
- a customer has an overdue invoice
then:
- please suspend the customer

## Q17
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — ignorable 'currently'
MODEL: billing
Rule: q17
When all of the following hold:
- there is a customer
- the customer is currently suspended
then:
- suspend the customer

## Q18
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — ignorable 'also'
MODEL: billing
Rule: q18
When all of the following hold:
- a customer has an overdue invoice
then:
- also notify account manager about the customer

## Q19
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — ignorable trailing 'as well'
MODEL: billing
Rule: q19
When all of the following hold:
- a customer has an overdue invoice
then:
- notify compliance about the customer as well

## Q20
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — event verb past: same event (decision: event tense does not change meaning)
MODEL: billing
Rule: q20
When all of the following hold:
- in order:
  - a login failed
  - a transfer is requested
then:
- flag the account for review

## Q21
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — event verb perfect
MODEL: billing
Rule: q21
When all of the following hold:
- in order:
  - a login has failed
  - a transfer is requested
then:
- flag the account for review

## Q22
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — event passive past
MODEL: billing
Rule: q22
When all of the following hold:
- in order:
  - a transfer was requested
  - a transfer is requested
then:
- flag the account for review

## Q23
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — is not equal to = is not
MODEL: billing
Rule: q23
When all of the following hold:
- there is an invoice
- the invoice total is not equal to $500
then:
- notify account manager about the invoice

## Q24
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — less than or equal to = at most
MODEL: billing
Rule: q24
When all of the following hold:
- there is an invoice
- the invoice total is less than or equal to $500
then:
- notify account manager about the invoice

## Q25
> cat: 8 paraphrases (Part C)
> expect: REJECT — negated comparison has no shape (use 'not:' or the opposite operator): reject with that rewrite
MODEL: billing
Rule: q25
When all of the following hold:
- there is an invoice
- the invoice total isn't over $500
then:
- notify account manager about the invoice

## Q26
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — doesn't have a = has no
MODEL: billing
Rule: q26
When all of the following hold:
- there is a customer
- the customer doesn't have a payment
then:
- suspend the customer

## Q27
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — ignorable leading 'then'
MODEL: billing
Rule: q27
When all of the following hold:
- there is an invoice
- then the invoice is overdue
then:
- notify account manager about the invoice

## Q28
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — action verb inflection
MODEL: billing
Rule: q28
When all of the following hold:
- an account's balance rises above $10,000
then:
- flags the account for review

## Q29
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — hasn't had a = has had no
MODEL: billing
Rule: q29
When all of the following hold:
- there is a customer
- the customer hasn't had a payment in 90 days
then:
- suspend the customer

## Q30
> cat: 8 paraphrases (Part C)
> expect: ACCEPT — event verb past (generic occurs form)
MODEL: billing
Rule: q30
When all of the following hold:
- in order:
  - a logout occurred
  - a transfer is requested
then:
- flag the account for review

## X01
> cat: 9 known nonsense (Part C)
> expect: REJECT — is great than
MODEL: billing
Rule: x01
When all of the following hold:
- there is an invoice
- the invoice total is great than $500
then:
- notify account manager about the invoice

## X02
> cat: 9 known nonsense (Part C)
> expect: REJECT — is greatest than
MODEL: billing
Rule: x02
When all of the following hold:
- there is an invoice
- the invoice total is greatest than $500
then:
- notify account manager about the invoice

## X03
> cat: 9 known nonsense (Part C)
> expect: REJECT — is no long pending
MODEL: billing
Rule: x03
When all of the following hold:
- there is an invoice
- the invoice is no long pending
then:
- notify account manager about the invoice

## X04
> cat: 9 known nonsense (Part C)
> expect: REJECT — is mark as
MODEL: billing
Rule: x04
When all of the following hold:
- there is an invoice
- the invoice is mark as paid
then:
- notify account manager about the invoice

## X05
> cat: 9 known nonsense (Part C)
> expect: REJECT — was overdue (state: tense matters)
MODEL: billing
Rule: x05
When all of the following hold:
- there is an invoice
- the invoice was overdue
then:
- notify account manager about the invoice

## X06
> cat: 9 known nonsense (Part C)
> expect: REJECT — were overdue
MODEL: billing
Rule: x06
When all of the following hold:
- there is an invoice
- the invoice were overdue
then:
- notify account manager about the invoice

## X07
> cat: 9 known nonsense (Part C)
> expect: REJECT — had no invoices
MODEL: billing
Rule: x07
When all of the following hold:
- there is a customer
- the customer had no invoices
then:
- suspend the customer

## X08
> cat: 9 known nonsense (Part C)
> expect: REJECT — will be overdue
MODEL: billing
Rule: x08
When all of the following hold:
- there is an invoice
- the invoice will be overdue
then:
- notify account manager about the invoice

## X09
> cat: 9 known nonsense (Part C)
> expect: REJECT — did not have
MODEL: billing
Rule: x09
When all of the following hold:
- there is a customer
- the customer did not have an invoice
then:
- suspend the customer

## X10
> cat: 9 known nonsense (Part C)
> expect: REJECT — exceeded $10,000
MODEL: billing
Rule: x10
When all of the following hold:
- there is an invoice
- the invoice total exceeded $10,000
then:
- notify account manager about the invoice

## X11
> cat: 9 known nonsense (Part C)
> expect: REJECT — there was a customer
MODEL: billing
Rule: x11
When all of the following hold:
- there was a customer
then:
- suspend the customer

## A01
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — value + property noun after 'has': hair colour = brown
MODEL: person
Rule: a01
When all of the following hold:
- there is a person
- the person has brown hair
then:
- report the person

## A02
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — possessive + short property name
MODEL: person
Rule: a02
When all of the following hold:
- there is a person
- the person's hair is brown
then:
- report the person

## A03
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — of-form + short property name
MODEL: person
Rule: a03
When all of the following hold:
- there is a person
- the hair of the person is brown
then:
- report the person

## A04
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — exact schema form (control)
MODEL: person
Rule: a04
When all of the following hold:
- there is a person
- the person's hair colour is brown
then:
- report the person

## A05
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — 'is of the colour'
MODEL: person
Rule: a05
When all of the following hold:
- there is a person
- the person's hair is of the colour brown
then:
- report the person

## A06
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — derived adjective 'brown-haired': no derivation rule; reject
MODEL: person
Rule: a06
When all of the following hold:
- there is a person
- the person is brown-haired
then:
- report the person

## A07
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — introducing form with 'with'
MODEL: person
Rule: a07
When all of the following hold:
- there is a person with brown hair
then:
- report the person

## A08
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — derived adjective as modifier; reject
MODEL: person
Rule: a08
When all of the following hold:
- there is a brown-haired person
then:
- report the person

## A09
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — eyes -> eye colour
MODEL: person
Rule: a09
When all of the following hold:
- there is a person
- the person has brown eyes
then:
- report the person

## A10
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — brown is hair or eye colour: reject, list both
MODEL: person
Rule: a10
When all of the following hold:
- there is a person
- the person is brown
then:
- report the person

## A11
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — brown is hair or eye colour: reject, list both
MODEL: person
Rule: a11
When all of the following hold:
- there is a person
- the person has brown
then:
- report the person

## A12
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — negation must not go through the fallback
MODEL: person
Rule: a12
When all of the following hold:
- there is a person
- the person has no brown hair
then:
- report the person

## A13
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — negation with a short property name: not through the fallback
MODEL: person
Rule: a13
When all of the following hold:
- there is a person
- the person's hair is not brown
then:
- report the person

## A14
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — negation in the exact schema form (control)
MODEL: person
Rule: a14
When all of the following hold:
- there is a person
- the person's hair colour is not brown
then:
- report the person

## A15
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — has <value> status
MODEL: billing
Rule: a15
When all of the following hold:
- there is an invoice
- the invoice has overdue status
then:
- notify account manager about the invoice

## A16
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — has a status of <value>
MODEL: billing
Rule: a16
When all of the following hold:
- there is an invoice
- the invoice has a status of overdue
then:
- notify account manager about the invoice

## A17
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — exact schema form (control)
MODEL: billing
Rule: a17
When all of the following hold:
- there is an invoice
- the status of the invoice is overdue
then:
- notify account manager about the invoice

## A18
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — introducing form 'an invoice in overdue status'
MODEL: billing
Rule: a18
When all of the following hold:
- an invoice in overdue status
then:
- notify account manager about the invoice

## A19
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — 'in an overdue state'
MODEL: billing
Rule: a19
When all of the following hold:
- there is an invoice
- the invoice is in an overdue state
then:
- notify account manager about the invoice

## A20
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — 'is of active status'
MODEL: billing
Rule: a20
When all of the following hold:
- there is a customer
- the customer is of active status
then:
- suspend the customer

## A21
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — possessive into a list (same as S08): reject
MODEL: billing
Rule: a21
When all of the following hold:
- a customer has an invoice
- the customer's invoice is overdue
then:
- notify account manager about the customer

## A22
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — two thing references
MODEL: billing
Rule: a22
When all of the following hold:
- a customer has an invoice
- the customer and the invoice are overdue
then:
- notify account manager about the customer

## A23
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — a number is present
MODEL: person
Rule: a23
When all of the following hold:
- there is a person
- the person has 2 brown eyes
then:
- report the person

## A24
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — tense: reject with the present-tense rewrite
MODEL: person
Rule: a24
When all of the following hold:
- there is a person
- the person's hair was brown
then:
- report the person

## A25
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — pronoun: reject with the rewrite 'the person has brown hair'
MODEL: person
Rule: a25
When all of the following hold:
- there is a person
- he has brown hair
then:
- report the person

## A26
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — value unique to one property, property named
MODEL: person
Rule: a26
When all of the following hold:
- there is a person
- the person has blond hair
then:
- report the person

## A27
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — value unique to one property, as a state word (existing behaviour)
MODEL: person
Rule: a27
When all of the following hold:
- there is a person
- the person is blond
then:
- report the person

## A28
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — 'brown coloured hair'
MODEL: person
Rule: a28
When all of the following hold:
- there is a person
- the person has brown coloured hair
then:
- report the person

## A29
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — noun phrase only, not a statement
MODEL: person
Rule: a29
When all of the following hold:
- there is a person
- the person's brown coloured hair
then:
- report the person

## A30
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — no value
MODEL: person
Rule: a30
When all of the following hold:
- there is a person
- the person has hair
then:
- report the person

## A31
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — 'or' inside a clause
MODEL: person
Rule: a31
When all of the following hold:
- there is a person
- the person has brown hair or blue eyes
then:
- report the person

## A32
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — 'and' inside a clause: suggest two lines
MODEL: person
Rule: a32
When all of the following hold:
- there is a person
- the person has brown hair and blue eyes
then:
- report the person

## A33
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — labelled thing
MODEL: person
Rule: a33
When all of the following hold:
- there is a person A
- person A has brown hair
then:
- report person A

## A34
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — black is not an eye colour
MODEL: person
Rule: a34
When all of the following hold:
- there is a person
- the person has black eyes
then:
- report the person

## A35
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — value does not fit the named property
MODEL: person
Rule: a35
When all of the following hold:
- there is a person
- the person's height is brown
then:
- report the person

## A36
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — number value: outside the fallback (comparisons and quantities stay exact)
MODEL: person
Rule: a36
When all of the following hold:
- there is a person
- the person has a height of 180
then:
- report the person

## A37
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — state word (control)
MODEL: person
Rule: a37
When all of the following hold:
- there is a person
- the person is active
then:
- report the person

## A38
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — has <value> status
MODEL: person
Rule: a38
When all of the following hold:
- there is a person
- the person has active status
then:
- report the person

## A39
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — has an <value> status
MODEL: person
Rule: a39
When all of the following hold:
- there is a person
- the person has an inactive status
then:
- report the person

## A40
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — agreement: have with a singular subject
MODEL: person
Rule: a40
When all of the following hold:
- there is a person
- the person have brown hair
then:
- report the person

## A41
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — value first: 'brown is the hair colour of the person'
MODEL: person
Rule: a41
When all of the following hold:
- there is a person
- brown is the hair colour of the person
then:
- report the person

## A42
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — telegraphic, no verb: not a statement
MODEL: billing
Rule: a42
When all of the following hold:
- there is an invoice
- the invoice status overdue
then:
- notify account manager about the invoice

## A43
> cat: 10 attribute paraphrases (Part D)
> expect: REJECT — two values
MODEL: billing
Rule: a43
When all of the following hold:
- there is an invoice
- the invoice is overdue paid
then:
- notify account manager about the invoice

## A44
> cat: 10 attribute paraphrases (Part D)
> expect: ACCEPT — American spelling of the glue word
MODEL: person
Rule: a44
When all of the following hold:
- there is a person
- the person's hair color is brown
then:
- report the person

## K01
> cat: 11 three-class traps (Part C)
> expect: REJECT — voice: 'is requesting' is not 'is requested'
MODEL: billing
Rule: k01
When all of the following hold:
- in order:
  - a transfer is requesting
  - a transfer is requested
then:
- flag the account for review

## K02
> cat: 11 three-class traps (Part C)
> expect: REJECT — participle without a verb: not a clause
MODEL: billing
Rule: k02
When all of the following hold:
- in order:
  - a login failing
  - a transfer is requested
then:
- flag the account for review

## K03
> cat: 11 three-class traps (Part C)
> expect: REJECT — past-tense action is a report, not an instruction
MODEL: billing
Rule: k03
When all of the following hold:
- a customer has an overdue invoice
then:
- escalated the customer to collections

## K04
> cat: 11 three-class traps (Part C)
> expect: ACCEPT — not more than = at most
MODEL: billing
Rule: k04
When all of the following hold:
- there is an invoice
- the invoice total is not more than $500
then:
- notify account manager about the invoice

## K05
> cat: 11 three-class traps (Part C)
> expect: REJECT — 'does not have 3 invoices': has no shape after the equivalence
MODEL: billing
Rule: k05
When all of the following hold:
- there is a customer
- the customer does not have 3 invoices
then:
- suspend the customer

## K06
> cat: 11 three-class traps (Part C)
> expect: REJECT — 'does not have at least 3 invoices': negated count has no shape
MODEL: billing
Rule: k06
When all of the following hold:
- there is a customer
- the customer does not have at least 3 invoices
then:
- suspend the customer

## K07
> cat: 11 three-class traps (Part C)
> expect: REJECT — future event: not an occurrence
MODEL: billing
Rule: k07
When all of the following hold:
- in order:
  - a transfer will be requested
  - a transfer is requested
then:
- flag the account for review

## K08
> cat: 11 three-class traps (Part C)
> expect: REJECT — modal perfect event
MODEL: billing
Rule: k08
When all of the following hold:
- in order:
  - a login would have failed
  - a transfer is requested
then:
- flag the account for review

## K09
> cat: 11 three-class traps (Part C)
> expect: ACCEPT — optional article before an option word
MODEL: billing
Rule: k09
When all of the following hold:
- a customer has an overdue invoice
then:
- notify the account manager about the customer

## K10
> cat: 11 three-class traps (Part C)
> expect: ACCEPT — ignorable word next to a negation
MODEL: billing
Rule: k10
When all of the following hold:
- there is an invoice
- the invoice is not currently overdue
then:
- notify account manager about the invoice

## K11
> cat: 11 three-class traps (Part C)
> expect: REJECT — past-tense action
MODEL: billing
Rule: k11
When all of the following hold:
- an account's balance rises above $10,000
then:
- flagged the account for review

## K12
> cat: 11 three-class traps (Part C)
> expect: REJECT — negated event has no shape
MODEL: billing
Rule: k12
When all of the following hold:
- in order:
  - a transfer is not requested
  - a transfer is requested
then:
- flag the account for review

## K13
> cat: 11 three-class traps (Part C)
> expect: REJECT — negated perfect event
MODEL: billing
Rule: k13
When all of the following hold:
- in order:
  - a login has not failed
  - a transfer is requested
then:
- flag the account for review

## K14
> cat: 11 three-class traps (Part C)
> expect: ACCEPT — noun 'request' must not be read as the verb
MODEL: billing
Rule: k14
When all of the following hold:
- in order:
  - a transfer request occurred
  - a transfer is requested
then:
- flag the account for review

## K15
> cat: 11 three-class traps (Part C)
> expect: ACCEPT — event passive past, two-word noun
MODEL: billing
Rule: k15
When all of the following hold:
- in order:
  - a password reset was requested
  - a transfer is requested
then:
- flag the account for review

## B01
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — contracted negation must not pass the fallback
MODEL: person
Rule: b01
When all of the following hold:
- there is a person
- the person's hair isn't brown
then:
- report the person

## B02
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — 'without' is not glue
MODEL: person
Rule: b02
When all of the following hold:
- there is a person
- the person has brown hair without brown eyes
then:
- report the person

## B03
> cat: 12 attribute fallback traps (Part D)
> expect: ACCEPT — perfect of a state word: status = departed
MODEL: travel
Rule: b03
When all of the following hold:
- there is a flight
- the flight has departed
then:
- report the flight

## B04
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — there is no property 'type'; must not be read as status
MODEL: billing
Rule: b04
When all of the following hold:
- there is an invoice
- the invoice type is overdue
then:
- notify account manager about the invoice

## B05
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — scrambled order
MODEL: person
Rule: b05
When all of the following hold:
- there is a person
- the brown person has hair
then:
- report the person

## B06
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — two values
MODEL: person
Rule: b06
When all of the following hold:
- there is a person
- the person has brown hair is active
then:
- report the person

## B07
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — a question is not a statement
MODEL: person
Rule: b07
When all of the following hold:
- there is a person
- is the person's hair brown
then:
- report the person

## B08
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — elliptical 'has gold'
MODEL: travel
Rule: b08
When all of the following hold:
- there is a customer
- the customer has gold
then:
- report the customer

## B09
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — negation in an unusual position
MODEL: person
Rule: b09
When all of the following hold:
- there is a person
- the person has not brown hair
then:
- report the person

## B10
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — 'only' is not glue
MODEL: person
Rule: b10
When all of the following hold:
- there is a person
- the person has brown hair only
then:
- report the person

## B11
> cat: 12 attribute fallback traps (Part D)
> expect: ACCEPT — 'is of a brown kind' with the property named
MODEL: person
Rule: b11
When all of the following hold:
- there is a person
- the person's eye colour is of a brown kind
then:
- report the person

## B12
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — two property names
MODEL: person
Rule: b12
When all of the following hold:
- there is a person
- the person's hair has the status active
then:
- report the person

## B13
> cat: 12 attribute fallback traps (Part D)
> expect: ACCEPT — introducing with 'a' and has
MODEL: person
Rule: b13
When all of the following hold:
- a person has brown hair
then:
- report the person

## B14
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — two things
MODEL: person
Rule: b14
When all of the following hold:
- there is a person A
- there is a person B
- person A has the hair colour of person B
then:
- report person A

## B15
> cat: 12 attribute fallback traps (Part D)
> expect: REJECT — state word of the customer in front of an unrelated noun
MODEL: billing
Rule: b15
When all of the following hold:
- there is a customer
- the customer has a closed account
then:
- suspend the customer
