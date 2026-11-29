## 1
VERDICT: AMBIGUOUS
R1: brown applies to dogs and cats, and older than 10 applies to both (brown dogs over 10, brown cats over 10)
R2: brown applies only to dogs, older than 10 only to cats (brown dogs of any age, cats of any colour over 10)
R3: brown applies to both, older than 10 only to cats (or brown only to dogs, older than 10 to both)

## 2
VERDICT: CLEAR
Rule: inactive companies of 500 or more
When all of the following hold:
- a company is inactive
- the company size is at least 500
then:
- flag the company for review

## 3
VERDICT: NOT-EXPRESSIBLE
MISSING: periodic firing ("every day at midnight") is not supported

## 4
VERDICT: AMBIGUOUS
R1: customers with at most 2 rentals, including customers with no rentals
R2: customers with 1 or 2 rentals ("with" requires at least one)

## 5
VERDICT: CLEAR
Rule: pets aged 5 to 10
When all of the following hold:
- a person has a pet
- the pet age is between 5 and 10
then:
- notify the person about the pet

## 6
VERDICT: AMBIGUOUS
R1: the customer has an unpaid invoice whose due date is more than 7 days ago
R2: the invoice is unpaid more than 7 days after it was issued (the model has no issue date; the starting point of the 7 days is undefined)

## 7
VERDICT: CLEAR
- a pet's name is "Rex"
- the pet's kind is cat
- the pet's age is 5

## 8
VERDICT: CLEAR
Rule: escalate repeat debtors with low credit
When all of the following hold:
- a customer has at least 3 overdue invoices
- the customer's credit score is under 600
then:
- escalate the customer to legal

## 9
VERDICT: AMBIGUOUS
R1: the person is older than 15 (and has a dog)
R2: the dog is older than 15

## 10
VERDICT: CLEAR
Definition: a person is covered if all of the following hold:
- the person has a pet
- the pet age is over 10

Rule: companies whose employees all have old pets
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person
    - not: the person is covered
then:
- flag the company for review

## 11
VERDICT: CLEAR
- a customer's name is "Globex"
- the customer has a pending invoice A
- invoice A's total is over $2,000
- the customer has an overdue invoice B

## 12
VERDICT: CLEAR
Rule: employees of inactive companies
When all of the following hold:
- a person has a company
- the company is inactive
then:
- flag the person for review

## 13
VERDICT: AMBIGUOUS
R1: the renter of the rental is named "Morgan"
R2: a driver of the rental is named "Morgan"
R3: either the renter or a driver is named "Morgan"

## 14
VERDICT: AMBIGUOUS
R1: the person's hair colour is brown
R2: the person's eye colour is brown

## 15
VERDICT: NOT-EXPRESSIBLE
MISSING: calendar sameness other than "on the same day as" ("same calendar week") is not supported

## 16
VERDICT: CLEAR
Rule: same employer same hair colour
When all of the following hold:
- a company has a person A
- the company has a person B
- person A and person B have the same hair colour
then:
- flag person A for review
- flag person B for review

## 17
VERDICT: CLEAR
Rule: reject rentals with a barred driver
When all of the following hold:
- a rental has a driver
- the driver is barred
then:
- reject the rental

## 18
VERDICT: AMBIGUOUS
R1: the customer has a trip whose start date is within the next 7 days
R2: the customer has a trip that takes place at any time in the next 7 days (including one already under way); Trip has two dates and the text does not say which

## 19
VERDICT: CLEAR
Rule: fast transfer approval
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
Rule: white birds
When all of the following hold:
- a pet's kind is bird
- the pet's colour is white
then:
- flag the pet for review

## 21
VERDICT: CLEAR
Rule: inactive companies of 100 or more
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
  within 1 hours
  for the same account
then:
- alert compliance about the account

## 23
VERDICT: CLEAR
Rule: senior gold discount
When all of the following hold:
- a customer is gold
- the customer's age is over 60
then:
- give the customer a discount of 15

## 24
VERDICT: AMBIGUOUS
R1: the customer has at least one late order
R2: the customer has orders and all of them are late

## 25
VERDICT: CLEAR
Rule: trips ending before they start
When all of the following hold:
- there is a trip
- the trip's end date is before the trip's start date
then:
- report the trip

