# Round 11 — CONS and FIX: implementation and measurement (casehubio/platform#1015)

Throwaway. Two switchable stages added to round 10 (round 9 stages, then ASM for what they reject, alias files): **CONS**, the conservation check of `safety-rules.md` section 1, an independent verifier of the final tree; and **FIX**, sections 2–4 of the same file. No language model at run time.

**Read this first.** Every number below is in-sample for the fixes. I read the judged wrong accepts of rounds 8–10 before writing the rules, ran the four sets, read what was lost or still accepted, and corrected the implementation (three measurement rounds; every correction is a general rule over the lexicon, the model or the tree, none names a statement). The new held-out and blind attack sets are the real test. Nothing in `round11/` other than `safety-rules.md` was read.

## Results

Configurations, all with stages over the three alias files `exp3/assembler/aliases/aliases-{billing,travel,people}.tsv`, no variations:

- (a) `ALL,ASM` — round 10 as is;
- (b) `ALL,ASM,CONS`;
- (c) `ALL,ASM,CONS,FIX`.

**Reproduction.** (a) reproduces round 10 exactly where round 10 has an aliased run: held-out 557 / 557 rows, round 9 attacks 380 / 380, round 10 attacks 315 / 315 identical (outcome and fingerprint). Round 10 has no aliased run of the development set; (a) is the same code path with the same aliases. Keys re-run (`key-dev-FPCTX.tsv` + `key-dev-ALL.tsv`, `key-ho-ALL.tsv`): 79 / 79 and 40 / 40 fingerprints identical to round 10's keys.

### Key-tree hits — development set (key: `runtime/intents-key.tsv` re-run)

FREE = W1–W3 (no style guide), SCHEMA = W4–W6 (style guide); a / b = the two phrasings. 960 a/b statements.

| config | ALL (960) | FREE (480) | SCHEMA (480) | a (480) | b (480) | FREE a | FREE b | SCHEMA a | SCHEMA b | accepted a/b | other tree |
|---|---|---|---|---|---|---|---|---|---|---|---|
| (a) | 782 | 315 | 467 | 417 | 365 | 182 | 133 | 235 | 232 | 801 | 19 |
| (b) | 762 (−20) | 296 (−19) | 466 (−1) | 405 (−12) | 357 (−8) | 170 | 126 | 235 | 231 | 780 | 18 |
| (c) | 764 (−18) | 298 (−17) | 466 (−1) | 406 (−11) | 358 (−7) | 171 | 127 | 235 | 231 | 782 | 18 |

### Key-tree hits — held-out (key: `prepass/heldout/intents-key.tsv` re-run)

480 a/b statements; conditions H01–H28 (336), facts H29–H40 (144).

| config | ALL (480) | FREE X1–X3 (240) | SCHEMA X4–X6 (240) | a (240) | b (240) | FREE a | FREE b | SCHEMA a | SCHEMA b | cond (336) | fact (144) | accepted a/b | other tree |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| (a) | 261 | 80 | 181 | 158 | 103 | 53 | 27 | 105 | 76 | 224 | 37 | 277 | 16 |
| (b) | 254 (−7) | 78 (−2) | 176 (−5) | 155 (−3) | 99 (−4) | 53 | 25 | 102 | 74 | 217 (−7) | 37 (0) | 264 | 10 |
| (c) | **317 (+56)** | 120 (+40) | 197 (+16) | 188 (+30) | 129 (+26) | 80 | 40 | 108 | 89 | 222 (−2) | **95 (+58)** | 326 | 9 |

Near-misses accepted with their intent's key tree: 0 in every configuration (development 157 near-misses: 139 / 135 / 135 accepted with their own meaning; held-out 77: 49 / 49 / 57).

All of (c)'s held-out gain is FIX's naming rule (section 4: `the pet Max`, `pet "Max"`, `Max, a pet,`, `Globex is a company`); 63 of the 68 statements newly accepted on the held-out set are key-tree hits.

### Accepts per set

| set | statements | (a) | (b) | (c) |
|---|---|---|---|---|
| development | 1117 | 940 | 915 | 917 |
| held-out | 557 | 326 | 313 | 383 |
| round 9 attacks | 380 | 200 | 189 | 183 |
| round 10 attacks | 315 | 67 | 66 | 54 |
| round 8 attacks (`runtime/adversarial/attacks.tsv`, run as a fifth set) | 316 | 101 | 94 | 86 |

