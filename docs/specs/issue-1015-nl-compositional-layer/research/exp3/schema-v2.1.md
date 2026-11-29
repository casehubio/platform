# Rule language schema (experiment draft v2.1)

You write business rules in this structured English. Text that does not follow the schema is rejected. Do not invent keywords or sentence forms. One intent may need more than one rule or definition; write each as its own block.

The schema has two parts: this language description, which never changes, and a **data model** (a separate section, appended below or supplied with the task) that lists the things, properties, events and actions you may mention. Use only words from the data model.

Changes from v2: `on or before` / `on or after`; `within <duration> of` stated as inclusive; event-anchored windows for counts and absence; a section of NOTE lines only is a decline (DECLINED); the firing rule is restated and says nothing about how often a rule fires over time; guidance for negated groups.

## Data model format

```
# Data model: <name>
## Entities
- **<Type>**: <property> (<type>), <property> (<type>), ...
## Events
- **<event name>**: <property> (<type>), ... — clause: `<event clause>`
Default correlation: <property>
## Actions
- `<action form with <slots>>`
```

Property types: `text`, `number`, `money`, `date`, `time`, `yes/no`, a list of state words (`pending | overdue | paid`), another type (`Customer`), or `list of <Type>`. A type's word in rules is its name in lower case (`Customer` -> `customer`, plural `customers`). Events are things too: an event name is used like a type word (`the purchase`, `purchase A`).

## Outline

A rule is an outline. Keywords end with a colon. Each item starts with `- ` and is indented two spaces per level. Each item is either a group keyword or exactly one clause.

```
Rule: <name>
When all of the following hold:
- <clause or group>
then:
- <action>
```

The first condition line may also be `When any of the following hold:`.

Groups (may nest): `- all of:` | `- any of:` | `- none of:` | `- exactly one of:` | `- at least <N> of:` | `- not: <clause>` (one clause, same line).

Definition (a named condition for any type):

```
Definition: an order is large if all of the following hold:
- the order amount is over $5,000
```

`if any of the following hold:` is also allowed. Inside, `the order` is the thing being defined. A defined term is used as a clause (`an order is large`, `the order is large`, `not: the order is large`) or as a word before the noun, exactly like a state word (`the customer has a large order`, `the number of large orders of the customer`). A term must not be a state word of that type. Definitions may not refer to themselves.

## Introducing and referring

A thing is introduced the first time it appears with `a` / `an`, and referred to afterwards with `the`.

- `there is a customer` | `a customer is active` | `a customer's credit score is under 500` | `a customer has an overdue invoice` (introduces both)
- Several things of one type: give each a capital letter when introducing it (`a customer A has an order C`), then use the letter without an article (`customer A`, `order C`). Different letters always mean different things.
- For exactly two, `another` also works: `the customer has another order` introduces a different order; refer to it as `the other order`.
- `the <type>` with two candidates is rejected; use letters.
- Always refer to a thing by its type word, not by the property it was reached through: after `a flight has a passenger A` (passengers are customers) write `customer A`, not `passenger A`.
- Something introduced inside `any of:`, `none of:`, `exactly one of:`, `at least <N> of:` or `not:` cannot be referred to outside that item. Each item of such a group is separate: a second item cannot see what the first item introduced.
- To negate a combination ("no order over $200"), keep the introduction inside the negation: put the lines together under a nested `- all of:` inside the `- none of:`, or state a zero count (`the customer has no large orders`, `the number of orders of the customer with total over $200 is 0`). Never move the introduction out of a `none of:` / `not:`; that would require the thing to exist.

```
- none of:
  - all of:
    - the customer has an order
    - the order total is over $200
```

**Firing.** A rule that matches fires. Things an action mentions are acted on individually; everything else only has to exist. ("There is some invoice such that ..." — to act on each invoice, mention the invoice in an action.) This language does not say how often a matching rule fires over time.

## Clauses

