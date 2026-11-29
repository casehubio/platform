# Prototype report: authored-r1.md

Default model: billing. Sections: 66.

| ACCEPTED | REJECTED (author error or unsupported) | REJECTED (not implemented in prototype) |
|---|---|---|
| 56 | 10 | 0 |

Diagnostics by category: {REFERENCE=3, STRUCTURE=6, UNKNOWN_WORD=1}

| Section | Status | Diagnostics (category@line) |
|---|---|---|
| 1 | ACCEPTED |  |
| 2 | ACCEPTED |  |
| 3 | ACCEPTED |  |
| 4 | ACCEPTED |  |
| 5 | ACCEPTED |  |
| 6 | ACCEPTED |  |
| 7 | ACCEPTED |  |
| 8 | ACCEPTED |  |
| 9 | ACCEPTED |  |
| 10 | ACCEPTED |  |
| 11 | ACCEPTED |  |
| 12 | REJECTED | REFERENCE@14 |
| 13 | ACCEPTED |  |
| 14 | ACCEPTED |  |
| 15 | ACCEPTED |  |
| 16 | ACCEPTED |  |
| 17 | ACCEPTED |  |
| 18 | ACCEPTED |  |
| 19 | ACCEPTED |  |
| 20 | REJECTED | REFERENCE@8 |
| 21 | ACCEPTED |  |
| 22 | ACCEPTED |  |
| 23 | ACCEPTED |  |
| 24 | ACCEPTED |  |
| 25 | ACCEPTED |  |
| 26 | ACCEPTED |  |
| 27 | ACCEPTED |  |
| 28 | ACCEPTED |  |
| 29 | ACCEPTED |  |
| 30 | ACCEPTED |  |
| 31 | REJECTED | STRUCTURE@1 |
| 32 | ACCEPTED |  |
| 33 | ACCEPTED |  |
| 34 | ACCEPTED |  |
| 35 | ACCEPTED |  |
| 36 | ACCEPTED |  |
| 37 | ACCEPTED |  |
| 38 | ACCEPTED |  |
| 39 | REJECTED | STRUCTURE@1 |
| 40 | ACCEPTED |  |
| 41 | REJECTED | STRUCTURE@2 |
| 42 | ACCEPTED |  |
| 43 | ACCEPTED |  |
| 44 | ACCEPTED |  |
| 45 | ACCEPTED |  |
| 46 | REJECTED | REFERENCE@8 |
| 47 | ACCEPTED |  |
| 48 | REJECTED | STRUCTURE@1 |
| 49 | REJECTED | STRUCTURE@1 |
| 50 | ACCEPTED |  |
| 51 | ACCEPTED |  |
| 52 | ACCEPTED |  |
| 53 | ACCEPTED |  |
| 54 | REJECTED | STRUCTURE@1 |
| 55 | ACCEPTED |  |
| 56 | ACCEPTED |  |
| 57 | ACCEPTED |  |
| 58 | ACCEPTED |  |
| 59 | REJECTED | UNKNOWN_WORD@6 |
| 60 | ACCEPTED |  |
| 61 | ACCEPTED |  |
| 62 | ACCEPTED |  |
| 63 | ACCEPTED |  |
| 64 | ACCEPTED |  |
| 65 | ACCEPTED |  |
| 66 | ACCEPTED |  |

## 1 — ACCEPTED  (model: billing)

```
Rule: large invoices go to compliance
When all of the following hold:
- there is an invoice
- the invoice total is over $50,000
then:
- notify compliance about the invoice
```

Tree:

```
Rule: large invoices go to compliance
  fires once per: $invoice
  all of
    new $invoice | exists($invoice)
    gt($invoice.total, $50000)
  then
    notify_about('compliance', $invoice)
```

## 2 — ACCEPTED  (model: travel)

```
Rule: tight connection
When all of the following hold:
- a customer has a flight A
- the customer has a flight B
- flight B's scheduled departure is after flight A's scheduled arrival
- flight B's scheduled departure is within 1 hours after flight A's scheduled arrival
then:
- alert customer service about the customer
```

Tree:

```
Rule: tight connection
  fires once per: $customer   | only has to exist: $flight_A, $flight_B
  all of
    new $customer, $flight_A in $customer.flights | has($customer, $flight_A)
    new $flight_B in $customer.flights | has($customer, $flight_B)
    after($flight_B.scheduled_departure, $flight_A.scheduled_arrival)
    within_after($flight_B.scheduled_departure, 1 hour, $flight_A.scheduled_arrival)
  then
    alert_about('customer service', $customer)
```

## 3 — ACCEPTED  (model: billing)

