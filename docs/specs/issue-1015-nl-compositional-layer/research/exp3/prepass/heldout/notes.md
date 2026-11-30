# Held-out set — notes

No key item was refused: all 40 canonical items were accepted at L0 on the first run (round 8 checker, private checkout at 406dee07, no variations). No intent was replaced.

Observations from alternative phrasings tried while drafting (not key items):

- **Same meaning, two trees (H27).** `a rental A is open | a rental B is open | the car of rental A is the car of rental B` gives `same($rental#1.car, $rental#2.car)`. `a car has a rental A | the car has a rental B | rental A is open | rental B is open` gives `has($car#1, $rental#i)` over `rentals(car=$car#1)`. Both are accepted and both mean "two different open rentals share one car", but the fingerprints differ. A writer who phrases H27 from the car's side will be scored as a miss against the key even though the meaning is right. The fingerprint does not unify "has via a back-reference" with "same navigated thing".
- **`person I has pet B` with both things already named (H40 variant)** is refused (L0 no reading; L1: "an attribute statement names exactly one thing; this line names 2"). The schema lists `has` only with an introducing article (`has an order`, `has an overdue invoice B`), so this may be outside the schema rather than a defect. `pet B's owner is person I` and `person I's employer is company H` are accepted.
- `the employer of person K is company I` and `person K's employer is company I` give the same tree (H33); `the balance of the account of the transfer request` and `the transfer request's account's balance` give the same tree (H10).
