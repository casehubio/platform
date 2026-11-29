# Positive probes for the round 3 prototype

Schema v2 forms that the baseline files do not exercise, written by the experimenting agent to check that each form named in the schema is actually implemented. Not an authoring result. Default model: billing.

## Q01
> no other, the other, another
Rule: q01
When all of the following hold:
- a customer has an order
- the customer has another order
- the other order is after the order
- the customer has no other orders
then:
- notify account manager about the customer

## Q02
> there is no ..., rises above, percentage
Rule: q02
When all of the following hold:
- an account's balance rises above $10,000
- there is no suspended customer
then:
- flag the account for review

## Q03
> selection by highest property; possessive on a selection
Rule: q03
When all of the following hold:
- there is a customer
- the amount of the order of the customer with the highest amount is over $5,000
then:
- notify account manager about the order of the customer with the highest amount

## Q04
> filter and window together; filtered sum
Rule: q04
When all of the following hold:
- there is a customer
- the number of orders of the customer with amount over $1,000 in the last 30 days is at least 3
- the sum of the payment amounts of the customer in the last 7 days is under $500
then:
- notify account manager about the customer

## Q05
> nested sequence, exact count, optional, timeout as last item
Rule: q05
When all of the following hold:
- in order:
  - exactly 2 times: a login fails
  - in order:
    - a password reset is requested
    - optionally: a logout occurs
  - any of:
    - a transfer is requested
    - a transfer is approved
  - no logout within 10 minutes
  within 1 hour
  with no transfer approval in between
  for the same account
then:
- flag the account for review

## Q06
> date forms: same day, more than ... before, within ... before, more than ... away
Rule: q06
When all of the following hold:
- a customer has an invoice
- the customer has a payment
- not: the payment date is on the same day as the invoice due date
- the payment date is more than 5 days before the invoice due date
- the invoice due date is more than 2 days away
then:
- notify account manager about the invoice

## Q07
> definition for a non-customer type used as clause, negated clause and modifier; any-of definition
Definition: an order is large if any of the following hold:
- the order amount is over $5,000
- the order's product's category is "machinery"

Rule: q07
When all of the following hold:
- a customer has an order
- the order is large
- the customer has at least 2 large orders
- not: the customer is suspended
then:
- notify account manager about the order

## Q08
> top-level any, exactly one of, at least N of, none of, not
Rule: q08
When any of the following hold:
- there is no closed customer
- all of:
  - a customer is active
  - exactly one of:
    - the customer has no invoices
    - the customer has no payments
  - at least 2 of:
    - the customer's credit score is under 500
    - the customer's credit score is at most 15%
    - the customer's name is not "Acme"
  - none of:
    - the customer is closed
then:
- notify compliance about the account manager

## Q09
> the same / different on unrelated things, navigation chain, entity difference
Rule: q09
When all of the following hold:
- there is a payment P
- there is an order O
- payment P and order O have the same customer
- payment P and order O have different dates
- the customer of payment P is not the customer of order O
then:
- notify compliance about the customer of order O

## Q10
> standalone events with another, event time comparison, state change of a property
Rule: q10
When all of the following hold:
- a transfer request occurs
- another transfer request occurs
- the other transfer request is within 10 seconds after the transfer request
- the transfer request and the other transfer request have the same account
then:
- flag the account of the transfer request for review
