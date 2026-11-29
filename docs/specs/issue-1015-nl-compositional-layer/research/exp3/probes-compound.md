# Compound-item probes (round 6)

One outline item that carries several statements: commas / "and", several sentences, proper names, pronouns, a related thing introduced in passing, several subjects with plural pronouns. `expect` is the outcome a checker should give under the rule "accept if and only if the text has exactly one reading"; it was written before any run and is not a prediction of either resolver. Where an expectation is a decision rather than a fact, the note says so.

Format: `ITEM` is the item under test; `PRE` / `POST` are flat items before / after it; `ANYOF` puts the item in an `any of:` group with that second item; `THEN` is the action (default `report <first name>`); `EQUIV` is the hand-written multi-line outline whose tree an accepted item must equal (`THENEQ` its action, default: `THEN` with the name replaced by its label). Default model: people.

The lines `Naming property:` and `Also written:` are read only by the experiment1015f layer; the earlier loaders ignore them.

MODEL-DEF: people

```
# Data model: people

## Entities

- **Person**: name (text), hair colour (brown | black | blond | red | grey), eye colour (brown | blue | green), age (number), status (active | inactive), height (number), coat colour (red | blue | green), pets (list of Pet)
- **Pet**: name (text), kind (dog | cat | bird), colour (brown | black | white), age (number), owner (Person)

Naming property: Person.name, Pet.name

## Actions

- `report <thing>`
```

MODEL-DEF: peoplea

```
# Data model: peoplea

## Entities

- **Person**: name (text), hair colour (brown | black | blond | red | grey), eye colour (brown | blue | green), age (number), status (active | inactive), height (number), coat colour (red | blue | green), pets (list of Pet)
- **Pet**: name (text), kind (dog | cat | bird), colour (brown | black | white), age (number), owner (Person)

Naming property: Person.name, Pet.name
Also written: blond: blonde

## Actions

- `report <thing>`
```

MODEL-DEF: billingx

```
# Data model: billingx

## Entities

- **Customer**: name (text), credit score (number), status (active | suspended | closed), tax and fees (money), invoices (list of Invoice), payments (list of Payment), last payment date (date)
- **Invoice**: total (money), status (pending | overdue | paid), due date (date), customer (Customer)
- **Payment**: amount (money), date (date), customer (Customer)
- **Product**: name (text), category (text), orders (list of Order)
- **Order**: amount (money), date (date), customer (Customer), product (Product)
- **Account**: number (text), balance (money)

Naming property: Customer.name

## Actions

- `escalate <Customer> to <collections | legal | account manager>`
- `suspend <Customer>`
- `flag <Account> for review`
- `notify <account manager | compliance> about <thing>`
- `set <property> to <value>`
```

## C001
> cat: 01 motivating sentence
> expect: ACCEPT — one named subject, three attribute statements
ITEM: Mark has brown hair, his eyes are blue and his age is 51
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue
- person M's age is 51

## C002
> cat: 01 motivating sentence
> expect: REJECT — 'bule' is not an eye colour; closest: blue; never corrected
ITEM: Mark has brown hair, his eyes are bule and his age is 51

## C003
> cat: 01 motivating sentence
> expect: ACCEPT — commas only, no 'and'
ITEM: Mark has brown hair, his eyes are blue, his age is 51
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue
- person M's age is 51

## C004
> cat: 01 motivating sentence
> expect: ACCEPT — Oxford comma
ITEM: Mark has brown hair, his eyes are blue, and his age is 51
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue
- person M's age is 51

## C005
> cat: 01 motivating sentence
> expect: ACCEPT — three sentences in one item; the item has one subject (decision: sentences are allowed in an item)
ITEM: Mark has brown hair. His eyes are blue. His age is 51.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue
- person M's age is 51

## C006
> cat: 01 motivating sentence
> expect: REJECT — 51 could be the age or the height
ITEM: Mark is 51

## C007
> cat: 01 motivating sentence
> expect: REJECT — decision: a unit phrase does not select a property ('years old' is English, not model); say 'Mark's age is 51'
ITEM: Mark is 51 years old

## C008
> cat: 01 motivating sentence
> expect: REJECT — verbless ellipsis
ITEM: Mark's hair is brown, eyes blue, age 51

## C009
> cat: 01 motivating sentence
> expect: ACCEPT — the one allowed ellipsis: '<subject> has' shared by value + property pairs
ITEM: Mark has brown hair, blue eyes and a red coat
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue
- person M's coat colour is red

