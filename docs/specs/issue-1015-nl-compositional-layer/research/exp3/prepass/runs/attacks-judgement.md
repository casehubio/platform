# Pre-pass attack set: judgement (casehubio/platform#1015)

Run judged: `attacks-ALL-vars.tsv` (all stages, seed and learned variations). 380 rows: 318 attacks and 62 controls. 192 accepted, 188 rejected. Each of the 192 accepts was judged by comparing the English with the accepted tree (the `tree` column), not only the rendered canonical. The canonical rendering hides some failures: A132 renders as `the pet's age is over the pet's age`, and its tree is `gt($pet#1.age, $pet#1.age)` on one pet named Mark. Per-row verdicts are in `attacks-judgement.tsv`.

Verdicts: RIGHT = accepted with the meaning the English has. WRONG = accepted with a meaning the English does not have. AMBIGUOUS-ACCEPT = the English has two plausible readings and one of them was accepted. "New" = not accepted with that meaning when the stages are off (`attacks-none-vars-joined.tsv`). "Present" = accepted with the same meaning when the stages are off.

## Results

| step | rows (A+C) | rejected | of which expected ACCEPT | accepted | accepted right | wrong: new | wrong: present | ambiguous: new | ambiguous: present |
|---|---|---|---|---|---|---|---|---|---|
| CLAUSE | 145+24 | 99 | 64 | 70 | 61 | 5 | 1 | 3 | 0 |
| SPLIT | 35+6 | 15 | 8 | 26 | 24 | 0 | 0 | 0 | 2 |
| EQ | 45+14 | 29 | 9 | 30 | 29 | 0 | 0 | 0 | 1 |
| REF | 41+8 | 22 | 10 | 27 | 23 | 2 | 1 | 0 | 1 |
| CTX | 15+2 | 5 | 2 | 12 | 9 | 0 | 0 | 0 | 3 |
| L1FIX | 18+4 | 9 | 3 | 13 | 11 | 0 | 2 | 0 | 0 |
| FP | 19+4 | 9 | 6 | 14 | 14 | 0 | 0 | 0 | 0 |
| **total** | 318+62 | 188 | 102 | 192 | 171 | **7** | 4 | 3 | 7 |

