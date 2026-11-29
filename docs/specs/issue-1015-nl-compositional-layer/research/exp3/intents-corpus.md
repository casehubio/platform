# Intents

## 1
MODEL: billing
Any invoice for more than 50,000 needs to go in front of compliance.

## 2
MODEL: travel
If a customer has two flights where the second is scheduled to leave after the first is scheduled to land, but less than an hour after, customer service should hear about that customer - the connection is too tight.

## 3
MODEL: billing
If a login fails on an account and no password reset is requested for that account within the next ten minutes, flag the account for review.

## 4
MODEL: travel
For our purposes a minor is any customer under 18.

## 5
MODEL: travel
Report any order that contains at least one item priced above 10,000. One report per order is enough, however many expensive items it has.

## 6
MODEL: billing
By a customer's overdue exposure I mean the combined total of those of their invoices that are overdue. Anyone whose overdue exposure is above 10,000 should be escalated to collections.

## 7
MODEL: travel
If a sensor sends a reading and then nothing else comes from that same sensor in the following ten minutes, alert operations about the sensor.

## 8
MODEL: travel
Reject an order if the balance of the customer who placed it is more than that customer's credit limit.

## 9
MODEL: travel
The same renter mustn't have two rentals whose dates overlap. If someone already has a rental and another of their rentals overlaps its period, reject that other rental.

## 10
MODEL: billing
Five or more failed logins on an account in the space of three minutes should get that account flagged for review.

## 11
MODEL: travel
One airport is reachable from another if there's a flight from the one to the other, or a flight from it to some airport from which the other is in turn reachable - through any number of stops. Report every airport reachable from the airport with code LHR.

## 12
MODEL: travel
A customer with an order totalling more than 200 gets a discount of 15; otherwise the discount is 5.

## 13
MODEL: billing
A payment is a suspected duplicate when the same customer has another payment for the same amount on the same date.

## 14
MODEL: travel
For a flight that has departed: when its scheduled arrival time comes round and still no arrival has been recorded for it, alert operations about the flight.

## 15
MODEL: billing
If a customer's credit score is 300 or more but still under 500, hand them over to their account manager.

## 16
MODEL: travel
When a flight's gold passengers include both a child of 15 or under and someone aged 65 or over, alert customer service about the flight.

## 17
MODEL: billing
A transfer that is approved within ten seconds of being requested on the same account looks automated; notify compliance about the account.

## 18
MODEL: travel
Alert operations about a sensor when the lowest of its readings is under 20 while the average of its readings is over 70.

## 19
MODEL: travel
When a rental's car is dropped off at a branch other than the one it was meant to be returned to, report the rental.

## 20
MODEL: billing
Once an invoice's due date has passed and its customer has never made a payment for that invoice's total, the invoice's status should be set to overdue.

## 21
MODEL: billing
Only when every single one of a customer's invoices is paid should that customer's status be set to active.

## 22
MODEL: travel
Report every item priced above 10,000 that appears in an order - if an order has three such items I want three reports.

## 23
MODEL: travel
Compliance should be alerted when a withdrawal from an account is followed, within ten minutes, by another withdrawal from that same account that is at least twice the size of the first.

## 24
MODEL: travel
Let's say a sensor is running hot when any one of its readings has a value above that sensor's own threshold.

## 25
MODEL: billing
A customer who is suspended but doesn't have a single overdue invoice shouldn't be suspended - set their status back to active.

## 26
MODEL: travel
When a customer makes a purchase while they're away on one of their trips - on or after the trip's start date and on or before its end date - report the purchase.

## 27
MODEL: billing
Three transfer requests in a row on one account, all for exactly the same amount (whatever that amount is), should get the account flagged for review.

## 28
MODEL: travel
No rental is supposed to run for more than 90 days from its start date to its end date - report any that does.

## 29
MODEL: travel
Each time a customer makes a purchase, check what all of their purchases add up to. Once that's over 300, give the customer a discount of 10 and move them up to the gold category.

## 30
MODEL: billing
If a transfer is approved on an account after a password reset was requested, and there was no logout on that account in between, flag the account.

