# Held-out intents — writer view

Models: exp3/model-billing.md, exp3/model-travel.md, exp3/model-people.md. Each row is one item.

## Legend

| Notation | Meaning |
|---|---|
| `invoice I, customer C:` | binders: things of the named model type (type word in lower case). Different letters are always different things. |
| `X.member` | a property of X. Multi-word model names are written in camelCase (`due date` → `dueDate`, `credit score` → `creditScore`, `pickup branch` → `pickupBranch`). |
| `X.a.b` | property `b` of the thing in property `a` of X. |
| `= ≠ > < ≥ ≤` | on values: equality and order. On things (both sides are things): same thing / different thing. |
| `$1,000`, `180`, `"Acme"`, `overdue` | money, number, text, a word from the property's declared value set. |
| `∧` | and (all conditions must hold). |
| `Y ∈ X.list` | Y is one of the things in list property `list` of X. `Y.customer = C` states the same relation from the other side. |
| `¬∃ Y : φ` | there is no Y satisfying φ. `X.list = ∅` : the list is empty. |
| `#{Y ∈ S : φ}` | the number of Y in S satisfying φ (`#{Y : φ}` when Y ranges over a type). |
| `Σ{Y.p : φ}`, `max{Y.p : φ}` | sum / highest of property p over the Y satisfying φ. |
| `latest{Y ∈ S}` | the Y in S with the latest value of its type's only date property. |
| `now`, `n days` | the current moment; a duration. `now − X.d > 90 days`: X.d lies more than 90 days in the past. `X.d − now > 14 days`: X.d lies more than 14 days in the future. |
| `X.d ∈ last(n days)` | X.d falls in the window of the last n days counted back from now, as the canonical language defines that window. |
| `↑(φ)` | φ changes from false to true at this moment. |
| `event e W:` | binder for one occurrence W of the model event e. |
| `yes`, `no` | values of a yes/no property. |
| `person M [name = "Mark"]` | a thing of that type whose naming property has that text. |
| `;` | separates facts that are all asserted together in one item. |

## Intents

| id | model | notation |
|---|---|---|
| H01 | billing | `customer C: C.status = closed` |
| H02 | billing | `payment P: P.amount > $5,000` |
| H03 | billing | `product P: P.category = "software"` |
| H04 | billing | `event password reset W` |
| H05 | billing | `invoice I: I.total ≥ $500 ∧ I.total ≤ $1,000` |
| H06 | billing | `order O: O.amount > $500 ∧ O.date ∈ last(7 days)` |
| H07 | billing | `customer C, invoice I: C.status = suspended ∧ I ∈ C.invoices ∧ I.status = pending` |
| H08 | billing | `invoice I: I.status = overdue ∧ I.customer.creditScore < 400` |
| H09 | billing | `customer C: C.status = active ∧ C.creditScore < 600 ∧ now − C.lastPaymentDate > 30 days` |
| H10 | billing | `event transfer request W: W.amount > W.account.balance` |
| H11 | billing | `customer C: #{P ∈ C.payments : P.date ∈ last(30 days)} ≥ 4` |
| H12 | billing | `product P: Σ{O.amount : O ∈ P.orders ∧ O.date ∈ last(7 days)} > $100,000` |
| H13 | billing | `product P: #{C : ∃ O ∈ P.orders : O.customer = C} ≥ 50` |
| H14 | billing | `customer C: ↑(C.status = suspended) ∧ ¬∃ I ∈ C.invoices : I.status = overdue` |
| H15 | billing | `customer C: C.status = active ∧ ¬∃ O : O.customer = C ∧ O.date ∈ last(180 days)` |
| H16 | billing | `customer C, invoice A, invoice B: A ∈ C.invoices ∧ B ∈ C.invoices ∧ A.total = B.total ∧ A.dueDate = B.dueDate` |
| H17 | travel | `rental R: R.status = returned` |
| H18 | travel | `coupon K: K.amount > $100` |
| H19 | travel | `branch B: B.country = "France"` |
| H20 | travel | `item I: I.cost > I.price` |
| H21 | travel | `order O: O.status = late ∧ O.customer.category = gold` |
| H22 | travel | `rental R: R.status = reserved ∧ now − R.startDate > 2 days` |
| H23 | travel | `rental R: R.car.country ≠ R.pickupBranch.country` |
| H24 | travel | `flight F: F.status = scheduled ∧ F.origin.country = "Japan"` |
| H25 | travel | `flight F: #{C ∈ F.passengers} > F.capacity` |
| H26 | travel | `order O: Σ{I.cost : I ∈ O.items} > O.total` |
| H27 | travel | `rental A, rental B: A.status = open ∧ B.status = open ∧ A.car = B.car` |
| H28 | travel | `rental R: R.status = open ∧ ¬∃ D ∈ R.drivers : D.qualified = yes` |
| H29 | people | `company G [name = "Globex"]: G.status = inactive` |
| H30 | people | `pet M [name = "Max"]: M.age = 12` |
| H31 | people | `person I [name = "Iris"]: I.age = 27` |
| H32 | people | `company W [name = "Wonka"]: W.employees = ∅` |
| H33 | people | `person K [name = "Kate"], company I [name = "Initech"]: K.employer = I` |
| H34 | people | `pet L [name = "Luna"]: L.kind = cat; L.colour = brown; L.owner.hairColour = red` |
| H35 | people | `person H [name = "Hugo"]: H.age = 52; H.status = inactive; H.employer.size = 30` |
| H36 | people | `company V [name = "Vandelay"]: V.size = 40; V.status = active` |
| H37 | people | `person H [name = "Hugo"]: #{P ∈ H.pets : P.kind = cat} = 3` |
| H38 | people | `person D [name = "Dan"]: D.hairColour = black; ¬∃ P ∈ D.pets : P.kind = dog` |
| H39 | people | `pet L [name = "Luna"], pet M [name = "Max"]: L.kind = cat; M.kind = dog; L.owner = M.owner` |
| H40 | people | `person I [name = "Ivy"], pet B [name = "Bruno"], company H [name = "Hooli"]: B.owner = I; I.employer = H; H.size = 500` |
