# Fact-check log — research-report.md (casehubio/platform#1015)

Each figure, citation, worked example and claim of strength in `research-report.md` was checked against the source files listed in the report's §13.3, the spec, and `exp3/round11/implementation-report.md`, `exp3/validation/judgement.md`, `exp3/runtime/runs/judgement-run1.md` and `exp3/prepass/implementation-report.md`. Paths are relative to `wksp/specs/issue-1015-nl-compositional-layer/`.

## Corrections

| # | Section | Report said | Source says | Source file |
|---|---|---|---|---|
| 1 | Opening | "This report records … Every number carries its denominator" | (style: sentence describing the report itself) | — |
| 2 | §1 row 3 | Evidence class "in-sample, hand-built events" | 21 tests on a small hand-made model; MVEL result holds only for events with non-null top-level values; one model | experiments-round1.md; experiments-round9-expression.md |
| 3 | §1 row 4 | 92% and 80% presented as one mechanism | 92% = round 9 stages plus variations (91% without); 80% = full round 11 stack (c); round 9 stages alone 104 of 126 (83%) on the round 11 set | experiments-round9.md; experiments-round11.md |
| 4 | §1 row 6 | "fresh statements 16 of 294 → 5 of 276 … blind attack set 10 of 41" | Fresh set is 420 statements (360 a/b + 60 near-misses); only 3 of the 11 wrong-accept removals were by design, 8 through the `in` gap; attack set 14 of 51 → 10 of 41; FIX 2.3 added 1 wrong accept (N148) | exp3/round11/eval/judgement-r11.md §1–3; decisions.md D26 |
| 5 | §1 | "What is proven" list stated without evidence class | Each item is in-sample, one run, constructed set, prototype matcher or one model | rounds 1–7 |
| 6 | §1 | Not-established list omitted the schema tier | Pre-pass produced 7 new wrong accepts under attack; construction rules not re-attacked | experiments-round9.md; decisions.md D24 |
| 7 | §3.1 | IBM ODM docs "read in full or partially" | E1 (rule structure, condition combination) is from web search summaries; ADS reference pages and "how business rules work" read in full | evidence-inventory.md §1.1 |
| 8 | §3.3 Catala | "planted operator bug was spotted by 2 of 7 participants" | 18 law graduate students; of the 7 who said they could certify the code in the second round, 2 spotted ⩽ replaced by ⩾ | D6-risk-mitigations.md, Corrections |
| 9 | §3.3 Catala | Quoted "lacks the rigour of a scientific user study" as the paper's statement | D6-risk-mitigations.md paraphrases: "The authors state it lacks the rigour of a scientific user study" | D6-risk-mitigations.md |
| 10 | §3.3 Mughal | Correction text partly unattributed; no read depth | "full text via summary"; does not resolve steps to definitions, so does not measure drift; states it has no causal evidence of harm | D6-risk-mitigations.md; evidence-inventory.md E49 |
| 11 | §3.3 Binamungu | Quote "most respondents find manageable" | "most respondents find it manageable" (paraphrase, now unquoted) | D6-risk-mitigations.md |
| 12 | §3.3 | Vessey & Weber 1986 "cited by name only" | Has a URL; "search summary only" | evidence-inventory.md E56 |
| 13 | §3.4 | "almost all join, and over a third are temporal" | 129 of 150 any join; 56 of 150 temporal or sequence (figures substituted for the characterisation) | evidence-inventory.md §1.6 |
| 14 | §4.1 | Result without evidence class | Small hand-made model, in-sample | experiments-round1.md |
| 15 | §4.1 | "the rule acts once per customer"; "Rejection: a negated combination …" | Schema: "the customer is acted on"; the negation text is a schema rule ("Never move the introduction out …"), not a recorded rejection | exp3/schema-v2.1.md |
| 16 | §4.2 | "All in-sample" | Also: corpora and expectations written by the experimenting agent | experiments-round1.md; experiments-round2.md |
| 17 | §4.4 | "no clause with more than one tree in 1,383 checks" attributed to three-class matching | 1,383 clause checks belong to round 5 §A/B (morphology fixes); three-class table reports ambiguity 0 and 3 of 3 non-paraphrases rejected; one of the 6 wrong accepts ("a login failed") accepted by design | experiments-round5.md §A/B, §C |
| 18 | §4.5 | "the guarded form has not been re-run (round 5 §D)" | Stated in D21: "not been re-run on its own" | decisions.md D21 |
| 19 | §4.5 | "Probes and expectations written by the experimenter" (round 6) | Round 6 states "expectations written first"; authorship not stated | experiments-round6.md |
| 20 | §4.7 | Shared blind spot presented without caveat | Judge: "Key stands, weakly … If R2 is discounted there is no correlated blind spot at all" | exp3/validation/judgement.md |
| 21 | §4.8 | W6-B01-b "rejected although the same lines joined as outline lines were accepted" | It is listed as a SEPARATOR example; the key items with ` \| ` lines were accepted, writers' `. `-separated versions rejected, because the compound path did not rewrite `the <property> of the <type>` | exp3/runtime/runs/miss-analysis.md |
| 22 | §4.8 | REF rewrites to `<Name>'s P` | Source gives only REF (`the P of <Name>`) | experiments-round9.md |
| 23 | §4.8 | "the people model gives two readings (person or pet)" | "two readings in the model"; which two not stated (P09 has no unambiguous form by design); ×8 are statements about Anna | exp3/runtime/runs/miss-analysis.md |
| 24 | §4.9 | Rule 2.1 "removed it" | Removal is in-sample: rules written after reading the judged accepts | exp3/round11/implementation-report.md |
| 25 | §4.10 | "all 6 such accepts were wrong"; "the checks only turn accepts into rejects" | "all wrong on reading" by the implementer ("my reading, not an independent judge's"); only CONS and the FIX tree checks are reject-only; FIX in ASM and the naming forms add readings (14 right gained; N148 wrong added) | exp3/round11/implementation-report.md; judgement-r11.md §3 |
| 26 | §5.1 | "compile forms were confirmed" | "Tests log observations rather than assert"; "specified, not implemented" | experiments-round2.md §C |
| 27 | §5.1 | Reproducer omitted `package` and `declare Ping` | Full reproducer | experiments-round2.md §C |
| 28 | §5.2 | "In-sample" | One model, hand-built events, one run (fixtures written before running) | experiments-round9-expression.md |
| 29 | §6.7 | Policy "any flag from all three 1 / 18" | "All three" = accept as clear only when all three say clear; denominator 80 clear items | experiments-round7.md |
| 30 | §6.8 | Reachable rate "45% → 92% → 95%" | Cumulative chain 45 → 58 → 61 → 69 → 73 → 78 → 92 → 95; steps named | experiments-round8.md |
| 31 | §6.11 | "17 wrong, 14 at score 1.0" | 17 of 100 sentences; 14 of the 17 | normative-layer-probe.md |
| 32 | §7.1 | "pre-pass … 80% on the harder round 11 set"; heading "What converges" | Round 9 stages 104 of 126 (83%); 80% is the full stack (c); row added; heading changed to "What generalised" | experiments-round11.md |
| 33 | §7.3 | Entries-alone ceiling stated as measurement only | Oracle entries written after the misses: an upper bound for these statements, not an estimate for unseen ones | exp3/assembler/eval/miss-analysis-r10.md |
| 34 | §7.3 | "the round 11 naming forms addressed it" | In-sample (261 → 317 of 480) | experiments-round11.md |
| 35 | §8.2 | Round 11 fresh row population unstated | 420 statements including 60 near-misses (Y3-R06-n among the 5 wrong) | judgement-r11.md §1 |
| 36 | §8.2 | "forced member past a type word 2" | N146 name re-typed past a type word; N163 forced member on a bare adjective | judgement-r11.md §2 |
| 37 | §8.3 | Admission checks catch "malformed proposals (5 of 33 refused)"; "10 seed variations admitted" | 5 refused for critical-word mismatch, origin not accepted, slot type; round 8 says "10 seed families" | experiments-round8.md |
| 38 | §8.3 | FIX "on fresh attacks removed 5 wrong and 3 ambiguous" | Of the 5 wrong removed under attack, FIX removed 3 (N084, N142, N159), CONS 2 (N145, L037); the 3 ambiguous by FIX | judgement-r11.md §2 |
| 39 | §8.3 | CONS row | 2 of the 10 in-sample removals re-accepted with the intended reading; fresh and attack contributions added | exp3/round11/implementation-report.md |
| 40 | §8.4 | "14 gained through the naming forms" | 13 of 14 through naming (Y3-R21-b is not a naming case) | judgement-r11.md §1 |
| 41 | §8.4 | Attack rates 27.5% / 24.4% only | Round 11 file gives 27% / 24%; removals 5 wrong + 3 ambiguous added | experiments-round11.md; judgement-r11.md |
| 42 | §8.6 | "The canonical and schema tiers are fit for use … schema tier reached 80–92%" | Only the canonical form is called fit (round 11 finding 3); schema tier: 7 new wrong and 3 new ambiguous accepts in 192 attack accepts, construction rules provisional until re-attacked (D24); 83–92% with the round 9 stages | experiments-round11.md; experiments-round9.md; decisions.md D24 |
| 43 | §8.6 | "(5 of 28)" | 5 of 28 learned variations accepted wrong meanings under attack | experiments-round8.md |
| 44 | §9 | "10 seed variations" | "10 seed families" (primary file) | experiments-round8.md |
| 45 | §10 | Heading "Why this is practical to build and maintain" | (style: claim in a heading) → "Size, reuse and maintenance" | — |
| 46 | §11 | "Pre-pass gives 80–92%" | 83–92% (80% with the full round 11 stack) | experiments-round9.md; experiments-round11.md |
| 47 | §11 | "removes wrong accepts and adds none" | Conservation adds none only when a failing reading rejects the whole statement; FIX 2.3 added 1 wrong accept under attack | decisions.md D26; judgement-r11.md |
| 48 | §11 | No row for the schema tier; FREE-convergence rows without qualifiers | Row added (NT); qualifiers from the analyses' own limits | miss-analysis-h2.md; miss-analysis-r10.md |
| 49 | §13.4 | Row "D26 'about 280 accepted'" | No such figure in decisions.md or any source; row removed | decisions.md |
| 50 | §13.4 | D1 row: D1 "cites round 1 experiment 3 for 36 intents" | D1 lists both round 1 exp 3 and round 2 §A as sources; figures are round 2 §A | decisions.md D1 |
| 51 | §13.4 | Seed row "used: adversarial report" | Primary experiment file `experiments-round8.md` ("10 seed families"); other wordings noted; rounding row for 27% / 24% added | experiments-round8.md |
| 52 | §6.1 | "Showed:" | Findings of one in-sample run → "Findings:" | experiments-round1.md |

