## 2
MODEL: people
Rule: inactive companies of 500 or more
When all of the following hold:
- a company is inactive
- the company size is at least 500
then:
- flag the company for review

## 5
MODEL: people
Rule: pets aged 5 to 10
When all of the following hold:
- a person has a pet
- the pet age is between 5 and 10
then:
- notify the person about the pet

## 7
MODEL: people
Rule: t
When all of the following hold:
- a pet's name is "Rex"
- the pet's kind is cat
- the pet's age is 5
then:
- flag the pet for review

## 8
MODEL: billing
Rule: escalate repeat debtors with low credit
When all of the following hold:
- a customer has at least 3 overdue invoices
- the customer's credit score is under 600
then:
- escalate the customer to legal

## 10
MODEL: people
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
MODEL: billing
Rule: t
When all of the following hold:
- a customer's name is "Globex"
- the customer has a pending invoice A
- invoice A's total is over $2,000
- the customer has an overdue invoice B
then:
- notify account manager about the customer

## 12
MODEL: people
Rule: employees of inactive companies
When all of the following hold:
- a person has a company
- the company is inactive
then:
- flag the person for review

## 16
MODEL: people
Rule: same employer same hair colour
When all of the following hold:
- a company has a person A
- the company has a person B
- person A and person B have the same hair colour
then:
- flag person A for review
- flag person B for review

## 17
MODEL: travel
Rule: reject rentals with a barred driver
When all of the following hold:
- a rental has a driver
- the driver is barred
then:
- reject the rental

## 19
MODEL: billing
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
MODEL: people
Rule: white birds
When all of the following hold:
- a pet's kind is bird
- the pet's colour is white
then:
- flag the pet for review

## 21
MODEL: people
Rule: inactive companies of 100 or more
When all of the following hold:
- there is a company
- the company is inactive
- the company's size is at least 100
then:
- flag the company for review

## 22
MODEL: travel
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
MODEL: travel
Rule: senior gold discount
When all of the following hold:
- a customer is gold
- the customer's age is over 60
then:
- give the customer a discount of 15

## 25
MODEL: travel
Rule: trips ending before they start
When all of the following hold:
- there is a trip
- the trip's end date is before the trip's start date
then:
- report the trip

## 27
MODEL: people
Rule: active red-haired people
When all of the following hold:
- a person is active
- the person's hair colour is red
then:
- flag the person for review

## 28
MODEL: people
Rule: Bella with inactive owner
When all of the following hold:
- a person has a pet
- the pet's name is "Bella"
- the person is inactive
then:
- flag the pet for review

## 31
MODEL: travel
Rule: frequent withdrawals on low balance
When all of the following hold:
- there is an account
- the number of withdrawals of the account in the last 24 hours is at least 3
- the account balance is under $100
then:
- report the account

## 33
MODEL: travel
Rule: balance over credit limit
When all of the following hold:
- there is a customer
- the customer's balance is over the customer's credit limit
then:
- report the customer

## 36
MODEL: travel
Rule: discount for over 65
When all of the following hold:
- a customer's age is over 65
then:
- give the customer a discount of 10

## 37
MODEL: people
Rule: bird owners with inactive employer
When all of the following hold:
- a person has a pet
- the pet's kind is bird
- the person has a company
- the company is inactive
then:
- flag the person for review

## 38
MODEL: billing
Rule: suspend on credit drop
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer

## 39
MODEL: people
Rule: t
When all of the following hold:
- a company's name is "Initech"
- the company has a person A
- person A's name is "John"
- the company has a person B
- person B's name is "Sam"
- person A is inactive
- person B is inactive
then:
- flag the company for review

## 40
MODEL: billing
Rule: small stale last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager

## 42
MODEL: billing
Rule: repeated login failures
When all of the following hold:
- in order:
  - 3 or more times: a login fails
  within 10 minutes
  for the same account
then:
- flag the account for review

## 43
MODEL: travel
Rule: cancelled flights
When all of the following hold:
- a flight is cancelled
then:
- alert operations about the flight

## 45
MODEL: travel
Rule: item priced below cost
When all of the following hold:
- an order has an item
- the item's price is under the item's cost
then:
- reject the order

## 46
MODEL: billing
Rule: suspend low credit repeat debtors
When all of the following hold:
- a customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer

