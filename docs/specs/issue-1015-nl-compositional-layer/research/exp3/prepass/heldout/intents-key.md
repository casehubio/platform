# Held-out intents — answer key

Canonical text in schema v2.1 (exp3/schema-v2.1.md) over the three exp3 models. Pairs with intents-writer-view.md (same ids) and intents-key.tsv (machine form). Harness output: intents-key-run.tsv. Not to be shown to anyone working on the matcher.

Conventions: as in runtime/intents-key.md.
- `cond` items are condition items; `fact` items are fact statements about named things.
- ` | ` separates canonical flat lines that together form one conjunction (one item). The first line introduces every thing that later lines refer to with `the` or a letter.
- Property access is written in the possessive form.
- Fact items use the round 6 expansion: `there is a <type> X`, `<type> X's name is "<Name>"`, then one line per fact. Unlike runtime/intents-key.tsv, whose people rows hold short natural forms (`Mark has brown hair`), the people rows of this intents-key.tsv hold the expanded canonical form, so every key item is checked at L0 and none depends on the round 6 name layer.
- Band (for spread only): 1 = single clause; 2 = two or three clauses on one thing or along one relation; 3 = multi-thing (joins, counts / aggregates, negation, windows, two of a type, changes).

Spread: billing 16 (5 / 5 / 6), travel 12 (4 / 4 / 4), people 12 (4 / 4 / 4); total 13 / 13 / 14.

Names not used in the existing set: Globex, Max, Iris, Wonka, Kate, Initech, Luna, Hugo, Vandelay, Dan, Ivy, Bruno, Hooli (Luna, Max and Hugo recur across held-out items with consistent facts).

## Billing

**H01** · billing · cond · band 1
`a customer is closed`

**H02** · billing · cond · band 1
`a payment's amount is over $5,000`

**H03** · billing · cond · band 1
`a product's category is "software"`
Note: category is text, so the value is quoted.

**H04** · billing · cond · band 1
`a password reset is requested`
Note: the model's own event clause; no further condition.

**H05** · billing · cond · band 1
`an invoice's total is between $500 and $1,000`
Note: `between ... and ...` is the schema's one comparison over two values; read as inclusive (the tree is `between`).

**H06** · billing · cond · band 2
`an order's amount is over $500 | the order's date is within the last 7 days`

**H07** · billing · cond · band 2
`a customer is suspended | the customer has a pending invoice`

**H08** · billing · cond · band 2
`an invoice is overdue | the invoice's customer's credit score is under 400`
Note: navigation from invoice to customer (the reverse direction of B06).

**H09** · billing · cond · band 2
`a customer is active | the customer's credit score is under 600 | the customer's last payment date is more than 30 days ago`

**H10** · billing · cond · band 2
`a transfer is requested | the transfer request's amount is over the transfer request's account's balance`
Note: the value of the comparison is a property reached through the event's account. `the balance of the account of the transfer request` gives the same tree.

**H11** · billing · cond · band 3
`there is a customer | the number of payments of the customer in the last 30 days is at least 4`
Note: count with a window and no filter.

**H12** · billing · cond · band 3
`there is a product | the sum of the order amounts of the product in the last 7 days is over $100,000`

**H13** · billing · cond · band 3
`there is a product | the number of distinct customers of the orders of the product is at least 50`
Note: distinct customers, not orders.

**H14** · billing · cond · band 3
`a customer becomes suspended | the customer has no overdue invoices`
Note: change clause plus absence.

**H15** · billing · cond · band 3
`a customer is active | the customer has had no order in 180 days`
Note: Customer has no orders list; `has had no` works through Order.customer. `the number of orders of the customer in the last 180 days is 0` is the zero-count form (not run).

**H16** · billing · cond · band 3
`a customer has an invoice A | the customer has an invoice B | invoice A and invoice B have the same total | invoice A and invoice B have the same due date`
Note: two different invoices (distinct letters); same value on two properties.

## Travel

**H17** · travel · cond · band 1
`a rental is returned`

