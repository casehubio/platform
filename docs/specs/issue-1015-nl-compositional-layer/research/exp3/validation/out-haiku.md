## 1
VERDICT: AMBIGUOUS
R1: flag every brown dog, plus every cat older than 10 (the colour applies to dogs only, the age to cats only).
R2: flag every brown dog or cat that is older than 10 (the colour applies to dogs only, the age to both kinds).
R3: flag every brown pet that is a dog or a cat and is older than 10 (both properties apply to both kinds).

## 2
VERDICT: CLEAR
Rule: flag large inactive companies
When all of the following hold:
- a company is inactive
- the company's size is at least 500
then:
- flag the company for review

## 3
VERDICT: NOT-EXPRESSIBLE
MISSING: scheduled or periodic firing ("every day at midnight"); the schema does not state how often a rule fires.

## 4
VERDICT: CLEAR
Rule: report customers with at most two rentals
When all of the following hold:
- there is a customer
- the customer has at most 2 rentals
then:
- report the customer

## 5
VERDICT: AMBIGUOUS
R1: "between 5 and 10" includes 5 and 10 (pet age 5 to 10 inclusive).
R2: "between 5 and 10" excludes 5 and 10 (pet age strictly between).
The schema defines `is between` without stating whether its end values are included.

## 6
VERDICT: AMBIGUOUS
R1: the invoice's due date is more than 7 days ago and the invoice is not paid (unpaid for 7 days past due).
R2: the invoice's due date is within the next 7 days and the invoice is not paid (the 7 days are counted ahead from now).
The model has no other date on an invoice, so "within 7 days" has no defined anchor beyond the due date.

## 7
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts about named things ("Rex is a cat", "Rex is 5") with no action, and the schema has no fact-assertion form. The people model has no `set` action to create or change values.

## 8
VERDICT: CLEAR
Rule: escalate customers with many overdue invoices and low credit
When all of the following hold:
- there is a customer
- the customer has at least 3 overdue invoices
- the customer's credit score is under 600
then:
- escalate the customer to legal

## 9
VERDICT: AMBIGUOUS
R1: flag a person who has a dog and is older than 15 (the age applies to the person).
R2: flag a person who has a dog older than 15 (the age applies to the dog).

## 10
VERDICT: AMBIGUOUS
R1: flag the company if every employee has a pet older than 10, including a company with no employees (vacuously true).
R2: flag the company if it has at least one employee and every employee has a pet older than 10.

## 11
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text gives only conditions (a pending invoice over $2,000 and an overdue invoice for the customer named "Globex") and names no action, and the schema requires a `then:` action.

## 12
VERDICT: CLEAR
Rule: flag employees of inactive companies
When all of the following hold:
- a company is inactive
- the company has a person A
then:
- flag person A for review

## 13
VERDICT: AMBIGUOUS
R1: the rental's renter is a customer named Morgan.
R2: one of the rental's drivers is a driver named Morgan.
R3: one of the rental's branches (pickup, return or drop-off) is a branch named Morgan.
"Involves" has no defined meaning in the travel model.

## 14
VERDICT: AMBIGUOUS
R1: the person's hair colour is brown.
R2: the person's eye colour is brown.
"Brown" is a value of both hair colour and eye colour on Person.

## 15
VERDICT: NOT-EXPRESSIBLE
MISSING: calendar-week sameness ("in the same calendar week"). The schema allows only `on the same day as` for calendar sameness.

## 16
VERDICT: CLEAR
Rule: flag pairs of people with the same employer and hair colour
When all of the following hold:
- there is a person A
- there is a person B
- the employer of person A is the employer of person B
- person A and person B have the same hair colour
then:
- flag person A for review
- flag person B for review

## 17
VERDICT: CLEAR
Rule: reject rentals with a barred driver
When all of the following hold:
- a rental has a driver A
- driver A is barred
then:
- reject the rental

## 18
VERDICT: AMBIGUOUS
R1: the trip's start date is within the next 7 days.
R2: the trip's end date is within the next 7 days.
R3: the trip is in progress at some point within the next 7 days (start or end date falls in that window, or the trip spans it).
The trip has two date properties and the text does not choose one.

## 19
VERDICT: CLEAR
Rule: notify compliance about quickly approved transfers
When all of the following hold:
- in order:
  - a transfer is requested
  - a transfer is approved
  within 5 minutes
  for the same account
