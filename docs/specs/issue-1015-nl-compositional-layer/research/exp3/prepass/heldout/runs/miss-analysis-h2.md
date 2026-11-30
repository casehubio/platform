# Held-out run h2 — miss analysis (casehubio/platform#1015)

Why 262 of the 480 held-out `a` / `b` statements did not match the key tree in run h2 (all stages, seed + learned variations), what stops each one first, and whether the failure is overfitting of the round 9 rules to the development set. Per-statement result: `miss-categories-h2.tsv` (id, category, group, note).

The 262 are the 246 rows of `h2-rejected.tsv` plus the 16 statements that h2 accepted with a tree other than the key's (`h2-ALL-vars.tsv`; 14 of these 16 have the intended meaning, 2 are wrong accepts). 218 + 246 + 16 = 480.

## Results

### Groups (first blocker)

| Group | FREE a | FREE b | SCHEMA a | SCHEMA b | total |
|---|---|---|---|---|---|
| G1 implemented stage, rule did not generalise | 14 | 26 | 1 | 8 | **49** |
| G2 needs a mechanism listed as not implemented | 18 | 29 | 0 | 1 | **48** |
| G3 construct absent from the development set | 41 | 41 | 36 | 38 | **156** |
| G4 schema-legal text refused by the checker | 0 | 0 | 0 | 0 | **0** |
| G5 paraphrase, ambiguity or writer error | 0 | 7 | 0 | 2 | **9** |
| misses | 73 | 103 | 37 | 49 | **262** |
| hits (key tree) | 47 | 17 | 83 | 71 | **218** |

Three findings stand out.

- **The gap is mostly one construct, not overfitting.** 140 of the 262 misses are the fact items H29–H40, where the writer states which type a proper name has (`Globex is a company.`, `The pet Max is 12 years old.`, `company "Globex" is inactive`). The matcher has no reading for any form of that construct. Only 4 of the 144 fact a/b statements match. The development set had one meaning that needed a name's type (P09), and no writer typed the name there in a form other than W5's `a person's name is "Anna"`.
- **On condition items, the schema writers' rules generalised.** H01–H28 are the billing and travel conditions.
  - SCHEMA a matches 83 of 84 and SCHEMA b 71 of 84 (development, in-sample: 97.5% and 91%).
  - 8 of the 14 SCHEMA misses on conditions are accepted with the intended meaning in a tree the fingerprint does not unify.
  - So the right-meaning rate is 84 / 84 for a and 78 / 84 for b.
- **The free writers' rules did not generalise.** On conditions, FREE matches 45 / 84 (a) and 15 / 84 (b), against 76% and 56% in-sample. The 108 FREE condition misses are spread over 24 categories.

G4 is empty. No held-out text that the schema permits was refused by the checker. Every schema-writer statement that was rejected uses a form the schema does not list. The 8 schema-legal texts among the misses were all accepted, with an equivalent tree that the fingerprint does not unify (FP-HAS-NAV, FP-COUNT-FILTER, BETWEEN).

### Categories

Order of "first blocker" (as in runtime/runs/miss-analysis.md): paraphrase and writer errors first, then item structure, clause structure, lexical wording, references, fingerprint. Category names reuse the round 8 names where they fit (PAIR, AGG, CMP-WORDING, TENSE, PARA, NONE-OF, LEX).