## 26
VERDICT: AMBIGUOUS
R1: the credit score changes to exactly 500
R2: the credit score drops to 500 or below
R3: a state condition (credit score is 500 / at most 500) rather than a change

## 27
VERDICT: CLEAR
Rule: active red-haired people
When all of the following hold:
- a person is active
- the person's hair colour is red
then:
- flag the person for review

## 28
VERDICT: CLEAR
Rule: Bella with inactive owner
When all of the following hold:
- a person has a pet
- the pet's name is "Bella"
- the person is inactive
then:
- flag the pet for review

## 29
VERDICT: NOT-EXPRESSIBLE
MISSING: definitions with two subjects (a relation "X is a colleague of Y") are not supported

## 30
VERDICT: AMBIGUOUS
R1: the customer has exactly two invoices and exactly one of them is overdue
R2: the customer has at least two invoices and at least one is overdue

## 31
VERDICT: CLEAR
Rule: frequent withdrawals on low balance
When all of the following hold:
- there is an account
- the number of withdrawals of the account in the last 24 hours is at least 3
- the account balance is under $100
then:
- report the account

## 32
VERDICT: AMBIGUOUS
R1: (an overdue invoice over $10,000) or (credit score under 500)
R2: an overdue invoice, and (that invoice is over $10,000 or the credit score is under 500)

## 33
VERDICT: CLEAR
Rule: balance over credit limit
When all of the following hold:
- there is a customer
- the customer's balance is over the customer's credit limit
then:
- report the customer

## 34
VERDICT: NOT-EXPRESSIBLE
MISSING: firing at most once per period per thing ("no more than once a week per customer") is not supported

## 35
VERDICT: AMBIGUOUS
R1: the customer has an account whose balance is over the customer's credit limit
R2: the customer (who has accounts) has a balance over the customer's credit limit
R3: all of the customer's accounts have a balance over the credit limit

## 36
VERDICT: CLEAR
Rule: discount for over 65
When all of the following hold:
- a customer's age is over 65
then:
- give the customer a discount of 10

## 37
VERDICT: CLEAR
Rule: bird owners with inactive employer
When all of the following hold:
- a person has a pet
- the pet's kind is bird
- the person has a company
- the company is inactive
then:
- flag the person for review

## 38
VERDICT: CLEAR
Rule: suspend on credit drop
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer

## 39
VERDICT: CLEAR
- a company's name is "Initech"
- the company has a person A
- person A's name is "John"
- the company has a person B
- person B's name is "Sam"
- person A is inactive
- person B is inactive

## 40
VERDICT: CLEAR
Rule: small stale last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager

## 41
VERDICT: AMBIGUOUS
R1: the pet is (a dog or a cat) and older than 12
R2: the pet is a dog (any age), or a cat older than 12

## 42
VERDICT: CLEAR
Rule: repeated login failures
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
R1: orders over $1,000 and payments over $1,000
R2: all orders, and payments over $1,000

## 45
VERDICT: CLEAR
Rule: item priced below cost
When all of the following hold:
- an order has an item
- the item's price is under the item's cost
then:
- reject the order

## 46
VERDICT: CLEAR
Rule: suspend low credit repeat debtors
When all of the following hold:
- a customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer

## 47
VERDICT: AMBIGUOUS
R1: at least one of the two orders was placed in the last 7 days
R2: both orders were placed in the last 7 days
R3: the later (second) order was placed in the last 7 days

## 48
VERDICT: AMBIGUOUS
R1: every gold customer is a passenger on some cancelled flight (possibly different flights)
R2: there is one cancelled flight on which every gold customer is a passenger
R3: the number of cancelled flights is at least the number of gold customers ("for" is not a relation in the model)

## 49
VERDICT: AMBIGUOUS
R1: open rentals ending in the next 3 days, and trips ending in the next 3 days
R2: all open rentals, and trips ending in the next 3 days

## 50
VERDICT: NOT-EXPRESSIBLE
MISSING: "immediately followed by" / "no event of any kind in between" is not supported (with no ... in between names one event type only)

