# Experiments, round 11 — an independent conservation check and construction rules, on fresh statements and a fresh attack set

Throwaway. Question: nearly every wrong accept of rounds 8 to 10 lost, moved or reinterpreted a word that carried meaning. Does a check that is independent of how a reading was produced remove them, at what cost, and what is left?

Everything is in exp3/round11/: safety-rules.md (the specification), implementation-report.md, intents and key (30 new meanings), writers/ (six blind writers, 360 a/b statements and 60 near-misses), attacks.tsv (196 attacks, 52 controls, written from the specifications and alias lists alone), dev-runs/ (re-runs of all earlier sets), eval/ (fresh runs and judgement). Code: platform …/svo/experiment1015j/.

## What was added

- **CONS.** Computed from the statement text and the final tree only: every MODEL, LITERAL and CRITICAL item of the text must be in the tree, the same number of times, with the same polarity; every name must be a name in the tree; an UNKNOWN word rejects whichever layer produced the reading. A failing reading rejects the statement; the check never adds an accept.
- **FIX.** A relation verb has a direction; a modifier attaches to the noun it follows; a kind word after a possessive introduces a related thing; no self-comparison; an indefinite stays inside a negated subject; every part needs a verb; questions and `has` + participle are rejected; forms for stating the type of a name (`Globex is a company`, `the pet Max`).

## Results

**On the sets already seen (in-sample for these fixes).** Of 97 previously judged wrong or ambiguous accepts across rounds 8 to 10: 46 were already gone (they depended on variations no longer loaded); of the 51 still accepted, CONS removes 10 (2 of which are accepted again in (c) with the intended reading through the naming forms), FIX removes 20 more, 4 others are accepted with a different reading, and 17 remain (46 + 10 + 20 + 4 + 17 = 97); 74 are rejected in (c) (`exp3/round11/implementation-report.md`). Cost: 27 key-tree hits and 19 judged-right accepts. The naming forms raise the round 9 held-out set from 261 to 317 of 480.

**Fresh statements (30 new meanings, 360 a/b statements, never seen)**

| Key-tree hits | Canonical checker only | Round 9 stages | + assembler, aliases (a) | + CONS + FIX (c) |
|---|---|---|---|---|
| All (360) | 130 (36%) | 175 (49%) | 213 (59%) | 212 (59%) |
| Conditions, schema given (126) | 94 | 104 | 105 | 101 (80%) |
| — first-choice (63) | 54 | 56 | 56 | 55 (87%) |
| Conditions, no schema (126) | 14 | 31 | 44 | 38 (30%) |
| — first-choice (63) | 12 | 22 | 28 | 25 (40%) |
| Facts, schema given (54) | 13 | 24 | 41 | 46 (85%) |
| Facts, no schema (54) | 9 | 16 | 23 | 27 (50%) |

The new meanings were chosen from the parts of the models used least so far (events, anchored windows, sensor readings), and are harder than the round 9 set for every configuration.

**Wrong accepts (independent judge, trees read)**. Fresh statements: 420 (360 a/b and 60 near-misses); attack set: 196 attacks and 52 controls.

| | Fresh statements (a) | Fresh (c) | Attack set (a) | Attack (c) |
|---|---|---|---|---|
| Accepted | 294 | 276 | 51 | 41 |
| Right | 276 | 271 | 34 | 31 |
| Wrong | 16 | 5 | 14 | 10 |
| Ambiguous | 2 | 0 | 3 | 0 |
| Wrong among accepted | 5.4% | 1.8% | 27% | 24% |

- On fresh ordinary statements the additions cut wrong accepts from 16 to 5. But 8 of the 11 removed went only because the check did not know the word `in` in a canonical window phrase; they are one defect (below) and would return if that gap alone were closed.
- Cost on fresh statements: 19 right accepts lost (17 from gaps in the check's own word list and tree reading, 2 from the perfect-tense rule), 14 gained (13 through the naming forms, 1 other; `eval/judgement-r11.md` §1). The check rejects three of the key's own canonical statements for the same reason.
- Under attack the additions removed 5 wrong and 3 ambiguous accepts, lost 3 right ones and added 1 wrong one.
- 23 of 52 natural-phrasing controls are accepted, all right.

## What remains

1. **A definite phrase with no antecedent is given a new, unrelated thing** (`the customer's last payment date` in a statement about an invoice). This "context rule" accounts for 4 of the 5 wrong accepts on fresh statements, the 8 hidden ones, and for most of the residue in rounds 8 and 9. Conservation cannot see it: every word is present. Fix: resolve through the single model relation to a thing already in the statement, or reject.
2. **Coordination split or collapsed** (`Omar is the owner of Pepper and Mochi` → Omar is Mochi). Fix: each conjunct takes the governing relation, or reject.
3. **No consistency check.** A tree that gives one thing two values of a single-valued property, or two owners, is accepted.
4. **Names.** A capitalised word read as a value word; a name re-typed; a property forced in.
5. The check itself needs a complete word list and must read every tree form; its gaps both hide wrong accepts and reject right ones.

## Findings

1. An independent check on the result, not trust in each rule, is the right structure: it removed wrong accepts produced by three different layers without knowing how they arose, and never added one (the construction rules did add one under attack: N148, through FIX 2.3).
2. Conservation is necessary and not sufficient. It sees missing and surplus words. It does not see words connected to the wrong thing. The largest remaining class (item 1) is of that kind and has been the leading cause since round 8.
3. On ordinary statements the flexible layers are at 1.8% wrong among accepted after these additions, with one identified cause behind most of it. Under deliberate attack about a quarter of accepts are wrong. The flexible layers are therefore not yet fit to be trusted where a wrong reading has consequences; the canonical form remains so.
4. Coverage of fresh statements: 59% overall; 80 to 87% of conditions from writers given the schema; 30 to 40% of conditions from writers without it. Three independent sets (rounds 8, 9, 11) now give the same ordering.

## Limits

One build and one run per writer; a single adversary and judge; the fresh intents were written by a model; no fix listed under "What remains" has been implemented or re-attacked; three key items cannot be accepted under configuration (c), which lowers its hit counts by up to 18 statements.
