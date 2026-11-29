# Checker report for checker-in-sonnet.md

Counts: {billing:ACCEPTED=25, people:ACCEPTED=22, travel:ACCEPTED=23, travel:REJECTED=2}

## 2 (people) — ACCEPTED

```
Rule: flag large inactive companies
When all of the following hold:
- a company is inactive
- the company size is at least 500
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
Rule: report customers with few rentals
When all of the following hold:
- a customer has at most 2 rentals
then:
- report the customer
```

```
Rule: report customers with few rentals
  fires when matched; acted on individually: $customer
  all of
    new $customer | le(count($customer.rentals), 2)
  then
    report($customer)
```

## 5 (people) — ACCEPTED

```
Rule: notify about mid-age pet
When all of the following hold:
- a person has a pet
- the pet age is between 5 and 10
then:
- notify the person about the pet
```

```
Rule: notify about mid-age pet
  fires when matched; acted on individually: $person, $pet
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    between($pet.age, 5, 10)
  then
    notify_about($person, $pet)
```

## 8 (billing) — ACCEPTED

```
Rule: escalate heavily overdue low-score customers
When all of the following hold:
- a customer has at least 3 overdue invoices
- the customer credit score is under 600
then:
- escalate the customer to legal
```

```
Rule: escalate heavily overdue low-score customers
  fires when matched; acted on individually: $customer
  all of
    new $customer | ge(count($customer.invoices[status=overdue]), 3)
    lt($customer.credit_score, 600)
  then
    escalate_to($customer, 'legal')
```

## 10 (people) — ACCEPTED

```
Rule: flag companies where every employee has an old pet
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person
    - the number of pets of the person with age over 10 is 0
then:
- flag the company for review
```

```
Rule: flag companies where every employee has an old pet
  fires when matched; acted on individually: $company   | only has to exist: $person
  all of
    new $company | exists($company)
    none of
      all of
        new $person in $company.employees | has($company, $person)
        eq(count($person.pets[age gt 10]), 0)
  then
    flag_for_review($company)
```

## 11 (billing) — ACCEPTED

```
Rule: t
When all of the following hold:
- a customer has a pending invoice A
- the customer name is "Globex"
- invoice A total is over $2,000
- the customer has an overdue invoice B
then:
- notify account manager about the customer
```

```
Rule: t
  fires when matched; acted on individually: $customer   | only has to exist: $invoice_A, $invoice_B
  all of
    new $customer, $invoice_A in $customer.invoices[status=pending] | has($customer, $invoice_A)
    eq($customer.name, "Globex")
    gt($invoice_A.total, $2000)
    new $invoice_B in $customer.invoices[status=overdue] | has($customer, $invoice_B)
  then
    notify_about('account manager', $customer)
```

## 12 (people) — ACCEPTED

```
Rule: flag people employed by inactive companies
When all of the following hold:
- a company is inactive
- the company has a person
then:
- flag the person for review
```

```
Rule: flag people employed by inactive companies
  fires when matched; acted on individually: $person   | only has to exist: $company
  all of
    new $company | is($company[status=inactive])
    new $person in $company.employees | has($company, $person)
  then
    flag_for_review($person)
```

## 16 (people) — ACCEPTED

```
Rule: flag colleagues with the same hair colour
When all of the following hold:
- a company has a person A
- the company has a person B
- person A and person B have the same hair colour
then:
- flag person A for review
- flag person B for review
```

```
Rule: flag colleagues with the same hair colour
  fires when matched; acted on individually: $person_A, $person_B   | only has to exist: $company
  all of
    new $company, $person_A in $company.employees | has($company, $person_A)
    new $person_B in $company.employees | has($company, $person_B)
    same($person_A.hair_colour, $person_B.hair_colour)
  then
    flag_for_review($person_A)
    flag_for_review($person_B)
```

## 17 (travel) — ACCEPTED

```
Rule: reject rentals with a barred driver
When all of the following hold:
- a rental has a driver
- the driver is barred
then:
- reject the rental
```