then:
- notify compliance about the account

## 20
VERDICT: CLEAR
Rule: flag white birds
When all of the following hold:
- there is a pet
- the pet's kind is bird
- the pet's colour is white
then:
- flag the pet for review

## 21
VERDICT: CLEAR
Rule: flag large inactive companies
When all of the following hold:
- there is a company
- the company is inactive
- the company's size is at least 100
then:
- flag the company for review

## 22
VERDICT: CLEAR
Rule: withdrawal after fraud warning
When all of the following hold:
- in order:
  - a fraud warning occurs
  - a withdrawal occurs
  within 1 hour
  for the same account
then:
- alert compliance about the account

## 23
VERDICT: CLEAR
Rule: discount older gold customers
When all of the following hold:
- there is a customer
- the customer's category is gold
- the customer's age is over 60
then:
- give the customer a discount of 15

## 24
VERDICT: AMBIGUOUS
R1: the customer has some order that is late, and alert customer service about the customer.
R2: the customer has orders and every one of them is late, and alert customer service about the customer.
"They" has no fixed plural scope; the schema has no "all" over a list.

## 25
VERDICT: CLEAR
Rule: report trips that end before they start
When all of the following hold:
- there is a trip
- the trip's end date is before the trip's start date
then:
- report the trip

## 26
VERDICT: AMBIGUOUS
R1: the customer's credit score is exactly 500.
R2: the customer's credit score is at most 500.
R3: the customer's credit score has just dropped to 500 from above (a change event). The schema has `drops below`, not `drops to`.

## 27
VERDICT: CLEAR
Rule: flag active red-haired people
When all of the following hold:
- a person is active
- the person's hair colour is red
then:
- flag the person for review

## 28
VERDICT: CLEAR
Rule: flag Bella's pet if its owner is inactive
When all of the following hold:
- there is a pet
- the pet's name is "Bella"
- the owner of the pet is inactive
then:
- flag the pet for review

## 29
VERDICT: NOT-EXPRESSIBLE
MISSING: a two-subject definition ("a person is a colleague of another person when ..."). The schema excludes definitions with two subjects.

## 30
VERDICT: AMBIGUOUS
R1: the customer has exactly two invoices, and at least one of them is overdue.
R2: the customer has at least two invoices, and at least one is overdue.
R3: the customer has exactly two invoices, and exactly one of them is overdue.

## 31
VERDICT: CLEAR
Rule: report accounts with frequent recent withdrawals and low balance
When all of the following hold:
- there is an account
- the number of withdrawals of the account in the last 24 hours is at least 3
- the account's balance is under $100
then:
- report the account

