# D6 exploration — hybrid: structural outer layer, natural-language inner layer

> **Later rounds.** Three summaries here are corrected in `D6-risk-mitigations.md` (Corrections): Herzig & Berant 2019 measures distribution mismatch, not readability or stiffness with depth; the Catala participants were 18 law graduate students, not practising lawyers; the Gherkin preprint does not measure identical step text bound to different definitions, or drift.

Status: research notes from web search summaries. Primary documents were not read in full; figures should be checked against the papers before being quoted in a spec.

## Question

Can recursion and composition be carried by explicit structure, leaving natural-language handling to flat clauses, so that no new grammar engine is needed — and is there prior art for each layer?

## Findings

| Source | What it shows | Bearing on the design |
|---|---|---|
| IBM ODM rule language docs | Fixed outer order: definitions, if, then, else. Condition groups introduced by an "any of the following" style term. | The structural outer layer is established practice. The part to replace is the inner vocabulary, not the outer shape. |
| Wang, Berant, Liang 2015, "Building a Semantic Parser Overnight" | Domain-general grammar plus a seed lexicon with one canonical phrase per predicate; grammar × lexicon generates canonical utterances paired with logical forms. Lexicon reported as about 30 minutes of hand work per domain. | Direct precedent for D3 (general grammar, per-model words). Their lexicon is hand-written; ours is derived from names with optional overrides. |
| Herzig, Berant 2019, "Don't paraphrase, detect!" | Grammar-generated canonical utterances differ in distribution from what real users write. | Canonical forms get stiff as depth grows. Supports carrying depth in an outline rather than in one sentence. Less relevant on the input side because the author is a model writing to the canonical form. |
| Shin et al. 2021, "Constrained Language Models Yield Few-Shot Semantic Parsers" | A language model paraphrases free input into a controlled sublanguage; a synchronous grammar maps canonical utterances to meaning; decoding is constrained to the grammar. | The language model is the tolerant layer; the deterministic part only handles canonical text. No statistical parser of our own is needed. |
| NASA FRET / FRETish | Requirements as fixed fields (scope, condition, component, timing, response) with restricted content, compiled to temporal logic; the tool explains each requirement's exact meaning back in language and diagrams. | Precedent for structural slots with timing options (relevant to sequencing) and for explaining meaning back to the reader. |
| Catala (Merigoux et al. 2021) | Code mirrors statute structure for review by lawyers. In a small informal study, 2 of the 7 lawyers who said they could certify the code spotted a planted comparison-operator bug. | Readable is not the same as verified. Prose review alone misses operator-level errors; pair prose with generated concrete examples. |
| Binamungu et al. survey; Mughal et al. 2026 (cukereuse) | Gherkin has the same shape (structural keywords outside, matched step text inside). Suite size is the reported maintenance problem; one corpus study reports very high duplication of step text; identical step text bound to different definitions drifts undetected. | Hand-authored inner phrases proliferate and drift. Supports deriving vocabulary and rejecting collisions at registration. |
| PlanCompiler, Agentic Compilation (2026 preprints) | Model emits a typed plan once; deterministic validation and compilation; no model at run time. | Matches the compile-once, execute-mechanically goal. |
| Kuhn 2014, CNL survey | Classification scheme for controlled languages (precision, expressiveness, naturalness, simplicity). | Useful vocabulary for stating the target; no direct design consequence. |

No paper was found describing this exact combination (outline structure, derived-lexicon clauses, model-authored, deterministic compilation to rules).

## Sources

- https://www.ibm.com/docs/SSYHZ8_22.0.1/com.ibm.dba.aid/language_reference_topics/ref_understand_rule_struct.html
- https://www.ibm.com/docs/en/SSQP76_8.9.1/com.ibm.odm.itoa.develop/topics/con_write_cond_combination.html
- https://aclanthology.org/P15-1129 (Overnight)
- https://arxiv.org/pdf/1908.09940 (Don't paraphrase, detect!)
- https://arxiv.org/abs/2104.08768 (Constrained Language Models Yield Few-Shot Semantic Parsers)
- https://ntrs.nasa.gov/api/citations/20220007610/downloads/NFM22Tutorialv5.pdf (FRET)
- https://arxiv.org/pdf/2103.03198 (Catala)
- https://arxiv.org/abs/2604.20462 (cukereuse)
- https://scg.unibe.ch/assets/archive/papers/Patk22b.pdf (BDD duplication)
- https://arxiv.org/html/2604.13092 (PlanCompiler)
- https://arxiv.org/pdf/2604.09718 (Agentic Compilation)
- https://aclanthology.org/J14-1005/ (Kuhn survey)