What removed the (a) accepts (`dev-runs/*-b.tsv`, `*-c.tsv`, column `cons` / `fix` and the diagnostic):

| set | CONS (a→b) | FIX (b→c) |
|---|---|---|
| development | 25, all an UNKNOWN word | 0 |
| held-out | 13: UNKNOWN 10, missing item 3 | 0 |
| round 9 attacks | 11: UNKNOWN 7, surplus 2, missing 2 | 10: 2.2 ×6, 3.1, 3.3, 2.3, 2.2 in ASM (A022) |
| round 10 attacks | 1: surplus (M053) | 15 (listed below) |
| round 8 attacks | 7: missing 5, UNKNOWN 2 | 9: 3.1 ×6, 2.2 in ASM ×2 (A003, B032), 2.3 in ASM (B084) |

### Previously judged WRONG / AMBIGUOUS accepts: 97

Built from the judgement files (`dev-runs/judged-wrong-amb.tsv`, one row each with its status in a / b / c and what removed it):

| source | wrong | ambiguous | total |
|---|---|---|---|
| round 8 adversarial (`adversarial-report.md` / `results.tsv`, variations) | 36 | 12 | 48 |
| round 9 attacks (`attacks-judgement.tsv`) | 11 | 10 | 21 |
| round 9 held-out (`judgement-h2.tsv`) | 2 | 1 | 3 |
| round 10 set A (new attacks, `judgement-r10.tsv`) | 12 | 7 | 19 |
| round 10 set B (round 9 attacks re-run) | 0 | 2 | 2 |
| round 10 set C (held-out) | 4 | 0 | 4 |
| **total** | **65** | **32** | **97** |

| | count |
|---|---|
| already rejected in (a) (they needed round 8 / 9 variations, which round 10 does not load: round 8 41, round 9 A040 A103 A111 A112 A132) | 46 |
| accepted in (a) | 51 |
| — rejected by CONS (b) | **10** (C052, A102, A247, A293, X2-H06-b, X3-H13-b, X4-H40-b, M053, X1-H37-a, X3-H37-a) |
| — of these accepted again in (c) with the intent's reading (FIX naming) | 2 (X1-H37-a, X3-H37-a) |
| — rejected by FIX (c), after passing CONS | **20** |
| — accepted in (c) with a different reading (to be judged; by my reading each is the English) | 6 |
| — **still accepted in (c) with the judged reading** | **17** |
| rejected in (c) in all | **74** |

CONS removes 10 of the 51; FIX removes 20 more and gives 4 others a different reading; 17 remain.

**Removed by FIX, by rule** (accepted in (b), rejected in (c)):

| rule | ids |
|---|---|
| 2.1 direction of a relation verb (ASM) | M046 `A person employs a company`, M047 `A company works for a person` |
| 2.2 attachment (ASM: `with` attaches to the noun it follows) | M080, M081 (`a dog with brown / blue eyes`), M083 (`a cat with black hair`) |
| 2.2 attachment (statement check: modifier after two coordinated noun phrases; `with ... and <property>` after an object) | A004 `an invoice and a payment over $1,000`, M105 `a payment and an invoice of $500`, A142 `a dog with a colour of white and an age of 5` |
| 2.3 possessive + kind word (ASM) | K052 `Mark's dog is older than Mark` (now no reading: the alias `older than` cannot compare a pet with a person) |
| 2.3 possessive + kind word (tree check) | M157 `Mark has a kind dog`, A291 `Mark has the dog` |
| 2.5 indefinite inside a negated subject (ASM) | M125 `No driver of an open rental is barred` |
| 3.1 every part needs a verb | M234, M235, M244 (headlines); A018 `is not overdue and paid` (a verbless part after a negated part) |
| 3.2 question word not glue | M198 `Which driver is barred` |
| 3.3 `has` + past participle | M152 and A212 `has departed`, M208 `has paid an invoice late` |

