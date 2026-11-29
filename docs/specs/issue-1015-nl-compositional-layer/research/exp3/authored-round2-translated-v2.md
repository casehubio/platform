# Ten rules of authored-round2.md, hand-translated to schema v2 forms

Written by the experimenting agent (who also wrote the prototype), to exercise the new forms. Section ids are the ids in authored-round2.md / intents.md. Model: billing.

## 1
Rule: suspend customers whose credit score drops
When all of the following hold:
- a customer's credit score drops below 500
then:
- suspend the customer

## 11
Definition: an invoice is unpaid if any of the following hold:
- the invoice is pending
- the invoice is overdue

Rule: reactivate customer when all invoices are paid
When all of the following hold:
- a customer has an invoice
- the invoice becomes paid
- the customer has no unpaid invoices
then:
- set the customer status to active

## 20
Rule: suspend customers whose largest overdue invoice dwarfs their last payment
When all of the following hold:
- there is a customer
- the highest overdue invoice total of the customer is over 2 times the amount of the most recent payment of the customer
then:
- suspend the customer

## 27
Rule: report repeated large payments in a week
When all of the following hold:
- a customer has a payment A
- the customer has a payment B
- the customer has a payment C
- payment A's amount is over $9,000
- payment B's amount is over $9,000
- payment C's amount is over $9,000
- payment B is after payment A
- payment C is after payment B
- not: payment B is on the same day as payment A
- not: payment C is on the same day as payment B
- payment C is within 7 days of payment A
then:
- notify compliance about the customer

## 31
Rule: notify compliance about the latest order of a widely ordered product
When all of the following hold:
- there is a product
- the number of distinct customers of the orders of the product is at least 3
then:
- notify compliance about the most recent order of the product

## 32
Rule: flag customers with overdue invoices of identical totals
When all of the following hold:
- a customer has an overdue invoice
- another customer has another overdue invoice
- the invoice total equals the other invoice total
then:
- notify account manager about the customer
- notify account manager about the other customer

## 33
Rule: notify about repeat orders of the same product
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order B is after order A
- order B is within 7 days of order A
then:
- notify account manager about the customer

## 34
Rule: tell compliance about matching payment and invoice
When all of the following hold:
- a customer A has a payment C
- a customer B has an invoice D
- payment C's amount equals invoice D's total
- payment C's date is within 1 day of invoice D's due date
then:
- notify compliance about payment C

## 35
Definition: a product is trending if all of the following hold:
- the number of distinct customers of the orders of the product in the last 30 days is at least 10

## 36
Rule: escalate both suspended customers who ordered the same product
When all of the following hold:
- a customer A is suspended
- a customer B is suspended
- customer A has an order C
- customer B has an order D
- order C and order D have the same product
then:
- escalate customer A to legal
- escalate customer B to legal
