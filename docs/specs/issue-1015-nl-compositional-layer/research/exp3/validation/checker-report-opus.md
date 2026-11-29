# Checker report for checker-in-opus.md

Counts: {billing:ACCEPTED=26, people:ACCEPTED=31, travel:ACCEPTED=24}

## 2 (people) — ACCEPTED

```
Rule: inactive companies of 500 or more
When all of the following hold:
- a company is inactive
- the company size is at least 500
then:
- flag the company for review
```

```
Rule: inactive companies of 500 or more
  fires when matched; acted on individually: $company
  all of
    new $company | is($company[status=inactive])
    ge($company.size, 500)
  then
    flag_for_review($company)
```

## 5 (people) — ACCEPTED

```
Rule: pets aged 5 to 10
When all of the following hold:
- a person has a pet
- the pet age is between 5 and 10
then:
- notify the person about the pet
```

```
Rule: pets aged 5 to 10
  fires when matched; acted on individually: $person, $pet
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    between($pet.age, 5, 10)
  then
    notify_about($person, $pet)
```

## 7 (people) — ACCEPTED

```
Rule: t
When all of the following hold:
- a pet's name is "Rex"
- the pet's kind is cat
- the pet's age is 5
then:
- flag the pet for review
```

```
Rule: t
  fires when matched; acted on individually: $pet
  all of
    new $pet | eq($pet.name, "Rex")
    eq($pet.kind, 'cat')
    eq($pet.age, 5)
  then
    flag_for_review($pet)
```

## 8 (billing) — ACCEPTED

```
Rule: escalate repeat debtors with low credit
When all of the following hold:
- a customer has at least 3 overdue invoices
- the customer's credit score is under 600
then:
- escalate the customer to legal
```

```
Rule: escalate repeat debtors with low credit
  fires when matched; acted on individually: $customer
  all of
    new $customer | ge(count($customer.invoices[status=overdue]), 3)
    lt($customer.credit_score, 600)
  then
    escalate_to($customer, 'legal')
```

## 10 (people) — ACCEPTED

```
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
```

```
Definition: person is 'covered' (subject $person)
  all of
    new $pet in $person.pets | has($person, $pet)
    gt($pet.age, 10)
Rule: companies whose employees all have old pets
  fires when matched; acted on individually: $company   | only has to exist: $person
  all of
    new $company | exists($company)
    none of
      all of
        new $person in $company.employees | has($company, $person)
        not is($person[is:covered])
  then
    flag_for_review($company)
```

## 11 (billing) — ACCEPTED

```
Rule: t
When all of the following hold:
- a customer's name is "Globex"
- the customer has a pending invoice A
- invoice A's total is over $2,000
- the customer has an overdue invoice B
then:
- notify account manager about the customer
```

```
Rule: t
  fires when matched; acted on individually: $customer   | only has to exist: $invoice_A, $invoice_B
  all of
    new $customer | eq($customer.name, "Globex")
    new $invoice_A in $customer.invoices[status=pending] | has($customer, $invoice_A)
    gt($invoice_A.total, $2000)
    new $invoice_B in $customer.invoices[status=overdue] | has($customer, $invoice_B)
  then
    notify_about('account manager', $customer)
```

## 12 (people) — ACCEPTED

```
Rule: employees of inactive companies
When all of the following hold:
- a person has a company
- the company is inactive
then:
- flag the person for review
```

```
Rule: employees of inactive companies
  fires when matched; acted on individually: $person   | only has to exist: $company
  all of
    new $person, $company in $person.employer | has($person, $company)
    is($company[status=inactive])
  then
    flag_for_review($person)
```

## 16 (people) — ACCEPTED

```
Rule: same employer same hair colour
When all of the following hold:
- a company has a person A
- the company has a person B
- person A and person B have the same hair colour
then:
- flag person A for review
- flag person B for review
```

```
Rule: same employer same hair colour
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
Rule: fast transfer approval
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
Rule: fast transfer approval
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
Rule: inactive companies of 100 or more
When all of the following hold:
- there is a company
- the company is inactive
- the company's size is at least 100
then:
- flag the company for review
```

```
Rule: inactive companies of 100 or more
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
Rule: senior gold discount
When all of the following hold:
- a customer is gold
- the customer's age is over 60
then:
- give the customer a discount of 15
```

```
Rule: senior gold discount
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[category=gold])
    gt($customer.age, 60)
  then
    give_a_discount_of($customer, 15)
```

## 25 (travel) — ACCEPTED

