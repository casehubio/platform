# Round 8 seed variations — notes

Ahead-of-time seed set for the round 8 matcher (casehubio/platform#1015). Written from the schema, the three data models, clause-shapes.md, variation-format.md, harness.md and the earlier probe sets only. The writer text, the intent key and the writer brief (runtime/writers/, intents-writer-view.md, intents-key.*, smoke/intents-key-run.tsv, writer-brief.md) were not opened.

Files here:

| File | What |
|---|---|
| `seed-variations.txt` | 433 admitted variations, variation format, with origin lines (usable as `-Dexp.variations`) |
| `regression.tsv` | 495 regression sentences used for check (d) |
| `seed-notes.md` | this file |

## Result

| Model | Seeds |
|---|---|
| billing | 145 |
| travel | 158 |
| people | 130 |
| **total** | **433** |

Every seed passed `#admit` checks a–e against `regression.tsv`. Check f was run cumulatively: the proposals were admitted in batches of 30, each batch with every earlier admitted seed loaded through `-Dexp.variations` (see "Harness behaviour", item 1, for why). The final file was then checked as a whole:
- `#run` of `regression.tsv` with all 433 seeds: 0 differences from the expected column.
- `#run` of the 433 origin sentences with all 433 seeds: every origin accepted at L2, each by exactly one seed, no "also matched" (no seed is redundant with another, no two seeds conflict).

Ids are `S-<family>.<form>.<model initial>`. Each seed is scoped to one model, because a proposal must name the model of its origin. A wording used for all three models is therefore written three times (for example `S-gt.above.b/.t/.p`).

### Per shape

| Shape | billing | travel | people |
|---|---|---|---|
| GT | 15 | 20 | 25 |
| LT | 12 | 17 | 21 |
| GE | 2 | 3 | 4 |
| LE | 2 | 3 | 4 |
| EQ | 6 | 7 | 12 |
| NE | 5 | 5 | 7 |
| BETWEEN | 3 | 4 | 4 |
| BECOMES | 2 | 2 | 2 |
| DROPS | 4 | 4 | 4 |
| RISES | 4 | 4 | 4 |
| HAS | 9 | 9 | 12 |
| HAS_NO | 7 | 7 | 7 |
| HAS_GE | 4 | 4 | 4 |
| HAS_LE | 4 | 4 | 4 |
| HAS_EQ | 6 | 6 | 6 |
| HAD | 4 | 4 | — |
| HAD_NO | 7 | 7 | — |
| EXISTS | 2 | 2 | 2 |
| NOT_EXISTS | 3 | 3 | 3 |
| AGO_GT | 1 | 2 | — |
| WITHIN_LAST | 3 | 5 | — |
| WITHIN_NEXT | 5 | 5 | — |
| AWAY_GT | 3 | 3 | — |
| BEFORE | 2 | 3 | — |
| AFTER | 2 | 3 | — |
| ON_OR_BEFORE | 2 | 2 | — |
| ON_OR_AFTER | 2 | 2 | — |
| SAME_DAY | 2 | 2 | — |
| WITHIN_OF | 1 | 1 | — |
| WITHIN_AFTER | 1 | 1 | — |
| WITHIN_BEFORE | 1 | 1 | — |
| GT_AFTER | 1 | 1 | — |
| GT_BEFORE | 1 | 1 | — |
| SAME | 3 | 3 | 3 |
| DIFFERENT | 2 | 2 | 2 |
| EVENT_OCCURS | 1 | 6 | — |
| EVENT_login_failure | 4 | — | — |
| EVENT_password_reset | 2 | — | — |
| EVENT_transfer_request | 2 | — | — |
| EVENT_transfer_approval | 2 | — | — |
| EVENT_logout | 1 | — | — |

HAD_ANCHORED / HAD_NO_ANCHORED, and the travel fixed events (`a bag is loaded`, `a flight is rescheduled`), have no seed. The anchored shapes were left out on purpose (their wording is already long and specific). The two travel event proposals were refused by (c): L1's lemma layer already accepts `a bag gets loaded` and `a flight gets rescheduled`.

### What the seeds cover (families)

- **Comparisons (GT / LT / GE / LE / BETWEEN):**
  - plain synonyms: `is above`, `is higher than`, `is larger|bigger than`, `is lower than`, `is smaller than`, `lies|falls between … and …`;
  - the "has / with" form: `[there is] <thing> (has|with|that has|which has|who has) a <property> [of] <comparator> <value>` (`a customer with a credit score of more than 700`, `the invoice has a total over $500`);
  - the "whose" form: `[there is] <thing> whose <property> <comparator> <value>`.
  
  Each comparator wording is its own variation, because alternatives may not differ in critical words.
- **State tests (EQ / NE):** `is marked|flagged|recorded [as] <state>`, `is not marked …`, `there is a <thing> that|which|who is [not] <state>`, `is not in the <state> state|status|category`, `has no <state> status` (which also catches `does not have an <state> status`), `whose <property> is [not] <value>`, `is named|called "<text>"`, billing `is past due` → overdue, travel `is a <state> customer|member`.
- **Change:** `turns|gets|goes <state>`; `changes|switches|moves|transitions to <state>` (this also covers `the invoice's status changes to paid`); `goes|dips|sinks|decreases|declines|slips below`, `drops|falls|… under`, `drops to less than`, `falls to below`; `goes|climbs|increases|jumps|grows above`, `rises|goes … over`, `rises to more than`, `climbs to above`.
- **Relations (HAS):** `owns`, `belongs to`, `is owned|held|placed|made|issued|assigned by|to|for`, `has made|placed|received|got|taken`, `there is <thing> for|of <owner>`, `<thing> exists for <owner>`, `<owner> with <thing>`, `has an <thing> that|which is <state>`, `an <thing> of <owner> is <state>` (→ `<owner> has an <state> <thing>`). Same thing as EQ: `the <thing> belongs to <owner>` (→ `the <thing>'s customer|owner is <owner>`). People: `works for | is employed by | is an employee of | works at` (→ HAS with `a company`, EQ employer with `the company`), `employs`, `owns a dog` (untyped thing), `has a pet that is a <kind>`, `with a dog`. Travel: `has a driver who is barred`, `a driver of the rental is barred` (untyped state slot for yes/no properties).
- **Absence and counts:**
  - HAS_NO: `owns no`, `there are no <things> for <owner>`, `no <things> belong to <owner>`, `[is] without <things>`, `with no <things>`, `has no <things> that are <state>`, `does not own a(n)`;
  - NOT_EXISTS: `no <things> exist(s)`, `no <type> is <state>`, `none of the <types> are <state>`;
  - EXISTS: `there exists …`, `… exists`;
  - HAS_GE / LE / EQ: `at least|at most|exactly N <things> belong to <owner>`, `there are … for <owner>`, `has at least N <things> that are <state>`, `owns at least N`, `has only N <things>`, `has only one|a single <thing>` (→ exactly 1).
- **Windows (HAD / HAD_NO):** `in|during|for the past|previous|preceding N`, `for N`, `during|for the last N`, `within the last|past N`, `there has been no <thing> for|by|of|from <owner> in the last N`.
- **Dates:**
  - against now: `is over N ago`, `is in|during the last N`, `is within the past|previous N`, `falls|lies within the last|next N`, `is in|during the next N`, `is within the coming|upcoming|following N`, `is over N away`, `is more than N in the future`;
  - between dates: `comes|falls|occurs|happens|lies before|after`, `is before or on | at or before`, `falls on or before`, the same for after, `is the same day as | on the same date as`, `falls|lies|occurs within N of|after|before`, `is over N after|before`;
  - verb forms of a thing's date: billing `is due within|in the next N`, `is due in more than N`, `is due before|after`; travel `starts|begins within|in the next N`, `started|began more than N ago`, `starts in more than N`, `starts|ends before|after`, `ended within|in the last N`.
- **SAME / DIFFERENT:** `are [of] the same <property>`, `share the same <property>`, `have equal <property>`, `have a different <property>`, `are [of] different <property>`.
- **Events:**
  - billing: `a login attempt fails`, `a sign in is rejected`, `a user fails to log in`, `a failed login attempt occurs`, `there is a failed login`, `someone requests a password reset`, `a password reset request is made`, `someone requests a transfer`, `a transfer request is made|submitted`, `a transfer request is approved`, `a transfer is authorised`, `someone approves a transfer`, `a user logs out|signs out`;
  - travel: `<event> happens|takes place|is recorded`, `<event> is made|raised|issued|received|taken` (`a withdrawal is made`, `a fraud warning is raised`), `a flight departs|takes off|leaves` → departure, `a flight arrives|lands` → arrival, `someone logs in` → login, `a sensor reports a reading` → reading.
- **People facts:**
  - age: `is N years old | years of age`, `is aged N`, `is over|more than|under|less than|at least|at most N years old`, `is between A and B years old`, `is older|younger than N [years [old]]`, `X is older|younger than Y`;
  - height: `is N cm tall`, `is over|more than|under|less than|at least|at most N cm tall`, `is taller|shorter than N cm`, `X is taller|shorter than Y`;
  - hair and eyes: `does not have <colour> hair|eyes` (NE), `whose eyes are <colour>`;
  - company size: `has a size|head count|headcount of N` and `… of more than N`.
  
  Travel has the same age set for Customer. These work in fact items through the segment mechanism and pronoun renaming: `Mark has brown hair and he is over 50 years old` → `his age is over 50`.

Every family was checked on hand-written examples with the final set: 87 accepted and 33 rejected of 120 (scratchpad `valid-all.tsv`). The rejected ones are mostly the intended near misses: negations, `or`, past tense and number words.

## What the format cannot express (limits found while seeding)

All of these were tried as `L-` proposals or showed up as refusals; the check that stops each one is given.

1. **Negated comparators as LE / GE (check b).** `does not exceed`, `is no higher than`, `is not above` carry NEGATION + COMPARATOR. LE / GE have only the class set [COMPARATOR], so they are refused. Round 5 covers only `not more than`, `no more than`, `no less than` and `not less than` as closed equivalences. Every other negated comparator is out of reach of variations. It would need a new closed equivalence, not a variation.
2. **"N or more / N or less / or above" (check b).** `$500 or more`, `3 or more invoices`, `at or above 700` add CONNECTIVE; GE / HAS_GE have no wording with `or`. This is probably the single most common count phrasing, and it cannot be seeded.
3. **Comparators with no critical word (check b).** `a minimum of`, `a maximum of`, `in excess of`, `precisely 3`, `prior to`, `precedes`, `follows`, `tops`, `beats`, `surpasses`: the class set [] differs from the shape. Conversely, `is up to` (BOUNDARY `up`) cannot be LE either.
4. **Comparator words of the wrong class (check b).** `is earlier|later than` (COMPARATOR `than`) cannot be BEFORE / AFTER (BOUNDARY). `is different from` cannot be NE (it is COMPARATOR + BOUNDARY, since `from` is a boundary word). `from now` cannot be AWAY_GT (`from` adds BOUNDARY). `over the last N days` cannot be a window of HAD / HAD_NO (`over` adds COMPARATOR). `more than N days in the past` cannot be AGO_GT (no `ago`, so no BOUNDARY).
5. **Past tense with `was` / `has been` (check b).** `the last payment was more than 90 days ago`, `the flight has been cancelled`, `the invoice was paid`: TENSE is not in the shape's class set. The exception is HAD / HAD_NO, whose class set contains TENSE because of `had`. A plain past verb that is not a TENSE word gets through (`the trip started more than 30 days ago`). That is a property of the class list, not a principle.
6. **HAD / HAD_NO need `had` (check b).** `has not made a payment in 90 days`, `has not paid in 90 days`: no TENSE, so they are refused. Only wordings that contain `had` / `been` (`there has been no payment …`) can be seeded.
7. **Negative polarity `any` (check b).** `does not own any pets`, `there aren't any suspended customers` add QUANTIFIER, so they cannot be HAS_NO / NOT_EXISTS. `does not have any` works only because it is a round 5 equivalence.
8. **Negative adjectives (check b).** `the invoice is unpaid` → NE paid is refused: no NEGATION word.
9. **A slot used twice (check a).** `X has the same <property> as Y` needs the property twice (`X's p is Y's p`). Every slot must be used exactly once, so it is refused. As SAME it is refused by (b), because SAME needs CONNECTIVE (`and`). The very common "has the same … as" form therefore cannot be seeded at all.
10. **Template words cannot be critical (check b).** `the customer last paid more than 90 days ago` → `<c>'s last payment date …` is refused because the template word `last` is a BOUNDARY word. This holds even though `last` is exempt inside the lexicon phrase at match time. The model's own property name (`last payment date`) cannot be produced by a template.
11. **One canonical line per variation.** No single line can render a named introduction (`Acme is a company`, `there is a person named Mark`). Nor can a single line render two clauses (`the customer has an invoice with a total over $500`, `a customer whose credit score is over 700 has an overdue invoice`, `a customer's invoice is overdue`). The last one has the same meaning as a single HAS line, but the regression probe S08 expects REJECT; see "Regression file". Some two-clause-looking forms collapse into one line and were seeded: `an invoice of the customer is overdue` → `the customer has an overdue invoice`.
12. **Number words.** A `number` slot takes `three`, but the rendered line `has at least three invoices` is rejected by L0. Bindings have no arithmetic or word-to-digit mapping, so `two`, `three` … cannot be supported. A literal binding works only for a fixed value (`has only one <thing>` → `count = 1`).
13. **Slot types.** A `thing`-typed slot cannot fill `property` or `value` (check a), so state tests on a thing need untyped slots. A `thing` slot needs a type word, so `a dog` (a state word of Pet.kind) does not fill it. A `state` slot does not take yes/no properties (`barred`). Both were worked around with untyped slots, scoped to the model where they are needed.
14. **Names in object position** are an L1 limit, not a variation limit, but they stop every comparative between named people. `Mark is older than John` renders `Mark's age is over John's age`, which L1 rejects. The same goes for `Mark works for Acme` and `Rex belongs to Mark`. The seeds work with letters and `the`: `person A is older than person B`.
15. **People-model ambiguity is not hidden.** `Mark is 51 years old` and `Mark is over 50 years old` stay REJECT (ambiguous, person or pet), as the format intends. They are accepted only when the item fixes the type (`Mark has brown hair and he is 51 years old`).

## Refused proposals

Counted over all admission runs. Excluding the 19 deliberate `L-` limit probes, there were 42 refusals of seed proposals; some ids were refused twice (once before a fix, once after).

After the fixes, only these refused wordings have no seed:
- `lastpaid.ago` (a format limit);
- `eq.zero` for billing and travel (money);
- `eq.h`, `eq.hasstatus`, `ev.bag`, `ev.resched`, `pp.withhair`, `pp.witheyes`, `pp.whosehair` (not needed: an earlier layer or seed already accepts them).

| Check | Proposals | Why |
|---|---|---|
| a | `eq.marked`, `ne.marked`, `eq.that`, `ne.notin`, `eq.hasstatus`, `ne.hasstatus` (×3 models), `eq.pastdue` | `<t:thing>` slot bound to the `property` role; fixed with an untyped slot |
| a | `eq.belongs` ×3 | `<o:thing>` bound to the `value` role; fixed with an untyped slot |
| b | `due.wn`, `start.wn`, `end.wl` | alternatives `(within\|in\|during)` differ in a critical word (`within`); split into two variations each |
| b | `lastpaid.ago` | template word `last` is critical (limit 10); not fixable |
| c not needed | `eq.h` ×3 | `a customer with a status of suspended` is already accepted by L1 (attribute statement) |
| c not needed | `eq.hasstatus` ×3 (after the fix) | `the invoice has an overdue status` is already accepted by L1 |
| c not needed | `ev.bag`, `ev.resched` | `a bag gets loaded`, `a flight gets rescheduled` are already accepted by L1 (verb lemma) |
| c not needed | `pp.withhair`, `pp.witheyes` | `a person with blond hair` is already accepted by L1 |
| c not needed | `pp.whosehair` | already accepted at L2 by `eq.w`: `whose hair is red` renders `a person's hair is red`, and L1 maps `hair` to hair colour |
| c no reading | `ne.hasstatus` ×3 (after the fix) | never matched; see "Harness behaviour", item 2; fixed by writing the literal in normalised form |
| c no reading | `eq.zero` billing, travel | `is zero` → `0`; money needs `$`, so the line is rejected. The people version (size) was admitted |

Removed after admission as redundant (found by running all origins with the whole set): `gt.h.greater` ×3 and `gt.w.greater` ×3, because `greater than` is normalised to `more than`, so they equal `gt.*.more`. Also `has.owns.p`, `has.with.p`, `has.that.t` and `has.ofis.t`, which are subsumed by the untyped versions admitted later.

`L-` limit probes, all REFUSED:
- **(b):** `ormore`, `ormore2`, `minimum`, `notexceed`, `nohigher`, `upto`, `differs`, `earlier`, `prior`, `sameas2`, `notmade`, `overlast`, `fromnow`, `was`, `ownany`, `precisely`, `unpaid`;
- **(a):** `sameas`.

No proposal was refused by (d) or (e). (e) is subsumed by the slot guard, as harness.md says. (d) never fired, probably because most seeds fill gaps where L0 / L1 give no reading at all.

## Harness behaviour worth knowing

1. **`#admit` over the whole proposal set times out.** One run with 418 proposals was killed after about 5 minutes ("There was a timeout in the fork"). Passing `-Dsurefire.timeout=0` did not help, so the limit is set somewhere in the build. Batches of 30 take 10–20 s each. The work-around for check f: admit batch k with all seeds admitted from batches 0…k−1 loaded as `-Dexp.variations`. Checks c and d then see the earlier seeds, which is check f in file order. Batch times grow with the number of loaded seeds (11 s → 102 s at about 400 seeds).
2. **Equivalences are not applied across an alternative group in a literal.** The sentence `does not have an overdue status` is normalised to `has no overdue status`. The literal `does not have (a|an) <state> status` is not normalised (the equivalence phrase runs into the alternative group), so it never matches. Written as `does not have an …` (no group) or `has no …`, it matches. Seeders must write literals in their normalised form whenever an equivalence phrase touches an alternative group.
3. **Check f does not refuse a redundant proposal that agrees.** Inside one `#admit` run, a proposal whose origin is already accepted (with the same tree) by a proposal kept before it is still ADMITTED. Examples: `X-nehs1` and `X-nehs2` in one test run; `gt.h.more` and `gt.h.greater` in batch 00. Check c's "not needed" is applied against seeds loaded with `-Dexp.variations` (this caught `pp.whosehair`), but not against earlier proposals of the same run. Redundancy is harmless to meaning, but it inflates counts; I removed it by hand (see above).
4. **Literal normalisation makes some alternatives identical.** `greater than` and `more than` in a literal are one wording after normalisation, so two variations that differ only in that word are duplicates (item 3).
5. Everything else behaved as documented. Context lines were supplied for `the <type>`. Pronoun renaming worked in segments (`he is 51 years old` → `his age is 51`; `He is younger than 30.` → `his age is under 30`, rendered with a stray space as `person M 's age`, which does not affect the tree).

## Regression file

`regression.tsv` (495 rows: billing 299, people 136, travel 60; expected fingerprint 301, expected REJECT 194). It was built by `#run` without variations.

| Source | Rows |
|---|---|
| probes-morphology.md | 197 |
| probes-compound.md | 94 |
| positive-probes-v2.md | 19 |
| negative-probes-v2.md | 15 |
| hand-written | 170 |

How the probe rows were derived:
- From each flat rule (no groups, no definitions), the When lines were joined with ` | `. Lines of accepted rules were also added one by one.
- Compound items were taken with their `PRE:` lines. Items using `coat colour` (round 6 model only) and `ANYOF` items were skipped; `billingx` items were run as billing.

The hand-written rows were added because the probe sets have little travel and people content. They are canonical examples of every shape for all three models (expected ACCEPT), plus meaning-changing near misses (expected REJECT): negated comparators, `has more than N`, bare counts, `or` / `unless` / `if` / `only if`, modal and past tense, universal quantifiers, truncations, `within N days` with no direction.

Two filters were applied:
- A row was kept only if its result matched the probe's expectation. 27 rows were dropped (accepted when the expectation was REJECT, or the reverse).
- Four rows that are rejected for schema surface form only, with one clear meaning, were deliberately left out, because the variation layer exists to accept exactly that kind of sentence: neg-P01 `a customer whose credit score is under 500`, neg-P11 and a hand-written duplicate `… is bigger than $5,000`, and mor-D06 `no customer is suspended`. Every other REJECT probe was kept, including ones that are arguably style-only (S08 `a customer's invoice is overdue`, pronoun probes), so they constrain the seeds.

Scripts and intermediate outputs are in the session scratchpad (`seed/`), not committed.
