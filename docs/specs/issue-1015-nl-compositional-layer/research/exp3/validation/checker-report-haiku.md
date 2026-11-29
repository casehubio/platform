# Checker report for checker-in-haiku.md

Counts: {billing:ACCEPTED=23, people:ACCEPTED=20, travel:ACCEPTED=25, travel:REJECTED=2}

## 2 (people) — ACCEPTED

```
Rule: flag large inactive companies
When all of the following hold:
- a company is inactive
- the company's size is at least 500
then:
- flag the company for review
```

```
Rule: flag large inactive companies
  fires when matched; acted on individually: $company
  all of
    new $company | is($company[status=inactive])
    ge($company.size, 500)
  then
    flag_for_review($company)
```

## 4 (travel) — ACCEPTED

```
Rule: report customers with at most two rentals
When all of the following hold:
- there is a customer
- the customer has at most 2 rentals
then:
- report the customer
```

```
Rule: report customers with at most two rentals
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    le(count($customer.rentals), 2)
  then
    report($customer)
```

## 8 (billing) — ACCEPTED

```
Rule: escalate customers with many overdue invoices and low credit
When all of the following hold:
- there is a customer
- the customer has at least 3 overdue invoices
- the customer's credit score is under 600
then:
- escalate the customer to legal
```

```
Rule: escalate customers with many overdue invoices and low credit
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    ge(count($customer.invoices[status=overdue]), 3)
    lt($customer.credit_score, 600)
  then
    escalate_to($customer, 'legal')
```

## 12 (people) — ACCEPTED

```
Rule: flag employees of inactive companies
When all of the following hold:
- a company is inactive
- the company has a person A
then:
- flag person A for review
```

```
Rule: flag employees of inactive companies
  fires when matched; acted on individually: $person_A   | only has to exist: $company
  all of
    new $company | is($company[status=inactive])
    new $person_A in $company.employees | has($company, $person_A)
  then
    flag_for_review($person_A)
```

## 16 (people) — ACCEPTED

```
Rule: flag pairs of people with the same employer and hair colour
When all of the following hold:
- there is a person A
- there is a person B
- the employer of person A is the employer of person B
- person A and person B have the same hair colour
then:
- flag person A for review
- flag person B for review
```

```
Rule: flag pairs of people with the same employer and hair colour
  fires when matched; acted on individually: $person_A, $person_B
  all of
    new $person_A | exists($person_A)
    new $person_B | exists($person_B)
    same($person_A.employer, $person_B.employer)
    same($person_A.hair_colour, $person_B.hair_colour)
  then
    flag_for_review($person_A)
    flag_for_review($person_B)
```

## 17 (travel) — ACCEPTED

```
Rule: reject rentals with a barred driver
When all of the following hold:
- a rental has a driver A
- driver A is barred
then:
- reject the rental
```

```
Rule: reject rentals with a barred driver
  fires when matched; acted on individually: $rental   | only has to exist: $driver_A
  all of
    new $rental, $driver_A in $rental.drivers | has($rental, $driver_A)
    is($driver_A[barred])
  then
    reject($rental)
```

## 19 (billing) — ACCEPTED

```
Rule: notify compliance about quickly approved transfers
When all of the following hold:
- in order:
  - a transfer is requested
  - a transfer is approved
  within 5 minutes
  for the same account
then:
- notify compliance about the account
```

```
Rule: notify compliance about quickly approved transfers
  fires when matched; acted on individually: $account   | only has to exist: $transfer_request, $transfer_approval
  all of
    in order
      new $transfer_request | event($transfer_request)
      new $transfer_approval | event($transfer_approval)
      within 5 minute
      for the same account
  then
    notify_about('compliance', $account)
```

## 20 (people) — ACCEPTED

```
Rule: flag white birds
When all of the following hold:
- there is a pet
- the pet's kind is bird
- the pet's colour is white
then:
- flag the pet for review
```

```
Rule: flag white birds
  fires when matched; acted on individually: $pet
  all of
    new $pet | exists($pet)
    eq($pet.kind, 'bird')
    eq($pet.colour, 'white')
  then
    flag_for_review($pet)
```

