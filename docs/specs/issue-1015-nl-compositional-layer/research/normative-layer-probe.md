# Probe — do the matcher's weaknesses affect normative-layer matching in qhorus?

Throwaway probe. qhorus was read only (canonical clone, not built); its template pattern text was copied into platform tests. Conclusions marked "code reading" were not exercised.

## What exists in qhorus

- One governance namespace, `protocol:review`, with two templates of one pattern each: `vote` — `I ${decision} this ${subject}[ because ${rationale}]` (decision enum approve / reject / abstain) — and `escalate` — `Escalating to ${target}[ due to ${reason}]`. They exist in a test (playbook-bridge `TemplateMatchIntegrationTest`) and in docs (docs/normative-layer.md scenario 3; docs/agent-mesh-framework.md part 11), not in main sources or a YAML corpus.
- No accept / decline / commit / delegate / complete templates exist; the docs describe field extraction for them as future work.
- Run-time structure (code reading): the normative layer is a typed state machine over sender-declared message types. QUERY or COMMAND opens a Commitment, which moves OPEN → ACKNOWLEDGED → FULFILLED, DECLINED, FAILED, DELEGATED or EXPIRED. Speaker is the message sender; polarity is the message type; which agreement is meant comes from correlation ids; conditions are not represented. Sentence matching is not on that path.
- Template matching is intended to enter through the platform playbook `match` step; a match's namespace, name, fields and score are copied into the message ledger entry (`LedgerWriteService.populateTemplateMatch`). No confirmation, re-validation or completeness check was found. The plain NLP registry is the wired bean (threshold 0.5); the adaptive registry is not constructed outside tests. qhorus appears to build against a different platform version from the slot clone.

## Probe results on the two real templates (100 sentences, expected outcomes fixed first)

17 wrong matches, 14 at score 1.0.

| Category | Tried | Wrong matches |
|---|---|---|
| Negation | 16 | 2 |
| Modality / condition / question | 15 | 4 |
| Trailing contradiction | 8 | 8 |
| Truncation | 7 | 3 |
| Tense, reported speech, confusion, pre-verb swallowing, malformed, controls | 54 | 0 |

- Rejected correctly: every "I do not / can't / never / will / might / should … approve" form, questions, reported and third-person speech. The enum slot bounded by literals protects the position before the verb.
- Wrong: anything after the first slots is captured into the last free-text slot. `I approve this design only if the tests pass` → vote, subject "design only if the tests pass", 1.0. `I approve this design, actually no I reject this design` → vote approve, 1.0. `Escalating to the security team is not needed` → escalate, 1.0. `I approve this` → vote with no subject, 0.75.
- Missed: `I have approved this design`, `I am approving this design` (not diagnosed).
- A hypothetical speech-act namespace in the same style (six templates written for the probe, in no repository): 22 wrong matches in 65, e.g. `I accept nothing` → accept, 1.0; all seven truncations matched.
- Adaptive tier with a fake fallback (no model called): an out-of-enum value was returned as a match at 0.9; a negated sentence classified as approve auto-registered a pattern that then matched a different negated sentence at 1.0 with no fallback call.

## Assessment

| Weakness | On these templates |
|---|---|
| Trailing text | Not dropped but swallowed into the last slot; retained in the record, read by nothing |
| Truncation | 3 cases; a required slot can be absent from a match |
| Lemma matching | No wrong match under the stated expectations; imperatives and past forms match as the speaker's present act |
| Slot swallowing | 14 cases (negation, conditions, retractions) |
| Score | 14 of 17 wrong matches scored 1.0; cannot separate them |
| Adaptive tier | Not wired for qhorus; constraint not enforced and unsafe auto-registration observed with a fake fallback |

Consequence today: a wrong structured record in an append-only ledger. If vote tallying is built on these fields, conditional and retracted votes would count as plain approvals.

## Mitigations, smallest first

Safe for all users of the matcher:
1. A completeness flag on a match (all required slots filled, all tokens consumed), exposed by the `match` step.
2. Enforce variable constraints on adaptive-tier fields; no auto-registration for governance namespaces.
3. A guard list of polarity, modality and condition words (not, never, no, nothing, nobody, unless, only if, if, but, actually, will, might, would) that may not be captured into or skipped by a slot unless the template opts in.
4. Surface-form matching for a closed list of critical literals.

Opt-in per namespace (reduces free-text tolerance):
5. Complete-match mode that refuses a match when the last slot runs past a clause boundary.
6. Refuse a match when any required slot is missing.

Shared with the rule-language work: complete-match mode covers 1 and 5; the critical / content / ignorable word classes map to 3 and 4 (critical), slots (content) and stop words (ignorable).

## Fit with typed clause shapes (analysis, not tested)

`vote` could be an event clause over Agent, Proposal and Commitment ("an agent approves a proposal", rationale as quoted text). Gains: complete matching, connectives refused (removes all 14 swallow cases), a typed reference to which proposal. Losses: first-person free prose, unquoted rationale, inflection tolerance unless content-word lemma matching is kept.

## Code

- platform template-registry/src/test/java/io/casehub/template/registry/nlp/experiment1015n/
- platform template-registry-llm/src/test/java/io/casehub/template/registry/llm/experiment1015n/
