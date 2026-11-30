# Round 8 intents — writer view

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
| B01 | billing | `invoice I: I.total > $10,000` |
| B02 | billing | `customer C: C.creditScore < 500` |
| B03 | billing | `invoice I: I.status = overdue` |
| B04 | billing | `invoice I: I.total ≥ $1,000 ∧ I.status ≠ paid` |
| B05 | billing | `account A: A.balance ≤ $100` |
| B06 | billing | `order O: O.amount > $1,000 ∧ O.customer.status = suspended` |
| B07 | billing | `customer C, invoice I: I ∈ C.invoices ∧ I.status = overdue` |
| B08 | billing | `customer C, invoice I: I ∈ C.invoices ∧ I.status = overdue ∧ I.total > $10,000` |
| B09 | billing | `customer C: #{I ∈ C.invoices : I.status = overdue} ≥ 3` |
| B10 | billing | `customer C: C.status = active ∧ ¬∃ I ∈ C.invoices : I.status = pending` |
| B11 | billing | `customer C: now − C.lastPaymentDate > 90 days` |
| B12 | billing | `invoice I: I.status = pending ∧ I.dueDate − now > 14 days` |
| B13 | billing | `customer C, invoice I, payment P: I ∈ C.invoices ∧ P ∈ C.payments ∧ P.date > I.dueDate` |
| B14 | billing | `customer C, invoice I: I ∈ C.invoices ∧ I.status = overdue ∧ ¬∃ P ∈ C.payments : P.date ∈ last(60 days)` |
| B15 | billing | `customer C: #{O : O.customer = C} ≥ 5` |
| B16 | billing | `customer C: Σ{I.total : I ∈ C.invoices ∧ I.status = overdue} > $20,000` |
| B17 | billing | `customer C: #{O : O.customer = C ∧ O.amount > $1,000 ∧ O.date ∈ last(30 days)} ≥ 3` |
| B18 | billing | `customer C, order A, order B: A.customer = C ∧ B.customer = C ∧ A.product = B.product` |
| B19 | billing | `customer C, payment A, payment B: A ∈ C.payments ∧ B ∈ C.payments ∧ A.amount = B.amount` |
| B20 | billing | `order O: O.amount > $2,000 ∧ O.product.category = "machinery"` |
| B21 | billing | `customer C: C.name = "Acme" ∧ C.status = suspended` |
| B22 | billing | `invoice I: ↑(I.status = paid)` |
| B23 | billing | `account A: ↑(A.balance > $10,000)` |
| B24 | billing | `customer C: ↑(C.creditScore < 500) ∧ C.status = active` |
| B25 | billing | `customer C: C.status = active ∧ ¬∃ O : O.customer = C ∧ O.amount > $200` |
| B26 | billing | `customer C: max{I.total : I ∈ C.invoices} > $50,000` |
| B27 | billing | `customer C: latest{P ∈ C.payments}.amount < $100` |
| B28 | billing | `customer A, customer B: A.name = B.name` |
| B29 | billing | `invoice I: now − I.dueDate > 30 days ∧ I.status ≠ paid` |
| B30 | billing | `customer C, invoice I, payment P: I ∈ C.invoices ∧ P ∈ C.payments ∧ P.amount ≥ I.total` |
| T01 | travel | `customer C: C.age < 18` |
| T02 | travel | `customer C: C.category = gold ∧ C.balance > $5,000` |
| T03 | travel | `flight F: F.status = cancelled` |
| T04 | travel | `customer C: C.balance > C.creditLimit` |
| T05 | travel | `order O: O.total > $200 ∧ O.status ≠ delivered` |
| T06 | travel | `order O, item I: I ∈ O.items ∧ I.price > $10,000` |
| T07 | travel | `order O: #{I ∈ O.items} ≥ 10` |
| T08 | travel | `flight F: F.status = scheduled ∧ F.capacity ≤ 50` |
| T09 | travel | `flight F, customer C: C ∈ F.passengers ∧ C.category = gold` |
| T10 | travel | `flight F: F.origin.country ≠ F.destination.country` |
| T11 | travel | `rental R: R.status = open ∧ now − R.endDate > 3 days` |
| T12 | travel | `rental R, driver D: D ∈ R.drivers ∧ D.barred = yes` |
| T13 | travel | `rental R, driver D: R.status = reserved ∧ D ∈ R.drivers ∧ D.qualified = no` |
| T14 | travel | `trip T: Σ{K.price : K ∈ T.tickets} > $3,000` |
| T15 | travel | `rental R: R.pickupBranch ≠ R.returnBranch` |
| T16 | travel | `car X: X.odometer > X.serviceMileage` |
| T17 | travel | `customer C: C.category = bronze ∧ #{K ∈ C.coupons} ≥ 3` |
| T18 | travel | `customer C, trip A, trip B: A ∈ C.trips ∧ B ∈ C.trips ∧ B.startDate ≤ A.endDate` |
| T19 | travel | `customer C, flight A, flight B: A ∈ C.flights ∧ B ∈ C.flights ∧ A.destination = B.origin` |
| T20 | travel | `event withdrawal W: W.amount > $1,000` |
| P01 | people | `person M [name = "Mark"]: M.hairColour = brown` |
| P02 | people | `person L [name = "Lucy"]: L.eyeColour = green` |
| P03 | people | `person J [name = "John"]: J.height = 180` |
| P04 | people | `pet R [name = "Rex"]: R.kind = dog` |
| P05 | people | `pet B [name = "Bella"]: B.colour = white` |
| P06 | people | `company A [name = "Acme"]: A.size = 250` |
| P07 | people | `person S [name = "Sara"]: S.hairColour = grey` |
| P08 | people | `person T [name = "Tom"]: T.eyeColour = brown` |
| P09 | people | `person A [name = "Anna"]: A.status = inactive` |
| P10 | people | `pet C [name = "Coco"]: C.kind = bird` |
| P11 | people | `person N [name = "Nina"]: N.pets = ∅` |
| P12 | people | `pet O [name = "Oscar"]: O.colour = black` |
| P13 | people | `person P [name = "Paul"]: P.hairColour = black; P.eyeColour = green; P.age = 40` |
| P14 | people | `person L [name = "Lucy"]: L.hairColour = red; L.height = 165` |
| P15 | people | `person M [name = "Mark"], pet D: M.hairColour = brown; D ∈ M.pets; D.kind = dog; D.colour = black` |
| P16 | people | `person J [name = "John"], pet C: J.eyeColour = blue; C ∈ J.pets; C.kind = cat; C.colour = white` |
| P17 | people | `person S [name = "Sara"], pet D: S.hairColour = blond; D ∈ S.pets; D.kind = dog; D.age = 5` |
| P18 | people | `person T [name = "Tom"], person A [name = "Anna"]: T.hairColour = black; A.eyeColour = green` |
| P19 | people | `person B [name = "Ben"], person L [name = "Leo"]: B.hairColour = blond; L.hairColour = red; B.eyeColour = green; L.eyeColour = green` |
| P20 | people | `pet F [name = "Fido"]: F.colour = brown; F.age = 4; F.owner.status = active` |
| P21 | people | `person M [name = "Mark"]: M.hairColour = grey; M.employer.status = active; M.employer.size = 1200` |
| P22 | people | `person E [name = "Ella"], person F [name = "Finn"], pet D, pet G: E.hairColour = red; F.hairColour = black; D ∈ E.pets; D.kind = dog; G ∈ F.pets; G.kind = dog` |
| P23 | people | `person Z [name = "Zoe"], pet D, pet C: D ∈ Z.pets; D.kind = dog; C ∈ Z.pets; C.kind = cat; C.colour = black` |
| P24 | people | `person O [name = "Owen"], person R [name = "Ruth"]: O.hairColour = black; R.hairColour = grey; O.status = active; R.status = active` |
| P25 | people | `person M [name = "Mark"], person J [name = "John"]: M.eyeColour = J.eyeColour` |
| P26 | people | `person L [name = "Lucy"], person S [name = "Sara"]: L.hairColour ≠ S.hairColour` |
| P27 | people | `person M [name = "Mark"], person J [name = "John"]: M.height > J.height` |
| P28 | people | `person M [name = "Mark"], person L [name = "Lucy"]: M.employer = L.employer` |
| P29 | people | `person P [name = "Paul"], person T [name = "Tom"]: P.hairColour = grey; T.hairColour = brown; P.age > T.age` |
| P30 | people | `person B [name = "Ben"], person L [name = "Leo"]: B.employer ≠ L.employer` |
