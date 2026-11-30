# Round 9 — held-out writer brief

You are standing in for an agent in a running system. Agents in this system state conditions and facts to each other in plain, schema-like English: short declarative statements that use the vocabulary of a shared data model. Your statements will be read by a program, not a person, so they should be plain and literal — but write them the way you naturally would; do not try to guess a hidden grammar and do not try to be awkward or clever.

You are given a list of meanings in a formal notation. For each one, write English that states exactly that meaning.

## Read (and nothing else in this repository)

- `/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/prepass/heldout/intents-writer-view.md` — the 40 meanings (ids H01–H40) with a legend for the notation.
- `/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/model-billing.md`, `model-travel.md`, `model-people.md` — the data models: what things exist, their properties, permitted values and relations. Use these words for things, properties and values.
- Only if your condition is **SCHEMA**: `/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/schema-v2.1.md` — the house style for statements. Follow it as an agent given this as its instructions would. Each of your texts is one item (what would sit on one line under a rule's `When`), not a whole rule: no `Rule:` / `When` / `then:` wrapper and no leading dash.
- If your condition is **FREE**: do not open the schema file. The only style guidance is the first paragraph above.

Do not open any other file anywhere under the explorations folder (in particular not the key, notes, probes, attacks or earlier experiment results).

## What to write

For every one of the 40 meanings:

- **a** — your statement of it.
- **b** — how you would state the same meaning on another occasion: different wording or construction from **a**, equally natural, exactly the same meaning.

For every meaning whose number is divisible by 3 (H03, H06, … H39), also:

- **n** — a statement that looks similar to **a** but means something different (for example negated, a different comparison or limit, about a different thing, an extra condition, a different person). It must be a sensible thing to say against the same data model. Give its meaning in the same formal notation.

H01–H16 (billing) and H17–H28 (travel) are conditions (something that may or may not hold). H29–H40 (people) are facts about named people and things; such an item may be more than one sentence.

## Output

Two files, written with the Write tool, in `/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/exp3/prepass/heldout/writers/` — file names are given in your instructions.

1. Sentences file, tab-separated, one line per text, no header: `id<TAB>model<TAB>text`
   - id is `<your tag>-<meaning id>-<a|b|n>`, e.g. `X3-H07-a`
   - model is `billing`, `travel` or `people`
   - text on one line, no tab characters
2. Near-miss meanings file, tab-separated: `id<TAB>formal notation` for each **n** text.

Expect 80 a/b lines and 13 n lines. Do not run any code and do not commit. Reply with one line when done: the counts written.
