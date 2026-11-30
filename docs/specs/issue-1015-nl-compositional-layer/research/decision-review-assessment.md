# Assessment of the automated decision review

> **Later rounds.** Historical. Decision numbers are those of the reviewed log: its D4, D7, D8, D9, D10, D11, D12, D14, D15, D16, D17, D18, D19 are the current D10, D11, D19, D4, D6, D17, D7, D18, D13, D12, D8, D16, D15.
> The lighter alternatives it proposes for variations ("variants as listed patterns") and tense ("surface form with listed variants") were overtaken by word classes (D20) and by automatic admission of exact-statement entries only (D11).

The standard decision review (3 rounds; 37 issues: 27 verified, 2 accepted, 8 answered by the implementor but never checked by the reviewer) rewrote decisions.md from 11 decisions (about 150 lines) to 19 (638 lines). The log cites only round 1 experiments; round 2 results post-date it. Review workspace: /Users/mdproctor/reviews/casehub-slots/issue-1015-nl-compositional-layer-decision-20261129-181942/

Status of the revised log: D12–D19 and the revisions to D1–D11 are proposals until confirmed.

## Corrections worth keeping (forced by code or experiments)

- D9: the existing best-match matcher is not reused as is; a complete-match query with split enumeration, uniqueness counted after typing. Confirmed by experiments 1 and round 2 B.
- D10: premise corrected against the code; accessors derived per consumer context; units, identity and wire names recorded.
- D12: reference and binding rules (a / the, capital-letter labels, block scope). Matches round 2 findings.
- D13: forward-rule keyword set. Missing the nodes round 2 found necessary (distinct-count, quantified possession, entity equality, date-to-date distance).
- D17: fires once per tuple of referents mentioned in actions. Confirmed by round 2 C.2.
- D14: repository placement forced by dependency rules.

## Added scope and machinery (not requested)

| Decision | What was added | Lighter alternative |
|---|---|---|
| D7 | Default reversed: automatic admission is now a rejected alternative. Three admission classes, mutant-kill gate, re-parse of every stored rule per admission, K=3 confirmation counters, withdrawal, durable persistence. No experimental basis (variation-safety experiment not run). | Variants as listed patterns; everything else rejected or queued under the governed strategy; revisit after the experiment. |
| D16 | Grammar store and rule store, each SPI + in-memory + JPA + Spring, per-tenant overlays, durable versions. | In-memory plus existing export; consumers hold compiled output; persistence deferred. |
| D4 | Seven lifecycle states, path manifests, load checks in consumers, drift check. | active / rejected / suspended, fail-closed load. |
| D15 | A reference evaluator: second implementation of the semantics. | Run cases against compiled artefacts; golden corpus as the compiler check. (An evaluator is needed anyway for boundary examples — one evaluator, not a second.) |
| D19 | RuleIntent record, DetectionResult and SituationEvent API change. | Actions channel in the ganglion folded into evidence, about 25 lines (round 2 C.5). |
| D18 | Epoch-millisecond comparisons everywhere, never temporal operators; new jq function; engine fixes. | Window form by session mode and temporal operators for sequences and timeouts (round 2 C.4). |
| D8 | Golden corpus across all five pieces before any spec; playbook mapping table. | Per-piece, experiment-led. |
| D1 | Reverses the epic thesis: humans may edit directly. | Keep model-authored as the design centre. |
| D11 | "Working approximation" removed; selection defaults stored in trees. | Keep provisional. |

## Conflicts with round 2 experiments

- Time windows: D18 forbids temporal operators; the experiments found only the inline sliding-window form defective, and timeouts need temporal operators in a long-lived session.
- Any-of: D17 lists the De Morgan form as unconfirmed; `exists ( b1 or b2 )` and the De Morgan form were both observed working.
- Tense: D9 compares content words by lemma; experiments recommend surface form with listed variants.
- Mutation set: D7 leads with operator-flip, which the experiments dropped.
- Not carried in: shape partitioning by subject type; defined-term vs enum-value lint; distinctness and symmetry for labelled entities; pre-tokenised literals; diagnostics design.

## Internal contradictions

- D18 reference time is the triggering event's time, but absence-ending sequences (D11) fire at a deadline with no triggering event.
- D18 says consumers stay unchanged; D4 and D14 require manifest checks in consumers.
- D3 allows model-proposed synonyms at registration; D7's default rejects operator synonyms.
- D6 still lists lemma matching as tolerance; D9 turns the existing tiers off while the Constraints section still says to reuse them.
- D13 requires `then:`; D19 rejects `then:` for subscriptions.

## Wording to neutralise

First-person and process narration ("I did not rely on …", "We own …", "awaits explicit confirmation by the owner", "raised in decision review R2-02") should become neutral status; review history belongs in the tracker.