```
Rule: login failure without reset
When all of the following hold:
- in order:
  - a login fails
  - no password reset within 10 minutes
  for the same account
then:
- flag the account for review
```

Tree:

```
Rule: login failure without reset
  fires once per: $account   | only has to exist: $login_failure
  all of
    in order
      new $login_failure | event($login_failure)
      timeout: no password reset within 10 minute
      for the same account
  then
    flag_for_review($account)
```

## 4 — ACCEPTED  (model: travel)

```
Definition: a customer is a minor if all of the following hold:
- the customer's age is under 18
```

Tree:

```
Definition: customer is 'minor' (subject $customer)
  all of
    lt($customer.age, 18)
```

## 5 — ACCEPTED  (model: travel)

```
Rule: report orders with an expensive item
When all of the following hold:
- an order has an item
- the item price is over $10,000
then:
- report the order
```

Tree:

```
Rule: report orders with an expensive item
  fires once per: $order   | only has to exist: $item
  all of
    new $order, $item in $order.items | has($order, $item)
    gt($item.price, $10000)
  then
    report($order)
```

## 6 — ACCEPTED  (model: billing)

```
Rule: high overdue exposure
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is over $10,000
then:
- escalate the customer to collections
```

Tree:

```
Rule: high overdue exposure
  fires once per: $customer
  all of
    new $customer | exists($customer)
    gt(sum($customer.invoices[status=overdue] . total), $10000)
  then
    escalate_to($customer, 'collections')
```

## 7 — ACCEPTED  (model: travel)

```
Rule: sensor goes quiet
When all of the following hold:
- in order:
  - a reading occurs
  - no reading within 10 minutes
  for the same sensor
then:
- alert operations about the sensor
```

Tree:

```
Rule: sensor goes quiet
  fires once per: $sensor   | only has to exist: $reading
  all of
    in order
      new $reading | event($reading)
      timeout: no reading within 10 minute
      for the same sensor
  then
    alert_about('operations', $sensor)
```

## 8 — ACCEPTED  (model: travel)

```
Rule: reject order over credit limit
When all of the following hold:
- a customer has an order
- the customer's balance is over the customer's credit limit
then:
- reject the order
```

Tree:

```
Rule: reject order over credit limit
  fires once per: $order   | only has to exist: $customer
  all of
    new $customer, $order in orders(customer=$customer) | has($customer, $order)
    gt($customer.balance, $customer.credit_limit)
  then
    reject($order)
```

## 9 — ACCEPTED  (model: travel)

```
Rule: overlapping rentals
When all of the following hold:
- a customer has a rental A
- the customer has a rental B
- rental B's start date is after rental A's start date
- not: rental B's start date is after rental A's end date
- not: rental B's end date is before rental A's start date
then:
- reject rental B
```

Tree:

```
Rule: overlapping rentals
  fires once per: $rental_B   | only has to exist: $customer, $rental_A
  all of
    new $customer, $rental_A in $customer.rentals | has($customer, $rental_A)
    new $rental_B in $customer.rentals | has($customer, $rental_B)
    after($rental_B.start_date, $rental_A.start_date)
    not after($rental_B.start_date, $rental_A.end_date)
    not before($rental_B.end_date, $rental_A.start_date)
  then
    reject($rental_B)
```

## 10 — ACCEPTED  (model: billing)

```
Rule: repeated login failures
When all of the following hold:
- in order:
  - 5 or more times: a login fails
  within 3 minutes
  for the same account
then:
- flag the account for review
```

Tree:

```
Rule: repeated login failures
  fires once per: $account   | only has to exist: $login_failure
  all of
    in order
      5 or more times: new $login_failure | event($login_failure)
      within 3 minute
      for the same account
  then
    flag_for_review($account)
```

## 11 — ACCEPTED  (model: travel)

```
Rule: airports reachable from LHR
When all of the following hold:
- a flight has an origin
- the code of the origin of the flight is "LHR"
then:
- report the destination of the flight
```

Tree:

```
Rule: airports reachable from LHR
  fires once per: $flight   | only has to exist: $airport
  all of
    new $flight, $airport in $flight.origin | has($flight, $airport)
    eq($flight.origin.code, "LHR")
  then
    report($flight.destination)
```

## 12 — REJECTED  (model: travel)

```
Rule: discount for big order
When all of the following hold:
- a customer has an order
- the order total is over $200
then:
- give the customer a discount of 15

Rule: default discount
When all of the following hold:
- there is a customer
- none of:
  - the customer has an order
  - the order total is over $200
then:
- give the customer a discount of 5
```

Diagnostics:

