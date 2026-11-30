# Experiments, round 9: one-clause trees compiled to subscription filters

> **Later rounds.** Two assumptions here were fixed by the sub-project 1 spec (§6): `between` includes both bounds; the sum of no things is zero. Neither is yet written into schema v2.1 (schema-changes list in `README.md`).

Throwaway. A typed tree of one clause about one root thing is compiled mechanically to a filter expression and evaluated by the real `SubscriptionEngine`. The setup is a real `InMemoryDataSourceRegistry`, the real MVEL and JQ engines, and `publish()` of hand-built event objects. Each clause is checked against fixtures on both sides of every limit.

## Result

- Clauses: 55 lines, one clause each, all accepted by the round 4 checker (schema v2.1, billing model plus `Customer.vip (yes/no)`).
- Compiled: 50 of 55. The other 5 cannot be expressed in a subscription filter in any engine language (reverse navigation 1, all things of a type 2, change 2).
- **MVEL through `SubscriptionEngine.publish`: 129 of 129 cases correct; 50 of 50 compiled clauses correct on every case.** This holds only for event objects whose top-level values are non-null and whose lists have a public runtime class (`ArrayList`). See the MVEL constraints below.
- **JQ through `SubscriptionEngine.publish`: 0 of 129.** Every event fails, because every root type in the model holds a `java.time.LocalDate`, and the JQ engine's plain `ObjectMapper` cannot serialize it.
- JQ outside the subscription path: the same 50 compiled JQ texts on the same `JQExpressionEngine`, over a JsonNode built with the JSR-310 module, gave 129 of 129. This is language coverage only, not the consumer path.

So a single-clause tree compiles mechanically to MVEL for the subscription filter for every clause kind that refers only to the root event object and things reachable forward from it. Using it in production is blocked by the engine, not by the language: how MVEL types the flat map, JQ's serializer, and an MVEL3 on-disk cache.

## Per clause kind

Cases are fixtures with an expected value written before running. Correct = MVEL-sub / JQ-sub / JQ-lang.

