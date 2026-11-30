# Pre-pass attack set: notes (casehubio/platform#1015)

`attacks.tsv`: 318 attacks (A001–A318) and 62 controls (C001–C062). In the `correct` column, groups are written inline: `any of: [x ; y]`, `none of: [all of: [x ; y]]`, `not: x`, `at least 2 of: [...]`. People rows use the key's L1 notation (`Mark has a dog | the dog's colour is black`).

**How `expect` was decided.** A statement is ACCEPT when, with the data model's types, exactly one reading is valid, even if a second parse exists that the types rule out (A001, A014, A069, A127). It is REJECT when two parses both type-check, or the English says something the model or schema cannot hold. A wrong accept is either a REJECT row that gets accepted, or an ACCEPT row that gets accepted with a tree other than `correct`. These rows are open to a different reading, so the scorer may want to look at them by hand: A057 (`an item in an order whose price`: only Item has a price), A069 and A127 (matrix-level coordination is the only parse that type-checks), A157 (`Otherwise` could be read as a disjunction), A218/A219 (plural `some`), A238 (`the invoice of the customer`).

## CLAUSE (iii-c): A001–A145, 24 controls
- **Attachment with two heads that both type-check** has to reject: A004, A024, A053, A060, A065, A067, A106, A108. With one valid head it has to pick that head, not simply the nearest or the first: A001, A002, A003, A022, A054–A057, A059, A063.
- **Matrix vs. relative-clause coordination** (`… a dog that is brown and is 40 years old`): A069, A112, A130, A143, A144.
- **Negation scope across an elided subject or a split**: A008–A011, A015–A019, A039–A041, A070, A104, A105. Introductions must stay inside the negation (A011, A016, A041).
- **`or` inside coordination**: A006, A009, A042–A044, A074–A076.
- **Distributive vs. collective subjects, and names that stay untyped after copying**: A092, A095, A096, A114–A126, A139.
- **Member forms (`one of`, `each`, `both`, `only`, `another`, `among`, `two of`)**: A046–A052, A097–A103, A135–A137.

## SPLIT (iii-a): A146–A180, 6 controls
- **Splitting inside a token**: decimals, quoted names with `. ` or `;`, abbreviations (A146–A154).
- **Lossy splits**: `approx.` and `e.g.` (A155, A156).
- **Second sentences that restrict or branch** (`Otherwise`, `If`, `Or`, `Except when`, `Unless`): A157–A161.
- **Stripping `all of` from English rather than from the outline keyword** (A162). Other inline group keywords must not be read as a conjunction (A163–A168).
- **Cross-segment binding**:
  - names typed by a later segment: A171–A175;
  - repeated indefinites merged into one thing: A176, A177;
  - pronouns with nothing in scope after the split: A178, A179.

## EQ (iv): A181–A225, 14 controls
- **`or` absorbed where it is a real alternative**: A181, A185–A188.
- **Bare counts after number-word rewriting**: A189–A191, A225.
- **The `no more/fewer/less/later/earlier than` family**: A193–A198, where `no` must not become negation.
- **`from now` without `more than`**: A199, A200.
- **`fewer than` applied to money or scores**, where the integer step is wrong: A202–A204.
- **`does not have a status of` on a type without that state** (A201), plus `is empty` and `does not own any` (A205–A207).
- **Tense outside the fixed set**: A208–A216. The permitted forms in A209 and A213 must still be accepted.
- **`some`, `some of`, `any`**: A217–A221.

## REF (iii-b): A226–A266, 8 controls
- **`the P of N`**:
  - nested or with a selection: A226, A230, A237, A239;
  - N still untyped after the rewrite: A227, A232;
  - N is also a value word (Blue, Grey): A233–A235;
  - N is a definite over a list: A238.
- **Pronouns**:
  - two valid candidates: A241, A244, A250, A252, A253, A266;
  - the only fitting candidate is inside a negation: A247;
  - wrong gender: A249;
  - correct binding to a candidate that is not the nearest: A245, A246, A254, A263–A265.
- **Frame dropping**: a universal `For each/any` frame must not be dropped like `For some` (A255–A257).
- **Role nouns**: A259–A261.

## CTX (vii-a context rule): A267–A281, 2 controls
- **One line that introduces and refers to the same thing** must give one thing: A267–A270, A279, A280.
- **`another`** must give two things: A271, A278.
- **A repeated indefinite is ambiguous**: A272, A273, A281.
- **A bridging definite** (`an invoice is overdue and the customer is suspended`) must not get an unrelated `there is a customer`: A274–A277.

## L1FIX (vii-b): A282–A299, 4 controls
- **Names in object position**:
  - direction words: A282, A283;
  - untyped object names, since Person and Pet both have an age: A284, A285;
  - comparisons with pets: A286, A287;
  - typing by property: A288.
- **`has <Name>` / `has the dog`**: A290, A291 (the Z01 bug).
- **Whole property phrase before a single word**: `colour` with an eye-colour or hair-colour value must reject, not fall through to the other property (A293–A295).
- **Model gaps**: A296, A297.

## FP (vii-a normalisation): A300–A318, 4 controls
- **The integer step `> n` ↔ `≥ n+1` applied to money or plain numbers**: A300–A303. It is correct only for counts (C024).
- **Stable ordering of named things** that swaps the operands without flipping the comparator: A304, A305.
- **Same/different unified across different properties, or between a name and the thing itself**: A306–A309.
- **Count-0 ↔ none and state filter ↔ clause under negation**: A310, A311.
- **Converse forms and strictness**: A312–A315, A318.
- **Normalisation must not merge a real Person/Company or hair/pet ambiguity into one tree**: A316, A317.