## 21 (people) — ACCEPTED

```
Rule: flag large inactive companies
When all of the following hold:
- there is a company
- the company is inactive
- the company's size is at least 100
then:
- flag the company for review
```

```
Rule: flag large inactive companies
  fires when matched; acted on individually: $company
  all of
    new $company | exists($company)
    is($company[status=inactive])
    ge($company.size, 100)
  then
    flag_for_review($company)
```

## 22 (travel) — ACCEPTED

```
Rule: withdrawal after fraud warning
When all of the following hold:
- in order:
  - a fraud warning occurs
  - a withdrawal occurs
  within 1 hour
  for the same account
then:
- alert compliance about the account
```

```
Rule: withdrawal after fraud warning
  fires when matched; acted on individually: $account   | only has to exist: $fraud_warning, $withdrawal
  all of
    in order
      new $fraud_warning | event($fraud_warning)
      new $withdrawal | event($withdrawal)
      within 1 hour
      for the same account
  then
    alert_about('compliance', $account)
```

## 23 (travel) — ACCEPTED

```
Rule: discount older gold customers
When all of the following hold:
- there is a customer
- the customer's category is gold
- the customer's age is over 60
then:
- give the customer a discount of 15
```

```
Rule: discount older gold customers
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    eq($customer.category, 'gold')
    gt($customer.age, 60)
  then
    give_a_discount_of($customer, 15)
```

## 25 (travel) — ACCEPTED

```
Rule: report trips that end before they start
When all of the following hold:
- there is a trip
- the trip's end date is before the trip's start date
then:
- report the trip
```

```
Rule: report trips that end before they start
  fires when matched; acted on individually: $trip
  all of
    new $trip | exists($trip)
    before($trip.end_date, $trip.start_date)
  then
    report($trip)
```

## 27 (people) — ACCEPTED

```
Rule: flag active red-haired people
When all of the following hold:
- a person is active
- the person's hair colour is red
then:
- flag the person for review
```

```
Rule: flag active red-haired people
  fires when matched; acted on individually: $person
  all of
    new $person | is($person[status=active])
    eq($person.hair_colour, 'red')
  then
    flag_for_review($person)
```

## 28 (people) — ACCEPTED

```
Rule: flag Bella's pet if its owner is inactive
When all of the following hold:
- there is a pet
- the pet's name is "Bella"
- the owner of the pet is inactive
then:
- flag the pet for review
```

```
Rule: flag Bella's pet if its owner is inactive
  fires when matched; acted on individually: $pet
  all of
    new $pet | exists($pet)
    eq($pet.name, "Bella")
    is($pet.owner[status=inactive])
  then
    flag_for_review($pet)
```

## 31 (travel) — ACCEPTED

```
Rule: report accounts with frequent recent withdrawals and low balance
When all of the following hold:
- there is an account
- the number of withdrawals of the account in the last 24 hours is at least 3
- the account's balance is under $100
then:
- report the account
```

```
Rule: report accounts with frequent recent withdrawals and low balance
  fires when matched; acted on individually: $account
  all of
    new $account | exists($account)
    ge(count(withdrawals(account=$account)[time within last 24 hour]), 3)
    lt($account.balance, $100)
  then
    report($account)
```

## 33 (travel) — ACCEPTED

```
Rule: report customers over their credit limit
When all of the following hold:
- there is a customer
- the customer's balance is over the customer's credit limit
then:
- report the customer
```

```
Rule: report customers over their credit limit
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    gt($customer.balance, $customer.credit_limit)
  then
    report($customer)
```

## 36 (travel) — ACCEPTED

```
Rule: discount customers over 65
When all of the following hold:
- there is a customer
- the customer's age is over 65
then:
- give the customer a discount of 10
```

```
Rule: discount customers over 65
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    gt($customer.age, 65)
  then
    give_a_discount_of($customer, 10)
```

## 38 (billing) — ACCEPTED

```
Rule: suspend customers whose credit score drops below 500
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer
```

```
Rule: suspend customers whose credit score drops below 500
  fires when matched; acted on individually: $customer
  all of
    new $customer | drops_below($customer.credit_score, 500)
  then
    suspend($customer)
```