| Clause kind | Clauses (ids) | Compiled | Cases | Correct | Outcome | Notes |
|---|---|---|---|---|---|---|
| comparison, number (over / under / at least / at most / is / is not) | 6 (c01–c06) | 6 | 13 | 13 / 0 / 13 | compiles, correct | |
| comparison, money | 1 (c07) | 1 | 2 | 2 / 0 / 2 | compiles with a caveat | MVEL: the literal must be written `new java.math.BigDecimal("500")` and compared with `compareTo`. Implicit coercion produces an unqualified `BigDecimal`, which does not compile because the engine passes an empty import set. JQ compares doubles. |
| between | 2 (c08, c09) | 2 | 8 | 8 / 0 / 8 | compiles, correct | Inclusive at both ends, assumed (schema v2.1 does not say). |
| comparison, text | 2 (c10, c11) | 2 | 5 | 5 / 0 / 5 | compiles, correct | Case-sensitive, assumed. MVEL `Objects.equals`. |
| state word, state property (`is suspended`, `status is closed`) | 4 (c12–c15) | 4 | 8 | 8 / 0 / 8 | compiles with a caveat | The descriptor must map each state word to its enum constant (`overdue` to `OVERDUE`). MVEL needs the fully qualified constant: comparing an enum with a string does not compile. JQ compares the serialized name. |
| yes/no (`is vip`, `is not vip`) | 2 (c16, c17) | 2 | 4 | 4 / 0 / 4 | compiles, correct | |
| `not:` (one clause) | 1 (c18) | 1 | 2 | 2 / 0 / 2 | compiles, correct | The checker folds it into `not is(...)`. |
| navigation forward (`the customer of the invoice`, two hops) | 3 (c19–c21) | 3 | 6 | 6 / 0 / 6 | compiles with a caveat | MVEL `customer.creditScore` works on records. A null related thing breaks MVEL (see null behaviour). |
| navigation reverse (`a customer has an order`; Order has `customer`, Customer has no `orders`) | 1 (c22) | 0 | – | – | **cannot** | The orders are not in the event object. |
| possession and counts (`has an overdue invoice`, `has no`, `at least`, `at most`, `exactly`) | 6 (c23–c28) | 6 | 16 | 16 / 0 / 16 | compiles with a caveat | MVEL: `stream().filter/anyMatch/noneMatch/count` with a cast on each element. A top-level list is typed by its runtime class (raw `ArrayList`). |
| `has had (no) <thing> in <duration>` | 2 (c29, c30) | 2 | 6 | 6 / 0 / 6 | compiles, correct | Inclusive at the limit (the checker's `within last`). |
| date against now (`more than … ago`, `within the last`, `within the next`, `more than … away`) | 4 (c31–c34) | 4 | 12 | 12 / 0 / 12 | compiles with a caveat | MVEL `java.time.LocalDate.now()`. JQ: `now`, `todateiso8601`, `fromdateiso8601` (no `strftime`, `strptime` or `todate` in jackson-jq). JQ "today" is UTC; time zones were not exercised. |
| date against date (`before`, `on or after`, `same day`, `within … of`, `more than … after`) | 5 (c35–c39) | 5 | 15 | 15 / 0 / 15 | compiles, correct | MVEL `ChronoUnit.DAYS.between`. JQ uses day numbers. |
| selection (most recent; with the highest; most recent with a state word) | 3 (c40–c42) | 3 | 9 | 9 / 0 / 9 | compiles with a caveat | MVEL: `stream().max(Comparator…)` and method references fail in the transpiler, so the compiler emits a statement block with a loop and `return`. A filter containing `;` is compiled as a block. JQ `max_by`. |
| aggregates (number of with a state word, sum, highest, with a property filter, with a window, average) | 6 (c43–c48) | 6 | 16 | 16 / 0 / 16 | compiles with a caveat | MVEL: `map/reduce` over BigDecimal fails in the transpiler. `mapToDouble` works but loses exactness, so the compiler uses block loops. A null test on a BigDecimal must be `Objects.isNull/nonNull`, because MVEL3 rewrites `== null` to `compareTo(null)` and throws NullPointerException. Assumed: the sum of nothing is 0; highest and average of nothing make the clause false. |
| `N times <aggregate>` | 1 (c49) | 1 | 2 | 2 / 0 / 2 | compiles, correct | MVEL `multiply`. |
| property against an aggregate | 1 (c50) | 1 | 3 | 3 / 0 / 3 | compiles, correct | |
| same property of two related things | 1 (c55) | 1 | 2 | 2 / 0 / 2 | compiles, correct | |
| number of / absence over all things of a type (`the number of suspended customers`, `there is no suspended customer`) | 2 (c51, c52) | 0 | – | – | **cannot** | A filter sees one event object. This needs a query over state, which belongs to RAS or Drools, not to subscriptions. |
| change (`becomes suspended`, `drops below 500`) | 2 (c53, c54) | 0 | – | – | **cannot** | Needs the previous value. Smallest addition: events carry a previous-state snapshot. Then `becomes` compiles to `previous.status != S && status == S`. This is an event-contract change, not an engine change. |
| **Total** | **55** | **50** | **129** | **129 / 0 / 129** | | |

The same direction of travel applies to reverse navigation. The smallest addition is not in the engine: either the event carries the relation, or the filter language gets a lookup function, which would be a new capability.

## Engine behaviour found (subscription path)

Each item is reproduced by the engine checks E1–E9 in the experiment, except the registry corruption, which was reproduced with the probe runner.

**MVEL** (`MvelExpressionEngine`, map context). Each flat-map variable gets its type from the runtime class of its value in the first evaluated context (`MVEL.getTypeMap(evalContext)`).

1. A top-level value whose runtime class is not public fails to compile (E1). This covers `List.of`, `List.copyOf` and the unmodifiable wrappers.
2. A null value in a variable the expression uses also fails to compile, with a NullPointerException in the transpiler (E5). A null in a variable it does not use is harmless (E2).
3. Types are fixed by the first event. A later event with another list class gives a ClassCastException (E3). A null arriving after compilation gives a NullPointerException at evaluation (E8).
4. Top-level lists are raw (`java.util.ArrayList`), so lambdas need element casts. Lists reached by navigation keep their declared generic type.
5. `==` / `!=` with a BigDecimal operand is rewritten to `compareTo`, also against `null` (E9).
6. Numeric literal against BigDecimal: the generated code names `BigDecimal` without an import and does not compile.
7. In the stream API, `filter`, `count`, `anyMatch`, `noneMatch` and `mapToDouble` work. `map` + `reduce` and method references fail. Statement blocks with `return` work.
8. **Persistent lambda registry.** MVEL3 writes `target/generated-classes/mvel/lambda-registry.dat` relative to the process working directory. One failed block compile followed by a successful block compile in the same process corrupts it (reproduced with the pair "block ending in a non-statement" then "valid block"; neither alone does it). After that, every MVEL compile in every later process with that working directory fails with `ParseProblemException (line 7, col 48)` until the directory is deleted.

Smallest engine additions:
- Type the variables from the event class's declared getter types, with generics, instead of the runtime values, and declare nulls with the declared type. This fixes 1–4 and removes the casts. The type map can come from the event class, which the subscription knows through its event type, or from the model descriptor.
- Add `java.math.BigDecimal` (and `java.time.*`) to the import set.
- Turn off the persistent lambda registry, or point it at a per-process temporary directory. Whether mvel3 offers such a setting was not checked; if it does not, report it to mvel3.

**JQ** (`JQExpressionEngine`, map context).

1. `valueToTree` uses `new ObjectMapper()` without JSR-310. Any `java.time` value anywhere in the event's object graph makes every JQ filter throw for that event (E4). Smallest addition: register `JavaTimeModule` and turn off timestamps in the engine's mapper, or inject the application's ObjectMapper. jackson-datatype-jsr310 is already on the subscriptions classpath through Quarkus.
2. `$me` is not bound: `compile` ignores variables. No clause here needs it.
3. Money is a double.
4. jq orders null below every number (`null < 500` is true). The compiler guards ordered comparisons with `!= null` (E5: unguarded true, guarded false). `ne` on a missing value is true and was not guarded.

**Both.** An exception in a filter escapes `SubscriptionEngine.publish()` (E6). Whether other subscriptions for the same event are still matched was not tested.

JEXL is registered in `ExpressionBeans`, but `SubscriptionEngine.extractExpression` accepts only the MVEL and JQ evaluators, and there is no JEXL evaluator record. So JEXL is not a subscription-filter language without a small change: an evaluator record plus one `instanceof` branch.

## What the descriptor must carry for this consumer (D6)

- **Root.** Each root type needs its Java class and its subscription event type string. The root is the event object. Its members are top-level keys of the flat map built by `extractProperties`: `getX` gives `x`; `isX` on a boolean gives `x`; any other zero-argument method gives its own name, so record components keep their names. The root itself is not addressable (there is no `this`). The keys `type` and `tenancyId` are always present, so a model member with either name would collide.
- **Member identity to Java name.** For example `credit_score` to `creditScore`. Here this was matched by normalising names. A stable identity in the descriptor (D6, D10) replaces that.
- **Member Java type, including the generic element type of lists.** MVEL needs it for casts and BigDecimal versus int arithmetic; JQ does not.
- **Fully qualified class names.** The MVEL filter has no imports, so every class and enum constant is written out in full.
- **State word to enum constant** (`overdue` to `OVERDUE`). For JQ, also the serialized form, which is Jackson's naming, `name()` here.
- **Value representation per member.** Money is BigDecimal: `compareTo` in MVEL, double in JQ. Dates are `LocalDate`: `java.time` calls in MVEL, ISO string and day numbers in JQ. Granularity (day) decides which durations compile: here days only.
- **Direction of each relation.** Is the relation a member of the side the event is on? Only forward members compile.
- **Nullability per member.** MVEL cannot tolerate a null top-level value the clause uses: the failure is in the variable declaration, not the expression, so the compiler cannot guard it. JQ can be guarded.

Accessor paths are derived per target from the same member chain:
- MVEL: `creditScore` (root member), `customer.creditScore`, `((<FQN>) x).status` (list element).
- JQ: `.creditScore`, `.customer.creditScore`, `[.invoices[]? | select(...)]`.

## Null and missing values

| Situation | MVEL (subscription path) | JQ (language track) |
|---|---|---|
| Top-level value used by the clause is null in the first event | compile error, thrown from `publish` | null; guarded comparisons are false |
| Same, after compilation on a non-null event | NullPointerException at evaluation, thrown from `publish` | as above |
| Top-level value not used by the clause is null | no effect | no effect |
| Related thing is null (`invoice.customer`) | compile error or NullPointerException | null; false when guarded, **true** unguarded for `<` |
| Empty list | correct (`isEmpty`, count 0, sum 0, max/selection absent, so false) | correct (`[]?`, `add // 0`, `max` null, guarded) |

## Assumptions in the expected values

- `between` is inclusive.
- Text equality is case-sensitive.
- The sum of nothing is 0.
- The highest, average or a selection over nothing make the clause false.
- `in <duration>`, `within the last` and `within the next` include both ends and today.
- `more than <duration> ago` and `more than <duration> away` are strict.

`between` inclusivity and the empty-sum rule are not stated in schema v2.1.

## Not tried

- RAS expression rules over the CloudEvent envelope, and Drools.
- JEXL (not accepted by the subscription engine).
- Rules with more than one clause.
- Groups other than `not:`.
- Two root things, letters, `another`, `no other`.
- Event clauses and sequences, event-anchored windows.
- Durations other than days.
- `Instant` or time-of-day values, time zones, date literals.
- `$me`.
- Compile and evaluation cost (the whole run took 11.1 s for 50 MVEL and 50 JQ subscriptions).
- Whether a throwing filter stops other subscriptions.
- mvel3 configuration of the lambda registry.
- Thing identity (`the product of order A is the product of order B`) and any tree that needs the root as a value.

## Code and commands

The platform clone, branch `issue-1015-nl-compositional-layer`. Test sources only; no main-source change.

- `template-registry-nlp-svo/src/test/java/io/casehub/template/registry/nlp/svo/experiment1015r9expr/Experiment1015r9TreesTest.java`. Runs `src/test/resources/experiment1015r9expr/clauses.tsv` through the round 4 checker (via the round 8 facade, by reflection) and writes the trees. The model is `src/test/resources/experiment1015r9expr/model-billing.md` (exp3 billing plus `vip`).
- `subscriptions/src/test/java/io/casehub/platform/subscription/engine/experiment1015h/`:
  - `TreeCompiler` parses the checker's tree text and compiles to MVEL or JQ.
  - `Billing` is the Java model.
  - `Experiment1015hTest` holds the fixtures and expected values, the end-to-end `SubscriptionEngine` harness and the engine checks E1–E9.
  - `Experiment1015hProbeTest` probes single expressions.
  - The tree hand-off is `src/test/resources/experiment1015h/trees.tsv`. There is no dependency between the two modules.

Commands (one line each, slot-local Maven):

```
/Users/mdproctor/claude/casehub/slots/232/mvn --batch-mode -q -o -f <platform>/pom.xml -pl template-registry-nlp-svo -am test -Dtest=Experiment1015r9TreesTest -Dsurefire.failIfNoSpecifiedTests=false -Dexp.modelDir=<platform>/template-registry-nlp-svo/src/test/resources/experiment1015r9expr -Dexp.out=<platform>/subscriptions/src/test/resources/experiment1015h/trees.tsv
/Users/mdproctor/claude/casehub/slots/232/mvn --batch-mode -q -o -f <platform>/pom.xml -pl subscriptions -am test -Dtest=Experiment1015hTest -Dexp.run=round9 -Dsurefire.failIfNoSpecifiedTests=false
```

Before the second command, delete `subscriptions/target/generated-classes/mvel` (registry corruption, above). Output: `subscriptions/target/experiment1015h/results.tsv`, one row per clause with both compiled expressions and the misses, followed by the E1–E9 lines.
