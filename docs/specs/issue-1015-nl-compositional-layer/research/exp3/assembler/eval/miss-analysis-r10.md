# Round 10 held-out misses — what each miss would take (casehubio/platform#1015)

The question is whether coverage for writers without the style guide (FREE, X1–X3) converges under type-driven assembly (ASM), or whether it keeps chasing wording. The claim under test is that a miss now reduces to a missing entry of a finite kind: (a) an alias from a word to a member of the data model, or (b) a model-independent CRITICAL / GLUE / equivalence entry.

Run analysed: `h-ALLASM-al.tsv` (ALL then ASM, blind alias files). There are 480 a/b statements. 261 match the key tree (FREE 80 / 240, SCHEMA 181 / 240). **219 are misses** (FREE 160, SCHEMA 59). The 219 are 203 rejections plus 16 accepted with another tree (6 of the 16 have a wrong meaning). Per-statement classes: `miss-classes-r10.tsv`. Oracle alias file: `oracle-aliases.tsv`.

## Answer

**For FREE writers, coverage does not converge to a vocabulary list. The misses have moved from wording to constructs.**

What is measured:
- Only **30 of 219 misses** (FREE 25 of 160) need nothing but entries.
  - 26 of the 30 were turned into key-tree hits: 11 by a real alias run and 15 by substituting the GENERAL word in the text.
  - Of the other 4, 2 are untested (`yes`), 1 is accepted with the right meaning in another tree, and 1 is accepted with another meaning.
- **173 misses (FREE 127 of 160) need at least one assembler construct.**
- The entries do not transfer well. Of the 20 entries needed by odd-intent misses, 5 are also needed by even-intent misses (25%). 17 of the 20 alias entries serve a single intent.

What is judgement:
- The vocabulary side is finite in model members but not in phrasings. The 20 oracle aliases name only 17 members, and the blind lists already aliased most of them under other phrasings.
- The GENERAL entries fall into closed categories, but each category has a long tail of synonyms.
- One construct, name typing, is large and recurrent. The FREE conditions instead spread over 18 constructs, 8 of which have at most 2 statements each. That long tail is what continued chasing looks like, now at the level of constructs.
- Constructs transfer better between the two halves than entries do (12 of the 21 constructs seen on odd intents also occur on even intents). So convergence at the construct level is plausible, but it is not shown here.

## 1. Classes (primary = first blocker)

Rule for "first blocker": processing order. First the UNKNOWN words, left to right; then constructs rejected outright; then assembly and decision; then the key comparison. An unknown word that is itself part of an unsupported construct counts as that construct; examples are `distinct`, `pair` and `someone requests`.

| class | FREE a | FREE b | SCHEMA a | SCHEMA b | FREE | SCHEMA | cond | fact | total |
|---|---|---|---|---|---|---|---|---|---|
| ALIAS | 6 | 21 | 0 | 2 | 27 | 2 | 24 | 5 | **29** |
| GENERAL | 14 | 22 | 0 | 5 | 36 | 5 | 25 | 16 | **41** |
| CONSTRUCT | 47 | 42 | 14 | 30 | 89 | 44 | 49 | 84 | **133** |
| SCHEMA-GAP | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | **0** |
| PARAPHRASE | 0 | 4 | 0 | 0 | 4 | 0 | 4 | 0 | **4** |
| AMBIGUOUS | 0 | 2 | 0 | 0 | 2 | 0 | 0 | 2 | **2** |
| TREE-FORM | 0 | 2 | 1 | 7 | 2 | 8 | 10 | 0 | **10** |
| misses | 67 | 93 | 15 | 44 | 160 | 59 | 112 | 107 | **219** |

| class | FREE cond | FREE fact | SCHEMA cond | SCHEMA fact |
|---|---|---|---|---|
| ALIAS | 24 | 3 | 0 | 2 |
| GENERAL | 24 | 12 | 1 | 4 |
| CONSTRUCT | 44 | 45 | 5 | 39 |
| PARAPHRASE | 4 | 0 | 0 | 0 |
| AMBIGUOUS | 0 | 2 | 0 | 0 |
| TREE-FORM | 2 | 0 | 8 | 0 |

The primary class depends on the order of blockers. The counts below do not, because they include secondary blockers:

| needs (primary or secondary) | total | FREE | SCHEMA | cond | fact |
|---|---|---|---|---|---|
| at least one ALIAS entry | 35 | 32 | 3 | 30 | 5 |
| at least one GENERAL entry | 45 | 40 | 5 | 29 | 16 |
| at least one construct | 173 | 127 | 46 | 72 | 101 |
| entries only (ALIAS and / or GENERAL, no construct) | 30 | 25 | 5 | 26 | 4 |

Of the 29 primary-ALIAS misses, 11 are fixed by their alias alone; 16 also need a construct. Of the 41 primary-GENERAL misses, 24 also need a construct.

### Notes on the classes

- **SCHEMA-GAP is empty.** Every intended meaning is expressible, and for most FREE forms the meaning is clear.
  - One secondary blocker is outside the schema according to the implementation report: X3-H06-b `an order of more than $500`, where a thing stands for its amount. It is filed as the construct C-THING-VALUE because an alias (`exceeds` → over Payment.amount) makes the same kind of statement assemble (X2-H02-b).
- **PARAPHRASE (4):** X2-H09-b `last made a payment over 30 days ago`, X3-H09-b (a self-gloss `judged by ... being ...`), X1-H25-b `carries a passenger count larger than`, X2-H26-b `cost more in total than`.
- **AMBIGUOUS (2):** X3-H35-b `has 30 people` and X3-H36-b `with 40 people`. Each could mean the size or the number of employees, so the rejection is right.
- **TREE-FORM (10):** the meaning is right but the tree differs.
  - Two sentences with ≥ and ≤ against the key's `between`: X5-H05-b, X6-H05-b.
  - Navigation from the invoice against `has` from the customer: X4-H07-b, X5-H07-b.
  - `has a car` plus the car's country against the navigated path: X1-H23-b, X4-H23-a, X4-H23-b.
  - Car-side `has` against `same(car)`: X6-H27-b (anticipated in the key notes).
  - A zero count with `qualified equal to yes`: X4-H28-b.
  - `there is a transfer request` against the event clause: X2-H10-b. This one is a judgement: no `is requested` was written, so it is the literal reading.
- **Wrong accepts among the misses (6):**
  - 4 by ASM:
    - X2-H34-b: `Luna, a pet, has ...` is read as a person Luna who has a pet.
    - X1-H37-a and X3-H37-a: in `The person Hugo has exactly 3 pets whose kind is cat`, the name is dropped and the filter is attached to a separate pet.
    - X4-H40-b: in `Ivy owns Bruno`, Bruno becomes an unnamed pet B.
  - 2 by a round 9 stage that ran before ASM and dropped words:
    - X2-H06-b drops `placed within the last 7 days`.
    - X3-H13-b drops `among the product's orders`.
  - They are filed under the construct that causes them (C-NAME-COMMA, C-NAME-APPOS, C-REL-NAMED-OBJ, C-R9-WRONG).

## 2. Oracle alias run (measured; the entries were written after seeing the misses)

The 20 entries in `oracle-aliases.tsv` were added as a fourth alias file. The held-out set was then re-run unchanged (557 statements, ALL,ASM).

| | ALL (480) | FREE a | FREE b | SCHEMA a | SCHEMA b | FREE | SCHEMA |
|---|---|---|---|---|---|---|---|
| blind lists (h-ALLASM-al) | 261 (54.4%) | 53 | 27 | 105 | 76 | 80 (33.3%) | 181 (75.4%) |
| + oracle aliases | **272 (56.7%)** | 55 | 35 | 105 | 77 | **90 (37.5%)** | 182 (75.8%) |
| gain | **+11** | +2 | +8 | 0 | +1 | +10 | +1 |

- **New key-tree hits (11):**
  - `belongs to` → Invoice.customer: X1-H08-a, X2-H08-b, X3-H08-b.
  - `belongs to` → Order.customer (travel): X1-H21-a, X2-H21-b, X3-H21-b.
  - `exceeds` → over Payment.amount: X2-H02-b.
  - `belongs to the category` and `in the category` → Product.category: X2-H03-b and X3-H03-b.
  - `started` → Rental.start date: X2-H22-b.
  - `cats` → Pet.kind=cat: X4-H37-b.
- So **7 of the 20 entries produce all 11 hits.** The other 13 are needed but not enough on their own, because the statement also needs a GENERAL entry or a construct.
- **Other effects:**
  - X1-H07-b is now accepted with the right meaning in another tree.
  - **No statement accepted by the blind run changed** (0 of 326).
  - **Near-misses:** 0 of 77 are accepted with their intent's tree, the same as before. One near-miss is newly accepted with its own meaning: X1-H21-n `A late order belongs to a silver customer` (silver, not gold).