## 32
VERDICT: AMBIGUOUS
R1: (the customer has an overdue invoice over $10,000) or (the customer's credit score is under 500).
R2: the customer has an overdue invoice and (that invoice is over $10,000 or the customer's credit score is under 500).

## 33
VERDICT: CLEAR
Rule: report customers over their credit limit
When all of the following hold:
- there is a customer
- the customer's balance is over the customer's credit limit
then:
- report the customer

## 34
VERDICT: NOT-EXPRESSIBLE
MISSING: a firing-frequency limit ("no more than once a week per customer"). The schema does not express how often a rule fires.

## 35
VERDICT: AMBIGUOUS
R1: the account's balance is over the credit limit of the customer who owns the account.
R2: the customer's own balance is over the customer's credit limit (the customer must have an account).

## 36
VERDICT: CLEAR
Rule: discount customers over 65
When all of the following hold:
- there is a customer
- the customer's age is over 65
then:
- give the customer a discount of 10

## 37
VERDICT: AMBIGUOUS
R1: "it" is the employer: flag the person if the person's employer is inactive.
R2: "it" is the person: flag the person if the person is inactive.
The bird has no status, so "it" cannot be the bird.

## 38
VERDICT: CLEAR
Rule: suspend customers whose credit score drops below 500
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer

## 39
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts (John and Sam are employed by Initech and are not active) with no action, and the schema has no fact-assertion form.

## 40
VERDICT: CLEAR
Rule: escalate customers with a small, old last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager

## 41
VERDICT: AMBIGUOUS
R1: the pet is (a dog or a cat) and is older than 12.
R2: the pet is a dog, or the pet is a cat older than 12.

## 42
VERDICT: CLEAR
Rule: flag accounts with repeated login failures
When all of the following hold:
- in order:
  - 3 or more times: a login fails
  within 10 minutes
  for the same account
then:
- flag the account for review

## 43
VERDICT: CLEAR
Rule: cancelled flights
When all of the following hold:
- a flight is cancelled
then:
- alert operations about the flight

## 44
VERDICT: AMBIGUOUS
R1: "over $1,000" applies to both: notify about each order over $1,000 and each payment over $1,000.
R2: "over $1,000" applies only to payments: notify about every order, and about each payment over $1,000.

## 45
VERDICT: CLEAR
Rule: reject orders containing an item sold below cost
When all of the following hold:
- an order has an item A
- the price of item A is under the cost of item A
then:
- reject the order

## 46
VERDICT: CLEAR
Rule: suspend low-credit customers with overdue invoices
When all of the following hold:
- there is a customer
- the customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer

## 47
VERDICT: AMBIGUOUS
R1: "it" is either of the two orders: notify about the customer if at least one of the two orders was placed in the last 7 days.
R2: "it" is both orders: notify about the customer only if both were placed in the last 7 days.

## 48
VERDICT: AMBIGUOUS
R1: every gold customer has a cancelled flight (each customer has their own cancelled flight).
R2: one single cancelled flight that every gold customer is on.

## 49
VERDICT: CLEAR
Rule: report open rentals
When all of the following hold:
- there is a rental
- the rental is open
then:
- report the rental

Rule: report trips ending soon
When all of the following hold:
- there is a trip
- the trip's end date is within the next 3 days
then:
- report the trip

## 50
VERDICT: NOT-EXPRESSIBLE
MISSING: "immediately followed by" (adjacency in a sequence), and "no other event of any kind in between" (`with no <event name> in between` names one event, not any event).

## 51
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts (Anna has a cat, Misty, and Misty is white) with no action, and the schema has no fact-assertion form.

## 52
VERDICT: NOT-EXPRESSIBLE
MISSING: an exemption or override of other rules ("whatever any other rule says"). The schema has no way to forbid an action in another rule or override a rule's result; the exemption would have to be written as a condition on each rule that acts.

## 53
VERDICT: AMBIGUOUS
R1: flag a person who has a pet older than Mark (compared with Mark's age).
R2: flag a person who has a pet older than some pet of Mark's.

## 54
VERDICT: AMBIGUOUS
R1: the customer has at least two invoices that are pending or overdue (both count as not paid).
R2: the customer has at least two invoices that are overdue (pending does not count as failing to pay).

## 55
VERDICT: CLEAR
Rule: notify senior owners about old cats
When all of the following hold:
- there is a person
- the person's age is over 65
- the person has a pet A
- pet A's kind is cat
- pet A's age is over 15
then:
- notify the person about pet A

## 56
VERDICT: NOT-EXPRESSIBLE
MISSING: a sustained condition ("stays above its threshold continuously for 5 minutes"); the schema has no "stays true for <duration>" form.

## 57
VERDICT: NOT-EXPRESSIBLE
MISSING: a recursive definition (reachability through chains of flights). The schema excludes recursive definitions.

## 58
VERDICT: AMBIGUOUS
R1: "it" is the order: notify about the order if its amount is over $5,000.
R2: "it" is the invoice: notify about the invoice if its total is over $5,000.
The text also leaves "it" in "notify ... about it" undetermined.

## 59
VERDICT: CLEAR
Rule: notify compliance about closed customers with pending invoices
When all of the following hold:
- a customer is closed
- the customer has a pending invoice
then:
- notify compliance about the customer

## 60
VERDICT: CLEAR
Rule: flag white pets owned by red-haired people
When all of the following hold:
- there is a pet
- the pet's colour is white
- the hair colour of the owner of the pet is red
then:
- flag the pet for review

## 61
VERDICT: AMBIGUOUS
R1: the customer is suspended, or (the credit score is under 550 and there have been no payments in 60 days).
R2: (the customer is suspended or the credit score is under 550) and there have been no payments in 60 days.

## 62
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts about Mark and his pets with no action, and the schema has no fact-assertion form.

## 63
VERDICT: CLEAR
Rule: two pets of one colour
When all of the following hold:
- a person has a pet A
- the person has a pet B
- pet A and pet B have the same colour
then:
- flag the person for review

## 64
VERDICT: AMBIGUOUS
R1: Charlie is a Person.
R2: Charlie is a Company.
Both types have a status property, and the name alone does not say which type Charlie is. Sam must be a Person, since notify takes a Person.

## 65
VERDICT: CLEAR
Definition: a person is senior if all of the following hold:
- the person's age is at least 65

Rule: flag seniors with many pets
When all of the following hold:
- a person is senior
- the person has at least 3 pets
then:
- flag the person for review

## 66
VERDICT: AMBIGUOUS
R1: the origin airport has over 500 flights.
R2: the destination airport has over 500 flights.
"It" has no defined referent for "has over 500 flights": a flight has no flights list, so "it" must be an airport, and the text does not say which.

## 67
VERDICT: CLEAR
Rule: notify account manager about customers with tools orders and payments
When all of the following hold:
- a customer has an order A
- the customer has a payment
- the category of the product of order A is "tools"
then:
- notify account manager about the customer

## 68
VERDICT: CLEAR
Rule: flag grey-haired people over 70
When all of the following hold:
- there is a person
- the person's hair colour is grey
- the person's age is over 70
then:
- flag the person for review

## 69
VERDICT: AMBIGUOUS
R1: the customer's status is suspended (notify about each suspended customer that has invoices).
R2: an invoice's status is suspended. "Suspended" is not a state of Invoice (its states are pending, overdue, paid), so this reading has no defined meaning.

## 70
VERDICT: NOT-EXPRESSIBLE
MISSING: a text operation ("name contains the owner's name"). The schema has no text operations.

## 71
VERDICT: CLEAR
Rule: report orders worth over twice the customer's highest payment
When all of the following hold:
- there is an order
- the amount of the order is over 2 times the highest payment amount of the customer of the order
then:
- notify account manager about the order

## 72
VERDICT: CLEAR
Rule: alert customer service about gold customers on cancelled flights
When all of the following hold:
- a customer has a flight A
- flight A is cancelled
- the customer's category is gold
then:
- alert customer service about the customer

## 73
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts (Mark has a dog and is blond) with no action, and the schema has no fact-assertion form.

## 74
VERDICT: AMBIGUOUS
R1: "it" is Mark's dog: flag it if it is over 10 years old.
R2: "it" is John's dog: flag it if it is over 10 years old.
R3: both dogs: flag each dog that is over 10 years old.

## 75
VERDICT: CLEAR
Rule: alert customer service about customers with valuable coupons
When all of the following hold:
- there is a customer
- the sum of the coupon amounts of the customer is over $200
then:
- alert customer service about the customer

## 76
VERDICT: AMBIGUOUS
R1: the same individual pet. A pet has exactly one owner, so this can never be true; the rule would never fire.
R2: the same kind of pet (both own a pet of one kind). The model has a pet kind but "same pet" does not define this reading.

## 77
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts (Sara is 29, works for Globex, which is not active) with no action, and the schema has no fact-assertion form.

## 78
VERDICT: AMBIGUOUS
R1: no invoice of the customer is paid, including a customer with no invoices (vacuously true).
R2: the customer has at least one invoice and none of its invoices is paid.

## 79
VERDICT: AMBIGUOUS
R1: John has more dogs than Mark and more dogs than Sam, each taken separately.
R2: John has more dogs than Mark and Sam have together.

## 80
VERDICT: CLEAR
Rule: alert operations about large cancelled flights
When all of the following hold:
- there is a flight
- the flight is cancelled
- the number of passengers of the flight is over 200
then:
- alert operations about the flight

## 81
VERDICT: CLEAR
Rule: escalate customers with overdue invoices over $500
When all of the following hold:
- a customer has an overdue invoice A
- the total of invoice A is over $500
then:
- escalate the customer to collections

## 82
VERDICT: CLEAR
Rule: flag companies with no employee pets
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person A
    - person A has a pet
then:
- flag the company for review

## 83
VERDICT: AMBIGUOUS
R1: the customer has more trips than some gold customer (more than at least one gold customer).
R2: the customer has more trips than every gold customer.

## 84
VERDICT: AMBIGUOUS
R1: "once" means "whenever": notify about the product each time at least five distinct customers have ordered it in the last 30 days.
R2: "once" means "the first time": notify only at the moment the count first reaches five. The schema cannot express the R2 reading.

## 85
VERDICT: AMBIGUOUS
R1: every pet of the person is older than 15 (vacuously true for a person with no pets).
R2: at least one pet of the person is older than 15. Notify about those pets.

## 86
VERDICT: CLEAR
Rule: flag dogs older than their owner
When all of the following hold:
- there is a person
- the person has a pet A
- pet A's kind is dog
- the age of pet A is over the age of the person
then:
- flag pet A for review

## 87
VERDICT: AMBIGUOUS
R1: the two flights share at least one passenger.
R2: the two flights have exactly the same set of passengers.
The schema has no comparison of whole lists.

## 88
VERDICT: CLEAR
Rule: report customers over credit limit with no coupons
When all of the following hold:
- there is a customer
- the customer has no coupons
- the customer's balance is over the customer's credit limit
then:
- report the customer

## 89
VERDICT: CLEAR
Rule: report open rentals past their end date
When all of the following hold:
- there is a rental
- the rental is open
- the end date of the rental is more than 2 days ago
then:
- report the rental

## 90
VERDICT: NOT-EXPRESSIBLE
MISSING: calendar-week sameness ("in the same week"). The schema allows only `on the same day as` for calendar sameness, and "within 7 days of" is not the same meaning.

## 91
VERDICT: AMBIGUOUS
R1: the total of the customer's payments in the last 30 days is $500.
R2: the customer made at least one payment of exactly $500 in the last 30 days.

## 92
VERDICT: CLEAR
Rule: flag people owning a dog and a cat of the same colour
When all of the following hold:
- a person has a pet A
- the person has a pet B
- pet A's kind is dog
- pet B's kind is cat
- pet A and pet B have the same colour
then:
- flag the person for review

## 93
VERDICT: NOT-EXPRESSIBLE
MISSING: a calendar-month window ("this month"). The schema counts only over a duration counted back from now or from an anchor.

## 94
VERDICT: CLEAR
Rule: escalate large or stale debts
When all of the following hold:
- a customer has an overdue invoice
- any of:
  - the invoice total is over $10,000
  - the customer has had no payment in 90 days
then:
- escalate the customer to collections

## 95
VERDICT: CLEAR
Rule: notify account manager when invoices go overdue
When all of the following hold:
- an invoice becomes overdue
then:
- notify account manager about the invoice

## 96
VERDICT: AMBIGUOUS
R1: each passenger is on some later flight (possibly a different one for each passenger). A flight with no passengers satisfies this.
R2: all passengers are on one common later flight.
R3: the flight must have at least one passenger.
"Later" is also undefined: the text does not say whether it means a later scheduled departure or a later flight of any kind.

## 97
VERDICT: AMBIGUOUS
R1: the pickup branch is in France and the return branch is in Spain.
R2: the pickup branch is in Spain and the return branch is in France.

## 98
VERDICT: CLEAR
Rule: notify account manager about customers with repeat same-product orders
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order B is within 1 day of order A
then:
- notify account manager about the customer

## 99
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts about Mark (brown hair, blue eyes, age 51, a pet dog) with no action, and the schema has no fact-assertion form.

## 100
VERDICT: AMBIGUOUS
R1: (a driver is barred or a driver is not qualified) and the renter is under 25.
R2: (a driver is barred) or (a driver is not qualified and the renter is under 25).

## 101
VERDICT: CLEAR
Rule: report rentals with cars over service mileage
When all of the following hold:
- a rental has a car A
- the odometer of car A is over the service mileage of car A
then:
- report the rental

## 102
VERDICT: CLEAR
Rule: escalate suspended customers without recent payments
When all of the following hold:
- a customer is suspended
- none of:
  - the customer has had a payment in 14 days
then:
- escalate the customer to legal

## 103
VERDICT: AMBIGUOUS
R1: "Apex" is a Customer named Apex (notify about the customer who has more than 10 orders in the last 30 days).
R2: "Apex" is a Product named Apex (notify about the product that has more than 10 orders in the last 30 days).
Both Customer and Product have a name property, so the name alone does not say which.

## 104
VERDICT: CLEAR
Definition: an invoice is large if all of the following hold:
- the invoice total is over $5,000

## 105
VERDICT: CLEAR
Rule: suspend customers with a large overdue total
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer

## 106
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts about Anna (a person aged 34, 172 cm tall) with no action, and the schema has no fact-assertion form.

## 107
VERDICT: AMBIGUOUS
R1: the person has neither a dog nor a cat.
R2: the person does not have both a dog and a cat (lacks at least one of them).

## 108
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts about Mark and John (hair and eye colours) with no action, and the schema has no fact-assertion form.

## 109
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts about Rex (colour brown, age 5) with no action, and the schema has no fact-assertion form.

## 110
VERDICT: NOT-EXPRESSIBLE
MISSING: subtraction between two aggregates ("sum of overdue invoice totals minus sum of payment amounts"). The schema has no arithmetic beyond `<number> times <property>`.

## 111
VERDICT: CLEAR
Rule: report sensors with readings above threshold
When all of the following hold:
- there is a sensor
- the sensor has a reading A
- the value of reading A is over the threshold of the sensor
then:
- report the sensor

## 112
VERDICT: AMBIGUOUS
R1: the customer has made a return in the last 30 days.
R2: the customer makes a return within 30 days after a purchase (the purchase is not named, and the travel model has no other anchor).

## 113
VERDICT: AMBIGUOUS
R1: "frequent" means at least N returns, where N is not given.
R2: "frequent" means returns within a window whose length is not given. "Frequent" has no defined meaning in the travel model.

## 114
VERDICT: CLEAR
Rule: report customers returning purchases for more
When all of the following hold:
- in order:
  - a purchase A occurs
  - a return B occurs
  within 2 days
  for the same customer
- the amount of return B is over the amount of purchase A
then:
- report the customer

## 115
VERDICT: CLEAR
Rule: report rentals returned across countries
When all of the following hold:
- there is a rental
- the country of the pickup branch of the rental is not the country of the return branch of the rental
then:
- report the rental

## 116
VERDICT: NOT-EXPRESSIBLE
MISSING: a difference between two properties ("more than 60 years older than"). The schema has no subtraction or "differs by".

## 117
VERDICT: AMBIGUOUS
R1: the item's price is under $20 (and its order is late).
R2: the item's cost is under $20 (and its order is late).
The item has two money properties, price and cost, and the text does not say which.

## 118
VERDICT: CLEAR
Rule: flag bird pets of tall owners
When all of the following hold:
- a person has a pet A
- pet A's kind is bird
- the person's height is over 190
then:
- flag pet A for review

## 119
VERDICT: CLEAR
Rule: flag employees of inactive companies
When all of the following hold:
- a company is inactive
- the company has a person A
then:
- flag person A for review

## 120
VERDICT: CLEAR
Rule: suspend large debtors
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $10,000
then:
- suspend the customer

## 121
VERDICT: CLEAR
Rule: flag inactive people employed by active companies
When all of the following hold:
- there is a person
- the person's status is not active
- the status of the employer of the person is active
then:
- flag the person for review

## 122
VERDICT: NOT-EXPRESSIBLE
MISSING: a text operation ("name starts with"). The schema has no text operations.

## 123
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts about Laura Chen (gold, aged 44, balance $1,250, credit limit $5,000) with no action, and the schema has no fact-assertion form.

## 124
VERDICT: CLEAR
Rule: report rentals returned to another branch
When all of the following hold:
- there is a rental
- the return branch of the rental is not the pickup branch of the rental
then:
- report the rental

## 125
VERDICT: CLEAR
Rule: suspend customers with no recent payments
When all of the following hold:
- there is a customer
- the customer has had no payment in 90 days
then:
- suspend the customer

## 126
VERDICT: CLEAR
Rule: old dogs
When all of the following hold:
- a person has a pet
- the pet's kind is dog
- the pet's age is over 10
then:
- notify the person about the pet

## 127
VERDICT: CLEAR
Rule: alert compliance about large withdrawals after fraud warnings
When all of the following hold:
- in order:
  - a fraud warning occurs
  - a withdrawal B occurs
  within 1 hour
  for the same account
- the amount of withdrawal B is over $5,000
then:
- alert compliance about the account

## 128
VERDICT: CLEAR
Rule: mark stale new orders as late
When all of the following hold:
- there is an order
- the order is new
- the placed time of the order is more than 5 days ago
then:
- mark the order as late

## 129
VERDICT: CLEAR
Rule: alert customer service about silver customers with trips and no coupons
When all of the following hold:
- there is a customer
- the customer's category is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer

## 130
VERDICT: AMBIGUOUS
R1: the invoice's due date is more than 30 days ago, whether or not it is paid.
R2: the invoice's due date is more than 30 days ago and the invoice is not paid.
"Once" also leaves open whether the rule fires on crossing the threshold only or on every match (see item 84).

## 131
VERDICT: CLEAR
Rule: flag accounts with a password reset followed by a transfer request
When all of the following hold:
- in order:
  - a password reset is requested
  - a transfer is requested
  within 15 minutes
  with no logout in between
  for the same account
then:
- flag the account for review

## 132
VERDICT: NOT-EXPRESSIBLE
MISSING: repeated or periodic firing ("every 10 minutes") and a sustained condition ("while ... is above its threshold").

## 133
VERDICT: CLEAR
Rule: suspend customers with large invoices and no recent payments
When all of the following hold:
- a customer has an invoice A
- the total of invoice A is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer

## 134
VERDICT: CLEAR
Definition: a customer is big if all of the following hold:
- the sum of the order totals of the customer is at least $10,000

Rule: report bronze big spenders
When all of the following hold:
- a customer is big
- the customer's category is bronze
then:
- report the customer

## 135
VERDICT: CLEAR
Rule: active customers without big orders
When all of the following hold:
- a customer is active
- none of:
  - all of:
    - the customer has an order
    - the order amount is over $200
then:
- notify account manager about the customer

## 136
VERDICT: AMBIGUOUS
R1: Rex and Whiskers are pets.
R2: Rex and Whiskers are persons.
R3: Rex and Whiskers are companies.
The names do not fix the type. The text also gives no conditions, so the rule would notify on every match.

## 137
VERDICT: AMBIGUOUS
R1: each of Acme and Globex ordered both Widget and Gadget.
R2: Acme ordered Widget and Globex ordered Gadget (paired).
The text also names no action, so there is no rule to write.

## 138
VERDICT: CLEAR
Rule: alert customer service about gold customers
When all of the following hold:
- there is a customer
- the customer's category is gold
then:
- alert customer service about the customer

Rule: alert customer service about barred drivers
When all of the following hold:
- there is a driver
- the driver is barred
then:
- alert customer service about the driver

## 139
VERDICT: AMBIGUOUS
R1: "soon" is undefined: no departure window is given (for example, scheduled departure within some stated time).
R2: "nearly full" is undefined: no threshold of passengers against capacity is given.

## 140
VERDICT: CLEAR
Rule: notify account manager about customers whose credit score drops below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer

## 141
VERDICT: AMBIGUOUS
R1: "large" means an overdue invoice with total over $5,000 (the threshold used in the definition in item 104).
R2: "large" means an overdue invoice with total over $10,000 (the threshold used in the rules in items 94 and 120).
The billing model defines no meaning for "large".

## 142
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts (Tom is a black cat owned by Maria, who is 40) with no action, and the schema has no fact-assertion form.

## 143
VERDICT: NOT-EXPRESSIBLE
MISSING: a create action ("create a new invoice"). The schema allows only the listed action forms, and billing has no create action.

## 144
VERDICT: AMBIGUOUS
R1: "tall" is undefined: no height threshold is given.
R2: "old pets" is undefined: no pet age threshold is given.

## 145
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts about Mark and John's hair colours with no action, and the schema has no fact-assertion form.

## 146
VERDICT: NOT-EXPRESSIBLE
MISSING: periodic firing ("once a year").

## 147
VERDICT: CLEAR
Definition: a customer is delinquent if all of the following hold:
- the customer has an overdue invoice
- the customer has had no payment in 60 days

Rule: escalate delinquent customers with low credit to legal
When all of the following hold:
- a customer is delinquent
- the customer's credit score is under 500
then:
- escalate the customer to legal

## 148
VERDICT: CLEAR
Rule: report cancelled flights
When all of the following hold:
- there is a flight
- the flight is cancelled
then:
- report the flight

Rule: report recently placed orders
When all of the following hold:
- there is an order
- the placed time of the order is within the last 24 hours
then:
- report the order

## 149
VERDICT: NOT-EXPRESSIBLE
MISSING: a rule consequence. The text states facts (Mark and John have a dog and a cat) with no action, and the schema has no fact-assertion form.

## 150
VERDICT: CLEAR
Rule: flag inactive people
When all of the following hold:
- there is a person
- the person is inactive
then:
- flag the person for review

Rule: flag inactive companies
When all of the following hold:
- there is a company
- the company is inactive
then:
- flag the company for review
