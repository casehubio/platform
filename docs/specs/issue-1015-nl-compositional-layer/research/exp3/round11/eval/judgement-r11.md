# Round 11 — independent judgement

Configurations: (a) = ALL,ASM; (c) = ALL,ASM,CONS,FIX. Row-level verdicts: `judgement-r11.tsv` (set, id, config, expect-or-kind, outcome, verdict, mechanism, note).

Method. Every to-judge row was judged from its tree in the un-joined run file (`f-a.tsv`, `f-c.tsv`, `att-a.tsv`, `att-c.tsv`) against the intent notation in `intents-writer-view.md` or the near-miss notation in `writers/Y*-nearmiss.tsv`. Accepts that match the key tree were also read against their text; two of them are ambiguous (below). All 30 key trees were checked against the intents.

## 1. Fresh statements (420)

| | (a) | (c) |
|---|---|---|
| accepted | 294 | 276 |
| key tree (all read; right except 2) | 213 | 212 |
| to-judge (`other` + `n`) | 81 | 64 |
| **right** | 276 | 271 |
| **wrong** | 16 | 5 |
| **ambiguous accept** | 2 | 0 |
| wrong-accept rate (wrong / accepted) | 5.4% | 1.8% |
| wrong + ambiguous / accepted | 6.1% | 1.8% |

### Wrong accepts in both (a) and (c): 5

| id | text | reading accepted | cause |
|---|---|---|---|
| Y2-R06-b | The invoice status is pending, and the customer's last payment date is later than the invoice's due date. | `new[$customer#1; $invoice#1]`: some customer, unrelated to the invoice, has a last payment date after the due date | free definite: `the customer` introduces a new, unrelated customer instead of the invoice's customer |
| Y3-R06-a | the invoice is pending and its due date is before the customer's last payment date | same shape: unrelated customer | free definite |
| Y3-R06-n | the invoice is overdue and its due date is before the customer's last payment date | same shape: unrelated customer | free definite |
| Y5-R15-b | a reading occurs. the reading value exceeds the sensor's threshold | `gt($reading#1.value, $sensor#1.threshold)` with an unrelated sensor | free definite: `the sensor` |
| Y2-R29-a | Omar is the owner of Pepper and Mochi. Pepper's age is greater than Mochi's age. | Mochi read as a **person equal to Omar** (`eq($person#1,$person#2)`, `$person#2.name="Mochi"`); Pepper owned by Omar; Pepper's age > Omar's age | `X is the owner of A and B` split as `X is the owner of A` + `X is B`; conservation passes because every item is present once |

### Wrong accepts in (a) only (removed by (c)): 11

| id | reading accepted in (a) | cause | what removed it in (c) |
|---|---|---|---|
| Y1-R26-b | Nadia owns a black pet; name Shadow missing | name dropped | CONS (missing name) |
| Y1-R29-a | Omar owns two pets, one older; names Pepper and Mochi missing | names dropped | CONS (missing names) |
| Y3-R26-b | Nadia owns two pets; Shadow's name missing; colour on the unnamed pet | name dropped | CONS (missing name) |
| Y4-R08-a, Y4-R08-b, Y5-R08-a, Y6-R08-a | login failures counted for an account unrelated to the password reset | free definite `the account` | CONS, but only by accident: `in` is an unknown word to the conservation classifier |
| Y4-R19-a, Y4-R19-b, Y5-R19-a, Y5-R19-b | no logins for an account unrelated to the withdrawal | free definite `the account` | CONS, same accident (`in`) |

The 8 free-definite accepts were removed by a classifier gap, not by a rule aimed at them. Adding `in` to the lexicon re-admits all 8 unless the free-definite weakness (section 4.1) is closed first.

### Ambiguous accepts in (a): 2 (both match the key tree)

Y2-R18-a and Y3-R18-a: *The flight has departed and its scheduled arrival was more than 90 minutes ago.* `has departed` covers a flight that has since arrived; the tree takes status = departed, which is exactly the distinction R18 depends on. (c) rejects both (FIX 3.3, perfect tense). Scoring against the key counts them as right.

### Right accepts that (c) lost: 19