- For reference, the same statements without ASM (`prepass/heldout/runs/h1-ALL.tsv`) give 211 hits (FREE 58, SCHEMA 153).

### Entries alone, including GENERAL (measured by substitution)

GENERAL entries need code, so they are counted, not implemented. To measure them, each GENERAL word was replaced in the statement by its model-wording equivalent, for example `500 dollars` → `$500`, `has been returned` → `is returned`, `52 years old` → `aged 52`. The rewritten statements were then run with the oracle aliases.

- 15 of the 25 substituted statements match the key tree (FREE 11, SCHEMA 4): X1-H02-b, X2-H05-b, X3-H05-a, X1-H06-b, X5-H08-b, X1-H14-a, X3-H14-b, X1-H26-a, X2-H17-b, X3-H17-b, X1-H18-b, X1-H20-b, X4-H30-b, X4-H31-b, X4-H35-b. These use 10 distinct GENERAL entries.
- The other 10 hit a construct next. Two of them were accepted with another tree:
  - X2-H23-b with `for` = `of`: a context car instead of the rental's car.
  - X1-H32-b with `nobody`: `Wonka, a company,` is read as the company having an employee W.
- The near-misses that contain such words were also substituted: X1-H30-n, X2-H30-n, X1-H12-n. Each was accepted with its own meaning or rejected, never with the intent's tree.

**Ceiling for entries alone, measured:**

| | hits |
|---|---|
| all writers | 261 + 11 + 15 = **287 / 480 (59.8%)** |
| FREE | **101 / 240 (42.1%)** |
| SCHEMA | 186 / 240 (77.5%) |

Beyond this ceiling there are 4 statements: X1-H28-b and X3-H28-b (`yes`, which cannot be substituted, so untested), X1-H07-b (other tree) and X2-H23-b (other tree).

## 3. Convergence evidence

### (i) ALIAS entries

| model | members (types + properties + enum values) | blind alias lines | oracle entries needed | members they target | of which the blind list already aliased under another phrase |
|---|---|---|---|---|---|
| billing | 34 (6 + 22 + 6) | 74 | 9 | 7 | 4 (Payment.amount, Order.date, Invoice.customer, Order.customer) |
| travel | 89 (14 + 61 + 14) | 166 | 9 | 8 | 7 (Order.customer, Branch.country, Airport.country, Flight.passengers, Flight.origin, Rental.start date, Item.cost) |
| people | 38 (3 + 17 + 18) | 59 | 2 | 2 values | 0 (Pet.kind has `species`, but no value aliases) |
| **total** | 161 | 299 | **20** | 17 | 11 |

Item.cost has `cost price`; Flight.origin has `departs from` and 5 more.

The entries, how many misses need each one, and whether a blind generator should have produced it:

| entry | misses needing it | intents | should a blind generator have produced it? |
|---|---|---|---|
| billing `belongs to` relation Invoice.customer | 4 | H07, H08 | yes, simply not thought of |
| billing `placed` property Order.date | 4 | H06, H12 | yes (the list has `placed on`, `placed by`), not thought of |
| travel `belongs to` relation Order.customer | 3 | H21 | yes, not thought of |
| travel `in` property Airport.country | 3 | H24 | no: bare preposition, excluded by policy (`located in`, `based in` are listed) |
| billing `for` relation Order.product | 3 | H12, H13 | no: preposition, excluded by policy |
| people `cats` value Pet.kind=cat | 3 | H37 | yes: plural of a model value word, not thought of |
| travel `in` property Branch.country | 2 | H19 | no: preposition |
| travel `in` relation Item.order | 2 | H26 | no: preposition |
| people `dogs` value Pet.kind=dog | 2 | H38 | yes, not thought of |
| billing `is for` property Payment.amount | 1 | H02 | no: preposition |
| billing `made` relation Customer.payments | 1 | H11 | yes (the list has `made by`), not thought of |
| travel `costs` property Item.cost | 1 | H20 | no: omitted deliberately as ambiguous (price or cost); in this statement only cost type-checks |
| travel `placed by` relation Order.customer | 1 | H21 | yes (billing has it, travel does not), not thought of |
| billing `exceeds` over Payment.amount | 1 | H02 | debatable: contains a CRITICAL word; the format allows it with kind `over` |
| billing `belongs to the category` property Product.category | 1 | H03 | no: the implementation report judged this not an alias form; it works |
| billing `by` relation Order.customer | 1 | H15 | no: preposition |
| travel `started` property Rental.start date | 1 | H22 | yes (`starts`, `start`, `begins` listed; past tense not), not thought of |
| travel `originates from` relation Flight.origin | 1 | H24 | yes, not thought of |
| travel `on` relation Flight.passengers | 1 | H25 | no: preposition (`aboard` is listed) |
| billing `in the category` property Product.category | 1 | H03 | no: judged not an alias form |