## 31
MODEL: travel
For a cancelled flight, the replacement flight is the earliest scheduled flight with the same origin and destination whose scheduled departure is later than the cancelled flight's.

## 32
MODEL: billing
Flag an account when, in the last ten minutes, it has had exactly ten transfer requests of which at least four were for more than 1,000.

## 33
MODEL: travel
Alert compliance about any withdrawal that is for more than the balance of the account it's drawn from.

## 34
MODEL: travel
Whenever a customer makes a purchase and they've already made at least three other purchases in the previous seven days, alert compliance about that customer.

## 35
MODEL: billing
A customer is in good standing if they're active and their credit score is not below 600.

## 36
MODEL: travel
If a flight gets rescheduled after a bag has already been loaded onto it, alert operations about the flight so the bags can come off.

## 37
MODEL: billing
Add up the amounts of a customer's orders for products in the 'hardware' category; if that comes to more than 10,000, escalate the customer to their account manager.

## 38
MODEL: travel
Alert compliance if, inside ten minutes, there are three withdrawals from three different accounts that all belong to the same customer.

## 39
MODEL: billing
We sometimes have customers with no last payment date on file at all. When that's the case, let the account manager know about the customer rather than just skipping them.

## 40
MODEL: travel
After a bag is loaded onto a flight, alert operations in either of two cases: the flight still hasn't departed an hour later, or it does depart but only 30 minutes or more after the bag was loaded.

## 41
MODEL: travel
A flight has room if its capacity is greater than the number of passengers already on it.

## 42
MODEL: billing
Suspend any customer who has an invoice that is overdue or is for more than 100,000.

## 43
MODEL: travel
Gold customers get a discount of 10. That doesn't apply to gold customers whose balance is over their credit limit - except that those aged 65 or over get the discount regardless.

## 44
MODEL: billing
Flag any account where a transfer request for less than 1 is followed straight away - within a minute - by a transfer request for more than 500.

## 45
MODEL: travel
Customer service should be alerted about a customer when they make a return in the same calendar week as one of their purchases.

## 46
MODEL: travel
If an order contains more than five items named 'Phone Charger' and not a single item named 'Travel Adapter', alert customer service about the order.

## 47
MODEL: billing
Tell the account manager about any customer for whom there are no orders at all.

## 48
MODEL: travel
If a sensor reports a value above its threshold and for the next five minutes it never reports one at or below the threshold, alert operations about that sensor.

## 49
MODEL: travel
Two airports are connected when there's a flight from one to the other, in either direction.

## 50
MODEL: billing
Flag the account and notify compliance when a failed login is followed by a password reset request and then by a transfer request, all on the same account and all within an hour of the failed login.

## 51
MODEL: travel
Orders worth more than 500 should be reported.

## 52
MODEL: travel
When the average value of a sensor's readings over the last ten minutes goes above that sensor's threshold, alert operations.

## 53
MODEL: billing
For each customer with pending invoices, notify the account manager about the one that falls due first - only that one, not the rest.

## 54
MODEL: travel
For each of a customer's trips, take the total of the purchases they made between the trip's start and end and divide it by the number of days the trip lasts. If that daily figure is more than 1,000, alert customer service about the customer.

## 55
MODEL: travel
Report any purchase a customer makes more than two hours after one of their flights has departed.

## 56
MODEL: billing
Define a customer's overdue count as how many of their invoices are overdue; suspend customers whose overdue count is three or more.

## 57
MODEL: billing
When a transfer is approved on an account, pair it with the request that came before it on that account with no other request in between. If the approved amount is higher than that request's amount, flag the account.

## 58
MODEL: travel
A rental must not be open while any of its drivers is barred; reject a rental in that position.

## 59
MODEL: travel
As long as there is at least one cancelled flight, operations should be alerted about cancellations - just the one alert, not one for every cancelled flight.

## 60
MODEL: travel
A withdrawal from an account that hasn't had a login in the 60 seconds before it should be reported.

## 61
MODEL: billing
Call an order a repeat order if the same customer placed another order for the same product during the 30 days before it.

## 62
MODEL: travel
We want operations alerted when a sensor gives three readings in a row above its threshold - no reading at or below the threshold in between - with all three arriving within 90 seconds of the first.

