## 1
Rule: suspend customers with low credit score
When all of the following hold:
- a customer's credit score is under 500
then:
- suspend the customer
NOTE: I could not express "drops below" (a change in a numeric property); the rule fires whenever the score is under 500. I would have liked: "the customer's credit score drops below 500".

## 2
Rule: tell account manager about large overdue invoices
When all of the following hold:
- an invoice is overdue
- the invoice total is over $5,000
then:
- notify account manager about the invoice

## 3
Rule: escalate customers with many overdue invoices to legal
When all of the following hold:
- a customer has at least 3 overdue invoices
then:
- escalate the customer to legal

## 4
Definition: a customer is high-risk if any of the following hold:
- the customer's credit score is under 600
- all of:
  - the customer has an overdue invoice
  - the invoice total is over $20,000

## 5
Rule: send inactive high-risk customers to collections
When all of the following hold:
- a customer is high-risk
- the customer has had no payment in 60 days
then:
- escalate the customer to collections

## 6
Rule: flag failed logins followed by a transfer request
When all of the following hold:
- in order:
  - 3 or more times: a login fails
  - a transfer is requested
  within 10 minutes
then:
- flag the account for review
NOTE: "successful transfer request" is ambiguous; I read it as a transfer being requested (not necessarily approved).

## 7
Rule: flag transfer after password reset without logout
When all of the following hold:
- in order:
  - a password reset is requested
  - a transfer is requested
  within 5 minutes
  with no logout in between
then:
- flag the account for review

## 8
Rule: report mid-score customers with large pending invoices
When all of the following hold:
- a customer's credit score is between 600 and 700
- the customer has a pending invoice
- the invoice total is over $50,000
then:
- notify compliance about the customer

## 9
Rule: suspend active customers with long-overdue invoices
When all of the following hold:
- a customer is active
- the customer has an invoice
- the invoice's due date is more than 120 days ago
then:
- suspend the customer

## 10
Rule: notify about customers with no invoices
When all of the following hold:
- there is a customer
- the customer has no invoices
then:
- notify account manager about the customer

## 11
Rule: reactivate customer when all invoices are paid
When all of the following hold:
- a customer has an invoice
- the invoice becomes paid
- the customer has no pending invoices
- the customer has no overdue invoices
then:
- set the customer status to active

## 12
Definition: a customer is dormant if all of the following hold:
- the customer's last payment date is more than 1 year ago
- the customer has no pending invoices

## 13
Rule: escalate dormant customers with overdue invoices
When all of the following hold:
- a customer is dormant
- the customer has an overdue invoice
- the invoice total is at least $100
then:
- escalate the customer to collections

## 14
Rule: flag login failure or password reset followed by approved transfer
When all of the following hold:
- in order:
  - any of:
    - a login fails
    - a password reset is requested
  - a transfer is approved
  within 15 minutes
then:
- flag the account for review

## 15
Rule: notify when exactly one risk signal holds
When all of the following hold:
- there is a customer
- exactly one of:
  - the customer's credit score is under 550
  - the customer has an overdue invoice
  - the customer has had no payment in 90 days
then:
- notify account manager about the customer

Rule: escalate when two or more risk signals hold
When all of the following hold:
- there is a customer
- at least 2 of:
  - the customer's credit score is under 550
  - the customer has an overdue invoice
  - the customer has had no payment in 90 days
then:
- escalate the customer to collections

## 16
Rule: tell compliance about very large payments
When all of the following hold:
- there is a payment
- the payment amount is at least $100,000
then:
- notify compliance about the payment

## 17
Definition: a customer is a key account if all of the following hold:
- the sum of the invoice totals of the customer is over $1,000,000

## 18
Rule: notify account manager about overdue invoices of key accounts
When all of the following hold:
- a customer is a key account
- the customer has an overdue invoice
then:
- notify account manager about the invoice
NOTE: I could not express "never suspend key accounts" because no rule can forbid an action in another rule. I would have liked: "never suspend a customer who is a key account". The only available route is to add "not: the customer is a key account" to every suspending rule.

## 19
Rule: flag transfer requests followed by logout
When all of the following hold:
- in order:
  - 2 to 5 times: a transfer is requested
  - a logout occurs
  within 1 minute
then:
- flag the account for review

## 20
Rule: suspend customers whose largest overdue invoice dwarfs their payment
When all of the following hold:
- there is a customer
- the highest overdue invoice total of the customer is over 2 times the highest payment amount of the customer
then:
- suspend the customer
NOTE: the data model has no "last payment amount" and no way to pick the most recent payment; I used the highest payment amount instead. I would have liked: "the amount of the latest payment of the customer".