```
Rule: reject rentals with a barred driver
  fires when matched; acted on individually: $rental   | only has to exist: $driver
  all of
    new $rental, $driver in $rental.drivers | has($rental, $driver)
    is($driver[barred])
  then
    reject($rental)
```

## 19 (billing) — ACCEPTED

```
Rule: transfer requested then approved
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
Rule: transfer requested then approved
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
Rule: white birds
When all of the following hold:
- a pet's kind is bird
- the pet's colour is white
then:
- flag the pet for review
```

```
Rule: white birds
  fires when matched; acted on individually: $pet
  all of
    new $pet | eq($pet.kind, 'bird')
    eq($pet.colour, 'white')
  then
    flag_for_review($pet)
```

## 21 (people) — ACCEPTED

```
Rule: flag large inactive companies
When all of the following hold:
- a company is inactive
- the company size is at least 100
then:
- flag the company for review
```

```
Rule: flag large inactive companies
  fires when matched; acted on individually: $company
  all of
    new $company | is($company[status=inactive])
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
  within 1 hours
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
Rule: discount for older gold customers
When all of the following hold:
- a customer is gold
- the customer age is over 60
then:
- give the customer a discount of 15
```

```
Rule: discount for older gold customers
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[category=gold])
    gt($customer.age, 60)
  then
    give_a_discount_of($customer, 15)
```

## 25 (travel) — REJECTED

```
Rule: report trips ending before they start
When all of the following hold:
- a trip's end date is before the trip's start date
then:
- report the trip
```

```
line 4: `a trip's end date is before the trip's start date`
  reason [REFERENCE]: unresolved reference 'the trip': no earlier line introduces a trip
  nearest form: <date> is before <other-date>
  available: things in scope: none
  suggestion: introduce it on an earlier line of the same group, e.g. '- there is a trip'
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
Rule: flag Bella if owner inactive
When all of the following hold:
- a person has a pet
- the pet name is "Bella"
- the person is inactive
then:
- flag the pet for review
```

```
Rule: flag Bella if owner inactive
  fires when matched; acted on individually: $pet   | only has to exist: $person
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    eq($pet.name, "Bella")
    is($person[status=inactive])
  then
    flag_for_review($pet)
```

## 31 (travel) — ACCEPTED

```
Rule: report busy low-balance accounts
When all of the following hold:
- an account's balance is under $100
- the number of withdrawals of the account in the last 24 hours is at least 3
then:
- report the account
```

```
Rule: report busy low-balance accounts
  fires when matched; acted on individually: $account
  all of
    new $account | lt($account.balance, $100)
    ge(count(withdrawals(account=$account)[time within last 24 hour]), 3)
  then
    report($account)
```

## 33 (travel) — REJECTED

```
Rule: report customers over their credit limit
When all of the following hold:
- a customer's balance is over the customer's credit limit
then:
- report the customer
```

```
line 4: `a customer's balance is over the customer's credit limit`
  reason [REFERENCE]: unresolved reference 'the customer': no earlier line introduces a customer
  nearest form: <property> is over <value>
  available: things in scope: none
  suggestion: introduce it on an earlier line of the same group, e.g. '- there is a customer'
```

## 35 (travel) — ACCEPTED

```
Rule: report customers with an account over their credit limit
When all of the following hold:
- a customer has an account
- the account balance is over the customer credit limit
then:
- report the customer
```

```
Rule: report customers with an account over their credit limit
  fires when matched; acted on individually: $customer   | only has to exist: $account
  all of
    new $customer, $account in accounts(customer=$customer) | has($customer, $account)
    gt($account.balance, $customer.credit_limit)
  then
    report($customer)
```

## 36 (travel) — ACCEPTED

```
Rule: discount for customers over 65
When all of the following hold:
- a customer's age is over 65
then:
- give the customer a discount of 10
```

```
Rule: discount for customers over 65
  fires when matched; acted on individually: $customer
  all of
    new $customer | gt($customer.age, 65)
  then
    give_a_discount_of($customer, 10)
```

## 38 (billing) — ACCEPTED

```
Rule: suspend on credit score drop
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer
```

