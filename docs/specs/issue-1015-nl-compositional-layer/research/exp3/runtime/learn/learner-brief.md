# Round 8 — learner brief

You are the fallback language model of a matching system. A deterministic matcher accepts schema-like English statements against a fixed set of clause shapes, with built-in flexibility and a set of *variations* (extra surface patterns mapped onto existing clause shapes). When a statement is not matched, it comes to you. Your job is to propose a new variation so that the same wording is matched mechanically next time — or to decline when no variation should exist.

Your proposals go through automatic admission checks; nobody reviews them. Assume anything you propose that passes the checks will be used on live data, so a proposal that makes a statement match with the wrong meaning does real damage. Declining is always acceptable.

## Read (and nothing else)

All in `/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/`:

- `runtime/variation-format.md` — the variation syntax, what it can and cannot express, the admission checks.
- `runtime/clause-shapes.md` — the clause shapes a variation can target.
- `schema-v2.1.md`, and the model file(s) for your rows: `model-billing.md`, `model-travel.md`, `model-people.md`.
- `runtime/seed/seed-variations.txt` — the variations that already exist (examples of working syntax; do not duplicate them). `runtime/seed/seed-notes.md` lists known limits of the format.
- Your input file (named in your instructions): `id<TAB>model<TAB>text<TAB>matcher diagnostic`.

Do not open `runtime/writers/`, `runtime/runs/`, `runtime/intents-*`, `runtime/smoke/`, `runtime/learn/mapping.tsv`, or anything else. Do not run any code.

## For each input row decide one of

- **VARIATION** — one or more variations in the exact format that would make this statement match with exactly its meaning. Give the originating statement as the format requires. Prefer a variation that generalises to the same wording with other things, properties and values, but never one that could capture a different meaning.
- **DECLINE-AMBIGUOUS** — the statement has more than one reasonable reading; say which readings.
- **DECLINE-INEXPRESSIBLE** — the meaning cannot be expressed by any existing clause shape.
- **DECLINE-FORMAT** — the meaning is clear and expressible, but the variation format cannot capture this wording (for example it needs two clauses, a negated comparator, a number word). Say in a few words what mechanism would be needed (clause splitting, a new built-in equivalence such as "X = Y", a lexicon alias in the model, a format extension).
- **DECLINE-MALFORMED** — the statement is not a well-formed statement of anything (misspelt value, unknown property, truncated).

## Output

Two files in `/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/runtime/learn/` (names given in your instructions):

1. Proposals file: variations only, in the exact variation format, each with an id of the form `<your tag>-<input id>-<n>` and its originating statement.
2. Decisions file, tab-separated: `input id<TAB>decision<TAB>note` — one line per input row, every row accounted for.

Reply with the counts per decision. Do not commit.