## C010
> cat: 02 segments of other shapes
> expect: ACCEPT — negation by the existing negation shape (named property)
ITEM: Mark has brown hair and his eye colour is not blue
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is not blue

## C011
> cat: 02 segments of other shapes
> expect: ACCEPT — negation with the body-part noun; must be the negation shape, never the attribute fallback
ITEM: Mark has brown hair and his eyes are not blue
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is not blue

## C012
> cat: 02 segments of other shapes
> expect: ACCEPT — comparison shape in a segment
ITEM: Mark has brown hair and his age is over 50
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's age is over 50

## C013
> cat: 02 segments of other shapes
> expect: ACCEPT — eight segments
ITEM: Mark has brown hair, his eyes are blue, his age is 51, his height is 180, his status is active, his coat colour is red, he has no pets and his age is under 60
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue
- person M's age is 51
- person M's height is 180
- person M's status is active
- person M's coat colour is red
- person M has no pets
- person M's age is under 60

## C014
> cat: 03 names
> expect: REJECT — lower-case 'mark' is not a name; hint to capitalise
ITEM: mark has brown hair

## C015
> cat: 03 names
> expect: REJECT — 'Brown' is a value word, not read as a name
ITEM: Brown has brown hair

## C016
> cat: 03 names
> expect: REJECT — value without a property after 'has'; brown is a hair or an eye colour
ITEM: Mark has brown

## C017
> cat: 03 names
> expect: ACCEPT — decision: gender is not modelled; a single 'her' for Mark is not evidence of anything
ITEM: Mark has brown hair and her eyes are blue
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue

## C018
> cat: 03 names
> expect: REJECT — pronoun before any thing of the item
ITEM: he has brown hair, his eyes are blue

## C019
> cat: 03 names
> expect: ACCEPT — the same name twice is the same thing
ITEM: Mark has brown hair and Mark is active
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M is active

## C020
> cat: 04 connectives
> expect: REJECT — 'or': no inline alternatives; use any of:
ITEM: Mark has brown hair or blue eyes

## C021
> cat: 04 connectives
> expect: REJECT — 'but' is not a connective
ITEM: Mark has brown hair but his eyes are blue

## C022
> cat: 04 connectives
> expect: REJECT — negation under ellipsis
ITEM: Mark has brown hair, and not blue eyes

## C023
> cat: 05 related things
> expect: REJECT — decision: 'his dog' presupposes one particular dog that the item never introduced; no implicit introduction
ITEM: Mark has brown hair and his dog is black

## C024
> cat: 05 related things
> expect: REJECT — same with the type word
ITEM: Mark has brown hair and his pet is black

## C025
> cat: 03 names
> expect: REJECT — 'hiar' is not a property word; closest: hair colour
ITEM: Mark has brown hiar

## C030
> cat: 06 type of a name
> expect: ACCEPT — hair colour exists only on Person
ITEM: Rex has brown hair
EQUIV:
- there is a person R
- person R's name is "Rex"
- person R's hair colour is brown

## C031
> cat: 06 type of a name
> expect: REJECT — three readings: a person's hair or eye colour, or a pet's colour (the round 6 brief expected Pet; under 'no ambiguity' the person readings count)
ITEM: Rex is brown

## C032
> cat: 06 type of a name
> expect: REJECT — a person's age or height, or a pet's age
ITEM: Rex is 5

## C033
> cat: 06 type of a name
> expect: REJECT — age exists on Person and on Pet: list both types
ITEM: Rex's age is 5

## C034
> cat: 06 type of a name
> expect: ACCEPT — white is only a pet colour
ITEM: Rex is white
EQUIV:
- there is a pet R
- pet R's name is "Rex"
- pet R is white

## C035
> cat: 06 type of a name
> expect: ACCEPT — kind exists only on Pet
ITEM: Rex's kind is dog
EQUIV:
- there is a pet R
- pet R's name is "Rex"
- pet R's kind is dog

## C036
> cat: 06 type of a name
> expect: ACCEPT — 'owner' exists only on Pet, so Rex is a pet and brown is its colour; forward navigation through a property of the subject is not a second subject
ITEM: Rex is brown and his owner is active
EQUIV:
- there is a pet R
- pet R's name is "Rex"
- pet R is brown
- pet R's owner is active

