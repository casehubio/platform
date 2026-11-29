## 1
VERDICT: AMBIGUOUS
R1: (brown dogs) and (brown cats), all older than 10
R2: brown dogs (any age) and cats older than 10, colour or age applying to only one noun
R3: brown dogs older than 10 and any cats older than 10 (brown applies to dogs only)

## 2
VERDICT: CLEAR
Rule: flag large inactive companies
When all of the following hold:
- a company is inactive
- the company size is at least 500
then:
- flag the company for review

## 3
VERDICT: NOT-EXPRESSIBLE
MISSING: periodic firing ("every day at midnight")

## 4
VERDICT: CLEAR
Rule: report customers with few rentals
When all of the following hold:
- a customer has at most 2 rentals
then:
- report the customer

## 5
VERDICT: CLEAR
Rule: notify about mid-age pet
When all of the following hold:
- a person has a pet
- the pet age is between 5 and 10
then:
- notify the person about the pet

## 6
VERDICT: AMBIGUOUS
R1: an invoice that is not paid and whose due date was more than 7 days ago
R2: an invoice not paid within 7 days of being issued (no issue date exists in the model)
R3: an invoice still pending or overdue (not paid) with a due date within the next 7 days

## 7
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 8
VERDICT: CLEAR
Rule: escalate heavily overdue low-score customers
When all of the following hold:
- a customer has at least 3 overdue invoices
- the customer credit score is under 600
then:
- escalate the customer to legal

## 9
VERDICT: AMBIGUOUS
R1: flag a person who has a dog, where the person is older than 15
R2: flag a person who has a dog, where the dog is older than 15
R3: flag the dog (not the person) when the dog is older than 15

## 10
VERDICT: CLEAR
Rule: flag companies where every employee has an old pet
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person
    - the number of pets of the person with age over 10 is 0
then:
- flag the company for review

## 11
VERDICT: CLEAR
- a customer has a pending invoice A
- the customer name is "Globex"
- invoice A total is over $2,000
- the customer has an overdue invoice B

## 12
VERDICT: CLEAR
Rule: flag people employed by inactive companies
When all of the following hold:
- a company is inactive
- the company has a person
then:
- flag the person for review

## 13
VERDICT: AMBIGUOUS
R1: Morgan is the renter (customer) of the rental
R2: Morgan is a driver of the rental
R3: Morgan is a branch (pickup/return/drop-off) of the rental

## 14
VERDICT: AMBIGUOUS
R1: the person's hair colour is brown
R2: the person's eye colour is brown

## 15
VERDICT: NOT-EXPRESSIBLE
MISSING: same calendar week (only "on the same day as" exists)

## 16
VERDICT: CLEAR
Rule: flag colleagues with the same hair colour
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
R1: the trip's start date is within the next 7 days
R2: the trip's end date is within the next 7 days
R3: the trip overlaps the next 7 days (is under way or starts or ends in it)

## 19
VERDICT: CLEAR
Rule: transfer requested then approved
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
Rule: flag large inactive companies
When all of the following hold:
- a company is inactive
- the company size is at least 100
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
Rule: discount for older gold customers
When all of the following hold:
- a customer is gold
- the customer age is over 60
then:
- give the customer a discount of 15

## 24
VERDICT: AMBIGUOUS
R1: the customer has at least one order that is late
R2: the customer has orders and all of them are late
R3: the customer has orders and at least one is late, with "they" meaning the orders collectively

## 25
VERDICT: CLEAR
Rule: report trips ending before they start
When all of the following hold:
- a trip's end date is before the trip's start date
then:
- report the trip

## 26
VERDICT: AMBIGUOUS
R1: the credit score drops below 500 (crosses under 500)
R2: the credit score becomes exactly 500 (falls to 500 from above)
R3: the credit score drops to 500 or lower (becomes at most 500)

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
Rule: flag Bella if owner inactive
When all of the following hold:
- a person has a pet
- the pet name is "Bella"
- the person is inactive
then:
- flag the pet for review

## 29
VERDICT: NOT-EXPRESSIBLE
MISSING: definitions with two subjects (relation between two people)

## 30
VERDICT: AMBIGUOUS
R1: the customer has exactly two invoices and at least one is overdue
R2: the customer has at least two invoices and at least one is overdue
R3: the customer has two invoices and exactly one of them is overdue

