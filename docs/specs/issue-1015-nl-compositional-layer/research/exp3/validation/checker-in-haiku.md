## 2
MODEL: people
Rule: flag large inactive companies
When all of the following hold:
- a company is inactive
- the company's size is at least 500
then:
- flag the company for review

## 4
MODEL: travel
Rule: report customers with at most two rentals
When all of the following hold:
- there is a customer
- the customer has at most 2 rentals
then:
- report the customer

## 8
MODEL: billing
Rule: escalate customers with many overdue invoices and low credit
When all of the following hold:
- there is a customer
- the customer has at least 3 overdue invoices
- the customer's credit score is under 600
then:
- escalate the customer to legal

## 12
MODEL: people
Rule: flag employees of inactive companies
When all of the following hold:
- a company is inactive
- the company has a person A
then:
- flag person A for review

## 16
MODEL: people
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
MODEL: travel
Rule: reject rentals with a barred driver
When all of the following hold:
- a rental has a driver A
- driver A is barred
then:
- reject the rental

## 19
MODEL: billing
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
MODEL: people
Rule: flag white birds
When all of the following hold:
- there is a pet
- the pet's kind is bird
- the pet's colour is white
then:
- flag the pet for review

## 21
MODEL: people
Rule: flag large inactive companies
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
  within 1 hour
  for the same account
then:
- alert compliance about the account

## 23
MODEL: travel
Rule: discount older gold customers
When all of the following hold:
- there is a customer
- the customer's category is gold
- the customer's age is over 60
then:
- give the customer a discount of 15

## 25
MODEL: travel
Rule: report trips that end before they start
When all of the following hold:
- there is a trip
- the trip's end date is before the trip's start date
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
Rule: flag Bella's pet if its owner is inactive
When all of the following hold:
- there is a pet
- the pet's name is "Bella"
- the owner of the pet is inactive
then:
- flag the pet for review

## 31
MODEL: travel
Rule: report accounts with frequent recent withdrawals and low balance
When all of the following hold:
- there is an account
- the number of withdrawals of the account in the last 24 hours is at least 3
- the account's balance is under $100
then:
- report the account

## 33
MODEL: travel
Rule: report customers over their credit limit
When all of the following hold:
- there is a customer
- the customer's balance is over the customer's credit limit
then:
- report the customer

## 36
MODEL: travel
Rule: discount customers over 65
When all of the following hold:
- there is a customer
- the customer's age is over 65
then:
- give the customer a discount of 10

## 38
MODEL: billing
Rule: suspend customers whose credit score drops below 500
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer

## 40
MODEL: billing
Rule: escalate customers with a small, old last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager

## 42
MODEL: billing
Rule: flag accounts with repeated login failures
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
Rule: reject orders containing an item sold below cost
When all of the following hold:
- an order has an item A
- the price of item A is under the cost of item A
then:
- reject the order

## 46
MODEL: billing
Rule: suspend low-credit customers with overdue invoices
When all of the following hold:
- there is a customer
- the customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer

## 49
MODEL: travel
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

## 55
MODEL: people
Rule: notify senior owners about old cats
When all of the following hold:
- there is a person
- the person's age is over 65
- the person has a pet A
- pet A's kind is cat
- pet A's age is over 15
then:
- notify the person about pet A

## 59
MODEL: billing
Rule: notify compliance about closed customers with pending invoices
When all of the following hold:
- a customer is closed
- the customer has a pending invoice
then:
- notify compliance about the customer

## 60
MODEL: people
Rule: flag white pets owned by red-haired people
When all of the following hold:
- there is a pet
- the pet's colour is white
- the hair colour of the owner of the pet is red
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
- the person's age is at least 65

Rule: flag seniors with many pets
When all of the following hold:
- a person is senior
- the person has at least 3 pets
then:
- flag the person for review

## 67
MODEL: billing
Rule: notify account manager about customers with tools orders and payments
When all of the following hold:
- a customer has an order A
- the customer has a payment
- the category of the product of order A is "tools"
then:
- notify account manager about the customer

## 68
MODEL: people
Rule: flag grey-haired people over 70
When all of the following hold:
- there is a person
- the person's hair colour is grey
- the person's age is over 70
then:
- flag the person for review

## 71
MODEL: billing
Rule: report orders worth over twice the customer's highest payment
When all of the following hold:
- there is an order
- the amount of the order is over 2 times the highest payment amount of the customer of the order
then:
- notify account manager about the order

## 72
MODEL: travel
Rule: alert customer service about gold customers on cancelled flights
When all of the following hold:
- a customer has a flight A
- flight A is cancelled
- the customer's category is gold
then:
- alert customer service about the customer