## 51
VERDICT: CLEAR
- a person's name is "Anna"
- the person has a pet
- the pet's name is "Misty"
- the pet's kind is cat
- the pet's colour is white

## 52
VERDICT: NOT-EXPRESSIBLE
MISSING: overriding other rules / forbidding an action ("never ..., whatever any other rule says") is not supported

## 53
VERDICT: AMBIGUOUS
R1: the person has a pet whose age is over the age of the person named Mark
R2: the person has a pet older than Mark's pet(s) (older than one of them / all of them)
R3: Mark is a pet, and the person has a pet older than it

## 54
VERDICT: AMBIGUOUS
R1: the customer has at least two unpaid invoices
R2: the customer has exactly two unpaid invoices
(and "not paid" = not paid status, vs specifically overdue)

## 55
VERDICT: CLEAR
Rule: elderly owners of old cats
When all of the following hold:
- a person's age is over 65
- the person has a pet
- the pet's kind is cat
- the pet's age is over 15
then:
- notify the person about the pet

## 56
VERDICT: NOT-EXPRESSIBLE
MISSING: "stays true for <duration>" (continuously above threshold for 5 minutes) is not supported

## 57
VERDICT: NOT-EXPRESSIBLE
MISSING: recursive definitions (reachability) are not supported

## 58
VERDICT: AMBIGUOUS
R1: the order amount is over $5,000 (notify about the order)
R2: the invoice total is over $5,000 (notify about the invoice)
R3: "it" is the customer (notify about the customer)

## 59
VERDICT: CLEAR
Rule: closed customers with pending invoices
When all of the following hold:
- a customer is closed
- the customer has a pending invoice
then:
- notify compliance about the customer

## 60
VERDICT: CLEAR
Rule: white pets of red-haired owners
When all of the following hold:
- a person's hair colour is red
- the person has a pet
- the pet's colour is white
then:
- flag the pet for review

## 61
VERDICT: AMBIGUOUS
R1: (suspended or credit score under 550) and no payments in 60 days
R2: suspended, or (credit score under 550 and no payments in 60 days)

## 62
VERDICT: CLEAR
- a person's name is "Mark"
- the person's age is 51
- the person has a pet A
- pet A's name is "Rex"
- pet A's kind is dog
- pet A's colour is brown
- the person has a pet B
- pet B's name is "Snow"
- pet B's kind is cat
- pet B's colour is white
- the person has no other pets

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
R1: Charlie is a person whose status is inactive
R2: Charlie is a company whose status is inactive

## 65
VERDICT: CLEAR
Definition: a person is senior if all of the following hold:
- the person's age is at least 65

Rule: seniors with three or more pets
When all of the following hold:
- a person is senior
- the person has at least 3 pets
then:
- flag the person for review

## 66
VERDICT: AMBIGUOUS
R1: the origin airport has over 500 flights
R2: the destination airport has over 500 flights
R3: "flights" is meant as passengers (the flight has over 500 passengers); a flight has no flights

## 67
VERDICT: CLEAR
Rule: tools orders
When all of the following hold:
- a customer has an order
- the customer has a payment
- the order has a product
- the product's category is "tools"
then:
- notify account manager about the customer

## 68
VERDICT: CLEAR
Rule: grey-haired over 70
When all of the following hold:
- a person's hair colour is grey
- the person's age is over 70
then:
- flag the person for review

## 69
VERDICT: CLEAR
Rule: suspended customers with invoices
When all of the following hold:
- a customer is suspended
- the customer has an invoice
then:
- notify account manager about the customer

## 70
VERDICT: NOT-EXPRESSIBLE
MISSING: text operations ("contains") are not supported

## 71
VERDICT: CLEAR
Rule: order over twice highest payment
When all of the following hold:
- an order has a customer
- the order amount is over 2 times the highest payment amount of the customer
then:
- notify account manager about the order

## 72
VERDICT: CLEAR
Rule: gold passengers on cancelled flights
When all of the following hold:
- a flight is cancelled
- the flight has a customer
- the customer is gold
then:
- alert customer service about the customer

## 73
VERDICT: CLEAR
- a person's name is "Mark"
- the person has a pet
- the pet's kind is dog
- the person's hair colour is blond