```
line 14: `the order total is over $200`
  reason [REFERENCE]: unresolved reference 'the order': an order is introduced on line 13, but inside a group or 'not:' item; it cannot be referred to from here
  nearest form: <property> is over <value>
  available: things in scope: [the customer (line 11)]
  suggestion: introduce the order before the group, at the outer level, if it is needed here
```

## 13 — ACCEPTED  (model: billing)

```
Definition: a payment is a suspected duplicate if all of the following hold:
- the customer of the payment has another payment
- the payment and the other payment have the same amount
- the payment and the other payment have the same date
```

Tree:

```
Definition: payment is 'suspected duplicate' (subject $payment)
  all of
    new $payment_other in $payment.customer.payments (a different one) | has($payment.customer, $payment_other)
    same($payment.amount, $payment_other.amount)
    same($payment.date, $payment_other.date)
```

## 14 — ACCEPTED  (model: travel)

```
Rule: arrival overdue
When all of the following hold:
- a flight is departed
- the flight's scheduled arrival is more than 0 seconds ago
- the flight has no arrival
then:
- alert operations about the flight
```

Tree:

```
Rule: arrival overdue
  fires once per: $flight
  all of
    new $flight | is($flight[status=departed])
    more_than_ago($flight.scheduled_arrival, 0 second)
    none(arrivals(flight=$flight))
  then
    alert_about('operations', $flight)
```

## 15 — ACCEPTED  (model: billing)

```
Rule: mid credit score
When all of the following hold:
- a customer's credit score is at least 300
- the customer's credit score is under 500
then:
- escalate the customer to account manager
```

Tree:

```
Rule: mid credit score
  fires once per: $customer
  all of
    new $customer | ge($customer.credit_score, 300)
    lt($customer.credit_score, 500)
  then
    escalate_to($customer, 'account manager')
```

## 16 — ACCEPTED  (model: travel)

```
Rule: child and senior gold passengers
When all of the following hold:
- a flight has a gold customer A
- the flight has a gold customer B
- customer A's age is at most 15
- customer B's age is at least 65
then:
- alert customer service about the flight
```

Tree:

```
Rule: child and senior gold passengers
  fires once per: $flight   | only has to exist: $customer_A, $customer_B
  all of
    new $flight, $customer_A in $flight.passengers[category=gold] | has($flight, $customer_A)
    new $customer_B in $flight.passengers[category=gold] | has($flight, $customer_B)
    le($customer_A.age, 15)
    ge($customer_B.age, 65)
  then
    alert_about('customer service', $flight)
```

## 17 — ACCEPTED  (model: billing)

```
Rule: automated looking transfer
When all of the following hold:
- in order:
  - a transfer is requested
  - a transfer is approved
  within 10 seconds
  for the same account
then:
- notify compliance about the account
```

Tree:

```
Rule: automated looking transfer
  fires once per: $account   | only has to exist: $transfer_request, $transfer_approval
  all of
    in order
      new $transfer_request | event($transfer_request)
      new $transfer_approval | event($transfer_approval)
      within 10 second
      for the same account
  then
    notify_about('compliance', $account)
```

## 18 — ACCEPTED  (model: travel)

```
Rule: sensor low and high readings
When all of the following hold:
- there is a sensor
- the lowest reading value of the sensor is under 20
- the average reading value of the sensor is over 70
then:
- alert operations about the sensor
```

Tree:

```
Rule: sensor low and high readings
  fires once per: $sensor
  all of
    new $sensor | exists($sensor)
    lt(min($sensor.readings . value), 20)
    gt(avg($sensor.readings . value), 70)
  then
    alert_about('operations', $sensor)
```

## 19 — ACCEPTED  (model: travel)

```
Rule: dropped off at wrong branch
When all of the following hold:
- there is a rental
- the drop-off branch of the rental is not the return branch of the rental
then:
- report the rental
```

Tree:

```
Rule: dropped off at wrong branch
  fires once per: $rental
  all of
    new $rental | exists($rental)
    different($rental.drop-off_branch, $rental.return_branch)
  then
    report($rental)
```

## 20 — REJECTED  (model: billing)

```
Rule: unpaid past due invoice
When all of the following hold:
- a customer has an invoice
- the invoice due date is more than 0 days ago
- none of:
  - the customer has a payment
  - the payment amount is the invoice total
then:
- set the invoice status to overdue
```

Diagnostics:

```
line 8: `the payment amount is the invoice total`
  reason [REFERENCE]: unresolved reference 'the payment': a payment is introduced on line 7, but inside a group or 'not:' item; it cannot be referred to from here
  nearest form: <property> is <value>
  available: things in scope: [the customer (line 4), the invoice (line 4)]
  suggestion: introduce the payment before the group, at the outer level, if it is needed here
```

## 21 — ACCEPTED  (model: billing)

