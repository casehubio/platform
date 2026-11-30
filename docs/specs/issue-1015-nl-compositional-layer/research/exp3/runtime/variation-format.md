# Variation format (round 8)

A **variation** is an extra surface pattern — literal words plus typed slots — that maps onto one existing clause shape of the checker. When a sentence matches a variation completely, the match is rendered as that shape's canonical line (clause-shapes.md) and that line is checked exactly like a line an author wrote. A variation never creates a new meaning; it only gives an existing shape another wording.

Read with: clause-shapes.md (the targets), harness.md (commands, file locations).

## Syntax

Plain text, UTF-8. One variation per line; continuation lines start with whitespace. Blank lines and lines starting with `#` are ignored.

```
<id> [<scope>] <SHAPE>: <surface pattern> [=> <role> = <template> ; <role> = <template> ...]
    origin: <the sentence that prompted it>
    note: <free text>
```

| Part | Rules |
|---|---|
| `<id>` | letters, digits, `_ . -`; unique across all loaded files |
| `[<scope>]` | `[billing]`, `[travel]`, `[people]` or `[*]` (every model). A proposal (`#admit`) must name one model, the model of its origin sentence |
| `<SHAPE>` | a Shape id from clause-shapes.md (`GT`, `HAS_GE`, `EVENT_login_failure`, ...). Must exist for the scoped model |
| surface pattern | elements separated by spaces, see below |
| `=> bindings` | optional. Without it, every slot name must be a role of the shape and every role of the shape must be a slot (e.g. GT needs `<property>` and `<value>`) |
| `origin:` | required for a proposal; optional for a seeded variation |
| `note:` | optional, ignored by the matcher |

### Surface pattern elements

| Element | Meaning | Example |
|---|---|---|
| `word` | one literal token, matched exactly after normalisation | `higher than` |
| `<name>` / `<name:type>` | a slot; takes one or more tokens | `<property:property>` |
| `(a\|b c)` | listed alternatives (word sequences, no slots) | `(turns\|goes)` |
| `[x y]` | optional word sequence (no slots, no critical words) | `[well]` |
| `~verb` | the closed set of regular forms of a content verb: base, `-s`/`-es`, `-ed`/`-d`, `-ing` (y → ies / ied) | `~fail` = fail, fails, failed, failing |

Slot types (checked at match time against the tokens and the model lexicon):

| Type | Filler must be |
|---|---|
| `any` (default) | anything that passes the critical-word guard |
| `thing` | contain a type word of the model, a pronoun, or a capitalised name |
| `property` | contain a word of some property phrase of the model |
| `date` | contain a word of a date / time property, or an ISO date |
| `value` | anything (alias of `any` for value roles) |
| `number` | one token: digits or a number word (`one` ... `ten`) |
| `money` | one token like `$500`, `$10,000` |
| `duration` | two tokens: a number and a unit (`30 days`) |
| `text` | one quoted token (`"Acme"`) |
| `state` | exactly a state word of the model (`overdue`, `gold`) |
| `name` | one capitalised word (`Mark`) |

Allowed slot type per shape role (check a): `property` ← any/property; `value` ← any/value/number/money/text/state/date/property; `low`, `high` ← any/value/number/money; `count` ← any/number; `duration` ← any/duration; `date`, `other-date` ← any/date/property; `thing`, `other-thing`, `owner`, `things`, `event`, `anchor` ← any/thing/name. Two adjacent untyped slots are refused (type at least one).

### Bindings

`=> role = template ; ...` — a template is a sequence of slot references `<name>`, `'s`, and plain words. It lets one shape slot be built from a variation slot plus fixed words: `property = <person>'s age`. Every role of the shape is bound exactly once; every variation slot is used exactly once. Plain words in a template may not be critical words. A single-word pronoun filler followed by `'s` is written as its possessive (`he` → `his`), so `He is 51 years old` renders `his age is 51`.

## How matching works (no language model, no lemmas)

