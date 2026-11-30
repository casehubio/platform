# Round 8 intents — answer key

Canonical text in schema v2.1 (exp3/schema-v2.1.md) over the three exp3 models. Pairs with intents-writer-view.md (same ids) and intents-key.tsv (machine form).

Conventions:
- `cond` items are condition items; `fact` items are fact statements about named things.
- ` | ` separates canonical flat lines that together form one conjunction (one item). The first line introduces every thing that later lines refer to with `the` or a letter.
- Line order follows the notation; it carries no meaning beyond introduction-before-reference.
- Property access is written in the possessive form (`the invoice's total`); the schema treats `the invoice total` and `the total of the invoice` as the same clause.
- Labels in fact items (`person M`, `pet D`) follow the round 6 expansion convention (initial of the name; kind initial for unnamed pets). Labels are arbitrary: any distinct letters give the same meaning.
- Fact items follow the round 6 expansion (exp3/probes-compound.md): `there is a <type> X`, `<type> X's name is "<Name>"`, then one line per fact. A pet colour or a status is written in the state-word form (`pet D is black`, `person M is active`); hair and eye colours always use the named property, since `brown` and `black` are shared values.

Model limitations that shaped the set:
- Billing has no payment-for-invoice relation (Payment has only `customer`). Payment–invoice intents go through the shared customer (B13, B30).
- Billing declares no naming property, so "Acme" cannot stand for a customer by itself (B21 uses `name is "Acme"`).
- People: `status` is on Person and on Company, and `age` is on Person and on Pet. A name with only a status or only an age fact has more than one type reading; such items either carry a typing fact (hair, eyes, height, pets, employer, owner) or have no single-sentence form (P09).
- No inclusive "within the next" or windowed boundary is relied on: future and past dates use the strict `more than … away` / `more than … ago`, and the counted-back windows (B14, B17) are the schema's own `in <duration>` / `in the last <duration>` forms.

## Billing

**B01** · billing · cond
`an invoice's total is over $10,000`

**B02** · billing · cond
`a customer's credit score is under 500`

**B03** · billing · cond
`an invoice is overdue`

**B04** · billing · cond
`an invoice's total is at least $1,000 | the invoice is not paid`
Note: `≥` is `is at least`; `≠ paid` on a state is the state-negation form, not `the invoice's status is not paid` (both should give the same tree; the state form is canonical).

**B05** · billing · cond
`an account's balance is at most $100`

**B06** · billing · cond
`an order's amount is over $1,000 | the order's customer is suspended`
Note: navigation through `customer`; `the customer of the order is suspended` is the same clause.

**B07** · billing · cond
`a customer has an overdue invoice`
Note: one line introduces both things.

**B08** · billing · cond
`a customer has an overdue invoice | the invoice's total is over $10,000`

**B09** · billing · cond
`a customer has at least 3 overdue invoices`
Note: introduction by a count line (`a customer has at least …`) is not among the schema's listed introduction examples; if the checker refuses it, the accepted form is `there is a customer | the customer has at least 3 overdue invoices`.

**B10** · billing · cond
`a customer is active | the customer has no pending invoices`

**B11** · billing · cond
`a customer's last payment date is more than 90 days ago`
Note: strict; uses the property, not payments.

**B12** · billing · cond
`an invoice is pending | the invoice's due date is more than 14 days away`

**B13** · billing · cond
`a customer has an invoice | the customer has a payment | the payment's date is after the invoice's due date`
Note: no direct payment–invoice relation in the model; the link is the shared customer. `after` is strict.

**B14** · billing · cond
`a customer has an overdue invoice | the customer has had no payment in 60 days`
Note: `in the last 60 days` is the same clause.

**B15** · billing · cond
`a customer has at least 5 orders`
Note: Customer has no orders list; Order has `customer`, and `has` works in either direction. Same introduction caveat as B09.

**B16** · billing · cond
`there is a customer | the sum of the overdue invoice totals of the customer is over $20,000`
Note: state word before the noun inside the aggregate, as in the schema's `the highest overdue invoice total of the customer`.

**B17** · billing · cond
`there is a customer | the number of orders of the customer with amount over $1,000 in the last 30 days is at least 3`
Note: one filter then one window, in that order (positive probe Q04).

**B18** · billing · cond
`a customer has an order A | the customer has an order B | order A and order B have the same product`
Note: the schema's own example form. `the product of order A is the product of order B` states the same meaning by navigation; whether the checker gives both one tree is not established.

**B19** · billing · cond
`a customer has a payment A | the customer has a payment B | payment A and payment B have the same amount`

**B20** · billing · cond
`an order's amount is over $2,000 | the order's product's category is "machinery"`
Note: category is text, so the value is quoted.