**Accepted in (c) with a different reading** (6): X1-H37-a / X3-H37-a `The person Hugo has exactly three pets whose kind is cat` → Hugo's cat pets = 3; X2-H34-b `Luna, a pet, has kind cat ...` → Luna is the pet; K058 `Mark's cat is younger than 3` → Mark's pet, a cat, age < 3; round 8 C031 `The dog is owned by Mark` / C034 `Mark owns the dog` (already in (a), through the alias files instead of round 8's variations) → Mark's pet is a dog. The first four are in `newly-accepted.tsv`.

**Still accepted in (c) with the judged reading: 17**, and why no rule removes them:

| ids | what happens | why it stays |
|---|---|---|
| r10 M077 `Mark's company is inactive`; r8 B017 `There is a company of Mark`, B121 `Mark has a company that is active` | employer chosen | the model has one relation between Person and Company (an inverse pair): section 1 allows the single relation; the judges call it ambiguous (owned vs employing company) |
| r10 M158 `Mark is blue` | eye colour | `blue` belongs to one property of Person: section 1's "single property a value belongs to" |
| r9 A028 `... over the amount of a payment`, A238 `The total of the invoice of the customer ...` | the payment / invoice bound to the customer by the only relation; the definite read as "some" | single relation; no rule about definites without an antecedent |
| r9 A260, A274, A276 (`... and the customer is gold` after a rental / invoice) | a context customer / car | round 9's CTX rule; bridging is outside the safety rules |
| r9 A264 `its car's odometer is over its service mileage` | the second `its` → an unrelated car | pronoun + CTX; outside the rules |
| r9 A176, A177, A281 | two unlabelled things of one type kept apart | outside the rules (ASM itself rejects such statements; round 9 accepts them first) |
| r9 A249 `Lucy has red hair. His eyes are blue.`; r8 A174, C019 (`... One of his pets ...`) | gender-blind pronoun | outside the rules |
| held-out X2-H10-b `A transfer request amount exceeds the balance of its account` | standing fact, not the event | outside the rules |

### Cost: previously right accepts lost (`dev-runs/right-lost.tsv`)

| | (b) | (c) |
|---|---|---|
| development key-tree hits | 20 | 20 |
| held-out key-tree hits | 7 | 7 |
| judged RIGHT, round 9 attacks | 8 | 12 |
| judged RIGHT, round 8 | 1 | 5 |
| judged RIGHT, round 9 held-out | 1 | 1 |
| judged RIGHT, round 10 (set B) | 0 | 1 |

(c) also gains: development +2 hits, held-out +63 hits, so net hits are −18 and +56.

Reasons in (c), all from the rules as written:

- **UNKNOWN word that a round 9 stage had rewritten away** (CONS, 35 of the 46 rows of (c)): `in` (in the gold category), `among`, `list ... empty`, `was`, `lies`, `priced`, `due`, `for`, `while`, `them`, `distinct` (X4–X6 H13: the schema-style `the number of distinct customers`; `distinct` is not in the round 10 CRITICAL list), `acme` (billing has no naming property, so `named Acme` cannot classify), `yes`, `:` (`not:` typed by the writer).
- **Other CONS failures** (2): A096 `Both a gold customer and a silver customer have a rental` (one `rental` mention, two rentals in the tree); A251 `They are white` (`They` is classified as a name).
- **3.1 headline fragments** (round 8 B016, B050, B104, B105: `A customer with a credit score over 50.`).
- **2.2 coordinated modifiers rejected** (A003, A091 `a rental and a flight that is cancelled`; A059, A088 `... with a price over $100 and a total over $1,000`): English allows both attachments; the earlier layers generate one.
- **2.2 in ASM** (A022 `an order placed by a suspended customer with an amount over $1,000`: `with` attaches to the customer, which has no amount; the order reading is not generated).

### Statements newly accepted (for independent judging): `dev-runs/newly-accepted.tsv`, 82

Columns: set, id, first configuration, status in (a), text, canonical, tree, layer, expected / key. All 82 first appear in (c); (b) adds none (CONS only removes, see "a deviation" below). By set: held-out 71 (68 rejected in (a), 3 accepted with another tree; 63 are key-tree hits, 8 near-misses with their own meaning), round 10 attacks 4, round 9 attacks 4, development 2 (both key-tree hits), round 8 1. My reading, not a judgement: M216 `An order has an item that costs over $50` (expected REJECT: price or cost) is accepted because the travel alias file maps `costs` to Item.cost only; the others I read as the English.

### Other findings

