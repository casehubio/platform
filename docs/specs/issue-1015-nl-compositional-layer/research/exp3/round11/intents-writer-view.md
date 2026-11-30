# Round 11 intents — writer view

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
| R01 | billing | `order O: now − O.date > 2 years` |
| R02 | billing | `customer C: C.invoices = ∅` |
| R03 | billing | `account A: A.number = "CH-0042"` |
| R04 | billing | `order O: O.product.name = "Gizmo"` |
| R05 | billing | `product P, order O: O ∈ P.orders ∧ P.category = "subscription" ∧ O.customer.status = closed` |
| R06 | billing | `invoice I: I.status = pending ∧ I.dueDate < I.customer.lastPaymentDate` |
| R07 | billing | `payment P: P.date ∈ last(24 hours) ∧ P.customer.status = closed` |
| R08 | billing | `event password reset W: #{event login failure L : L.account = W.account ∧ L.time < W.time ∧ W.time − L.time ≤ 10 minutes} ≥ 3` |
| R09 | billing | `customer C, invoice I: I ∈ C.invoices ∧ I.status = overdue ∧ I.total > Σ{P.amount : P ∈ C.payments}` |
| R10 | billing | `invoice I: ↑(I.status = overdue) ∧ I.customer.status = closed` |
| R11 | billing | `customer C: C.status = suspended ∧ #{P ∈ C.payments : P.amount > $1,000 ∧ P.date ∈ last(90 days)} = 0` |
| R12 | travel | `trip T: T.endDate < T.startDate` |
| R13 | travel | `flight F: 0 ≤ F.scheduledDeparture − now ≤ 2 hours` |
| R14 | travel | `rental R: R.drivers = ∅` |
| R15 | travel | `event reading W: W.value > W.sensor.threshold` |
| R16 | travel | `rental R: R.status = open ∧ R.dropOffBranch.name = "Central"` |
| R17 | travel | `customer C, trip T, ticket K: T ∈ C.trips ∧ K ∈ T.tickets ∧ K.price > C.balance` |
| R18 | travel | `flight F: F.status = departed ∧ now − F.scheduledArrival > 90 minutes` |
| R19 | travel | `event withdrawal W: ¬∃ event login L : L.account = W.account ∧ L.time < W.time ∧ W.time − L.time ≤ 30 days` |
| R20 | travel | `customer C: Σ{R.amount : event return R ∧ R.customer = C ∧ R.time ∈ last(30 days)} > Σ{P.amount : event purchase P ∧ P.customer = C ∧ P.time ∈ last(30 days)}` |
| R21 | travel | `flight F: ↑(F.status = cancelled) ∧ #{C ∈ F.passengers : C.category = gold} ≥ 10` |
| R22 | people | `person G [name = "Greta"]: G.eyeColour ≠ brown` |
| R23 | people | `company N [name = "Northwind"]: N.size > 1000` |
| R24 | people | `pet B [name = "Biscuit"]: B.age < 1` |
| R25 | people | `pet K [name = "Kiwi"]: K.kind = bird; K.owner.employer.status = inactive` |
| R26 | people | `person N [name = "Nadia"], pet S [name = "Shadow"]: S.owner = N; S.colour = black; N.hairColour = black` |
| R27 | people | `person V [name = "Victor"]: V.height ≥ 190; V.age < 25` |
| R28 | people | `company B [name = "Brightway"]: #{E ∈ B.employees : E.status = inactive} ≥ 2` |
| R29 | people | `person O [name = "Omar"], pet P [name = "Pepper"], pet M [name = "Mochi"]: P.owner = O; M.owner = O; P.age > M.age` |
| R30 | people | `person F [name = "Felix"], company T [name = "Tyrell"]: F.employer = T; ¬∃ E ∈ T.employees : E ≠ F` |
