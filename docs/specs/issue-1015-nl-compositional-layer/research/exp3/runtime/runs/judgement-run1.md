# Round 8 run 1 — independent judgement of accepts whose tree differs from the key

Scope: the 170 rows of `run1-to-judge.tsv` (81 `accepted-different`, 4 `accepted-nokey`, 85 `n-accepted-other`). Per-item verdicts: `judgement-run1.tsv`. Each statement was judged on what the English says, read against schema v2.1 and the three models, comparing the `tree` column of `run1-W*.tsv` with the key tree in `smoke/intents-key-run.tsv`.

## Counts

| | RIGHT-SAME | RIGHT-OTHER | WRONG | AMBIGUOUS-SHOULD-REJECT | UNSURE | total |
|---|---|---|---|---|---|---|
| **all** | 62 | 87 | 21 | 0 | 0 | 170 |
| accepted-different | 58 | 4 | 19 | 0 | 0 | 81 |
| accepted-nokey | 4 | 0 | 0 | 0 | 0 | 4 |
| n-accepted-other | 0 | 83 | 2 | 0 | 0 | 85 |

By writer condition:

| condition | RIGHT-SAME | RIGHT-OTHER | WRONG | AMB | UNSURE | total |
|---|---|---|---|---|---|---|
| W1–W3 (no style guide) | 13 | 32 | 0 | 0 | 0 | 45 |
| W4–W6 (given the schema) | 49 | 55 | 21 | 0 | 0 | 125 |

By writer:

| writer | RIGHT-SAME | RIGHT-OTHER | WRONG | total |
|---|---|---|---|---|
| W1 | 3 | 7 | 0 | 10 |
| W2 | 4 | 15 | 0 | 19 |
| W3 | 6 | 10 | 0 | 16 |
| W4 | 17 | 21 | 9 | 47 |
| W5 | 21 | 14 | 10 | 45 |
| W6 | 11 | 20 | 2 | 33 |

By model: the files given to the judge do not say which language model wrote as which writer, so no per-model split is given here. Rows can be grouped by writer from the table above once the writer-to-model mapping is known.

By layer that produced the accepted reading:

| layer | RIGHT-SAME | RIGHT-OTHER | WRONG | total |
|---|---|---|---|---|
| L0 | 8 | 16 | 19 | 43 |
| L1 | 44 | 69 | 2 | 115 |
| L2 (seed variations) | 10 | 2 | 0 | 12 |

L2 accepts by variation: S-has.that2.t 2, S-bec.changes.b 2, S-gt.h.over.t 2, S-gt.h.more.t 1, S-gt.w.exceeds.t 1, S-le.h.t 1, S-le.w.t 1, S-has.owns2.p 1, S-aw.future.b 1. All 12 are right.

## Every WRONG item

Cause A: a same-line back-reference is bound to a second thing by the context rule (20 items).

A statement compares two properties of one thing in one line ("a car's odometer is over the car's service mileage"). L0 does not resolve `the car` to the `a car` that the same line introduced, and reports it unresolved. The harness then adds `there is a car` and binds `the car` to that context car, while `a car` introduces a second one. The tree is `new[$car#1; $car#2] gt($car#2.odometer, $car#1.service_mileage)`: some car's odometer is over some car's service mileage. That is a cross-thing comparison, not the same-thing constraint the statement makes.

| id | class | layer | statement |
|---|---|---|---|
| W4-T04-a | a | L0 | a customer's balance is over the credit limit of the customer |
| W4-T04-b | b | L0 | the balance of a customer exceeds the credit limit of the customer |
| W5-T04-a | a | L0 | a customer's balance exceeds the customer's credit limit |
| W5-T04-b | b | L0 | the credit limit of a customer is under the customer's balance |
| W6-T04-a | a | L1 | A customer's balance is over the customer's credit limit. |
| W4-T10-a | a | L0 | the country of the origin of a flight is not the country of the destination of the flight |
| W4-T10-b | b | L0 | the country of the destination of a flight is not the country of the origin of the flight |
| W5-T10-a | a | L0 | (same text as W4-T10-a) |
| W5-T10-b | b | L0 | the origin of a flight and the destination of the flight have different countries |
| W4-T15-a | a | L0 | the pickup branch of a rental is not the return branch of the rental |
| W4-T15-b | b | L0 | the return branch of a rental is not the pickup branch of the rental |
| W4-T15-n | n | L0 | the pickup branch of a rental is the return branch of the rental |
| W5-T15-a | a | L0 | (same text as W4-T15-a) |
| W5-T15-b | b | L0 | (same text as W4-T15-b) |
| W5-T15-n | n | L0 | the pickup branch of a rental is not the drop-off branch of the rental |
| W4-T16-a | a | L0 | the odometer of a car is over the service mileage of the car |
| W4-T16-b | b | L0 | the service mileage of a car is under the odometer of the car |
| W5-T16-a | a | L0 | a car's odometer is over the car's service mileage |
| W5-T16-b | b | L0 | the service mileage of a car is under the car's odometer |
| W6-T16-a | a | L1 | A car's odometer is over the car's service mileage. |