## 74
VERDICT: AMBIGUOUS
R1: flag Mark's dog if it is over 10
R2: flag John's dog if it is over 10
R3: flag whichever of the two dogs is over 10 (each dog independently)

## 75
VERDICT: AMBIGUOUS
R1: the sum of the customer's coupon amounts is over $200
R2: each of the customer's coupons is over $200
R3: some coupon of the customer is over $200

## 76
VERDICT: AMBIGUOUS
R1: John has a pet of the same kind as one of Mark's pets
R2: John and Mark have a pet with the same name / same colour
(the literal "same pet" is impossible since a pet has one owner; the action also lacks what Mark is notified about)

## 77
VERDICT: CLEAR
- a person's name is "Sara"
- the person's age is 29
- the person has a company
- the company's name is "Globex"
- the company is inactive

## 78
VERDICT: AMBIGUOUS
R1: none of the customer's invoices is paid (all unpaid)
R2: not all of the customer's invoices are paid (at least one unpaid)

## 79
VERDICT: AMBIGUOUS
R1: John has more dogs than Mark and more dogs than Sam (each separately)
R2: John has more dogs than Mark and Sam combined

## 80
VERDICT: CLEAR
Rule: cancelled full flights
When all of the following hold:
- a flight is cancelled
- the number of customers of the flight is over 200
then:
- alert operations about the flight

## 81
VERDICT: CLEAR
Rule: overdue over $500
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $500
then:
- escalate the customer to collections

## 82
VERDICT: CLEAR
Rule: companies with no pet-owning employees
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person
    - the person has a pet
then:
- flag the company for review

## 83
VERDICT: AMBIGUOUS
R1: the customer has more trips than some gold customer
R2: the customer has more trips than every gold customer

## 84
VERDICT: CLEAR
Rule: popular products
When all of the following hold:
- there is a product
- the number of distinct customers of the orders of the product in the last 30 days is at least 5
then:
- notify account manager about the product

## 85
VERDICT: AMBIGUOUS
R1: for each of the person's pets older than 15, notify the person about that pet
R2: only when all of the person's pets are older than 15, notify about them

## 86
VERDICT: CLEAR
Rule: dog older than owner
When all of the following hold:
- a person has a pet
- the pet's kind is dog
- the pet's age is over the person's age
then:
- flag the pet for review

## 87
VERDICT: AMBIGUOUS
R1: two flights with the same origin share at least one passenger
R2: two flights with the same origin have identical passenger lists

## 88
VERDICT: CLEAR
Rule: over limit without coupons
When all of the following hold:
- there is a customer
- the customer has no coupons
- the customer's balance is over the customer's credit limit
then:
- report the customer

## 89
VERDICT: CLEAR
Rule: overdue open rentals
When all of the following hold:
- a rental is open
- the rental's end date is more than 2 days ago
then:
- report the rental

## 90
VERDICT: AMBIGUOUS
R1: two orders of the same product in the same calendar week (not expressible)
R2: two orders of the same product within 7 days of each other
(and "twice" as at least two vs exactly two)

## 91
VERDICT: AMBIGUOUS
R1: the sum of the customer's payment amounts in the last 30 days is $500 (or at least $500)
R2: the customer made at least one payment of exactly $500 in the last 30 days
R3: the customer made several payments of $500 each

## 92
VERDICT: CLEAR
Rule: dog and cat of one colour
When all of the following hold:
- a person has a pet A
- pet A's kind is dog
- the person has a pet B
- pet B's kind is cat
- pet A and pet B have the same colour
then:
- flag the person for review

## 93
VERDICT: AMBIGUOUS
R1: "this month" is the calendar month (not expressible)
R2: "this month" is the last 30 days / 1 month counted back from now
R3: the window applies only to payments, or to both the overdue invoices and the payments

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
Rule: invoice goes overdue
When all of the following hold:
- an invoice becomes overdue
then:
- notify account manager about the invoice

## 96
VERDICT: AMBIGUOUS
R1: all passengers of the cancelled flight are on one and the same later flight
R2: each passenger is on some later flight (possibly different flights)
("later" also undefined: later scheduled departure vs later scheduled arrival)