## 31
VERDICT: CLEAR
Rule: report busy low-balance accounts
When all of the following hold:
- an account's balance is under $100
- the number of withdrawals of the account in the last 24 hours is at least 3
then:
- report the account

## 32
VERDICT: AMBIGUOUS
R1: (overdue and over $10,000) or credit score below 500
R2: overdue and (over $10,000 or credit score below 500)

## 33
VERDICT: CLEAR
Rule: report customers over their credit limit
When all of the following hold:
- a customer's balance is over the customer's credit limit
then:
- report the customer

## 34
VERDICT: NOT-EXPRESSIBLE
MISSING: limiting how often a rule fires (once a week per customer)

## 35
VERDICT: CLEAR
Rule: report customers with an account over their credit limit
When all of the following hold:
- a customer has an account
- the account balance is over the customer credit limit
then:
- report the customer

## 36
VERDICT: CLEAR
Rule: discount for customers over 65
When all of the following hold:
- a customer's age is over 65
then:
- give the customer a discount of 10

## 37
VERDICT: AMBIGUOUS
R1: "it" is the employer (the company is inactive)
R2: "it" is the person (the person is inactive)

## 38
VERDICT: CLEAR
Rule: suspend on credit score drop
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer

## 39
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 40
VERDICT: CLEAR
Rule: escalate stale small last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager

## 41
VERDICT: CLEAR
Rule: notify about old dogs and cats
When all of the following hold:
- a person has a pet
- any of:
  - the pet kind is dog
  - the pet kind is cat
- the pet age is over 12
then:
- notify the person about the pet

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
R1: notify about orders over $1,000 and about payments over $1,000 (two separate rules)
R2: notify about all orders (any amount) and about payments over $1,000
R3: notify when a customer has both an order and a payment, both over $1,000

## 45
VERDICT: CLEAR
Rule: reject orders with item below cost
When all of the following hold:
- an order has an item
- the item price is under the item cost
then:
- reject the order

## 46
VERDICT: CLEAR
Rule: suspend low-score overdue customers
When all of the following hold:
- a customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer

## 47
VERDICT: AMBIGUOUS
R1: "it" is one of the two orders (at least one of them placed in the last 7 days)
R2: both orders placed in the last 7 days
R3: "has two orders" means exactly two vs at least two

## 48
VERDICT: AMBIGUOUS
R1: every gold customer has some cancelled flight of their own (as passenger)
R2: a single cancelled flight carries every gold customer
R3: a cancelled flight exists, whatever its passengers, and there is some gold customer

## 49
VERDICT: AMBIGUOUS
R1: open rentals ending in the next 3 days, and trips ending in the next 3 days
R2: all open rentals (any end date), and trips ending in the next 3 days

## 50
VERDICT: NOT-EXPRESSIBLE
MISSING: "immediately followed by" / no event of any kind in between

## 51
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 52
VERDICT: NOT-EXPRESSIBLE
MISSING: overriding or forbidding another rule's action ("never suspend, whatever any other rule says")

## 53
VERDICT: AMBIGUOUS
R1: Mark is a person; the pet's age is over Mark's age
R2: Mark is a pet; the person's pet is older than the pet Mark
R3: Mark is a person; the pet is older than some/each pet of Mark

## 54
VERDICT: AMBIGUOUS
R1: the customer has at least 2 invoices with status not paid
R2: the customer has exactly 2 invoices not paid
R3: "not paid" means overdue only (not pending)

## 55
VERDICT: CLEAR
Rule: notify about old cats of seniors
When all of the following hold:
- a person's age is over 65
- the person has a pet
- the pet kind is cat
- the pet age is over 15
then:
- notify the person about the pet

## 56
VERDICT: NOT-EXPRESSIBLE
MISSING: "stays true for <duration>" (continuous condition over time)

## 57
VERDICT: NOT-EXPRESSIBLE
MISSING: recursive definitions (reachability)

## 58
VERDICT: AMBIGUOUS
R1: "it" is the order (order amount over $5,000)
R2: "it" is the invoice (invoice total over $5,000)
R3: "it" is the customer or the combination of both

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
Rule: flag white pets of red-haired owners
When all of the following hold:
- a person has a pet
- the pet colour is white
- the person hair colour is red
then:
- flag the pet for review

