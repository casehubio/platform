# Data model: billing

## Entities

- **Customer**: name (text), credit score (number), status (active | suspended | closed), invoices (list of Invoice), payments (list of Payment), last payment date (date), vip (yes/no)
- **Invoice**: total (money), status (pending | overdue | paid), due date (date), customer (Customer)
- **Payment**: amount (money), date (date), customer (Customer)
- **Product**: name (text), category (text), orders (list of Order)
- **Order**: amount (money), date (date), customer (Customer), product (Product)
- **Account**: number (text), balance (money)

## Events

- **login failure**: account (Account), time (time) — clause: `a login fails`
- **password reset**: account (Account), time (time) — clause: `a password reset is requested`
- **transfer request**: account (Account), amount (money), time (time) — clause: `a transfer is requested`
- **transfer approval**: account (Account), amount (money), time (time) — clause: `a transfer is approved`
- **logout**: account (Account), time (time) — clause: `a logout occurs`

Default correlation: account

## Actions

- `escalate <Customer> to <collections | legal | account manager>`
- `suspend <Customer>`
- `flag <Account> for review`
- `notify <account manager | compliance> about <thing>`
- `set <property> to <value>`