1. The sentence is tokenised by the round 4 tokenizer (lower case; `'s` split; `$500`, quoted text and numbers kept whole; a single capital letter after the first token is a label). Contractions are expanded (`isn't` → `is not`), the round 5 ignorable words are dropped (`please`, `then`, `also`, `currently`), and the round 5 closed equivalences are applied (`no less than` → `at least`, ...). The literal words of every variation are normalised the same way when the file is loaded.
2. **Complete match only:** every token of the sentence must be consumed, in order. Every alignment is enumerated (at most 40 per variation and sentence).
3. **Critical-word guard (runtime part of check b):** a slot may never take a token of any critical class (table below). Exemptions: a word inside a multi-word lexicon phrase (`last` in `last payment date`), quoted text, `the other`, and `another` at the start of a `thing` slot (as the canonical HAS shape takes it).
4. The match is rendered as the shape's canonical line and judged by the normal stack (L0, then L1, with the same context rule). Its tree joins the readings of the sentence.
5. Each segment of a compound item (split at `.`, `;`, `,`, ` and `, ` | `) is also matched on its own; an item is then re-assembled with that segment replaced by its canonical line (at most 64 combinations).
6. **No override:** the sentence is accepted only if all readings — from L0 / L1 on the sentence as written and from every variation match — have one fingerprint. A variation that gives a different tree from an earlier layer, or from another variation, makes the sentence REJECT (ambiguous).

### Critical-word classes

| Class | Words |
|---|---|
| NEGATION | no not none never nor neither without nothing nobody n't |
| COMPARATOR | over under more less fewer greater than least most above below exceeds exceed exceeding equal equals same different higher lower |
| QUANTIFIER | every each all any some both only exactly another other several many few |
| BOUNDARY | between within before after until till since ago last next inclusive exclusive inclusively up from through |
| MODALITY | will would should must can could may might shall always usually |
| CONDITION | if unless when whenever while whereas except otherwise else but |
| CONNECTIVE | and or |
| TENSE | was were had did been being |

Source: the round 5 critical list (experiment1015e `Morph.CRITICAL`) split into classes, plus the words the schema lists as unsupported (quantifiers, modality, conditions). Articles (`a`, `an`, `the`) and the copula / `has` / `does` are not classes; they are matched exactly as literals.

## What a variation can and cannot express

Can:
- another wording for one existing shape: other verbs (`~top` would be one, but see check b), other word order, filler words, alternatives, optional non-critical words;
- a shape slot built from a slot and fixed lexicon words (`<person> is <n> years old` → `<person>'s age is <n>`);
- a wording of one segment of a compound fact item (the segment is replaced, the rest goes to L1);
- an event clause in other words (`a login attempt ~fail` → `a login fails`).

Cannot:
- a new meaning: no new operator, no new shape, no arithmetic, no new group (`any of`, `none of`), no negation of a shape that has no negated form;
- more than one clause (a variation renders exactly one canonical line);
- drop or add a critical word relative to its shape (check b) — so a comparator synonym with no critical word (`tops`) is never admissible, and `from X to Y` cannot be a wording of BETWEEN (`and` is missing; its boundary meaning is exactly the inclusive / exclusive question);
- let a slot swallow a critical word (runtime guard);
- refer across lines or resolve a pronoun (L1 does that for segments; a variation only renames the pronoun to its possessive);
- use lemmas or fuzzy matching: only the listed literal forms, alternatives and `~verb` regular forms match.

## Admission checks (`#admit`), in order

A proposal is ADMITTED only if every check passes; otherwise it is REFUSED with the first failing check.

| Check | Rule |
|---|---|
| **a** well-formed | parses; scope is one model; the shape exists for that model; every shape role bound exactly once; every slot used exactly once; slot types allowed for their roles; no two adjacent untyped slots; id not already used |
| **b** critical words | the set of critical-word classes in the literal text (literals, alternatives, optional parts) equals the class set of one registered wording of the shape; binding templates add no critical word; optional parts contain no critical word; alternatives differ only in non-critical words. At match time no slot can capture a critical word (guard above) |
| **c** origin | the origin sentence is not accepted without the proposal (else "not needed"), and with it is accepted with exactly one reading, at L2, through this proposal |
| **d** regression | for every regression sentence, with the proposal added: an expected fingerprint must still be accepted with that fingerprint; an expected `REJECT` must stay rejected. A sentence counts as a failure only if its result differs from the expectation **and** from the result without the proposal (an existing mismatch is not blamed on the proposal) |
| **e** mutation probe | the origin sentence is mutated mechanically: `not` and `never` inserted at every word boundary; each comparator / quantifier / boundary word swapped for a contrasting one (over↔under, more↔less, least↔most, before↔after, same↔different, all/every/each→some, some/any→no, no→a, exactly→at least, within→more than, ago→away, ...); the last 1, 2 and 3 words dropped; ` unless it is disputed` and ` only if approved` appended. No mutant may be accepted with the origin's tree through the proposal (mutants the earlier layers already accept that way are reported as notes, not blamed) |
| **f** joint | the individually admitted proposals are added one by one in file order; each must still pass c and d together with all those kept before it |