## 40 (billing) — ACCEPTED

```
Rule: escalate customers with a small, old last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager
```

```
Rule: escalate customers with a small, old last payment
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    lt(latest($customer.payments by date).amount, $50)
    more_than_ago(latest($customer.payments by date).date, 45 day)
  then
    escalate_to($customer, 'account manager')
```

## 42 (billing) — ACCEPTED

```
Rule: flag accounts with repeated login failures
When all of the following hold:
- in order:
  - 3 or more times: a login fails
  within 10 minutes
  for the same account
then:
- flag the account for review
```

```
Rule: flag accounts with repeated login failures
  fires when matched; acted on individually: $account   | only has to exist: $login_failure
  all of
    in order
      3 or more times: new $login_failure | event($login_failure)
      within 10 minute
      for the same account
  then
    flag_for_review($account)
```

## 43 (travel) — ACCEPTED

```
Rule: cancelled flights
When all of the following hold:
- a flight is cancelled
then:
- alert operations about the flight
```

```
Rule: cancelled flights
  fires when matched; acted on individually: $flight
  all of
    new $flight | is($flight[status=cancelled])
  then
    alert_about('operations', $flight)
```

## 45 (travel) — ACCEPTED

```
Rule: reject orders containing an item sold below cost
When all of the following hold:
- an order has an item A
- the price of item A is under the cost of item A
then:
- reject the order
```

```
Rule: reject orders containing an item sold below cost
  fires when matched; acted on individually: $order   | only has to exist: $item_A
  all of
    new $order, $item_A in $order.items | has($order, $item_A)
    lt($item_A.price, $item_A.cost)
  then
    reject($order)
```

## 46 (billing) — ACCEPTED

```
Rule: suspend low-credit customers with overdue invoices
When all of the following hold:
- there is a customer
- the customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer
```

```
Rule: suspend low-credit customers with overdue invoices
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    le($customer.credit_score, 450)
    ge(count($customer.invoices[status=overdue]), 3)
  then
    suspend($customer)
```

## 49 (travel) — ACCEPTED

```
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
```

```
Rule: report open rentals
  fires when matched; acted on individually: $rental
  all of
    new $rental | exists($rental)
    is($rental[status=open])
  then
    report($rental)
Rule: report trips ending soon
  fires when matched; acted on individually: $trip
  all of
    new $trip | exists($trip)
    within_next($trip.end_date, 3 day)
  then
    report($trip)
```

## 55 (people) — ACCEPTED

```
Rule: notify senior owners about old cats
When all of the following hold:
- there is a person
- the person's age is over 65
- the person has a pet A
- pet A's kind is cat
- pet A's age is over 15
then:
- notify the person about pet A
```

```
Rule: notify senior owners about old cats
  fires when matched; acted on individually: $person, $pet_A
  all of
    new $person | exists($person)
    gt($person.age, 65)
    new $pet_A in $person.pets | has($person, $pet_A)
    eq($pet_A.kind, 'cat')
    gt($pet_A.age, 15)
  then
    notify_about($person, $pet_A)
```

## 59 (billing) — ACCEPTED

```
Rule: notify compliance about closed customers with pending invoices
When all of the following hold:
- a customer is closed
- the customer has a pending invoice
then:
- notify compliance about the customer
```

```
Rule: notify compliance about closed customers with pending invoices
  fires when matched; acted on individually: $customer   | only has to exist: $invoice
  all of
    new $customer | is($customer[status=closed])
    new $invoice in $customer.invoices[status=pending] | has($customer, $invoice)
  then
    notify_about('compliance', $customer)
```

## 60 (people) — ACCEPTED

```
Rule: flag white pets owned by red-haired people
When all of the following hold:
- there is a pet
- the pet's colour is white
- the hair colour of the owner of the pet is red
then:
- flag the pet for review
```

```
Rule: flag white pets owned by red-haired people
  fires when matched; acted on individually: $pet
  all of
    new $pet | exists($pet)
    eq($pet.colour, 'white')
    eq($pet.owner.hair_colour, 'red')
  then
    flag_for_review($pet)
```

## 63 (people) — ACCEPTED

