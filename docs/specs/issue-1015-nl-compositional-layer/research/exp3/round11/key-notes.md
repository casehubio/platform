# Round 11 key — items whose canonical form may not be accepted

The checker could not be run while the matcher was being changed, so every key item was checked by hand against schema-v2.1.md, the three data models, and the forms the accepted runtime and held-out keys use. The items below use a form no earlier key used, or combine attested forms in a way the schema allows but no key has exercised. Each gives the reason and a fallback canonical form to try if the checker refuses the key form. Items not listed reuse attested forms line by line.

## Likely to need attention

**R08** (billing, event-anchored count)
`… | the number of login failures of the password reset's account in the 10 minutes before the password reset is at least 3`
- The owner of the count is a possessive navigation (`the password reset's account`); every attested count owner is a plain `the <type>`. Billing's default correlation (account) is defined for sequences only, so `of the account` alone would refer to nothing introduced.
- The count noun is the event name in the plural (`login failures`), not the model's event clause (`a login fails`). The schema's own example counts `withdrawals`, an event with no declared clause.
- The schema says `in the <duration> before <anchor>` excludes the anchor's moment but does not say whether a failure exactly 10 minutes before counts; the notation uses ≤ (inclusive at the far end).
- Fallback: `a password reset is requested | the number of login failures of the account of the password reset in the 10 minutes before the password reset is at least 3`.

**R20** (travel, aggregate against aggregate)
`there is a customer | the sum of the return amounts of the customer in the last 30 days is over the sum of the purchase amounts of the customer in the last 30 days`
- `return` is also the first word of Rental's `return branch`; the word lookup may try the property before the event.
- A windowed aggregate as the comparison value is not attested (values may be aggregates per the schema; H26 has an aggregate as subject only).
- No travel default correlation; `of the customer` relies on the events' `customer` property.
- No flat fallback keeps the meaning; if refused, note it as a checker gap rather than rewriting the intent.

**R21** (travel, change plus count)
`a flight becomes cancelled | the flight has at least 10 gold passengers`
- The counted noun is the list property name (`passengers`), not the type word (`customers`), with a state word before it. T09 attests `a flight has a passenger` (singular, no count); H25 attests `the number of passengers of the flight`.
- Fallback: `a flight becomes cancelled | the number of gold passengers of the flight is at least 10`.

**R30** (people, `no other`)
`… | person F's employer is company T | company T has no other employees`
- `no other` must exclude person F, who was introduced by `there is a person F` and linked through `employer`, not through `employees`. Whether the checker counts F as "already mentioned" for Company.employees is untested.
- There is no exact flat fallback (`company T's size is 1` is a recorded head count, not the employees list, so it is not equivalent). Treat a refusal as a checker gap.

## Possibly fine, worth watching

**R04** (billing) `an order's product's name is "Gizmo"` — introduction through a two-hop possessive chain beginning with `an`. Attested introductions are one hop (`an order's amount …`); two hops are attested only with `the` (B20). Fallback: `there is an order | the order's product's name is "Gizmo"`.

**R13** (travel) `a flight's scheduled departure is within the next 2 hours` — `within the next` has not been used by any accepted key (the earlier keys avoided it); the schema lists it for `<date>`, and scheduled departure is a `time`. The schema does not state whether `within the next` is inclusive at its far end; the notation reads it as inclusive at both ends.

**R16** (travel) `the rental's drop-off branch's name is "Central"` — first key to use a property name containing a hyphen; tokenisation of `drop-off` is untested.

**R19** (travel) `the withdrawal's account has had no login in the 30 days before the withdrawal` — the schema example has `the account` as subject; here the subject is a navigation. Fallback: `a withdrawal occurs | the account of the withdrawal has had no login in the 30 days before the withdrawal`.

**R09** (billing) `the invoice's total is over the sum of the payment amounts of the customer` — an unwindowed aggregate as the comparison value; allowed by the schema's value list, not attested in an accepted key.

**R18** (travel) `the flight's scheduled arrival is more than 90 minutes ago` — `more than … ago` attested only on `date` properties; scheduled arrival is a `time`.