```
Rule: all invoices paid
When all of the following hold:
- there is a customer
- the customer has no pending invoices
- the customer has no overdue invoices
then:
- set the customer status to active
```

Tree:

```
Rule: all invoices paid
  fires once per: $customer
  all of
    new $customer | exists($customer)
    none($customer.invoices[status=pending])
    none($customer.invoices[status=overdue])
  then
    set_to($customer.status, 'active')
```

## 22 — ACCEPTED  (model: travel)

```
Rule: report each expensive item
When all of the following hold:
- an order has an item
- the item price is over $10,000
then:
- report the item
```

Tree:

```
Rule: report each expensive item
  fires once per: $item   | only has to exist: $order
  all of
    new $order, $item in $order.items | has($order, $item)
    gt($item.price, $10000)
  then
    report($item)
```

## 23 — ACCEPTED  (model: travel)

```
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
```

Tree:

```
Rule: doubled withdrawal
  fires once per: $account   | only has to exist: $withdrawal_A, $withdrawal_B
  all of
    in order
      new $withdrawal_A | event($withdrawal_A)
      new $withdrawal_B | event($withdrawal_B)
      within 10 minute
      for the same account
    ge($withdrawal_B.amount, 2 * $withdrawal_A.amount)
  then
    alert_about('compliance', $account)
```

## 24 — ACCEPTED  (model: travel)

```
Definition: a sensor is running hot if all of the following hold:
- the highest reading value of the sensor is over the threshold of the sensor
```

Tree:

```
Definition: sensor is 'running hot' (subject $sensor)
  all of
    gt(max($sensor.readings . value), $sensor.threshold)
```

## 25 — ACCEPTED  (model: billing)

```
Rule: reactivate wrongly suspended
When all of the following hold:
- a customer is suspended
- the customer has no overdue invoices
then:
- set the customer status to active
```

Tree:

```
Rule: reactivate wrongly suspended
  fires once per: $customer
  all of
    new $customer | is($customer[status=suspended])
    none($customer.invoices[status=overdue])
  then
    set_to($customer.status, 'active')
```

## 26 — ACCEPTED  (model: travel)

```
Rule: purchase during trip
When all of the following hold:
- a purchase occurs
- the customer of the purchase has a trip
- not: the purchase is before the trip's start date
- not: the purchase is after the trip's end date
then:
- report the purchase
```

Tree:

```
Rule: purchase during trip
  fires once per: $purchase   | only has to exist: $trip
  all of
    new $purchase | event($purchase)
    new $trip in $purchase.customer.trips | has($purchase.customer, $trip)
    not before($purchase.time, $trip.start_date)
    not after($purchase.time, $trip.end_date)
  then
    report($purchase)
```

## 27 — ACCEPTED  (model: billing)

```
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
```

Tree:

```
Rule: three identical transfer requests
  fires once per: $account   | only has to exist: $transfer_request_A, $transfer_request_B, $transfer_request_C
  all of
    in order
      new $transfer_request_A | event($transfer_request_A)
      new $transfer_request_B | event($transfer_request_B)
      new $transfer_request_C | event($transfer_request_C)
      for the same account
    same($transfer_request_A.amount, $transfer_request_B.amount)
    same($transfer_request_B.amount, $transfer_request_C.amount)
  then
    flag_for_review($account)
```

## 28 — ACCEPTED  (model: travel)

```
Rule: rental too long
When all of the following hold:
- there is a rental
- the rental's end date is more than 90 days after the rental's start date
then:
- report the rental
```

Tree:

```
Rule: rental too long
  fires once per: $rental
  all of
    new $rental | exists($rental)
    more_than_after($rental.end_date, 90 day, $rental.start_date)
  then
    report($rental)
```

## 29 — ACCEPTED  (model: travel)

```
Rule: purchases add up
When all of the following hold:
- a purchase occurs
- the sum of the purchase amounts of the customer of the purchase is over $300
then:
- give the customer of the purchase a discount of 10
- set the category of the customer of the purchase to gold
```

Tree:

```
Rule: purchases add up
  fires once per: $purchase
  all of
    new $purchase | event($purchase)
    gt(sum(purchases(customer=$purchase.customer) . amount), $300)
  then
    give_a_discount_of($purchase.customer, 10)
    set_to($purchase.customer.category, 'gold')
```

## 30 — ACCEPTED  (model: billing)

```
Rule: approval after reset without logout
When all of the following hold:
- in order:
  - a password reset is requested
  - a transfer is approved
  with no logout in between
  for the same account
then:
- flag the account for review
```

Tree:

```
Rule: approval after reset without logout
  fires once per: $account   | only has to exist: $password_reset, $transfer_approval
  all of
    in order
      new $password_reset | event($password_reset)
      new $transfer_approval | event($transfer_approval)
      with no logout in between
      for the same account
  then
    flag_for_review($account)
```

## 31 — REJECTED  (model: travel)

```

```

Diagnostics:

```
line 1: ``
  reason [STRUCTURE]: a block must start with 'Rule: <name>' or 'Definition: a <type> is <term> if all of the following hold:'
  nearest form: Rule: <name>
  suggestion: Rule: <name>
    When all of the following hold:
    - <clause>
    then:
    - <action>
```

## 32 — ACCEPTED  (model: billing)

```
Rule: burst of transfer requests
When all of the following hold:
- there is an account
- the number of transfer requests of the account in the last 10 minutes is 10
- the number of transfer requests of the account with amount over $1,000 in the last 10 minutes is at least 4
then:
- flag the account for review
```

Tree:

```
Rule: burst of transfer requests
  fires once per: $account
  all of
    new $account | exists($account)
    eq(count(transfer_requests(account=$account)[time within last 10 minute]), 10)
    ge(count(transfer_requests(account=$account)[amount gt $1000][time within last 10 minute]), 4)
  then
    flag_for_review($account)
```

## 33 — ACCEPTED  (model: travel)

```
Rule: withdrawal over balance
When all of the following hold:
- a withdrawal occurs
- the withdrawal amount is over the balance of the account of the withdrawal
then:
- alert compliance about the withdrawal
```

Tree:

```
Rule: withdrawal over balance
  fires once per: $withdrawal
  all of
    new $withdrawal | event($withdrawal)
    gt($withdrawal.amount, $withdrawal.account.balance)
  then
    alert_about('compliance', $withdrawal)
```

## 34 — ACCEPTED  (model: travel)

```
Rule: purchase burst
When all of the following hold:
- a purchase occurs
- the number of purchases of the customer of the purchase in the last 7 days is at least 4
then:
- alert compliance about the customer of the purchase
```

Tree:

```
Rule: purchase burst
  fires once per: $purchase
  all of
    new $purchase | event($purchase)
    ge(count(purchases(customer=$purchase.customer)[time within last 7 day]), 4)
  then
    alert_about('compliance', $purchase.customer)
```

## 35 — ACCEPTED  (model: billing)

```
Definition: a customer is in good standing if all of the following hold:
- the customer is active
- the customer's credit score is at least 600
```

Tree:

```
Definition: customer is 'in good standing' (subject $customer)
  all of
    is($customer[status=active])
    ge($customer.credit_score, 600)
```

## 36 — ACCEPTED  (model: travel)

```
Rule: rescheduled after bag loaded
When all of the following hold:
- in order:
  - a bag is loaded
  - a flight is rescheduled
  for the same flight
then:
- alert operations about the flight
```

Tree:

```
Rule: rescheduled after bag loaded
  fires once per: $flight   | only has to exist: $bag_loading, $rescheduling
  all of
    in order
      new $bag_loading | event($bag_loading)
      new $rescheduling | event($rescheduling)
      for the same flight
  then
    alert_about('operations', $flight)
```

## 37 — ACCEPTED  (model: billing)

```
Definition: an order is hardware if all of the following hold:
- the category of the product of the order is "hardware"

Rule: large hardware spend
When all of the following hold:
- there is a customer
- the sum of the hardware order amounts of the customer is over $10,000
then:
- escalate the customer to account manager
```

Tree:

```
Definition: order is 'hardware' (subject $order)
  all of
    eq($order.product.category, "hardware")
Rule: large hardware spend
  fires once per: $customer
  all of
    new $customer | exists($customer)
    gt(sum(orders(customer=$customer)[is:hardware] . amount), $10000)
  then
    escalate_to($customer, 'account manager')
```

## 38 — ACCEPTED  (model: travel)

```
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
```

Tree:

```
Rule: three withdrawals on three accounts of one customer
  fires once per: $withdrawal_A   | only has to exist: $withdrawal_B, $withdrawal_C
  all of
    in order
      all of (any order)
        new $withdrawal_A | event($withdrawal_A)
        new $withdrawal_B | event($withdrawal_B)
        new $withdrawal_C | event($withdrawal_C)
      within 10 minute
    different($withdrawal_A.account, $withdrawal_B.account)
    different($withdrawal_A.account, $withdrawal_C.account)
    different($withdrawal_B.account, $withdrawal_C.account)
    same($withdrawal_A.account.customer, $withdrawal_B.account.customer)
    same($withdrawal_B.account.customer, $withdrawal_C.account.customer)
  then
    alert_about('compliance', $withdrawal_A.account.customer)
```

## 39 — REJECTED  (model: billing)