```
Rule: two pets of one colour
When all of the following hold:
- a person has a pet A
- the person has a pet B
- pet A and pet B have the same colour
then:
- flag the person for review
```

```
Rule: two pets of one colour
  fires when matched; acted on individually: $person   | only has to exist: $pet_A, $pet_B
  all of
    new $person, $pet_A in $person.pets | has($person, $pet_A)
    new $pet_B in $person.pets | has($person, $pet_B)
    same($pet_A.colour, $pet_B.colour)
  then
    flag_for_review($person)
```

## 65 (people) — ACCEPTED

```
Definition: a person is senior if all of the following hold:
- the person's age is at least 65

Rule: flag seniors with many pets
When all of the following hold:
- a person is senior
- the person has at least 3 pets
then:
- flag the person for review
```

```
Definition: person is 'senior' (subject $person)
  all of
    ge($person.age, 65)
Rule: flag seniors with many pets
  fires when matched; acted on individually: $person
  all of
    new $person | is($person[is:senior])
    ge(count($person.pets), 3)
  then
    flag_for_review($person)
```

## 67 (billing) — ACCEPTED

```
Rule: notify account manager about customers with tools orders and payments
When all of the following hold:
- a customer has an order A
- the customer has a payment
- the category of the product of order A is "tools"
then:
- notify account manager about the customer
```

```
Rule: notify account manager about customers with tools orders and payments
  fires when matched; acted on individually: $customer   | only has to exist: $order_A, $payment
  all of
    new $customer, $order_A in orders(customer=$customer) | has($customer, $order_A)
    new $payment in $customer.payments | has($customer, $payment)
    eq($order_A.product.category, "tools")
  then
    notify_about('account manager', $customer)
```

## 68 (people) — ACCEPTED

```
Rule: flag grey-haired people over 70
When all of the following hold:
- there is a person
- the person's hair colour is grey
- the person's age is over 70
then:
- flag the person for review
```

```
Rule: flag grey-haired people over 70
  fires when matched; acted on individually: $person
  all of
    new $person | exists($person)
    eq($person.hair_colour, 'grey')
    gt($person.age, 70)
  then
    flag_for_review($person)
```

## 71 (billing) — ACCEPTED

```
Rule: report orders worth over twice the customer's highest payment
When all of the following hold:
- there is an order
- the amount of the order is over 2 times the highest payment amount of the customer of the order
then:
- notify account manager about the order
```

```
Rule: report orders worth over twice the customer's highest payment
  fires when matched; acted on individually: $order
  all of
    new $order | exists($order)
    gt($order.amount, 2 * max($order.customer.payments . amount))
  then
    notify_about('account manager', $order)
```

## 72 (travel) — ACCEPTED

```
Rule: alert customer service about gold customers on cancelled flights
When all of the following hold:
- a customer has a flight A
- flight A is cancelled
- the customer's category is gold
then:
- alert customer service about the customer
```

```
Rule: alert customer service about gold customers on cancelled flights
  fires when matched; acted on individually: $customer   | only has to exist: $flight_A
  all of
    new $customer, $flight_A in $customer.flights | has($customer, $flight_A)
    is($flight_A[status=cancelled])
    eq($customer.category, 'gold')
  then
    alert_about('customer service', $customer)
```

## 75 (travel) — ACCEPTED

```
Rule: alert customer service about customers with valuable coupons
When all of the following hold:
- there is a customer
- the sum of the coupon amounts of the customer is over $200
then:
- alert customer service about the customer
```

```
Rule: alert customer service about customers with valuable coupons
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    gt(sum($customer.coupons . amount), $200)
  then
    alert_about('customer service', $customer)
```

## 80 (travel) — ACCEPTED

```
Rule: alert operations about large cancelled flights
When all of the following hold:
- there is a flight
- the flight is cancelled
- the number of passengers of the flight is over 200
then:
- alert operations about the flight
```

```
Rule: alert operations about large cancelled flights
  fires when matched; acted on individually: $flight
  all of
    new $flight | exists($flight)
    is($flight[status=cancelled])
    gt(count($flight.passengers), 200)
  then
    alert_about('operations', $flight)
```

