# Negative probes for the round 3 prototype

Deliberately wrong rules, written by the experimenting agent to look at the diagnostics. Each section holds one intended error (named in the comment). Not an authoring result. Default model: billing.

## P01
> relative clause
Rule: p01
When all of the following hold:
- a customer whose credit score is under 500
then:
- suspend the customer

## P02
> conjunction inside a clause, subject not repeated
Rule: p02
When all of the following hold:
- an invoice is overdue and over $5,000
then:
- notify account manager about the invoice

## P03
> money written without $
Rule: p03
When all of the following hold:
- an invoice is overdue
- the invoice total is over 5000
then:
- notify account manager about the invoice

## P04
> misspelt property
Rule: p04
When all of the following hold:
- a customer's credit scor is under 500
then:
- suspend the customer

## P05
> ambiguous definite reference
Rule: p05
When all of the following hold:
- a customer has an order
- the customer has an order
- the order amount is over $100
then:
- notify account manager about the customer

## P06
> reference to something introduced inside a group
Rule: p06
When all of the following hold:
- there is a customer
- any of:
  - the customer has an overdue invoice
  - the customer's credit score is under 500
then:
- notify account manager about the invoice

## P07
> unknown group keyword
Rule: p07
When all of the following hold:
- there is a customer
- either of:
  - the customer is suspended
  - the customer is closed
then:
- notify compliance about the customer

## P08
> else branch
Rule: p08
When all of the following hold:
- a customer's credit score is under 500
then:
- suspend the customer
otherwise:
- notify account manager about the customer

## P09
> wrong indentation of a nested item
Rule: p09
When all of the following hold:
- there is a customer
- any of:
- the customer is suspended
- the customer is closed
then:
- notify compliance about the customer

## P10
> action on the wrong type
Rule: p10
When all of the following hold:
- an invoice is overdue
then:
- suspend the invoice

## P11
> unknown comparison wording
Rule: p11
When all of the following hold:
- an invoice's total is bigger than $5,000
then:
- notify account manager about the invoice

## P12
> ordering comparison on a date
Rule: p12
When all of the following hold:
- an invoice's due date is under 30 days
then:
- notify account manager about the invoice

## P13
> universal quantifier (not supported)
Rule: p13
When all of the following hold:
- there is a customer
- every invoice of the customer is paid
then:
- set the customer status to active

## P14
> arithmetic (not supported)
Rule: p14
When all of the following hold:
- a customer has an invoice
- the invoice total is over the customer credit score plus $100
then:
- suspend the customer

## P15
> undefined term
Rule: p15
When all of the following hold:
- a customer is risky
then:
- suspend the customer

## P16
> condition inside a sequence
Rule: p16
When all of the following hold:
- in order:
  - a transfer is requested
  - the transfer request amount is over $500
  - a logout occurs
  within 5 minutes
then:
- flag the account for review

## P17
> letter reused, and wrong type for a letter
Rule: p17
When all of the following hold:
- a customer A has an order A
- invoice A's total is over $5
then:
- suspend customer A

## P18
> missing then
Rule: p18
When all of the following hold:
- a customer is suspended
- suspend the customer

## P19
MODEL: travel
> role noun used as a type word
Rule: p19
When all of the following hold:
- a flight has a gold passenger A
- passenger A's age is at most 15
then:
- report the flight

## P20
MODEL: travel
> duration taken from a property (not supported)
Rule: p20
When all of the following hold:
- an order's placed is more than the normal delivery time of the order ago
then:
- mark the order as late

## P21
MODEL: travel
> ambiguous relationship (three branch properties)
Rule: p21
When all of the following hold:
- a rental has a branch
- the branch country is "France"
then:
- report the rental

## P22
MODEL: travel
> superlative on a type with two date properties
Rule: p22
When all of the following hold:
- there is a customer
then:
- reject the most recent rental of the customer

## P23
MODEL: travel
> membership list (not supported)
Rule: p23
When all of the following hold:
- a flight's status is one of departed, arrived
then:
- report the flight

## P24
MODEL: travel
> unknown event name in a timeout
Rule: p24
When all of the following hold:
- in order:
  - a withdrawal occurs
  - no log-in within 60 seconds
  for the same account
then:
- alert compliance about the withdrawal

## P25
MODEL: travel
> has + count wording not in the schema
Rule: p25
When all of the following hold:
- a rental has more than 3 drivers
then:
- reject the rental

## P26
> prose instead of a rule
Suspend any customer whose credit score drops below 500.
