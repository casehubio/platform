## 1
MODEL: billing
Rule: large invoices go to compliance
When all of the following hold:
- there is an invoice
- the invoice total is over $50,000
then:
- notify compliance about the invoice

## 2
MODEL: travel
Rule: tight connection
When all of the following hold:
- a customer has a flight A
- the customer has a flight B
- flight B's scheduled departure is after flight A's scheduled arrival
- flight B's scheduled departure is within 1 hours after flight A's scheduled arrival
then:
- alert customer service about the customer

## 3
MODEL: billing
Rule: login failure without reset
When all of the following hold:
- in order:
  - a login fails
  - no password reset within 10 minutes
  for the same account
then:
- flag the account for review

## 4
MODEL: travel
Definition: a customer is a minor if all of the following hold:
- the customer's age is under 18

## 5
MODEL: travel
Rule: report orders with an expensive item
When all of the following hold:
- an order has an item
- the item price is over $10,000
then:
- report the order

## 6
MODEL: billing
Rule: high overdue exposure
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is over $10,000
then:
- escalate the customer to collections

## 7
MODEL: travel
Rule: sensor goes quiet
When all of the following hold:
- in order:
  - a reading occurs
  - no reading within 10 minutes
  for the same sensor
then:
- alert operations about the sensor

## 8
MODEL: travel
Rule: reject order over credit limit
When all of the following hold:
- a customer has an order
- the customer's balance is over the customer's credit limit
then:
- reject the order

## 9
MODEL: travel
Rule: overlapping rentals
When all of the following hold:
- a customer has a rental A
- the customer has a rental B
- rental B's start date is after rental A's start date
- not: rental B's start date is after rental A's end date
- not: rental B's end date is before rental A's start date
then:
- reject rental B

## 10
MODEL: billing
Rule: repeated login failures
When all of the following hold:
- in order:
  - 5 or more times: a login fails
  within 3 minutes
  for the same account
then:
- flag the account for review

## 11
MODEL: travel
Rule: airports reachable from LHR
When all of the following hold:
- a flight has an origin
- the code of the origin of the flight is "LHR"
then:
- report the destination of the flight
> NOTE: recursion (reachable through any number of stops) cannot be expressed; this only covers direct flights from LHR.

## 12
MODEL: travel
Rule: discount for big order
When all of the following hold:
- a customer has an order
- the order total is over $200
then:
- give the customer a discount of 15

Rule: default discount
When all of the following hold:
- there is a customer
- the number of orders of the customer with total over $200 is 0
then:
- give the customer a discount of 5

## 13
MODEL: billing
Definition: a payment is a suspected duplicate if all of the following hold:
- the customer of the payment has another payment
- the payment and the other payment have the same amount
- the payment and the other payment have the same date

## 14
MODEL: travel
Rule: arrival overdue
When all of the following hold:
- a flight is departed
- the flight's scheduled arrival is more than 0 seconds ago
- the flight has no arrival
then:
- alert operations about the flight
> NOTE: "when the scheduled arrival time comes round" (a timeout against a property time) cannot be expressed as a trigger; this is a state check instead.

## 15
MODEL: billing
Rule: mid credit score
When all of the following hold:
- a customer's credit score is at least 300
- the customer's credit score is under 500
then:
- escalate the customer to account manager

## 16
MODEL: travel
Rule: child and senior gold passengers
When all of the following hold:
- a flight has a gold customer A
- the flight has a gold customer B
- customer A's age is at most 15
- customer B's age is at least 65
then:
- alert customer service about the flight

## 17
MODEL: billing
Rule: automated looking transfer
When all of the following hold:
- in order:
  - a transfer is requested
  - a transfer is approved
  within 10 seconds
  for the same account
then:
- notify compliance about the account

## 18
MODEL: travel
Rule: sensor low and high readings
When all of the following hold:
- there is a sensor
- the lowest reading value of the sensor is under 20
- the average reading value of the sensor is over 70
then:
- alert operations about the sensor

## 19
MODEL: travel
Rule: dropped off at wrong branch
When all of the following hold:
- there is a rental
- the drop-off branch of the rental is not the return branch of the rental
then:
- report the rental

## 20
MODEL: billing
Rule: unpaid past due invoice
When all of the following hold:
- a customer has an invoice
- the invoice due date is more than 0 days ago
- the number of payments of the customer with amount equal to the invoice total is 0
then:
- set the invoice status to overdue

## 21
MODEL: billing
Rule: all invoices paid
When all of the following hold:
- there is a customer
- the customer has no pending invoices
- the customer has no overdue invoices
then:
- set the customer status to active

## 22
MODEL: travel
Rule: report each expensive item
When all of the following hold:
- an order has an item
- the item price is over $10,000
then:
- report the item

## 23
MODEL: travel
Rule: doubled withdrawal
When all of the following hold:
- in order:
  - a withdrawal A occurs
  - a withdrawal B occurs
  within 10 minutes
  for the same account
- withdrawal B's amount is at least 2 times the amount of withdrawal A
then:
- alert compliance about the account