```

```

Diagnostics:

```
line 1: ``
  reason [STRUCTURE]: a block must start with 'Rule: <name>' or 'Definition: a <type> is <term> if all of the following hold:'
  nearest form: Rule: <name>
  suggestion: Rule: <name>
    When all of the following hold:
    - <clause>
    then:
    - <action>
```

## 40 — ACCEPTED  (model: travel)

```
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
```

Tree:

```
Rule: no departure an hour after bag loaded
  fires once per: $flight   | only has to exist: $bag_loading
  all of
    in order
      new $bag_loading | event($bag_loading)
      timeout: no departure within 60 minute
      for the same flight
  then
    alert_about('operations', $flight)
Rule: late departure after bag loaded
  fires once per: $flight   | only has to exist: $bag_loading, $departure
  all of
    in order
      new $bag_loading | event($bag_loading)
      new $departure | event($departure)
      for the same flight
    not within_after($departure.time, 30 minute, $bag_loading.time)
  then
    alert_about('operations', $flight)
```

## 41 — REJECTED  (model: travel)

```
Definition: a flight has room if all of the following hold:
- the flight capacity is over the number of customers of the flight
```

Diagnostics:

```
line 2: `Definition: a flight has room if all of the following hold:`
  reason [STRUCTURE]: malformed Definition header
  nearest form: Definition: a <type> is <term> if all of the following hold:
  available: types: [customer, trip, ticket, coupon, flight, airport, order, item, rental, driver, branch, car, sensor, account, purchase, return, departure, arrival, bag loading, rescheduling, reading, withdrawal, login, fraud warning]
  suggestion: Definition: a <type> is <term> if all of the following hold:
```

## 42 — ACCEPTED  (model: billing)

```
Rule: suspend risky invoice holders
When all of the following hold:
- a customer has an invoice
- any of:
  - the invoice is overdue
  - the invoice total is over $100,000
then:
- suspend the customer
```

Tree:

```
Rule: suspend risky invoice holders
  fires once per: $customer   | only has to exist: $invoice
  all of
    new $customer, $invoice in $customer.invoices | has($customer, $invoice)
    any of
      is($invoice[status=overdue])
      gt($invoice.total, $100000)
  then
    suspend($customer)
```

## 43 — ACCEPTED  (model: travel)

```
Rule: gold discount
When all of the following hold:
- a customer is gold
- any of:
  - the customer's balance is at most the customer's credit limit
  - the customer's age is at least 65
then:
- give the customer a discount of 10
```

Tree:

```
Rule: gold discount
  fires once per: $customer
  all of
    new $customer | is($customer[category=gold])
    any of
      le($customer.balance, $customer.credit_limit)
      ge($customer.age, 65)
  then
    give_a_discount_of($customer, 10)
```

## 44 — ACCEPTED  (model: billing)

```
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
```

Tree:

```
Rule: tiny then large transfer
  fires once per: $account   | only has to exist: $transfer_request_A, $transfer_request_B
  all of
    in order
      new $transfer_request_A | event($transfer_request_A)
      new $transfer_request_B | event($transfer_request_B)
      within 60 second
      for the same account
    lt($transfer_request_A.amount, $1)
    gt($transfer_request_B.amount, $500)
  then
    flag_for_review($account)
```

## 45 — ACCEPTED  (model: travel)

```
Rule: return near purchase
When all of the following hold:
- a return occurs
- the customer of the return has a purchase
- the return is within 7 days of the purchase
then:
- alert customer service about the customer of the return
```

Tree:

```
Rule: return near purchase
  fires once per: $return   | only has to exist: $purchase
  all of
    new $return | event($return)
    new $purchase in purchases(customer=$return.customer) | has($return.customer, $purchase)
    within_of($return.time, 7 day, $purchase.time)
  then
    alert_about('customer service', $return.customer)
```

## 46 — REJECTED  (model: travel)

```
Rule: chargers without adapter
When all of the following hold:
- there is an order
- the number of items of the order with name equal to "Phone Charger" is over 5
- none of:
  - the order has an item
  - the item name is "Travel Adapter"
then:
- alert customer service about the order
```

Diagnostics:

```
line 8: `the item name is "Travel Adapter"`
  reason [REFERENCE]: unresolved reference 'the item': an item is introduced on line 7, but inside a group or 'not:' item; it cannot be referred to from here
  nearest form: <property> is <value>
  available: things in scope: [the order (line 4)]
  suggestion: introduce the item before the group, at the outer level, if it is needed here
```

## 47 — ACCEPTED  (model: billing)

```
Rule: customer without orders
When all of the following hold:
- there is a customer
- the customer has no orders
then:
- notify account manager about the customer
```

