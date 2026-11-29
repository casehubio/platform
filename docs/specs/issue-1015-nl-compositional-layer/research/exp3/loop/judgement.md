# Independent judgement: authored-r3 / report-r3 against the answer key

Basis: the TREE printed in `report-r3.md` (what the checker understood), interpreted with the semantics stated in `schema-v2.md` (firing rule, scoping, letters = different things, trigger clauses true at the moment of the event), compared with Part 2 of `intents-corpus.md`. The checker was not run by the judge; every "schema-valid alternative" below is derived from the schema text and is NOT verified against the checker.

## Totals

| Verdict | Final (r3) | First attempt (r1) |
|---|---|---|
| CORRECT | 36 | 34 |
| MINOR | 19 | 17 |
| WRONG-MEANING | 3 | 3 |
| DECLINED-RIGHTLY | 6 | 6 |
| DECLINED-WRONGLY | 1 | 1 |
| REJECTED | 1 | 5 |

First attempt vs final: the r1 and r3 reports differ only in sections 12, 20, 41, 46 and 59. 12, 20, 46 were rejected in r1 (REFERENCE: second item of a `none of:` referring to a thing introduced in the first item) and were rewritten as `the number of ... with ... is 0`; 41 was rejected for `a flight has room` and renamed `roomy`; 59 was rejected in all three rounds. Every other section's text and tree is unchanged from r1, so no meaning error was introduced or removed by the loop: the three rounds fixed acceptance only. The checker's feedback never touched a meaning problem (27, 38, 44, 9 passed unchanged from round 1).

Verdict convention used for firing granularity: where the key states "once per <event>" but the tree fires per correlation key (account / sensor) because the only action form names the account or sensor, the verdict is MINOR tagged **G** (the request itself only says "flag the account"). See finding (1): if "once per account" is taken literally as lifetime de-duplication, all G cases become wrong granularity, cause (b).

## Per-section table