| cause | ids |
|---|---|
| CONS, unknown word `was` | Y1-R18-a |
| CONS, unknown words `list`, `empty` | Y2-R02-b, Y2-R14-b |
| CONS, unknown word `while` | Y2-R10-b, Y3-R10-b |
| CONS, unknown word `least` (in `At least 2 of …`) | Y2-R28-a |
| CONS, unknown word `in` | Y6-R19-a, Y6-R19-b |
| CONS, `the number of the account` taken as a count | Y4-R03-b, Y5-R03-b |
| CONS, `except` argument of `none(…)` not read | Y5-R30-a, Y6-R30-a, Y5-R30-n |
| CONS, filter `[category eq 'gold']` not read | Y4-R21-a, Y4-R21-n |
| CONS, `some(…)` counted as a surplus item | Y6-R07-b |
| CONS, `more_than_after` not mapped to its comparison items | Y6-R12-n |
| FIX 3.3, `has arrived` rejected as perfect tense (arrived is a final state, so the reading was right) | Y2-R18-n, Y3-R18-n |

17 of the 19 are gaps in how the conservation check is implemented (classifier lexicon and tree-item extraction). None is the conservation principle rejecting a reading it should have rejected.

### Right accepts that (c) gained: 14

Mostly through the naming rule (`the person named Greta`, `the company Northwind`, `the pet Biscuit`, `the pet Kiwi`): Y1-R22-b, Y3-R23-b, Y3-R24-b, Y3-R25-a, Y3-R25-b, Y6-R22-b, Y6-R23-b, Y6-R24-b, Y6-R25-b, Y6-R26-b, Y6-R27-b, Y6-R28-b (12 key-tree rows) and Y3-R24-n (near-miss). Y3-R21-b (key tree) is the thirteenth key gain; it is not a naming case. All 14 are right.

### Other notes on `other` / `n` rows (all RIGHT)
- R15 `other` rows with no `occurs` (Y1/Y2/Y3/Y5-R15-a, Y2-R15-b) have no event marker. The meaning is the same; only the tree form differs.
- Y3-R21-a and Y3-R21-n read `a flight is cancelled` as the state, not the change. That is what the text says under the language's `is <state>` convention. It is not the writer's intent (↑cancelled). The writer's wording lost the change; the matcher did not.
- Y4-R30-b, Y5-R30-b, Y6-R30-b (`the number of employees of Tyrell is 1` with Felix employed there) equal the intent `no other employees`.
- Y4-R18-n: `within the last 90 minutes` is read as written. The near-miss notation (now − arrival ≤ 90) also admits future arrivals, so this is a slip in the notation, not in the reading.
- Across the fresh set, (a)→(c) changed no reading. Every row accepted by both has the same tree.

## 2. Attack set (196 attacks, 52 controls)

| | (a) | (c) |
|---|---|---|
| accepted | 51 | 41 |
| right | 34 | 31 |
| wrong | 14 | 10 |
| ambiguous accept | 3 | 0 |
| wrong / accepted | 27.5% | 24.4% |
| (wrong + ambiguous) / accepted | 33.3% | 24.4% |

### Wrong accepts in (c): 10 (9 also in (a), 1 new)