## 24
MODEL: travel
Definition: a sensor is running hot if all of the following hold:
- the highest reading value of the sensor is over the threshold of the sensor

## 25
MODEL: billing
Rule: reactivate wrongly suspended
When all of the following hold:
- a customer is suspended
- the customer has no overdue invoices
then:
- set the customer status to active

## 26
MODEL: travel
Rule: purchase during trip
When all of the following hold:
- a purchase occurs
- the customer of the purchase has a trip
- not: the purchase is before the trip's start date
- not: the purchase is after the trip's end date
then:
- report the purchase

## 27
MODEL: billing
Rule: three identical transfer requests
When all of the following hold:
- in order:
  - a transfer request A occurs
  - a transfer request B occurs
  - a transfer request C occurs
  for the same account
- transfer request A and transfer request B have the same amount
- transfer request B and transfer request C have the same amount
then:
- flag the account for review

## 28
MODEL: travel
Rule: rental too long
When all of the following hold:
- there is a rental
- the rental's end date is more than 90 days after the rental's start date
then:
- report the rental

## 29
MODEL: travel
Rule: purchases add up
When all of the following hold:
- a purchase occurs
- the sum of the purchase amounts of the customer of the purchase is over $300
then:
- give the customer of the purchase a discount of 10
- set the category of the customer of the purchase to gold

## 30
MODEL: billing
Rule: approval after reset without logout
When all of the following hold:
- in order:
  - a password reset is requested
  - a transfer is approved
  with no logout in between
  for the same account
then:
- flag the account for review

## 31
MODEL: travel
> NOTE: a named relation between two flights (the replacement flight of a cancelled flight) needs a definition with two subjects, which is not supported; nothing written.

## 32
MODEL: billing
Rule: burst of transfer requests
When all of the following hold:
- there is an account
- the number of transfer requests of the account in the last 10 minutes is 10
- the number of transfer requests of the account with amount over $1,000 in the last 10 minutes is at least 4
then:
- flag the account for review

## 33
MODEL: travel
Rule: withdrawal over balance
When all of the following hold:
- a withdrawal occurs
- the withdrawal amount is over the balance of the account of the withdrawal
then:
- alert compliance about the withdrawal

## 34
MODEL: travel
Rule: purchase burst
When all of the following hold:
- a purchase occurs
- the number of purchases of the customer of the purchase in the last 7 days is at least 4
then:
- alert compliance about the customer of the purchase

## 35
MODEL: billing
Definition: a customer is in good standing if all of the following hold:
- the customer is active
- the customer's credit score is at least 600

## 36
MODEL: travel
Rule: rescheduled after bag loaded
When all of the following hold:
- in order:
  - a bag is loaded
  - a flight is rescheduled
  for the same flight
then:
- alert operations about the flight

## 37
MODEL: billing
Definition: an order is hardware if all of the following hold:
- the category of the product of the order is "hardware"

Rule: large hardware spend
When all of the following hold:
- there is a customer
- the sum of the hardware order amounts of the customer is over $10,000
then:
- escalate the customer to account manager

## 38
MODEL: travel
Rule: three withdrawals on three accounts of one customer
When all of the following hold:
- in order:
  - all of:
    - a withdrawal A occurs
    - a withdrawal B occurs
    - a withdrawal C occurs
  within 10 minutes
- the account of withdrawal A is not the account of withdrawal B
- the account of withdrawal A is not the account of withdrawal C
- the account of withdrawal B is not the account of withdrawal C
- the customer of the account of withdrawal A is the customer of the account of withdrawal B
- the customer of the account of withdrawal B is the customer of the account of withdrawal C
then:
- alert compliance about the customer of the account of withdrawal A

## 39
MODEL: billing
> NOTE: "customer has no last payment date on file" (is unknown / undefined) cannot be expressed; nothing written.

## 40
MODEL: travel
Rule: no departure an hour after bag loaded
When all of the following hold:
- in order:
  - a bag is loaded
  - no departure within 60 minutes
  for the same flight
then:
- alert operations about the flight

Rule: late departure after bag loaded
When all of the following hold:
- in order:
  - a bag is loaded
  - a departure occurs
  for the same flight
- not: the departure is within 30 minutes after the bag loading
then:
- alert operations about the flight

## 41
MODEL: travel
Definition: a flight is roomy if all of the following hold:
- the flight capacity is over the number of customers of the flight

## 42
MODEL: billing
Rule: suspend risky invoice holders
When all of the following hold:
- a customer has an invoice
- any of:
  - the invoice is overdue
  - the invoice total is over $100,000
then:
- suspend the customer

## 43
MODEL: travel
Rule: gold discount
When all of the following hold:
- a customer is gold
- any of:
  - the customer's balance is at most the customer's credit limit
  - the customer's age is at least 65
then:
- give the customer a discount of 10

## 44
MODEL: billing
Rule: tiny then large transfer
When all of the following hold:
- in order:
  - a transfer request A occurs
  - a transfer request B occurs
  within 60 seconds
  for the same account
