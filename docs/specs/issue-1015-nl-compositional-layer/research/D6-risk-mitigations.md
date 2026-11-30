# D6 risk mitigations — can the three warnings be addressed?

> **Later rounds.** "D4" here (typed tree as stored form) is the current D10.
> Distinguishing examples were produced without a constraint solver, by bounded enumeration of mutants (round 1 experiment 4, round 2 §D, D14).

Status: subagent research (web and academic sources). Evidence grades: (a) measured in a controlled study, (b) reported in practice, (c) plausible by argument only. Read depth per source is listed at the end; several are snippets only.

## Corrections to D6-exploration.md

- Herzig & Berant 2019 measures training-distribution mismatch for parsers, not readability. It says canonical utterances are understandable but do not sound natural. No measurement of stiffness growing with depth was found.
- Catala study: 18 law graduate students with no programming experience, not practising lawyers. Of the 7 who said they could certify the code in the second round, 2 spotted a ⩽ replaced by ⩾. The authors state it lacks the rigour of a scientific user study.
- Gherkin: the 2026 preprint (347 repositories, 1.1 million steps) reports 80.2% of steps are exact duplicates, but does not resolve steps to definitions, so it does not measure identical text bound to different definitions or drift, and states it has no causal evidence of harm. Binamungu et al. 2018 (75 survey responses) lists duplication among eight challenges and concludes most respondents find it manageable.

## Risk 1 — canonical sentences go stiff with depth

Verdict: largely mitigable; the cited paper does not show a readability problem.

| Mitigation | Evidence | Cost | Residual |
|---|---|---|---|
| Depth in the outline, flat clauses | (a) old, indirect: Vessey & Weber 1986; Kiper et al. 1997; centre-embedding hurts recall in contract text | None — already the design | Wide any/all nests still hard; offer a table view |
| Controlled language rather than formal notation | (a) one study: Kuhn, N=64, ACE vs Manchester OWL syntax | None | Shows CNL beats formal syntax, not that it matches prose |
| Deterministic rendering polish from the tree (aggregation of shared subjects, referring expressions, grouping) | (b) SWAT ontology verbaliser | Moderate | Faithful by construction |
| LLM fluent rendering with round-trip check | (a) catches many errors and (a) misses some: Amrollahi et al. 2026 call it necessary but not sufficient; Clover's NL judge skews towards acceptance; FormalRx reports low recall | Moderate | Parse-back is itself a model with shared blind spots. Non-authoritative convenience only; canonical outline always visible |

## Risk 2 — readable is not the same as checked

Verdict: largely mitigable, with an inherent limit — no check recovers intent never stated in a second form. Design goal: the reader judges cases, not operators.

| Mitigation | Evidence | Cost | Residual |
|---|---|---|---|
| Distinguishing examples the reader accepts or rejects: mutate each comparison (operator, threshold ±1 unit, and/or swap, dropped conjunct), solve for facts where original and mutant differ, show as fires / does not fire | (a) strongest found: Prasad et al. ECOOP 2026, accuracy 22–40% rising to 60–72% on small tasks | Moderate — small constraint solver over the data model | Reader can misjudge an example; tasks studied were textbook-sized |
| Negative and near-miss cases, few and curated | (a) preliminary: Dyer et al. OOPSLA 2022; more instances did not reliably help | Low | Example overload |
| Independent intent cross-check: author emits expected fire / no-fire cases separately; run through the compiled rule | (a) by analogy: Clover rejected all 240 adversarial incorrect instances | Low | Correlated errors when one model writes both; consider a different model as checker |
| Anomaly checks on the logical form (gaps, overlaps, subsumption, contradiction) | (b) Calvanese et al., DMN tables | Moderate | Catches a flipped operator only when it creates a gap or overlap; misses cross-chain anomalies |
| Interactive simulation | (b) FRET case studies | Moderate | No controlled study found |
| Mutation analysis on rules specifically | (c) | — | Nothing found measuring it on business rules |