## 51
MODEL: people
Rule: t
When all of the following hold:
- a person's name is "Anna"
- the person has a pet
- the pet's name is "Misty"
- the pet's kind is cat
- the pet's colour is white
then:
- flag the person for review

## 55
MODEL: people
Rule: elderly owners of old cats
When all of the following hold:
- a person's age is over 65
- the person has a pet
- the pet's kind is cat
- the pet's age is over 15
then:
- notify the person about the pet

## 59
MODEL: billing
Rule: closed customers with pending invoices
When all of the following hold:
- a customer is closed
- the customer has a pending invoice
then:
- notify compliance about the customer

## 60
MODEL: people
Rule: white pets of red-haired owners
When all of the following hold:
- a person's hair colour is red
- the person has a pet
- the pet's colour is white
then:
- flag the pet for review

## 62
MODEL: people
Rule: t
When all of the following hold:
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
then:
- flag the person for review

## 63
MODEL: people
Rule: two pets of one colour
When all of the following hold:
- a person has a pet A
- the person has a pet B
- pet A and pet B have the same colour
then:
- flag the person for review

## 65
MODEL: people
Definition: a person is senior if all of the following hold:
- the person's age is at least 65

Rule: seniors with three or more pets
When all of the following hold:
- a person is senior
- the person has at least 3 pets
then:
- flag the person for review

## 67
MODEL: billing
Rule: tools orders
When all of the following hold:
- a customer has an order
- the customer has a payment
- the order has a product
- the product's category is "tools"
then:
- notify account manager about the customer

## 68
MODEL: people
Rule: grey-haired over 70
When all of the following hold:
- a person's hair colour is grey
- the person's age is over 70
then:
- flag the person for review

## 69
MODEL: billing
Rule: suspended customers with invoices
When all of the following hold:
- a customer is suspended
- the customer has an invoice
then:
- notify account manager about the customer

## 71
MODEL: billing
Rule: order over twice highest payment
When all of the following hold:
- an order has a customer
- the order amount is over 2 times the highest payment amount of the customer
then:
- notify account manager about the order

## 72
MODEL: travel
Rule: gold passengers on cancelled flights
When all of the following hold:
- a flight is cancelled
- the flight has a customer
- the customer is gold
then:
- alert customer service about the customer

## 73
MODEL: people
Rule: t
When all of the following hold:
- a person's name is "Mark"
- the person has a pet
- the pet's kind is dog
- the person's hair colour is blond
then:
- flag the person for review

## 77
MODEL: people
Rule: t
When all of the following hold:
- a person's name is "Sara"
- the person's age is 29
- the person has a company
- the company's name is "Globex"
- the company is inactive
then:
- flag the person for review

## 80
MODEL: travel
Rule: cancelled full flights
When all of the following hold:
- a flight is cancelled
- the number of customers of the flight is over 200
then:
- alert operations about the flight

## 81
MODEL: billing
Rule: overdue over $500
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $500
then:
- escalate the customer to collections

## 82
MODEL: people
Rule: companies with no pet-owning employees
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person
    - the person has a pet
then:
- flag the company for review

## 84
MODEL: billing
Rule: popular products
When all of the following hold:
- there is a product
- the number of distinct customers of the orders of the product in the last 30 days is at least 5
then:
- notify account manager about the product

## 86
MODEL: people
Rule: dog older than owner
When all of the following hold:
- a person has a pet
- the pet's kind is dog
- the pet's age is over the person's age
then:
- flag the pet for review

## 88
MODEL: travel
Rule: over limit without coupons
When all of the following hold:
- there is a customer
- the customer has no coupons
- the customer's balance is over the customer's credit limit
then:
- report the customer

## 89
MODEL: travel
Rule: overdue open rentals
When all of the following hold:
- a rental is open
- the rental's end date is more than 2 days ago
then:
- report the rental

## 92
MODEL: people
Rule: dog and cat of one colour
When all of the following hold:
- a person has a pet A
- pet A's kind is dog
- the person has a pet B
- pet B's kind is cat
- pet A and pet B have the same colour
then:
- flag the person for review

## 94
MODEL: billing
Rule: escalate large or stale debts
When all of the following hold:
- a customer has an overdue invoice
- any of:
  - the invoice total is over $10,000
  - the customer has had no payment in 90 days
then:
- escalate the customer to collections

## 95
MODEL: billing
Rule: invoice goes overdue
When all of the following hold:
- an invoice becomes overdue
then:
- notify account manager about the invoice