## 81 (billing) — ACCEPTED

```
Rule: escalate customers with overdue invoices over $500
When all of the following hold:
- a customer has an overdue invoice A
- the total of invoice A is over $500
then:
- escalate the customer to collections
```

```
Rule: escalate customers with overdue invoices over $500
  fires when matched; acted on individually: $customer   | only has to exist: $invoice_A
  all of
    new $customer, $invoice_A in $customer.invoices[status=overdue] | has($customer, $invoice_A)
    gt($invoice_A.total, $500)
  then
    escalate_to($customer, 'collections')
```

## 82 (people) — ACCEPTED

```
Rule: flag companies with no employee pets
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person A
    - person A has a pet
then:
- flag the company for review
```

```
Rule: flag companies with no employee pets
  fires when matched; acted on individually: $company   | only has to exist: $person_A, $pet
  all of
    new $company | exists($company)
    none of
      all of
        new $person_A in $company.employees | has($company, $person_A)
        new $pet in $person_A.pets | has($person_A, $pet)
  then
    flag_for_review($company)
```

## 86 (people) — ACCEPTED

```
Rule: flag dogs older than their owner
When all of the following hold:
- there is a person
- the person has a pet A
- pet A's kind is dog
- the age of pet A is over the age of the person
then:
- flag pet A for review
```

```
Rule: flag dogs older than their owner
  fires when matched; acted on individually: $pet_A   | only has to exist: $person
  all of
    new $person | exists($person)
    new $pet_A in $person.pets | has($person, $pet_A)
    eq($pet_A.kind, 'dog')
    gt($pet_A.age, $person.age)
  then
    flag_for_review($pet_A)
```

## 88 (travel) — ACCEPTED

```
Rule: report customers over credit limit with no coupons
When all of the following hold:
- there is a customer
- the customer has no coupons
- the customer's balance is over the customer's credit limit
then:
- report the customer
```

```
Rule: report customers over credit limit with no coupons
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    none($customer.coupons)
    gt($customer.balance, $customer.credit_limit)
  then
    report($customer)
```

## 89 (travel) — ACCEPTED

```
Rule: report open rentals past their end date
When all of the following hold:
- there is a rental
- the rental is open
- the end date of the rental is more than 2 days ago
then:
- report the rental
```

```
Rule: report open rentals past their end date
  fires when matched; acted on individually: $rental
  all of
    new $rental | exists($rental)
    is($rental[status=open])
    more_than_ago($rental.end_date, 2 day)
  then
    report($rental)
```

## 92 (people) — ACCEPTED

```
Rule: flag people owning a dog and a cat of the same colour
When all of the following hold:
- a person has a pet A
- the person has a pet B
- pet A's kind is dog
- pet B's kind is cat
- pet A and pet B have the same colour
then:
- flag the person for review
```

```
Rule: flag people owning a dog and a cat of the same colour
  fires when matched; acted on individually: $person   | only has to exist: $pet_A, $pet_B
  all of
    new $person, $pet_A in $person.pets | has($person, $pet_A)
    new $pet_B in $person.pets | has($person, $pet_B)
    eq($pet_A.kind, 'dog')
    eq($pet_B.kind, 'cat')
    same($pet_A.colour, $pet_B.colour)
  then
    flag_for_review($person)
```

## 94 (billing) — ACCEPTED

```
Rule: escalate large or stale debts
When all of the following hold:
- a customer has an overdue invoice
- any of:
  - the invoice total is over $10,000
  - the customer has had no payment in 90 days
then:
- escalate the customer to collections
```

```
Rule: escalate large or stale debts
  fires when matched; acted on individually: $customer   | only has to exist: $invoice
  all of
    new $customer, $invoice in $customer.invoices[status=overdue] | has($customer, $invoice)
    any of
      gt($invoice.total, $10000)
      none($customer.payments[date within last 90 day])
  then
    escalate_to($customer, 'collections')
```

## 95 (billing) — ACCEPTED

```
Rule: notify account manager when invoices go overdue
When all of the following hold:
- an invoice becomes overdue
then:
- notify account manager about the invoice
```