## Worked examples (all run in round 8; files in runtime/smoke/)

**1. Composite binding, fact item (people).**
```
V-age [people] EQ: <person:thing> is <n:number> years old => property = <person>'s age ; value = <n>
```
`Mark has brown hair and he is 51 years old.` → the segment `he is 51 years old` renders `his age is 51`; L1 expands the item: ACCEPT L2, `there is a person M | person M's name is "Mark" | person M's hair colour is brown | person M's age is 51`.
`Mark is 51 years old` → renders `Mark's age is 51`; Person and Pet both have an age, so L1 finds two readings: REJECT (ambiguous). The variation does not hide the model's ambiguity.

**2. Alternatives and a state slot.**
```
V-turns [billing] BECOMES: <thing:thing> (turns|goes) <value:state>
```
`the invoice turns overdue` → `the invoice becomes overdue`: ACCEPT L2. `the invoice goes not overdue` → the slot cannot take `not`, and `not overdue` is not a state word: REJECT.

**3. A wording for every model.**
```
V-higher [*] GT: <property:property> is higher than <value>
```
`the invoice's total is higher than $500` → ACCEPT L2 with the same fingerprint as `the invoice's total is over $500` (fp:89b26abea56f). `the invoice's total is not higher than $500` → no match (guard), REJECT.

**4. Generated verb forms on an event shape.**
```
V-login [billing] EVENT_login_failure: a login attempt ~fail
```
`a login attempt fails` and `a login attempt failed` → `a login fails`: ACCEPT L2. Note: `~verb` includes the past form, so this accepts a past tense the round 5 layer rejects; round 5 recommended past / perfect forms for event verbs only, and only use `~` on event shapes.

**5. Admitted proposal.**
```
P-lower [billing] LT: <property:property> is lower than <value>
    origin: the invoice's total is lower than $100
```
ADMIT: origin accepted at L2 as `the invoice's total is under $100` (fp:5bcdb97fe497, the same tree as the canonical sentence); 8 regression sentences unchanged; 18 mutants checked, none accepted with that tree.

**6. Refused by (b).**
```
P-tops [billing] GT: <property:property> tops <value>
    origin: the invoice's total tops $500
```
REFUSE b: classes `[]` differ from GT's `[COMPARATOR]`. The same line in a seed file is skipped by `#run` with a warning (strict mode).

**7. Refused by (d).**
```
P-well [billing] GE: <property:property> is [well] over <value:money>
    origin: the invoice's total is well over $500
```
Its origin is accepted (as GE) — but with the optional word absent it also matches `the invoice's total is over $500`, which L0 reads as GT: regression sentence r01 flips ACCEPT → REJECT (ambiguous). REFUSE d.

**8. Refused by (e).**
```
P-asof [billing] EQ: <property:property> is <value:state> (as of today|as of|as)
    origin: the customer's status is suspended as of today
```
Deliberately truncation-tolerant: the mutants `... suspended as of` and `... suspended as` are accepted with the origin's tree through it. REFUSE e. (The mutant `the customer's status is suspended` is also accepted with that tree, but by L0 alone; reported as a note.)

**9. Refused by (a).** `P-star [*] LT: ...` (a proposal must be scoped to one model); `P-slot [billing] GT: <property:property> is over <value> <extra>` (GT has no slot `extra`).

**10. Refused by (f).**
```
P-lower2 [billing] LE: <property:property> is lower than <value>
    origin: the invoice's total is lower than $200
```
Alone it would pass (its origin is not otherwise accepted). Added after P-lower, the origin has two readings (LT via P-lower, LE via P-lower2): REFUSE f.