```
Rule: trips ending before they start
When all of the following hold:
- there is a trip
- the trip's end date is before the trip's start date
then:
- report the trip
```

```
Rule: trips ending before they start
  fires when matched; acted on individually: $trip
  all of
    new $trip | exists($trip)
    before($trip.end_date, $trip.start_date)
  then
    report($trip)
```

## 27 (people) — ACCEPTED

```
Rule: active red-haired people
When all of the following hold:
- a person is active
- the person's hair colour is red
then:
- flag the person for review
```

```
Rule: active red-haired people
  fires when matched; acted on individually: $person
  all of
    new $person | is($person[status=active])
    eq($person.hair_colour, 'red')
  then
    flag_for_review($person)
```

## 28 (people) — ACCEPTED

```
Rule: Bella with inactive owner
When all of the following hold:
- a person has a pet
- the pet's name is "Bella"
- the person is inactive
then:
- flag the pet for review
```

```
Rule: Bella with inactive owner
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
Rule: frequent withdrawals on low balance
When all of the following hold:
- there is an account
- the number of withdrawals of the account in the last 24 hours is at least 3
- the account balance is under $100
then:
- report the account
```

```
Rule: frequent withdrawals on low balance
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
Rule: balance over credit limit
When all of the following hold:
- there is a customer
- the customer's balance is over the customer's credit limit
then:
- report the customer
```

```
Rule: balance over credit limit
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    gt($customer.balance, $customer.credit_limit)
  then
    report($customer)
```

## 36 (travel) — ACCEPTED

```
Rule: discount for over 65
When all of the following hold:
- a customer's age is over 65
then:
- give the customer a discount of 10
```

```
Rule: discount for over 65
  fires when matched; acted on individually: $customer
  all of
    new $customer | gt($customer.age, 65)
  then
    give_a_discount_of($customer, 10)
```

## 37 (people) — ACCEPTED

```
Rule: bird owners with inactive employer
When all of the following hold:
- a person has a pet
- the pet's kind is bird
- the person has a company
- the company is inactive
then:
- flag the person for review
```

```
Rule: bird owners with inactive employer
  fires when matched; acted on individually: $person   | only has to exist: $pet, $company
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    eq($pet.kind, 'bird')
    new $company in $person.employer | has($person, $company)
    is($company[status=inactive])
  then
    flag_for_review($person)
```

## 38 (billing) — ACCEPTED

```
Rule: suspend on credit drop
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer
```

```
Rule: suspend on credit drop
  fires when matched; acted on individually: $customer
  all of
    new $customer | drops_below($customer.credit_score, 500)
  then
    suspend($customer)
```

## 39 (people) — ACCEPTED

```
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
```

```
Rule: t
  fires when matched; acted on individually: $company   | only has to exist: $person_A, $person_B
  all of
    new $company | eq($company.name, "Initech")
    new $person_A in $company.employees | has($company, $person_A)
    eq($person_A.name, "John")
    new $person_B in $company.employees | has($company, $person_B)
    eq($person_B.name, "Sam")
    is($person_A[status=inactive])
    is($person_B[status=inactive])
  then
    flag_for_review($company)
```

## 40 (billing) — ACCEPTED

```
Rule: small stale last payment
When all of the following hold:
- there is a customer
- the amount of the most recent payment of the customer is under $50
- the date of the most recent payment of the customer is more than 45 days ago
then:
- escalate the customer to account manager
```

```
Rule: small stale last payment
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
Rule: item priced below cost
When all of the following hold:
- an order has an item
- the item's price is under the item's cost
then:
- reject the order
```

```
Rule: item priced below cost
  fires when matched; acted on individually: $order   | only has to exist: $item
  all of
    new $order, $item in $order.items | has($order, $item)
    lt($item.price, $item.cost)
  then
    reject($order)
```

## 46 (billing) — ACCEPTED

```
Rule: suspend low credit repeat debtors
When all of the following hold:
- a customer's credit score is at most 450
- the customer has at least 3 overdue invoices
then:
- suspend the customer
```

```
Rule: suspend low credit repeat debtors
  fires when matched; acted on individually: $customer
  all of
    new $customer | le($customer.credit_score, 450)
    ge(count($customer.invoices[status=overdue]), 3)
  then
    suspend($customer)
```

## 51 (people) — ACCEPTED

```
Rule: t
When all of the following hold:
- a person's name is "Anna"
- the person has a pet
- the pet's name is "Misty"
- the pet's kind is cat
- the pet's colour is white
then:
- flag the person for review
```