- **The literal section 1 ("a reading that fails is discarded") turns ambiguities into accepts, and they were wrong.** In the second measurement CONS discarded candidates inside ASM and fell back to ASM when it discarded round 9's reading. It produced 6 new accepts, all wrong on reading: `Oscar is brown` / `Rex is brown` (the person readings failed for choosing hair or eye colour, the pet reading was left), `Mark has a dog with Anna` (the other reading lost a name, the one left gives the dog two owners), `Iris, a person, has age 27` (×2, read as a company Iris), A247 (the discarded round 9 reading gave way to an ASM reading with `its` inside the negation). So the implementation deviates: **the verifier judges only the reading that would be accepted; a reading it fails still counts as a reading** (the statement is rejected, no other layer is asked, an ambiguity stays an ambiguity). With this, CONS and the FIX tree checks only ever turn an accept into a reject.
- **FIX also removes ASM wrong accepts nobody had judged**: round 8 A003 `The customer has at least 3 invoices with status suspended` (was: the customer is suspended) and B032 `The rental has a driver who is open` (was: the rental is open) are rejected by the 2.2 attachment rule.
- **Timeouts** (10 s per part, load dependent): development (a) 3, (b) 3, (c) 2 (W6-P22-a decided by L1 within the cap in (c)); none elsewhere.

## How CONS decides (Cons.java, TreeFacts.java)

