# Issue drafts — filed 2026-11-29

> **Later rounds.** Historical: the text of two issues as filed (casehubio/platform#1018, casehubio/qhorus#549).
> Later rounds found complete matching and critical-word guards necessary and not sufficient: every wrong accept in rounds 8–11 was a unique reading, which needs independent checks on the result (D26; `research-report.md` §8).

- Draft 1 filed as casehubio/platform#1018
- Draft 2 filed as casehubio/qhorus#549

## Draft 1 — casehubio/platform

**Title:** Template matcher: complete-match mode and critical-word guards for governance and rule namespaces

### Context

Work on the natural-language rule layer (#1015) probed the structural template matcher with adversarial input. The same probe was run against the two `protocol:review` templates documented for the qhorus normative layer (`vote`: `I ${decision} this ${subject}[ because ${rationale}]`; `escalate`: `Escalating to ${target}[ due to ${reason}]`). Of 100 sentences, 17 matched wrongly, 14 of them at score 1.0:

- A trailing free-text slot swallows conditions, retractions and contradictions: `I approve this design only if the tests pass` → vote / approve, subject "design only if the tests pass"; `I approve this design, actually no I reject this design` → approve; `Escalating to the security team is not needed` → escalate.
- Truncated input matches with a required slot absent: `I approve this` → approve (0.75); `Escalating to` → escalate (0.667).
- The score cannot separate these from correct matches.
- With a fake adaptive fallback: an out-of-enum value was returned as a match (0.9), and a negated sentence classified as approval auto-registered a pattern that then matched other negated sentences at 1.0 with no fallback call.

Negation or a modal before the verb, questions, and reported speech were rejected correctly. A namespace of six accept / decline style templates written in the same style produced 22 wrong matches in 65 sentences (`I accept nothing` → accept at 1.0).

Related findings from the rule-layer experiments: lemma matching on every literal accepts malformed operators ("is great than") and erases tense; the lemmatiser mis-lemmatises about a third of inflected verb forms in at least one context; the keyword filter and trie can drop the correct pattern when it does.

Evidence: docs/specs/issue-1015-nl-compositional-layer/research/normative-layer-probe.md, experiments-round2.md §B, experiments-round4.md, experiments-round5.md.

### Scope

Additive changes to template-registry-api, template-registry-nlp-svo, template-registry and template-registry-llm. Existing matching behaviour stays the default.

1. A completeness indication on a match: all required slots filled and all tokens consumed. Exposed on `TemplateMatch.Matched` and by the playbook `match` step.
2. A guard list of polarity, modality and condition words (not, never, no, nothing, nobody, unless, only if, if, but, actually, will, might, would) that may not be captured into, or skipped by, a slot unless the template opts in.
3. Complete-match mode, opt-in per namespace: every alignment of a pattern that consumes all tokens; no score; a match is refused when the last slot runs past a clause boundary. (An exploratory implementation exists on the #1015 branch: `StructuralMatcher.matchAllComplete`, `MatchingStrategy.matchAllComplete`.)
4. Critical-word matching on surface form with closed equivalence sets (contractions, "greater than" = "more than" = "over", "no fewer than" = "at least"); content verbs matched against a generated closed set of forms rather than lemmas.
5. Adaptive tier: enforce variable constraints on model-extracted fields; no automatic registration of variations in namespaces marked as governance or rule namespaces.

### Acceptance criteria

- The 100-sentence normative probe set passes with zero wrong matches in complete-match mode with guards on, and the nine control sentences still match.
- The known nonsense list from experiments-round5.md stays rejected; the 27 natural paraphrases are accepted.
- All existing template-registry tests pass unchanged with the new modes off.
- A match returned by the adaptive tier never carries a value outside its variable constraint.
- Contributor guide updated for the new mode and guards.

### Out of scope

The rule language itself (#1015). Changes to qhorus.

---

## Draft 2 — casehubio/qhorus

**Title:** Normative layer: adopt template matching only in complete-match mode; findings from adversarial probe of `protocol:review` templates

### Context

The normative layer's run-time logic is a typed state machine over declared message types; sentence-level template matching is documented (docs/normative-layer.md scenario 3, docs/agent-mesh-framework.md part 11) and exercised in `TemplateMatchIntegrationTest`, and is the next thing to be adopted. A probe of the two documented templates through the platform registry found that 17 of 100 adversarial sentences match wrongly, 14 at score 1.0 — conditional approvals ("only if …", "unless …"), retractions ("actually no I reject …") and truncated sentences all match as plain votes or escalations, because the trailing free-text slot captures whatever follows. Examples and the full table are in the platform research record (casehubio/platform docs/specs/issue-1015-nl-compositional-layer/research/normative-layer-probe.md).

A match's namespace, template name, fields and score are copied into the message ledger entry; nothing downstream confirms or re-validates a match. A wrong match is therefore a wrong structured record in an append-only ledger, and any tally built on extracted fields would count conditional and retracted votes as approvals.

### Scope

1. Adopt sentence matching for governance namespaces only with the platform's complete-match mode and critical-word guards (platform issue: draft 1).
2. Record match completeness alongside the template fields in the ledger entry; treat an incomplete match as unmatched for any state-changing or tallying use.
3. Bind the sentence's speaker to the message sender, and the thing voted on to a correlation id, rather than relying on free-text `this ${subject}`.
4. Decide how conditions are represented ("approve if …"): rejected with a diagnostic, or a distinct conditional act — never a plain approval.
5. Before adding accept / decline / commit / delegate / complete templates, run the adversarial probe set against them (negation, modality, conditions, trailing contradiction, truncation, reported speech, look-alike words).
6. Do not enable the adaptive (model fallback) registry for governance namespaces until constraint enforcement and registration controls exist.

### Acceptance criteria

- The probe set for every governance template yields zero wrong matches.
- A conditional or retracted vote is never recorded as a plain approval.
- Ledger entries carry match completeness.
- Vote tallying, when built, counts only complete matches from the bound sender for the correlated proposal.

### Out of scope

Changes to the commitment state machine. Expressing normative statements in the #1015 rule language (a possible later consumer of typed clause shapes).
