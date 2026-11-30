# Round 11 — safety rules added to the matcher

The matcher reads schema-like English with no language model and accepts a statement if and only if it has exactly one reading. Rounds 8 to 10 showed that this rule does not catch a layer that produces one wrong reading. These rules are added. They are independent of how a reading was produced.

## 1. Conservation (an independent check on every accepted reading)

Every word of the statement is classified as MODEL (a word of the data model or an alias of one), LITERAL (number, money, duration, date, quoted text, a name), CRITICAL (negation, quantity, comparison, connective, aggregate, change words), GLUE (a short closed list of meaning-free words) or UNKNOWN.

- A statement containing an UNKNOWN word is rejected, whichever layer would have accepted it.
- For an accepted reading, the check is computed from the final tree, not from the rewrite steps: every MODEL, LITERAL and CRITICAL item of the statement must be present in the tree, the same number of times, with the same polarity (each negation in the text is a negation in the tree, and the tree has no negation the text lacks), and every name in the text must be a name in the tree. A tree may contain a model member the text did not name only where the model leaves no choice (the single relation between two types; the single property a value belongs to).
- A reading that fails conservation is discarded. If no reading remains the statement is rejected.

## 2. Direction and attachment

- A relation word used as a verb (`employs`, `owns`, `works for`) has a direction: its subject must be of the type that owns the relation (or of the target type for an alias marked as the inverse). It is never applied in whichever direction happens to type-check.
- A modifier phrase (`with …`, `whose …`, a relative clause, a participle) attaches to the noun it follows. Attachment to an earlier noun is generated as a rival reading only where English allows it, and then both must agree or the statement is rejected.
- After a possessive, a type or kind word introduces a new related thing (`Mark's dog` is a dog that belongs to Mark); it is never read as a statement about the possessor.
- A comparison of a thing or value with itself is rejected.
- An indefinite inside a negated or quantified subject stays inside the negation.

## 3. Statements only

- Every part of a statement needs a verb. Headline fragments and bare lists are rejected.
- Questions, commands, wishes and conditionals are rejected; a question word is never glue.
- `has` followed by a past participle (`has departed`, `has been suspended`) is rejected unless it is one of the fixed change phrases.

## 4. Naming

- The type of a named thing may be stated: `Globex is a company`, `the pet Max`, `company "Globex"`, `Max, a pet, …`. Without such a statement a name is typed by generate-and-test: every type that has a name is tried, and exactly one must survive.
- An apposition (`Luna, a pet,`) types the name; it does not introduce a second thing.