Tree:

```
Rule: customer without orders
  fires once per: $customer
  all of
    new $customer | exists($customer)
    none(orders(customer=$customer))
  then
    notify_about('account manager', $customer)
```

## 48 — REJECTED  (model: travel)

```

```

Diagnostics:

```
line 1: ``
  reason [STRUCTURE]: a block must start with 'Rule: <name>' or 'Definition: a <type> is <term> if all of the following hold:'
  nearest form: Rule: <name>
  suggestion: Rule: <name>
    When all of the following hold:
    - <clause>
    then:
    - <action>
```

## 49 — REJECTED  (model: travel)

```

```

Diagnostics:

```
line 1: ``
  reason [STRUCTURE]: a block must start with 'Rule: <name>' or 'Definition: a <type> is <term> if all of the following hold:'
  nearest form: Rule: <name>
  suggestion: Rule: <name>
    When all of the following hold:
    - <clause>
    then:
    - <action>
```

## 50 — ACCEPTED  (model: billing)

```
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
```

Tree:

```
Rule: suspicious sequence
  fires once per: $account   | only has to exist: $login_failure, $password_reset, $transfer_request
  all of
    in order
      new $login_failure | event($login_failure)
      new $password_reset | event($password_reset)
      new $transfer_request | event($transfer_request)
      within 60 minute
      for the same account
  then
    flag_for_review($account)
    notify_about('compliance', $account)
```

## 51 — ACCEPTED  (model: travel)

```
Rule: report big orders
When all of the following hold:
- there is an order
- the order total is over $500
then:
- report the order
```

Tree:

```
Rule: report big orders
  fires once per: $order
  all of
    new $order | exists($order)
    gt($order.total, $500)
  then
    report($order)
```

## 52 — ACCEPTED  (model: travel)

```
Rule: average reading above threshold
When all of the following hold:
- there is a sensor
- the average reading value of the sensor in the last 10 minutes rises above the threshold of the sensor
then:
- alert operations about the sensor
```

Tree:

```
Rule: average reading above threshold
  fires once per: $sensor
  all of
    new $sensor | exists($sensor)
    rises_above(avg($sensor.readings[time within last 10 minute] . value), $sensor.threshold)
  then
    alert_about('operations', $sensor)
```

## 53 — ACCEPTED  (model: billing)

```
Rule: first pending invoice
When all of the following hold:
- a customer has a pending invoice
then:
- notify account manager about the earliest pending invoice of the customer
```

Tree:

```
Rule: first pending invoice
  fires once per: $customer   | only has to exist: $invoice
  all of
    new $customer, $invoice in $customer.invoices[status=pending] | has($customer, $invoice)
  then
    notify_about('account manager', earliest($customer.invoices[status=pending] by due_date))
```

## 54 — REJECTED  (model: travel)

```

```

Diagnostics:

```
line 1: ``
  reason [STRUCTURE]: a block must start with 'Rule: <name>' or 'Definition: a <type> is <term> if all of the following hold:'
  nearest form: Rule: <name>
  suggestion: Rule: <name>
    When all of the following hold:
    - <clause>
    then:
    - <action>
```

## 55 — ACCEPTED  (model: travel)

```
Rule: purchase long after departure
When all of the following hold:
- a purchase occurs
- the customer of the purchase has a flight
- the flight has a departure
- the purchase is more than 2 hours after the departure
then:
- report the purchase
```

Tree:

```
Rule: purchase long after departure
  fires once per: $purchase   | only has to exist: $flight, $departure
  all of
    new $purchase | event($purchase)
    new $flight in $purchase.customer.flights | has($purchase.customer, $flight)
    new $departure in departures(flight=$flight) | has($flight, $departure)
    more_than_after($purchase.time, 2 hour, $departure.time)
  then
    report($purchase)
```

## 56 — ACCEPTED  (model: billing)

```
Rule: three overdue invoices
When all of the following hold:
- there is a customer
- the number of overdue invoices of the customer is at least 3
then:
- suspend the customer
```

Tree:

```
Rule: three overdue invoices
  fires once per: $customer
  all of
    new $customer | exists($customer)
    ge(count($customer.invoices[status=overdue]), 3)
  then
    suspend($customer)
```

## 57 — ACCEPTED  (model: billing)

```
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
```

Tree:

```
Rule: approval above preceding request
  fires once per: $account   | only has to exist: $transfer_request, $transfer_approval
  all of
    in order
      new $transfer_request | event($transfer_request)
      new $transfer_approval | event($transfer_approval)
      with no transfer request in between
      for the same account
    gt($transfer_approval.amount, $transfer_request.amount)
  then
    flag_for_review($account)
```

