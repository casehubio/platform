# Round 10 concept — type-driven assembly

Hypothesis under test. Rewrite rules keyed on wording do not converge for writers who do not hold the schema (round 9). The meaning side is closed: a finite data model and a finite set of clause shapes. So match by meaning.

## The mechanism

1. **Classify every word** (longest phrase first) of a statement as exactly one of:
   - MODEL — a type word, a property phrase, a value word (state or enum value), a relation word, an event name, or an alias of one of these (alias file, below);
   - LITERAL — number, money, percentage, duration, date, quoted text, a name;
   - CRITICAL — a word that carries logical meaning: negation (`no`, `not`, `never`, `without`, `none`, `n't`), quantity (`at least`, `at most`, `exactly`, `more than N`, `fewer`, `every`, `each`, `all`, `any`, `only`, `both`, `another`, `other`, `same`, `different`), comparison (`over`, `under`, `above`, `below`, `exceeds`, `more than`, `less than`, `before`, `after`, `within`, `between`, `ago`, `last`, `next`), connective (`and`, `or`, `but`, `if`, `unless`, `when`, `whenever`, `either`), aggregate and selection (`number of`, `sum`, `total`, `average`, `highest`, `lowest`, `most recent`, `earliest`), change (`becomes`, `drops`, `rises`, `just`);
   - GLUE — a member of a short closed list of words that carry no meaning of their own once the typed pieces are known: articles, the copula, `has` / `have`, `with`, `whose`, `that`, `which`, `who`, `of`, possessive `'s`, `there is`, `belonging to`, and similar;
   - UNKNOWN — anything else.
2. **Any UNKNOWN word rejects the statement.** Every word is accounted for; nothing is skipped.
3. **Assemble.** Generate every well-typed tree in which each MODEL, LITERAL and CRITICAL item is used exactly once:
   - a value or modifier attaches to a thing or property it type-checks against — every such attachment is generated;
   - two things are connected by a relation of the model between their types — every such relation, in either direction, is generated; a relation or property word, when present, must be the one used;
   - a comparison takes its left operand from before the comparison word and its right operand from after it (word order is meaning here);
   - negation, quantity words and `and` each generate every scope they could have;
   - `a` / `an` introduces a thing, `the` refers back (existing rules).
4. **Accept if and only if exactly one distinct tree results.** None: reject. Two or more: reject as ambiguous.

Constructs outside the assembler (reject in this round): `or`, `if`, `unless`, `but`, questions, sequences, two things of one type without labels.

## Alias file

Tab-separated, one alias per line, no header: `model<TAB>phrase<TAB>kind<TAB>target`

| kind | target | example |
|---|---|---|
| `type` | `Type` | `travel	client	type	Customer` |
| `property` | `Type.property` | `billing	is worth	property	Order.amount` |
| `relation` | `Type.property` | `people	works for	relation	Person.employer` |
| `value` | `Type.property=value` | `billing	late	value	Invoice.status=overdue` |
| `notvalue` | `Type.property=value` | `billing	unpaid	notvalue	Invoice.status=paid` |
| `over` / `under` | `Type.property` | `people	taller than	over	Person.height` |

A phrase may not be, or contain, a CRITICAL word unless its kind states the logic (`notvalue`, `over`, `under`). A phrase may have several targets (several lines), and may also be a model word. Each target is a separate candidate during assembly: `older than` → `Person.age` and `Pet.age`; the thing it is said of decides which type-checks. The statement is accepted only if exactly one tree survives over all candidates; if two survive it is rejected as ambiguous. It is never resolved by preference. Yes/no properties: `property Type.prop` for the positive word (`banned` → `Driver.barred`), `notvalue Type.prop=yes` for the negative word (`unqualified`).