```
Rule: notify account manager when invoices go overdue
  fires when matched; acted on individually: $invoice
  all of
    new $invoice | becomes($invoice[status=overdue])
  then
    notify_about('account manager', $invoice)
```

## 98 (billing) — ACCEPTED

```
Rule: notify account manager about customers with repeat same-product orders
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order B is within 1 day of order A
then:
- notify account manager about the customer
```

```
Rule: notify account manager about customers with repeat same-product orders
  fires when matched; acted on individually: $customer   | only has to exist: $order_A, $order_B
  all of
    new $customer, $order_A in orders(customer=$customer) | has($customer, $order_A)
    new $order_B in orders(customer=$customer) | has($customer, $order_B)
    same($order_A.product, $order_B.product)
    within_of($order_B.date, 1 day, $order_A.date)
  then
    notify_about('account manager', $customer)
```

## 101 (travel) — ACCEPTED

```
Rule: report rentals with cars over service mileage
When all of the following hold:
- a rental has a car A
- the odometer of car A is over the service mileage of car A
then:
- report the rental
```

```
Rule: report rentals with cars over service mileage
  fires when matched; acted on individually: $rental   | only has to exist: $car_A
  all of
    new $rental, $car_A in $rental.car | has($rental, $car_A)
    gt($car_A.odometer, $car_A.service_mileage)
  then
    report($rental)
```

## 102 (billing) — ACCEPTED

```
Rule: escalate suspended customers without recent payments
When all of the following hold:
- a customer is suspended
- none of:
  - the customer has had a payment in 14 days
then:
- escalate the customer to legal
```

```
Rule: escalate suspended customers without recent payments
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[status=suspended])
    none of
      some($customer.payments[date within last 14 day])
  then
    escalate_to($customer, 'legal')
```

## 104 (billing) — ACCEPTED

```
Definition: an invoice is large if all of the following hold:
- the invoice total is over $5,000
```

```
Definition: invoice is 'large' (subject $invoice)
  all of
    gt($invoice.total, $5000)
```

## 105 (billing) — ACCEPTED

```
Rule: suspend customers with a large overdue total
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer
```

```
Rule: suspend customers with a large overdue total
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    ge(sum($customer.invoices[status=overdue] . total), $20000)
  then
    suspend($customer)
```

## 111 (travel) — ACCEPTED

```
Rule: report sensors with readings above threshold
When all of the following hold:
- there is a sensor
- the sensor has a reading A
- the value of reading A is over the threshold of the sensor
then:
- report the sensor
```

```
Rule: report sensors with readings above threshold
  fires when matched; acted on individually: $sensor   | only has to exist: $reading_A
  all of
    new $sensor | exists($sensor)
    new $reading_A in $sensor.readings | has($sensor, $reading_A)
    gt($reading_A.value, $sensor.threshold)
  then
    report($sensor)
```

## 114 (travel) — ACCEPTED

```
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
```

```
Rule: report customers returning purchases for more
  fires when matched; acted on individually: $customer   | only has to exist: $purchase_A, $return_B
  all of
    in order
      new $purchase_A | event($purchase_A)
      new $return_B | event($return_B)
      within 2 day
      for the same customer
    gt($return_B.amount, $purchase_A.amount)
  then
    report($customer)
```

## 115 (travel) — ACCEPTED

```
Rule: report rentals returned across countries
When all of the following hold:
- there is a rental
- the country of the pickup branch of the rental is not the country of the return branch of the rental
then:
- report the rental
```

```
Rule: report rentals returned across countries
  fires when matched; acted on individually: $rental
  all of
    new $rental | exists($rental)
    ne($rental.pickup_branch.country, $rental.return_branch.country)
  then
    report($rental)
```

## 118 (people) — ACCEPTED

```
Rule: flag bird pets of tall owners
When all of the following hold:
- a person has a pet A
- pet A's kind is bird
- the person's height is over 190
then:
- flag pet A for review
```

```
Rule: flag bird pets of tall owners
  fires when matched; acted on individually: $pet_A   | only has to exist: $person
  all of
    new $person, $pet_A in $person.pets | has($person, $pet_A)
    eq($pet_A.kind, 'bird')
    gt($person.height, 190)
  then
    flag_for_review($pet_A)
```