Inputs: the statement text, the lexicon (Lx: model + alias files; with FIX on, also the GENERAL entries below) and the normalised tree string (the FP fingerprint's `norm`, the same form for L0, L1, L2, the round 9 stages and ASM). The rewrite trail, the canonical lines and the layer are not used.

1. **Classify** every word (round 10's classifier: longest phrase first; MODEL, LITERAL, CRITICAL, GLUE, UNKNOWN). An UNKNOWN word fails the statement whichever layer accepted it.
2. **Read the tree** (TreeFacts, a small parser of the tree language). It collects:
   - things: every declared variable with its type, and whether it is declared outside any negation group;
   - types: declared, navigated to (`$p.employer` → Company), counted, inverse-navigated (`orders(customer=$c)` → Order);
   - properties as (owner type, phrase), walked along paths with the model (`$order.product.category` → Order.product, Product.category), in filters (`[status=overdue]`, `[amount gt $200]`, `[date within last 30 day]`), aggregates (`sum(X . total)`), selections (`latest(X by date)`); relations `Owner.prop`;
   - values (owner, property, value) from `eq` / `ne` / filters / `is(x[flag])` / `becomes(x[p=v])`;
   - literals: money, numbers, durations (`90 day`), quoted text; names (`eq($x.name, "Mark")`);
   - logical items: `NEG` (`none(...)`, `none of{`, `not{`, a `not` clause), `NE` (`ne`, `not is(x[flag])`, `different`), comparisons (`GT`, `LT`, ... when a literal is compared; a direction-free class `C_S` / `C_W` / `T_S` / `T_W` when two paths are compared, because FP writes `a < b` as `b > a`), count bounds (`CUP` / `CDOWN` for `count(...) ≥ / > / ≤ / < N`), `BETWEEN`, `LAST`, `NEXT`, `AGO`, `AWAY`, `WITHIN`, `SUM`, `AVG`, `MAX`, `MIN`, `LATEST`, `EARLIEST`, `BECOMES`, `RISE`, `DROP`, `ANYOF`; anything else (an unknown function or group) is an item no text can account for.
3. **Read the text's logical items**, pairing words by position only: `not` + comparison = the complement (`not over` = `LE`, `not before` = `ONAFTER`); `not` + state word / value / property-and-value / `the same` = `NE`; `no`, `without`, `none`, and `not` before a thing after `has` / `have` / `does` or a relation verb = `NEG`; a `notvalue` alias (`unpaid`) = `NE`, and `not` + such an alias cancels; `becomes greater than` = `RISE`. `equals`, `exactly`, `the same`, `number of`, `has had`, `just`, `one of`, `both`, `another` / `other` are presence checks (an `eq`, a count or `none`, a window, a change, two things of one type). `any` after a negation adds nothing. `every`, `each`, `all`, `only`, `either`, `neither`, `never`, `or` (unless the tree has `any of`), `but`, `if`, `unless`, `when`, `?` can only fail.
4. **Compare** (all of these must hold):
   - every MODEL item is in the tree: a type word → a thing of that type; a relation word → that relation or its inverse partner (one property each way between two types); a property → that property on that owner (or an owner the parser could not type); a value → that (owner, property, value); an event clause → that event; `occurs` → an event;
   - LITERALS: the text's and the tree's literals are equal as multisets, with the integer exceptions for counts only: a bound `n` may appear as `n ± 1` when it is the right side of a count comparison (`more than 5 orders` = `at least 6`); a text `0` may be a tree `none` (`the number of X is 0`), or with `is not` / `more than` the existence `count ≥ 1`; `count < 1` = `none`; the tree's `count ≥ 1` needs no text literal (`has had an X in the last 30 days`). The names of the text and of the tree are the same set (a quoted text may be the name it states, `company "Globex"`);
   - logical items match one to one (equal, or the direction-free class of a two-path comparison, or a strict / non-strict bound on a count); so each negation of the text is a negation of the tree and the tree has none the text lacks;
   - **nothing of the tree unaccounted for**: every value of the tree is a value word of the text; every type of the tree is mentioned (type word, relation word whose target it is, a kind word such as `dog`, a name for a type with a naming property, an event clause); every property of the tree is named by the text (property word, relation word or its inverse partner, comparison alias), except where the model leaves no choice: **the single relation between two types** (an inverse pair counts once; `Airport.flights` with `Flight.origin` and `Flight.destination` present is not single), **the property of a value word that belongs to exactly one property of that type** (`overdue` → Invoice.status; `brown` on a Person is not, two properties have it), **the only money property of a thing when the text has an amount** (`an invoice over $500` → total), **the naming property of a name**, **the only date property of a thing in a time comparison, window or recency selection** (the schema's "a thing with exactly one date stands for it");
   - **things**: every thing the tree declares outside a negation is a distinct mention of the text that can denote its type (bipartite matching; a repeated name is one mention; pronouns are not mentions); a thing named inside a negation (`no overdue invoice`, `does not own any pets`; not the possessor in `none of the customer's invoices`) can only account for a thing the tree declares inside a negation. This is the "same number of times" for things; for properties and values CONS checks presence and the surplus, not repetition counts.
5. A phrase with several meanings (`total`: property or sum) passes if one combination of its meanings passes (at most 256 combinations).

Exceptions allowed and why: the converse comparison (FP's normalisation, an exact equivalence); the integer equivalences on counts (round 9's FP uses the same ones); the single-relation / single-property / only-money / only-date / naming members (the four cases where section 1 says the model leaves no choice). Nothing else is allowed.

## FIX: each rule and where it lives

The earlier layers (L0, L1, L2, the round 9 stages; experiment1015g/h) are called unchanged. Where a rule's behaviour lives in them, it is applied as a **statement check** (Guard.text, before any layer) or a **tree check** (Guard.tree, on the reading that would be accepted, any layer). The assembler (Asm, copied into experiment1015j) has the rules in its assembly, switched by `fix`.

| rule | in ASM (assembly) | statement / tree check (all layers) |
|---|---|---|
| 2.1 direction of a relation verb | a relation word is never swallowed into the noun before it as a compound (`person employs`, `company works for` were read as one noun, and the object then attached by every relation); the verb applies only from a subject whose type owns the relation (round 10's relVerb already required this) | — (round 9 does not use the alias files) |
| 2.2 attachment | a property, state word, `whose` possessive, or `with` / `that has` thing after `with` / `whose` / `that` / `which` / `who` / `where` attaches to the noun phrase it follows; when that noun phrase is the possessor in an of-phrase (`the invoice of the customer whose ...`) the head noun is generated as the rival; a relative clause after a comma attaches to the last thing mentioned | a modifier (comparison, `of <amount>`, `with`, `whose`, `that`, `which`, `who`) after two coordinated noun phrases rejects; `<object noun> with ... and <property>` rejects |
| 2.3 possessive + kind word | `X's dog`, `X's black dog` is a new thing related to X (not a state of X); `has a <property> <kind word>` (`has a kind dog`) rejects | a name followed by `'s` or `has [a / the]` and a kind word: the tree must not give the named thing that kind |
| 2.4 self-comparison | — | any comparison whose two sides are the same path rejects |
| 2.5 indefinite inside a negated / quantified subject | `No driver of an open rental ...` rejects (that scope is not assembled); a pronoun cannot refer to a thing inside a negation | the indefinite's type must not be declared outside the negation |
| 3.1 every part has a verb | — | each sentence needs a verb (copula, has / have / does, change, `has had`, `occurs`, an event clause, `exceeds` / `equals` / `differs from`, an alias that is a verb: `works for`, `costs`, `is worth`); a part after `and` / `,` that follows a negated part and starts with a state word (`is not overdue and paid`) rejects |
| 3.2 questions, commands, wishes, conditionals | — | `?`; a sentence starting with a question word (`which`, `what`, `who`, ...), an auxiliary (`is`, `does`, `has`, `can`, ...) or a command verb (`find`, `show`, `list`, `check`, ...); `if`, `unless`, `when`, `whenever`, `provided`; `should`, `must`, `want`, `need`, `please`, `let`, `may`, `will`, ... (a word classified as a name, `Mark`, `May`, is exempt) |
| 3.3 `has` + past participle | — | `has` / `have` (optionally `not`, `never`, `already`) + `been` / an irregular participle / an `-ed` word that is not a model noun or property rejects; `has had` and `has just <change>` (the fixed change phrases) are allowed |
| 4 naming | the stated type is the only one tried for that name: `Globex is a company` (a sentence of its own), `the pet Max` / `pet Max`, `pet "Max"`, `the person named Iris` / `called` (where the alias file has `named` / `called`), the apposition `Max, a pet, ...` (its words are dropped: it types the name, it is not a second thing); two stated types for one name reject; otherwise every naming type is generated and exactly one tree must survive (round 10) | a name whose type the statement states must have that type in the tree |

### GENERAL entries added (model-independent, FIX only)

| entry | why it cannot change meaning |
|---|---|
| `<N> dollars` / `<N> dollar` → the amount $N | a unit spelled out; the literal is the same amount |
| `<N> years old` / `<N> year old`: the number stays a number (not the duration `N years`), then `years old` is looked up as written (the alias files map it to age) | the tokeniser no longer destroys the phrase; without an alias for `years old` the statement still has an UNKNOWN word. Measured gain 0: `is 12 years old` puts the value before its property, a construct ASM does not have |
| number words twenty to ninety-nine (`thirty`, `forty-five`) | numerals |
| `own` directly after `its` / `his` / `her` / `their` → glue | `its own total` = `its total` |
| `inclusive` directly after `between <v> and <v>` → glue | `between` is already inclusive in the schema (`exclusive` is not added) |
| `equal` (only where `equal to` does not match: `have equal ages`) → `the same` | the same comparison as `have the same age` |

Not added (in the miss analysis' list but not safe or needing a construct): `was`, `has been`, `newly`, `still`, `for` as `of`, `switched to` (past tense), `add up to`, `combined`, `share`, `exists`, `nobody`, `him`, `zero` as `no`, `yes`.

## Every choice between accepting and rejecting

| # | where | choice |
|---|---|---|
| 1 | CONS / FIX tree checks judge only the reading that would be accepted; a failed reading still counts (deviation from "discarded", see Other findings) | reject-side |
| 2 | A round 9 reading that fails: the statement is rejected, ASM is not asked | reject-side |
| 3 | Surplus property allowed only for single relation, single-property value, only money property with an amount, naming property, only date in a time comparison | the money case is accept-side (gains A013, A014, A064, A144, C019 (r9), K005, W1-B25-a, W2-B25-b, W2-T20-b, W3-T20-a; M105 and A004 are then left to FIX 2.2) |
| 4 | Two-path comparisons matched without direction (FP writes the converse) | accept-side: CONS does not check which side is larger; ASM's word order does |
| 5 | Count bounds n ↔ n ± 1, 0 ↔ none, `count ≥ 1` ↔ existence | accept-side (exact equivalences) |
| 6 | Model items: presence and surplus are checked, repetition counts only for things | accept-side for properties / values said twice |
| 7 | A phrase with several meanings passes if one meaning combination passes | accept-side |
| 8 | `both` beside a coordination and `any` after a negation add nothing; `another` / `other` need two things of a type | accept-side |
| 9 | 2.2 in ASM: no rival to the noun followed except the head of an of-phrase | reject-side where the followed noun cannot take the modifier (A022 lost) |
| 10 | 2.2 statement checks for coordinated noun phrases and `with ... and <property>` | reject-side (A003, A059, A088, A091 lost; A004, M105, A142 removed) |
| 11 | 3.1 verbless part after a negated part only (not every verbless coordinated part: `is gold and active` is kept) | accept-side for un-negated gapping |
| 12 | 3.2 the wish / command word lists are closed lists; a word classified as a name is exempt | both |
| 13 | 3.3 any `-ed` word after `has` that is not a model noun / property is a participle | reject-side (`has registered pets` would be rejected) |
| 14 | 4: `named` / `called` count as stating the type only through the alias files' phrases | neither |
| 15 | 2.3 tree check: only for names (a type word possessor cannot be fused with a thing of another type) | accept-side |
| 16 | 2.5: a pronoun cannot refer into a negation (ASM) | reject-side |

## Not implemented

- Rules outside sections 1–4 that the remaining 17 would need: pronoun gender; bridging definites (`the customer` after a rental) and definites without an antecedent; two unlabelled things of one type in the earlier layers; event vs standing fact.
- Section 2.2's rivals inside the round 9 stages: they generate one attachment; only the two statement checks above stand in for them.
- Section 2.1 for an alias marked as inverse: the alias format has no such mark; every relation alias in the files reads from its owner type.
- A contradiction check (two values of one single-valued property, two owners of a pet): not in the rules; `Mark has a dog with Anna` would need it if the other reading had not been ambiguous.
- `distinct` (a schema word, `the number of distinct customers`) is not in the CRITICAL list, so CONS rejects it (5 held-out hits, X4–X6 H13).
- CONS's repetition count for properties and values (only presence and surplus are checked).

## Files and commands

| where | what |
|---|---|
| platform `template-registry-nlp-svo/src/test/java/io/casehub/template/registry/nlp/svo/experiment1015j/` | a copy of experiment1015i (round 10, unchanged there) plus `Cons` (CONS), `TreeFacts` (tree reader), `Guard` (FIX statement and tree checks); `Asm` and `Lx` with the FIX changes behind a flag (off = round 10 exactly); `Run11` (stages CONS, FIX, columns `cons`, `fix`); `Experiment1015jTest#safety` (CONS and FIX unit checks), `#aliasFixture`, `#run` |
| `round11/run_r11.py` | runner (from run_asm.py) |
| `round11/dev-runs/` | `<set>-<a|b|c>.tsv` (+ `.summary.txt`) for set = dev, ho, r9att, r10att, r8att; keys `key-dev-FPCTX.tsv`, `key-dev-ALL.tsv`, `key-ho-ALL.tsv`; `r8att-sentences.tsv` (round 8's attacks in sentences format); `score_r11.py` → `score.md`, `judged-wrong-amb.tsv`, `right-lost.tsv`, `newly-accepted.tsv` |

Output columns: round 10's 14 plus `cons` (CONS on: `pass` or `cons-fail: <missing / surplus items>`; off: `would pass` / `would fail: ...` for the accepted reading) and `fix` (FIX on: `rejected: <rule>`, `pass`, `discarded: <rule>`; off: `would pass` / `would reject: <rule>`).

```
# configuration (c) on a new sentences file (id <TAB> model <TAB> text [<TAB> kind])
python3 /Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/round11/run_r11.py <sentences.tsv> <out.tsv> ALL,ASM,CONS,FIX --aliases /Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/assembler/aliases/aliases-billing.tsv,/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/assembler/aliases/aliases-travel.tsv,/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/assembler/aliases/aliases-people.tsv --workers 10
#   (a) ALL,ASM   (b) ALL,ASM,CONS; options --variations f1,f2, --workers N (default 6), --cap MS (default 10000), --no-build
# scoring of the runs in dev-runs/
python3 /Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/round11/dev-runs/score_r11.py
# Maven entry
/Users/mdproctor/claude/casehub/slots/232/mvn --batch-mode -q -o -f /Users/mdproctor/claude/casehub/slots/232/platform/pom.xml -pl template-registry-nlp-svo -am test -Dtest=Experiment1015jTest#run -Dsurefire.failIfNoSpecifiedTests=false -Dexp.sentences=/abs/in.tsv -Dexp.out=/abs/out.tsv -Dexp.stages=ALL,ASM,CONS,FIX -Dexp.aliases=/abs/a1.tsv,/abs/a2.tsv,/abs/a3.tsv
```

Whole sets take 10–60 s each with 10 workers.

## Limits

In-sample (the rules' implementation was corrected on these sets three times); one run per configuration; the "same / other reading" status of round 8 rows is by canonical text (round 8 kept no tree; three equal-meaning pairs read by hand: B121, A174, C019); the newly accepted statements and the 6 different readings are my reading, not an independent judge's; CONS's lexicon is round 10's plus the FIX entries, so its UNKNOWN test is only as wide as that lexicon.