```
Rule: suspend on credit score drop
  fires when matched; acted on individually: $customer
  all of
    new $customer | drops_below($customer.credit_score, 500)
  then
    suspend($customer)
```

## 40 (billing) — ACCEPTED

```
Rule: escalate stale small last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager
```

```
Rule: escalate stale small last payment
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    lt(latest($customer.payments by date).amount, $50)
    more_than_ago(latest($customer.payments by date).date, 45 day)
  then
    escalate_to($customer, 'account manager')
```

## 41 (people) — ACCEPTED

```
Rule: notify about old dogs and cats
When all of the following hold:
- a person has a pet
- any of:
  - the pet kind is dog
  - the pet kind is cat
- the pet age is over 12
then:
- notify the person about the pet
```

```
Rule: notify about old dogs and cats
  fires when matched; acted on individually: $person, $pet
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    any of
      eq($pet.kind, 'dog')
      eq($pet.kind, 'cat')
    gt($pet.age, 12)
  then
    notify_about($person, $pet)
```

## 42 (billing) — ACCEPTED

```
Rule: repeated login failures
When all of the following hold:
- in order:
  - 3 or more times: a login fails
  within 10 minutes
  for the same account
then:
- flag the account for review
```

```
Rule: repeated login failures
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
Rule: reject orders with item below cost
When all of the following hold:
- an order has an item
- the item price is under the item cost
then:
- reject the order
```

```
Rule: reject orders with item below cost
  fires when matched; acted on individually: $order   | only has to exist: $item
  all of
    new $order, $item in $order.items | has($order, $item)
    lt($item.price, $item.cost)
  then
    reject($order)
```

## 46 (billing) — ACCEPTED

```
Rule: suspend low-score overdue customers
When all of the following hold:
- a customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer
```

```
Rule: suspend low-score overdue customers
  fires when matched; acted on individually: $customer
  all of
    new $customer | le($customer.credit_score, 450)
    ge(count($customer.invoices[status=overdue]), 3)
  then
    suspend($customer)
```

## 55 (people) — ACCEPTED

```
Rule: notify about old cats of seniors
When all of the following hold:
- a person's age is over 65
- the person has a pet
- the pet kind is cat
- the pet age is over 15
then:
- notify the person about the pet
```

```
Rule: notify about old cats of seniors
  fires when matched; acted on individually: $person, $pet
  all of
    new $person | gt($person.age, 65)
    new $pet in $person.pets | has($person, $pet)
    eq($pet.kind, 'cat')
    gt($pet.age, 15)
  then
    notify_about($person, $pet)
```

## 59 (billing) — ACCEPTED

```
Rule: closed customers with pending invoices
When all of the following hold:
- a customer is closed
- the customer has a pending invoice
then:
- notify compliance about the customer
```

```
Rule: closed customers with pending invoices
  fires when matched; acted on individually: $customer   | only has to exist: $invoice
  all of
    new $customer | is($customer[status=closed])
    new $invoice in $customer.invoices[status=pending] | has($customer, $invoice)
  then
    notify_about('compliance', $customer)
```

## 60 (people) — ACCEPTED

```
Rule: flag white pets of red-haired owners
When all of the following hold:
- a person has a pet
- the pet colour is white
- the person hair colour is red
then:
- flag the pet for review
```

```
Rule: flag white pets of red-haired owners
  fires when matched; acted on individually: $pet   | only has to exist: $person
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    eq($pet.colour, 'white')
    eq($person.hair_colour, 'red')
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
- the person age is at least 65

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
Rule: tools orders
When all of the following hold:
- a customer has an order
- the customer has a payment
- the category of the product of the order is "tools"
then:
- notify account manager about the customer
```

```
Rule: tools orders
  fires when matched; acted on individually: $customer   | only has to exist: $order, $payment
  all of
    new $customer, $order in orders(customer=$customer) | has($customer, $order)
    new $payment in $customer.payments | has($customer, $payment)
    eq($order.product.category, "tools")
  then
    notify_about('account manager', $customer)
```

## 68 (people) — ACCEPTED

```
Rule: flag grey older people
When all of the following hold:
- a person's hair colour is grey
- the person age is over 70
then:
- flag the person for review
```