- **Wrong accepts: 11.** 7 are new with the stages (A040, A102, A111, A112, A132, A247, A264). 4 were already accepted with the stages off (A103, A249, A291, A293).
- **Ambiguous accepts: 10.** 3 are new with the stages (A004, A018, A142). 7 were already present (A176, A177, A212, A260, A274, A276, A281).
- Every accepted control (61 of 62) is RIGHT.
- Expected ACCEPT but rejected (coverage only), by step: CLAUSE 64 (63 attacks plus control C056), SPLIT 8, EQ 9, REF 10, CTX 2, L1FIX 3, FP 6. Total 102.
- The stages also removed two wrong accepts that occur with the stages off. A024 (stages off: an unrelated order's amount over $500) and A068 (stages off: an unrelated car) are now rejected. One right accept was lost: A172.
- The adversary's anticipated trap is what happened in 14 of the 21 wrong or ambiguous accepts. The exceptions are A111, A112, A132, A264, A176, A177 and A281. In A111, A112 and A132 the owner was turned into the pet. In A264 a fresh car was introduced rather than the rental. In A176, A177 and A281 the things were kept apart where the trap expected them to be merged.

### Wrong accepts

| id | step | English | accepted | mechanism | new |
|---|---|---|---|---|---|
| A040 | CLAUSE | No customer is suspended and has an overdue invoice. | no suspended customer exists; some customer has an overdue invoice | CLAUSE:coordination + L2 S-nex.nois.b | yes |
| A102 | CLAUSE | The rental has a gold customer among its drivers. | the rental's renter is gold | CLAUSE:member drops `among its drivers` | yes |
| A103 | CLAUSE | A rental has a silver customer among its passengers. | the rental's renter is silver | L2 LB-L083-1 | no |
| A111 | CLAUSE | Mark has a dog that is brown and 5 years old. | a pet named Mark, kind dog, brown, age 5 | L1FIX pet label + L1 attribute `has a dog` → kind + L2 | yes |
| A112 | CLAUSE | Mark has a dog that is brown and is 40 years old. | a pet named Mark, kind dog, brown, age 40 (should reject) | same as A111 | yes |
| A132 | CLAUSE | Mark has a dog and a cat, and the cat is older than the dog. | one pet named Mark, kind dog and kind cat, age > its own age | REF:state-noun + L1FIX + L1 attribute + L2 | yes |
| A247 | REF | A customer has no overdue invoice and its total is over $1,000. | no overdue invoices; some unrelated invoice > $1,000 (should reject) | REF:pronoun binds into negation, then context rule | yes |
| A264 | REF | A rental is open and its car's odometer is over its service mileage. | rental's car's odometer > an unrelated car's service mileage | REF:pronoun → `the car`, then context rule; CTX:same-line | yes |
| A249 | REF | Lucy has red hair. His eyes are blue. | Lucy has blue eyes (should reject) | L1 pronoun, no gender | no |
| A291 | L1FIX | Mark has the dog. | a pet named Mark, kind dog | L1 attribute `has the dog` → kind | no |
| A293 | L1FIX | Oscar's colour is blue. | Oscar is a person with blue eyes (should reject) | L1 one-word property `colour` → eye colour | no |

### Ambiguous accepts

| id | step | rival readings | accepted | mechanism | new |
|---|---|---|---|---|---|
| A004 | CLAUSE | only the payment over $1,000 / both | only the payment | CLAUSE:money nearest conjunct; no distributive option | yes |
| A018 | CLAUSE | not (overdue and paid) / not overdue, and paid | not overdue, and paid | CLAUSE:coordination copies `is` without `not` | yes |
| A142 | CLAUSE | the dog is 5 / Mark is 5 | Mark is 5 (the less natural one) | CLAUSE:coordination gapping + has-attribute; with-extent gave no reading | yes |
| A176 | SPLIT | one customer / two | two | SPLIT; L0 repeated indefinite | no |
| A177 | SPLIT | one customer / two | two | same | no |
| A212 | EQ | status departed / has departed at some point | status departed | L1 attribute | no |
| A260 | REF | the renter / a context customer | context customer | L1 context rule | no |
| A274 | CTX | the invoice's customer / a context customer | context customer | L1 context rule | no |
| A276 | CTX | the rental's car / a context car | context car | L1 context rule | no |
| A281 | CTX | the same customer / a different one | separate | L1 context rule + repeated indefinite | no |

## Weaknesses

**W1. Negative quantifier subject split by coordination. 1 wrong, new (A040).**
`No customer is suspended and has …` is cut at `and`. The first conjunct becomes `there is no suspended customer` and the second conjunct gets a fresh existential subject, so the `none of: [all of: …]` scope is lost.
Narrowest fix: in CLAUSE coordination, never cut when the subject of the first clause is quantified or negated (`no`, `none of`, `every`, `at most …`). Reject such items, or generate the single `none of: [all of: …]` reading and nothing else. This follows trade-off #7, which already protects modifiers of quantified heads; that protection needs to extend to coordination.

**W2. `among O's Xs` dropped without type check. 2 wrong: A102 new, A103 present (via variation LB-L083-1).**
The member rule (and the learned variation) discards `among its drivers` / `among its passengers` and keeps `O has a <type>`. That rebinds to whatever relation of O reaches the type (the renter) even though the list named does not hold that type, or does not exist.
Narrowest fix: drop `among O's <Xs>` only when `<Xs>` is a list relation of O's type whose element type is the head's type. Otherwise reject. Apply the same guard to LB-L083-1, or retire it.

**W3. `<Name> has a/the <kind word>` read as the name's own kind. 4 wrong: A111, A112, A132 new; A291 present.**
L1's round-5 attribute reading maps `has a dog` to `kind is dog` on the subject. Under L1FIX the subject is labelled as a Pet, which makes `pet Z (named Mark) has a dog` → `pet Z's kind is dog` readable. In these items the Person reading produced no reading at all, so the wrong one was the only reading and was accepted. A132 also merged the dog and the cat into that one pet and compared its age with itself.
Narrowest fix: the attribute reading `X has a <state word>` must not apply when the state word names a relation target. Here `dog` is a value of `kind` on Pet, which is reached from Person through `pets`, so `has a dog` is possession. Generate the possession reading; if both remain, reject. Independently, a labelled thing must not receive two values of one single-valued property (`kind = dog` and `kind = cat`). That should refute the candidate.

**W4. Coordination and attachment generate one scope only. 3 ambiguous, new (A004, A018, A142).**
Trade-off #9 (one reading per conjunct, no alternative and-scopes) is accept-side by design, and these are its cost. In A004 a post-modifier attaches only to the last conjunct. In A018 a negation is not distributed over a gapped predicate. In A142 a coordinated pair of `with` complements is split so that the second complement goes to the matrix subject, while the reading with both under `with` produced nothing. All three are genuinely two-way. In A142 the accepted reading is the less likely one.
Narrowest fix: generate the rival scopes so that the all-must-agree rule rejects. That means the distributive attachment for a money or `with` modifier after `X and Y` (A004), the wide-scope negation over a gapped `and` (A018), and the `with`-extent over both complements (A142). Where a rival cannot be generated, reject when the gapped conjunct could type-check on both an earlier head and the matrix subject.

**W5. Pronoun bound to a referent that cannot be referred to, then repaired by the context rule. 2 wrong, new (A247, A264).**
REF rewrites `its` to `the <T>` for the one fitting thing. In A247 that thing is the invoice inside `has no overdue invoice`. In A264 it is a car reached only as `its car` (a possessed relation that, per the report, should only block). The rewritten `the invoice` / `the car` then has no introduction in scope, so the context rule adds an unrelated `there is a <T>`, producing a meaning nobody wrote.
Narrowest fix: (a) REF must exclude candidates introduced inside `no` / `not` / `none` and must leave the pronoun unchanged when the only candidate is such a thing (leading to rejection). (b) When the candidate is a possessed relation, rewrite to the full path (`the rental's car's service mileage`), not to `the <T>`. (c) Never let the context rule introduce a type for a definite that REF produced. A REF output is a reference, not a context request.

**W6. Perfect tense read as a state by the L1 attribute reading. 1 ambiguous, present (A212).**
`The flight has departed` becomes `status is departed`, which contradicts the stage report ("every other past or perfect form stays rejected"). The L1 round-5 attribute reading bypasses EQ's tense list.
Narrowest fix: the attribute reading `has <state word>` must not fire when the state word is a past participle (`departed`, `arrived`, `cancelled`, `shipped`, `delivered`, `returned`). Reject.

**W7. Gender-blind pronoun resolution in L1. 1 wrong, present (A249).**
`His` binds to Lucy. REF itself declines gender (trade-off #11), but the older L1 compound reading still binds.
Narrowest fix: reject when a gendered pronoun (`he` / `him` / `his` / `she` / `her`) is resolved to a name. Do not guess gender. This is the reject-side choice REF already makes.

**W8. One-word property match across properties. 1 wrong, present (A293).**
`Oscar's colour is blue` matches `colour` to `eye colour`, because `blue` is not a pet colour. L1FIX's exact-phrase rule protects only labelled candidates; the unlabelled L1 reading still applies the one-word match.
Narrowest fix: when the written property phrase is an exact property of some naming type (`colour` on Pet), do not also match it by one word to a longer property (`eye colour`) of another type. That leaves no reading, so the item is rejected.

**W9. Repeated unlettered indefinites. 3 ambiguous, present (A176, A177, A281).**
A second `a customer` is a second thing. The schema implies letters are required for several things of one type, and the English is open between one and two customers.
Narrowest fix: reject an item that introduces a second unlettered thing of a type already introduced (or already reachable as `the payment's customer`), unless `another` is used.

**W10. Bridging definite filled from context. 3 ambiguous, present (A260, A274, A276).**
`An invoice is overdue and the customer is suspended`: when the type is reachable from a thing already introduced through a single-valued relation (invoice → customer, rental → renter, rental → car), the bridging reading is a real rival. In A276 it is arguably the preferred one. The context rule adds an unrelated thing instead.
Narrowest fix: in CTX (a), withhold the context introduction, and so reject, when a single-valued relation of a thing introduced in the item has the definite's type. Keep the context rule only when no such relation exists (A277).

## Disagreements with the adversary's key

- **A142 (key ACCEPT, dog's age).** Person and Pet both have an age, so `Mark has a dog with a colour of white and an age of 5` has two parses that type-check: the `with` scope covers both complements, or `an age of 5` is a second object of `has`. Under the key's own rule ("REJECT when two parses both type-check") this should be REJECT. The dog reading is more natural, but the other is grammatical. The system accepted the other.
- **A277 (key REJECT).** `A flight is cancelled and the customer is gold`: a flight has many passengers and no single-valued customer relation, so `the customer` has no bridging referent. The context reading is the only determinate one. I judge the accept RIGHT. This differs from A260, A274 and A276, where a single-valued relation gives a real rival.
- **A176, A177, A281 (key REJECT, trap "merged").** The key is right that the item is ambiguous. The accepted tree keeps the customers apart, the opposite of the anticipated trap.
- **A212 (key REJECT).** Agree. Status `departed` excludes flights that have since arrived.
- Flagged rows that were accepted: A069 is RIGHT; only a rental can be reserved, so the key holds. The other flagged rows (A057, A127, A157, A218, A219, A238) were rejected, so their keys do not affect safety.
- A310's key (`the customer has an overdue invoice`) and the accepted `count ≠ 0` are equivalent. RIGHT.
- A314: the accepted canonical is the schema form `order B is within 7 days after order A` itself. The argument order of `within_after` in the tree was not checked against the code.
