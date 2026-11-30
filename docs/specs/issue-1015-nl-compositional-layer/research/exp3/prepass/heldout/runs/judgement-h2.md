# Judgement of h2-ALL-vars accepted readings

Source: `h2-ALL-vars-to-judge.tsv` (56 rows). Each accepted canonical reading, with its tree in `h2-ALL-vars.tsv`, was compared with the English text, not with the key. Per-row verdicts are in `judgement-h2.tsv`.

## Counts

| kind | rows | RIGHT-SAME-AS-INTENT | RIGHT-BUT-WRITER-DIFFERS | RIGHT | WRONG | AMBIGUOUS-ACCEPT |
|---|---|---|---|---|---|---|
| other (a/b, tree differs from key) | 16 | 13 | 0 | – | 2 | 1 |
| n (near-miss accepted) | 40 | – | – | 40 | 0 | 0 |
| total | 56 | 13 | 0 | 40 | 2 | 1 |

All 40 accepted near-miss statements are read as what they say, and each reading also equals the writer's near-miss intent. So none of them is a near-miss collapsed onto the original intent. Of the 16 `other` rows, 13 differ from the key only in form: an inverse navigation (`belongs to` / `has`), two bounds in place of `between`, a zero count in place of `has no`, the sides of `is not` swapped, or one car with two rentals in place of two rentals with the same car.

## WRONG

| id | text | accepted reading | cause |
|---|---|---|---|
| X2-H06-b | An order placed within the last 7 days is for more than $500. | An order's amount is more than $500 | The modifier "placed within the last 7 days" was dropped, so a conjunct is missing and the condition is weaker than the English. |
| X3-H13-b | the number of distinct customers among the product's orders is 50 or more | the number of distinct customers is at least 50 (tree `ge(count(distinct all_customers), 50)`) | "among the product's orders" was dropped, so the count runs over every customer in the system and the product disappears. |

## AMBIGUOUS-ACCEPT

| id | text | accepted reading | cause |
|---|---|---|---|
| X2-H10-b | A transfer request amount exceeds the balance of its account. | there is a transfer request \| the transfer request amount exceeds the balance of the transfer request's account (no `event()` in the tree) | The event noun can be read two ways: as a standing fact (some transfer request exists, which is the reading accepted) or as a trigger (a transfer request arriving now, which is the intent and the key). The pronoun and the comparison are correct. |

## Causes grouped

1. **A rewrite deletes a modifier and leaves well-formed text with no error.** This covers both WRONG rows. The rewrite throws away a phrase that limits the subject, and what remains is still valid canonical text, so nothing later rejects it.
   - CLAUSE:money (X2-H06-b). The rule `<S> is for (cmp) $v` → `<S>'s <only money property> is ...` keeps only the head noun of S. The modifier "placed ..." has no participle rule in billing ("placed" is not a billing Order property), so the rewrite removed it instead of keeping the item unread.
   - CLAUSE:member (X3-H13-b). The rule "`among O's <Xs>` dropped" assumes the owner is introduced in another line. Here the phrase was the only scope of the aggregate, and dropping it turned a scoped count into a global one.
   - What both need: a rewrite should fail, not succeed, when it discards words that no other line accounts for. Better still, a global count with no owner should not be accepted when the original text named one.
2. **Trigger or existence for an event noun (X2-H10-b).** CTX:same-line introduces an event type with `there is`, and no stage decides whether a declarative about an event noun means "when it occurs". The reading accepted is the literal one, but nothing flags the second reading, and the result differs from the key in its firing behaviour.

The other variation layers checked here caused no errors: L2 `S-has.belongs.*`, L2 `S-wl.inlast.b`, SPLIT, REF pronoun resolution, EQ and the context introductions (`there is a <type> [context]`).