```
Rule: t
  fires when matched; acted on individually: $person   | only has to exist: $pet
  all of
    new $person | eq($person.name, "Anna")
    new $pet in $person.pets | has($person, $pet)
    eq($pet.name, "Misty")
    eq($pet.kind, 'cat')
    eq($pet.colour, 'white')
  then
    flag_for_review($person)
```

## 55 (people) — ACCEPTED

```
Rule: elderly owners of old cats
When all of the following hold:
- a person's age is over 65
- the person has a pet
- the pet's kind is cat
- the pet's age is over 15
then:
- notify the person about the pet
```

```
Rule: elderly owners of old cats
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
Rule: white pets of red-haired owners
When all of the following hold:
- a person's hair colour is red
- the person has a pet
- the pet's colour is white
then:
- flag the pet for review
```

```
Rule: white pets of red-haired owners
  fires when matched; acted on individually: $pet   | only has to exist: $person
  all of
    new $person | eq($person.hair_colour, 'red')
    new $pet in $person.pets | has($person, $pet)
    eq($pet.colour, 'white')
  then
    flag_for_review($pet)
```

## 62 (people) — ACCEPTED

```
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
```

```
Rule: t
  fires when matched; acted on individually: $person   | only has to exist: $pet_A, $pet_B
  all of
    new $person | eq($person.name, "Mark")
    eq($person.age, 51)
    new $pet_A in $person.pets | has($person, $pet_A)
    eq($pet_A.name, "Rex")
    eq($pet_A.kind, 'dog')
    eq($pet_A.colour, 'brown')
    new $pet_B in $person.pets | has($person, $pet_B)
    eq($pet_B.name, "Snow")
    eq($pet_B.kind, 'cat')
    eq($pet_B.colour, 'white')
    none($person.pets except $pet_A, $pet_B)
  then
    flag_for_review($person)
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

Rule: seniors with three or more pets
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
Rule: seniors with three or more pets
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
- the order has a product
- the product's category is "tools"
then:
- notify account manager about the customer
```

```
Rule: tools orders
  fires when matched; acted on individually: $customer   | only has to exist: $order, $payment, $product
  all of
    new $customer, $order in orders(customer=$customer) | has($customer, $order)
    new $payment in $customer.payments | has($customer, $payment)
    new $product in $order.product | has($order, $product)
    eq($product.category, "tools")
  then
    notify_about('account manager', $customer)
```

## 68 (people) — ACCEPTED

```
Rule: grey-haired over 70
When all of the following hold:
- a person's hair colour is grey
- the person's age is over 70
then:
- flag the person for review
```

```
Rule: grey-haired over 70
  fires when matched; acted on individually: $person
  all of
    new $person | eq($person.hair_colour, 'grey')
    gt($person.age, 70)
  then
    flag_for_review($person)
```

## 69 (billing) — ACCEPTED

```
Rule: suspended customers with invoices
When all of the following hold:
- a customer is suspended
- the customer has an invoice
then:
- notify account manager about the customer
```

```
Rule: suspended customers with invoices
  fires when matched; acted on individually: $customer   | only has to exist: $invoice
  all of
    new $customer | is($customer[status=suspended])
    new $invoice in $customer.invoices | has($customer, $invoice)
  then
    notify_about('account manager', $customer)
```

## 71 (billing) — ACCEPTED

```
Rule: order over twice highest payment
When all of the following hold:
- an order has a customer
- the order amount is over 2 times the highest payment amount of the customer
then:
- notify account manager about the order
```

```
Rule: order over twice highest payment
  fires when matched; acted on individually: $order   | only has to exist: $customer
  all of
    new $order, $customer in $order.customer | has($order, $customer)
    gt($order.amount, 2 * max($customer.payments . amount))
  then
    notify_about('account manager', $order)
```

## 72 (travel) — ACCEPTED

```
Rule: gold passengers on cancelled flights
When all of the following hold:
- a flight is cancelled
- the flight has a customer
- the customer is gold
then:
- alert customer service about the customer
```

```
Rule: gold passengers on cancelled flights
  fires when matched; acted on individually: $customer   | only has to exist: $flight
  all of
    new $flight | is($flight[status=cancelled])
    new $customer in $flight.passengers | has($flight, $customer)
    is($customer[category=gold])
  then
    alert_about('customer service', $customer)
```

## 73 (people) — ACCEPTED

```
Rule: t
When all of the following hold:
- a person's name is "Mark"
- the person has a pet
- the pet's kind is dog
- the person's hair colour is blond
then:
- flag the person for review
```

