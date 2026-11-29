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