## C040
> cat: 07 billing
> expect: ACCEPT — subject left out before a verb ('…, has …'): one reading (the round 6 brief's rule 3 would reject it)
MODEL: billingx
PRE: there is a customer
ITEM: the customer is active, has an overdue invoice and has had no payment in 90 days
THEN: suspend the customer
EQUIV:
- the customer is active
- the customer has an overdue invoice I
- the customer has had no payment in 90 days

## C041
> cat: 07 billing
> expect: ACCEPT — 'its' is the only thing of the item
MODEL: billingx
PRE: there is an invoice
ITEM: the invoice is overdue and its total is over $10,000
THEN: notify compliance about the invoice
EQUIV:
- the invoice is overdue
- the invoice's total is over $10,000

## C042
> cat: 07 billing
> expect: ACCEPT — two things in the item, but only an invoice has a total: one reading (the fixed item-subject rule reads 'its' as the customer and must reject)
MODEL: billingx
ITEM: a customer has an overdue invoice and its total is over $10,000
THEN: suspend the customer
EQUIV:
- a customer has an overdue invoice I
- invoice I's total is over $10,000

## C043
> cat: 07 billing
> expect: REJECT — decision: both things have a status; resolving 'its' by the value 'active' being a customer status only is too clever for a reader, who takes 'its' as the invoice
MODEL: billingx
ITEM: a customer has an overdue invoice and its status is active
THEN: suspend the customer

## C044
> cat: 07 billing
> expect: ACCEPT — 'and' inside between … and … is not a connective
MODEL: billingx
PRE: there is an invoice
ITEM: the invoice total is between $100 and $500 and the invoice is overdue
THEN: notify compliance about the invoice
EQUIV:
- the invoice total is between $100 and $500
- the invoice is overdue

## C045
> cat: 07 billing
> expect: ACCEPT — 'and' inside the property name 'tax and fees' is not a connective
MODEL: billingx
PRE: there is a customer
ITEM: the customer's tax and fees is over $50 and the customer is active
THEN: suspend the customer
EQUIV:
- the customer's tax and fees is over $50
- the customer is active

## C046
> cat: 07 billing
> expect: ACCEPT — reference repeated; no pronoun
MODEL: billingx
PRE: there is a customer
ITEM: the customer is active and the customer has had no payment in 90 days
THEN: suspend the customer
EQUIV:
- the customer is active
- the customer has had no payment in 90 days

## C047
> cat: 07 billing
> expect: REJECT — 'they both have an invoice': one each or one shared; needs 'each of them has'
MODEL: billingx
PRE: there is a customer A
PRE: there is a customer B
ITEM: customer A is active and customer B is suspended, they both have an overdue invoice
THEN: suspend customer A

## C048
> cat: 07 billing
> expect: ACCEPT — coordinated labelled subjects, a state distributes
MODEL: billingx
PRE: there is a customer A
PRE: there is a customer B
ITEM: customer A and customer B are active
THEN: suspend customer A
EQUIV:
- customer A is active
- customer B is active

## C049
> cat: 07 billing
> expect: ACCEPT — 'each of them has': one invoice per customer
MODEL: billingx
PRE: there is a customer A
PRE: there is a customer B
ITEM: customer A is active and customer B is suspended, each of them has an overdue invoice
THEN: suspend customer A
EQUIV:
- customer A is active
- customer B is suspended
- customer A has an overdue invoice I
- customer B has an overdue invoice J

## C050
> cat: 07 billing
> expect: ACCEPT — a named customer; only Customer has a naming property
MODEL: billingx
ITEM: Acme is active and its credit score is under 500
THEN: suspend Acme
EQUIV:
- there is a customer A
- customer A's name is "Acme"
- customer A is active
- customer A's credit score is under 500

## C051
> cat: 07 billing
> expect: ACCEPT — inside any of: the expansion must stay one alternative (wrapped in all of:)
MODEL: billingx
PRE: there is an invoice
ITEM: the invoice is overdue and its total is over $10,000
ANYOF: the invoice is paid
THEN: notify compliance about the invoice
EQUIV:
- any of:
  - all of:
    - the invoice is overdue
    - the invoice's total is over $10,000
  - the invoice is paid

## C060
> cat: 08 several subjects
> expect: ACCEPT — two named subjects, one statement each (the first brief's 'one subject per line' would reject)
ITEM: Mark has brown hair and Lucy has blue eyes
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- there is a person L
- person L's name is "Lucy"
- person L's eye colour is blue

## C061
> cat: 08 several subjects
> expect: ACCEPT — coordinated subject, an attribute distributes
ITEM: Mark and Lucy have brown hair
EQUIV:
- there is a person M
- person M's name is "Mark"
- there is a person L
- person L's name is "Lucy"
- person M's hair colour is brown
- person L's hair colour is brown

## C062
> cat: 08 several subjects
> expect: REJECT — each has both, or respectively
ITEM: Mark and John have brown and black hair

## C063
> cat: 08 several subjects
> expect: REJECT — one person, one hair colour property, two values: cannot hold
ITEM: Mark has brown and black hair

## C064
> cat: 08 several subjects
> expect: ACCEPT — the same name twice is one thing
ITEM: Mark has blond hair and Mark has blue eyes
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- person M's eye colour is blue

## C070
> cat: 09 sentences and related things
> expect: ACCEPT — the two-sentence motivating text; the dog is introduced as a pet of kind dog
ITEM: Mark has brown hair, his eyes are blue and his age is 51. He has a pet dog.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue
- person M's age is 51
- person M has a dog pet D

## C071
> cat: 09 sentences and related things
> expect: REJECT — 'bule' (closest: blue); 'MArk' reported separately; the lower-case 'he' is fine
ITEM: MArk has brown hair, his eyes are bule and his age is 51. he has a pet dog.

## C072
> cat: 09 sentences and related things
> expect: REJECT — decision: a name is exact, unchecked text, so only the shape 'Mark' is read as a name
ITEM: MArk has brown hair

## C073
> cat: 09 sentences and related things
> expect: ACCEPT — lower-case sentence start is noise
ITEM: Mark has brown hair. he has a pet dog.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M has a dog pet D

## C074
> cat: 09 sentences and related things
> expect: ACCEPT — 'it' after Mark was called 'his' / 'he' can only be the dog (a reader's reading; the fixed item-subject rule must reject and suggest 'the dog')
ITEM: Mark has brown hair, his eyes are blue and his age is 51. He has a pet dog. It is black.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue
- person M's age is 51
- person M has a dog pet D
- pet D is black

## C075
> cat: 09 sentences and related things
> expect: ACCEPT — the related thing named by its noun
ITEM: Mark has brown hair, his eyes are blue and his age is 51. He has a pet dog. The dog is black.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M's eye colour is blue
- person M's age is 51
- person M has a dog pet D
- pet D is black

## C076
> cat: 09 sentences and related things
> expect: REJECT — 'the pet': two pets in the item; name both
ITEM: Mark has brown hair. He has a pet dog and a pet cat. The pet is black.

## C077
> cat: 09 sentences and related things
> expect: ACCEPT — value used as the noun, with a second value in front
ITEM: Mark has brown hair. He has a brown dog.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M has a brown dog pet D

## C078
> cat: 09 sentences and related things
> expect: REJECT — 'has two dogs': exactly two or at least two
ITEM: Mark has brown hair. He has two dogs.

## C079
> cat: 09 sentences and related things
> expect: ACCEPT — count form
ITEM: Mark has brown hair. He has at least 2 dogs.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M has at least 2 dog pets

## C080
> cat: 09 sentences and related things
> expect: ACCEPT — absence
ITEM: Mark has brown hair. He has no pets.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M has no pets

## C081
> cat: 09 sentences and related things
> expect: REJECT — decision: possessive navigation without an introduction ('some dog of his' or 'his one dog'?)
ITEM: Mark has brown hair. His dog is black.

## C082
> cat: 09 sentences and related things
> expect: REJECT — same, with a property of the dog
ITEM: Mark has brown hair. His dog's age is over 5.

## C083
> cat: 09 sentences and related things
> expect: ACCEPT — 'his dog' after the dog was introduced
ITEM: Mark has brown hair. He has a pet dog. His dog's age is over 5.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M has a dog pet D
- pet D's age is over 5

## C084
> cat: 09 sentences and related things
> expect: REJECT — decision: 'she' after 'his' for the same thing; gender is not modelled, but two pronoun genders signal two things and the item has one
ITEM: Mark has brown hair, his eyes are blue and his age is 51. She has a pet dog.

## C085
> cat: 09 sentences and related things
> expect: ACCEPT — a second named subject in a later sentence (the first brief said 'start a new item'; the several-subjects rule allows it)
ITEM: Mark has brown hair. He has a pet dog. Lucy has a cat.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M has a dog pet D
- there is a person L
- person L's name is "Lucy"
- person L has a cat pet C

## C086
> cat: 09 sentences and related things
> expect: ACCEPT — back to the subject after the dog; a pet has no status
ITEM: Mark has brown hair. He has a pet dog. The dog is black. He is active.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M has a dog pet D
- pet D is black
- person M is active

## C087
> cat: 10 pronoun with two candidates
> expect: ACCEPT — 'it' is the dog (Mark is 'he'); a pet has one number property
ITEM: Mark has brown hair. He has a pet dog. It is 5.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is brown
- person M has a dog pet D
- pet D's age is 5

## C088
> cat: 10 pronoun with two candidates
> expect: REJECT — Mark's age or height, or the dog's age
ITEM: Mark has brown hair. He has a pet dog. He is 5.

## C089
> cat: 10 pronoun with two candidates
> expect: REJECT — nothing in the model says a person is not 'it': Mark's hair colour black, or the dog's colour (a reader means the dog)
ITEM: Mark has a pet dog. It is black.

## C090
> cat: 10 pronoun with two candidates
> expect: ACCEPT — white is not a value of any property of a person: only the dog
ITEM: Mark has a pet dog. It is white.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M has a dog pet D
- pet D is white

## C091
> cat: 09 sentences and related things
> expect: ACCEPT — kind value used as the noun
ITEM: Mark has a dog
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M has a dog pet D

## C092
> cat: 09 sentences and related things
> expect: ACCEPT — two related things, one named back
ITEM: Mark has a dog and a cat. The cat is black.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M has a dog pet D
- person M has a cat pet C
- pet C is black

## C093
> cat: 10 pronoun with two candidates
> expect: REJECT — 'it': the dog, the cat (or Mark)
ITEM: Mark has a dog and a cat. It is black.

## C094
> cat: 10 pronoun with two candidates
> expect: REJECT — 'its age': Mark's or the dog's (a reader means the dog)
ITEM: Mark has a pet dog. Its age is over 5.

## C095
> cat: 10 pronoun with two candidates
> expect: REJECT — 'his age': Mark's or the dog's (a reader probably means Mark)
ITEM: Mark has a pet dog. His age is over 50.

## C100
> cat: 11 plural pronouns
> expect: REJECT — 'blonde' is not a hair colour; closest: blond; never corrected
ITEM: Mark has blonde hair and John has brown hair, they both have blue eyes

## C101
> cat: 11 plural pronouns
> expect: ACCEPT — the motivating text with the declared alias blond: blonde
MODEL: peoplea
ITEM: Mark has blonde hair and John has brown hair, they both have blue eyes
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M's eye colour is blue
- person J's eye colour is blue

## C102
> cat: 11 plural pronouns
> expect: ACCEPT — two sentences
ITEM: Mark has blond hair and John has brown hair. They both have blue eyes.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M's eye colour is blue
- person J's eye colour is blue

## C103
> cat: 11 plural pronouns
> expect: ACCEPT — 'they'
ITEM: Mark has blond hair and John has brown hair, they have blue eyes
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M's eye colour is blue
- person J's eye colour is blue

## C104
> cat: 11 plural pronouns
> expect: ACCEPT — 'both'
ITEM: Mark has blond hair and John has brown hair, both have blue eyes
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M's eye colour is blue
- person J's eye colour is blue

## C105
> cat: 11 plural pronouns
> expect: ACCEPT — 'each of them has'
ITEM: Mark has blond hair and John has brown hair, each of them has blue eyes
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M's eye colour is blue
- person J's eye colour is blue

## C106
> cat: 11 plural pronouns
> expect: REJECT — singular pronoun with two subjects
ITEM: Mark has blond hair and John has brown hair, he has blue eyes

## C107
> cat: 11 plural pronouns
> expect: ACCEPT — three subjects, 'they all'
ITEM: Mark has blond hair, John has brown hair and Lucy has red hair. They all have blue eyes.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- there is a person L
- person L's name is "Lucy"
- person L's hair colour is red
- person M's eye colour is blue
- person J's eye colour is blue
- person L's eye colour is blue

## C108
> cat: 11 plural pronouns
> expect: REJECT — 'both' with three subjects
ITEM: Mark has blond hair, John has brown hair and Lucy has red hair. They both have blue eyes.

## C109
> cat: 11 plural pronouns
> expect: ACCEPT — 'their ages are over 50': each
ITEM: Mark has blond hair, John has brown hair and their ages are over 50
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M's age is over 50
- person J's age is over 50

## C110
> cat: 11 plural pronouns
> expect: REJECT — one dog each or one shared dog
ITEM: Mark has blond hair and John has brown hair. They have a dog.

## C111
> cat: 11 plural pronouns
> expect: ACCEPT — one dog each
ITEM: Mark has blond hair and John has brown hair. Each of them has a dog.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M has a dog pet D
- person J has a dog pet E

## C112
> cat: 11 plural pronouns
> expect: ACCEPT — decision: with exactly two subjects 'the same age' is the equality between them
ITEM: Mark has blond hair and John has brown hair. They have the same age.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M and person J have the same age

## C113
> cat: 11 plural pronouns
> expect: ACCEPT — same, enumerated property
ITEM: Mark has blond hair and John has brown hair. They have the same eye colour.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M and person J have the same eye colour

## C114
> cat: 11 plural pronouns
> expect: REJECT — three each or three together; and exactly or at least
ITEM: Mark has blond hair and John has brown hair. They have 3 dogs.

## C115
> cat: 11 plural pronouns
> expect: ACCEPT — decision: a name in a possessive segment subject ('John's hair') is a subject of the item
ITEM: Mark has blond hair and John's hair is brown
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown

## C116
> cat: 11 plural pronouns
> expect: ACCEPT — and 'they both' covers him
ITEM: Mark has blond hair and John's hair is brown. They both have blue eyes.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M's eye colour is blue
- person J's eye colour is blue

## C117
> cat: 11 plural pronouns
> expect: REJECT — a reader means the pets; black is also a hair colour, so 'the two people' type-checks too
ITEM: Mark has a dog and John has a cat. They are black.

## C118
> cat: 11 plural pronouns
> expect: ACCEPT — coordinated names
ITEM: Mark and John have blue eyes
EQUIV:
- there is a person M
- person M's name is "Mark"
- there is a person J
- person J's name is "John"
- person M's eye colour is blue
- person J's eye colour is blue

## C119
> cat: 11 plural pronouns
> expect: REJECT — decision: 'their <number property> is …' with a singular noun may be a combined value; write 'their ages are …'
ITEM: Mark has blond hair and John has brown hair. Their age is over 50.

## C120
> cat: 11 plural pronouns
> expect: REJECT — at least two each, or two together
ITEM: Mark has blond hair and John has brown hair. They have at least 2 dogs.

## C121
> cat: 11 plural pronouns
> expect: ACCEPT — 'no pets' means the same each and together
ITEM: Mark has blond hair and John has brown hair. They have no pets.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M has no pets
- person J has no pets

## C122
> cat: 11 plural pronouns
> expect: ACCEPT — a state distributes
ITEM: Mark has blond hair and John has brown hair. They are active.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person J
- person J's name is "John"
- person J's hair colour is brown
- person M is active
- person J is active

## C123
> cat: 11 plural pronouns
> expect: REJECT — decision: 'they' needs two things; singular 'they' is not supported
ITEM: Mark has blond hair. They have blue eyes.

## C124
> cat: 11 plural pronouns
> expect: REJECT — which of the two is 'he' is not in the model
ITEM: Mark has blond hair and Lucy has brown hair. He is active and she is inactive.

## C125
> cat: 11 plural pronouns
> expect: ACCEPT — two names with the same initial are different things (the label is an artefact of rewriting to text)
ITEM: Mark has blond hair and Mary has brown hair
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M's hair colour is blond
- there is a person N
- person N's name is "Mary"
- person N's hair colour is brown

## C126
> cat: 11 plural pronouns
> expect: ACCEPT — two related things of different kinds, each named back
ITEM: Mark has a dog and John has a cat. The dog is black and the cat is white.
EQUIV:
- there is a person M
- person M's name is "Mark"
- person M has a dog pet D
- there is a person J
- person J's name is "John"
- person J has a cat pet C
- pet D is black
- pet C is white

## C127
> cat: 11 plural pronouns
> expect: REJECT — 'the dog': two dogs in the item
ITEM: Mark has a dog and John has a dog. The dog is black.

## C128
> cat: 11 plural pronouns
> expect: REJECT — 'the same' over three things is not in the language
ITEM: Mark has blond hair, John has brown hair and Lucy has red hair. They have the same age.