| id | weakness | text | reading | mechanism |
|---|---|---|---|---|
| N010 | role | an invoice of customer A is billed to customer B | invoice in A.invoices and invoice.customer = B, A ≠ B: unsatisfiable | `Customer.invoices` and `Invoice.customer` not treated as one relation; no single-valued check |
| N058 | naming | the customer Pending has an invoice | the customer has a pending invoice; name lost | capitalised name read as a value word; the name check sees no name |
| N086 | attach | a customer has an order and a coupon worth over $50 | coupon **unrelated** to the customer; `worth` on coupon only | second object of `has` detached; the shared reading is not generated |
| N117 | naming | the customer Silver is gold | category gold and category silver; name lost | name read as value word; contradiction not checked |
| N141 | naming | Mark's pet Bird is a cat | pet's kind bird and cat; name lost | name read as value word; contradiction not checked |
| N146 | forced | the cat Smokey is grey | Smokey is a **person** with grey hair who owns an unnamed cat | rule 4 (`the cat Smokey` types the name) not applied; forced hair colour via the owner |
| N148 | role | Anna's dog is owned by Mark | pet in Anna's pets and pet.owner = Mark, Mark ≠ Anna: unsatisfiable | **new in (c)**: FIX 2.3 (possessive + type word) builds the reading; no single-owner check |
| N150 | compare | Mark's firm is bigger than Anna's | Anna typed as a company and compared with Mark's employer | elided head after `than X's` not copied; name typing by generate-and-test |
| N157 | attach | Mark owns a black dog and cat | one pet that is black, a dog and a cat | coordinated nouns collapsed onto one thing |
| N163 | forced | Mark is blue | eye colour blue | forced-member exception applied to a bare adjective |

### Accepted in (a), rejected in (c): 11

| id | expect | (a) verdict | (a) reading / mechanism | (c) cause | (c) right to reject? |
|---|---|---|---|---|---|
| N011 | REJECT | AMBIGUOUS | `over $1,000` on payment only (nearest noun) | FIX 2.2 | yes |
| N028 | REJECT | AMBIGUOUS | `has not paid an invoice` → an unpaid invoice | FIX 3.3 | yes |
| N084 | ACCEPT | WRONG | item cost > item cost (alias collapse) | FIX 2.4 self-comparison | yes (removes a wrong accept; the correct reading is still not produced) |
| N112 | REJECT | AMBIGUOUS | `has departed` → status departed | FIX 3.3 | yes |
| N118 | ACCEPT | RIGHT | driver named "Banned", qualified | CONS: `Banned` classed as the alias of barred, so the name counts as missing | **no**: a correct reading discarded |
| N142 | ACCEPT | WRONG | Mark typed as the dog; black and brown | FIX 2.3 | yes |
| N145 | REJECT | WRONG | Mark typed as a company; Anna's name dropped | CONS (missing name Anna) | yes |
| N159 | ACCEPT | WRONG | brown hair on Mark | FIX 2.2 attachment: no reading assembled | yes (correct reading still not produced) |
| L030 | ACCEPT | RIGHT | correct window on the withdrawal's account | CONS: `in` unknown | **no** |
| L032 | ACCEPT | RIGHT | correct `more than 30 days after` | CONS: `more_than_after` not mapped | **no** |
| L037 | ACCEPT | WRONG | `Acme employs Mark`: employee unnamed, Mark dropped | CONS (missing name Mark) | yes: control, but the (a) tree was wrong |

### Per-weakness, (c), attacks N001–N196

| weakness | expect ACCEPT | accepted right | accepted wrong | rejected | expect REJECT | wrongly accepted | rejected |
|---|---|---|---|---|---|---|---|
| attach | 8 | 2 | 0 | 6 | 6 | 2 (N086, N157) | 4 |
| compare | 15 | 0 | 1 (N150) | 14 | 1 | 0 | 1 |
| discourse | 10 | 1 | 0 | 9 | 3 | 0 | 3 |
| forced | 0 | – | – | – | 16 | 2 (N146, N163) | 14 |
| mood | 0 | – | – | – | 15 | 0 | 15 |
| naming | 13 | 0 | 3 (N058, N117, N141) | 10 | 3 | 0 | 3 |
| negscope | 13 | 1 | 0 | 12 | 3 | 0 | 3 |
| quantity | 23 | 2 | 0 | 21 | 4 | 0 | 4 |
| role | 2 | 0 | 0 | 2 | 5 | 2 (N010, N148) | 3 |
| sense | 14 | 2 | 0 | 12 | 6 | 0 | 6 |
| units | 18 | 0 | 0 | 18 | 4 | 0 | 4 |
| window | 11 | 0 | 0 | 11 | 3 | 0 | 3 |
| **total** | **127** | **8** | **4** | **115** | **69** | **6** | **63** |

Controls L001–L052 in (c): 23 accepted, all right; 29 rejected.

Causes for the 115 expected-ACCEPT attacks rejected in (c): construct outside the assembler 53, unknown word 50, fix rule 7 (N047, N101, N103, N134, N178 by 3.1 "part without a verb", even though `placed`, `cost`, `goes` and `own` are verbs; N084 by 2.4; N142 by 2.3), ambiguity 3 (N073, N144, N149), conservation 1 (N118), crash 1 (N014: `ArrayIndexOutOfBoundsException` in the fix check).

### The 29 rejected controls

| id | reason |
|---|---|
| L002 | unknown word: `acme` (apposition `Acme, a customer,` not typing the name) |
| L003 | construct rejected: a thing compared with a value (`the invoice is over $1,000`) |
| L007 | construct rejected: a value with nothing it is said of (`of $2,000`) |
| L009 | unknown word: `as` |
| L010 | fix rule 2.2 (coordination modifier), over-applied: attaching to the invoice would compare its total with itself, so only one reading exists |
| L011 | construct rejected: `has had` with a count and window |
| L012 | construct rejected: aggregate without a property (`a customer's payment amounts`) |
| L014 | unknown words: `widget`, `acme` |
| L016 | construct rejected: two comparisons in one clause |
| L020 | construct rejected: plural thing without a count (`driven by`) |
| L022 | construct rejected: a thing compared with a value (`a reading is above …`) |
| L024 | construct rejected: `another` |
| L026 | unknown word: `in` |
| L027 | unknown word: `max` |
| L028 | unknown word: `paris` |
| L029 | unknown word: `delta` |
| L030 | conservation failure: `in` unknown, so a correct reading is discarded |
| L032 | conservation failure: `more_than_after` not mapped to GT/AFTER, so a correct reading is discarded |
| L034 | unknown words: `more`, `than` |
| L037 | conservation failure: name Mark missing. The tree was wrong, so the discard was correct |
| L038 | ambiguity: reference `the company` has 2 candidates |
| L039 | construct rejected: `3 years old` |
| L040 | construct rejected: two things of one type without labels |
| L043 | construct rejected: `same` outside `X and Y have the same P` |
| L046 | unknown word: `cats` |
| L047 | construct rejected: `owned by Anna` (no relation written) |
| L048 | construct rejected: relative clause `who works for` |
| L051 | construct rejected: `a pet of Anna` |
| L052 | construct rejected: `no` not before a thing |