| Category | Group | n | FREE a | FREE b | SCHEMA a | SCHEMA b | Examples |
|---|---|---|---|---|---|---|---|
| NAME-TYPE-APPOS — type given in apposition: `the <type> <Name>`, `<Name>, a <type>,` | G3 | 70 | 33 | 24 | 0 | 13 | X2-H30-a `The pet Max is 12 years old.` · X1-H33-b `Initech, a company, is the employer of the person Kate.` |
| NAME-TYPE-SENTENCE — `<Name> is a <type>` as its own sentence or clause | G3 | 46 | 1 | 10 | 24 | 11 | X4-H29-a `Globex is a company. The status of Globex is inactive.` · X6-H36-a `Vandelay is a company. Vandelay's size is 40. Vandelay is active.` |
| NAME-TYPE-QUOTED — `<type> "<Name>"` used like a letter label (X5 only) | G3 | 24 | 0 | 0 | 12 | 12 | X5-H29-a `company "Globex" is inactive` · X5-H35-a `the age of person "Hugo" is 52. …` |
| PAIR — two things of one type in one clause | G2 | 12 | 6 | 6 | 0 | 0 | X1-H16-a `A customer has two different invoices with the same total and the same due date.` · X3-H27-b `the same car is on two open rentals` |
| FP-HAS-NAV — accepted, same meaning; `has` / `belongs to` gives `has(x, y)` where the key navigates the path | G1 | 10 | 1 | 4 | 1 | 4 | X3-H08-b `an overdue invoice belongs to a customer whose credit score is below 400` · X4-H23-a `a rental has a car; the country of the car is not the country of the pickup branch of the rental` |
| LEX-VERB — verb or adjective for a property (`is worth`, `costs more than`, `started`) | G2 | 8 | 0 | 8 | 0 | 0 | X1-H18-b `Some coupon is worth more than 100 dollars.` · X2-H20-b `An item costs more than its price.` |
| MOD-SUBJECT — relative / `with` / money modifier on the subject, before the verb | G1 | 8 | 0 | 8 | 0 | 0 | X1-H09-b `Some customer who is active has a credit score under 600, …` · X1-H22-b `Some rental is still in reserved status, with a start date over two days ago.` |
| LEX-PLACE — value given by place (`is in France`, `in a different country from`, `is in the category "software"`) | G2 | 8 | 2 | 6 | 0 | 0 | X1-H19-b `Some branch is located in France.` · X1-H23-a `A rental's car is in a different country from the rental's pickup branch.` |
| AGG — aggregate wording (`add up to`, `the total amount of the product's orders`) | G2 | 7 | 5 | 2 | 0 | 0 | X1-H12-a `A product's orders dated within the last 7 days add up to more than $100,000.` · X3-H26-a `the total cost of the order's items is greater than the order's total` |
| CMP-WORDING — comparator / change / absence wording outside EQ's list | G1 | 7 | 2 | 4 | 0 | 1 | X5-H13-b `… is not under 50` · X1-H15-a `An active customer has placed no orders in the last 180 days.` |
| EVENT — event clause with an attribute, or an event named as a noun | G3 | 6 | 3 | 3 | 0 | 0 | X3-H10-a `a transfer is requested with an amount greater than the balance of its account` · X2-H04-b `There is a password reset request.` |
| PARA — needs real paraphrase | G5 | 6 | 0 | 6 | 0 | 0 | X1-H25-b `Some flight carries a passenger count larger than its capacity.` · X3-H24-b `a scheduled flight departs from an airport in Japan` |
| DISTINCT — distinct count written as a verb or relative | G3 | 5 | 3 | 2 | 0 | 0 | X1-H13-a `A product has been ordered by at least 50 different customers.` · X2-H13-a `The number of distinct customers who have an order for the product is at least 50.` |
| NONE-OF — negated membership the member rule does not take | G1 | 5 | 4 | 0 | 0 | 1 | X2-H28-a `The rental status is open and none of the rental's drivers is qualified.` · X1-H14-a `…, and no invoice of that customer is overdue.` |
| VALUE-FORMAT — unquoted text value, `5,000 dollars` | G2 | 4 | 2 | 2 | 0 | 0 | X1-H03-a `A product has category software.` · X1-H02-b `Some payment is for more than 5,000 dollars.` |
| COORD-GAP — second conjunct is only comparator + value | G1 | 4 | 2 | 2 | 0 | 0 | X1-H05-a `An invoice has a total that is at least $500 and at most $1,000.` · X2-H05-a `The invoice total is at least $500 and at most $1,000.` |
| COUNT-WINDOW — counted head with a window but no property filter | G1 | 4 | 2 | 1 | 0 | 1 | X5-H11-b `a customer has at least 4 payments in the last 30 days` · X2-H11-a `The customer has at least 4 payments with a date in the last 30 days.` |
| PREP-ATTACH — `passengers on the flight`, `items in an order`, `orders for the product` | G2 | 4 | 2 | 2 | 0 | 0 | X2-H25-a `The number of passengers on the flight is greater than the flight capacity.` · X3-H26-b `the sum of the costs of the items in an order exceeds the order's total` |
| TENSE — `has been returned`, `made … payments` | G2 | 3 | 0 | 3 | 0 | 0 | X2-H17-b `A rental has been returned.` · X1-H11-b `Some customer made four or more payments in the last thirty days.` |
| COUNT-VS-PROP — `has more <Xs> than its <property>` | G3 | 3 | 1 | 2 | 0 | 0 | X1-H25-a `A flight has more passengers than its capacity.` (X2-H25-b, X3-H25-b identical) |
| REL-QUANT — relative clause on a counted or negated head | G1 | 3 | 2 | 1 | 0 | 0 | X1-H28-a `An open rental has no driver who is qualified.` · X3-H11-a `the customer has at least 4 payments whose date is in the last 30 days` |
| FRAME — leading frame other than `For a <type>,` | G1 | 2 | 0 | 2 | 0 | 0 | X1-H10-b `Whenever a transfer is requested, its amount exceeds the account balance.` · X1-H14-b `At the moment a customer changes to suspended status, …` |
| BELONGS-TO — finite `belongs to a <state> <type>` | G1 | 2 | 1 | 1 | 0 | 0 | X1-H21-a / X2-H21-b `A late order belongs to a gold customer.` |
| WRONG-ACCEPT — accepted with a wrong meaning | G1 | 2 | 0 | 2 | 0 | 0 | X2-H06-b `An order placed within the last 7 days is for more than $500.` · X3-H13-b `the number of distinct customers among the product's orders is 50 or more` |
| LEX-COMPOUND — `<type> <property>` compound | G2 | 2 | 1 | 0 | 0 | 1 | X2-H24-a `… the flight's origin airport country is "Japan".` · X5-H10-b `… exceeds the account balance of the transfer request` |
| BETWEEN — accepted, same meaning; `at least` + `at most` lines vs key `between` | G3 | 2 | 0 | 0 | 0 | 2 | X5-H05-b `an invoice's total is at least $500. The invoice's total is at most $1,000` · X6-H05-b |
| WRITER-GLOSS — summary sentence and a colon before the statement | G5 | 2 | 0 | 0 | 0 | 2 | X5-H06-b `… The order is placed within the last 7 days: the date of the order is within the last 7 days` · X5-H14-b |
| MONEY-VERB — `<thing> exceeds $v` | G1 | 1 | 0 | 1 | 0 | 0 | X2-H02-b `A payment exceeds $5,000.` |
| WRITER-UNANCHORED — `the car` with no rental introduced | G5 | 1 | 0 | 1 | 0 | 0 | X2-H23-b `The country of the car is not the same as the country of the pickup branch for the rental.` |
| FP-COUNT-FILTER — accepted, same meaning; zero count with `qualified equal to yes` | G1 | 1 | 0 | 0 | 0 | 1 | X4-H28-b `a rental is open; the number of drivers of the rental with qualified equal to yes is 0` |

