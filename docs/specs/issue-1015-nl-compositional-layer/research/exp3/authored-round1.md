## 1
Rule: suspend customers with a low credit score
When all of the following hold:
- a customer credit score is under 500
then:
- suspend the customer
NOTE: "drops below" implies a change event (score going from above to below 500); the schema only has a state comparison. Also there is no clause form for introducing a customer without a possession verb; I would have liked "a customer exists whose credit score is under 500".

## 2
Rule: tell account manager about large overdue invoices
When all of the following hold:
- an invoice is overdue
- the invoice total is over $5,000
then:
- notify account manager about the invoice

## 3
Rule: escalate customers with many overdue invoices
When all of the following hold:
- a customer has at least 3 overdue invoices
then:
- escalate the customer to legal

## 4
Definition: a customer is high-risk if all of the following hold:
- any of:
  - the customer credit score is under 600
  - all of:
    - the customer has an overdue invoice
    - the invoice total is over $20,000

## 5
Rule: send inactive high-risk customers to collections
When all of the following hold:
- the customer is high-risk
- the customer has had no payment in 60 days
then:
- escalate the customer to collections
NOTE: the schema gives "the customer is <term>" but no way to introduce the customer first when the defined term is the first clause; I would have liked "a customer is high-risk".

## 6
Rule: failed logins followed by a transfer request
When all of the following hold:
- in order:
  - 3 or more times: a login fails for the same account
  - a transfer is requested for the same account
  within 10 minutes
then:
- flag the account for review
NOTE: "successful transfer request" - the schema has no notion of a request succeeding other than a separate "transfer is approved" event; I used "transfer is requested". Also "three failed logins" is rendered as 3 or more; I could not say exactly three without "3 to 3 times".

## 7
Rule: password reset then transfer without logout
When all of the following hold:
- in order:
  - a password reset is requested for the same account
  - a transfer is requested for the same account
  within 5 minutes
  with no logout in between
then:
- flag the account for review

## 8
Rule: report mid-score customers with large pending invoices
When all of the following hold:
- a customer has a pending invoice
- the customer credit score is between 600 and 700
- the invoice total is over $50,000
then:
- notify compliance about the customer

## 9
Rule: suspend active customers with very late invoices
When all of the following hold:
- a customer has an invoice
- the customer status is active
- the invoice due date is more than 120 days ago
then:
- suspend the customer

## 10
Rule: notify about customers with no invoices
When all of the following hold:
- a customer has no invoices
then:
- notify account manager about the customer
NOTE: "the customer has no invoices" is only given with "the"; with nothing earlier to refer to I used "a customer has no invoices".

## 11
Rule: reactivate customers whose invoices are all paid
When all of the following hold:
- a customer has an invoice
- the invoice is paid
- none of:
  - the customer has an overdue invoice
  - the customer has a pending invoice
then:
- set the customer status to active
NOTE: "when an invoice gets paid" is a transition (event), but invoice status changes are not in the Events list; I used the state "the invoice is paid". I would have liked "an invoice becomes paid" and "all other invoices of the customer are paid".

## 12
Definition: a customer is dormant if all of the following hold:
- the customer last payment date is more than 365 days ago
- the customer has no pending invoices
NOTE: "a year" written as 365 days; "has no pending invoices" extends the "no invoices" form with a state word by analogy.

## 13
Rule: escalate dormant customers with overdue invoices
When all of the following hold:
- the customer is dormant
- the customer has an overdue invoice
- the invoice total is at least $100
then:
- escalate the customer to collections

## 14
Rule: login failure or reset followed by approved transfer
When all of the following hold:
- in order:
  - any of:
    - a login fails for the same account
    - a password reset is requested for the same account
  - a transfer is approved for the same account
  within 15 minutes
then:
- flag the account for review

## 15
Rule: one risk signal, notify account manager
When all of the following hold:
- exactly one of:
  - the customer credit score is under 550
  - the customer has an overdue invoice
  - the customer has had no payment in 90 days
then:
- notify account manager about the customer

Rule: two or more risk signals, escalate to collections
When all of the following hold:
- 2 of:
  - the customer credit score is under 550
  - the customer has an overdue invoice
  - the customer has had no payment in 90 days
then:
- escalate the customer to collections
NOTE: the intent is two rules, so two are given. The customer is never introduced (no way to introduce a customer inside a group, and "a customer has an invoice" would wrongly require an invoice).

