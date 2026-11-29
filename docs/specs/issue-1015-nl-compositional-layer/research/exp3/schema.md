# Rule language schema (experiment draft v0)

You write business rules in this structured English. Text that does not follow the schema is rejected. Do not invent keywords or sentence forms.

## Data model

- **Customer**: name (text), credit score (number), status (active | suspended | closed), invoices (list of Invoice), last payment date (date)
- **Invoice**: total (money), status (pending | overdue | paid), due date (date), customer (Customer)
- **Payment**: amount (money), date (date), customer (Customer)
- **Events**: login failed (account), password reset requested (account), transfer requested (account, amount), transfer approved (account, amount), logout (account)

## Outline

A rule is an outline. Keywords end with a colon. Each item starts with `- ` and is indented two spaces per level. Each item is either a group keyword or exactly one clause.

Forward rule:

```
Rule: <name>
When all of the following hold:
- <clause or group>
- <clause or group>
then:
- <action>
```

`When any of the following hold:` is also allowed as the first line of conditions.

Groups (may nest):

- `- all of:`
- `- any of:`
- `- none of:`
- `- exactly one of:`
- `- <N> of:` (at least N of the items)

Definition (a named condition other rules can use):

```
Definition: a customer is <term> if all of the following hold:
- <clause or group>
```

A defined term is then usable as a clause: `the customer is <term>`.

Event sequence (inside a When):

```
- in order:
  - <event clause or group>
  - <event clause or group>
  within <duration>
  with no <event> in between
```

Inside `in order:`, an item may be prefixed with a count: `- <N> or more times: <event clause>`, `- <N> to <M> times: <event clause>`, `- optionally: <event clause>`. `within` and `with no … in between` are optional and sit at the same indentation as the items, without a dash.

## Clauses

One clause per line. A clause never contains "and", "or", "if", "unless", or a relative clause ("that", "which", "whose"). Use groups and extra lines instead.

Introducing and referring:

- `a customer …` / `an invoice …` introduces a new one.
- `the customer …` / `the invoice …` refers to the one introduced on an earlier line.

Possession and existence:

- `a customer has an invoice`
- `a customer has an overdue invoice` (state word before the noun)
- `the customer has no invoices`
- `the customer has had no payment in <duration>`
- `the customer has at least <N> overdue invoices`

Property access (three equivalent forms):

- `the invoice total` | `the total of the invoice` | `the invoice's total`

Comparison:

- `<property> is over <value>` (also: `is more than`, `exceeds`)
- `<property> is under <value>` (also: `is less than`)
- `<property> is at least <value>`
- `<property> is at most <value>`
- `<property> is <value>` (also: `equals`)
- `<property> is not <value>`
- `<property> is between <value> and <value>`

State:

- `the invoice is overdue` | `the invoice is not paid`

Dates:

- `<date property> is more than <duration> ago`
- `<date property> is within the last <duration>`

Event clauses:

- `a login fails` | `a password reset is requested` | `a transfer is requested` | `a transfer is approved` | `a logout occurs`
- optionally followed by `for the same account`

Values: numbers (`700`), money (`$10,000`), durations (`90 days`, `10 minutes`), state words, quoted text (`"Acme"`), or another property.

## Actions

- `escalate the customer to <collections | legal | account manager>`
- `suspend the customer`
- `flag the account for review`
- `notify <account manager | compliance> about the <customer | invoice | account>`
- `set <property> to <value>`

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