## 97
VERDICT: AMBIGUOUS
R1: pickup branch in France and return branch in Spain (respectively)
R2: one branch in France and the other in Spain, either way round

## 98
VERDICT: CLEAR
Rule: repeat product orders within a day
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order A is within 1 day of order B
then:
- notify account manager about the customer

## 99
VERDICT: CLEAR
- a person's name is "Mark"
- the person's hair colour is brown
- the person's eye colour is blue
- the person's age is 51
- the person has a pet
- the pet's kind is dog

## 100
VERDICT: AMBIGUOUS
R1: (a driver is barred or not qualified) and the renter is under 25
R2: a driver is barred, or (a driver is not qualified and the renter is under 25)

## 101
VERDICT: CLEAR
Rule: car due for service
When all of the following hold:
- a rental has a car
- the car's odometer is over the car's service mileage
then:
- report the rental

## 102
VERDICT: CLEAR
Rule: suspended without recent payment
When all of the following hold:
- a customer is suspended
- the customer has had no payment in 14 days
then:
- escalate the customer to legal

## 103
VERDICT: AMBIGUOUS
R1: Apex is a customer with more than 10 orders in the last 30 days
R2: Apex is a product with more than 10 orders in the last 30 days

## 104
VERDICT: CLEAR
Definition: an invoice is large if all of the following hold:
- the invoice total is over $5,000

## 105
VERDICT: CLEAR
Rule: large total overdue
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer

## 106
VERDICT: CLEAR
- a person's name is "Anna"
- the person's age is 34
- the person's height is 172

## 107
VERDICT: AMBIGUOUS
R1: the person has neither a dog nor a cat
R2: the person does not have both a dog and a cat (lacks at least one)

## 108
VERDICT: CLEAR
- there is a person A
- person A's name is "Mark"
- person A's hair colour is blond
- person A's eye colour is blue
- there is a person B
- person B's name is "John"
- person B's hair colour is brown
- person B's eye colour is blue

## 109
VERDICT: AMBIGUOUS
R1: Rex is a pet whose colour is brown and age is 5
R2: Rex is a person whose hair colour is brown and age is 5
R3: Rex is a person whose eye colour is brown and age is 5

## 110
VERDICT: NOT-EXPRESSIBLE
MISSING: arithmetic beyond "<number> times <property>" (a difference of two sums) is not supported

## 111
VERDICT: CLEAR
Rule: reading over threshold
When all of the following hold:
- a sensor has a reading
- the reading's value is over the sensor's threshold
then:
- report the sensor

## 112
VERDICT: AMBIGUOUS
R1: the customer made a return within 30 days after a purchase
R2: the customer made a return in the last 30 days

## 113
VERDICT: AMBIGUOUS
R1: "frequent" is undefined: no count or time window is given

## 114
VERDICT: CLEAR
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

## 115
VERDICT: CLEAR
Rule: cross-border return
When all of the following hold:
- there is a rental
- the country of the pickup branch of the rental is not the country of the return branch of the rental
then:
- report the rental

## 116
VERDICT: NOT-EXPRESSIBLE
MISSING: arithmetic on properties (age difference, "more than 60 years older") is not supported

## 117
VERDICT: AMBIGUOUS
R1: the item's price is under $20
R2: the item's cost is under $20

## 118
VERDICT: CLEAR
Rule: birds of tall owners
When all of the following hold:
- a person has a pet
- the pet's kind is bird
- the person's height is over 190
then:
- flag the pet for review

## 119
VERDICT: AMBIGUOUS
R1: flag the employees of inactive companies
R2: flag the inactive employees of companies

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
Rule: inactive people at active companies
When all of the following hold:
- a person is inactive
- the person has a company
- the company is active
then:
- flag the person for review

## 122
VERDICT: NOT-EXPRESSIBLE
MISSING: text operations ("starts with") are not supported

## 123
VERDICT: CLEAR
- a customer's name is "Laura Chen"
- the customer is gold
- the customer's age is 44
- the customer's balance is $1,250
- the customer's credit limit is $5,000

## 124
VERDICT: AMBIGUOUS
R1: the return branch of the rental differs from the pickup branch
R2: the drop-off branch of the rental differs from the pickup branch
(the model has both a return branch and a drop-off branch)