## Risk 3 — inner phrases proliferate and drift

Verdict: largely mitigable for nouns and properties. Action phrases and overrides are an inherent limit: treat as a small governed vocabulary.

Deriving the lexicon moves and shrinks the problem rather than removing it. IBM ODM already derives default verbalisations by camel-case splitting; its pain sits in customisation and in rules stored as text, where a verbalisation change needs a refactoring pass.

| Mitigation | Evidence | Cost | Residual |
|---|---|---|---|
| Typed tree as stored form (D4) | (c), strong by contrast with ODM | None | Removes rename-breaks-rules by construction |
| Derived lexicon, overrides as a small audited list | (b) ODM, ontology verbalisers | Low | Poor member names; override growth; abbreviation expansion about 59–62% accurate |
| Duplicate and subsumption detection on the tree, not the text | (b) decision tables; text paraphrase detectors scored F1 0.63–0.82 | Moderate — extend collision detection | — |
| Naming lint on the data model at registration | (c) | Low | — |
| Usage report for unreferenced phrases and overrides | (b) unmet ODM user request | Low | — |

## Additional risks surfaced

- Correlated self-checking: every model-in-the-loop check shares failure modes with the model author.
- Readers who do not read: accept/reject on examples forces engagement where a readable rule does not.
- Example overload: cap examples, prioritise boundaries.
- Cross-rule anomalies: per-rule checks miss conflicts arising across forward and backward chaining.

## Design consequences

- Fluent rendering: deterministic from the tree first; LLM paraphrase optional and never authoritative.
- A rule is presented as outline plus a few boundary examples, generated by mutation.
- The author supplies expected cases alongside the rule; mismatch is a rejection.
- Collision detection operates on trees (equality and subsumption).
- Action phrases and overrides are a reviewed vocabulary with a usage report.

## Sources (read depth)

- https://arxiv.org/abs/1908.09940 — Herzig & Berant; body via fetch summary
- https://arxiv.org/pdf/2103.03198 — Catala; section 6.1 read directly
- https://lepebina.github.io/maintaining.pdf — Binamungu et al. 2018; read directly
- https://arxiv.org/html/2604.20462 — Gherkin step duplication; full text via summary
- https://arxiv.org/html/2604.25031 — Amrollahi et al., roundtrip verification; via summary
- https://arxiv.org/html/2310.17807v3 — Clover; via summary
- https://arxiv.org/pdf/2607.04655 — FormalRx; related-work passage only
- https://drops.dagstuhl.de/storage/00lipics/lipics-vol372-ecoop2026/html/LIPIcs.ECOOP.2026.22/LIPIcs.ECOOP.2026.22.html — Prasad et al.; partial, via summary
- https://tnelson.github.io/publications/dnfk-cogprin-oopsla22.pdf — Dyer et al.; abstract and results preview
- https://arxiv.org/pdf/2104.08768 — Shin et al.; search summary only
- https://arxiv.org/pdf/2010.04806 — AutoQA; search summary only
- https://aisel.aisnet.org/icis1985/7 — Vessey & Weber; search summary only
- https://arxiv.org/pdf/0907.1251 — Kuhn, CNL evaluation; snippet only
- https://preview.aclanthology.org/fix_video/W11-2821.pdf — SWAT; snippet only
- https://aclanthology.org/C10-2116/ — Power & Third; abstract only
- https://arxiv.org/pdf/1603.07466.pdf — Calvanese et al.; search summary only
- https://www.ibm.com/docs/SSQP76_9.5.0/com.ibm.odm.dserver.rules.designer.author/authoring_topics/tsk_refactor_bus_rules.html — ODM refactoring; snippet
- Kiper et al. 1997, contract-recall experiment, Vanthienen report, FRET studies, abbreviation-expansion accuracy, ODM community reports — snippets only; URLs not confirmed

Not retrieved: MacLennan "ReadLaw" experiment (normalised vs prose law); UK "Loophole" 2014 drafting study. Both bear directly on outline versus prose.
