# Decisions consistency log — decisions.md, 2026-11-30

Edit to make every decision in `decisions.md` state the current position on its own. Ground truth, in order: `research-report.md`, rounds 11 → 1, the sub-project 1 spec, `evidence-inventory.md` §7. Before: 469 lines, 76,597 bytes. After: 466 lines, about 76,500 bytes. No decision numbers changed; one title changed (D11).

## Conventions applied

- **Status:** `captured`, or `provisional (<what is untested>)` when the Choice contains a rule or mechanism the sources say is not built, not run or not re-attacked. Mixed statuses ("captured for X; provisional for Y", "captured (triggers provisional)", "captured (to be revisited …)") were replaced.
- **Evidence** lines now name their class: unseen/adversarial, in-sample, code reading, argument. "Confirmed by experiment" on hand-written DRL or experimenter-written corpora became "in-sample"; DRL probes say "tests log observations rather than assert" (factcheck #26).
- **Depends on** lists only decisions a choice builds on, with no cycles; later decisions that refine an earlier one are referenced in its text but not listed. Cycles removed: D10↔D11, D25↔D26, D21/D22→D26→D25→D24→D22, D4↔D20, D5↔D7, D7↔D22/D26.
- "Amended by", "Not settled", "Revision after round 8", "Scope after round 9", "Scope for now", "Number and agreement (round 5)", "Rules of construction added after round 9" and "Default admission, decided after rounds 10 and 11" blocks were folded into Choice / Alternatives / Trade-offs / Evidence, with one `**Revised:**` line where a position was replaced (D2, D7, D11, D19).
- All **Sources** checked against the explorations folder; every file named exists.

## Per decision

| # | Changed | Why |
|---|---|---|
| D1 | Choice names the D23 pipeline and run-time matching by D24–D25; removed "Amended by". Evidence: 36 / 25 / 7 / 4 attributed to round 2 §A (X6); added round 3 reject-and-retry on the prototype checker (55 of 60); round 8 62% / 42% given with denominators (149 / 240, 100 / 240). | Contract had grown; citation mismatch X6. |
| D2 | "Only minor variations accepted" restricted to rules; run-time statements routed to D21, D22, D24, D25. Revised line. Evidence class in-sample. | Contradicted D20–D25. |
| D3 | Round 5 number/agreement block folded into Choice; loose agreement added as rejected alternative (11 wrong accepts, from round 5); acronyms and irregular plurals on real classes noted untested; round 5 added to Sources. | Non-standard block; report §4.3. |
| D4 | Tree normalisation moved from Evidence into Choice (spec §7 list); "accepted variants listed as patterns" replaced by D20 word classes and listed patterns; "which variants cover tense is undecided" removed (D20 settles it); real-matcher cost (237 steps) added beside prototype (455 calls, X7); round 4 and 8 added to Sources; evidence in-sample. | Literals and normalisation stated in later rounds only. |
| D5 | Depends on D3, D6 (was none); evidence in-sample. | Missing dependencies. |
| D6 | Nullability and relation direction added (spec §4, §9; round 9 probe); evidence shortened, descriptor not built. | Spec lists them as descriptor contents. |
| D7 | Choice now: same-line reference binds to the thing on that line; a definite with no antecedent resolves through the single model relation or is rejected; second unlettered `a <type>` rejected; pronouns and names within an item (D22). Context rule and "no pronouns" moved to Alternatives with measured reasons. Trade-offs: schema v2.1 already has `another`, `have the same`, `has no other`; "the only" and same-line reference open. Status provisional. | "Pronouns are not supported", "Not settled" and "Amended by" contradicted rounds 6, 9, 11. |
| D8 | "Scope for now" folded into Choice and Trade-offs; "the sentence in schema v1 must be changed" removed (schema v2.1 Firing section already states the rule). | Folding; stale action item. |
| D9 | Evidence: in-sample, observations not assertions. | Factcheck #26. |
| D10 | Depends on D11 dropped (cycle); rationale cites D22 (model change); round 6 evidence added. | Cycle; report §4.6. |
| D11 | Title changed from "automatic by default" to "automatic only for exact-statement entries". Choice is the round 10/11 position; automatic variation admission and "variations as main coverage" moved to Alternatives with round 8 numbers; "Revision after round 8" and "Default admission" blocks removed; "10 of about 45 pre-seeded families" → "10 seed families" (X14). | Title and Choice stated the withdrawn default. |
| D12 | "Variation-admission sub-project" → sub-project 3 (#1022); stored items generalised to admitted entries (D11); status plain `captured`. | Sub-project renamed in D19. |
| D13–D16 | Evidence classes only (in-sample). | Consistency. |
| D17 | Correlation: schema v2.1 `for the same <property>` replaces "schema v1 assumes one account"; status names what is untested. | Schema v2.1 superseded v1 here. |
| D18 | Choice states the MVEL filter target, the two engine corrections, what has no filter form, and the proposed modules; JQ added as rejected target (0 of 129); Evidence updated with the round 9 probe and its limits; Depends on D6. | X15: "not exercised" was stale. |
| D19 | Sub-project list with #1020–#1024; sub-project 3 broadened (Revised line); conditional "if the round 9 probe shows it works" removed (spec includes it). | "Revision after round 8" block. |
| D20 | 1,383-check figure attributed to the morphology fixes, not three-class matching (factcheck #17); pre-pass equivalences referenced. | Misattribution. |
| D21 | Verified by D26 stated in Choice; status format. | Task item. |
| D22 | Verified by D26; step cap in Choice; "names after a comparator not handled" → handled by pre-pass L1FIX (round 9); discarding ambiguous readings added as alternative (round 6); round 9 adversarial findings added. | Stale trade-off. |
| D23 | Model-miss figures given as counts (7, 7, 2 of 55); Depends on D13, D14; status provisional (triggers not run). | Status format. |
| D24 | Construction rules folded into Choice; the restricted context rule replaced by D7/D26 no-antecedent resolution; "Scope after round 9" folded; schema tier stated as not established as fit; round 11 set added (104/126, 101/126); outdated "45% / 60%" trade-off replaced by unseen figures; 92% shown with 91% (X5). | Context-rule rule withdrawn in round 11; research report §8.6. |
| D25 | Tier fitness stated per tier; flexible-tier conditions point to D26 and Open items; Depends on D26 dropped (cycle); "fewer parts" marked as argument; status provisional. | Report §7.3, §8.6. |
| D26 | Status provisional; "only removes accepts" restricted (construction rules can add readings; FIX 2.3 added 1); context rule added as alternative; implementation-report added to Sources. | Report §4.10, §8.4; factcheck #25, #47. |
| Constraints | "No model at run time" reconciled with run-time statement matching and the miss path; "Surface style" restricted to rules; "Reuse" narrowed by round 4. | Task items; report §2. |
| Governing principles | Mechanical application: "not a convenience" replaced by the means and its measured limits (80–92% SCHEMA; 40–60% / 20% FREE); rise over time marked unmeasured. No ambiguity: "if and only if" → "only if", necessary and not sufficient stated with D26. Models at authoring time: "risks to measure" replaced by round 7 measurements. | Task items. |
| Open items | Removed as decided or done: default admission (D11); subscription-engine findings (filed as #1025, per work notes); date-to-date comparison, filtered and windowed aggregates, selection, `another`, same/different and change (schema v2.1 and spec §6); perfect tense read as a state (round 11 construction rule rejects `has` + participle). Added: schema changes pending (`between` inclusive, name typing, fact form, same-line reference); further admission checks; open naming and coordination residue. Drools defects marked "recorded in #1021". | Task item. |

## Where the sources disagree or do not settle the position

1. **Model call on a run-time miss.** Constraints say "no model at run time"; D24, D25 and report §7.3 have a model normalise a missed statement once. The sources do not say whether that call happens on the run-time path or is deferred. Worded as "on a run-time miss, produce an addition under D11"; not resolved.
2. **Learned variations in rule namespaces.** D11 keeps variations for one-clause synonymy; D4 and spec §4 say variation seeding and the adaptive registry must not run on rule namespaces. Whether reviewed variations may apply to rules is not stated. D2 and D4 now name only D20, listed patterns and lexicon synonyms for rules.
3. **`not all of:`** is in D2, D17 and report §4.1, but not in schema v2.1's group list; schema v2.1 also has `When any of the following hold:`, which D2 does not list. Left as written.
4. **Scope of hidden introductions.** D7 lists `any of:`, `none of:`, `exactly one of:`; schema v2.1 adds `at least N of:` and `not:`, and makes each item of such a group separate. Left as in D7.
5. **Status of by-argument decisions.** D10, D11 (exact-statement default), D12 and D13 (expected cases) rest on argument but are marked `captured`; only decisions whose Choice contains an unbuilt or unattacked rule are `provisional`. A stricter reading would make them provisional.
6. **Storage of exact-statement entries and aliases.** D12 covers admitted entries generically; no source says where entries and aliases are stored or at what tenant scope.
7. **Counts that differ between files:** round 8 equivalent-meaning rows 62 vs 63 (X1; both stated in D4); context-rule wrong accepts 20 vs 18 (X2; 20 kept, 2 are near-misses); round 9 baseline 82 / 34 vs 77 / 36 (X4; primary file used); D24 92% with variations vs 91% without (X5; both stated); attack rates 27% / 24% vs 27.5% / 24.4% (rounded figures used).
8. **Name typing and perfect tense** were built only in round 11 experiment code (FIX); they are recorded as schema changes pending and as D26 construction rules, not as implemented.
9. **`between` inclusive** is fixed by the approved spec (§6) but absent from schema v2.1; recorded as a pending schema change.

## Resolutions applied in the final consistency pass

1. Settled in Constraints, D11, D24, D25 and report §2, §7.3: no model takes part in executing compiled output or decides a statement's meaning at match time; a statement no tier matches is unmatched for that occurrence; normalisation is a separate step whose exact-statement entry applies to later occurrences. Whether a consumer may wait for it is listed in Open items as a decision needed.
2. Settled in D2, D11 and report §8.6: learned material applies to run-time statement namespaces only; rejected rules are rewritten by the author model and nothing is learned from them.
3. and 4. D2, D7 and report §4.1 now list the groups and scoping exactly as schema v2.1 does; `not all of:` is a sequence-only keyword of D17 (provisional).
5. D10, D12, D13 (expected cases) say "by argument only; not exercised"; D11's exact-statement default rests on round 7 normalisation results and argument, not attacked.
6. Added to Open items (storage, tenant and model-version scope, model change).
7. Primary-source figures used; the others are named once in `evidence-inventory.md` §7.
8. and 9. Unchanged (pending schema changes).
