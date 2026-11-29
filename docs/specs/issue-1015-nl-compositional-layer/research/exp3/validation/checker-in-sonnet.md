## 2
MODEL: people
Rule: flag large inactive companies
When all of the following hold:
- a company is inactive
- the company size is at least 500
then:
- flag the company for review

## 4
MODEL: travel
Rule: report customers with few rentals
When all of the following hold:
- a customer has at most 2 rentals
then:
- report the customer

## 5
MODEL: people
Rule: notify about mid-age pet
When all of the following hold:
- a person has a pet
- the pet age is between 5 and 10
then:
- notify the person about the pet

## 8
MODEL: billing
Rule: escalate heavily overdue low-score customers
When all of the following hold:
- a customer has at least 3 overdue invoices
- the customer credit score is under 600
then:
- escalate the customer to legal

## 10
MODEL: people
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
MODEL: billing
Rule: t
When all of the following hold:
- a customer has a pending invoice A
- the customer name is "Globex"
- invoice A total is over $2,000
- the customer has an overdue invoice B
then:
- notify account manager about the customer

## 12
MODEL: people
Rule: flag people employed by inactive companies
When all of the following hold:
- a company is inactive
- the company has a person
then:
- flag the person for review

## 16
MODEL: people
Rule: flag colleagues with the same hair colour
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
MODEL: people
Rule: white birds
When all of the following hold:
- a pet's kind is bird
- the pet's colour is white
then:
- flag the pet for review

## 21
MODEL: people
Rule: flag large inactive companies
When all of the following hold:
- a company is inactive
- the company size is at least 100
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
Rule: discount for older gold customers
When all of the following hold:
- a customer is gold
- the customer age is over 60
then:
- give the customer a discount of 15

## 25
MODEL: travel
Rule: report trips ending before they start
When all of the following hold:
- a trip's end date is before the trip's start date
then:
- report the trip

## 27
MODEL: people
Rule: flag active red-haired people
When all of the following hold:
- a person is active
- the person's hair colour is red
then:
- flag the person for review

## 28
MODEL: people
Rule: flag Bella if owner inactive
When all of the following hold:
- a person has a pet
- the pet name is "Bella"
- the person is inactive
then:
- flag the pet for review

## 31
MODEL: travel
Rule: report busy low-balance accounts
When all of the following hold:
- an account's balance is under $100
- the number of withdrawals of the account in the last 24 hours is at least 3
then:
- report the account

## 33
MODEL: travel
Rule: report customers over their credit limit
When all of the following hold:
- a customer's balance is over the customer's credit limit
then:
- report the customer

## 35
MODEL: travel
Rule: report customers with an account over their credit limit
When all of the following hold:
- a customer has an account
- the account balance is over the customer credit limit
then:
- report the customer

## 36
MODEL: travel
Rule: discount for customers over 65
When all of the following hold:
- a customer's age is over 65
then:
- give the customer a discount of 10

## 38
MODEL: billing
Rule: suspend on credit score drop
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer

## 40
MODEL: billing
Rule: escalate stale small last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager

## 41
MODEL: people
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
Rule: reject orders with item below cost
When all of the following hold:
- an order has an item
- the item price is under the item cost
then:
- reject the order

## 46
MODEL: billing
Rule: suspend low-score overdue customers
When all of the following hold:
- a customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer

## 55
MODEL: people
Rule: notify about old cats of seniors
When all of the following hold:
- a person's age is over 65
- the person has a pet
- the pet kind is cat
- the pet age is over 15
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
Rule: flag white pets of red-haired owners
When all of the following hold:
- a person has a pet
- the pet colour is white
- the person hair colour is red
then:
- flag the pet for review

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
- the person age is at least 65

Rule: flag seniors with many pets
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
- the category of the product of the order is "tools"
then:
- notify account manager about the customer

## 68
MODEL: people
Rule: flag grey older people
When all of the following hold:
- a person's hair colour is grey
- the person age is over 70
then:
- flag the person for review