| reason the entry was missing | entries |
|---|---|
| ordinary vocabulary, simply not thought of | 9 |
| a preposition, excluded by the list's policy | 7 |
| believed not expressible as an alias | 2 |
| contains a CRITICAL word | 1 |
| omitted as ambiguous | 1 |

Each of the 6 preposition entries that are not yet sufficient is blocked next by the same construct (C-PREP-POSS, possession by preposition: `items in an order`, `passengers on the flight`, `orders for the product`) or by C-UNQUOTED. Judgement: the alias list is closed in members but not in phrasings. A 299-line blind list covering most of these members still lacked 20 phrasings for 480 statements. 17 of the 20 entries serve one intent only, so no saturation is visible yet.

### (ii) GENERAL entries

There are 20 distinct entries.

| entry | misses | intents | effect on meaning |
|---|---|---|---|
| `N years old` (tokenizer: a number + `years old` is an age, not a duration; the alias `years old` exists) | 12 | H30, H31, H35 | safe |
| `dollars` (`N dollars` = $N) | 5 | H02, H05, H06, H12, H18 | safe |
| `was` (past copula) | 4 | H06, H09, H21 | changes meaning in some contexts (`was overdue` ≠ `is overdue`) |
| `add up to` (= `the sum of ... is`) | 3 | H12, H26 | safe in meaning; the summed property must be inferred, so it partly needs a construct |
| `has been` (perfect copula) | 3 | H13, H17 | changes meaning in some contexts (`has been suspended`) |
| `share` (`share the same / one P` = `have the same P`) | 2 | H27, H39 | mostly safe |
| `yes` (literal value of a yes/no property) | 2 | H28 | safe |
| `inclusive` (after `between`, which is already inclusive) | 2 | H05 | safe; `exclusive` would need its own meaning |
| `equal` (`have equal P` = `have the same P`) | 2 | H16 | safe |
| `thirty` (number words above twenty) | 1 | H11 | safe |
| `switched to` (change synonym) | 1 | H14 | safe |
| `own` (`its own` = `its`) | 1 | H20 | safe |
| `still` | 1 | H22 | drops a presupposition; safe for conditions |
| `combined` (= sum of) | 1 | H26 | safe |
| `nobody` (= no person) | 1 | H32 | safe |
| `for` = `of` (possession) | 1 | H23 | unsafe: `for` also marks amount, purpose and product |
| `him` (object pronoun) | 1 | H35 | safe |
| `newly` (`is newly S` = `becomes S`) | 1 | H14 | changes meaning in some contexts (could mean "recently") |
| `exists` (= `there is`) | 1 | H08 | safe |
| `zero` (`zero Ys` = `no Ys`) | 1 | H32 | safe |

Totals: 14 safe, 5 meaning-changing in some contexts, 1 unsafe.

Judgement: the entries fall into closed categories:
- units and number words (4);
- tense and aspect (4);
- synonyms of existing CRITICAL items, such as change, sum, equality, absence and existence (8);
- pronouns (2);
- the yes literal (1);
- possessive `for` (1).

Two categories are small and closed: number words and pronouns. The synonym categories are not. `switched to` joins a list that already holds 17 present-tense change phrases plus their past forms, and `add up to` and `combined` join `sum of` and `total`. 14 of the 20 entries serve one intent. The list is model-independent and bounded by English, but it is not short.

### (iii) Transfer between halves (odd vs even intent numbers)

| | entries needed by odd-intent misses | also needed by even-intent misses | share |
|---|---|---|---|
| ALIAS | 11 | 2 (`belongs to` → Invoice.customer, `for` → Order.product) | 18% |
| GENERAL | 9 | 3 (`dollars`, `was`, `N years old`) | 33% |
| **ALIAS + GENERAL** | **20** | **5** | **25%** |