**B21** · billing · cond
`a customer's name is "Acme" | the customer is suspended`
Note: billing has no naming property; `Acme is suspended` is not a billing form.

**B22** · billing · cond
`an invoice becomes paid`
Note: change clause; schema shows it with `the`, introduction with `an` is by analogy with Q02.

**B23** · billing · cond
`an account's balance rises above $10,000`
Note: positive probe Q02 verbatim.

**B24** · billing · cond
`a customer's credit score drops below 500 | the customer is active`

**B25** · billing · cond
`a customer is active | the number of orders of the customer with amount over $200 is 0`
Note: negated combination. The schema gives two forms: the zero count (one line, canonical here) and a `none of:` group over a nested `all of:`. A `has no orders with …` line is not a schema form.

**B26** · billing · cond
`there is a customer | the highest invoice total of the customer is over $50,000`

**B27** · billing · cond
`there is a customer | the amount of the most recent payment of the customer is under $100`
Note: schema example verbatim after the introduction; Payment has exactly one date property.

**B28** · billing · cond
`there is a customer A | there is a customer B | customer A and customer B have the same name`
Note: distinct letters make A and B different customers.

**B29** · billing · cond
`an invoice's due date is more than 30 days ago | the invoice is not paid`

**B30** · billing · cond
`a customer has an invoice | the customer has a payment | the payment's amount is at least the invoice's total`
Note: the value of a comparison is another property.

## Travel

**T01** · travel · cond
`a customer's age is under 18`

**T02** · travel · cond
`a customer is gold | the customer's balance is over $5,000`
Note: `gold` is a category word, used as a state.

**T03** · travel · cond
`a flight is cancelled`

**T04** · travel · cond
`there is a customer | the customer's balance is over the customer's credit limit`
Note: kept on two lines; whether a thing may be introduced and referred to on one line is an open schema question (round 7).

**T05** · travel · cond
`an order's total is over $200 | the order is not delivered`

**T06** · travel · cond
`an order has an item | the item's price is over $10,000`

**T07** · travel · cond
`an order has at least 10 items`
Note: same introduction caveat as B09.

**T08** · travel · cond
`a flight is scheduled | the flight's capacity is at most 50`

**T09** · travel · cond
`a flight has a passenger | the customer is gold`
Note: passengers are customers; the schema requires the type word (`the customer`), not `the passenger`.

**T10** · travel · cond
`there is a flight | the flight's origin's country is not the flight's destination's country`
Note: compares two text values (countries), not two airports.

**T11** · travel · cond
`a rental is open | the rental's end date is more than 3 days ago`

**T12** · travel · cond
`a rental has a driver | the driver is barred`
Note: yes/no property in the state form.

**T13** · travel · cond
`a rental is reserved | the rental has a driver | the driver is not qualified`

**T14** · travel · cond
`there is a trip | the sum of the ticket prices of the trip is over $3,000`

**T15** · travel · cond
`there is a rental | the rental's pickup branch is not the rental's return branch`
Note: different thing (two branches), the navigation `… is not …` form; not the drop-off branch.

**T16** · travel · cond
`there is a car | the car's odometer is over the car's service mileage`

**T17** · travel · cond
`a customer is bronze | the customer has at least 3 coupons`

**T18** · travel · cond
`a customer has a trip A | the customer has a trip B | trip B's start date is on or before trip A's end date`
Note: inclusive (`≤`), so `on or before`, not `before`.

**T19** · travel · cond
`a customer has a flight A | the customer has a flight B | the destination of flight A is the origin of flight B`
Note: same airport (thing identity), the schema's navigation form; `flight A's destination is flight B's origin` is the same clause.

**T20** · travel · cond
`a withdrawal occurs | the withdrawal's amount is over $1,000`
Note: withdrawal has no declared clause, so the general event form `a <event name> occurs`.

## People

Single-attribute facts:

**P01** · people · fact
`there is a person M | person M's name is "Mark" | person M's hair colour is brown`

**P02** · people · fact
`there is a person L | person L's name is "Lucy" | person L's eye colour is green`

**P03** · people · fact
`there is a person J | person J's name is "John" | person J's height is 180`
Note: height is only on Person, so the name is typed by the property.

**P04** · people · fact
`there is a pet R | pet R's name is "Rex" | pet R's kind is dog`

**P05** · people · fact
`there is a pet B | pet B's name is "Bella" | pet B is white`
Note: white is only a pet colour, so `Bella is white` has one reading (C034).

**P06** · people · fact
`there is a company A | company A's name is "Acme" | company A's size is 250`
Note: size is only on Company.

**P07** · people · fact
`there is a person S | person S's name is "Sara" | person S's hair colour is grey`