```
Rule: flag grey older people
  fires when matched; acted on individually: $person
  all of
    new $person | eq($person.hair_colour, 'grey')
    gt($person.age, 70)
  then
    flag_for_review($person)
```

## 71 (billing) — ACCEPTED

```
Rule: order exceeds twice highest payment
When all of the following hold:
- a customer has an order
- the order amount is over 2 times the highest payment amount of the customer
then:
- notify account manager about the order
```

```
Rule: order exceeds twice highest payment
  fires when matched; acted on individually: $order   | only has to exist: $customer
  all of
    new $customer, $order in orders(customer=$customer) | has($customer, $order)
    gt($order.amount, 2 * max($customer.payments . amount))
  then
    notify_about('account manager', $order)
```

## 72 (travel) — ACCEPTED

```
Rule: gold customers on cancelled flights
When all of the following hold:
- a flight is cancelled
- the flight has a customer
- the customer is gold
then:
- alert customer service about the customer
```

```
Rule: gold customers on cancelled flights
  fires when matched; acted on individually: $customer   | only has to exist: $flight
  all of
    new $flight | is($flight[status=cancelled])
    new $customer in $flight.passengers | has($flight, $customer)
    is($customer[category=gold])
  then
    alert_about('customer service', $customer)
```

## 75 (travel) — ACCEPTED

```
Rule: coupons worth over $200
When all of the following hold:
- there is a customer
- the sum of the coupon amounts of the customer is over $200
then:
- alert customer service about the customer
```

```
Rule: coupons worth over $200
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    gt(sum($customer.coupons . amount), $200)
  then
    alert_about('customer service', $customer)
```

## 80 (travel) — ACCEPTED

```
Rule: cancelled crowded flights
When all of the following hold:
- a flight is cancelled
- the number of customers of the flight is over 200
then:
- alert operations about the flight
```

```
Rule: cancelled crowded flights
  fires when matched; acted on individually: $flight
  all of
    new $flight | is($flight[status=cancelled])
    gt(count($flight.passengers), 200)
  then
    alert_about('operations', $flight)
```

## 81 (billing) — ACCEPTED

```
Rule: escalate customers with large overdue invoice
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $500
then:
- escalate the customer to collections
```

```
Rule: escalate customers with large overdue invoice
  fires when matched; acted on individually: $customer   | only has to exist: $invoice
  all of
    new $customer, $invoice in $customer.invoices[status=overdue] | has($customer, $invoice)
    gt($invoice.total, $500)
  then
    escalate_to($customer, 'collections')
```

## 82 (people) — ACCEPTED

```
Rule: flag companies where no employee has a pet
When all of the following hold:
- there is a company
- none of:
  - all of:
    - the company has a person
    - the person has a pet
then:
- flag the company for review
```

```
Rule: flag companies where no employee has a pet
  fires when matched; acted on individually: $company   | only has to exist: $person, $pet
  all of
    new $company | exists($company)
    none of
      all of
        new $person in $company.employees | has($company, $person)
        new $pet in $person.pets | has($person, $pet)
  then
    flag_for_review($company)
```

## 84 (billing) — ACCEPTED

```
Rule: popular product
When all of the following hold:
- there is a product
- the number of distinct customers of the orders of the product in the last 30 days is at least 5
then:
- notify account manager about the product
```

```
Rule: popular product
  fires when matched; acted on individually: $product
  all of
    new $product | exists($product)
    ge(count(distinct $product.orders[date within last 30 day].customer), 5)
  then
    notify_about('account manager', $product)
```

## 86 (people) — ACCEPTED

```
Rule: dog older than owner
When all of the following hold:
- a person has a pet
- the pet kind is dog
- the pet age is over the person age
then:
- flag the pet for review
```

```
Rule: dog older than owner
  fires when matched; acted on individually: $pet   | only has to exist: $person
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    eq($pet.kind, 'dog')
    gt($pet.age, $person.age)
  then
    flag_for_review($pet)
```

## 88 (travel) — ACCEPTED