In the other direction, 25 entries are needed by even-intent misses and 5 of them are shared (20%).

**Measured at the statement level:**

| run | gains on the other half | gains on its own half |
|---|---|---|
| aliases learned on odd intents only (11 entries) | 3 of the 5 even-intent alias hits (all `belongs to` → Invoice.customer, learned on H07, paying off on H08) | 6 of 6 odd-intent alias hits |
| aliases learned on even intents only (11 entries) | 0 of the 6 odd-intent alias hits | not reported |

| statements fixed by entries alone (alias run plus substitution) | fixed using only entries learned on the other half |
|---|---|
| 14 even-intent | 6 (43%) |
| 12 odd-intent | 2 (17%) |

For comparison, 21 constructs occur in odd-intent misses and 22 in even-intent misses, and 12 occur in both. That figure depends on how coarsely constructs were labelled, which is a judgement.

## 4. Constructs

"Primary" counts misses where the construct is the first blocker. "Any" counts misses where it is needed at all.

| construct | what | primary FREE | primary SCHEMA | primary total | any FREE | any SCHEMA | any total | intents |
|---|---|---|---|---|---|---|---|---|
| C-NAME-APPOS | name typed in apposition: `the pet Max`, `the person named Iris` | 31 | 12 | 43 | 42 | 12 | 54 | H29–H40 |
| C-NAME-QUOTED | name typed as a quoted label: `pet "Max"` (X5 only) | 0 | 23 | 23 | 0 | 24 | 24 | H29–H40 |
| C-NAME-COMMA | `<Name>, a <type>,` read as a relation (ambiguous or wrong) | 9 | 0 | 9 | 19 | 0 | 19 | H30–H40 |
| C-COORD-GAP | coordinated part without its own operand or verb: `at least $500 and at most $1,000`, `has age 52 and status inactive` | 3 | 0 | 3 | 12 | 0 | 12 | H05, H34–H36, H40 |
| C-PAIR | two things of one type without labels: `two different invoices`, `both`, `a pair of` | 10 | 0 | 10 | 12 | 0 | 12 | H16, H27 |
| C-UNQUOTED | unquoted text value: `category software`, `in France` | 5 | 0 | 5 | 10 | 0 | 10 | H03, H19, H24 |
| C-EVENT | event with an attribute, in the active voice, or named as a noun: `a transfer is requested with an amount ...`, `someone requests a password reset` | 7 | 0 | 7 | 7 | 0 | 7 | H04, H10 |
| C-AGG | aggregate with a filter or window, or over `has Ys whose ...`: `the total amount of the product's orders in the last 7 days` | 2 | 0 | 2 | 7 | 0 | 7 | H12, H26 |
| C-DISTINCT | distinct count: `distinct`, `N different customers have ordered` | 4 | 1 | 5 | 6 | 1 | 7 | H13 |
| C-REL-VERB-OBJ | relation verb with a counted or modified indefinite object: `made four or more payments`, `owns three cats`, `departs from an airport in ...` | 0 | 0 | 0 | 6 | 0 | 6 | H11, H24, H37 |
| C-REL-NAMED-OBJ | relation verb or `has the P` with a named object (name lost: wrong accept) | 0 | 1 | 1 | 1 | 4 | 5 | H33, H40 |
| C-PREP-POSS | possessor given by a preposition: `items in an order`, `passengers on the flight` | 0 | 0 | 0 | 4 | 0 | 4 | H12, H25, H26 |
| C-REL-REVERSE | relation verb from the side without a list property: `customer has placed no orders` | 3 | 0 | 3 | 3 | 0 | 3 | H15 |
| C-COUNT-CMP | `has more Ys than <value>` | 3 | 0 | 3 | 3 | 0 | 3 | H25 |
| C-WHOSE-FILTER | count with a `whose` filter: `has at least 4 payments whose date is ...` | 1 | 0 | 1 | 3 | 0 | 3 | H11, H37 |
| C-NONE-OF | `none of the Ys of X`, `none of X's Ys` opening a coordinated part, `no pet of his` | 1 | 1 | 2 | 2 | 1 | 3 | H28, H38 |
| C-EMPTY | `list of Ys is empty` | 2 | 1 | 3 | 2 | 1 | 3 | H32 |
| C-FRAME | leading `whenever`, `at the moment` | 2 | 0 | 2 | 2 | 0 | 2 | H10, H14 |
| C-IN-VALUE | `in the gold category`, `in reserved status` | 0 | 0 | 0 | 2 | 0 | 2 | H21, H22 |
| C-ELLIPTIC-DIFF | `in a different country from Y` | 2 | 0 | 2 | 2 | 0 | 2 | H23 |
| C-R9-WRONG | round 9 stage accepts first with words dropped (not an assembler construct) | 2 | 0 | 2 | 2 | 0 | 2 | H06, H13 |
| C-VALUE-NOUN | plural value word as a noun: `has no dogs` | 0 | 0 | 0 | 1 | 1 | 2 | H38 |
| C-EQ-FILTER | filter written `with kind equal to cat` | 0 | 2 | 2 | 0 | 2 | 2 | H37, H38 |
| C-DEF-COLON | writer gloss after `:` | 0 | 2 | 2 | 0 | 2 | 2 | H06, H14 |
| C-LAST-SEL | `last payment` for the last payment date | 0 | 0 | 0 | 1 | 0 | 1 | H09 |
| C-HAS-AS | `has Y as her employer` | 1 | 0 | 1 | 1 | 0 | 1 | H33 |
| C-AMONG | `among the pets of X, exactly three have ...` | 1 | 0 | 1 | 1 | 0 | 1 | H37 |
| C-REL-CLAUSE | non-restrictive relative chain on a named thing | 0 | 0 | 0 | 1 | 0 | 1 | H40 |
| C-NEG-WINDOW | negated thing with a window and a further condition | 0 | 0 | 0 | 1 | 0 | 1 | H15 |
| C-THING-VALUE | a thing standing for its amount: `an order of more than $500` | 0 | 0 | 0 | 1 | 0 | 1 | H06 |
| C-COMPOUND-OF | spurious rival for `the account balance of the transfer request` | 0 | 1 | 1 | 0 | 1 | 1 | H10 |