## 98
MODEL: billing
Rule: repeat product orders within a day
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order A is within 1 day of order B
then:
- notify account manager about the customer

## 99
MODEL: people
Rule: t
When all of the following hold:
- a person's name is "Mark"
- the person's hair colour is brown
- the person's eye colour is blue
- the person's age is 51
- the person has a pet
- the pet's kind is dog
then:
- flag the person for review

## 101
MODEL: travel
Rule: car due for service
When all of the following hold:
- a rental has a car
- the car's odometer is over the car's service mileage
then:
- report the rental

## 102
MODEL: billing
Rule: suspended without recent payment
When all of the following hold:
- a customer is suspended
- the customer has had no payment in 14 days
then:
- escalate the customer to legal

## 104
MODEL: billing
Definition: an invoice is large if all of the following hold:
- the invoice total is over $5,000

## 105
MODEL: billing
Rule: large total overdue
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer

## 106
MODEL: people
Rule: t
When all of the following hold:
- a person's name is "Anna"
- the person's age is 34
- the person's height is 172
then:
- flag the person for review

## 108
MODEL: people
Rule: t
When all of the following hold:
- there is a person A
- person A's name is "Mark"
- person A's hair colour is blond
- person A's eye colour is blue
- there is a person B
- person B's name is "John"
- person B's hair colour is brown
- person B's eye colour is blue
then:
- flag person A for review

## 111
MODEL: travel
Rule: reading over threshold
When all of the following hold:
- a sensor has a reading
- the reading's value is over the sensor's threshold
then:
- report the sensor

## 114
MODEL: travel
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
MODEL: travel
Rule: cross-border return
When all of the following hold:
- there is a rental
- the country of the pickup branch of the rental is not the country of the return branch of the rental
then:
- report the rental

## 118
MODEL: people
Rule: birds of tall owners
When all of the following hold:
- a person has a pet
- the pet's kind is bird
- the person's height is over 190
then:
- flag the pet for review

## 120
MODEL: billing
Rule: suspend large debtors
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $10,000
then:
- suspend the customer

## 121
MODEL: people
Rule: inactive people at active companies
When all of the following hold:
- a person is inactive
- the person has a company
- the company is active
then:
- flag the person for review

## 123
MODEL: travel
Rule: t
When all of the following hold:
- a customer's name is "Laura Chen"
- the customer is gold
- the customer's age is 44
- the customer's balance is $1,250
- the customer's credit limit is $5,000
then:
- report the customer

## 125
MODEL: billing
Rule: suspend non-payers
When all of the following hold:
- there is a customer
- the customer has had no payment in 90 days
then:
- suspend the customer

## 126
MODEL: people
Rule: old dogs
When all of the following hold:
- a person has a pet
- the pet's kind is dog
- the pet's age is over 10
then:
- notify the person about the pet

## 127
MODEL: travel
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
MODEL: travel
Rule: stale new orders
When all of the following hold:
- an order is new
- the order's placed is more than 5 days ago
then:
- mark the order as late

## 129
MODEL: travel
Rule: silver travellers without coupons
When all of the following hold:
- a customer is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer

## 131
MODEL: billing
Rule: reset then transfer
When all of the following hold:
- in order:
  - a password reset is requested
  - a transfer is requested
  within 15 minutes
  with no logout in between
then:
- flag the account for review

## 133
MODEL: billing
Rule: suspend stale debtors
When all of the following hold:
- a customer has an invoice
- the invoice total is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer

## 134
MODEL: travel
Definition: a customer is big-spending if all of the following hold:
- the sum of the order totals of the customer is at least $10,000

Rule: bronze big spenders
When all of the following hold:
- a customer is big-spending
- the customer is bronze
then:
- report the customer

## 135
MODEL: billing
Rule: active customers without big orders
When all of the following hold:
- a customer is active
- none of:
  - all of:
    - the customer has an order
    - the order amount is over $200
then:
- notify account manager about the customer

## 138
MODEL: travel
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

## 140
MODEL: billing
Rule: credit falls below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer

## 142
MODEL: people
Rule: t
When all of the following hold:
- a person's name is "Maria"
- the person's age is 40
- the person has a pet
- the pet's name is "Tom"
- the pet's kind is cat
- the pet's colour is black
then:
- flag the person for review

## 147
MODEL: billing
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
MODEL: travel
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