## 61
VERDICT: AMBIGUOUS
R1: suspended, or (credit score under 550 and no payments in 60 days)
R2: (suspended or credit score under 550) and no payments in 60 days

## 62
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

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
R1: Charlie is a person who is inactive
R2: Charlie is a company that is inactive

## 65
VERDICT: CLEAR
Definition: a person is senior if all of the following hold:
- the person age is at least 65

Rule: flag seniors with many pets
When all of the following hold:
- a person is senior
- the person has at least 3 pets
then:
- flag the person for review

## 66
VERDICT: AMBIGUOUS
R1: the origin airport has over 500 flights
R2: the destination airport has over 500 flights
R3: either or both airports have over 500 flights (a flight itself has no flights)

## 67
VERDICT: CLEAR
Rule: tools orders
When all of the following hold:
- a customer has an order
- the customer has a payment
- the category of the product of the order is "tools"
then:
- notify account manager about the customer

## 68
VERDICT: CLEAR
Rule: flag grey older people
When all of the following hold:
- a person's hair colour is grey
- the person age is over 70
then:
- flag the person for review

## 69
VERDICT: AMBIGUOUS
R1: customers with an invoice that is "suspended" (not an invoice state: pending | overdue | paid; undefined)
R2: customers who are suspended and who have invoices
R3: customers with invoices that are overdue/pending (a different state intended)

## 70
VERDICT: NOT-EXPRESSIBLE
MISSING: text operations (contains)

## 71
VERDICT: CLEAR
Rule: order exceeds twice highest payment
When all of the following hold:
- a customer has an order
- the order amount is over 2 times the highest payment amount of the customer
then:
- notify account manager about the order

## 72
VERDICT: CLEAR
Rule: gold customers on cancelled flights
When all of the following hold:
- a flight is cancelled
- the flight has a customer
- the customer is gold
then:
- alert customer service about the customer

## 73
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 74
VERDICT: AMBIGUOUS
R1: "it" is Mark's dog
R2: "it" is John's dog
R3: either dog (each dog over 10 is flagged)

## 75
VERDICT: CLEAR
Rule: coupons worth over $200
When all of the following hold:
- there is a customer
- the sum of the coupon amounts of the customer is over $200
then:
- alert customer service about the customer

## 76
VERDICT: AMBIGUOUS
R1: same kind of pet
R2: same colour of pet
R3: same pet name
R4: literally the same pet (impossible since a pet has one owner)

## 77
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 78
VERDICT: AMBIGUOUS
R1: none of the customer's invoices is paid
R2: not all of the customer's invoices are paid (at least one is unpaid)

## 79
VERDICT: AMBIGUOUS
R1: John has more dogs than Mark and more than Sam (each)
R2: John has more dogs than Mark and Sam combined
R3: types of Mark/John/Sam unspecified (people vs other)

## 80
VERDICT: CLEAR
Rule: cancelled crowded flights
When all of the following hold:
- a flight is cancelled
- the number of customers of the flight is over 200
then:
- alert operations about the flight

## 81
VERDICT: CLEAR
Rule: escalate customers with large overdue invoice
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $500
then:
- escalate the customer to collections

## 82
VERDICT: CLEAR
Rule: flag companies where no employee has a pet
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
Rule: popular product
When all of the following hold:
- there is a product
- the number of distinct customers of the orders of the product in the last 30 days is at least 5
then:
- notify account manager about the product

## 85
VERDICT: AMBIGUOUS
R1: at least one pet older than 15, notify about that pet
R2: all of the person's pets older than 15, notify about them
R3: at least one pet older than 15, notify about all pets

## 86
VERDICT: CLEAR
Rule: dog older than owner
When all of the following hold:
- a person has a pet
- the pet kind is dog
- the pet age is over the person age
then:
- flag the pet for review

## 87
VERDICT: AMBIGUOUS
R1: the two flights share at least one passenger
R2: the two flights have identical passenger lists (set equality)

## 88
VERDICT: CLEAR
Rule: no coupons over limit
When all of the following hold:
- a customer has no coupons
- the customer balance is over the customer credit limit
then:
- report the customer