The G3 constructs that the development set lacked:
- **Name typing.** 140 statements. H29–H31, H35 and H36 cannot be stated without it, because their properties (status, age) are shared between types. The other seven fact meanings could be stated without it, but writers typed the names there as well: 82 of the 140 are in such meanings.
- **Attribute on an event, event as a noun.** 6 statements. The development set had one event (withdrawal, `occurs`).
- **Distinct count.** 5 statements.
- **Count compared with a property.** 3 statements.
- **`between`.** 2 statements; another 4 have it behind COORD-GAP.

The billing and travel meanings without these constructs look like the development meanings: has-relations, counts, sums, a pair, navigation, absence.

### G1 — rules that did not generalise

Each rule below is implemented. The held-out wording differs from the development wording in the way stated.

| Rule (stage) | n | What was different | Examples |
|---|---|---|---|
| FP normalisation: no unification of `has(x, y)` with the navigated thing | 10 | `belongs to` (via seed S-has.belongs), `has a car` for a single-valued property, invoice-centred instead of customer-centred. The gap was already visible in development run 6 (W1-B06-b, W2-P21-b) and was left open. 5 of the 10 are schema-legal text. | X1-H08-a `An overdue invoice belongs to a customer whose credit score is below 400.` · X6-H27-b `a car has a rental A. The car has a rental B. Rental A is open. Rental B is open.` |
| CLAUSE heads only after the last verb (trade-off #8) | 8 | Modifier on the subject: `Some customer who is active has …`, `An active customer with a credit score under 600 …`, `an order of more than $500 was placed`, `Some order whose status is late …`, `Some rental is …, with a start date …` | X1-H09-b · X1-H21-b `Some order whose status is late was placed by a customer in the gold category.` |
| EQ closed list | 7 | `is not under` (the list has `not less than`); `between … inclusive`; `is newly suspended`; `has placed no orders in` (the had-no rule takes only `has no X in`); `has not placed any order in` (the not-any rule takes only `have / own / hold`) | X5-H13-b `… is not under 50` · X3-H15-b `an active customer has not placed any order in the last 180 days` |
| CLAUSE member rule (NONE-OF) | 5 | `none of O's Xs is <yes/no property>` (the rule takes state words only); `no invoice of that customer is overdue`; `there is no order by the customer with a date in …` (the rule takes `of` and state words only) | X3-H28-a `the rental's status is open and none of the rental's drivers is qualified` · X2-H15-a `The customer's status is active and there is no order by the customer with a date in the last 180 days.` |
| CLAUSE counted-head rewrite needs a `with <property> <cmp>` filter | 4 | Window only (`at least 4 payments in the last 30 days`), window as `with a date in`, participle inside `the number of the customer's payments dated within`. Development B17 always had a filter. | X1-H11-a `A customer has at least four payments dated within the last 30 days.` · X2-H11-b `The number of the customer's payments dated within the last 30 days is 4 or more.` |
| CLAUSE coordination gapping | 4 | Conjunct of comparator + value only (`and at most $1,000`). With the subject repeated the line is accepted, and gives the BETWEEN tree. | X3-H05-b `an invoice has a total of at least $500 and at most $1,000` · X1-H05-b |
| CLAUSE relative clause never split off a quantified head | 3 | `at least 4 payments whose date …`, `no driver who / whose …`. The with-rule has an in-place rewrite for counted heads; the relative rule has none. | X1-H28-a `An open rental has no driver who is qualified.` · X3-H28-b `an open rental has no driver whose qualified is yes` |
| REF frame `For a/an/some <type>,` | 2 | `Whenever …,` and `At the moment …,` | X1-H10-b · X1-H14-b |
| CLAUSE participle `belonging to` / seed S-has.belongs | 2 | Finite `belongs to a gold customer` with nothing after it | X1-H21-a · X2-H21-b `A late order belongs to a gold customer.` |
| CLAUSE money rule | 1 | `<thing> exceeds $v` (the rule takes `is for $v` and `<head> of / over $v`) | X2-H02-b `A payment exceeds $5,000.` |
| FP count normalisation | 1 | Count 0 with `qualified equal to yes` filter vs `has no qualified drivers` | X4-H28-b |
| WRONG ACCEPT: CLAUSE money `<S> is for $v` and member `among O's Xs` dropped | 2 | Money: the subject was cut to its head and the participle `placed within the last 7 days` was lost, so the statement was accepted as amount > $500 only. Member: `among` was dropped together with its scope, so it was accepted as "the number of all distinct customers ≥ 50". Both are soundness defects of rules written for development wording. | X2-H06-b · X3-H13-b |

G1 problems found behind another blocker (in the notes column of the tsv, not counted above):
- **REF.** `that <type>` is not handled as a reference (X1-H09-b, X1-H14-a, X1-H14-b), nor is `its own` (X1-H20-b).
- **CLAUSE has-attribute rule.** It does not fire on a type-labelled subject: `pet M has an age of 12` is rejected, while `Max has an age of 12` is accepted (X5-H30-a, X5-H31-a, X5-H35-b). It also does not fire with a bare value (`has age 12`).
- **`has red hair`.** It is read only with a name as subject, not with `X's owner` (X4-H34-b).
- **EQ.** It never rewrites `zero` (X5-H32-b). Its is-empty rule takes only the possessive form (X4-H32-b).
- **Member rule.** It does not take the kind noun in `exactly 3 of Hugo's pets are cats` (X4-H37-b).
- **FP count normalisation.** It does not unify `number of pets with kind equal to cat is 3` with `has exactly 3 cat pets` (X4-H37-a, X4-H38-a).

### Name typing: what is behind it

To see what else blocks the 137 fact misses that carry an explicit typing phrase, the typing was rewritten mechanically into the key's labelled lines and each statement was run again:
- the phrases rewritten were `there is a company G. company G's name is "Globex".`, then `company G` for every later mention of the name;
- the 3 statements that type a name with a state or kind word (`Globex is an inactive company`, `Vandelay is an active company with 40 …`, `Luna, a cat, …`) were not rewritten.

| | key tree | other tree | still rejected | not rewritten |
|---|---|---|---|---|
| SCHEMA a (36) | 32 | 2 | 2 | 0 |
| SCHEMA b (36) | 26 | 0 | 10 | 0 |
| FREE a (34) | 15 | 0 | 18 | 1 |
| FREE b (34) | 8 | 0 | 24 | 2 |

For the schema writers, name typing is almost the only blocker. Every remaining schema case is in the G1 list above, or is a `works for` / `owns` / `has the pet` verb between two named things (G2: `X has the Y` is not implemented). The free writers' remaining failures are the same mix as on condition items:
- has-attribute with a bare value: `has age 12`, `has size 40 and status active`;
- `employs nobody`, `owns three cats`, `none of Dan's pets is a dog`;
- long multi-sentence items with pronouns (`his` / `her` / `its`) or several names, 16 of which reach the 10 s cap after the rewrite.

### Estimate: SCHEMA-writer first-choice (`a`) statements

This is an estimate, built from the classification and the probe runs above. It assumes a fix changes nothing else.

| | matched of 120 |
|---|---|
| now (h2) | 83 (69%) |
| G1 and G4 fixed | **84 (70%)**: G4 is empty, and G1 holds one SCHEMA-a statement (X4-H23-a, a fingerprint gap) |
| … and name typing (G3) read as the key's labelled lines | about 118–120 (98–100%): +32 key tree, +2 needing FP count normalisation (G1), +2 needing the has-attribute rule on labelled subjects (G1) |

So for SCHEMA `a`, fixing G1 and G4 is worth almost nothing on this set. The schema-writer gap on held-out text is the name-typing construct. The schema gives no form for it, so the decision is a schema decision first and a rule second. Candidate forms are the key's labelled lines, `a company's name is "Globex"; the company is inactive` (accepted in development for W5-P09), or a new `<Name> is a <type>` clause.

### Does more rule-writing converge?

**For schema-guided text it has converged, apart from one construct.**
- On held-out conditions the schema writers reach 83 / 84 (a) and 71 / 84 (b) on the key tree, and 84 / 84 and 78 / 84 by meaning.
- That is at or above the in-sample development rate.
- Their 14 condition misses are fingerprint equivalences (8), two writer glosses, and four forms outside the schema (COUNT-WINDOW, NONE-OF, `is not under`, LEX-COMPOUND).
- The stage gain transferred: SCHEMA conditions went from 77 matches with no stages (h0) to 154, a gain of 46 points of 168. In development the gain was 51 points.

**For free text it keeps chasing new wording.**
- The stage gain on FREE conditions was 36 → 60, 14 points of 168. In development it was 33 points (161 → 317 of 480).
- The 108 FREE condition misses fall into 24 categories, with at most 12 in any one (PAIR). FREE statements in G1, G2 and G5 together number 94 of the 240 FREE statements (39%).
- The G1 failures are each 1–10 statements, and most come from wording not in the development set (`Whenever`, finite `belongs to`, `that customer`, `its own`, `is not under`, `inclusive`, `newly`, `has placed no`). Each fix would buy one or two held-out statements, and the next held-out set would bring its own.
- Two of the rules written for development wording produced wrong accepts here (X2-H06-b, X3-H13-b). That is a cost that grows with the number of rules, because the no-ambiguity rule cannot catch a reading that is unique but wrong.
- In-sample FREE was 66%, held-out FREE conditions 36% (all FREE 27%). That gap is the overfitting, and it is concentrated in the free condition.

## Method

- **Joining.** Every a/b statement was joined with its h2 row, its h0 row, and the key fingerprint (`key-ALL.tsv`).
- **Classification.** Categories were assigned by reading the text, not from the diagnostic. In a candidate-set run, the diagnostic names whichever candidate failed last; for example, X1-H11-a's `'four' is not a whole number` comes from the unrewritten candidate, while the EQ candidate fails later on the window.
- **Probe runs.** Hypotheses were checked by running minimally changed texts through `run_prepass.py … ALL <seed,learned>` (the same stages and variations as h2). Each probe fixes one suspected blocker and shows whether the key tree follows. The probe files are in the scratchpad (`/private/tmp/claude-501/-Users-mdproctor-claude-casehub-slots-232/6ba48872-b4e3-4c36-971d-1c3f0a1cee7e/scratchpad/h-miss/`):
  - `p1` and `p2`: 105 hand-made billing / travel variants;
  - `p3`: the 140 name-typing rewrites;
  - `p4`: the has-attribute checks.
  - Scripts: `classify.py`, `ptrans.py`, `sc.py`.
- **Groups.**
  - G1 is used only where a named rule of an implemented stage targets the construct and a variant of the wording defeats it.
  - Wording with no rule at all is G2 when the implementation report lists the mechanism as not implemented (v aliases, ii pairs, iii-c prepositional attachment, tense), and G3 when the meaning itself is new.
  - Value-format slips are put in G2 (v): unquoted text values (the development set always quoted category values, or used `in the … category`) and `dollars`.

## Caveats

- **One first blocker per statement.** Fixing it can expose another. The notes column lists the second blockers that were found, and the probe results show which statements reach the key tree when only the first blocker is fixed.
- **The name-typing rewrite is the most favourable reading** a typing mechanism could produce, so the 98–100% figure is an upper bound.
- **G1 versus G2 is a judgement at the edges.** EQ owns comparator, change and absence wording, so its misses are G1. Verbs and place phrases for properties have no rule at all, so they are G2.
- **The accepted-with-another-tree rows are judged by reading the trees.** No independent judge was used. The two wrong accepts are clear: each drops a condition.