## 119 (people) — ACCEPTED

```
Rule: flag employees of inactive companies
When all of the following hold:
- a company is inactive
- the company has a person A
then:
- flag person A for review
```

```
Rule: flag employees of inactive companies
  fires when matched; acted on individually: $person_A   | only has to exist: $company
  all of
    new $company | is($company[status=inactive])
    new $person_A in $company.employees | has($company, $person_A)
  then
    flag_for_review($person_A)
```

## 120 (billing) — ACCEPTED

```
Rule: suspend large debtors
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $10,000
then:
- suspend the customer
```

```
Rule: suspend large debtors
  fires when matched; acted on individually: $customer   | only has to exist: $invoice
  all of
    new $customer, $invoice in $customer.invoices[status=overdue] | has($customer, $invoice)
    gt($invoice.total, $10000)
  then
    suspend($customer)
```

## 121 (people) — ACCEPTED

```
Rule: flag inactive people employed by active companies
When all of the following hold:
- there is a person
- the person's status is not active
- the status of the employer of the person is active
then:
- flag the person for review
```

```
Rule: flag inactive people employed by active companies
  fires when matched; acted on individually: $person
  all of
    new $person | exists($person)
    ne($person.status, 'active')
    eq($person.employer.status, 'active')
  then
    flag_for_review($person)
```

## 124 (travel) — ACCEPTED

```
Rule: report rentals returned to another branch
When all of the following hold:
- there is a rental
- the return branch of the rental is not the pickup branch of the rental
then:
- report the rental
```

```
Rule: report rentals returned to another branch
  fires when matched; acted on individually: $rental
  all of
    new $rental | exists($rental)
    different($rental.return_branch, $rental.pickup_branch)
  then
    report($rental)
```

## 125 (billing) — ACCEPTED

```
Rule: suspend customers with no recent payments
When all of the following hold:
- there is a customer
- the customer has had no payment in 90 days
then:
- suspend the customer
```

```
Rule: suspend customers with no recent payments
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    none($customer.payments[date within last 90 day])
  then
    suspend($customer)
```

## 126 (people) — ACCEPTED

```
Rule: old dogs
When all of the following hold:
- a person has a pet
- the pet's kind is dog
- the pet's age is over 10
then:
- notify the person about the pet
```

```
Rule: old dogs
  fires when matched; acted on individually: $person, $pet
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    eq($pet.kind, 'dog')
    gt($pet.age, 10)
  then
    notify_about($person, $pet)
```

## 127 (travel) — ACCEPTED

```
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
```

```
Rule: alert compliance about large withdrawals after fraud warnings
  fires when matched; acted on individually: $account   | only has to exist: $fraud_warning, $withdrawal_B
  all of
    in order
      new $fraud_warning | event($fraud_warning)
      new $withdrawal_B | event($withdrawal_B)
      within 1 hour
      for the same account
    gt($withdrawal_B.amount, $5000)
  then
    alert_about('compliance', $account)
```

## 128 (travel) — REJECTED

```
Rule: mark stale new orders as late
When all of the following hold:
- there is an order
- the order is new
- the placed time of the order is more than 5 days ago
then:
- mark the order as late
```

```
line 6: `the placed time of the order is more than 5 days ago`
  reason [UNKNOWN_WORD]: 'placed time' is not a property of Order (in 'the placed time of the order')
  nearest form: <property> is more than <value>
  available: properties of Order: [total, status, placed, customer, items]; closest: [placed]
  suggestion: - the placed of the order is more than 5 days ago
```

## 129 (travel) — ACCEPTED

```
Rule: alert customer service about silver customers with trips and no coupons
When all of the following hold:
- there is a customer
- the customer's category is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer
```

```
Rule: alert customer service about silver customers with trips and no coupons
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    eq($customer.category, 'silver')
    none($customer.coupons)
    ge(count($customer.trips), 5)
  then
    alert_about('customer service', $customer)
```

## 131 (billing) — ACCEPTED

```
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
```

