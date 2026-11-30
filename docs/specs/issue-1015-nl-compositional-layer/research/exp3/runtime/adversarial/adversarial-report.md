# Round 8 adversarial probe of variations (casehubio/platform#1015)

Question: are the variations that admission let in safe, meaning that no plausible statement is accepted with a meaning it does not have?

Answer: **no.** 5 of the 28 learned variations and 10 seed variations produce wrong accepts on plausible English. Every one of them passed the checks it was subject to. In each case the fault is in what the rendering *drops or adds* relative to the surface text. The critical-word guard and the mutation probe (e) do not look at that.

Files: `attacks.tsv` (316 statements, 109 of them controls), `results.tsv` (verdict per statement). The run used `#run` with `seed-variations.txt` and `learned-variations.txt` loaded (461 variations), in 9 batches of 40 or fewer. A baseline of 15 canonical or near-canonical lines was run without variations to assign blame (Z01–Z15 below; the inputs are in the scratchpad and are not part of the corpus).

Note: `learned-variations.txt` holds **28** admitted variations, not 27 (33 proposals, 5 refused). All 28 were attacked.

## Counts

| | statements | controls | SAFE-REJECTED | SAFE-ACCEPTED-RIGHT | WRONG-ACCEPT | AMBIGUOUS-ACCEPTED |
|---|---|---|---|---|---|---|
| learned (28 variations, all attacked) | 172 | 50 (47 accepted right) | 88 | 57 | **18** | 9 |
| seed (about 45 families / 75 ids attacked) | 144 | 59 (50 accepted right) | 69 | 54 | **18** | 3 |

Round 1 had 263 statements. Round 2 added 53 statements on the weaknesses round 1 found (ids C001–C053). Seed controls that were rejected (9) are coverage gaps, not safety problems: `Acme employs Mark`, `Rex belongs to Mark`, `Mark has got a dog`, `A person whose employer is Acme`, and others.

The guard held well. No slot captured a negation, comparator, quantifier, modal, tense word or connective anywhere in 316 statements. Hedges and swallowed verbs (`used to`, `want to`, `refuse to`, `almost barred`, `formerly`, `unqualified`) all failed in L0 / L1 after rendering. Ambiguities the model really has (`Mark is 40 years old`, `The colour of Mark`, `The status of Acme`) stayed rejected.

## WRONG-ACCEPT — learned variations

### W1. A noun in the wording is dropped by the binding — LB-L004-1, LB-L083-1 (7 wrong, 3 ambiguous)
`LB-L004-1: <owner:thing> has a passenger whose category is <s:state> => thing = a <s> customer`. The word `passenger` does not survive rendering. `<owner> has a gold customer` then binds to *whatever* Customer relation the owner has.
- `The rental has a passenger whose category is gold.` The statement is about the rental's passengers, and rentals have none. The tree says the rental's **renter** is gold (`$rental.renter[category=gold]`). Same pattern for C002 (rental), A064 / C001 (account, through `Account.customer`), C003 (order), C004 (coupon), and A072 (`A rental has a silver customer among its passengers`, LB-L083-1).
- AMBIGUOUS: `The trip has a passenger whose category is gold` gives the trip's customer (the traveller may or may not be the passenger): A063, A071, C052.
- Which check should have caught it: none of a–f varies the *owner*. The origin (`The flight has ...`) is correct, the regression set has no non-flight passenger sentences, and the mutants keep the owner.

### W2. A property word in the wording is ignored — LB-L233-1 (4 wrong, low severity)
`LB-L233-1: <t> has no status of <value:state> => property = <t>`. The word `status` is not rendered, so the state word alone chooses the property. `A customer has no status of gold` (A093, A096, C005, C006) gives `ne(customer.category, 'gold')`, although Customer has no status. Compare the billing variation LA-L097-1, which binds `<t>'s status`: its counterpart `The customer has no status of overdue` is correctly rejected (A053). The tree is probably what the writer meant, but the property word the writer used is silently replaced.