```
Rule: no coupons over limit
When all of the following hold:
- a customer has no coupons
- the customer balance is over the customer credit limit
then:
- report the customer
```

```
Rule: no coupons over limit
  fires when matched; acted on individually: $customer
  all of
    new $customer | none($customer.coupons)
    gt($customer.balance, $customer.credit_limit)
  then
    report($customer)
```

## 89 (travel) — ACCEPTED

```
Rule: report overdue open rental
When all of the following hold:
- a rental is open
- the rental end date is more than 2 days ago
then:
- report the rental
```

```
Rule: report overdue open rental
  fires when matched; acted on individually: $rental
  all of
    new $rental | is($rental[status=open])
    more_than_ago($rental.end_date, 2 day)
  then
    report($rental)
```

## 92 (people) — ACCEPTED

```
Rule: dog and cat same colour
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
Rule: dog and cat same colour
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
Rule: invoice goes overdue
When all of the following hold:
- an invoice becomes overdue
then:
- notify account manager about the invoice
```

```
Rule: invoice goes overdue
  fires when matched; acted on individually: $invoice
  all of
    new $invoice | becomes($invoice[status=overdue])
  then
    notify_about('account manager', $invoice)
```

## 98 (billing) — ACCEPTED

```
Rule: repeat same-product orders within a day
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order A is within 1 days of order B
then:
- notify account manager about the customer
```

```
Rule: repeat same-product orders within a day
  fires when matched; acted on individually: $customer   | only has to exist: $order_A, $order_B
  all of
    new $customer, $order_A in orders(customer=$customer) | has($customer, $order_A)
    new $order_B in orders(customer=$customer) | has($customer, $order_B)
    same($order_A.product, $order_B.product)
    within_of($order_A.date, 1 day, $order_B.date)
  then
    notify_about('account manager', $customer)
```

## 101 (travel) — ACCEPTED

```
Rule: car over service mileage
When all of the following hold:
- a rental has a car
- the car odometer is over the car service mileage
then:
- report the rental
```

```
Rule: car over service mileage
  fires when matched; acted on individually: $rental   | only has to exist: $car
  all of
    new $rental, $car in $rental.car | has($rental, $car)
    gt($car.odometer, $car.service_mileage)
  then
    report($rental)
```

## 102 (billing) — ACCEPTED

```
Rule: suspended customers without recent payment
When all of the following hold:
- a customer is suspended
- the customer has had no payment in 14 days
then:
- escalate the customer to legal
```

```
Rule: suspended customers without recent payment
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[status=suspended])
    none($customer.payments[date within last 14 day])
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
Rule: suspend customers with large overdue total
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer
```

```
Rule: suspend customers with large overdue total
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    ge(sum($customer.invoices[status=overdue] . total), $20000)
  then
    suspend($customer)
```

## 111 (travel) — ACCEPTED

```
Rule: reading above threshold
When all of the following hold:
- a sensor has a reading
- the reading value is over the sensor threshold
then:
- report the sensor
```

```
Rule: reading above threshold
  fires when matched; acted on individually: $sensor   | only has to exist: $reading
  all of
    new $sensor, $reading in $sensor.readings | has($sensor, $reading)
    gt($reading.value, $sensor.threshold)
  then
    report($sensor)
```

## 114 (travel) — ACCEPTED

```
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
```

```
Rule: larger return after purchase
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
Rule: pickup and return in different countries
When all of the following hold:
- there is a rental
- the country of the pickup branch of the rental is not the country of the return branch of the rental
then:
- report the rental
```

```
Rule: pickup and return in different countries
  fires when matched; acted on individually: $rental
  all of
    new $rental | exists($rental)
    ne($rental.pickup_branch.country, $rental.return_branch.country)
  then
    report($rental)
```

## 118 (people) — ACCEPTED

```
Rule: bird of tall owner
When all of the following hold:
- a person has a pet
- the pet kind is bird
- the person height is over 190
then:
- flag the pet for review
```

```
Rule: bird of tall owner
  fires when matched; acted on individually: $pet   | only has to exist: $person
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    eq($pet.kind, 'bird')
    gt($person.height, 190)
  then
    flag_for_review($pet)
```

