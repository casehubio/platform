# Experiments, round 5 — morphology, pronouns and built-in flexibility

> **Later rounds.** The recommendation that pronouns stay rejected was reversed in round 6: pronouns and names are resolved by generate-and-test within an item (D22).
> The guards on the typed-constituent fallback (§D) have not been re-run on their own (D21, provisional). Since round 11, readings from any layer above the canonical checker are subject to independent checks on the result (conservation and construction rules, D26); the fallback has not been measured under them.
> Stacked contradictory state words (`overdue paid`) are still accepted; the consistency check meant to catch them is specified, not built (D26).

Throwaway. 242 probes over five models plus regression inputs, on the round 4 checker (real matcher). The flexibility layer rewrites a rejected line to a canonical line and re-asks the checker; it never matches a clause itself. Paraphrase acceptance numbers come from probes written by the experimenting agent. Code: platform …/svo/experiment1015e/. Probes: exp3/probes-morphology.md.

## A/B. Current behaviour and minimal fixes

| Category | n | Before: ok / wrongly rejected / wrongly accepted | After |
|---|---|---|---|
| Noun plurals | 26 | 19 / 0 / 7 | 26 / 0 / 0 |
| Verb agreement | 18 | 16 / 1 / 1 | 18 / 0 / 0 |
| Pronouns | 24 | 24 / 0 / 0 | 24 / 0 / 0 |
| Possessives | 10 | 10 / 0 / 0 | 10 / 0 / 0 |
| Tense and aspect | 20 | 20 / 0 / 0 | 20 / 0 / 0 |
| Articles, determiners | 12 | 12 / 0 / 0 | 12 / 0 / 0 |
| Number and case | 17 | 14 / 1 / 2 | 17 / 0 / 0 |

Current behaviours found:
- Singular / plural is never checked: "has at least 3 overdue invoice", "an overdue invoices", "2 childs" are all accepted (same tree as the correct form).
- "the invoice is overdue paid" is accepted with two contradictory state words stacked (not fixed).
- The mechanical repair suggestion can invert meaning: "is no less than $500" → suggests "is less than $500"; "is not equal to" → "is equal to"; "is no longer active" → "is active".
- "there is no suspended customers" accepted while "there are no suspended customers" rejected.
- A trailing full stop is rejected with a misleading diagnostic.

Fixes measured:
- Agreement: a closed table of 10 verb pairs plus model event verbs. Strict mode (plural verb only with a plural subject) adds no wrong accepts; loose mode adds 11. Recommended: strict.
- Plurals: a table of irregular and same-form nouns plus a per-model override line. Recommended; belongs in lexicon derivation.
- Pronouns: stay rejected; diagnostic gives the exact rewrite when one thing fits, lists candidates when several. Recommended.
- Tense and modality: stay rejected; diagnostic names the present form. Recommended.
- Number mismatch inside a phrase ("1 hours"): either reject with rewrite or normalise silently when canonical text is stored; the tree never differs.
- Surface noise (trailing full stop, repeated spaces, capitalisation, a/an mismatch): accept.
- Optional variant — accepting "it" / "its" when one referent is in scope: produced a silent change of meaning when a line was inserted above (resolved to a different thing). Not recommended.

Ambiguity: no clause with more than one tree, before or after (1,383 clause checks).

## C. Three-class matching

Fixed words of a shape are classed as critical (exact or closed equivalence set), content (domain verbs), or ignorable.

| | Exact only | Three-class |
|---|---|---|
| Natural paraphrases accepted (27 expected) | 1 | 27 |
| Paraphrases correctly rejected (3) | 3 | 3 |
| Known nonsense still rejected (11) | 11 | 11 |
| New wrong accepts | 0 | 6 |
| Ambiguity | 0 | 0 |

- Sizes: 53 critical words; 20 equivalent phrase pairs, one contraction pattern over 12 auxiliaries, 8 event-auxiliary patterns; 4 ignorable words.
- Accepted and judged right: "isn't paid"; "doesn't have any overdue invoices"; "no fewer than 3"; "more than or equal to"; "is not equal to"; "hasn't had a payment in 90 days"; "please suspend …"; "is currently suspended"; "a transfer has been approved"; "a login has failed"; "not more than".
- The 6 wrong accepts are all from lemma matching on content verbs: "a login fail", "a login failing", "a transfer is requesting" (voice erased), "escalated the customer …", "flagged the account …", and "a login failed" (accepted by design as the same event).
- The lemmatiser is unreliable: 23 of 71 inflected verb forms got a wrong lemma in at least one context ("escalates" → "escalat", "fails" → "fa", "flagged" → "flagge").

Recommendation: critical-word equivalences, contractions and the ignorable list are safe as the default. Content-verb flexibility should be a mechanically generated closed set of forms per verb (base, third person, and past / perfect for events only), not lemma matching. Comparison words, negation, the copula and "has", modals, and active versus passive stay exact.

## D. Typed-constituent fallback for attribute statements

A clause that matches no shape is accepted as `thing.property = value` if it contains exactly one thing reference, a value that identifies exactly one property of that thing (or a named property that accepts it), only glue words from a closed list, and no critical word. 91 lines.

- 21 of 21 intended paraphrases accepted ("the person has brown hair", "the person's hair is brown", "the hair of the person is brown", "the person's hair is of the colour brown", "the invoice has a status of overdue", "an invoice in overdue status", …).
- Ambiguity rejected with both candidates named ("the person is brown": hair colour or eye colour).
- Negation never passes through it. No earlier negative probe flips; nothing new accepted on authored or corpus inputs.
- 3 wrong accepts: "the invoice type is overdue" (glue word masks a property that does not exist); "is the person's hair brown" (a question); "the customer has gold" (elliptical). Without a rule requiring a predicate word, bare fragments were also accepted.
- Not handled: derived adjectives ("brown-haired"), boolean properties, the modifier position inside a longer clause.

Recommendation: safe only with a tighter glue list (no "type", "kind", "state"), a required predicate word, statement word order, and a property word whenever the verb is "has". Otherwise restrict to named-property forms.

## Consequences

1. "Strict" applies to critical words and structure; flexibility is built in for standard English equivalences, contractions, generated verb forms and filler words, without registered variations.
2. Lemma matching is not used on the rule path at all; generated closed form sets replace it.
3. Number agreement and plural forms belong in the lexicon and phrase grammar, with an irregular table and per-model overrides.
4. Diagnostics must never suggest a rewrite that drops a critical word.
5. Attribute-statement paraphrase by typed constituents is viable with guards; its three wrong accepts set the guard list.