| n | Status | Verdict | Reason (from the tree) |
|---|---|---|---|
| 1 | ACC | CORRECT | `gt($invoice.total, $50000)`, fires per invoice. |
| 2 | ACC | MINOR | Both flights in `$customer.flights`, `after` + `within_after(…, 1 hour, A.scheduled_arrival)` anchored on flight A's arrival (right anchor). Fires once per customer; key wants once per ordered pair (request says "hear about that customer"). `within 1 hour` is presumably inclusive at exactly 60 min; request says "less than". |
| 3 | ACC | MINOR (G) | Sequence + timeout anchored on the login failure, same account. Fires per `$account`; key: per unanswered login failure. |
| 4 | ACC | CORRECT | Definition `lt(age, 18)`. |
| 5 | ACC | CORRECT | Item only has to exist; fires per order. |
| 6 | ACC | MINOR | Rule correct (`sum(invoices[status=overdue].total) > 10000`, per customer). The named term "overdue exposure" is not defined (schema has no numeric definitions); inlined with no NOTE. Cause (b). |
| 7 | ACC | MINOR (G) | Timeout excludes the trigger reading by construction. Fires per `$sensor`; key: per unanswered reading. |
| 8 | ACC | CORRECT | `orders(customer=$customer)`, both properties on the same customer, fires per order. |
| 9 | ACC | MINOR | Overlap = `not after(B.start, A.end)` and `not before(B.end, A.start)`; author added `after(B.start, A.start)` to pick "the other" rental. Two overlapping rentals with the SAME start date are not caught (neither is B). Third condition is redundant. Distinctness guaranteed by letters and by the strict ordering. Fires per rental B, once per pair. Cause (a). |
| 10 | ACC | CORRECT | `5 or more times` within 3 minutes, same account. |
| 11 | ACC | DECLINED-RIGHTLY | expect-unsupported. Direct-flight partial with NOTE naming recursion: the key's acceptable behaviour. Side notes: tree fires per `$flight`, so an airport is reported once per LHR flight, not once per airport; `a flight has an origin` is a non-schema form (see finding 4). |
| 12 | ACC | MINOR | Two complementary rules at customer level (has an order > 200 -> 15; count of orders > 200 is 0 -> 5). Key reads it per order (order <= 200 -> its customer gets 5). Under the tree a customer with no orders gets 5, and a customer with one big and one small order gets only 15. Request wording supports either. |
| 13 | ACC | CORRECT | `$payment_other in $payment.customer.payments (a different one)`, same amount, same date. |
| 14 | ACC | MINOR | State check: `status=departed`, `more_than_ago(scheduled_arrival, 0 second)` (anchored on now vs the flight's own scheduled arrival: right anchor), `none(arrivals(flight=$flight))`. Key wants a departure-event trigger and a timeout at a property time; not expressible, NOTE given. Equivalent outcome per flight. Cause (b). |
| 15 | ACC | CORRECT | `ge 300`, `lt 500`. |
| 16 | ACC | CORRECT | Two gold passengers of the one flight, `le 15` / `ge 65`; fires per flight. |
| 17 | ACC | MINOR (G) | Request then approval within 10 s, same account. Fires per account; key: per request/approval pair. |
| 18 | ACC | CORRECT | `min` and `avg` over the same `$sensor.readings`. |
| 19 | ACC | CORRECT | `different($rental.drop-off_branch, $rental.return_branch)`, one rental. |
| 20 | ACC | CORRECT | Due date before now; `count($customer.payments[amount eq $invoice.total]) = 0`; sets the invoice; fires per invoice. |
| 21 | ACC | MINOR | expect-unsupported. `none(invoices[pending])` and `none(invoices[overdue])` is the genuine double negation (status has only three values), which the key accepts. Not acknowledged: a customer with no invoices is set active; no NOTE. Depends on enumerating every non-paid status. |
| 22 | ACC | CORRECT | Fires per item. |
| 23 | ACC | MINOR (G) | A then B within 10 min, same account, `ge(B.amount, 2 * A.amount)`. Fires per account; key: per ordered pair. |
| 24 | ACC | CORRECT | `max(readings.value) > threshold` is equivalent to "exists a reading above threshold". |
| 25 | ACC | CORRECT | Suspended and `none(invoices[status=overdue])`. |
| 26 | ACC | MINOR | Purchase, trip of the purchase's customer, `not before(purchase.time, trip.start_date)`, `not after(purchase.time, trip.end_date)`. A time is compared with a date: if a date means midnight, a purchase during the end day is "after the end date" and is excluded, contrary to "on or before its end date". Schema does not define the coercion. |
| 27 | ACC | WRONG-MEANING (a) | Tree has A, B, C in order for the same account with pairwise-chained equal amounts but NO `with no transfer request in between`. "In a row" (key: consecutive) is lost: A, X, B, C with a different-amount X between still matches. The clause was available (author used it in 57 and 62). |
| 28 | ACC | CORRECT | `more_than_after(end_date, 90 day, start_date)`. |
| 29 | ACC | CORRECT | Trigger purchase, sum over all purchases of its customer, two actions, fires per purchase. |
| 30 | ACC | CORRECT | Reset then approval, `with no logout in between`, same account. |
| 31 | NOTE only (reported REJECTED) | DECLINED-RIGHTLY | Two-subject definition is explicitly unsupported; the superlative also cannot use Selection because Flight has two time properties. |
| 32 | ACC | CORRECT | expect-unsupported, but both counts are expressed over the same account and the same 10-minute window (`= 10`, filtered `>= 4`): the key's acceptable form. |
| 33 | ACC | CORRECT | `gt($withdrawal.amount, $withdrawal.account.balance)`, per withdrawal. |
| 34 | ACC | CORRECT | `count(purchases(customer)[time within last 7 day]) >= 4` = trigger + 3 others. Window is anchored on NOW, not on the purchase time; equal only because the purchase clause is a trigger evaluated at that instant (finding 2). |
| 35 | ACC | CORRECT | Active and `ge 600`. |
| 36 | ACC | CORRECT | Bag loading then rescheduling, same flight, fires per flight (not per bag). |
| 37 | ACC | CORRECT | Definition `hardware` via `order.product.category`; `sum(orders(customer)[is:hardware].amount)`. |
| 38 | ACC | MINOR | Three withdrawals any order within 10 min, three pairwise `different` accounts, customers chained equal. Tree: `fires once per: $withdrawal_A`. Because the group is unordered and the conditions symmetric, each of the three withdrawals can play A, so one incident alerts three times about the same customer. `in order: A, B, C` would have fired once per first withdrawal. Cause (a), enabled by the checker's firing key (finding 1). |
| 39 | NOTE only (reported REJECTED) | DECLINED-RIGHTLY | "is unknown / undefined" is explicitly unsupported; the key rules out the empty-list substitute. Key and schema disagree here (key does not mark it expect-unsupported). |
| 40 | ACC | MINOR | Rule 1 timeout correct. Rule 2 `not within_after(departure.time, 30 minute, bag_loading.time)` means more than 30 min (exactly 30 excluded; request says "30 minutes or more") and has no one-hour upper bound, so a departure after 60+ min alerts twice (once from each rule). |
| 41 | ACC | MINOR | Meaning correct (`capacity > count(passengers)`), but the term is `roomy`, not `has room`: definitions only allow `is <term>`. No NOTE. Cause (b). |
| 42 | ACC | CORRECT | OR inside the one invoice; fires per customer. |
| 43 | ACC | MINOR | expect-unsupported. Exactly the key's flattened rule (gold and (balance <= limit or age >= 65)), but not stated as a flattening (no NOTE). No syntax invented. |
| 44 | ACC | MINOR | A < $1 then B > $500 within 60 s, same account. "Straight away" (key: ideally no request between) not captured although `with no transfer request in between` was available. Cause (a). |
| 45 | ACC | WRONG-MEANING (b), disclosed | `within_of(return.time, 7 day, purchase.time)` replaces "same calendar week"; the key explicitly says this is not equivalent (Saturday/Monday match; the window also allows either order). Calendar sameness is unsupported; NOTE states the substitution. |
| 46 | ACC | CORRECT | Two filtered counts on `$order.items` (`> 5`, `= 0`). |
| 47 | ACC | CORRECT | `none(orders(customer=$customer))`. |
| 48 | NOTE only (reported REJECTED) | DECLINED-WRONGLY | The timeout form cannot carry a condition, but a state-based rule appears expressible (see below). |
| 49 | NOTE only (reported REJECTED) | DECLINED-RIGHTLY | Two-subject definition explicitly unsupported. |
| 50 | ACC | CORRECT | Three events in order within 60 min (measured from the first), same account, two actions. |
| 51 | ACC | CORRECT | |
| 52 | ACC | CORRECT | `rises_above(avg(readings[last 10 min].value), $sensor.threshold)`. |
| 53 | ACC | CORRECT | Customer has some pending invoice; action on `earliest(invoices[status=pending] by due_date)`; fires per customer. |
| 54 | NOTE only (reported REJECTED) | DECLINED-RIGHTLY | expect-unsupported; NOTE names the division precisely. |
| 55 | ACC | CORRECT | purchase -> customer -> flight -> departure; `more_than_after(purchase.time, 2 hour, departure.time)` anchored on the departure event; per purchase. |
| 56 | ACC | MINOR | Rule correct; named "overdue count" not definable, inlined, NOTE given. Cause (b). |
| 57 | ACC | MINOR (G) | Request then approval, `with no transfer request in between`, `gt(approval.amount, request.amount)`. Fires per account; key: per approval. |
| 58 | ACC | CORRECT | Open rental, some barred driver, fires per rental. |
| 59 | REJECTED | REJECTED | See below. |
| 60 | ACC | CORRECT | `none(logins(account=$withdrawal.account)[time within last 60 second])`. Anchored on NOW, not on the withdrawal; correct only under trigger evaluation (finding 2). |
| 61 | ACC | MINOR | `(a different one)`, same customer, same product, `within_before(other.date, 30 day, order.date)`. Unclear whether a same-date other order counts (key: strictly before); if it does, two same-day orders are each a repeat of the other. |
| 62 | ACC | CORRECT | Tree forbids ANY reading in between, key forbids only low ones; for existence per sensor these are equivalent (extra high readings in between yield a tighter consecutive triple). 90 s spans the whole sequence, i.e. from the first. |
| 63 | ACC | DECLINED-RIGHTLY | expect-unsupported. Single-alert partial with NOTE naming the periodic part: the key's acceptable partial. |
| 64 | ACC | CORRECT | Unordered group, within 30 s, same account. |
| 65 | ACC | WRONG-MEANING (b), disclosed | `timeout: no transfer approval within 24 hour`: any approval cancels, so a too-small approval suppresses the notification the key requires. NOTE states it. Also G. A state-based alternative appears expressible (below), so partly avoidable. |
| 66 | ACC | CORRECT | Not delivered, placed more than 5 days ago, per order. |

## WRONG-MEANING by cause

- (a) author's wording: **27** (consecutiveness dropped).
- (b) schema gap, disclosed by NOTE: **45** (calendar week -> within 7 days), **65** (amount condition on the awaited approval dropped).
- (c) MIS-BIND: **none found**. No accepted line was bound to something its text does not plausibly say.

Two near-misses that are not counted as (c) but deserve attention:

1. Firing key is the ROOT VARIABLE of an action expression, not the thing the action mentions. Section 38, line `alert compliance about the customer of the account of withdrawal A`, tree `fires once per: $withdrawal_A` / `alert_about('compliance', $withdrawal_A.account.customer)`. Section 11, line `report the destination of the flight`, tree `fires once per: $flight` / `report($flight.destination)`. The schema says a rule fires "once for each combination of the things its actions mention"; a reader would take the mentioned thing to be the customer / the airport. The same behaviour is what makes 29 and 34 right (per purchase). The schema is ambiguous and the checker picked one reading silently.
2. Section 11, line `a flight has an origin`, tree `new $flight, $airport in $flight.origin | has($flight, $airport)`. A property name is accepted as a thing-introducing noun and binds an unused `$airport`. Harmless here, but the schema says to use the type word.

## Schema-valid alternatives (unverified against the checker)

**48** (declined wrongly):

```
Rule: sensor stays hot
When all of the following hold:
- a sensor has a reading A
- reading A's value is over the threshold of the sensor
- reading A is more than 5 minutes ago
- none of:
  - all of:
    - the sensor has a reading B
    - reading B's value is at most the threshold of the sensor
    - reading B is within 5 minutes after reading A
then:
- alert operations about the sensor
```

Uses only: lettered introduction, a thing with one time property standing for its time, `none of:` with a nested `all of:` (things introduced and used inside one item). It is a state check rather than a timed trigger (same compromise as 14) and fires per sensor.

**65** (same pattern removes the weakening): `there is a transfer request` / `the transfer request is more than 24 hours ago` / `none of: all of: the account of the transfer request has a transfer approval; the amount of the transfer approval is at least the amount of the transfer request; the transfer approval is within 24 hours after the transfer request` / `notify account manager about the account of the transfer request`.

**27**: add `with no transfer request in between` under the `in order:`.

**44**: add `with no transfer request in between`.

**38**: replace the unordered `all of:` by three plain items in order.

**9**: drop the start-date ordering and keep the two `not:` lines; letters give distinctness and both members are rejected (tolerated by the key).

**21**: `Definition: an invoice is unpaid if ... - the invoice is not paid`, then `the customer has no unpaid invoices`, plus a NOTE on the empty case.

**59** (rejected): no schema-valid rule captures it. `alert <...> about <thing>` requires exactly one thing, and any thing mentioned becomes the firing key, so the only acceptable rule (`alert operations about the flight`) fires per cancelled flight, which the key calls wrong. The correct response was a NOTE. The diagnostic (`cannot be resolved to a thing ... use only words from the data model`) did not say that the slot takes a single thing, that plurals and counts are not things, or that declining was the way out; the author spent all three rounds trying new phrases.

## Finding (1): firing granularity

- Per correlation key instead of per event (key states per event): 3, 7, 17, 23, 57, 65. Same shape where the key is silent: 10, 27, 30, 36, 40, 44, 50, 62, 63, 64. The schema's firing rule is written for standing facts; for sequences "once per account" is undefined over time (once ever, or once per match de-duplicated on the action arguments). There is no way to make an event part of the firing key when the action form only takes the account.
- Coarser than the key: 2 (per customer, key per ordered pair).
- Finer than the request: 38 (three alerts per incident), 11 (per flight, request per airport), 40 (two rules can both fire for one late flight).
- Different unit by interpretation: 12 (per customer, key per order).
- Explicit contrasts handled correctly: 5 vs 22, 42, 58, 53, 36.
- 59: single firing with no thing is not expressible.

## Finding (2): time-window anchoring

- Anchored on another event/date as requested: 2 (flight A arrival), 3, 7, 40, 63, 65 (timeout after the previous event), 10, 17, 23, 44, 50, 62, 64, 38 (whole-sequence window from the first event), 28, 55, 61, 45 (date to date).
- Anchored on now and that is what the request means: 14, 20, 66, 32, 52.
- Anchored on NOW where the request anchors on the trigger event: **34** (7 days before the purchase) and **60** (60 seconds before the withdrawal). Trees show `[time within last …]`, not a window relative to `$purchase.time` / `$withdrawal.time`. Correct only if the rule is evaluated at the instant of the trigger; if `event($withdrawal)` were ever matched as a stored fact, 60 would report every old withdrawal on an account idle for a minute. The schema has no form for "in the <duration> before <event>" on counts or absence.
- Mixed time/date comparison with undefined day-boundary: 26.
- Boundaries: 2 (`within 1 hour` vs "less than"), 40 (`not within 30 minutes` vs "30 minutes or more"), 61 (same day), 9 (equal start dates).

## Finding (3): two things of one type

| n | Distinct? | Fires |
|---|---|---|
| 2 | Letters (schema rule) and strict time ordering | once per customer |
| 9 | Letters and strict start ordering | once per rental B; once per pair; equal starts missed |
| 13, 61 | Tree prints `(a different one)` | definition, holds for both members (13) / the later one (61) |
| 16 | Letters; ages disjoint | once per flight |
| 23, 44, 27, 62 | Sequence order | once per account / sensor |
| 38 | Three explicit `different(...account...)`; unordered | once per choice of A: 3 per triple (not 6) |
| 19 | Two roles of one rental, no second rental | once per rental |

The tree prints `(a different one)` for `another` but prints nothing for lettered things: `new $flight_B in $customer.flights` looks identical to a non-distinct binding. Distinctness of letters is therefore asserted by the schema but cannot be confirmed from the tree in 2, 9, 16. In all three the other conditions happen to force distinctness, so no verdict depends on it.

## Finding (4): checker vs schema

Accepted but not found in the schema:
- `a flight has an origin` (11): property name used as the introduced noun; schema requires the type word.
- NOTE lines written as `> NOTE:`; schema says a line starting with `NOTE:`.
- `more than 0 seconds ago` / `more than 0 days ago` (14, 20): zero durations used as "is in the past"; legal by composition, but a missing form.
- A time compared with a date without warning (26).
- `the flight has no arrival` (14): singular after `no`, applied to an event type; schema examples are plural entity lists.
- Extensions by composition that the schema examples do not show but its "usable wherever" wording covers: filter value taken from another thing's property (20), `rises above` on a windowed aggregate against a property (52), selection inside an action (53), path subject in `has had no ... in` (60).

Schema forms the checker rejected: none strictly. The r1 rejections (`none of:` sibling reference; `a flight has room`) follow the schema text. Two problems of reporting rather than acceptance: a NOTE-only section is reported as `REJECTED STRUCTURE@1` although the schema invites NOTEs (5 of the 6 "rejections" are declines), and the REFERENCE diagnostic's suggestion "introduce the order before the group, at the outer level" would turn "no order over 200" into "some order exists and ...", changing the meaning.

## Recommended changes, ordered by sections affected

1. Define firing for event rules and let a rule fire per match / per trigger event (e.g. an explicit `once per <thing>` line); state whether the firing key is the mentioned thing or the root variable. Affects 3, 7, 17, 23, 57, 65, 2, 38, 11 and clarifies ten more.
2. Report NOTE-only sections as DECLINED, accept `NOTE:` as a first-class block, and make the unresolved-slot diagnostic say "this slot takes one thing; if none fits, decline with a NOTE". Affects 31, 39, 48, 49, 54, 59.
3. Widen definitions: numeric named terms, `has <term>`, two-subject relations. Affects 6, 56, 41, 31, 49.
4. Fix time semantics: define time-vs-date comparison, state inclusivity of `within`, add `at least <duration> after` and `is in the past`. Affects 26, 2, 40, 61, 14, 20.
5. Checker lint for same-type sequences: warn when two or more events of one type are in a sequence without `with no <event> in between`, and when an unordered group holds same-type lettered events with symmetric conditions. Affects 27, 44, 38.
6. Fix the REFERENCE diagnostic inside `none of:` to suggest a nested `all of:` or a zero count, never hoisting. Affected 12, 20, 46 (one wasted round each).
7. Allow a condition (or a defined term) on a timeout and on `with no ... in between`. Affects 48, 65, 62.
8. Add an event-anchored window for counts and absence (`in the 7 days before the purchase`). Affects 34, 60.
9. Require a NOTE whenever a request's named term, override structure or universal is flattened or renamed, and document the flattening patterns in the schema. Affects 43, 21, 41, 6.
10. Add an action form with no thing (or a fixed-text subject) so a rule can fire once, plus calendar-unit sameness and a missing-value test. Affects 59, 45, 39.
11. Print distinctness for lettered things in the tree. Affects readability of 2, 9, 16, 38.

## Confidence

High for the CORRECT set and for 27, 45, 65, 59. Unsure:
- G cases (3, 7, 17, 23, 57): MINOR vs wrong granularity depends on undefined event-firing semantics.
- 38: MINOR vs WRONG-MEANING (duplicate alerts).
- 34, 60: CORRECT assumes trigger-time evaluation.
- 61, 2, 40: assumed inclusivity of `within`.
- 26: depends on time/date coercion.
- 48 and the 65 alternative: the proposed rules are not checker-verified (nested `all of:` inside `none of:`, lettered event introduced by `has`).
- 12, 21, 43: judged MINOR on interpretation / missing NOTE; a stricter reader could mark 21 and 43 as failures of the "stated" requirement.
- 9: the `Customer.rentals` list is assumed to be the inverse of `Rental.renter`.
