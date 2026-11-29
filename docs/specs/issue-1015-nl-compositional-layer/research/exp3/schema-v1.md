# Rule language schema (experiment draft v1)

You write business rules in this structured English. Text that does not follow the schema is rejected. Do not invent keywords or sentence forms. One intent may need more than one rule or definition; write each as its own block.

## Data model

- **Customer**: name (text), credit score (number), status (active | suspended | closed), invoices (list of Invoice), payments (list of Payment), last payment date (date)
- **Invoice**: total (money), status (pending | overdue | paid), due date (date), customer (Customer)
- **Payment**: amount (money), date (date), customer (Customer)
- **Product**: name (text), category (text), orders (list of Order)
- **Order**: amount (money), date (date), customer (Customer), product (Product)
- **Events**: login failed (account), password reset requested (account), transfer requested (account, amount), transfer approved (account, amount), logout (account)

## Outline

A rule is an outline. Keywords end with a colon. Each item starts with `- ` and is indented two spaces per level. Each item is either a group keyword or exactly one clause.

```
Rule: <name>
When all of the following hold:
- <clause or group>
then:
- <action>
- <action>
```

The first condition line may also be `When any of the following hold:`.

Groups (may nest; items inside may be clauses or groups):

- `- all of:`
- `- any of:`
- `- none of:`
- `- exactly one of:`
- `- at least <N> of:`
- `- not: <clause>` (negates one clause, on the same line)

Definition (a named condition other rules can use):

```
Definition: a customer is <term> if all of the following hold:
- <clause or group>
```

`if any of the following hold:` is also allowed. Inside a definition, `the customer` means the customer being defined. A defined term is used as a clause: `a customer is <term>` or `the customer is <term>`.

## Introducing and referring

Something is introduced the first time it appears with `a` / `an`, and referred to afterwards with `the`. Any of these introduce a customer:

- `there is a customer`
- `a customer is active` (state or defined term)
- `a customer's credit score is under 500` | `the credit score of a customer is under 500`
- `a customer has an overdue invoice` (introduces the customer and the invoice)

Several things of the same kind: give each a letter when introducing it, and use the letter afterwards.

- `there is a customer A` | `a customer B has an order C`
- afterwards: `customer A`, `order C` (no article)
- Things with different letters are always different things.
- When the rule is really about how many there are, prefer a count: `the number of distinct customers of the orders of the product is at least 3`.

Something introduced inside `any of:`, `none of:` or `exactly one of:` cannot be referred to outside that group. A rule fires once for each distinct combination of the things it introduces.

## Clauses

One clause per line. A clause never contains "and", "or", "if", "unless", "but", or a relative clause ("that", "which", "whose", "who"). Use groups and extra lines instead.

Possession and existence:

- `the customer has an invoice` | `the customer has an overdue invoice` (state word before the noun)
- `the customer has no invoices` | `the customer has no pending invoices`
- `the customer has at least <N> overdue invoices` (also `at most`, `exactly`)
- `the customer has had no payment in <duration>`
- `the customer has had a payment in <duration>`

Property access (three equivalent forms): `the invoice total` | `the total of the invoice` | `the invoice's total`

Comparison:

- `<property> is over <value>` (also `is more than`, `exceeds`)
- `<property> is under <value>` (also `is less than`)
- `<property> is at least <value>` | `<property> is at most <value>`
- `<property> is <value>` (also `equals`) | `<property> is not <value>`
- `<property> is between <value> and <value>`

State: `the invoice is overdue` | `the invoice is not paid`

State change (as a triggering clause): `the invoice becomes paid` | `the customer becomes suspended`

Dates:

- `<date property> is more than <duration> ago` | `<date property> is within the last <duration>`
- `<date property> is within the next <duration>` | `<date property> is more than <duration> away`

Aggregates (usable wherever a property is):

- `the number of invoices of the customer` | `the number of overdue invoices of the customer`
- `the sum of the invoice totals of the customer` (also `the highest`, `the lowest`, `the average`)
- `the highest overdue invoice total of the customer`

Values: numbers (`700`), money (`$10,000`), durations (`90 days`; units: minutes, hours, days, weeks, months, years), state words, quoted text (`"Acme"`), another property, or `<number> times <property>`.

## Event sequences

Inside a When:

```
- in order:
  - <event item>
  - <event item>
  within <duration>
  with no <event name> in between
```

Event clauses: `a login fails` | `a password reset is requested` | `a transfer is requested` | `a transfer is approved` | `a logout occurs`. Event names (for `with no …` and absence): `login failure`, `password reset`, `transfer request`, `transfer approval`, `logout`.

All events in one `in order:` are for the same account. Refer to it as `the account`.

Event items may be: an event clause; a group (`- any of:` / `- all of:` over event clauses, matched in any order); a nested `- in order:`; or a counted item:

- `- <N> or more times: <event clause>`
- `- <N> to <M> times: <event clause>`
- `- exactly <N> times: <event clause>`
- `- optionally: <event clause>`
- `- no <event name> within <duration>` (the step is satisfied when the time passes without that event)

`within` and `with no … in between` are optional, apply to the whole `in order:`, and sit at the same indentation as its items, without a dash.

## Actions

- `escalate the customer to <collections | legal | account manager>`
- `suspend the customer`
- `flag the account for review`
- `notify <account manager | compliance> about the <customer | invoice | payment | account>`
- `set <property> to <value>`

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

## If something cannot be expressed

Write the closest rule you can within the schema and add a line after it starting with `NOTE:` saying what you could not express and how you would have liked to phrase it.