## 21
Rule: escalate Acme Holdings overdue
When all of the following hold:
- a customer's name is "Acme Holdings"
- the customer has an overdue invoice
then:
- escalate the customer to legal

## 22
Rule: notify about pending invoices due soon
When all of the following hold:
- an invoice's due date is within the next 7 days
- the invoice is pending
then:
- notify account manager about the invoice

## 23
Definition: a customer is delinquent if all of the following hold:
- the customer has at least 2 overdue invoices
- the customer has had no payment in 30 days
- not: the customer's credit score is at least 750

## 24
Rule: escalate and suspend delinquent customers
When all of the following hold:
- a customer is delinquent
then:
- escalate the customer to collections
- suspend the customer

## 25
Rule: flag unapproved transfer requests
When all of the following hold:
- in order:
  - a transfer is requested
  - no transfer approval within 24 hours
then:
- flag the account for review

## 26
Rule: notify about overdue invoices above one thousand
When all of the following hold:
- an invoice's total is over $1,000
- the invoice is overdue
then:
- notify account manager about the invoice

## 27
Rule: report repeated large payments in a week
When all of the following hold:
- there is a customer
- the customer has a payment A
- the customer has a payment B
- the customer has a payment C
- payment A's amount is over $9,000
- payment B's amount is over $9,000
- payment C's amount is over $9,000
- payment A's date is within the last 7 days
- payment B's date is within the last 7 days
- payment C's date is within the last 7 days
then:
- notify compliance about the customer
NOTE: I could not express "three different days" (the payments must fall on distinct calendar days) nor "within one week of each other"; I approximated with "all within the last 7 days". I would have liked: "payment A's date is on a different day from payment B's date".

## 28
Rule: suspend active customers who are inactive and low score
When all of the following hold:
- a customer is active
- none of:
  - the customer has had a payment in 180 days
  - the customer's credit score is at least 650
then:
- suspend the customer

## 29
Rule: flag login failures, reset, optional logout, then transfer
When all of the following hold:
- in order:
  - 5 or more times: a login fails
  - a password reset is requested
  - optionally: a logout occurs
  - a transfer is requested
  within 30 minutes
then:
- flag the account for review

## 30
Rule: escalate high-risk delinquent non-key customers
When all of the following hold:
- a customer is high-risk
- the customer is delinquent
- not: the customer is a key account
then:
- escalate the customer to legal

## 31
Rule: notify compliance about each customer of a widely ordered product
When all of the following hold:
- there is a product
- the number of distinct customers of the orders of the product is at least 3
- a customer has an order
- the product of the order is the product
then:
- notify compliance about the customer
NOTE: I could not express the first choice (notify compliance about the product's most recent order): the notify action cannot target an order or a product, and there is no way to select the most recent order. I wrote the fallback (each customer). Referring to "the product" in a comparison value, and the rule firing once per customer-order pair, may be outside the schema. I would have liked: "notify compliance about the most recent order of the product".

## 32
Rule: flag customers with overdue invoices of identical totals
When all of the following hold:
- a customer A has an overdue invoice C
- a customer B has an overdue invoice D
- invoice C's total equals invoice D's total
then:
- notify account manager about customer A
- notify account manager about customer B

## 33
Rule: notify about repeat orders of the same product
When all of the following hold:
- a customer has an order A
- the customer has an order B
- the product of order A is the product of order B
- order A's date is within the last 7 days
- order B's date is within the last 7 days
then:
- notify account manager about the customer
NOTE: I could not express "within 7 days of each other" (distance between two dates); I approximated with both orders in the last 7 days. I would have liked: "order A's date is within 7 days of order B's date".

## 34
Rule: tell compliance about matching payment and invoice
When all of the following hold:
- a customer A has a payment C
- a customer B has an invoice D
- payment C's amount equals invoice D's total
then:
- notify compliance about payment C
NOTE: I could not express "the payment was made within a day of the invoice due date". I would have liked: "payment C's date is within 1 day of invoice D's due date".

## 35
Definition: a product is trending if all of the following hold:
- the number of distinct customers of the orders of the product is at least 10
NOTE: definitions are only described for customers; I used the same form for a product. I also could not express "in the last 30 days" for the orders being counted. I would have liked: "the number of distinct customers of the orders of the product within the last 30 days is at least 10".

## 36
Rule: escalate both suspended customers who ordered the same product
When all of the following hold:
- a customer A has an order C
- a customer B has an order D
- the product of order C is the product of order D
- customer A is suspended
- customer B is suspended
then:
- escalate customer A to legal
- escalate customer B to legal