```
Rule: flag accounts with a password reset followed by a transfer request
  fires when matched; acted on individually: $account   | only has to exist: $password_reset, $transfer_request
  all of
    in order
      new $password_reset | event($password_reset)
      new $transfer_request | event($transfer_request)
      within 15 minute
      with no logout in between
      for the same account
  then
    flag_for_review($account)
```

## 133 (billing) — ACCEPTED

```
Rule: suspend customers with large invoices and no recent payments
When all of the following hold:
- a customer has an invoice A
- the total of invoice A is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer
```

```
Rule: suspend customers with large invoices and no recent payments
  fires when matched; acted on individually: $customer   | only has to exist: $invoice_A
  all of
    new $customer, $invoice_A in $customer.invoices | has($customer, $invoice_A)
    gt($invoice_A.total, $500)
    none($customer.payments[date within last 90 day])
  then
    suspend($customer)
```

## 134 (travel) — ACCEPTED

```
Definition: a customer is big if all of the following hold:
- the sum of the order totals of the customer is at least $10,000

Rule: report bronze big spenders
When all of the following hold:
- a customer is big
- the customer's category is bronze
then:
- report the customer
```

```
Definition: customer is 'big' (subject $customer)
  all of
    ge(sum(orders(customer=$customer) . total), $10000)
Rule: report bronze big spenders
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[is:big])
    eq($customer.category, 'bronze')
  then
    report($customer)
```

## 135 (billing) — ACCEPTED

```
Rule: active customers without big orders
When all of the following hold:
- a customer is active
- none of:
  - all of:
    - the customer has an order
    - the order amount is over $200
then:
- notify account manager about the customer
```

```
Rule: active customers without big orders
  fires when matched; acted on individually: $customer   | only has to exist: $order
  all of
    new $customer | is($customer[status=active])
    none of
      all of
        new $order in orders(customer=$customer) | has($customer, $order)
        gt($order.amount, $200)
  then
    notify_about('account manager', $customer)
```

## 138 (travel) — ACCEPTED

```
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
```

```
Rule: alert customer service about gold customers
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    eq($customer.category, 'gold')
  then
    alert_about('customer service', $customer)
Rule: alert customer service about barred drivers
  fires when matched; acted on individually: $driver
  all of
    new $driver | exists($driver)
    is($driver[barred])
  then
    alert_about('customer service', $driver)
```

## 140 (billing) — ACCEPTED

```
Rule: notify account manager about customers whose credit score drops below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer
```

```
Rule: notify account manager about customers whose credit score drops below 550
  fires when matched; acted on individually: $customer
  all of
    new $customer | drops_below($customer.credit_score, 550)
  then
    notify_about('account manager', $customer)
```

## 147 (billing) — ACCEPTED

```
Definition: a customer is delinquent if all of the following hold:
- the customer has an overdue invoice
- the customer has had no payment in 60 days

Rule: escalate delinquent customers with low credit to legal
When all of the following hold:
- a customer is delinquent
- the customer's credit score is under 500
then:
- escalate the customer to legal
```

```
Definition: customer is 'delinquent' (subject $customer)
  all of
    new $invoice in $customer.invoices[status=overdue] | has($customer, $invoice)
    none($customer.payments[date within last 60 day])
Rule: escalate delinquent customers with low credit to legal
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[is:delinquent])
    lt($customer.credit_score, 500)
  then
    escalate_to($customer, 'legal')
```

## 148 (travel) — REJECTED

```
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
```

```
line 12: `the placed time of the order is within the last 24 hours`
  reason [UNKNOWN_WORD]: 'placed time' is not a property of Order (in 'the placed time of the order')
  nearest form: <property> is <value>
  available: properties of Order: [total, status, placed, customer, items]; closest: [placed]
  suggestion: - the placed of the order is within the last 24 hours
```

## 150 (people) — ACCEPTED

```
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
```

```
Rule: flag inactive people
  fires when matched; acted on individually: $person
  all of
    new $person | exists($person)
    is($person[status=inactive])
  then
    flag_for_review($person)
Rule: flag inactive companies
  fires when matched; acted on individually: $company
  all of
    new $company | exists($company)
    is($company[status=inactive])
  then
    flag_for_review($company)
```

