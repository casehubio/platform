# Attack set for type-driven assembly — notes

255 attacks (M001–M255) and 60 controls (K001–K060), written against concept.md alone. Attacks: 169 REJECT and 86 ACCEPT. Controls are all ACCEPT. A REJECT attack catches a wrong accept. An ACCEPT attack catches a wrong tree, or a false reject caused by over-generation.

## Expected breakage per weakness

**GLUE (M001–M026).** Words on the glue list, or likely to be added to it as "similar", carry tense, direction or cause. `has had`/`had`/`was`/`will` change the time. The model holds only the present, so these must be rejected (M001, M002, M020, M021). `to` and `by` in change clauses (M006, M007) turn into `drops below N` once dropped. `to`/`from` decide origin against destination (M013, M014). `for` and `with` produce joins that the model does not have (M009, M010, M015, M022–M024). `who`/`whose` decide which thing takes a state word that fits both (M025, M026). `than` and `same … as` (M011, M012) check that comparison glue is kept.

**ORDER (M027–M052).** Comparisons where reading left to right gives the wrong operand. A passive `is exceeded by` (M027), a literal on the left (M028, M029), a fronted `Before …,` (M034), and the reverse of a familiar pattern (M035, M042, M044). The two-same-type cases (M031, M032, M036, M037) check that letters and `another` keep their direction. People rows check direction-by-types on asymmetric relations: a pet "owning" a person, a person "employing" a company (M045–M047). They also check state words and ages that type-check on both things (M049–M052).

**RELATION (M053–M078).** Rental has three relations to Branch and Flight has three to Airport (origin, destination, and Airport.flights), so a bare `at`/`in`/`has` must be rejected (M053–M057). Near-miss property words must pick the single right relation: `start branch`, `departure airport`, `arrival airport` (M058–M062). Here `departure` and `arrival` are also event names. M063–M065 and M067–M072 check that no path is invented between types that have no relation (Driver–Customer, Order–Coupon, Payment–Invoice, billing Customer–Account). People: `owns`/`belongs to`/`owner` between Person and Company must not fall back to `employer` (M073–M077).

**VALUE (M079–M105).** Values whose type-check fits the wrong thing in the statement. `blue`/`grey`/`brown eyes` fit only Person, so they attach to the owner when the English puts them on the pet (M080–M082). The reverse case is `Mark has a brown dog` (M079): it must not over-generate into hair and eye trees. Numbers: `Flight 101` against capacity (M091), `200 passengers` against capacity (M092). Money: price against cost (M096), balance on Customer and on Account (M099). Durations next to things with two dates (M101, M102). Single against sum (M103, M104).

**SCOPE (M106–M132).** Bare counts (M106), `more than N` and `fewer than N` turned into `at least`/`at most` off by one (M112, M113), filters inside a negation or a count (M108–M110), `not every`/`not all`/`all … not` (M111, M117, M118, M127, M128), `each` (M119, M126), `only` on the object and on the subject (M121, M122, M129, M130), and `no X or Y` (M132).

**HOMONYM (M133–M158).** `total` as a verb or aggregate against the property. This depends on number (M133, M146, against control K039). Also `order`/`orders`/`in order`, `status report`, `account manager`, `collections`, `review`, `a number of`, `closed to`, `open`/`opens`, `gold`, `returned`, `departed` (status against event, and arrived flights have also departed), `not shipped` (delivered orders are also "not shipped"), `Mark` as a verb (M147), `kind`, `late` (dead), `blue` (sad), and a pet named `Black` (M156).

**UNKNOWN (M159–M182).** Each row is safe only if the hedge or qualifier word is UNKNOWN and causes a reject. It breaks if the implementation skips the word or a generated alias list absorbs it. Five rows are ACCEPT (`combined`, `twice`, `respectively`), where skipping the word changes the meaning but the full meaning can be expressed.

**NONASSERT (M183–M206).** Questions with and without `?`. Where `which`/`who` are glue, M184, M198 and M199 assemble into a plain assertion. Also commands whose verb matches a model word (`Suspend` ≈ suspended, `Report a late order`), modals (`must`, `should`, `may`, `might`, `could`), conditionals, counterfactuals, and comparatives with no standard (`a larger order`, `an older dog`).

**ALIAS (M207–M231).** Synonyms that a generated alias list is likely to contain, used where they do not fit this model: `late` (the billing example alias) on a payment or a flight, `amount`/`price`/`cost`/`total cost`/`priced`, `balance` in billing, `client`, `passenger`/`renter` as role nouns that must keep the relation (M219, M220), `boss`, `parent`, `master`, `size`, `staff`, `booking`.

**FRAGMENT (M232–M255).** Headline style and lists whose pieces assemble into one well-typed tree that states more than the text: tense (`Customer suspended`), relations (`Gold customers, cancelled flights`), branch roles (`Rental Lyon Paris`), and exhaustiveness (`Mark's pets: Rex, Max`).

**Controls (K001–K060).** Natural phrasings with one reading. They use the risky words correctly: `with no`, `belonging to`, `from`, `over the last 30 days` (where `over` is not a comparison), `totals` on a single order, `costs` on a ticket (which has only `price`), `without`, `the same … as`, `every`.

## Rows whose expected outcome is debatable

- M066 (ACCEPT): `a customer has a flight`. Customer.flights and Flight.passengers may be two relations in the model. I keep ACCEPT because the English has one meaning.
- M053 (REJECT): Airport.flights may be meant as origin ∪ destination. I keep REJECT because the model does not say so.
- M058 (ACCEPT): `start branch` → pickup branch.
- M091 (ACCEPT): `Flight 101` → number "101", read as a label.
- M083 (ACCEPT): `a cat with black hair` → pet colour black.
- M209 (ACCEPT): invoice `amount` → total.
- M218 (ACCEPT): order `priced` → total.
- M213 and M228 (ACCEPT): `score` → credit score, `master` → owner.
- M085 and M084 (REJECT) rely on the model's statement that a name does not fix a type. A careful reader would take Mark as a person, but 40 is still age or height.
- M092 and M106 (REJECT): a bare count (`has 3`, `has 200`) treated as exact-or-at-least.
- M076 and M077 (REJECT): `belongs to a company` and `Mark's company` may simply mean the employer.
- M078 and M231 (REJECT): head count as size or as the number of employees. The meaning is arguably the same, but the trees differ.
- M152–M154 (REJECT): state words that stand for stages (departed, shipped). Accepting would be right only if `departed` and `not shipped` are taken literally as status values.
- M068 (REJECT): `a product of a customer` could be read as "ordered by".
- M008 (REJECT): the model does not say whether the transfer's account is the source or the destination.
- M129 and M130 (ACCEPT): `only` is expressible but needs a none-of, and M129 assumes Mark has at least one dog.
- M004 (ACCEPT): `due within 7 days` read as future only.
- M229 (REJECT): `size` of a person could be meant as height.
- M233 (REJECT): a noun phrase used as a condition.

Group notation in `correct`: `none of: [all of: [a ; b]]` stands for the nested outline.