## 89
VERDICT: CLEAR
Rule: report overdue open rental
When all of the following hold:
- a rental is open
- the rental end date is more than 2 days ago
then:
- report the rental

## 90
VERDICT: NOT-EXPRESSIBLE
MISSING: same calendar week

## 91
VERDICT: AMBIGUOUS
R1: some single payment of exactly $500 in the last 30 days
R2: the total of payments in the last 30 days is exactly $500
R3: payments totalling at least $500 in the last 30 days
R4: some single payment of at least $500

## 92
VERDICT: CLEAR
Rule: dog and cat same colour
When all of the following hold:
- a person has a pet A
- the person has a pet B
- pet A's kind is dog
- pet B's kind is cat
- pet A and pet B have the same colour
then:
- flag the person for review

## 93
VERDICT: AMBIGUOUS
R1: overdue invoices (all) versus payments in the current calendar month
R2: overdue invoices and payments both counted within the current calendar month
R3: "this month" as the last 30 days (undefined: calendar month is not expressible/defined)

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
R1: later flight means one that departs after this flight's departure
R2: later flight means one that departs after this flight's arrival
R3: later flight means one with a later arrival

## 97
VERDICT: AMBIGUOUS
R1: pickup branch in France and return branch in Spain
R2: one of the two in France and the other in Spain (either order)

## 98
VERDICT: CLEAR
Rule: repeat same-product orders within a day
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order A is within 1 days of order B
then:
- notify account manager about the customer

## 99
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 100
VERDICT: AMBIGUOUS
R1: (a driver is barred or not qualified) and the renter is under 25
R2: a driver is barred, or (a driver is not qualified and the renter is under 25)

## 101
VERDICT: CLEAR
Rule: car over service mileage
When all of the following hold:
- a rental has a car
- the car odometer is over the car service mileage
then:
- report the rental

## 102
VERDICT: CLEAR
Rule: suspended customers without recent payment
When all of the following hold:
- a customer is suspended
- the customer has had no payment in 14 days
then:
- escalate the customer to legal

## 103
VERDICT: AMBIGUOUS
R1: Apex is a customer
R2: Apex is a product

## 104
VERDICT: CLEAR
Definition: an invoice is large if all of the following hold:
- the invoice total is over $5,000

## 105
VERDICT: CLEAR
Rule: suspend customers with large overdue total
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer

## 106
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 107
VERDICT: AMBIGUOUS
R1: the person has neither a dog nor a cat
R2: the person does not have both a dog and a cat (lacks at least one)

## 108
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 109
VERDICT: AMBIGUOUS
R1: Rex is a pet with colour brown, age 5
R2: Rex is a person with hair colour brown, age 5
R3: Rex is a person with eye colour brown, age 5

## 110
VERDICT: NOT-EXPRESSIBLE
MISSING: arithmetic beyond "<number> times <property>" (difference of two sums)

## 111
VERDICT: CLEAR
Rule: reading above threshold
When all of the following hold:
- a sensor has a reading
- the reading value is over the sensor threshold
then:
- report the sensor

## 112
VERDICT: AMBIGUOUS
R1: the return is within the last 30 days (counted from now)
R2: the return is within 30 days of a purchase by the customer

## 113
VERDICT: AMBIGUOUS
R1: "frequent" is undefined (no count or time window defined in the model)

## 114
VERDICT: CLEAR
Rule: larger return after purchase
When all of the following hold:
- in order:
  - a purchase A occurs
  - a return B occurs
  within 2 days
  for the same customer
- return B's amount is over purchase A's amount
then:
- report the customer

## 115
VERDICT: CLEAR
Rule: pickup and return in different countries
When all of the following hold:
- there is a rental
- the country of the pickup branch of the rental is not the country of the return branch of the rental
then:
- report the rental

## 116
VERDICT: NOT-EXPRESSIBLE
MISSING: arithmetic difference between properties ("more than 60 years older")

## 117
VERDICT: AMBIGUOUS
R1: the item's price is under $20
R2: the item's cost is under $20

## 118
VERDICT: CLEAR
Rule: bird of tall owner
When all of the following hold:
- a person has a pet
- the pet kind is bird
- the person height is over 190
then:
- flag the pet for review