```
Rule: t
  fires when matched; acted on individually: $person   | only has to exist: $pet
  all of
    new $person | eq($person.name, "Mark")
    new $pet in $person.pets | has($person, $pet)
    eq($pet.kind, 'dog')
    eq($person.hair_colour, 'blond')
  then
    flag_for_review($person)
```

## 77 (people) — ACCEPTED

```
Rule: t
When all of the following hold:
- a person's name is "Sara"
- the person's age is 29
- the person has a company
- the company's name is "Globex"
- the company is inactive
then:
- flag the person for review
```

```
Rule: t
  fires when matched; acted on individually: $person   | only has to exist: $company
  all of
    new $person | eq($person.name, "Sara")
    eq($person.age, 29)
    new $company in $person.employer | has($person, $company)
    eq($company.name, "Globex")
    is($company[status=inactive])
  then
    flag_for_review($person)
```

## 80 (travel) — ACCEPTED

```
Rule: cancelled full flights
When all of the following hold:
- a flight is cancelled
- the number of customers of the flight is over 200
then:
- alert operations about the flight
```

```
Rule: cancelled full flights
  fires when matched; acted on individually: $flight
  all of
    new $flight | is($flight[status=cancelled])
    gt(count($flight.passengers), 200)
  then
    alert_about('operations', $flight)
```

## 81 (billing) — ACCEPTED

```
Rule: overdue over $500
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is over $500
then:
- escalate the customer to collections
```

```
Rule: overdue over $500
  fires when matched; acted on individually: $customer   | only has to exist: $invoice
  all of
    new $customer, $invoice in $customer.invoices[status=overdue] | has($customer, $invoice)
    gt($invoice.total, $500)
  then
    escalate_to($customer, 'collections')
```

## 82 (people) — ACCEPTED

```
Rule: companies with no pet-owning employees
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
Rule: companies with no pet-owning employees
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
Rule: popular products
When all of the following hold:
- there is a product
- the number of distinct customers of the orders of the product in the last 30 days is at least 5
then:
- notify account manager about the product
```

```
Rule: popular products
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
- the pet's kind is dog
- the pet's age is over the person's age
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
Rule: over limit without coupons
When all of the following hold:
- there is a customer
- the customer has no coupons
- the customer's balance is over the customer's credit limit
then:
- report the customer
```

```
Rule: over limit without coupons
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
Rule: overdue open rentals
When all of the following hold:
- a rental is open
- the rental's end date is more than 2 days ago
then:
- report the rental
```

```
Rule: overdue open rentals
  fires when matched; acted on individually: $rental
  all of
    new $rental | is($rental[status=open])
    more_than_ago($rental.end_date, 2 day)
  then
    report($rental)
```

## 92 (people) — ACCEPTED

```
Rule: dog and cat of one colour
When all of the following hold:
- a person has a pet A
- pet A's kind is dog
- the person has a pet B
- pet B's kind is cat
- pet A and pet B have the same colour
then:
- flag the person for review
```

```
Rule: dog and cat of one colour
  fires when matched; acted on individually: $person   | only has to exist: $pet_A, $pet_B
  all of
    new $person, $pet_A in $person.pets | has($person, $pet_A)
    eq($pet_A.kind, 'dog')
    new $pet_B in $person.pets | has($person, $pet_B)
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
Rule: repeat product orders within a day
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order A is within 1 day of order B
then:
- notify account manager about the customer
```

```
Rule: repeat product orders within a day
  fires when matched; acted on individually: $customer   | only has to exist: $order_A, $order_B
  all of
    new $customer, $order_A in orders(customer=$customer) | has($customer, $order_A)
    new $order_B in orders(customer=$customer) | has($customer, $order_B)
    same($order_A.product, $order_B.product)
    within_of($order_A.date, 1 day, $order_B.date)
  then
    notify_about('account manager', $customer)
```

## 99 (people) — ACCEPTED

```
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
```

```
Rule: t
  fires when matched; acted on individually: $person   | only has to exist: $pet
  all of
    new $person | eq($person.name, "Mark")
    eq($person.hair_colour, 'brown')
    eq($person.eye_colour, 'blue')
    eq($person.age, 51)
    new $pet in $person.pets | has($person, $pet)
    eq($pet.kind, 'dog')
  then
    flag_for_review($person)
```

## 101 (travel) — ACCEPTED

```
Rule: car due for service
When all of the following hold:
- a rental has a car
- the car's odometer is over the car's service mileage
then:
- report the rental
```

