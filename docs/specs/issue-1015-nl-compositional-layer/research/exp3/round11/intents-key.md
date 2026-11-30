# Round 11 intents — answer key

Canonical text in schema v2.1 (exp3/schema-v2.1.md) over the three exp3 models. Pairs with intents-writer-view.md (same ids) and intents-key.tsv (machine form). Not to be shown to anyone working on the matcher. Not yet run through the checker (the matcher was being changed when this set was written); every item was checked by hand. Items whose canonical form may not be accepted are listed in key-notes.md.

Conventions: as in prepass/heldout/intents-key.md.
- `cond` items are condition items; `fact` items are fact statements about named things.
- ` | ` separates canonical flat lines that together form one conjunction (one item). The first line introduces every thing that later lines refer to with `the` or a letter.
- Property access is written in the possessive form.
- Fact items use the round 6 expansion: `there is a <type> X`, `<type> X's name is "<Name>"`, then one line per fact. The people rows of intents-key.tsv hold this expanded canonical form.
- Band (for spread only): 1 = single clause; 2 = two or three clauses on one thing or along one relation; 3 = multi-thing (joins, counts / aggregates, negation or absence, windows, two of a type, changes, events with anchored windows).

Spread: billing 11 (4 / 3 / 4), travel 10 (3 / 4 / 3), people 9 (3 / 3 / 3); total 10 / 10 / 10.

Coverage aimed at parts the earlier 120 used least: billing Account.number, Order.date against now, Product → orders navigation, Payment.date window, the login failure and password reset events with an event-anchored count, an aggregate as a comparison value, the zero count with filter and window together; travel Trip dates, Flight scheduled departure / arrival, Rental drop-off branch and empty drivers list, Ticket via Trip, Sensor / reading, login / withdrawal with an event-anchored absence, purchase and return aggregates, a change clause; people comparisons and negation inside facts, pet age, two-hop navigation (pet → owner → employer), Company employees counted with a state word, `no other`.

Names not used in the earlier sets: Greta, Northwind, Biscuit, Kiwi, Nadia, Shadow, Victor, Brightway, Omar, Pepper, Mochi, Felix, Tyrell. Facts involving a named pet or company: R23, R24, R25, R26, R28, R29, R30 (seven).

## Billing

**R01** · billing · cond · band 1
`an order's date is more than 2 years ago`
Note: strict; unit `years`.

**R02** · billing · cond · band 1
`there is a customer | the customer has no invoices`
Note: one condition; two lines by the T04 / H20 introduction convention.

**R03** · billing · cond · band 1
`an account's number is "CH-0042"`
Note: number is text on Account, so the value is quoted.

**R04** · billing · cond · band 1
`an order's product's name is "Gizmo"`
Note: one clause through navigation; the product's name, not a customer name.

**R05** · billing · cond · band 2
`a product has an order | the product's category is "subscription" | the order's customer is closed`
Note: Product → orders is the list direction (H12 / H13 only aggregated over it).

**R06** · billing · cond · band 2
`an invoice is pending | the invoice's due date is before the invoice's customer's last payment date`
Note: strict; the comparison value is a property reached through the invoice's customer.

**R07** · billing · cond · band 2
`a payment's date is within the last 24 hours | the payment's customer is closed`

**R08** · billing · cond · band 3
`a password reset is requested | the number of login failures of the password reset's account in the 10 minutes before the password reset is at least 3`
Note: event-anchored window; `in the … before` excludes the anchor's own moment. Billing's default correlation (account) applies only to sequences, so the account is reached through the password reset.

**R09** · billing · cond · band 3
`a customer has an overdue invoice | the invoice's total is over the sum of the payment amounts of the customer`
Note: the comparison value is an aggregate over all the customer's payments (no window, no filter).

**R10** · billing · cond · band 3
`an invoice becomes overdue | the invoice's customer is closed`
Note: change clause plus navigation.