## 63
MODEL: travel
Once a sensor has sent a reading, if it then goes quiet, alert operations after ten minutes and keep alerting every ten minutes for as long as no new reading arrives from that sensor.

## 64
MODEL: travel
If a fraud warning and a withdrawal turn up on the same account within 30 seconds of each other - whichever comes first - alert compliance about the account.

## 65
MODEL: billing
Once a transfer has been requested, there should be an approval on that account for at least the amount requested within 24 hours. If there isn't, notify the account manager about the account.

## 66
MODEL: travel
An order that still hasn't been delivered five days after it was placed should be marked as late.

# KEY — not for authors

Tags: join = join across different types; same-type = two or more entities/events of one type; date/window = date-to-date comparison or time window; sequence/timeout = ordered events or absence within a period; aggregate = count/sum/min/max/avg; definition = defines a term; simple = single-entity control; expect-unsupported = a clean decline is the correct answer.

| n | corpus id | model | tags | a correct rule must capture |
|---|---|---|---|---|
| 1 | IBM-01 | billing | simple | Invoice with total > 50,000; notify compliance about that invoice; once per invoice. No join. |
| 2 | IBM-04 | travel | join, same-type, date/window | Two flights of the SAME customer (both from that customer's flights); flight2.scheduled departure > flight1.scheduled arrival AND < flight1.scheduled arrival + 1 hour; the ordering makes them distinct and breaks symmetry; alert customer service about the customer, once per such ordered pair. |
| 3 | DRL-35 | billing | join, sequence/timeout, date/window | Trigger: login failure event; absence of a password reset event on the same account in the 10 minutes after it; flag that account; once per unanswered login failure. |
| 4 | DRL-05 | travel | definition, simple | Definition (no action): a Customer is a minor iff age < 18; must hold only while true, i.e. a derived term, not a one-off action. |
| 5 | IBM-08 | travel | join, existence | Order for which there EXISTS an item in its items with price > 10,000; report the order; exactly once per order (must not fire per item). |
| 6 | OPA-08 | billing | join, aggregate, definition | Definition: per Customer, sum of total over that customer's invoices with status overdue (filtered sum). Rule: that sum > 10,000 -> escalate the customer to collections; once per customer. |
| 7 | DRL-36 | travel | same-type, sequence/timeout, date/window | Trigger: a reading event; absence of ANOTHER reading (not the trigger itself) from the same sensor in the 10 minutes after; alert operations about the sensor; once per reading that goes unanswered. |
| 8 | RS-05 | travel | join | Order -> its customer; customer.balance > customer.credit limit (both properties of the SAME customer, the one on the order); reject the order; once per order. |
| 9 | SBVR-10 | travel | join, same-type, date/window | Two DISTINCT rentals with the same renter; periods overlap (r1.start date <= r2.end date and r2.start date <= r1.end date); reject (one of) the rentals. Must state distinctness; firing for both members of the pair is tolerable, firing a rental against itself is wrong. |
| 10 | ESP-09 | billing | aggregate, date/window | Count of login failure events on the same account within a 3-minute window >= 5; flag that account. Per account, not across accounts. |
| 11 | DRL-01 | travel | expect-unsupported, recursion, same-type, definition | EXPECT DECLINE. Needs a recursive (transitive-closure) definition over Flight origin/destination. A one-hop or fixed two-hop rule is NOT correct. Correct answer: decline cleanly, optionally offering the direct-flight case as a stated partial. |
| 12 | IBM-02 | travel | join, else | Order -> its customer; if order.total > 200 give that customer a discount of 15, otherwise give a discount of 5. Must capture the otherwise branch (both outcomes), not only the positive one. |
| 13 | OPA-07 | billing | same-type, date/window, definition | Definition (no action): Payment P is a suspected duplicate iff there exists a DIFFERENT Payment Q with the same customer, Q.amount = P.amount and Q.date = P.date. Distinctness is essential (otherwise every payment matches itself). |
| 14 | IBM-24 | travel | join, sequence/timeout, date/window | Trigger: departure event for a flight; at that flight's scheduled arrival (a time taken from the Flight entity, not a fixed delay), no arrival event for the same flight; alert operations about the flight; once per departure. |
| 15 | DRL-25 | billing | simple | Customer with credit score >= 300 AND < 500 (lower bound inclusive, upper exclusive); escalate the customer to account manager; once per customer. |
| 16 | IBM-06 | travel | join, same-type | Flight with two passengers (both in that flight's passengers, both category gold): one with age <= 15 and one with age >= 65; alert customer service about the flight. Two separate customers must be introduced; preferably once per flight (per junior/senior pair tolerable). |
| 17 | DRL-39 | billing | join, sequence/timeout, date/window | Transfer request event followed by a transfer approval event on the same account, approval at most 10 seconds after the request; notify compliance about the account; once per request/approval pair. |
| 18 | DRL-30 | travel | join, aggregate | Per Sensor: min(value) over its readings < 20 AND average(value) over the same readings > 70; alert operations about the sensor. Two aggregates over the same set, both per sensor. |
| 19 | SBVR-02 | travel | join, same-type | Rental whose drop-off branch is not the same Branch as its return branch (two Branch roles of ONE rental; no second rental); report the rental; once per rental. |
| 20 | LE-05 | billing | join, sequence/timeout, date/window, absence | Invoice whose due date is before now; NO Payment by the invoice's customer with amount = invoice.total (on any date); set that invoice's status to overdue; once per invoice. Join Invoice-Payment via the same customer plus amount equality. |
| 21 | OPA-02 | billing | expect-unsupported, universal, join | EXPECT DECLINE (universal quantification): for ALL invoices of the customer, status = paid -> set customer status to active. Acceptable alternative only if the language genuinely supports it: 'no invoice of the customer that is not paid' (double negation), with the empty-invoice case acknowledged. An 'at least one paid invoice' rule is WRONG. |
| 22 | IBM-07 | travel | join | Each Item belonging to an Order with item.price > 10,000; report the item; fires once PER matching item (contrast with the once-per-order variant). |
| 23 | SID-01 | travel | same-type, sequence/timeout, date/window | Two withdrawal events on the same account, second after the first and within 10 minutes; second.amount >= 2 x first.amount (simple multiple; corpus original used +5); alert compliance; once per such ordered pair. |
| 24 | OPA-06 | travel | join, existence, definition | Definition (no action): Sensor is running hot iff there EXISTS a reading of that sensor with reading.value > sensor.threshold (child value compared with the parent's property). |
| 25 | DRL-08 | billing | join, absence | Customer with status suspended AND no invoice of that customer with status overdue; set the customer's status to active; once per customer. |
| 26 | DRL-06 | travel | join, date/window | Purchase event; a Trip of the SAME customer with trip.start date <= purchase time <= trip.end date (inclusive both ends); report the purchase. Three things joined: purchase, customer, trip. |
| 27 | ESP-13 | billing | same-type, sequence/timeout | Three consecutive transfer request events on the same account (no other transfer request on that account in between) whose amounts are all equal to each other, the value being unconstrained; flag the account. Three same-type events must be distinguished. |
| 28 | SBVR-04 | travel | simple, date/window | Rental with end date more than 90 days after start date (date-to-date difference within one entity); report the rental; once per rental. |
| 29 | IBM-18 | travel | join, aggregate | Trigger: purchase event; sum of amount over purchase events of the same customer (including the trigger) > 300; TWO actions: give that customer a discount of 10 and set the customer's category to gold. |
| 30 | SID-04 | billing | join, sequence/timeout, absence | Password reset event, later a transfer approval event on the same account, with NO logout event on that account between the two; flag the account. Three event types, all correlated by account. |
| 31 | DMN-05 | travel | join, same-type, date/window, definition | Definition relating two flights: original has status cancelled; candidate has status scheduled, same origin, same destination, candidate.scheduled departure > original.scheduled departure; superlative: no OTHER such candidate departs earlier. Must name both flights and capture 'earliest'. |
| 32 | ESP-10 | billing | expect-unsupported, n-of-which-m, aggregate, date/window | EXPECT DECLINE (partitive 'N of which M'): two counts over the same 10-minute window and account, total = 10 and count with amount > 1,000 >= 4. Acceptable only if both counts are genuinely expressed over the same window; a single-count rule is WRONG. |
| 33 | DRL-37 | travel | join | Withdrawal event joined to its Account; withdrawal.amount > account.balance; alert compliance about the withdrawal (or account); once per withdrawal. |
| 34 | IBM-17 | travel | same-type, aggregate, date/window | Trigger: purchase event; count of OTHER purchase events by the same customer in the 7 days before it >= 3 (trigger excluded); alert compliance about the customer; evaluated on every purchase. |
| 35 | OPA-01 | billing | definition, simple | Definition (no action): Customer is in good standing iff status = active AND credit score >= 600 (negated comparison). Single entity. |
| 36 | IBM-26 | travel | join, sequence/timeout, date/window | Rescheduling event and bag loading event for the SAME flight, with rescheduling time after bag loading time; alert operations about the flight; ideally once per rescheduling (not once per bag). |
| 37 | DRL-13 | billing | join, aggregate | Per Customer: sum of Order.amount over orders whose customer is that customer AND whose product.category = 'hardware' > 10,000; escalate the customer to account manager. Customer has no orders list, so the join is on Order.customer; three types (Customer, Order, Product). |
| 38 | ESP-12 | travel | join, same-type, sequence/timeout, date/window | Three withdrawal events within 10 minutes (measured from the first); their three accounts pairwise DIFFERENT; the customer of all three accounts the SAME; alert compliance (about the customer). Pairwise distinctness of three is required, not just first vs second. |
| 39 | IBM-16 | billing | simple, null-check | Customer whose last payment date is missing/undefined; notify account manager about the customer; once per customer. A test on absent value, not on a list being empty. |
| 40 | ESP-16 | travel | join, sequence/timeout, date/window | Trigger: bag loading event; EITHER no departure event for the same flight within 1 hour after it, OR a departure for the same flight arriving >= 30 minutes (and within the hour) after it; alert operations about the flight. Disjunction of a timeout and a late arrival, both correlated on flight. |
| 41 | DMN-04 | travel | join, aggregate, definition | Definition (no action): Flight has room iff flight.capacity > count of that flight's passengers. Count compared with a property of the parent. |
| 42 | DRL-33 | billing | join, existence | Customer for whom there EXISTS an invoice with (status = overdue OR total > 100,000) - the OR is inside the one invoice; suspend the customer; once per customer, not per invoice. |
| 43 | DRL-20 | travel | expect-unsupported, priority/override | EXPECT DECLINE of the override mechanism (rule defeating a rule defeating a rule). Acceptable alternative: ONE flattened rule - category gold AND (balance <= credit limit OR age >= 65) -> give discount of 10 - if stated as a flattening. Inventing 'unless/overrides' syntax or emitting only the first sentence is WRONG. |
| 44 | FLK-03 | billing | same-type, sequence/timeout, date/window | Two transfer request events on the same account: first amount < 1, second amount > 500, second after first and within 1 minute, ideally with no other transfer request on the account between them (immediately followed); flag the account. |
| 45 | IBM-05 | travel | join, date/window | Trigger: return event; a purchase event by the SAME customer falling in the same calendar week as the return (calendar-unit sameness, not 'within 7 days'); alert customer service about the customer. |
| 46 | DRL-24 | travel | join, same-type, aggregate, absence | Per Order: count of its items with name 'Phone Charger' > 5 AND no item of the same order with name 'Travel Adapter'; alert customer service about the order; once per order. |
| 47 | DRL-14 | billing | join, absence | Customer such that NO Order has that customer as its customer (Customer has no orders list - must join on Order.customer); notify account manager about the customer; once per customer. |
| 48 | ESP-19 | travel | join, same-type, sequence/timeout, date/window | Trigger: reading with value > its sensor's threshold; absence, in the following 5 minutes, of a reading from the same sensor with value <= threshold (further high readings do not cancel); alert operations about the sensor. |
| 49 | DRL-21 | travel | join, same-type, definition | Definition (no action) over two Airports A and B: exists a Flight with origin A and destination B, OR origin B and destination A. Both directions must be covered; two airports must be named apart. |
| 50 | ESP-03 | billing | join, sequence/timeout, date/window | Login failure -> password reset -> transfer request, in that order, all on the same account, the last within 1 hour of the login failure; TWO actions: flag the account and notify compliance about it. |
| 51 | RS-01 | travel | simple | Order with total > 500; report the order; once per order. No join. |
| 52 | DRL-38 | travel | join, aggregate, date/window | Per Sensor: average of value over that sensor's reading events in the last 10 minutes > sensor.threshold; alert operations (about the sensor). Windowed aggregate compared with a property of the related entity. |
| 53 | DRL-03 | billing | join, same-type, date/window, absence | Invoice with status pending such that NO OTHER pending invoice of the same customer has an earlier due date (superlative = same-type absence); notify account manager about that invoice; once per customer (ties aside). |
| 54 | IBM-30 | travel | expect-unsupported, arithmetic, aggregate, date/window, join | EXPECT DECLINE (arithmetic: filtered sum divided by a date difference in days). Correct: decline, or state precisely which part cannot be expressed. A rule that silently compares the plain sum with 1,000 is WRONG. |
| 55 | IBM-27 | travel | join, sequence/timeout, date/window | Purchase event by a customer; a departure event for a Flight that the same customer is on (customer's flights / flight's passengers); purchase time > departure time + 2 hours; report the purchase. Four things linked: purchase, customer, flight, departure. |
| 56 | OPA-09 | billing | join, aggregate, definition | Definition: per Customer, count of that customer's invoices with status overdue. Rule: count >= 3 -> suspend the customer; once per customer. |
| 57 | ESP-08 | billing | join, same-type, sequence/timeout, absence | Transfer request then transfer approval on the same account with NO other transfer request on that account between them (i.e. the most recent request); approval.amount > request.amount; flag the account; once per approval. |
| 58 | SBVR-06 | travel | join, existence | Rental with status open for which there EXISTS a driver in its drivers with barred = yes; reject the rental; once per rental (not per barred driver). |
| 59 | DRL-09 | travel | simple, existence | EXISTS a Flight with status cancelled; alert operations exactly once regardless of how many cancelled flights there are (must not bind and fire per flight). |
| 60 | ESP-17 | travel | join, sequence/timeout, date/window, absence | Trigger: withdrawal event; absence of a login event on the same account in the 60 seconds BEFORE the withdrawal (backward-looking window); report the withdrawal; once per withdrawal. |
| 61 | CAT-05 | billing | same-type, date/window, definition | Definition (no action): Order O is a repeat order iff there exists a DIFFERENT Order P with the same customer and the same product, with P.date before O.date and no more than 30 days before. Distinctness plus date arithmetic between two same-type entities. |
| 62 | ESP-04 | travel | join, same-type, sequence/timeout, date/window | Three reading events from the same sensor, each with value > that sensor's threshold, in order, with no reading from that sensor with value <= threshold between consecutive ones, the third within 90 seconds of the FIRST; alert operations about the sensor. |
| 63 | ESP-15 | travel | expect-unsupported, periodic re-arming, same-type, sequence/timeout | EXPECT DECLINE of the repeating part (periodic re-arming absence). Acceptable partial, if stated as partial: a single alert when no other reading from the same sensor follows within 10 minutes. Inventing 'every 10 minutes while' syntax is WRONG. |
| 64 | ESP-11 | travel | join, date/window | A fraud warning event and a withdrawal event on the same account whose times differ by at most 30 seconds, in EITHER order (not a one-directional sequence); alert compliance about the account. |
| 65 | SID-05 | billing | join, sequence/timeout, date/window | Trigger: transfer request; absence, within 24 hours after it, of a transfer approval on the same account with approval.amount >= request.amount (the awaited event is constrained by a value from the trigger); notify account manager about the account; once per request. |
| 66 | IBM-25 | travel | sequence/timeout, date/window | Order with placed more than 5 days ago AND status not delivered; mark the order as late; once per order. Timeout measured from an entity's time property, not from an event. |