### The largest construct: name typing

Name typing (APPOS, QUOTED and COMMA together) is needed by 94 misses (FREE 58, SCHEMA 36) and is the first blocker in 75.

It was measured by rewriting. Each `the <type> <Name>`, `<type> "<Name>"` and `<Name>, a <type>,` became a leading `<Name> is a <type>.` plus the bare name. `N years old`, `nobody` and `him` were substituted at the same time. The rewritten statements were run with the oracle aliases.

| | result |
|---|---|
| fact misses remaining after the oracle aliases | 106 |
| key-tree hits after the rewrite | 73 (FREE 38 of 62, SCHEMA 35 of 44) |
| accepted with another tree | 4, all wrong (C-REL-NAMED-OBJ) |
| rejected | 29 |
| name-typing rewrite alone, no GENERAL substitution | 61 hits |

### FREE conditions

FREE conditions are where the question bites. 67 of the 98 FREE condition misses need a construct, spread over 18 constructs. The two largest:
- C-PAIR, 12 statements;
- C-UNQUOTED, 10 statements. Quoting the value, with the oracle aliases, turns 7 of the 10 into hits (measured).

The rest are C-EVENT 7, C-AGG 7, C-DISTINCT 6, and then 13 constructs with 1 to 4 statements each.

## Method and limits

- **Key and scoring:** the key is `prepass/heldout/runs/key-ALL.tsv` (`fingerprint`). Hits are a/b rows accepted with the key fingerprint. Near-misses (`-n`) are excluded from all counts.
- **Rerun:** the baseline was re-run with an empty fourth alias file. It reproduces `h-ALLASM-al.tsv` exactly (all 557 outcomes and fingerprints).
- **Oracle aliases:** written after reading the misses. The +11 gain is an upper bound on what aliases buy for these statements, not an estimate for unseen ones.
- **GENERAL entries:** measured by text substitution, not by code. A substitution can be more lenient than a real entry; `add up to` → `the sum of ... is` in particular reorders words. `yes` could not be substituted and is untested.
- **Construct labels and primary class:** both are judgement. The labels decide how many constructs there are and how many are shared between halves. The primary class depends on the stated order rule; the "needs" counts in section 1 do not.
- **Probes:** the probe inputs and outputs (substitution rows, name-typing rewrites, odd-only and even-only alias files) are in the session scratchpad under `asm-miss/`. They are not kept with the experiment.