## 119
VERDICT: CLEAR
Rule: employees of inactive companies
When all of the following hold:
- a company is inactive
- the company has a person
then:
- flag the person for review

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
Rule: inactive person at active company
When all of the following hold:
- a company is active
- the company has a person
- the person is not active
then:
- flag the person for review

## 122
VERDICT: NOT-EXPRESSIBLE
MISSING: text operations (starts with)

## 123
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 124
VERDICT: AMBIGUOUS
R1: the return branch is not the pickup branch
R2: the drop-off branch is not the pickup branch
R3: the return branch is not the drop-off branch

## 125
VERDICT: CLEAR
Rule: suspend inactive payers
When all of the following hold:
- a customer has had no payment in 90 days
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
  - a withdrawal A occurs
  within 1 hour
  for the same account
- withdrawal A's amount is over $5,000
then:
- alert compliance about the account

## 128
VERDICT: CLEAR
Rule: mark stale new orders late
When all of the following hold:
- an order is new
- the order placed is more than 5 days ago
then:
- mark the order as late

## 129
VERDICT: CLEAR
Rule: silver customers without coupons
When all of the following hold:
- a customer is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer

## 130
VERDICT: AMBIGUOUS
R1: due date more than 30 days ago
R2: due date at least 30 days ago, or exactly 30 days (on the day it reaches 30)
R3: as R1 and the invoice is also not paid ("past due" implies unpaid)

## 131
VERDICT: CLEAR
Rule: password reset then transfer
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
MISSING: repeating or periodic firing ("every 10 minutes while ...")

## 133
VERDICT: CLEAR
Rule: suspend customers with invoice and no payments
When all of the following hold:
- a customer has an invoice
- the invoice total is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer

## 134
VERDICT: CLEAR
Rule: report bronze big spenders
When all of the following hold:
- a customer is bronze
- the sum of the order totals of the customer is at least $10,000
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
R1: notify each of Mark and John about each of Rex and Whiskers (four notifications)
R2: pairwise: Mark about Rex, John about Whiskers
R3: also unconditional action with no triggering condition, and the types of Mark, John, Rex and Whiskers are unspecified

## 137
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 138
VERDICT: CLEAR
Rule: alert about gold customers
When all of the following hold:
- a customer is gold
then:
- alert customer service about the customer

Rule: alert about barred drivers
When all of the following hold:
- a driver is barred
then:
- alert customer service about the driver

## 139
VERDICT: AMBIGUOUS
R1: "departing soon" is undefined (no duration given; flight has two time properties)
R2: "nearly full" is undefined (no threshold relative to capacity; no arithmetic on properties)

## 140
VERDICT: CLEAR
Rule: credit score falls below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer

## 141
VERDICT: AMBIGUOUS
R1: "large" is undefined in the billing model (no definition provided; could be total threshold of unknown size)

## 142
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 143
VERDICT: NOT-EXPRESSIBLE
MISSING: creating new things in actions (new invoice) and arithmetic percentage of a property

## 144
VERDICT: AMBIGUOUS
R1: "tall" is undefined (height threshold unknown)
R2: "old" is undefined (pet age threshold unknown)

## 145
VERDICT: AMBIGUOUS
R1: Mark has brown hair and John has black hair (respectively)
R2: Mark has black hair and John has brown hair
R3: each has both colours (impossible, hair colour single-valued) or either colour

## 146
VERDICT: NOT-EXPRESSIBLE
MISSING: repeating or periodic firing ("once a year")

## 147
VERDICT: CLEAR
Definition: a customer is delinquent if all of the following hold:
- the customer has an overdue invoice
- the customer has had no payment in 60 days

Rule: escalate delinquent low-score customers
When all of the following hold:
- a customer is delinquent
- the customer credit score is under 500
then:
- escalate the customer to legal

## 148
VERDICT: AMBIGUOUS
R1: report all cancelled flights, and orders placed in the last 24 hours
R2: report cancelled flights and orders, both limited to the last 24 hours (flights have two time properties: undefined which)

## 149
VERDICT: NOT-EXPRESSIBLE
MISSING: assertion of facts about specific things (data, not a rule)

## 150
VERDICT: AMBIGUOUS
R1: inactive people and inactive companies
R2: inactive people and all companies