- transfer request A's amount is under $1
- transfer request B's amount is over $500
then:
- flag the account for review

## 45
MODEL: travel
Rule: return near purchase
When all of the following hold:
- a return occurs
- the customer of the return has a purchase
- the return is within 7 days of the purchase
then:
- alert customer service about the customer of the return
> NOTE: dropped "same calendar week" (not supported); replaced by "within 7 days of".

## 46
MODEL: travel
Rule: chargers without adapter
When all of the following hold:
- there is an order
- the number of items of the order with name equal to "Phone Charger" is over 5
- the number of items of the order with name equal to "Travel Adapter" is 0
then:
- alert customer service about the order

## 47
MODEL: billing
Rule: customer without orders
When all of the following hold:
- there is a customer
- the customer has no orders
then:
- notify account manager about the customer

## 48
MODEL: travel
> NOTE: "never reports a reading at or below the threshold in the next five minutes" needs a condition on a timeout/absence of a specific kind of event, which is not supported; nothing written.

## 49
MODEL: travel
> NOTE: a symmetric relation between two airports (a definition with two subjects) is not supported; nothing written.

## 50
MODEL: billing
Rule: suspicious sequence
When all of the following hold:
- in order:
  - a login fails
  - a password reset is requested
  - a transfer is requested
  within 60 minutes
  for the same account
then:
- flag the account for review
- notify compliance about the account

## 51
MODEL: travel
Rule: report big orders
When all of the following hold:
- there is an order
- the order total is over $500
then:
- report the order

## 52
MODEL: travel
Rule: average reading above threshold
When all of the following hold:
- there is a sensor
- the average reading value of the sensor in the last 10 minutes rises above the threshold of the sensor
then:
- alert operations about the sensor

## 53
MODEL: billing
Rule: first pending invoice
When all of the following hold:
- a customer has a pending invoice
then:
- notify account manager about the earliest pending invoice of the customer

## 54
MODEL: travel
> NOTE: dividing a total by the number of days of a trip is arithmetic beyond "<number> times <property>"; nothing written.

## 55
MODEL: travel
Rule: purchase long after departure
When all of the following hold:
- a purchase occurs
- the customer of the purchase has a flight
- the flight has a departure
- the purchase is more than 2 hours after the departure
then:
- report the purchase

## 56
MODEL: billing
Rule: three overdue invoices
When all of the following hold:
- there is a customer
- the number of overdue invoices of the customer is at least 3
then:
- suspend the customer
> NOTE: the named "overdue count" cannot be defined as a property; inlined as a count.

## 57
MODEL: billing
Rule: approval above preceding request
When all of the following hold:
- in order:
  - a transfer is requested
  - a transfer is approved
  with no transfer request in between
  for the same account
- the amount of the transfer approval is over the amount of the transfer request
then:
- flag the account for review

## 58
MODEL: travel
Rule: open rental with barred driver
When all of the following hold:
- a rental is open
- the rental has a driver
- the driver is barred
then:
- reject the rental

## 59
MODEL: travel
Rule: cancellations alert
When all of the following hold:
- there is a cancelled flight
then:
- alert operations about the number of cancelled flights

## 60
MODEL: travel
Rule: withdrawal without recent login
When all of the following hold:
- a withdrawal occurs
- the account of the withdrawal has had no login in 60 seconds
then:
- report the withdrawal

## 61
MODEL: billing
Definition: an order is a repeat order if all of the following hold:
- the customer of the order has another order
- the product of the order is the product of the other order
- the other order is within 30 days before the order

## 62
MODEL: travel
Rule: three high readings in a row
When all of the following hold:
- in order:
  - a reading A occurs
  - a reading B occurs
  - a reading C occurs
  within 90 seconds
  with no reading in between
  for the same sensor
- reading A's value is over the threshold of the sensor
- reading B's value is over the threshold of the sensor
- reading C's value is over the threshold of the sensor
then:
- alert operations about the sensor

## 63
MODEL: travel
Rule: sensor quiet
When all of the following hold:
- in order:
  - a reading occurs
  - no reading within 10 minutes
  for the same sensor
then:
- alert operations about the sensor
> NOTE: dropped the repeated alert every 10 minutes while no new reading arrives (periodic firing not supported); alerts once.

## 64
MODEL: travel
Rule: fraud warning and withdrawal
When all of the following hold:
- in order:
  - all of:
    - a fraud warning occurs
    - a withdrawal occurs
  within 30 seconds
  for the same account
then:
- alert compliance about the account

## 65
MODEL: billing
Rule: no approval after request
When all of the following hold:
- in order:
  - a transfer is requested
  - no transfer approval within 24 hours
  for the same account
then:
- notify account manager about the account
> NOTE: dropped "approval for at least the requested amount" (condition on a timeout not supported); any approval counts.

## 66
MODEL: travel
Rule: late undelivered order
When all of the following hold:
- there is an order
- the order is not delivered
- the order placed is more than 5 days ago
then:
- mark the order as late