Repetition removed: §4.2 Result now refers to §6.1, §6.2, §6.4; §4.5 (D22) refers to §6.6 for the 104-probe table and to §10 for cost; §5.1 Result refers to §4.1 for the 21 tests. No fact, caveat or citation was dropped; the evidence, safety, claims-table and reference sections were not shortened.

No mentions of people or meetings were found. One sentence describing the report itself (opening) and one in §3 ("Read depth below is as the inventory records it") were rephrased.

## Could not verify either way

- §13.2 internal code paths and method names (not checked against the code).
- §5.1 "fires once for 0, 1 or 2 true branches": matches `experiments-round2.md` §C.1 wording; the "0 branches" case reads oddly but the source gives no more detail.
- §8.3 CONS "produced by three different layers": the ids are listed in `exp3/round11/implementation-report.md` but the producing layer per id is not stated there; round 11 finding 1 and D26 make the claim.
- §6.8 "Held-out writers gained 17 key-tree accepts": no denominator in the source.
- §3 external citations were checked against the source files only; no URL was fetched.
- §6.6 who wrote the round 6 probes (source silent; wording neutralised).

## Count

- Numeric tokens in the report body before §13: about 1,400, of which about 650 are measurement figures (the rest are section, decision, round and line labels). Measurement figures checked: about 650.
- Corrections: 52 (numbers, populations or denominators: 19; evidence class or claim strength: 17; citations: 6; worked examples: 5; style or internal consistency: 5).
- Unverifiable: 6.