## 58 — ACCEPTED  (model: travel)

```
Rule: open rental with barred driver
When all of the following hold:
- a rental is open
- the rental has a driver
- the driver is barred
then:
- reject the rental
```

Tree:

```
Rule: open rental with barred driver
  fires once per: $rental   | only has to exist: $driver
  all of
    new $rental | is($rental[status=open])
    new $driver in $rental.drivers | has($rental, $driver)
    is($driver[barred])
  then
    reject($rental)
```

## 59 — REJECTED  (model: travel)

```
Rule: cancellations alert
When all of the following hold:
- there is a cancelled flight
then:
- alert operations about cancellations
```

Diagnostics:

```
line 6: `alert operations about cancellations`
  reason [UNKNOWN_WORD]: unknown word ['cancellations'] in 'cancellations'
  nearest form: alert <operations | compliance | customer service> about <thing>
  available: types: [customer, trip, ticket, coupon, flight, airport, order, item, rental, driver, branch, car, sensor, account, purchase, return, departure, arrival, bag loading, rescheduling, reading, withdrawal, login, fraud warning]; closest lexicon entries: [cancelled]
  suggestion: closest known wording is 'cancelled' (for 'cancellations'), but the line does not parse with it either; use only words from the data model
```

## 60 — ACCEPTED  (model: travel)

```
Rule: withdrawal without recent login
When all of the following hold:
- a withdrawal occurs
- the account of the withdrawal has had no login in 60 seconds
then:
- report the withdrawal
```

Tree:

```
Rule: withdrawal without recent login
  fires once per: $withdrawal
  all of
    new $withdrawal | event($withdrawal)
    none(logins(account=$withdrawal.account)[time within last 60 second])
  then
    report($withdrawal)
```

## 61 — ACCEPTED  (model: billing)

```
Definition: an order is a repeat order if all of the following hold:
- the customer of the order has another order
- the product of the order is the product of the other order
- the other order is within 30 days before the order
```

Tree:

```
Definition: order is 'repeat order' (subject $order)
  all of
    new $order_other in orders(customer=$order.customer) (a different one) | has($order.customer, $order_other)
    same($order.product, $order_other.product)
    within_before($order_other.date, 30 day, $order.date)
```

## 62 — ACCEPTED  (model: travel)

```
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
```

Tree:

```
Rule: three high readings in a row
  fires once per: $sensor   | only has to exist: $reading_A, $reading_B, $reading_C
  all of
    in order
      new $reading_A | event($reading_A)
      new $reading_B | event($reading_B)
      new $reading_C | event($reading_C)
      within 90 second
      with no reading in between
      for the same sensor
    gt($reading_A.value, $sensor.threshold)
    gt($reading_B.value, $sensor.threshold)
    gt($reading_C.value, $sensor.threshold)
  then
    alert_about('operations', $sensor)
```

## 63 — ACCEPTED  (model: travel)

```
Rule: sensor quiet
When all of the following hold:
- in order:
  - a reading occurs
  - no reading within 10 minutes
  for the same sensor
then:
- alert operations about the sensor
```

Tree:

```
Rule: sensor quiet
  fires once per: $sensor   | only has to exist: $reading
  all of
    in order
      new $reading | event($reading)
      timeout: no reading within 10 minute
      for the same sensor
  then
    alert_about('operations', $sensor)
```

## 64 — ACCEPTED  (model: travel)

```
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
```

Tree:

```
Rule: fraud warning and withdrawal
  fires once per: $account   | only has to exist: $fraud_warning, $withdrawal
  all of
    in order
      all of (any order)
        new $fraud_warning | event($fraud_warning)
        new $withdrawal | event($withdrawal)
      within 30 second
      for the same account
  then
    alert_about('compliance', $account)
```

## 65 — ACCEPTED  (model: billing)

```
Rule: no approval after request
When all of the following hold:
- in order:
  - a transfer is requested
  - no transfer approval within 24 hours
  for the same account
then:
- notify account manager about the account
```

Tree:

```
Rule: no approval after request
  fires once per: $account   | only has to exist: $transfer_request
  all of
    in order
      new $transfer_request | event($transfer_request)
      timeout: no transfer approval within 24 hour
      for the same account
  then
    notify_about('account manager', $account)
```

## 66 — ACCEPTED  (model: travel)

```
Rule: late undelivered order
When all of the following hold:
- there is an order
- the order is not delivered
- the order placed is more than 5 days ago
then:
- mark the order as late
```

Tree:

```
Rule: late undelivered order
  fires once per: $order
  all of
    new $order | exists($order)
    not is($order[status=delivered])
    more_than_ago($order.placed, 5 day)
  then
    mark_as_late($order)
```