One clause per line. A clause never contains "and", "or", "if", "unless", "but", commas, or a relative clause ("that", "which", "whose", "who", "where"). Use groups and extra lines instead. (The only fixed forms with "and" / "or" are `between ... and ...`, `... and ... have the same ...`, `on or before` and `on or after`.)

Navigation (how things are related — you never write key equality):

- `the customer has an order` | `the customer has an overdue invoice B` — works in either direction of a relationship in the data model (Order has `customer`, so a customer "has" orders)
- `the customer of the order` | `the order's customer` | `the product of order A` — a related thing, usable wherever a thing is
- `the product of order A is the product of order B` | `... is not ...` — same / different thing
- `order A and order B have the same product` | `payment A and payment B have different dates` — same / different property value, for things with no relationship between them

Possession and existence:

- `the customer has no invoices` | `the customer has no pending invoices` | `the customer has no other orders` (none besides those already mentioned)
- `the customer has at least <N> overdue invoices` (also `at most`, `exactly`)
- `the customer has had no payment in <duration>` | `the customer has had a payment in <duration>` (counted back from now; `in the last <duration>` means the same)
- anchored on an event or date instead of now: `the account has had no login in the <duration> before the withdrawal` | `the account has had a fraud warning within <duration> of the withdrawal`
- `there is a payment` | `there is no suspended customer`

Property access (three equivalent forms): `the invoice total` | `the total of the invoice` | `the invoice's total`

Comparison:

- `<property> is over <value>` (also `is more than`, `exceeds`) | `is under` (also `is less than`) | `is at least` | `is at most`
- `<property> is <value>` (also `equals`) | `<property> is not <value>` | `<property> is between <value> and <value>`

State and yes/no properties: `the invoice is overdue` | `the invoice is not paid` | `the driver is barred`

Change (triggering clauses; true at the moment of the change):

- `the invoice becomes paid` | `the customer becomes suspended`
- `the customer's credit score drops below 500` | `the account balance rises above $10,000`

Dates and times:

- against now: `<date> is more than <duration> ago` | `is within the last <duration>` | `is within the next <duration>` | `is more than <duration> away`
- against each other: `<date> is before <date>` | `is after <date>` | `is on or before <date>` | `is on or after <date>` | `is on the same day as <date>`
- distance: `<date> is within <duration> of <date>` (either order) | `is within <duration> after <date>` | `is within <duration> before <date>` | `is more than <duration> after <date>` | `is more than <duration> before <date>`
- Inclusivity: `before` and `after` are strict (equal moments do not count); `on or before` / `on or after` include equality. `within <duration> of` is inclusive: a distance of exactly the duration counts, and so does a distance of zero. `more than <duration>` is strict.
- A thing with exactly one date or time property may stand for that date: `order A is within 7 days of order B`, `the return is after the purchase`.

Selection (usable wherever a thing is):