## 16
Rule: report very large payments
When all of the following hold:
- a payment amount is at least $100,000
then:
- notify compliance about the customer
NOTE: notify only accepts customer, invoice or account as the subject; I would have liked "notify compliance about the payment".

## 17
Definition: a customer is key-account if all of the following hold:
- the total of the customer invoices is over $1,000,000
NOTE: there is no sum/aggregate over a list; I would have liked "the sum of the invoice totals of the customer is over $1,000,000".

## 18
Rule: notify about overdue invoices of key accounts
When all of the following hold:
- the customer is key-account
- the customer has an overdue invoice
then:
- notify account manager about the customer
NOTE: "never suspend" is a prohibition and cannot be written as a rule; it would need "do not suspend the customer" as an action or an exclusion on every suspend rule (e.g. "none of: the customer is key-account"). Only the notify half is expressed.

## 19
Rule: transfer requests then logout within a minute
When all of the following hold:
- in order:
  - 2 to 5 times: a transfer is requested for the same account
  - a logout occurs for the same account
  within 1 minute
then:
- flag the account for review

## 20
Rule: suspend customers with an overdue invoice far above their last payment
When all of the following hold:
- a customer has an overdue invoice
- the invoice total is more than the customer last payment amount
then:
- suspend the customer
NOTE: no "twice" / multiplication, and Customer has no "last payment amount" (only last payment date). I would have liked "the invoice total is more than 2 times the amount of the last payment of the customer". "Largest" is covered by the existential reading (some overdue invoice exceeds the threshold iff the largest does).

## 21
Rule: escalate Acme Holdings overdue invoices
When all of the following hold:
- a customer name is "Acme Holdings"
- the customer has an overdue invoice
then:
- escalate the customer to legal

## 22
Rule: notify about pending invoices due soon
When all of the following hold:
- an invoice is pending
- the invoice due date is within the next 7 days
then:
- notify account manager about the invoice
NOTE: the schema only has past-looking date forms ("within the last <duration>", "more than <duration> ago"); I used a future form that does not exist. I would have liked "<date property> is within the next <duration>".

## 23
Definition: a customer is delinquent if all of the following hold:
- the customer has at least 2 overdue invoices
- the customer has had no payment in 30 days
- none of:
  - the customer credit score is at least 750

## 24
Rule: escalate and suspend delinquent customers
When all of the following hold:
- the customer is delinquent
then:
- escalate the customer to collections
- suspend the customer

## 25
Rule: transfer requested but not approved in time
When all of the following hold:
- in order:
  - a transfer is requested for the same account
  within 24 hours
  with no transfer approved in between
then:
- flag the account for review
NOTE: this needs an absence-of-event-after-a-deadline form (a timeout); "with no ... in between" only sits between two events. I would have liked "a transfer is requested and no transfer is approved for the same account within 24 hours". A one-item "in order" is also unclear.

## 26
Rule: notify on overdue invoices above one thousand
When all of the following hold:
- an invoice total is over $1,000
- the invoice is overdue
then:
- notify account manager about the invoice
NOTE: "do nothing" is the implicit default; the if/otherwise-if is expressed as a single conjunction.

## 27
Rule: possible structuring of payments
When all of the following hold:
- a payment amount is over $9,000
- the payment date is within the last 7 days
- the customer has at least 3 payments
then:
- notify compliance about the customer
NOTE: cannot express "three different days within one week, each over $9,000" (distinct-day grouping and a count over a filtered set of payments). "the customer has at least 3 payments" is not a given form (only invoices). The payment-to-customer link is also unreferenced.

## 28
Rule: suspend lapsed low-score active customers
When all of the following hold:
- a customer status is active
- the customer has had no payment in 180 days
- the customer credit score is under 650
then:
- suspend the customer
NOTE: "neither paid nor has score >= 650" read as both negatives holding.

## 29
Rule: login failures, reset, optional logout, then transfer
When all of the following hold:
- in order:
  - 5 or more times: a login fails for the same account
  - a password reset is requested for the same account
  - optionally: a logout occurs for the same account
  - a transfer is requested for the same account
  within 30 minutes
then:
- flag the account for review

## 30
Rule: escalate high-risk delinquent non-key customers
When all of the following hold:
- the customer is high-risk
- the customer is delinquent
- none of:
  - the customer is key-account
then:
- escalate the customer to legal