## 125
VERDICT: CLEAR
Rule: suspend non-payers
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
Rule: large withdrawal after fraud warning
When all of the following hold:
- in order:
  - a fraud warning occurs
  - a withdrawal occurs
  within 60 minutes
  for the same account
- the withdrawal's amount is over $5,000
then:
- alert compliance about the account

## 128
VERDICT: CLEAR
Rule: stale new orders
When all of the following hold:
- an order is new
- the order's placed is more than 5 days ago
then:
- mark the order as late

## 129
VERDICT: CLEAR
Rule: silver travellers without coupons
When all of the following hold:
- a customer is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer

## 130
VERDICT: AMBIGUOUS
R1: the invoice is overdue and its due date is more than 30 days ago (strict: from day 31)
R2: the invoice is unpaid and its due date is at least 30 days ago (from day 30 inclusive)

## 131
VERDICT: CLEAR
Rule: reset then transfer
When all of the following hold:
- in order:
  - a password reset is requested
  - a transfer is requested
  within 15 minutes
  with no logout in between
then:
- flag the account for review

## 132
VERDICT: NOT-EXPRESSIBLE
MISSING: repeating firing while a condition holds ("every 10 minutes while ...") is not supported

## 133
VERDICT: CLEAR
Rule: suspend stale debtors
When all of the following hold:
- a customer has an invoice
- the invoice total is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer

## 134
VERDICT: CLEAR
Definition: a customer is big-spending if all of the following hold:
- the sum of the order totals of the customer is at least $10,000

Rule: bronze big spenders
When all of the following hold:
- a customer is big-spending
- the customer is bronze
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
R1: notify Mark and John each about both Rex and Whiskers
R2: respectively: notify Mark about Rex and John about Whiskers
(also the types of Rex and Whiskers are not given)

## 137
VERDICT: AMBIGUOUS
R1: each of Acme and Globex ordered both Widget and Gadget
R2: respectively: Acme ordered Widget, Globex ordered Gadget
R3: between them the two customers ordered the two products

## 138
VERDICT: CLEAR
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

## 139
VERDICT: AMBIGUOUS
R1: "departing soon" is undefined (no time window)
R2: "nearly full" is undefined (no passenger count relative to capacity)

## 140
VERDICT: CLEAR
Rule: credit falls below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer

## 141
VERDICT: AMBIGUOUS
R1: "large" is undefined for invoices in this model (no threshold given)

## 142
VERDICT: CLEAR
- a person's name is "Maria"
- the person's age is 40
- the person has a pet
- the pet's name is "Tom"
- the pet's kind is cat
- the pet's colour is black

## 143
VERDICT: NOT-EXPRESSIBLE
MISSING: creating things in actions (a new invoice) is not a listed action form

## 144
VERDICT: AMBIGUOUS
R1: "tall" is undefined (no height threshold)
R2: "old" is undefined (no age threshold); also some vs all pets

## 145
VERDICT: AMBIGUOUS
R1: respectively: Mark has brown hair, John has black hair
R2: Mark has black hair, John has brown hair (assignment unspecified)

## 146
VERDICT: NOT-EXPRESSIBLE
MISSING: periodic firing ("once a year") is not supported

## 147
VERDICT: CLEAR
Definition: a customer is delinquent if all of the following hold:
- the customer has an overdue invoice
- the customer has had no payment in 60 days

Rule: delinquent low credit to legal
When all of the following hold:
- a customer is delinquent
- the customer's credit score is under 500
then:
- escalate the customer to legal

## 148
VERDICT: CLEAR
Rule: cancelled flights
When all of the following hold:
- a flight is cancelled
then:
- report the flight

Rule: recent orders
When all of the following hold:
- an order's placed is within the last 24 hours
then:
- report the order

## 149
VERDICT: AMBIGUOUS
R1: Mark and John each have a dog and a cat
R2: one of them has a dog and the other has a cat (respectively: Mark the dog, John the cat)
R3: between them they have one dog and one cat

## 150
VERDICT: AMBIGUOUS
R1: flag inactive people and inactive companies
R2: flag inactive people and all companies
