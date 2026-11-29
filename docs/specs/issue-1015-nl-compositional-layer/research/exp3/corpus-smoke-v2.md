# Corpus smoke test: 30 external-corpus examples written as schema v2 rules

SMOKE TEST ONLY. Written by the experimenting agent, who also wrote the schema and the prototype, so acceptance here says nothing about how an independent author would fare. Section ids are corpus ids (external-rule-corpus.md). Each rule transposes the corpus example onto the travel model (model-travel.md) or the billing model; the domain nouns differ from the source, the logical shape is kept. Lines starting with `> ` are comments (the corpus intent, and what was lost). Default model: travel.

## IBM-03
> When a purchase arrives whose customer is Gold and whose cart is worth more than 200, apply a super discount. (cart value -> purchase amount)
Rule: super discount for gold customers
When all of the following hold:
- a purchase occurs
- the customer of the purchase is gold
- the purchase amount is over $200
then:
- give the customer of the purchase a discount of 15

## IBM-04
> Two flights of the same customer, where the second departs after the first arrives but less than an hour later.
Rule: short transit
When all of the following hold:
- a customer has a flight A
- the customer has a flight B
- flight B's scheduled departure is after flight A's scheduled arrival
- flight B's scheduled departure is within 1 hour after flight A's scheduled arrival
then:
- alert customer service about the customer

## IBM-06
> From the Gold passengers boarded on a flight, pick one aged at most 15 and one aged at least 65.
Rule: junior and senior gold passengers
When all of the following hold:
- a flight has a gold passenger A
- the flight has a gold passenger B
- customer A's age is at most 15
- customer B's age is at least 65
then:
- report the flight

## IBM-08
> A purchase that contains at least one item costing more than 10000 is reported once.
Rule: order with an expensive item
When all of the following hold:
- an order has an item
- the item price is over $10,000
then:
- report the order

## IBM-09
> If the customer's coupons add up to at least 150, grant 10% off the next trip.
Rule: coupon total discount
When all of the following hold:
- there is a customer
- the sum of the coupon amounts of the customer is at least $150
then:
- give the customer a discount of 10

## IBM-10
> The average ticket price of a trip lies between 100 and 200.
Rule: mid-priced trip
When all of the following hold:
- there is a trip
- the average ticket price of the trip is between $100 and $200
then:
- report the trip

## IBM-14
> The bank has no customer aged 60 or over. (bank -> flight, customers -> passengers)
Definition: a customer is senior if all of the following hold:
- the customer age is at least 60

Rule: flight without senior passengers
When all of the following hold:
- there is a flight
- the flight has no senior passengers
then:
- report the flight

## IBM-17
> On a purchase, if at least three earlier purchases by the same customer happened in the last seven days, flag it.
Rule: frequent purchaser
When all of the following hold:
- a purchase occurs
- the number of purchases of the customer of the purchase in the last 7 days is at least 3
then:
- report the purchase

## IBM-18
> On a purchase, if the customer's remembered purchases total more than 300, give 10% off and promote the customer to Gold.
Rule: promote big spender
When all of the following hold:
- a purchase occurs
- the sum of the purchase amounts of the customer of the purchase is over $300
then:
- give the customer of the purchase a discount of 10
- set the category of the customer of the purchase to gold

## IBM-22
> One day after a purchase over 1000, act if no further purchase followed it during that day.
Rule: no follow-up purchase
When all of the following hold:
- in order:
  - a purchase A occurs
  - no purchase within 1 day
  for the same customer
- purchase A's amount is over $1,000
then:
- alert customer service about the customer

## IBM-26
> If a flight was rescheduled after its bags were loaded, ask for the bags to be unloaded. (the five-minute evaluation delay is dropped)
Rule: unload bags of rescheduled flight
When all of the following hold:
- in order:
  - a bag is loaded
  - a flight is rescheduled
  for the same flight
then:
- alert operations about the flight

## IBM-27
> A purchase made more than two hours after the flight's departure event is reported.
Rule: purchase long after departure
When all of the following hold:
- a departure occurs
- a purchase occurs
- the customer of the purchase has a flight
- the flight is the flight of the departure
- the purchase is more than 2 hours after the departure
then:
- report the purchase

## IBM-28
> Two trips of the same customer whose periods overlap mean the customer is overbooked.
Rule: overbooked customer
When all of the following hold:
- a customer has a trip A
- the customer has a trip B
- trip A's start date is before trip B's end date
- trip B's start date is before trip A's end date
then:
- alert customer service about the customer

## DRL-03
> Apply the earliest outstanding credit cashflow of an account, then remove it. (cashflow -> new order; the balance arithmetic and the removal are dropped)
Rule: process earliest new order first
When all of the following hold:
- a customer has a new order
then:
- mark the earliest new order of the customer as late

## DRL-16
> A new ticket from a Silver customer is escalated if it is still new after three seconds. (ticket -> order)
Rule: stale new order of silver customer
When all of the following hold:
- a customer is silver
- the customer has a new order
- the order's placed is more than 3 seconds ago
then:
- mark the order as late