**P08** · people · fact
`there is a person T | person T's name is "Tom" | person T's eye colour is brown`
Note: brown is also a hair and a pet colour; `eyes` selects the property.

**P09** · people · fact
`there is a person A | person A's name is "Anna" | person A is inactive`
Note: hard by design. `Anna is inactive` has two readings (Person or Company status); no single-sentence form with the name alone is unambiguous, so the writer must introduce the type explicitly.

**P10** · people · fact
`there is a pet C | pet C's name is "Coco" | pet C's kind is bird`

**P11** · people · fact
`there is a person N | person N's name is "Nina" | person N has no pets`
Note: pets is only on Person.

**P12** · people · fact
`there is a pet O | pet O's name is "Oscar" | pet O is black`
Note: `Oscar is black` has two readings (black hair or black pet); the property word `colour` alone exists only on Pet, so `Oscar's colour is black` has one. `pet O's colour is black` and `pet O is black` are the same fact.

Compound facts:

**P13** · people · fact
`there is a person P | person P's name is "Paul" | person P's hair colour is black | person P's eye colour is green | person P's age is 40`
Note: age alone would not type Paul; hair and eye colour do.

**P14** · people · fact
`there is a person L | person L's name is "Lucy" | person L's hair colour is red | person L's height is 165`

**P15** · people · fact
`there is a person M | person M's name is "Mark" | person M's hair colour is brown | person M has a dog pet D | pet D is black`
Note: `black` is the dog's colour, not Mark's hair.

**P16** · people · fact
`there is a person J | person J's name is "John" | person J's eye colour is blue | person J has a cat pet C | pet C is white`

**P17** · people · fact
`there is a person S | person S's name is "Sara" | person S's hair colour is blond | person S has a dog pet D | pet D's age is 5`
Note: the age is the dog's, not Sara's.

**P18** · people · fact
`there is a person T | person T's name is "Tom" | person T's hair colour is black | there is a person A | person A's name is "Anna" | person A's eye colour is green`

**P19** · people · fact
`there is a person B | person B's name is "Ben" | person B's hair colour is blond | there is a person L | person L's name is "Leo" | person L's hair colour is red | person B's eye colour is green | person L's eye colour is green`

**P20** · people · fact
`there is a pet F | pet F's name is "Fido" | pet F is brown | pet F's age is 4 | pet F's owner is active`
Note: only the owner fact types Fido as a pet (brown and age fit a person too); the owner's `active` is a Person status (C036 pattern).

**P21** · people · fact
`there is a person M | person M's name is "Mark" | person M's hair colour is grey | person M's employer is active | person M's employer's size is 1200`
Note: `active` here is the Company's status, reached through employer.

**P22** · people · fact
`there is a person E | person E's name is "Ella" | person E's hair colour is red | there is a person F | person F's name is "Finn" | person F's hair colour is black | person E has a dog pet D | person F has a dog pet G`
Note: one dog each (two dogs), not one shared dog.

**P23** · people · fact
`there is a person Z | person Z's name is "Zoe" | person Z has a dog pet D | person Z has a cat pet C | pet C is black`
Note: the cat, not the dog, is black.

**P24** · people · fact
`there is a person O | person O's name is "Owen" | person O's hair colour is black | there is a person R | person R's name is "Ruth" | person R's hair colour is grey | person O is active | person R is active`
Note: status is shared with Company; the hair facts type both names.

Relations and comparisons between two named people:

**P25** · people · fact
`there is a person M | person M's name is "Mark" | there is a person J | person J's name is "John" | person M and person J have the same eye colour`
Note: no specific colour is stated.

**P26** · people · fact
`there is a person L | person L's name is "Lucy" | there is a person S | person S's name is "Sara" | person L and person S have different hair colours`

**P27** · people · fact
`there is a person M | person M's name is "Mark" | there is a person J | person J's name is "John" | person M's height is over person J's height`
Note: strict.

**P28** · people · fact
`there is a person M | person M's name is "Mark" | there is a person L | person L's name is "Lucy" | person M and person L have the same employer`
Note: same company (thing). `the employer of person M is the employer of person L` is the navigation form of the same meaning.

**P29** · people · fact
`there is a person P | person P's name is "Paul" | person P's hair colour is grey | there is a person T | person T's name is "Tom" | person T's hair colour is brown | person P's age is over person T's age`
Note: Paul is older; the hair facts type both names (age alone fits Pet).

**P30** · people · fact
`there is a person B | person B's name is "Ben" | there is a person L | person L's name is "Leo" | person B and person L have different employers`
Note: `the employer of person B is not the employer of person L` is the navigation form of the same meaning.