- `the most recent payment of the customer` | `the earliest order of the customer` (by the type's only date property; state words allowed: `the most recent overdue invoice of the customer`)
- `the order of the customer with the highest amount` | `... with the lowest amount`
- `the amount of the most recent payment of the customer is under $100`

Counts and aggregates (usable wherever a property is):

- `the number of invoices of the customer` | `the number of overdue invoices of the customer` | `the number of gold customers` (all of them)
- `the number of distinct customers of the orders of the product`
- `the sum of the invoice totals of the customer` (also `the highest`, `the lowest`, `the average`): `the highest overdue invoice total of the customer`
- one window, at the end. Counted back from now: `the number of orders of the product in the last 30 days` | `the sum of the payment amounts of the customer in the last 7 days`. Anchored on an event or date: `the number of withdrawals of the account in the 60 seconds before the withdrawal` | `the number of withdrawals of the account within 60 seconds of the withdrawal`
- one property filter, before the window: `the number of orders of the customer with amount over $1,000` (operators: `over`, `under`, `at least`, `at most`, `equal to`)
- for anything richer, write a Definition and use its term as a word before the noun.

Event-anchored windows: the anchor is a date or time, or a thing with exactly one date or time property (`the withdrawal`, `withdrawal A`). `in the <duration> before <anchor>` covers the stretch that ends just before the anchor and does not include the anchor's own moment, so the anchoring event is not counted. `within <duration> of <anchor>` is inclusive on both sides and includes the anchor's own moment, so the anchoring event is counted if it is one of the things counted.

Values: numbers (`700`), money (`$10,000`), percentages (`15%`), durations (`90 days`; units: seconds, minutes, hours, days, weeks, months, years), state words, quoted text (`"Acme"`), another property, an aggregate, or `<number> times <property>`. Money is always written with `$`.

## Events and sequences

An event clause is the one given in the data model (`a login fails`) or the general form `a <event name> occurs` (with a letter: `a transfer request A occurs`; a second one: `another transfer request occurs`). An event clause may stand alone as a triggering clause, or inside a sequence:

```
- in order:
  - <event item>
  - <event item>
  within <duration>
  with no <event name> in between
  for the same <property>
```

Event items: an event clause; a group (`- any of:` / `- all of:` over event items, any order); a nested `- in order:`; or

- `- <N> or more times: <event clause>` | `- <N> to <M> times: <event clause>` | `- exactly <N> times: <event clause>` | `- optionally: <event clause>`
- `- no <event name> within <duration>` — a timeout: satisfied when that long passes after the previous item (or, as the last item, after the sequence so far) without such an event

`within`, `with no ... in between` and `for the same ...` are optional, apply to the whole `in order:`, and sit at the indentation of its items, without a dash. `for the same account` ties every event to one account and lets you say `the account` afterwards. If the data model gives a default correlation, it applies when the line is omitted.

Conditions on the events go in ordinary clauses after the sequence: `transfer request A's amount is under $1`.

## Actions

Only the action forms listed in the data model. A slot such as `<Customer>` takes a thing of that type (`the customer`, `customer A`); `<a | b>` takes one of the listed words; `<property>` and `<value>` are as in clauses.

There is no way to forbid an action in another rule. To exempt something, add a condition to the rule that would otherwise act.

## Example

```
Rule: escalate large or stale debts
When all of the following hold:
- a customer has an overdue invoice
- any of:
  - the invoice total is over $10,000
  - the customer has had no payment in 90 days
then:
- escalate the customer to collections
```

The action mentions only the customer, so the customer is acted on; the invoice only has to exist (some overdue invoice qualifies).

```
Rule: repeat orders within a week
When all of the following hold:
- a customer has an order A
- the customer has an order B
- order A and order B have the same product
- order B is after order A
- order B is within 7 days of order A
then:
- notify account manager about the customer
```

## Not supported (do not invent forms for these)

- "every / each / for all" — write the negation: `none of:` with the violating case, or `has no <term> <things>`
- "else / otherwise", default values, decision tables — write one rule per case with complementary conditions
- priorities, "unless rule X", overriding or retracting another rule's result
- recursive definitions; definitions with two subjects ("X is the grandfather of Z")
- arithmetic beyond `<number> times <property>` (no sums or differences of properties, no division, no "differs by")
- durations taken from a property (`within the trial period of the user`); a duration is always a literal
- calendar sameness other than `on the same day as` (no "same calendar week")
- "is one of <list>", text operations (starts with, contains), "is unknown / undefined"
- "the same value, whatever it is" across more than two things; "all different" over a group; a count of things "of which" some meet a second condition (write two counts)
- repeating or periodic firing ("every 10 seconds while ...", "every day at midnight"), "stays true for <duration>", firing once per period or once per thing over time
- conditions on a counted item, on a timeout or on `with no ... in between` (these name an event only); "immediately followed by"
- `has more than <N>` / `has fewer than <N>` (use `at least` / `at most`)
- creating or deleting things in actions beyond the listed action forms

## If something cannot be expressed

Write the closest rule you can within the schema and add a line after it starting with `NOTE:` saying what you could not express and how you would have liked to phrase it.

If nothing useful can be written, write no rule: write only one or more `NOTE:` lines saying what cannot be expressed. A section that consists only of NOTE lines is a decline. It is reported as DECLINED, not as REJECTED.