**H18** · travel · cond · band 1
`a coupon's amount is over $100`

**H19** · travel · cond · band 1
`a branch's country is "France"`

**H20** · travel · cond · band 1
`there is an item | the item's cost is over the item's price`
Note: same two-line convention as T04 / T16.

**H21** · travel · cond · band 2
`an order is late | the order's customer is gold`
Note: the tree keeps `is(...[category=gold])` on the navigated customer (fingerprint step 5 does not turn it into `eq`); the meaning is right.

**H22** · travel · cond · band 2
`a rental is reserved | the rental's start date is more than 2 days ago`
Note: still reserved after its start (a no-show).

**H23** · travel · cond · band 2
`there is a rental | the rental's car's country is not the rental's pickup branch's country`
Note: compares two text values reached by navigation.

**H24** · travel · cond · band 2
`a flight is scheduled | the flight's origin's country is "Japan"`

**H25** · travel · cond · band 3
`there is a flight | the number of passengers of the flight is over the flight's capacity`
Note: a count compared with a property.

**H26** · travel · cond · band 3
`there is an order | the sum of the item costs of the order is over the order's total`
Note: an aggregate compared with a property.

**H27** · travel · cond · band 3
`a rental A is open | a rental B is open | the car of rental A is the car of rental B`
Note: same thing (one car). `a car has a rental A | the car has a rental B | rental A is open | rental B is open` states the same meaning but the checker gives it a different tree (`has` via `rentals(car=...)` rather than `same(car)`), so it has a different fingerprint; see notes.md.

**H28** · travel · cond · band 3
`a rental is open | the rental has no qualified drivers`
Note: yes/no property used as a word before the noun.

## People

**H29** · people · fact · band 1
`there is a company G | company G's name is "Globex" | company G is inactive`
Note: status is shared with Person; the writer must type Globex (cf. P09).

**H30** · people · fact · band 1
`there is a pet M | pet M's name is "Max" | pet M's age is 12`
Note: age is shared with Person; the writer must type Max.

**H31** · people · fact · band 1
`there is a person I | person I's name is "Iris" | person I's age is 27`
Note: age is shared with Pet; the writer must type Iris.

**H32** · people · fact · band 1
`there is a company W | company W's name is "Wonka" | company W has no employees`
Note: employees is only on Company.

**H33** · people · fact · band 2
`there is a person K | person K's name is "Kate" | there is a company I | company I's name is "Initech" | person K's employer is company I`
Note: same thing; `the employer of person K is company I` gives the same tree.

**H34** · people · fact · band 2
`there is a pet L | pet L's name is "Luna" | pet L's kind is cat | pet L is brown | pet L's owner's hair colour is red`
Note: brown is the cat's colour; red is the owner's hair.

**H35** · people · fact · band 2
`there is a person H | person H's name is "Hugo" | person H's age is 52 | person H is inactive | person H's employer's size is 30`
Note: only the employer fact types Hugo (age and status fit other types); inactive is Hugo's, not the employer's.

**H36** · people · fact · band 2
`there is a company V | company V's name is "Vandelay" | company V's size is 40 | company V is active`
Note: size types Vandelay as a company; active is then the company status.

**H37** · people · fact · band 3
`there is a person H | person H's name is "Hugo" | person H has exactly 3 cat pets`
Note: a count fact.

**H38** · people · fact · band 3
`there is a person D | person D's name is "Dan" | person D's hair colour is black | person D has no dog pets`
Note: absence of a kind, not of pets.

**H39** · people · fact · band 3
`there is a pet L | pet L's name is "Luna" | there is a pet M | pet M's name is "Max" | pet L's kind is cat | pet M's kind is dog | pet L and pet M have the same owner`
Note: same owner (one person), no owner named.

**H40** · people · fact · band 3
`there is a person I | person I's name is "Ivy" | there is a pet B | pet B's name is "Bruno" | there is a company H | company H's name is "Hooli" | pet B's owner is person I | person I's employer is company H | company H's size is 500`
Note: three named things of three types linked by owner and employer.