## 71
MODEL: billing
Rule: order exceeds twice highest payment
When all of the following hold:
- a customer has an order
- the order amount is over 2 times the highest payment amount of the customer
then:
- notify account manager about the order

## 72
MODEL: travel
Rule: gold customers on cancelled flights
When all of the following hold:
- a flight is cancelled
- the flight has a customer
- the customer is gold
then:
- alert customer service about the customer

## 75
MODEL: travel
Rule: coupons worth over $200
When all of the following hold:
- there is a customer
- the sum of the coupon amounts of the customer is over $200
then:
- alert customer service about the customer

## 80
MODEL: travel
Rule: cancelled crowded flights
When all of the following hold:
- a flight is cancelled
- the number of customers of the flight is over 200
then:
- alert operations about the flight

## 81
MODEL: billing
Rule: escalate customers with large overdue invoice
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $500
then:
- escalate the customer to collections

## 82
MODEL: people
Rule: flag companies where no employee has a pet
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
Rule: popular product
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
- the pet kind is dog
- the pet age is over the person age
then:
- flag the pet for review

## 88
MODEL: travel
Rule: no coupons over limit
When all of the following hold:
- a customer has no coupons
- the customer balance is over the customer credit limit
then:
- report the customer

## 89
MODEL: travel
Rule: report overdue open rental
When all of the following hold:
- a rental is open
- the rental end date is more than 2 days ago
then:
- report the rental

## 92
MODEL: people
Rule: dog and cat same colour
When all of the following hold:
- a person has a pet A
- the person has a pet B
- pet A's kind is dog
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
Rule: repeat same-product orders within a day
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order A is within 1 days of order B
then:
- notify account manager about the customer

## 101
MODEL: travel
Rule: car over service mileage
When all of the following hold:
- a rental has a car
- the car odometer is over the car service mileage
then:
- report the rental

## 102
MODEL: billing
Rule: suspended customers without recent payment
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
Rule: suspend customers with large overdue total
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer

## 111
MODEL: travel
Rule: reading above threshold
When all of the following hold:
- a sensor has a reading
- the reading value is over the sensor threshold
then:
- report the sensor

## 114
MODEL: travel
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
MODEL: travel
Rule: pickup and return in different countries
When all of the following hold:
- there is a rental
- the country of the pickup branch of the rental is not the country of the return branch of the rental
then:
- report the rental

## 118
MODEL: people
Rule: bird of tall owner
When all of the following hold:
- a person has a pet
- the pet kind is bird
- the person height is over 190
then:
- flag the pet for review

## 119
MODEL: people
Rule: employees of inactive companies
When all of the following hold:
- a company is inactive
- the company has a person
then:
- flag the person for review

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
Rule: inactive person at active company
When all of the following hold:
- a company is active
- the company has a person
- the person is not active
then:
- flag the person for review

## 125
MODEL: billing
Rule: suspend inactive payers
When all of the following hold:
- a customer has had no payment in 90 days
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
  - a withdrawal A occurs
  within 1 hour
  for the same account
- withdrawal A's amount is over $5,000
then:
- alert compliance about the account

## 128
MODEL: travel
Rule: mark stale new orders late
When all of the following hold:
- an order is new
- the order placed is more than 5 days ago
then:
- mark the order as late

## 129
MODEL: travel
Rule: silver customers without coupons
When all of the following hold:
- a customer is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer

## 131
MODEL: billing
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

## 133
MODEL: billing
Rule: suspend customers with invoice and no payments
When all of the following hold:
- a customer has an invoice
- the invoice total is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer

## 134
MODEL: travel
Rule: report bronze big spenders
When all of the following hold:
- a customer is bronze
- the sum of the order totals of the customer is at least $10,000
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

## 140
MODEL: billing
Rule: credit score falls below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer

## 147
MODEL: billing
Definition: a customer is delinquent if all of the following hold:
- the customer has an overdue invoice
- the customer has had no payment in 60 days

Rule: escalate delinquent low-score customers
When all of the following hold:
- a customer is delinquent
- the customer credit score is under 500
then:
- escalate the customer to legal