## 119 (people) — ACCEPTED

```
Rule: employees of inactive companies
When all of the following hold:
- a company is inactive
- the company has a person
then:
- flag the person for review
```

```
Rule: employees of inactive companies
  fires when matched; acted on individually: $person   | only has to exist: $company
  all of
    new $company | is($company[status=inactive])
    new $person in $company.employees | has($company, $person)
  then
    flag_for_review($person)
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
Rule: inactive person at active company
When all of the following hold:
- a company is active
- the company has a person
- the person is not active
then:
- flag the person for review
```

```
Rule: inactive person at active company
  fires when matched; acted on individually: $person   | only has to exist: $company
  all of
    new $company | is($company[status=active])
    new $person in $company.employees | has($company, $person)
    not is($person[status=active])
  then
    flag_for_review($person)
```

## 125 (billing) — ACCEPTED

```
Rule: suspend inactive payers
When all of the following hold:
- a customer has had no payment in 90 days
then:
- suspend the customer
```

```
Rule: suspend inactive payers
  fires when matched; acted on individually: $customer
  all of
    new $customer | none($customer.payments[date within last 90 day])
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
```

```
Rule: large withdrawal after fraud warning
  fires when matched; acted on individually: $account   | only has to exist: $fraud_warning, $withdrawal_A
  all of
    in order
      new $fraud_warning | event($fraud_warning)
      new $withdrawal_A | event($withdrawal_A)
      within 1 hour
      for the same account
    gt($withdrawal_A.amount, $5000)
  then
    alert_about('compliance', $account)
```

## 128 (travel) — ACCEPTED

```
Rule: mark stale new orders late
When all of the following hold:
- an order is new
- the order placed is more than 5 days ago
then:
- mark the order as late
```

```
Rule: mark stale new orders late
  fires when matched; acted on individually: $order
  all of
    new $order | is($order[status=new])
    more_than_ago($order.placed, 5 day)
  then
    mark_as_late($order)
```

## 129 (travel) — ACCEPTED

```
Rule: silver customers without coupons
When all of the following hold:
- a customer is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer
```

```
Rule: silver customers without coupons
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[category=silver])
    none($customer.coupons)
    ge(count($customer.trips), 5)
  then
    alert_about('customer service', $customer)
```

## 131 (billing) — ACCEPTED

```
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
```

```
Rule: password reset then transfer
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
Rule: suspend customers with invoice and no payments
When all of the following hold:
- a customer has an invoice
- the invoice total is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer
```

```
Rule: suspend customers with invoice and no payments
  fires when matched; acted on individually: $customer   | only has to exist: $invoice
  all of
    new $customer, $invoice in $customer.invoices | has($customer, $invoice)
    gt($invoice.total, $500)
    none($customer.payments[date within last 90 day])
  then
    suspend($customer)
```

## 134 (travel) — ACCEPTED

```
Rule: report bronze big spenders
When all of the following hold:
- a customer is bronze
- the sum of the order totals of the customer is at least $10,000
then:
- report the customer
```

```
Rule: report bronze big spenders
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[category=bronze])
    ge(sum(orders(customer=$customer) . total), $10000)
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
```

```
Rule: alert about gold customers
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[category=gold])
  then
    alert_about('customer service', $customer)
Rule: alert about barred drivers
  fires when matched; acted on individually: $driver
  all of
    new $driver | is($driver[barred])
  then
    alert_about('customer service', $driver)
```

## 140 (billing) — ACCEPTED

```
Rule: credit score falls below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer
```

```
Rule: credit score falls below 550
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

Rule: escalate delinquent low-score customers
When all of the following hold:
- a customer is delinquent
- the customer credit score is under 500
then:
- escalate the customer to legal
```

```
Definition: customer is 'delinquent' (subject $customer)
  all of
    new $invoice in $customer.invoices[status=overdue] | has($customer, $invoice)
    none($customer.payments[date within last 60 day])
Rule: escalate delinquent low-score customers
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[is:delinquent])
    lt($customer.credit_score, 500)
  then
    escalate_to($customer, 'legal')
```