**R11** · billing · cond · band 3
`a customer is suspended | the number of payments of the customer with amount over $1,000 in the last 90 days is 0`
Note: negated combination (two conditions on the absent payment) as a zero count with one filter and one window — the only flat form; `has had no payment in 90 days` would drop the amount.

## Travel

**R12** · travel · cond · band 1
`there is a trip | the trip's end date is before the trip's start date`
Note: strict; same two-line convention as H20.

**R13** · travel · cond · band 1
`a flight's scheduled departure is within the next 2 hours`
Note: the notation states both bounds (now ≤ departure ≤ now + 2 hours).

**R14** · travel · cond · band 1
`there is a rental | the rental has no drivers`

**R15** · travel · cond · band 2
`a reading occurs | the reading's value is over the reading's sensor's threshold`
Note: reading has no declared clause, so the general event form.

**R16** · travel · cond · band 2
`a rental is open | the rental's drop-off branch's name is "Central"`
Note: drop-off branch, not pickup or return branch.

**R17** · travel · cond · band 2
`a customer has a trip | the trip has a ticket | the ticket's price is over the customer's balance`
Note: one chain customer → trip → ticket; the value is a property of the start of the chain.

**R18** · travel · cond · band 2
`a flight is departed | the flight's scheduled arrival is more than 90 minutes ago`
Note: departed but not arrived well after its scheduled arrival.

**R19** · travel · cond · band 3
`a withdrawal occurs | the withdrawal's account has had no login in the 30 days before the withdrawal`
Note: event-anchored absence; the schema's own example clause with the account reached through the withdrawal.

**R20** · travel · cond · band 3
`there is a customer | the sum of the return amounts of the customer in the last 30 days is over the sum of the purchase amounts of the customer in the last 30 days`
Note: aggregate against aggregate, both over events correlated by `customer`, both windowed back from now.

**R21** · travel · cond · band 3
`a flight becomes cancelled | the flight has at least 10 gold passengers`
Note: change clause plus a count with a state word before the noun (passengers are customers; `gold` is a customer category).

## People

**R22** · people · fact · band 1
`there is a person G | person G's name is "Greta" | person G's eye colour is not brown`
Note: negated value in a fact; eye colour types Greta.

**R23** · people · fact · band 1
`there is a company N | company N's name is "Northwind" | company N's size is over 1000`
Note: size is only on Company; a comparison, not an equality.

**R24** · people · fact · band 1
`there is a pet B | pet B's name is "Biscuit" | pet B's age is under 1`
Note: age is shared with Person; the writer must type Biscuit as a pet.

**R25** · people · fact · band 2
`there is a pet K | pet K's name is "Kiwi" | pet K's kind is bird | pet K's owner's employer is inactive`
Note: two hops; `inactive` is the company status of the owner's employer, not the owner's.

**R26** · people · fact · band 2
`there is a person N | person N's name is "Nadia" | there is a pet S | pet S's name is "Shadow" | pet S's owner is person N | pet S is black | person N's hair colour is black`
Note: `black` twice, once a pet colour and once a hair colour.

**R27** · people · fact · band 2
`there is a person V | person V's name is "Victor" | person V's height is at least 190 | person V's age is under 25`
Note: height types Victor; both facts are comparisons.

**R28** · people · fact · band 3
`there is a company B | company B's name is "Brightway" | company B has at least 2 inactive employees`
Note: `inactive` is on the employees (Person status), not on Brightway.

**R29** · people · fact · band 3
`there is a person O | person O's name is "Omar" | there is a pet P | pet P's name is "Pepper" | there is a pet M | pet M's name is "Mochi" | pet P's owner is person O | pet M's owner is person O | pet P's age is over pet M's age`
Note: two pets of one owner; Pepper is older. Omar is typed only by being the owner.

**R30** · people · fact · band 3
`there is a person F | person F's name is "Felix" | there is a company T | company T's name is "Tyrell" | person F's employer is company T | company T has no other employees`
Note: Felix is Tyrell's only employee; `no other` excludes the person already mentioned.