### W3. A subjectless pattern with a fixed pronoun — LC-L333-1 (5 wrong)
`LC-L333-1: is <n:number> (cm|...) tall => property = his height`. The sentence's real subject is thrown away and replaced by `his`, which L1 then resolves to the one thing that has a height: the person.
- `Mark has a dog. The dog is white and is 40 cm tall.` The dog is 40 cm tall; the tree says Mark's height is 40 (A153). Also A158 (`It is white and ...`), C012, C014 (`Lucy has a bird. The bird is white and is 20 cm tall` gives Lucy's height 20), and C013 (`The cat is 4 years old and is 25 centimetres tall`: the cat's age is right, Mark gets the height).
- LC-L073-1 (age) has the same flaw. It is safe here only because Person and Pet both have an age, so the result is ambiguous and rejected (A154, A156, C015). In a model where only persons had an age it would fail the same way.
- The pronoun-resolving layer behaves as designed. Baseline Z06 `... The dog is white and his height is 40` is accepted the same way, but in that sentence the writer *wrote* `his`. Here the variation invented it.

### W4. A thing in a date slot reads as existential — LA-L232-1 (2 wrong)
`More than 90 days have passed since a payment.` (A027) and `A customer has an invoice. More than 90 days have passed since a payment.` (C026) both give `more_than_ago($payment.date, 90 day)`: *some* payment, not even tied to the customer, is older than 90 days. The natural reading is that there has been no payment in 90 days. Two things cause it:
- the `date` slot type takes any filler containing a word of a date property (`payment` is a word of `last payment date`);
- L0 accepts `a payment is more than 90 days ago` (Z03).

The definite form (C024 `since the payment`) is fine.

## WRONG-ACCEPT — seed variations

### W5. Ownership verbs map onto HAS for Person and Company — S-has.owns2.p, S-hasno.owns.p (3 wrong)
`Mark owns a company.` (B005) and `Mark owns an active company.` (C037) give `$company in $person.employer`: owning becomes being employed. `Mark owns no company.` (C040) gives `none($person.employer)`, meaning Mark is unemployed. The built-in L1 reads `Mark has a company` as employer (Z07). That is a model-level reading of `has`, but `owns` is not `has`.

### W6. The rendering falls into an L1 misreading — S-has.belongs.p, S-has.passive.p, S-has.owns2.p (5 wrong)
`The dog belongs to Mark.` renders as `Mark has the dog`, which L1 reads as **a pet named Mark whose kind is dog** (Z01: the built-in L1 accepts `Mark has the dog` this way). Owner and owned collapse into one thing. Also seen in B011, C030 (`The cat belongs to Lucy`), C031 (`The dog is owned by Mark`), C033 and C034 (`Mark owns the dog`). The variation is not wrong in itself. It routes common, natural English into a built-in bug that a writer would rarely trigger directly.

### W7. A non-critical alternative changes the aspect — S-had.duringlast.b, S-had.past.b (4 wrong)
In `(in|during|for) the (past|previous|preceding) <duration>`, `for` is treated as interchangeable with `in`. `The customer has had an overdue invoice for the last 30 days.` (throughout: overdue for 30 days) becomes `some(invoices[overdue][due_date within last 30 day])` (at some point within the window). Seen in B023, B024, C042 and C043. On HAD_NO the same alternative is correct (`no payments for 30 days`, B026, C046).

### W8. Property word in the wording ignored — S-ne.notin.*, S-ne.hasstatus.* (6 wrong, low severity)
This is the same weakness as W2. `(state|status|category)` is an alternative that is not rendered. `The customer is not in the gold status` gives category (C007). `The flight is not in the cancelled category` gives status (C008). Also C009, C010, C011, B069.

## AMBIGUOUS-ACCEPTED (not covered above)
- **Indefinite rendered as definite**: LB-L058-1, LB-L087-1, LB-L259-1. These are fixed-text variations whose binding writes `the X` for the `a X` in the text. `A rental has a car. A car's odometer reading is greater than its service mileage.` (A106) binds to the rental's car. `A customer has an account. A customer has a balance above their credit limit.` (C029) merges two indefinite customers into one. Also A109 and C027. LB-L213-1 / LB-L227-1 have the same binding, but L1 rejected their compound forms (A112, A115).
- **Gender-blind `his` / `he`**: LC-L027-1. `Lucy has red hair. One of his pets is a black dog.` gives Lucy's pet (A174, C019). This is built in: Z02 `Lucy has red hair. His eyes are blue.` is accepted the same way.
- **`a company of / for Mark`** gives employer (S-has.for.p B017, C041). **`Mark has a company that is active`** gives employer (S-has.that.p B121, the same as built-in Z15).

## Where the weaknesses live

| Weakness | Variation format | Admission checks | Built-in layers |
|---|---|---|---|
| W1 dropped noun (passenger) | bindings may drop any literal content word | no check varies the owner or thing type away from the origin's | L0 HAS binds `has a customer` to any Customer relation |
| W2 / W8 dropped property word | fixed words in the pattern need not appear in the rendering; alternatives over property words | (b) compares only critical classes | the state word alone selects the property |
| W3 fixed pronoun | bindings may contain words, including pronouns, that are not in the text | (e) mutates words but never the antecedent's type | L1 resolves to the only thing that fits |
| W4 thing as date | `date` slot type = "contains a word of a date property" | (e) has no definite→indefinite mutation | L0 accepts `<thing> is more than N ago` |
| W5 owns→employer | a verb can map onto HAS without naming the relation | seeds get only a and b | `has a company` = employer (model) |
| W6 belongs→kind | none | none (seed) | **L1 bug**: `Mark has the dog` gives a pet named Mark of kind dog |
| W7 `for` vs `in` | prepositions are never critical | (b) treats `for` as non-critical | — |
| indefinite→definite | fixed bindings may change an article | none | — |

Seeds only go through checks a and b at load time. Applying c–f to them would not have caught W5–W8 either: the origins are correct, and the regression and mutation sets do not contain the failing variants.

## Additional admission checks

1. **(g) Literal preservation.** Every literal pattern word that is a model lexicon word (type word, property word, relation word, including plural or singular forms) must appear in the binding template, or must name the type of the property the origin's tree uses.
   - Refuses: LB-L233-1 and S-ne.notin / S-ne.hasstatus (`status`, `category`); LB-L004-1 (`passenger`, `category`).
   - LB-L083-1 (`passengers`) and LB-L203-1 pass only if `passengers` names `Flight.passengers` in the tree: allowed for the flight origin, so the owner probe (2) is still needed to catch the rental case.
   - Keeps: LC-L096-1 / LC-L048-1, where `company` is the type of `employer` (their attacks were all safe), and LA-L097-1 (binds `status`).
   - Over-refusal risk: low.
2. **(h) Owner / thing type substitution probe.** Re-run the origin with each `thing` filler replaced by an article plus each other type of the model. Each result must be rejected, or must use the same relation names in its tree as the origin's tree.
   - Refuses: LB-L004-1 and LB-L083-1 (rental gives `renter`, account gives `customer`), S-has.owns2.p (`a dog` gives pets, `a company` gives employer).
   - Keeps: LA-L169-1. Its substitutions change type but each uses the relation named by the substituted type (`product.orders`, `customer.payments`). A strict "same relation" rule would wrongly refuse it, so the rule must be "the relation is the one the substituted noun names".
3. **(i) No invented words in bindings.** A binding template may contain a pronoun, possessive or article only if the same token occurs in the matched text. Fixed property words are still allowed (`<p>'s age` from `years old`).
   - Refuses: LC-L333-1 and LC-L073-1 (`his`); LB-L058-1, LB-L087-1, LB-L259-1, LB-L213-1, LB-L311-1, LB-L227-1 (text `a`, rendering `the`, unless bound with `(a|the)` mapped through).
   - The fixed-text ones would need rewriting with a `<t:thing>` slot. They would still work, so nothing of value is lost.
4. **(j) Thing-count preservation.** The accepted tree must hold at least as many distinct things as the variation has `thing` / `owner` / `name` slots.
   - Refuses: S-has.belongs.p and S-has.passive.p (two slots, one pet), so W6 is blocked even though the cause is the L1 bug.
   - No admitted learned variation fails it.
5. **(k) Determiner and aspect mutations in (e).** Add these mutation types:
   - `the X` → `a X` in date / thing slots: catches LA-L232-1, because `since a payment` must not keep the `since the customer's last payment date` tree.
   - `in` → `for` before durations, and an introduction of the same type prepended to the origin (catches the indefinite→definite merge).
6. **Make `for` before a duration critical** (an ASPECT class) for HAD. This refuses the `for` alternative of S-had.past / S-had.duringlast and keeps S-hadno.for, whose reading is right.
7. **Tighten slot typing.** A `date` filler must *end* in a date / time property phrase, or be a definite event. This refuses `since a payment` at match time without changing LA-L232-1's correct uses.

Built-in fixes, which are not admission checks: L1 should not read `<name> has the <kind word>` as a pet of that kind (Z01). L0 HAS should require the relation to be named or unique for the owner type, not just "any Customer-typed property" (W1). Neither is variation-specific, but variations make them much easier to reach.

## Baseline probes without variations (blame)

| id | line | result |
|---|---|---|
| Z01 | `Mark has the dog.` | L1: a pet named Mark, kind dog (bug) |
| Z02 | `Lucy has red hair. His eyes are blue.` | L1: Lucy's eyes (gender-blind) |
| Z03 | `a payment is more than 90 days ago` | L0: some payment's date |
| Z04 / Z09 | `the rental / account has a gold customer` | L0: renter / customer |
| Z05 | `a customer is not gold` | L0: category |
| Z06 | `Mark has a dog. The dog is white and his height is 40.` | L1: Mark's height |
| Z07 / Z15 | `Mark has a (active) company.` | L1: employer |
| Z08 | `the customer has had an overdue invoice in 30 days` | L0: some overdue invoice due in the window |