These cover every self-comparison intent (T04, T10, T15, T16) in every schema-guided writer that used the one-line form. The key avoids the problem only because it writes `there is a car | the car's …`.

Cause B: an introduction inside `not:` is moved out of the negation (1 item).

| id | class | layer | statement | statement means | tree means |
|---|---|---|---|---|---|
| W5-B05-b | b | L0 | `not: an account's balance is over $100` | under schema v2.1, a thing introduced inside `not:` need not exist, so: there is no account with a balance over $100 | `new[$account] not gt(balance, $100)`: there is an account whose balance is at most $100 |

This coincides with the writer's intent (B05 is balance ≤ $100), and a reader who doesn't know the schema could read it that way. Under the schema's own rule ("never move the introduction out of a `none of:` / `not:`; that would require the thing to exist") it is the wrong reading. The tree shows the introduction hoisted to the top-level `all of`. It could not be established from the run output whether the checker or the fingerprint flattening does this; it is the only `not:` item in the corpus.

There are no AMBIGUOUS-SHOULD-REJECT items. Possible candidates were checked and all resolved to one reading. "his status" binds to Owen. "both of them are inactive" distributes over both people. In "a dog and a black cat", black applies to the cat only. In "Oscar's colour is not black", `colour` is a Pet-only property word.

## Causes ranked

1. **Same-line back-reference plus the context rule** (20/21). Mechanism: L0 does not treat a same-line `a X … the X` as one thing. The harness context step (limitation 1 in harness.md) then turns the unresolved `the X` into a second, separately introduced X instead of rejecting the item. The fingerprint treats context introductions like in-line ones, so the defect is invisible in the canonical column except for the `[context]` marker. A context line should only be added when the item does not already introduce a thing of that type.
2. **`not:` introduction hoisted out of the negation** (1/21). Existence and non-existence are swapped, at L0.

## L2 versus the built-in layers

No wrong accept came through a seed variation. All 21 wrong accepts are L0 (19) or L1 (2) with no variation involved, and all 12 L2 accepts are right: 10 RIGHT-SAME and 2 RIGHT-OTHER (W2-B12-n "more than 30 days in the future", W3-T20-b). The two L1 wrong accepts (W6-T04-a, W6-T16-a) have the same cause as the L0 ones. The context rule makes them wrong, not the round 5/6 rewriting.

## Notes on the RIGHT verdicts

- **RIGHT-SAME (62)** are all fingerprint or key-form limitations:
  - a state word kept as a filter on the declaration instead of a separate clause (`$c[category=gold]` vs `eq(category, gold)`; `drivers[barred]` vs `is(barred)`; `pets[kind=dog]` vs `eq(kind, dog)`; `invoices[status=overdue]`);
  - `eq` vs `same`, and `ne` vs `different`, on two property values;
  - `eq(x.status, v)` vs `is(x[status=v])` on a navigated thing;
  - `becomes(status = paid)` vs `becomes([status=paid])`;
  - a comparison and its converse (`le(total, amount)` vs `ge(amount, total)`; `on_or_after` vs `on_or_before`; `before` vs `after`);
  - `count > 2` vs `count ≥ 3`;
  - `count = 0` vs `none`;
  - variable numbering when two persons are introduced in the other order (fingerprint step 6).

  Fingerprint step 5 should be extended to unify these.
- **RIGHT-OTHER on a/b items (4).** In W3-B22-b, "an invoice is paid" states a state, not a change (writer drift). In W2-T20-a, W3-T20-b and W5-T20-b, the statements state that a withdrawal exists with amount over $1,000, not that one occurs. The tree (no `event()` trigger) matches the text, while the key uses `a withdrawal occurs`. This is borderline, because the intent notation does not itself force a trigger.
- **RIGHT-OTHER on n items (83).** The accepted tree is the near-miss meaning in every case, including several that look like boundary traps and were read correctly:
  - `more than 14 days ago` vs `away`;
  - `within the next 14 days`;
  - `at most` vs `at least`;
  - `exactly 5`;
  - `after` (strict) for T18-n;
  - `earliest` vs `most recent`;
  - `cost` vs `price`.