## 75
MODEL: travel
Rule: alert customer service about customers with valuable coupons
When all of the following hold:
- there is a customer
- the sum of the coupon amounts of the customer is over $200
then:
- alert customer service about the customer

## 80
MODEL: travel
Rule: alert operations about large cancelled flights
When all of the following hold:
- there is a flight
- the flight is cancelled
- the number of passengers of the flight is over 200
then:
- alert operations about the flight

## 81
MODEL: billing
Rule: escalate customers with overdue invoices over $500
When all of the following hold:
- a customer has an overdue invoice A
- the total of invoice A is over $500
then:
- escalate the customer to collections

## 82
MODEL: people
Rule: flag companies with no employee pets
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person A
    - person A has a pet
then:
- flag the company for review

## 86
MODEL: people
Rule: flag dogs older than their owner
When all of the following hold:
- there is a person
- the person has a pet A
- pet A's kind is dog
- the age of pet A is over the age of the person
then:
- flag pet A for review

## 88
MODEL: travel
Rule: report customers over credit limit with no coupons
When all of the following hold:
- there is a customer
- the customer has no coupons
- the customer's balance is over the customer's credit limit
then:
- report the customer

## 89
MODEL: travel
Rule: report open rentals past their end date
When all of the following hold:
- there is a rental
- the rental is open
- the end date of the rental is more than 2 days ago
then:
- report the rental

## 92
MODEL: people
Rule: flag people owning a dog and a cat of the same colour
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
Rule: notify account manager when invoices go overdue
When all of the following hold:
- an invoice becomes overdue
then:
- notify account manager about the invoice

## 98
MODEL: billing
Rule: notify account manager about customers with repeat same-product orders
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order B is within 1 day of order A
then:
- notify account manager about the customer

## 101
MODEL: travel
Rule: report rentals with cars over service mileage
When all of the following hold:
- a rental has a car A
- the odometer of car A is over the service mileage of car A
then:
- report the rental

## 102
MODEL: billing
Rule: escalate suspended customers without recent payments
When all of the following hold:
- a customer is suspended
- none of:
  - the customer has had a payment in 14 days
then:
- escalate the customer to legal

## 104
MODEL: billing
Definition: an invoice is large if all of the following hold:
- the invoice total is over $5,000

## 105
MODEL: billing
Rule: suspend customers with a large overdue total
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer

## 111
MODEL: travel
Rule: report sensors with readings above threshold
When all of the following hold:
- there is a sensor
- the sensor has a reading A
- the value of reading A is over the threshold of the sensor
then:
- report the sensor

## 114
MODEL: travel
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
MODEL: travel
Rule: report rentals returned across countries
When all of the following hold:
- there is a rental
- the country of the pickup branch of the rental is not the country of the return branch of the rental
then:
- report the rental

## 118
MODEL: people
Rule: flag bird pets of tall owners
When all of the following hold:
- a person has a pet A
- pet A's kind is bird
- the person's height is over 190
then:
- flag pet A for review

## 119
MODEL: people
Rule: flag employees of inactive companies
When all of the following hold:
- a company is inactive
- the company has a person A
then:
- flag person A for review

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
Rule: flag inactive people employed by active companies
When all of the following hold:
- there is a person
- the person's status is not active
- the status of the employer of the person is active
then:
- flag the person for review

## 124
MODEL: travel
Rule: report rentals returned to another branch
When all of the following hold:
- there is a rental
- the return branch of the rental is not the pickup branch of the rental
then:
- report the rental

## 125
MODEL: billing
Rule: suspend customers with no recent payments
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
MODEL: travel
Rule: mark stale new orders as late
When all of the following hold:
- there is an order
- the order is new
- the placed time of the order is more than 5 days ago
then:
- mark the order as late

## 129
MODEL: travel
Rule: alert customer service about silver customers with trips and no coupons
When all of the following hold:
- there is a customer
- the customer's category is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer

## 131
MODEL: billing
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

## 133
MODEL: billing
Rule: suspend customers with large invoices and no recent payments
When all of the following hold:
- a customer has an invoice A
- the total of invoice A is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer

## 134
MODEL: travel
Definition: a customer is big if all of the following hold:
- the sum of the order totals of the customer is at least $10,000

Rule: report bronze big spenders
When all of the following hold:
- a customer is big
- the customer's category is bronze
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

## 140
MODEL: billing
Rule: notify account manager about customers whose credit score drops below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer

## 147
MODEL: billing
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
MODEL: travel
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

## 150
MODEL: people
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