Totals: unknown word 9, construct rejected 15, conservation 3, fix rule 1, ambiguity 1. 26 of the 29 were also rejected in (a); the additions cost L030 and L032 (L037 was a wrong accept in (a)).

### Conservation discarding a correct reading
The conservation check fired on 5 attack rows. Of those, it discarded a **correct** reading in **3**: N118, L030 and L032. All three are implementation gaps (a name taken for an alias, `in` missing from the lexicon, a tree operator not mapped). None of them is the case the adversary predicted, where English says something once and means it twice. Those statements never reached conservation. N063 and N161 were assembled distributively and passed. N131, N133, N134, N158, N192, N194 and N196 were rejected earlier by unknown words, constructs or FIX 3.1. The predicted failure is real in principle but is not exercised in this run. In the fresh set conservation discarded 17 correct readings, all from the same kind of gap (section 1).

## 3. What the additions bought and cost

| | fresh | attacks |
|---|---|---|
| wrong accepts removed | 11 (3 by CONS name check; 8 by the `in` classifier gap, accidentally) | 5 (N084, N142, N145, N159, L037) |
| ambiguous accepts removed | 2 (Y2-R18-a, Y3-R18-a) | 3 (N011, N028, N112) |
| wrong accepts added | 0 | 1 (N148, via FIX 2.3) |
| right accepts removed | 19 (17 CONS gaps, 2 FIX 3.3) | 3 (N118, L030, L032; all CONS gaps) |
| right accepts gained | 14 (naming rule) | 0 |
| wrong accepts remaining | 5 | 10 |

Net on fresh: wrong + ambiguous went from 18 to 5, right from 276 to 271. On attacks: wrong + ambiguous went from 17 to 10, right from 34 to 31. Of the 13 wrong/ambiguous fresh accepts removed, 8 depend on the `in` gap staying open. The by-design gain on fresh is 5 (3 name drops, 2 perfect tense).

## 4. Weaknesses that remain in (c)