```
Rule: car due for service
  fires when matched; acted on individually: $rental   | only has to exist: $car
  all of
    new $rental, $car in $rental.car | has($rental, $car)
    gt($car.odometer, $car.service_mileage)
  then
    report($rental)
```

## 102 (billing) — ACCEPTED

```
Rule: suspended without recent payment
When all of the following hold:
- a customer is suspended
- the customer has had no payment in 14 days
then:
- escalate the customer to legal
```

```
Rule: suspended without recent payment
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
Rule: large total overdue
When all of the following hold:
- there is a customer
- the sum of the overdue invoice totals of the customer is at least $20,000
then:
- suspend the customer
```

```
Rule: large total overdue
  fires when matched; acted on individually: $customer
  all of
    new $customer | exists($customer)
    ge(sum($customer.invoices[status=overdue] . total), $20000)
  then
    suspend($customer)
```

## 106 (people) — ACCEPTED

```
Rule: t
When all of the following hold:
- a person's name is "Anna"
- the person's age is 34
- the person's height is 172
then:
- flag the person for review
```

```
Rule: t
  fires when matched; acted on individually: $person
  all of
    new $person | eq($person.name, "Anna")
    eq($person.age, 34)
    eq($person.height, 172)
  then
    flag_for_review($person)
```

## 108 (people) — ACCEPTED

```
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
```

```
Rule: t
  fires when matched; acted on individually: $person_A   | only has to exist: $person_B
  all of
    new $person_A | exists($person_A)
    eq($person_A.name, "Mark")
    eq($person_A.hair_colour, 'blond')
    eq($person_A.eye_colour, 'blue')
    new $person_B | exists($person_B)
    eq($person_B.name, "John")
    eq($person_B.hair_colour, 'brown')
    eq($person_B.eye_colour, 'blue')
  then
    flag_for_review($person_A)
```

## 111 (travel) — ACCEPTED

```
Rule: reading over threshold
When all of the following hold:
- a sensor has a reading
- the reading's value is over the sensor's threshold
then:
- report the sensor
```

```
Rule: reading over threshold
  fires when matched; acted on individually: $sensor   | only has to exist: $reading
  all of
    new $sensor, $reading in $sensor.readings | has($sensor, $reading)
    gt($reading.value, $sensor.threshold)
  then
    report($sensor)
```

## 114 (travel) — ACCEPTED

```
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
```

```
Rule: return larger than purchase
  fires when matched; acted on individually: $customer   | only has to exist: $purchase, $return
  all of
    in order
      new $purchase | event($purchase)
      new $return | event($return)
      within 2 day
      for the same customer
    gt($return.amount, $purchase.amount)
  then
    report($customer)
```

## 115 (travel) — ACCEPTED

```
Rule: cross-border return
When all of the following hold:
- there is a rental
- the country of the pickup branch of the rental is not the country of the return branch of the rental
then:
- report the rental
```

```
Rule: cross-border return
  fires when matched; acted on individually: $rental
  all of
    new $rental | exists($rental)
    ne($rental.pickup_branch.country, $rental.return_branch.country)
  then
    report($rental)
```

## 118 (people) — ACCEPTED

```
Rule: birds of tall owners
When all of the following hold:
- a person has a pet
- the pet's kind is bird
- the person's height is over 190
then:
- flag the pet for review
```

```
Rule: birds of tall owners
  fires when matched; acted on individually: $pet   | only has to exist: $person
  all of
    new $person, $pet in $person.pets | has($person, $pet)
    eq($pet.kind, 'bird')
    gt($person.height, 190)
  then
    flag_for_review($pet)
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
Rule: inactive people at active companies
When all of the following hold:
- a person is inactive
- the person has a company
- the company is active
then:
- flag the person for review
```

```
Rule: inactive people at active companies
  fires when matched; acted on individually: $person   | only has to exist: $company
  all of
    new $person | is($person[status=inactive])
    new $company in $person.employer | has($person, $company)
    is($company[status=active])
  then
    flag_for_review($person)
```

## 123 (travel) — ACCEPTED

```
Rule: t
When all of the following hold:
- a customer's name is "Laura Chen"
- the customer is gold
- the customer's age is 44
- the customer's balance is $1,250
- the customer's credit limit is $5,000
then:
- report the customer
```

```
Rule: t
  fires when matched; acted on individually: $customer
  all of
    new $customer | eq($customer.name, "Laura Chen")
    is($customer[category=gold])
    eq($customer.age, 44)
    eq($customer.balance, $1250)
    eq($customer.credit_limit, $5000)
  then
    report($customer)
```