## DRL-24
> If more than five gold fish have been bought and no tank, suggest a fish tank.
Definition: an item is a tank if all of the following hold:
- the item name is "fish tank"

Rule: suggest a tank
When all of the following hold:
- there is an order
- the number of items of the order with name equal to "gold fish" is over 5
- the order has no tank items
then:
- alert customer service about the order

## DRL-30
> Raise an alarm for a sensor whose readings have a minimum below 20 and an average above 70.
Rule: erratic sensor
When all of the following hold:
- there is a sensor
- the lowest reading value of the sensor is under 20
- the average reading value of the sensor is over 70
then:
- alert operations about the sensor

## DRL-32
> Raise the priority of a system that has three or more pending alarms. (system -> airport, pending alarms -> cancelled flights)
Rule: airport with many cancellations
When all of the following hold:
- an airport has at least 3 cancelled flights
then:
- alert operations about the airport

## DRL-36
> If a heartbeat is not followed by another heartbeat within ten seconds, sound the alarm. (heartbeat -> reading)
Rule: silent sensor
When all of the following hold:
- in order:
  - a reading occurs
  - no reading within 10 seconds
  for the same sensor
then:
- alert operations about the sensor

## DRL-38
> Sound the alarm when the average sensor temperature over the last ten minutes exceeds the configured threshold.
Rule: hot sensor
When all of the following hold:
- there is a sensor
- the average reading value of the sensor in the last 10 minutes is over the sensor threshold
then:
- alert operations about the sensor

## ESP-04
> Three readings above 50 from the same sensor, uninterrupted by a reading of 50 or below from that sensor, within 90 seconds of the first.
Rule: three high readings
When all of the following hold:
- in order:
  - a reading A occurs
  - a reading B occurs
  - a reading C occurs
  within 90 seconds
  for the same sensor
- reading A's value is over 50
- reading B's value is over 50
- reading C's value is over 50
then:
- alert operations about the sensor
NOTE: "uninterrupted by a reading of 50 or below" cannot be expressed: 'with no <event name> in between' takes no condition. I would have liked: "with no reading of value at most 50 in between".

## ESP-11
> A fraud warning and a withdrawal on the same account within 30 seconds of each other, in either order.
Rule: withdrawal near fraud warning
When all of the following hold:
- a fraud warning occurs
- a withdrawal occurs
- the fraud warning and the withdrawal have the same account
- the withdrawal is within 30 seconds of the fraud warning
then:
- alert compliance about the withdrawal

## ESP-12
> Three trades by three different users in the same currency pair and direction within ten minutes. (trade -> purchase, user -> customer, pair/direction -> amount; the watch list is dropped)
Rule: three matching purchases by different customers
When all of the following hold:
- in order:
  - a purchase A occurs
  - a purchase B occurs
  - a purchase C occurs
  within 10 minutes
- purchase A and purchase B have different customers
- purchase A and purchase C have different customers
- purchase B and purchase C have different customers
- purchase A and purchase B have the same amount
- purchase A and purchase C have the same amount
then:
- report purchase C

## ESP-17
> A withdrawal with no login event for the same account within 60 seconds.
Rule: withdrawal without login
When all of the following hold:
- in order:
  - a withdrawal occurs
  - no login within 60 seconds
  for the same account
then:
- alert compliance about the withdrawal

## FLK-03
MODEL: billing
> Alert on any account with a transaction under $1 immediately followed, within a minute, by one over $500. ("immediately" is dropped)
Rule: small then large transfer
When all of the following hold:
- in order:
  - a transfer request A occurs
  - a transfer request B occurs
  within 1 minute
- transfer request A's amount is under $1
- transfer request B's amount is over $500
then:
- flag the account for review

## SBVR-02
> A rental dropped off at a branch other than its agreed return branch incurs a location penalty.
Rule: location penalty
When all of the following hold:
- a rental is returned
- the drop-off branch of the rental is not the return branch of the rental
then:
- report the rental

## SBVR-06
> A rental must not be open while any of its authorised drivers is barred.
Rule: open rental with barred driver
When all of the following hold:
- a rental is open
- the rental has a barred driver
then:
- reject the rental

## SBVR-10
> Two different rentals of the same renter must not have overlapping rental periods.
Rule: overlapping rentals
When all of the following hold:
- a customer has a rental A
- the customer has a rental B
- rental A's start date is before rental B's end date
- rental B's start date is before rental A's end date
then:
- reject rental B

## RS-05
> Do not ship an order when the ordering customer's account balance exceeds that customer's credit authorisation.
Rule: hold order over credit
When all of the following hold:
- an order is new
- the balance of the customer of the order is over the credit limit of the customer of the order
then:
- reject the order

## CAT-05
> The exclusion is unavailable if another sale that used the exclusion took place within the two years before this sale. (sale -> rental)
Rule: recent other rental
When all of the following hold:
- a customer has a rental
- the customer has another rental
- the other rental's end date is within 2 years before the rental's start date
then:
- reject the rental