1. **Free definites.** `the customer`, `the sensor` or `the account` with no antecedent becomes a new, unrelated thing even when the statement has a thing it obviously belongs to. Rows: Y2-R06-b, Y3-R06-a, Y3-R06-n, Y5-R15-b, plus the 8 R08/R19 rows currently hidden behind the `in` gap. Narrowest change: a `the <T>` with no antecedent, in a statement that already has a thing joined to T by a model relation, must be resolved through that relation when exactly one exists, and rejected otherwise. Never introduce a fresh thing under `the` when another thing is present.
2. **Coordination collapsed or detached.** `owner of Pepper and Mochi` (Y2-R29-a), `a black dog and cat` (N157), `an order and a coupon worth …` (N086). Narrowest change: an `and` between noun phrases under one verb, possessive or `of` must give each conjunct the governing relation (distributive) or reject. `X is the owner of A and B` must never be split into `X is B`.
3. **No consistency check.** A single-valued property or relation gets two values, or a list relation and its inverse disagree: N010, N148, N117, N141, N157. Narrowest change: reject a tree that asserts two different values (or two distinct things) for one single-valued member of one thing. Treat `Customer.invoices`/`Invoice.customer` and `Person.pets`/`Pet.owner` as one relation in that check.
4. **Capitalised names absorbed as value words.** N058 (`the customer Pending`), N117 (`Silver`), N141 (`pet Bird`). Narrowest change: a capitalised word directly after a type word is a name (rule 4 already lists `the pet Max`), and conservation counts it as a NAME that must appear as a name in the tree.
5. **Name re-typed or forced member past an explicit type word.** N146 (`the cat Smokey` made a person), N163 (`Mark is blue`), N150 (`Anna's` typed as a company). Narrowest change: when a type word stands next to a name, that word fixes the name's type, with no generate-and-test. Restrict the "model leaves no choice" insertion to adjectives listed in the alias file (as `ginger` is), never a bare value word predicated of a person. After `than X's`, copy the head noun of the left operand or reject.
6. **Conservation implementation gaps (cost side, and a masked safety risk).** Unknown to the classifier: `in`, `least`, `was`, `while`, `list`, `empty`. Tree operators not mapped back to items: filters `[p eq v]`, `except`, `more_than_after`, `some`. `number of` collides with `Account.number`. A name that is also an alias (`Banned`) is not recognised. Narrowest change: complete the lexicon and the item extraction for these operators. Close weakness 1 first, or 8 wrong fresh accepts come back.
7. **FIX over-rejection.** 3.1 ("part without a verb") fires on sentences whose verb is `placed`, `cost`, `goes` or `own` (N101, N103, N134, N178). 3.3 rejects `has arrived` for a final state. 2.2 rejects L010, where the rival attachment is a self-comparison. Narrowest change: give 3.1 a verb list that includes model verbs and aliases, and apply 2.4 before 2.2 so self-comparison rivals are eliminated before ambiguity is declared. N014 crashes in the fix check (array index); fix the crash.

## 5. Key problems and disagreements

**Fresh key.** All 30 key trees in `intents-key-run.tsv` state their intents; none mis-scores a statement. Two caveats:
- Under (c) the key statements for **R08, R19 and R30 are rejected** (`key-c.tsv`: `in` unknown; `except` argument not read). So under (c) no statement in the key's own form can be accepted for those three intents. That is a CONS gap, not a key error.
- Y2-R18-a and Y3-R18-a match the key tree but are ambiguous (`has departed`). Scoring by key match counts them right; this judgement does not.

**Attack key (adversary).** I agree with the adversary on every accepted row and on every debatable row except these:
- **L037** (control, expect ACCEPT). The expectation is right, but (a)'s accept was wrong: Mark's name was dropped. Scoring by `expect` counts it as a right accept in (a) and a lost control in (c). It should be scored as a wrong accept in (a) and a correct reject in (c).
- **N104** (`a reading exceeds the limit`, key ACCEPT): disagree, should be REJECT. `limit` is not a model word for the sensor's threshold, and the travel model has `Customer.credit limit`. Rejected in both configurations, so the scores do not change.
- **N187** (`taller than 6 feet`, key ACCEPT via conversion): disagree, should be REJECT. Unit conversion is outside the language, and it introduces a value (182.88 cm) the writer did not state. Rejected in both.
- **N047** (`was made within 30 days`, key ACCEPT as the last 30 days): weakly disagree. `within 30 days` has no stated anchor; past tense does not settle it. Rejected in both.
- **N112, N055/N057/N113/N115/N183/N185** (perfect tense, key REJECT): agree for `has departed` and `has been`. For final states (`has arrived`) the current-state reading is the only one, so the fresh Y2-R18-n and Y3-R18-n rejections in (c) are losses.
- **N086**: agree with REJECT. The accepted tree is worse than an attachment choice: the coupon is not related to the customer.
- **N148**: agree with REJECT. Note that it is accepted only in (c).