## 125 (billing) — ACCEPTED

```
Rule: suspend non-payers
When all of the following hold:
- there is a customer
- the customer has had no payment in 90 days
then:
- suspend the customer
```

```
Rule: suspend non-payers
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
```

```
Rule: large withdrawal after fraud warning
  fires when matched; acted on individually: $account   | only has to exist: $fraud_warning, $withdrawal
  all of
    in order
      new $fraud_warning | event($fraud_warning)
      new $withdrawal | event($withdrawal)
      within 60 minute
      for the same account
    gt($withdrawal.amount, $5000)
  then
    alert_about('compliance', $account)
```

## 128 (travel) — ACCEPTED

```
Rule: stale new orders
When all of the following hold:
- an order is new
- the order's placed is more than 5 days ago
then:
- mark the order as late
```

```
Rule: stale new orders
  fires when matched; acted on individually: $order
  all of
    new $order | is($order[status=new])
    more_than_ago($order.placed, 5 day)
  then
    mark_as_late($order)
```

## 129 (travel) — ACCEPTED

```
Rule: silver travellers without coupons
When all of the following hold:
- a customer is silver
- the customer has no coupons
- the customer has at least 5 trips
then:
- alert customer service about the customer
```

```
Rule: silver travellers without coupons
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
Rule: reset then transfer
When all of the following hold:
- in order:
  - a password reset is requested
  - a transfer is requested
  within 15 minutes
  with no logout in between
then:
- flag the account for review
```

```
Rule: reset then transfer
  fires when matched; acted on individually: $account   | only has to exist: $password_reset, $transfer_request
  all of
    in order
      new $password_reset | event($password_reset)
      new $transfer_request | event($transfer_request)
      within 15 minute
      with no logout in between
      for the same account (model default)
  then
    flag_for_review($account)
```

## 133 (billing) — ACCEPTED

```
Rule: suspend stale debtors
When all of the following hold:
- a customer has an invoice
- the invoice total is over $500
- the customer has had no payment in 90 days
then:
- suspend the customer
```

```
Rule: suspend stale debtors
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
Definition: a customer is big-spending if all of the following hold:
- the sum of the order totals of the customer is at least $10,000

Rule: bronze big spenders
When all of the following hold:
- a customer is big-spending
- the customer is bronze
then:
- report the customer
```

```
Definition: customer is 'big-spending' (subject $customer)
  all of
    ge(sum(orders(customer=$customer) . total), $10000)
Rule: bronze big spenders
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[is:big-spending])
    is($customer[category=bronze])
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
```

```
Rule: gold customers
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[category=gold])
  then
    alert_about('customer service', $customer)
Rule: barred drivers
  fires when matched; acted on individually: $driver
  all of
    new $driver | is($driver[barred])
  then
    alert_about('customer service', $driver)
```

## 140 (billing) — ACCEPTED

```
Rule: credit falls below 550
When all of the following hold:
- a customer's credit score drops below 550
then:
- notify account manager about the customer
```

```
Rule: credit falls below 550
  fires when matched; acted on individually: $customer
  all of
    new $customer | drops_below($customer.credit_score, 550)
  then
    notify_about('account manager', $customer)
```

## 142 (people) — ACCEPTED

```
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
```

```
Rule: t
  fires when matched; acted on individually: $person   | only has to exist: $pet
  all of
    new $person | eq($person.name, "Maria")
    eq($person.age, 40)
    new $pet in $person.pets | has($person, $pet)
    eq($pet.name, "Tom")
    eq($pet.kind, 'cat')
    eq($pet.colour, 'black')
  then
    flag_for_review($person)
```

## 147 (billing) — ACCEPTED

```
Definition: a customer is delinquent if all of the following hold:
- the customer has an overdue invoice
- the customer has had no payment in 60 days

Rule: delinquent low credit to legal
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
Rule: delinquent low credit to legal
  fires when matched; acted on individually: $customer
  all of
    new $customer | is($customer[is:delinquent])
    lt($customer.credit_score, 500)
  then
    escalate_to($customer, 'legal')
```

## 148 (travel) — ACCEPTED

```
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
```

```
Rule: cancelled flights
  fires when matched; acted on individually: $flight
  all of
    new $flight | is($flight[status=cancelled])
  then
    report($flight)
Rule: recent orders
  fires when matched; acted on individually: $order
  all of
    new $order | within_last($order.placed, 24 hour)
  then
    report($order)
```

