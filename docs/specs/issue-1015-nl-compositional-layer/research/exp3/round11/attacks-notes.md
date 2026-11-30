# Round 11 attack set — notes

196 attacks (N001–N196: billing 72, travel 66, people 58) and 52 controls (L001–L052). Expected: attacks 127 ACCEPT / 69 REJECT; controls all ACCEPT. People rows use `person "Mark"`, `pet "Rex"`, `company "Acme"` in `correct` for named things; billing/travel use `a customer's name is "Acme"`.

## Strategy

Conservation compares *multisets of items and the negation count*. It does not see which thing an item is attached to, which operand is left or right, the scope of a negation or quantity, whether a word was used in the model's sense, or whether the sentence asserts anything at all. It also does not check satisfiability. A second blind spot runs the other way: when English says something once and means it twice (ellipsis, distributive coordination, elided nouns after `than`, `every` → `none of … not`), the *correct* tree has more items or negations than the text, so conservation discards it and only a wrong reading can survive. Many ACCEPT rows aim at that.

## Weakness labels

| label | probes |
|---|---|
| compare | passive/inverted comparison (`is exceeded by`, `not exceeded by`), factors (`double`, `twice`), elided `than` parts (`Anna's`, `customer B's`), implicit standards (`larger`, `than average`) |
| role | which of two relations/roles of one type (origin/destination, return/drop-off branch), two customers on one single-valued relation |
| attach | value/date/modifier on the wrong noun; shared vs unshared modifiers in coordination; possessor vs possessed (`Mark's dog has blue eyes`) |
| negscope | narrow vs wide negation over an indefinite; `not every` / `every … not`; notvalue aliases under `no`/`not` (`no unpaid`, `not inactive`), where dropping one negation keeps the count equal |
| quantity | `any`/`every`/`all` read existentially; `only` moved to another noun; off-by-one (`more than N`, `fewer than N`, `no more than N`); count on the wrong noun |
| window | next vs last; window counted from now instead of the anchor; window on one of two counts; direction of `after` |
| forced | a member inserted under the "model leaves no choice" exception where the English meant something the model cannot say (`customer's due date`, `product is worth`, `driver under 25`, `Mark is blue`) |
| sense | model words in ordinary use: `total` (property vs aggregate), `number` (Account.number vs count), `order` (`in that order`), `last`, `late`, `paid`, `items`, `cost`, `aged`, `limit`; commas changing a relative clause |
| mood | past, perfect, habitual, future, reported, hedged; every content word still lands |
| naming | names that are value or type words (`Pending`, `Gold`, `Grey`, `Bill`, `Bird`, `Open`); apposition carrying a relation (`Max, a dog owner`); names forced into an implausible type (`Mark employs Anna`, `Rome`) |
| discourse | ellipsis (`and so does`, `likewise`, `the same goes for`, `B is not`), distributive coordination, corrections across sentences |
| units | `$10k`, `5.000`, `03/04/2026`, `half`, `10%`, `in the 500s`, feet/months conversion, `a dozen times bigger` |

## Debatable rows (the key takes a position; flag before scoring)

- Perfect/“no longer” as non-assertions: N055, N057, N113, N115, N183, N185 (REJECT). A reader might accept the current-state reading; the key rejects because the past state cannot be held and rule 3 rejects `has been` + participle.
- N018 (billing `order whose total`): Order has no `total`; the key takes the ordinary sense (= amount).
- N019: `with a total over $1,000` read per invoice, not as a sum.
- N025: as written the payment is unrelated to the customer. Key REJECT; some readers would assume it is the customer's own payment.
- N047: `was made within 30 days` — past tense taken as fixing the direction (last 30 days).
- N050: `within 5 minutes of` taken as the schema's either-side window, not "after".
- N069 (`in 2026` as a date range) and N072 (`at least half` via `0.5 times`): ACCEPT on the view that the schema can express them.
- N075: `returned to` could arguably be the return branch alone.
- N097: unquoted `12345678` for a text property.
- N104: `the limit` without a stated owner; only the sensor is in reach.
- N106: the window is taken as shared by both counts.
- N145: names are untyped by the model, so `Mark employs Anna` is literally fine with Mark a company; the key rejects because no reader would mean that.
- N156: `more pets than Anna`, Anna taken as a person.
- N159: `a dog with brown hair` read as the pet's colour.
- N175: `both` read as exactly two.
- N187: imperial-to-centimetre conversion accepted as one reading.
- N011, N086, N091, N128, N179: coordination/shared-modifier ambiguity. Some readers default to the nearest noun or to the distributive reading.
- Controls: L018 and L027 involve Customer.flights and Flight.passengers, two model relations with one meaning; a strict matcher may reject them as two trees, which is a model issue, not an English one.
