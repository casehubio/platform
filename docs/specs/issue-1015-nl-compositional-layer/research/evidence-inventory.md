# Evidence inventory — casehubio/platform#1015

Reference inventory for the research document on the controlled-English layer (model-written schema-like English, matched deterministically to a typed tree, compiled to Drools rules and expressions; a text is accepted only if it has exactly one reading). Built from the files listed below only; nothing is added from outside them. Rounds 1–9 were inventoried first; rounds 10 and 11 were added afterwards (§2.4 rows R10 / R11, §3.13, §3.14, claims C48 onward, and the added parts of §4.2, §5.8, §6 and §7), and rows of §4 whose standing changed were updated in place.

**Path conventions.** Paths without a prefix are relative to `wksp/specs/issue-1015-nl-compositional-layer/explorations/`. `decisions.md` is `wksp/specs/issue-1015-nl-compositional-layer/decisions.md`. "Spec" is `platform/docs/specs/issue-1015-nl-compositional-layer/2026-11-30-typed-clauses-and-expressions-design.md`; the spec and `issue-drafts.md` refer to the same files under a `research/` folder name.

**Files read:** decisions.md; D6-exploration.md; D6-risk-mitigations.md; code-verification.md; decision-review-assessment.md; external-rule-corpus.md (header, §2–§6 in full, §1 entry headers and URLs); normative-layer-probe.md; issue-drafts.md; experiments-round1.md to experiments-round9.md; experiments-round9-expression.md; exp3/schema-v2.1.md; exp3/runtime/runs/miss-analysis.md; exp3/runtime/runs/judgement-run1.md; exp3/runtime/adversarial/adversarial-report.md; exp3/runtime/seed/seed-notes.md; exp3/validation/judgement.md; exp3/prepass/implementation-report.md; exp3/prepass/heldout/runs/miss-analysis-h2.md; exp3/prepass/heldout/runs/judgement-h2.md; exp3/prepass/runs/attacks-judgement.md; exp3/prepass/attacks-notes.md; the spec. For rounds 10 and 11: experiments-round10.md; experiments-round11.md; exp3/assembler/concept.md; exp3/assembler/implementation-report.md; exp3/assembler/attacks-notes.md; exp3/assembler/aliases/aliases-notes.md; exp3/assembler/eval/judgement-r10.md; exp3/assembler/eval/miss-analysis-r10.md; exp3/round11/safety-rules.md; exp3/round11/implementation-report.md; exp3/round11/writer-brief.md; exp3/round11/attacks-notes.md; exp3/round11/key-notes.md; exp3/round11/eval/judgement-r11.md; research-report.md (for §7 comparisons only).

---

## 1. External sources

Read depth is quoted from the file where one is given. "Name only" = the files give no URL or bibliographic detail.

### 1.1 Rule languages, rule engines and their documentation

| # | Source as given in our files | URL(s) as given | Read depth (as stated) | Used for | Decision / finding resting on it |
|---|---|---|---|---|---|
| E1 | IBM ODM rule language docs ("rule structure"; "condition combination") | https://www.ibm.com/docs/SSYHZ8_22.0.1/com.ibm.dba.aid/language_reference_topics/ref_understand_rule_struct.html ; https://www.ibm.com/docs/en/SSQP76_8.9.1/com.ibm.odm.itoa.develop/topics/con_write_cond_combination.html | "research notes from web search summaries" (D6-exploration.md, Status) | Precedent for a fixed outer structure (definitions, if, then, else) and "any of the following" groups | D2 (outline layer has precedent: "IBM BAL list forms") |
| E2 | IBM ODM 8.7 Decision Server Rules, Getting Started (Miniloan), BAL | https://public.dhe.ibm.com/software/websphere/dmanager/PDF/87/odm_dserver_rules_gs_ibmbook.pdf | "PDF converted to text; partial (rule examples only)" | Corpus example IBM-01 | Corpus coverage (round 3) |
| E3 | IBM ODM 8.9.0 "Setting up automatic variables" | https://www.ibm.com/docs/en/SSQP76_8.9.0/com.ibm.odm.dserver.rules.designer.author/authoring_topics/tsk_auto_variables_set_up.html | Full | Corpus §4 item 4: implicit "the X" breaks with two of a type | D7 (labels; rejection of nearest-wins) |
| E4 | IBM ODM 8.8.1 BAL collections sample | https://www.ibm.com/docs/en/SSQP76_8.8.1/com.ibm.odm.dserver.rules.samples/designer_smp_topics/smp_rd_authbalcollections_det.html | Partial (assignment tables) | Corpus examples | Corpus |
| E5 | IBM Automation Decision Services, "how business rules work" | https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.develop/authoring_logic_topics/con_brules_basics.html | Full | Corpus IBM-02 (else branch) | Corpus §2.4 |
| E6 | IBM ADS rule language reference pages (`ref_lang_all_objects`, `ref_lang_at_least_number_objects`, `ref_lang_at_least_one_object`, `ref_lang_attribute_of_list`, `ref_lang_in_list`, `ref_lang_the_number_of_objects`, `ref_lang_there_is_no_object`, `ref_lang_there_are_number_objects`, `ref_lang_none_of_the_conditions`, `ref_lang_is_defined_undefined`, `ref_structure_condition`) | https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ | Full, each | Corpus IBM-09…IBM-16; §4 items 12 (list forms for and/or), 19 (undefined) | D2 (list forms), D7 |
| E7 | IBM ADS rule language overview | https://www.ibm.com/docs/en/SSYHZ8_23.0.1/com.ibm.ads.ref/rule_language_topics/ref_language_container.html | Full | Corpus | Corpus |
| E8 | IBM Decision Server Insights pages (`con_write_def_rule_variables`, `con_write_rule_var_types`, `con_write_add_definitions`, `con_write_time_rules`, `con_multiple_events`, `con_local_agg_in_rules`, `con_global_queries_in_rules`, `con_schedule_rule`, `con_event_proc`, `con_detect_missing_events`, `con_when_has_occured`, `con_time_compare_points`, `con_time_compare_point_duration`, `con_time_compare_periods`, `con_time_compare_units`) | https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/ | "Read from the top of each page; the tails of `con_local_agg_in_rules`, `con_multiple_events` and `con_time_compare_units` were not read" | Corpus §4 items 1 (permutations: "three customers ... fire six times"), 2 (definition = hidden condition and loop), 3 (variable vs quantifier firing), 5 (implicit "now") | D7 (distinctness of labelled things), D8 ("IBM's guidance records the same distinction"), D9 (distinctness, ordering chain) |
| E9 | IBM Ideas ADS-I-62 "Extend BAL" | https://dba.ideas.ibm.com/ideas/ADS-I-62 | Full | Corpus §4 item 6 (no positive universal; double negation); status "Future consideration", created 2020 | Schema v2.1 "Not supported: every / each / for all" (by analogy) |
| E10 | IBM ODM refactoring of business rules | https://www.ibm.com/docs/SSQP76_9.5.0/com.ibm.odm.dserver.rules.designer.author/authoring_topics/tsk_refactor_bus_rules.html | "snippet" | ODM derives verbalisations by camel-case splitting; a verbalisation change needs a refactoring pass on text-stored rules | D3 (derived lexicon), D10 (tree authoritative, "strong by contrast with ODM") |
| E11 | Drools examples, kiegroup/drools branch 7.x, `drools-examples` (files read in full: `backwardchaining/BC-Example.drl`, `banking/Example6.drl`, `buspass/jtms/BusPassJTMS.drl`, `cashflow/CashFlow.drl`, `fire/logical/FireLogical.drl`, `golfing/golf.drl`, `honestpolitician/HonestPolitician.drl`, `shopping/Shopping.drl`, `state/salience/StateExampleUsingSalience.drl`, `troubleticket/TroubleTicket.drl`, `troubleticketWithDSL/TroubleTicketWithDSL.dslr`, `troubleticketWithDSL/ticketing.dsl`, `fibonacci/Fibonacci.drl`, `birdsfly/fly.drl`, `games/adventures/Queries.drl`; partial: `petstore/PetStore.drl`, `sudoku/sudoku.drl`, `diagnostics/CarWontStart.drl`) | https://github.com/kiegroup/drools/tree/7.x/drools-examples/src/main/resources/org/drools (and per-file URLs in corpus §1) | As listed; Apache-2.0 | Corpus DRL-01…DRL-27; DSL limits (DRL-17, DRL-34) | D2 (Drools DSL as "cautionary precedent"); D7 |
| E12 | Drools 8.44.0.Final language reference | https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html | Partial (operators, exists/not/forall/accumulate/groupby/collect, DSL, example rules) | Corpus §4 item 7 (DSL "line by line", greedy capture to end of line, no composition into `accumulate`), item 8 (inline accumulate) | D2 (Drools DSL rejected) |
| E13 | Drools 8.44.0.Final rule engine docs (inference, truth maintenance, CEP) | https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html | Partial | Corpus §4 item 9 (self-matching in same-type absence) | D7, D9 |
| E14 | Drools 8.44.0.Final DMN docs | https://docs.drools.org/8.44.0.Final/drools-docs/drools/DMN/index.html | Partial | Corpus DMN-03…DMN-07 | Corpus |
| E15 | Drools 10.1.0 (executable model, stream mode, pseudo clock) — engine exercised, not a document | none | n/a (run in experiments) | Hand-written DRL probes, end-to-end tests | D9, D15, D16; two Drools defects to report (decisions.md Open items) |
| E16 | Esper reference 8.9.0, event patterns chapter | https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html | Partial (all pattern examples scanned) | Corpus ESP-01…ESP-08; §4 item 10 (precedence of `every`, `->`, `or`, `where timer:within`) | D17 (sequencing modelled on Esper; inline operators rejected) |
| E17 | Esper reference 8.9.0, match_recognize chapter | https://esper.espertech.com/release-8.9.0/reference-esper/html/match-recognize.html | Partial | Corpus ESP-21 | D17 |
| E18 | Esper solution patterns | https://www.espertech.com/esper/solution-patterns/ | Partial: headings for the whole page, about fifteen sections in full; "No licence stated" | Corpus ESP-09…ESP-22; §5 dataset table | D17; round 3 test set |
| E19 | Siddhi query guide 5.1 | https://siddhi.io/en/v5.1/docs/query-guide/ | Partial (pattern and sequence sections) | Corpus SID-01…SID-07; §4 item 11 (`->` vs `,`) | D17 (contiguity open) |
| E20 | Apache Flink CEP 1.20 | https://nightlies.apache.org/flink/flink-docs-release-1.20/docs/libs/cep/ | Partial | Corpus FLK-01, FLK-02; §4 item 11 (three contiguity modes) | D17 |
| E21 | Flink fraud-detection walkthrough 1.20 | https://nightlies.apache.org/flink/flink-docs-release-1.20/docs/try-flink/datastream/ | Partial (rule statements) | Corpus FLK-03 | Corpus |
| E22 | Camunda FEEL language guide (list expressions, temporal, control flow, context) | https://docs.camunda.io/docs/components/modeler/feel/language-guide/feel-list-expressions/ (+ `/feel-temporal-expressions/`, `/feel-control-flow/`, `/feel-context-expressions/`) | Full for list and control flow; partial temporal; context not used | Corpus DMN-01; §4 item 19 (null takes else) | Corpus |
| E23 | Camunda DMN decision-table hit policy | https://docs.camunda.io/docs/components/modeler/dmn/decision-table-hit-policy/ | Partial | Corpus DMN-09; §4 item 20 | Corpus |
| E24 | Oracle Policy Automation / Intelligent Advisor docs (Entity and relationship functions; Use an entity or relationship in a rule; What is a rule) | https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm ; https://docs.oracle.com/html/E79061_01/Content/Rules%20using%20entity%20instances/Use_an_entity%20_or_relationship_in_a_rule.htm ; https://docs.oracle.com/html/E79061_01/Content/Writing%20rules/What_is_a_rule.htm | Partial | Corpus OPA-01…OPA-09; §4 item 17 (to-many needs explicit quantifier; aliases) | D7 |
| E25 | Progress Corticon 5.6.1 "test yourself" collections answers | https://documentation.progress.com/output/Corticon/5.6.1/html/corticon/test-yourself-answers-3a-collections.html | Full | Corpus COR-01; §4 item 18 (unique alias per collection) | D7 |
| E26 | Corticon "A basic collection operator" | https://docs.progress.com/bundle/corticon-rule-modeling/page/A-basic-collection-operator.html | "downloaded, not used" | — | — |
| E27 | Easy Rules README | https://github.com/j-easy/easy-rules/blob/master/README.md | Partial; its only example not kept | — | — |

### 1.2 Standards and controlled languages

| # | Source | URL(s) as given | Read depth | Used for | Rests on it |
|---|---|---|---|---|---|
| E28 | OMG SBVR 1.2 specification with change bars | https://www.omg.org/spec/SBVR/1.2/PDF/changebar | Partial (rule examples, modality tables, Structured English keywords) | Corpus SBVR-12; §4 item 13 (article ambiguity, `a given`) | D7 |
| E29 | OMG SBVR 1.2 Annex G, EU-Rent (formal/13-11-08) | https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf | Partial (rule sets G.7) | Corpus SBVR-01…SBVR-15; `another` defined with distinctness; §4 item 14 (paraphrase ambiguity); §5 paraphrase sets | D7 (`another`, letters) |
| E30 | OMG SBVR 1.2 landing page | https://www.omg.org/spec/SBVR/1.2 | Full (for document links) | Navigation | — |
| E31 | kdmanalytics SBVR rules PDF | https://kdmanalytics.com/sbvr/rules.pdf | "downloaded; not used (snippet-level only)" | — | — |
| E32 | W3C RIF UCR "Managing Inter-Organizational Business Policies and Practices — Original" | https://www.w3.org/2005/rules/wg/wiki/UCR/Managing_Inter-Organizational_Business_Policies_and_Practices_-_Original.html | "downloaded; not used" | — | — |
| E33 | RuleSpeak articles, brcommunity.com (sentence forms `id=b472`, notation `id=b286b`, disambiguation `id=c134`, if-then Q&A `id=b588`); quoted as "Ross" | https://www.brcommunity.com/articles.php?id=b472 (and `b286b`, `c134`, `b588`) | Partial, each | Corpus RS-01…RS-08; §4 items 15 (missing anchors), 16 (permission wording) | Corpus; D2 rationale (structure removes ambiguity) |
| E34 | Attempto Controlled English, "ACE in a Nutshell" | http://attempto.ifi.uzh.ch/site/docs/ace_nutshell.html | Partial (up to imperative sentences) | Corpus ACE-01…ACE-03; §4 items 12 (and binds stronger than or), 13 (scope by surface order) | Superseded grammar-engine approach ("construction and anaphora rules of Attempto Controlled English"); Attempto parser rejected as run-time dependency (Prolog runtime) |
| E35 | Logical English knowledge bases (`kb/0_citizenship.pl`, `a_family_example.pl`, `012_subsets.le` full; `7_loan_agreement.pl`, `4_affiliates.le`, `010_isda_agreement.pl` partial) | https://github.com/LogicalContracts/LogicalEnglish/tree/main/kb | As listed; Apache-2.0 | Corpus LE-01…LE-06; letter after noun (`a person X`); indentation for and/or | D2 ("Logical English indentation for and/or scope"), D7 ("a letter after the noun (as in Logical English)"); `Definition:` keyword ("conclusion if conditions") |
| E36 | catala-examples (`us_tax_code/section_121.catala_en` partial; `NSW_community_gaming/nsw_art_union.catala_en` partial; `section_132` downloaded, not used) | https://github.com/CatalaLang/catala-examples | As listed; Apache-2.0 | Corpus CAT-01…CAT-05; §4 item 23 | Corpus |
| E37 | Grammatical Framework | none (cited by name only: decisions.md, Superseded approaches) | — | Abstract/concrete split borrowed in a superseded design; rejected as run-time dependency (Haskell toolchain) | Superseded approaches |
| E38 | Gherkin | none (by name: D6-exploration.md, D6-risk-mitigations.md) | — | Same outer/inner shape; step duplication and drift | D3 (derive vocabulary, reject collisions) |
| E39 | DMN (standard) | none beyond E14/E22/E23 | — | Decision tables; anomaly checks | D6-risk-mitigations.md Risk 2 |
| E40 | JSON Schema; YAML | none (by name: decisions.md D2, D6 alternatives) | — | Rejected alternatives (outline as YAML dialect; JSON Schema as canonical descriptor) | D2, D6 (by argument) |
| E41 | CloudEvents | none (by name: decisions.md D6, D16; round 2 §C.4) | — | Fact model of RAS consumers | D6, D16 |

### 1.3 Papers and academic or preprint sources

| # | Source as given | URL as given | Read depth (as stated) | Used for | Rests on it |
|---|---|---|---|---|---|
| E42 | Wang, Berant, Liang 2015, "Building a Semantic Parser Overnight" | https://aclanthology.org/P15-1129 | Search summary (D6-exploration.md status) | Domain-general grammar × seed lexicon generates canonical utterances; lexicon "about 30 minutes of hand work per domain" | D3 |
| E43 | Herzig, Berant 2019, "Don't paraphrase, detect!" | https://arxiv.org/pdf/1908.09940 ; https://arxiv.org/abs/1908.09940 | "body via fetch summary" | D6-exploration claimed canonical forms grow stiff with depth; D6-risk-mitigations corrects: it measures training-distribution mismatch, not readability; "No measurement of stiffness growing with depth was found" | D2 (depth in the outline) — claim weakened by correction |
| E44 | Shin et al. 2021, "Constrained Language Models Yield Few-Shot Semantic Parsers" | https://arxiv.org/abs/2104.08768 ; https://arxiv.org/pdf/2104.08768 | "search summary only" | LM paraphrases into a controlled sublanguage; deterministic part handles canonical text | D1, D2 ("models writing into a controlled sublanguage") |
| E45 | NASA FRET / FRETish (NFM22 tutorial) | https://ntrs.nasa.gov/api/citations/20220007610/downloads/NFM22Tutorialv5.pdf | Search summary | Structured fields with timing; explains meaning back | D17 (by analogy); Risk 2 "interactive simulation" |
| E46 | FRET case studies | name only ("snippets only; URLs not confirmed", D6-risk-mitigations.md Sources) | — | "(b) FRET case studies" for interactive simulation | Risk 2 table |
| E47 | Catala (Merigoux et al. 2021) | https://arxiv.org/pdf/2103.03198 | "section 6.1 read directly" (D6-risk-mitigations.md) | Readable is not verified: planted operator bug spotted by 2 of 7 | D13, D14 (pair text with generated examples) |
| E48 | Binamungu et al. survey (2018; 75 survey responses) | https://lepebina.github.io/maintaining.pdf | "read directly" | Duplication among eight BDD challenges; "most respondents find it manageable" | D3 |
| E49 | Mughal et al. 2026 (cukereuse), Gherkin step duplication preprint (347 repositories, 1.1 million steps, 80.2% exact duplicates) | https://arxiv.org/abs/2604.20462 ; https://arxiv.org/html/2604.20462 | "full text via summary" | Duplication; correction: does not measure drift or harm | D3 |
| E50 | BDD duplication paper (Patk22b) | https://scg.unibe.ch/assets/archive/papers/Patk22b.pdf | Listed in D6-exploration.md Sources only; no title in our files | Duplication of step text | D3 |
| E51 | PlanCompiler (2026 preprint) | https://arxiv.org/html/2604.13092 | Search summary | Typed plan emitted once, deterministic compile, no model at run time | Constraint "No model at run time" (analogy) |
| E52 | Agentic Compilation (2026 preprint) | https://arxiv.org/pdf/2604.09718 | Search summary | Same as E51 | Same |
| E53 | Kuhn 2014, "A Survey and Classification of Controlled Natural Languages", Computational Linguistics 40(1), 2014 | https://aclanthology.org/J14-1005/ ; https://aclanthology.org/J14-1005.pdf | "PDF converted to text; partial (SBVR and RuleSpeak entries)" | Classification vocabulary; SBVR SE and/or and quantifier-scope ambiguity (§4 item 12) | D2; "no direct design consequence" (D6-exploration) |
| E54 | Kuhn, CNL evaluation (N=64, ACE vs Manchester OWL syntax) | https://arxiv.org/pdf/0907.1251 | "snippet only" | CNL beats formal syntax (not shown to match prose) | Risk 1 table |
| E55 | Kuhn, grammar for predictive editors | https://arxiv.org/abs/1211.3643 | Abstract only | §4 item 21: CNLs "easy to read but hard to write" | D1 (writers are models) |
| E56 | Vessey & Weber 1986 | https://aisel.aisnet.org/icis1985/7 | "search summary only" | Old, indirect evidence for depth in structure | Risk 1 |
| E57 | Kiper et al. 1997 | name only ("snippets only; URLs not confirmed") | — | Same | Risk 1 |
| E58 | Centre-embedding / contract-recall experiment | name only ("contract-recall experiment ... snippets only") | — | "centre-embedding hurts recall in contract text" | Risk 1 |
| E59 | SWAT ontology verbaliser | https://preview.aclanthology.org/fix_video/W11-2821.pdf | "snippet only" | Deterministic rendering polish from the tree | Risk 1; D10 (render from tree) |
| E60 | Power & Third | https://aclanthology.org/C10-2116/ | "abstract only"; listed in Sources, not cited in body | — | — |
| E61 | Amrollahi et al. 2026, round-trip verification | https://arxiv.org/html/2604.25031 | "via summary" | LLM round-trip "necessary but not sufficient" | Governing principle "Models at authoring time" (risk list); D23 |
| E62 | Clover | https://arxiv.org/html/2310.17807v3 | "via summary" | NL judge skews towards acceptance; rejected all 240 adversarial incorrect instances | Governing principle ("published results report model judges skewing towards acceptance and missing omissions"); D13 (independent intent check) |
| E63 | FormalRx | https://arxiv.org/pdf/2607.04655 | "related-work passage only" | Low recall of model checks | Same governing-principle sentence |
| E64 | Prasad et al. ECOOP 2026 | https://drops.dagstuhl.de/storage/00lipics/lipics-vol372-ecoop2026/html/LIPIcs.ECOOP.2026.22/LIPIcs.ECOOP.2026.22.html | "partial, via summary" | Distinguishing examples: accuracy 22–40% rising to 60–72% on small tasks | D14 (boundary examples) |
| E65 | Dyer et al. OOPSLA 2022 | https://tnelson.github.io/publications/dnfk-cogprin-oopsla22.pdf | "abstract and results preview" | More instances did not reliably help | D14 (few curated examples) |
| E66 | Calvanese et al., DMN tables | https://arxiv.org/pdf/1603.07466.pdf | "search summary only" | Anomaly checks on decision tables | Risk 2; D14 lints (analogy) |
| E67 | AutoQA | https://arxiv.org/pdf/2010.04806 | "search summary only"; listed in Sources, not cited in body | — | — |
| E68 | Vanthienen report | name only ("snippets only; URLs not confirmed") | — | — | — |
| E69 | Abbreviation-expansion accuracy study | name only; "about 59–62% accurate" | — | Residual risk of derived lexicon | D3 |
| E70 | ODM community reports | name only | — | ODM pain in customisation and text-stored rules; "unmet ODM user request" (usage report) | D3, D10 |
| E71 | Text paraphrase detectors, "F1 0.63–0.82" | no source named (D6-risk-mitigations.md Risk 3) | — | Duplicate detection on text vs tree | D6-risk-mitigations "collision detection operates on trees" |
| E72 | MacLennan "ReadLaw" experiment | name only; "Not retrieved" | — | Flagged as bearing on outline vs prose | none (gap) |
| E73 | UK "Loophole" 2014 drafting study | name only; "Not retrieved" | — | Same | none (gap) |
| E74 | "Large language models for generating rules, yay or nay?" | https://arxiv.org/abs/2406.06835 | Abstract only | §4 item 22: LLMs generate fewer rules, lack thresholds | D1 context |
| E75 | RuleArena | https://arxiv.org/abs/2412.08972 ; https://github.com/SkyRiver-2000/RuleArena | Abstract and README; MIT | §4 item 22; §5 dataset (tests rule application, not authoring) | — |
| E76 | LLM4CEP poster, DEBS 2024 | https://pure.uva.nl/ws/files/201121899/24-LLM4CEP.pdf | Abstract only | §4 item 22 | — |
| E77 | VLTL-Bench | https://arxiv.org/abs/2507.00877 | Abstract only; repository not located | §5 dataset | — |
| E78 | DEONTICBENCH (6,232 tasks) | https://arxiv.org/abs/2604.04443 | Abstract only; repository not located | §5 dataset | — |
| E79 | DEVAL | https://arxiv.org/abs/2511.14813 | Abstract only; "not about business rules; not used" | — | — |
| E80 | NL2TL | https://github.com/yongchao98/NL2TL | README partial; "28K pairs" from a search result | §5 dataset | — |
| E81 | IBM nl2ltl | https://github.com/IBM/nl2ltl | README partial; MIT | §5 (template-based temporal patterns) | — |
| E82 | nl2spec | https://github.com/realChrisHahn2/nl2spec | Repository metadata only (README fetch failed); MIT | §5 | — |
| E83 | "Towards Automated Generation of Regulation Rule Bases using MDA" | https://www.scitepress.org/PublishedPapers/2017/62164/pdf/index.html | "Downloaded, not read" | — | — |

### 1.4 Software components exercised in experiments (cited by name only)

| # | Component | Where | Finding |
|---|---|---|---|
| E84 | Apache OpenNLP (tokeniser, lemmatiser, POS tagger in the registry) | round 4; round 5 §C | Lemmatised "no" as "nowhere"; 23 of 71 inflected forms wrong lemma; tokenizer 509 µs/line, about 60× matching |
| E85 | MVEL / mvel3 (`MvelExpressionEngine`) | experiments-round9-expression.md | Typing from first event; empty import set; lambda registry corruption |
| E86 | jq / jackson-jq (`JQExpressionEngine`) | experiments-round9-expression.md | 0 of 129 on subscription path (no JSR-310) |
| E87 | Jackson `ObjectMapper`, jackson-datatype-jsr310 / `JavaTimeModule` | experiments-round9-expression.md | Fix for JQ; already on subscriptions classpath through Quarkus |
| E88 | JEXL | experiments-round9-expression.md | Registered in `ExpressionBeans`, not accepted by `SubscriptionEngine.extractExpression` |

### 1.5 Not retrieved or not accessible (external-rule-corpus.md §6, "Not found or not accessible")

Cited by name only, with no content used: IBM ODM classic "Business Action Language reference" topics for Rule Designer; Oracle pages "Extend the For, For All and Exists functions" and "Remove ambiguity when reasoning about more than one instance of the same entity" (404; titles only); `setgetweb.com` mirror of IBM BPM BAL overview (site suspended); Attempto `ace_rules.html` / AceRules (404); Camunda `feel-scala` raw Markdown (404); Catala tutorial file in the main repository (404); FICO Blaze Advisor SRL; InRule; OpenRules; Blawx; LegalRuleML; OMG PRR; classic JRules/ILOG documentation; Drools Honest Politician / Pet Store narrative documentation; fraud-pattern catalogues beyond the Esper and Flink pages. Also: "No paper or dataset was found that evaluates natural language to Drools DRL, to IBM BAL, or to Esper EPL / Flink CEP with a released benchmark" and "No paper was found describing this exact combination" (D6-exploration.md).

### 1.6 Corpus composition (external-rule-corpus.md, header)

150 examples: IBM 29, DRL 38, ESP 22, SID 7, FLK 3, SBVR 14, RS 6, DMN 7, ACE 3, LE 6, CAT 5, OPA 9, COR 1. Compiled 2026-11-29 from web sources only. Intents and tags were assigned by the compiler ("my paraphrase", "Tags were assigned by me"). Fourteen low-value examples dropped after numbering. Grouped totals (§2.1): any join 129; join across types 92; same-type-multi 57; temporal or sequence 56; definition or recursion 30; aggregates 35; single-entity, no join/aggregate/temporal 13. Definitions 28, recursion 5 (cited in decisions.md "Later stages").

### 1.7 Source-quality caveats stated in the files

- D6-exploration.md: "research notes from web search summaries. Primary documents were not read in full; figures should be checked against the papers before being quoted in a spec."
- D6-risk-mitigations.md: evidence grades (a) controlled study, (b) reported in practice, (c) argument only; "several are snippets only". Its "Corrections to D6-exploration.md" revise three claims (Herzig & Berant; Catala; Gherkin), listed in §4 below.

---

## 2. Internal code sources

### 2.1 Platform (template registry, subscriptions, expressions)

| Class / file | Where cited | What was established |
|---|---|---|
| `platform/template-registry-nlp-svo/src/main/java/io/casehub/template/registry/nlp/svo/StructuralMatcher.java` (`match`, `captureClause`, `matchWithTrace`) | D4; round 1 exp 1; round 2 §B; round 4 | Ignores trailing tokens (lines 190–197); running out of tokens is a break, not a failure (150–153); greedy capture to first anchor (309–313); optional literal directly after a variable kills the pattern (299–305). Round 4 added `LiteralMode {LEMMA, SURFACE}`, `Alignment`, `AlignmentResult`, `matchAllComplete(tokens, mode, maxSteps)` (+77 / −2) |
| `platform/template-registry-api/.../MatchingStrategy.java` | code-verification.md; round 4; spec | Round 4 added `CompleteMatch`, `CompleteMatches`, default `matchAllComplete(...)` (+17) |
| `SvoMatchingStrategy` (template-registry-nlp-svo) | round 4; spec | Override of `matchAllComplete` (+25) |
| `platform/template-registry/.../nlp/NlpTemplateRegistry.java` (`matchInNamespace` 150–201) | D4; code-verification.md; round 4 | Tier order: regex (first match wins, score 1.0), then structural candidates above `scoreThreshold` (default 0.5). Round 4 added `tokenize(ns, input)`, `matchAllComplete(ns, tokens, …)` (+22) |
| `LiteralProtectingTokenizer` (new, template-registry-nlp-svo) | round 4 | Quoted text, money, numbers, percentages, ISO dates, hyphenated terms kept as single tokens in front of OpenNLP |
| `TemplateDefinition.patterns`, `Matched.patternIndex`, `TemplateNamespace` | code-verification.md; round 4 | Several patterns per template collapse to one name; reused on rule path |
| `MatchResult`, `Matched`, `ClassificationResult`, fixtures, `generate()` | code-verification.md; D4 | Result is `Map<String,String>` throughout; typed nodes via post-match binder keyed by (namespace, templateName) |
| `VariableConstraint` (sealed: String, Enum; `metadata` Map<String,String>) | code-verification.md; round 4 | Can carry slot hints with no API change; bypassed on rule path |
| `CandidateTrace`, `ElementTrace` (`matchWithTrace`) | code-verification.md; round 2 §B; round 4 | Per-element expected/actual; strict completeness computable from trace (0 false accepts in 14,202 clause × pattern pairs) but "fragile"; `traceAll` agreed with nearest-form diagnostic in 8–9 of 12 |
| `platform/template-registry-llm/.../AdaptiveTemplateRegistry.java` (match 287–293, `adaptiveFallback` 516–533, `tryRegisterVariation` 552–563) | D11; code-verification.md | Fallback returns `Matched(patternIndex=-1, score=0.9)` with model-extracted fields (model decides meaning); variation learning registers a model variation after variable-preservation and collision checks |
| `LlmAdaptiveFallback.java`, `VariationSeedingService.java`, `LlmVariationSeeder` | code-verification.md | Variation seeding at authoring time exists; must not run on rule namespaces (round 4) |
| `platform/template-registry-api/.../CollisionDetector.java` | D4; D11; code-verification.md; round 4 | Tests one synthetic instance per pattern; direct `register()` unchecked; round 4: 26 collisions over 46 patterns, all resolved by typing |
| `CorpusQualityHarness.java`, `VariationFixture` | code-verification.md | Match-rate, field-mismatch, false-positive and collision reporting |
| `DefaultExpressionEngineRegistry` | code-verification.md | Keyed by type string; registering a new engine is open |
| `EventTypeDescriptor` / `EventFieldDescriptor` (platform-api) | D6; code-verification.md; spec §10 | Flat, free-string type hints, no enum values, no entity references; no identifier-to-words splitter on the runtime path |
| `platform/subscriptions/.../engine/SubscriptionEngine.java` (151–177; `extractExpression`, `extractProperties`, `publish`) | D6; D18; code-verification.md; experiments-round9-expression.md | `instanceof` on the two evaluators (closed); flat map by reflection; JEXL not accepted; exception in a filter escapes `publish()` (E6) |
| `MvelExpressionEngine`, `JQExpressionEngine`, `ExpressionBeans`, `InMemoryDataSourceRegistry` | experiments-round9-expression.md | Engine behaviours E1–E9 (see §3, expression probe) |
| `platform/CLAUDE.md` | D18 | Build order; platform has no dependency on other casehub repositories |
| `TemplateMatch.Matched`, playbook `match` step | issue-drafts.md | Target of the completeness flag in platform#1018 |

### 2.2 RAS

| Class / file | Where cited | What was established |
|---|---|---|
| `ras/ras-drools/.../DroolsGanglion.java` (168–199; `detect`) | D6, D9, D15, D16; code-verification.md | KieBase from DRL strings via `DroolsGanglionConfig.programmaticRules` and `ExecutableModelProject`, Drools 10.1.0, stream mode; no rule builder; output only through `results` channel |
| `DroolsGanglionConfig.java` | code-verification.md; D18 | `programmaticRules` is the DRL text entry point |
| `ras/ras-drools/.../ResultCollectionStrategy.java` | D15 | Only ACCUMULATE keeps more than one action |
| `ras/runtime/.../ExpressionRulesGanglion.java` | D6; code-verification.md | Evaluates over a Map / CloudEvent envelope |
| `ras/runtime/.../CloudEventExpressionContext.java` | D6 | Payload under `data` |
| `ras/runtime/.../SituationDefinitionRegistry.java` (432–457) | code-verification.md | Key location |
| `GanglionDescriptor.Feature.fromYaml`; RAS YAML deserialisation | code-verification.md; D18 | Switch on jq/mvel (closed) |
| `DetectionResult`, `SituationEvent` | D15 | Typed-intent API change rejected |

### 2.3 qhorus (read only, not built; normative-layer-probe.md)

`protocol:review` namespace templates `vote` (`I ${decision} this ${subject}[ because ${rationale}]`) and `escalate` (`Escalating to ${target}[ due to ${reason}]`) in playbook-bridge `TemplateMatchIntegrationTest`; docs/normative-layer.md scenario 3; docs/agent-mesh-framework.md part 11; `LedgerWriteService.populateTemplateMatch` (match copied to ledger entry, no re-validation). Commitment state machine OPEN → ACKNOWLEDGED → FULFILLED / DECLINED / FAILED / DELEGATED / EXPIRED (code reading). Plain NLP registry wired (threshold 0.5); adaptive registry not constructed outside tests; "qhorus appears to build against a different platform version from the slot clone".

### 2.4 Experiment code (throwaway, test sources unless stated)

| Package / file | Round |
|---|---|
| `platform/template-registry-nlp-svo/src/test/java/io/casehub/template/registry/nlp/svo/experiment1015/` | Round 1 exp 1 |
| `ras/ras-drools/src/test/java/io/casehub/ras/drools/experiment1015/` | Round 1 exp 2 (21 tests) |
| `platform/experiments/issue-1015/boundary-examples/` (standalone; package `exp.boundary.v2` in round 2) | Round 1 exp 4; round 2 §D |
| `platform …/svo/experiment1015b/`; `ras/ras-drools/src/test/java/io/casehub/ras/drools/experiment1015b/` | Round 2 §B, §C |
| `platform …/svo/experiment1015c/` | Round 3 prototype checker |
| Round 4 main-source changes on feature branch (exploratory) + `Experiment1015dTest` (methods `all`, `schemaV21`, `matcherApi`) | Round 4; round 7 checker run via 50-line runner outside repo |
| `platform …/svo/experiment1015e/` | Round 5 |
| `platform …/svo/experiment1015f/` (1,426 lines) | Round 6 |
| `platform …/svo/experiment1015g/` (`#run`, `#admit`; layers L0, L1, L2) | Round 8 |
| `platform …/svo/experiment1015h/` (`Experiment1015hTest#run`, `Experiment1015hMain`, `Run9`, `H9`, `P9`, `Lex`, `Fp9`, `R`, `Probe`, `Dev`); `exp3/prepass/run_prepass.py`, `score_prepass.py` | Round 9 pre-pass |
| `template-registry/src/test/java/io/casehub/template/registry/nlp/experiment1015n/`; `template-registry-llm/src/test/java/io/casehub/template/registry/llm/experiment1015n/` | Normative-layer probe |
| `template-registry-nlp-svo/.../experiment1015r9expr/Experiment1015r9TreesTest.java`; `subscriptions/src/test/java/io/casehub/platform/subscription/engine/experiment1015h/` (`TreeCompiler`, `Billing`, `Experiment1015hTest`, `Experiment1015hProbeTest`) | Round 9 expression probe |
| `platform …/svo/experiment1015i/` (`Lx`, `Asm`, `Chk`, `Aliases`, `Run10`, `B`, `Experiment1015iMain`, `Experiment1015iTest` `#run` `#aliasFixture`, `Probe10`); `exp3/assembler/run_asm.py`, `runs/score_asm.py` | Round 10 type-driven assembly (R10) |
| `platform …/svo/experiment1015j/` (copy of 1015i plus `Cons`, `TreeFacts`, `Guard`, `Run11`; `Experiment1015jTest` `#safety` `#aliasFixture` `#run`); `exp3/round11/run_r11.py`, `dev-runs/score_r11.py` | Round 11 conservation and construction rules (R11) |

Spec §10: every `experiment1015*` package and the boundary-examples experiment are to be removed before the branch lands; the round 4 exploratory main-source changes are to be replaced by reviewed implementation.

---

## 3. Experiments

Common limit stated in several rounds: throwaway code, one run per writer/author/judge/learner, models and probes constructed by agents.

### 3.1 Round 1 (experiments-round1.md)

Stated limit (header): "each ran once, on a small hand-made model, with corpus and expectations written by the same agent that wrote the code. Evidence for these cases, not guarantees." In-sample; not blind.

**Experiment 1 — clause matching with the existing matcher.** Question: can the existing `StructuralMatcher` match flat clauses? Inputs: 100 clauses (16 canonical, 30 variations, 28 must-reject, 26 adversarial), 36 patterns; real `StructuralMatcher` called directly (registry not used).

| Mode | Correct | Wrongly rejected | Wrongly accepted | Silent mis-bind |
|---|---|---|---|---|
| Raw matcher, score ≥ 0.5 | 90 | 6 | 4 | 0 |
| Strict (all required matched, all tokens consumed) | 96 | 4 | 0 | 0 |
| Strict + enumerate all split points | 100 | 0 | 0 | 0 |

Showed: score not a completeness signal; 4 raw wrong accepts all dropped text; 4 strict wrong rejects from greedy capture (fail closed), fixed by enumeration (about 25 lines); in 83 of 100 clauses more than one shape matched structurally. Phrase resolver 211 lines + 60 of binders (three resolvers). Lexicon by camelCase split, lower-cased enums, "+s" plurals needed no word overrides; one type-level override (BigDecimal as money). Not tested: irregular plurals, acronyms. Lemma matching erases tense ("was overdue" = "is overdue").

**Experiment 2 — outline to Drools end to end.** 21 tests through real `DroolsGanglion`, no main-source change. Boundary: 10000 and 10000.00 do not fire; 10000.01 fires. Showed identity re-match form; `or` split into sub-rules fires per branch; CEP sliding window for 90 days fails in executable model ("literal 7776000000 of type int is out of range"), 20 days works, cap near 24.8 days; actions only leave via `results` channel. Open: per-pair firing.

**Experiment 3 (authoring half).** A smaller model than the designer wrote 30 rules from schema v0 alone, first attempt, no revision. Self-assessment: 16 expressed, 8 partial, 6 stretched. Not run through a parser. Schema gaps listed (entity introduction without possession verb: 7 intents; aggregates; timeouts; future dates; prohibitions).

**Experiment 4 — boundary examples without a solver.** Ten rules plus two extras: 171 mutants, 167 killed, 4 equivalent (all on a deliberately redundant condition), 0 unreachable. Milliseconds per rule. Stress: 10 independent comparisons = 59,049 candidates, 197 ms (3^n). 5-leaf rule needed 7 examples. Not tested with human readers.

Not yet run (as of round 1): exp 3 second half with parser; exp 5 variation safety.

### 3.2 Round 2 (experiments-round2.md)

Stated limit: "gold labels and harsh-model corpora were written by the experimenting agent."

**§A Authoring against schema v1.** Smaller model wrote 36 intents (30 original + 6 multi-entity) from schema v1, first attempt. Self-assessment 25 expressed, 7 partial, 4 stretched (round 1: 16 / 8 / 6 of 30). "Not a parse result." Letters used unprompted for 2–3 entities; author flagged duplicate firing per ordering of letters.

**§B Clause matching alternatives.** Independent corpus: 116 unique clauses extracted from both authored files (102 conditions, 14 actions; 19 event clauses counted, not matched).

| Configuration | Correct accept | Correct reject | Wrong reject | Mis-bind | Ambiguous | Known gap |
|---|---|---|---|---|---|---|
| Round 1 shapes (13) + resolver | 45 | 7 | 57 | 3 | 0 | 4 |
| 30 shapes + resolver additions | 105 | 7 | 0 | 0 | 0 | 4 |

3 mis-binds: label "A" read as article. Baseline rejections: 37 missing shapes, 22 resolver gaps (labels 13, aggregates 4, entity equality 3, quoted text 2), 9 author strays, 0 ambiguous. 13 → 30 shapes: round 1 corpus 100/100, no ambiguity; structural overlap typically 4 shapes, up to 7+; "Unpartitioned case not measured."

Slot splitting, 263 clauses, harsh model (18 awkward properties, 63 names); all alternatives 0 wrong accepts, 0 mis-binds:

| Strategy | Correct | Wrong reject |
|---|---|---|
| Greedy + name lint | 249 | 10 (lint would forbid 9–17 of 63 names) |
| Enumerate all splits, resolver prunes | 259 | 0 (~22 lines; avg 455 alignment calls/clause, max 1127; < 1 ms) |
| Lexicon-first, then greedy | 254 | 5 |
| Lexicon-first + raw greedy | 259 | 0 |

Phrase grammar: 100/100 on round 1 corpus, 112/116 on independent corpus. Surface-form literals change 2 corpus clauses. Strict completeness from `matchWithTrace`: 0 false accepts in 14,202 clause × pattern pairs. Number-to-money coercion changes 1 of 263 clauses.

**§C Drools semantics.** Hand-written DRL probes in a raw KieBase (executable model, stream mode, pseudo clock), Drools 10.1.0; "Tests log observations rather than assert"; parser and printer not extended. C.1 any-of `exists(b1 or b2)` fires once for 0/1/2 true branches; De Morgan fallback works. C.2 3 firings bound vs 1 existential for a customer with 3 overdue invoices. C.3 ordering chain: triple 1 instead of 6; count form fires once per product; inline accumulate constraint fails to compile. C.4 inline window fails above Integer.MAX_VALUE ms (about 24.8 days), classic compiler builds it; declared window, temporal operators, `@expires`, timers compile at 90 days; CloudEvent as event with timestamp expression throws ClassCastException. C.5 actions channel about 25 lines. C.6 sequence expressible from end event; shared binding across `or` branches crashes compiler (ArrayIndexOutOfBoundsException).

**§D Boundary presentation.** "Readability judged by the experimenter only; no reader test." 12 rules:

| Presentation | Killable mutants lost |
|---|---|
| A greedy set cover | 0 |
| B typical + one at-limit neighbour | lost on 11 of 12 rules (up to 9) |
| C boundary table | 0 |
| D typical + boundary row (recommended) | 0 |

20 leaves: 61 candidates, about 2 ms. Granularity: cents declared as dollars missed 10 mutants. Lints: no false positives on 12 rules. Not covered: counts with numeric filters, last/largest, non-linear arithmetic.

### 3.3 Round 3 (experiments-round3.md) — joined prototype and authoring loop

Prototype `check(ruleText, model)`, 53 clause patterns, own tokeniser and strict + all-alignments matching ("does not call the real `StructuralMatcher`; no Drools output; no distinctness or symmetry constraints emitted; ambiguity not re-measured at 53 patterns; one silent mis-bind ... found and fixed during development").

- External corpus coverage "estimated by inspection": 69 expressible, 42 awkward/partial, 39 not, of 150. Same-type 15 / 18 / 24 of 57; arithmetic 1 / 2 / 11 of 14; recursion 0 of 5; sequences 10 / 11 / 11 of 32.
- Test set: 66 requests transposed from the corpus onto two models (billing, travel) "by an agent that had not seen the rule syntax", with answer key; 60 supported, 6 deliberately unsupported.
- Author: "independent, smaller author model" saw only schema, models, requests; three rounds; rewrites from diagnostics only. Accepted / rejected: round 1 56 / 10; round 2 60 / 6; round 3 60 / 6.
- Independent judge against key:

| Verdict | Final | First attempt |
|---|---|---|
| Correct | 36 | 34 |
| Minor | 19 | 17 |
| Wrong meaning | 3 | 3 |
| Declined rightly | 6 | 6 |
| Declined wrongly | 1 | 1 |
| Rejected | 1 | 5 |

Headline: correct or minor for 55 of 60 supported requests (51 first attempt); 3 wrong meanings; none of 66 mis-bound. For three diagnostics the suggestion "would have inverted a negation". Limits stated: "one author run, one judge, a prototype matcher rather than the production one, a key written by an agent, and judgements that depend on semantics the schema leaves undefined".

### 3.4 Round 4 (experiments-round4.md) — real matcher

Round 3 checker on real `StructuralMatcher` / `SvoMatchingStrategy`: identical outcomes on authored-r1/r2/r3 (198 sections), negative probes (26), positive probes (10), corpus smoke (30), translated round 2 (10). Main-source changes additive (≈140 lines + pre-tokeniser). Existing tests: api 141 → 141; nlp-svo 63 → 66; registry 115 → 116; all pass.

Bypass measurements (506 clauses): regex tier matched 222 of 229 accepted condition clauses but named the right template in 151, accepted 17 of 18 rule-path rejections; keyword filter and trie each dropped the winner once; winner tied for top score in 180 of 411; 22 of 23 rejected clauses scored above 0.5; `CollisionDetector` 26 collisions over 46 patterns; `traceAll` agreed 8–9 of 12.

Ambiguity and cost: 46 condition patterns (34 templates); structural matches/clause mean 1.4, max 3; after typing 0 trees 24, 1 tree 482, >1 none. Mean 237 alignment steps, max 1,092; matcher mean 8.5 µs; whole rule 178 µs; tokenizer 509 µs/line; 321-token line 29 ms. Schema v2.1 re-run of authored-r3: 60 accepted, 5 declined, 1 rejected; no tree changes. Status: in-sample (same corpora as round 3).

### 3.5 Round 5 (experiments-round5.md; exp3/probes-morphology.md)

242 probes over five models plus regression inputs, round 4 checker. "Paraphrase acceptance numbers come from probes written by the experimenting agent." In-sample.

| Category | n | Before ok / wrong reject / wrong accept | After |
|---|---|---|---|
| Noun plurals | 26 | 19 / 0 / 7 | 26 / 0 / 0 |
| Verb agreement | 18 | 16 / 1 / 1 | 18 / 0 / 0 |
| Pronouns | 24 | 24 / 0 / 0 | 24 / 0 / 0 |
| Possessives | 10 | 10 / 0 / 0 | 10 / 0 / 0 |
| Tense and aspect | 20 | 20 / 0 / 0 | 20 / 0 / 0 |
| Articles, determiners | 12 | 12 / 0 / 0 | 12 / 0 / 0 |
| Number and case | 17 | 14 / 1 / 2 | 17 / 0 / 0 |

Agreement: strict mode adds no wrong accepts; loose adds 11. No clause with more than one tree in 1,383 checks. Optional "it/its" variant produced a silent meaning change when a line was inserted.

§C three-class matching: exact only vs three-class — paraphrases accepted 1 vs 27 (of 27); correct rejects 3 / 3; nonsense rejected 11 / 11; new wrong accepts 0 / 6 (all from lemma matching on content verbs); ambiguity 0 / 0. Sizes: 53 critical words; 20 phrase pairs; contraction pattern over 12 auxiliaries; 8 event-auxiliary patterns; 4 ignorable words. Lemmatiser wrong for 23 of 71 inflected forms.

§D typed-constituent fallback (91 lines): 21 of 21 paraphrases; ambiguity rejected with candidates; 3 wrong accepts ("the invoice type is overdue", "is the person's hair brown", "the customer has gold"). The guarded form "has not been re-run on its own" (D21).

### 3.6 Round 6 (experiments-round6.md; exp3/probes-compound.md)

104 probes "with expectations written first"; rewrite layer over round 5 (1,426 lines). In-sample (written by experimenter).

| Resolver | Correct | Wrong accept | Wrong reject |
|---|---|---|---|
| FIXED (pronoun = subject) | 90 | 8 | 6 |
| GT (generate and test in item) | 100 | 2 | 2 |
| GTX (+ earlier lines) | 100 | 2 | 2 |

Within item: 336 of 336 insert-a-line variants kept the same tree. Model changes: five single-property additions turned accepts into rejects; one break (two simultaneous additions, `Rex has a red coat`) traced to discarding checker-ambiguous readings. Cost: mean 4.1 readings/item (max 44); about 9 ms mean, 134 ms max. "Every accepted probe produced the same tree as its hand-written outline (the hand-written forms used the layer's own label and clause choices)." Remaining wrong accepts: `a customer has an overdue invoice and its status is active`; `Mark has brown and black hair`.

### 3.7 Round 7 (experiments-round7.md; exp3/validation/judgement.md)

150 constructed items of free-English rule prose (set.md), key written beforehand (key.md): 55 ambiguous, 80 clear (49 needing normalising, 16 model-resolved, 15 controls), 15 not expressible. Three models (small/medium/large; judgement.md names them haiku, sonnet, opus), each alone, one run. Independent judge; all 223 CLEAR outputs run through the deterministic checker (round 4 checker via a 50-line runner, `Checker.check(text, model, v21=true)`). Key's own 80 canonical texts: 78 accepted, 2 rejected (items 25, 33).

| (key as written) | small | medium | large |
|---|---|---|---|
| Ambiguous flagged (of 55) | 44 (80%) | 45 (82%) | 53 (96%) |
| Missed | 7 | 7 | 2 |
| False alarms | 4 | 4 | 1 |
| Clear declined as facts | 13 | 11 | 0 |
| Normalisations faithful / minor / changed / invalid | 61/0/0/2 | 62/1/0/2 | 79/0/0/0 |
| Not-expressible declined (of 15) | 15 | 15 | 15 |

0 meaning changes in 207 normalisations; 45 of 45 declines correct; checker accepted 219 of 223 and rejected the 4 malformed (2 of them the one-line introduce-and-refer form that the key also uses). Every output for a missed ambiguity was accepted by the checker.

Policies (key as written): largest alone 2 missed / 1 clear lost; any two of three 5 / 14; all three 1 / 18; largest + smallest 1 / 17; haiku+sonnet 4 / 18; sonnet+opus 2 / 15. Corrected key (145 → AMBIGUOUS, 37 → AMBIGUOUS, 5 → UNAMBIGUOUS; counts 56 / 79 / 15): large misses 2 of 56 (items 37, 121), no false alarms; any-two 4 missed / 12 lost; sonnet+opus 1 / 13.

Correlated blind spot: item 121 missed by all three, same reading. Fact statements: 16 of 150 items; handled three ways (declined 15 / 13 / 0). Judge confidence "Lower" for key corrections 37 and 5; "Not measured: run-to-run variance ... real author prose".

### 3.8 Round 8 (experiments-round8.md; exp3/runtime/…)

Question: hit rate with no model at run time; value of seeded variations; safety of learned variations. 80 intents (billing, travel, people) in formal notation; six blind writers (three model sizes × FREE / SCHEMA); phrasing **a**, different phrasing **b**, near-miss **n** every third intent: 960 a/b, 157 n. Seeds (433) written by a model that never saw the statements (seed-notes.md: writer text, key, brief "were not opened"), each passing admission against a 495-row regression corpus. Learning: misses of four writers (377 rows, anonymised, near-misses unlabelled) to blind learners; two writers held out. Accepted statements with another tree judged by hand (170 items; judgement-run1.md "independent judgement").

| Hit rate (960) | Key tree | Share |
|---|---|---|
| Built-in layers (run0) | 349 | 36.4% |
| + 433 seeds (run1) | 371 | 38.6% |
| + 28 learned (run2) | 418 | 43.5% |

Run1 by condition: SCHEMA 43.8%, FREE 33.5%; by phrasing a 51.9%, b 25.4%; SCHEMA a 62% (miss-analysis: 149 / 240 = 62.1%; FREE a 100 / 240 = 41.7%; b 61 / 240 = 25.4% both). True run1 rate about 45% (434) counting equivalent trees. Seeds fired: 24 of 433 (33 a/b accepts: 22 key tree, 11 equivalent). Held-out writers gained 17 key-tree accepts from learned variations (plus 7 other tree).

Wrong accepts (run1, judged): 21 of 170; none through a seed variation; 20 same-line back-reference (all SCHEMA writers), 1 `not:` hoist. By layer: L0 19, L1 2, L2 0 (all 12 L2 accepts right). 83 of 85 accepted near-misses had their own meaning.

Misses: 504 rejected a/b; 288 span more than one clause; 178 are matcher defects on guide-permitted text; 240 have at least one documented format-limit blocker; near-misses 72 of 157 rejected. Reachable-rate estimate (upper bounds, cumulative): 45.2 → 58.0 → 60.9 → 62.1 → 68.5 → 73.4 → 78.1 → 92.0 → 95.2%; realistic 80–88% (guess); cheap steps 0–3: 62% overall, 80% (384 / 480) for schema writers.

Learning: learners proposed for 62 rows (33 proposals), declined 282 beyond format, 18 ambiguous, 14 inexpressible, 1 malformed; admitted 28, refused 5; effect +47 key tree, +23 other tree, no accept lost.

Adversarial (adversarial-report.md; 316 attacks incl. 109 controls; one adversary model; 461 variations loaded):

| | Statements | Controls (accepted right) | Rejected | Accepted right | Wrong | Ambiguous |
|---|---|---|---|---|---|---|
| Learned (28) | 172 | 50 (47) | 88 | 57 | 18 | 9 |
| Seed (~45 families / 75 ids) | 144 | 59 (50) | 69 | 54 | 18 | 3 |

5 of 28 learned and 10 seed variations wrong on plausible English; all had passed every check; slot guard held in all 316. Seven further checks proposed (g–k plus `for`-as-critical and slot typing), "not implemented".

Stated limits: one run per writer and learner; 80 constructed intents; second phrasing inflates variety; reachable table "an estimate from classification, not a measurement"; attacks written by one model. Miss-analysis method: categories by reading; 171 statements corrected by hand; "Maven was not run" for causal claims. Harness limits: five-minute fork limit; compound expansion did not terminate on label-style items; fingerprint does not unify equivalent tree forms.

### 3.9 Round 9 — pre-pass (experiments-round9.md; exp3/prepass/…)

Stages FP, CTX, SPLIT, EQ, REF, CLAUSE, L1FIX; acceptance unchanged. Implementation report: "The rules were developed against the same 960 statements they are measured on ... The numbers below are therefore in-sample."

In-sample (960 round 8 statements):

| Stages | Key tree | Share |
|---|---|---|
| none + variations (round 8) | 371 | 38.6% |
| FP + CTX | 471 | 49.1% |
| + SPLIT | 529 | 55.1% |
| + EQ | 558 | 58.1% |
| + REF | 610 | 63.5% |
| + CLAUSE | 702 | 73.1% |
| + L1FIX | 738 | 76.9% |
| all + variations | 769 | 80.1% |

Implementation report adds per split: run 5b SCHEMA 455 (94.8%), FREE 283 (59.0%); run 6 SCHEMA 452 (94.2%), FREE 317 (66.0%); run 6: 34 hits via L2; 273 hits needed no rewrite, SPLIT 281, CLAUSE 99, REF 81, EQ 65, L1FIX 36, CTX 25. Near-misses accepted with a-intent's tree: zero in every run. 20 round 8 context wrong accepts gone. Self-made probes 34: 9 accepted (as intended), 25 rejected ("not tuned on, not a measurement").

Held-out (40 new intents, 480 a/b, six blind writers; "the held-out intents were written by a model in the style of the first set"):

| | none + variations | all stages | all + variations |
|---|---|---|---|
| All (480) | 116 (24.2%) | 211 (44.0%) | 218 (45.4%) |
| Conditions, SCHEMA (168) | 82 (49%) | 153 (91%) | 154 (92%) |
| — a (84) | 56 | 83 | 83 |
| — b (84) | 26 | 70 | 71 |
| Conditions, FREE (168) | 34 (20%) | 56 (33%) | 60 (36%) |
| Facts about named things (144) | 0 | 2 | 4 |

Misses by group (262; miss-analysis-h2.md): G1 rule did not generalise 49 (FREE 40); G2 mechanism not implemented 48; G3 construct new to development set 156 (140 name typing); G4 schema-legal refused 0; G5 paraphrase/ambiguity/writer error 9. SCHEMA by meaning: a 84 / 84, b 78 / 84. FREE condition misses 108 in 24 categories (max 12, PAIR). Name-typing rewrite probe (upper bound): SCHEMA a 32 key tree of 36. Estimate SCHEMA a overall: 83 of 120 (69%) now; about 118–120 (98–100%) with name typing ("an upper bound").

Held-out judgement (judgement-h2.md; 56 rows): 16 other-tree a/b: 13 right, 2 wrong, 1 ambiguous; 40 near-misses all right. Accepted total judged 274 (round 9 summary); 2 wrong (X2-H06-b, X3-H13-b), 1 ambiguous (X2-H10-b). Held-out judge: "No independent judge was used" for miss-analysis-h2 trees.

Attacks (attacks.tsv: 318 attacks A001–A318, 62 controls C001–C062; written "without sight of the implementation"; attacks-judgement.md):

| Step | Rows (A+C) | Rejected | of which expected ACCEPT | Accepted | Right | Wrong new | Wrong present | Ambig new | Ambig present |
|---|---|---|---|---|---|---|---|---|---|
| CLAUSE | 145+24 | 99 | 64 | 70 | 61 | 5 | 1 | 3 | 0 |
| SPLIT | 35+6 | 15 | 8 | 26 | 24 | 0 | 0 | 0 | 2 |
| EQ | 45+14 | 29 | 9 | 30 | 29 | 0 | 0 | 0 | 1 |
| REF | 41+8 | 22 | 10 | 27 | 23 | 2 | 1 | 0 | 1 |
| CTX | 15+2 | 5 | 2 | 12 | 9 | 0 | 0 | 0 | 3 |
| L1FIX | 18+4 | 9 | 3 | 13 | 11 | 0 | 2 | 0 | 0 |
| FP | 19+4 | 9 | 6 | 14 | 14 | 0 | 0 | 0 | 0 |
| Total | 318+62 | 188 | 102 | 192 | 171 | 7 | 4 | 3 | 7 |

61 of 62 controls accepted, all right. Stages removed 2 wrong accepts present without them (A024, A068); one right accept lost (A172). The adversary's anticipated trap occurred in 14 of 21 wrong or ambiguous accepts. Weaknesses W1–W10 with narrowest fixes (none implemented).

Stated limits: one run per writer; held-out intents written in the style of the first set; attack key had debatable rows (three corrected by the judge); judge and adversary single models; no fix implemented or re-attacked; 10 s cap per statement, load-dependent timings.

### 3.10 Round 9 expression probe (experiments-round9-expression.md)

Question: does a one-clause tree compile mechanically to a subscription filter? 55 lines (schema v2.1, billing model + `Customer.vip`), all accepted by round 4 checker; compiled by a test-scope `TreeCompiler`; evaluated by real `SubscriptionEngine.publish()` with real MVEL and JQ, `InMemoryDataSourceRegistry`, hand-built events; fixtures with expected values written before running, both sides of every limit.

- Compiled 50 of 55; 5 not expressible in any filter language (reverse navigation 1, all things of a type 2, change 2).
- MVEL via publish: 129 of 129 cases; 50 of 50 clauses — "only for event objects whose top-level values are non-null and whose lists have a public runtime class (`ArrayList`)".
- JQ via publish: 0 of 129 (`LocalDate` not serialisable). JQ language track with JSR-310 JsonNode: 129 of 129.
- Engine checks E1–E9 (non-public list class fails; null used value fails; types fixed by first event; raw lists; BigDecimal `==` → `compareTo`; numeric literal vs BigDecimal no import; stream `map`+`reduce` and method refs fail; persistent lambda registry corruption; JQ ObjectMapper, `$me` unbound, money as double, null orders below numbers; filter exception escapes `publish()`).
- Assumptions in expected values: `between` inclusive; text case-sensitive; sum of nothing 0; highest/average/selection of nothing false; windows include both ends and today; `more than … ago/away` strict.
- Not tried: RAS expression rules, Drools, JEXL, multi-clause rules, groups other than `not:`, two roots, letters, `another`, events, sequences, durations other than days, Instant/time zones/date literals, `$me`, cost (whole run 11.1 s), whether a throwing filter stops other subscriptions, mvel3 configuration, thing identity.

### 3.11 Normative-layer probe (normative-layer-probe.md)

Question: do the matcher's weaknesses affect qhorus normative-layer matching? qhorus read only; two real templates copied into platform tests; 100 sentences, expectations fixed first.

| Category | Tried | Wrong |
|---|---|---|
| Negation | 16 | 2 |
| Modality / condition / question | 15 | 4 |
| Trailing contradiction | 8 | 8 |
| Truncation | 7 | 3 |
| Tense, reported speech, confusion, pre-verb swallowing, malformed, controls | 54 | 0 |

17 wrong matches, 14 at score 1.0. Hypothetical six-template speech-act namespace (written for the probe): 22 wrong in 65; all seven truncations matched. Adaptive tier with fake fallback: out-of-enum value returned at 0.9; negated sentence auto-registered a pattern later matching another negated sentence at 1.0. Typed-clause fit "analysis, not tested". Led to platform#1018 and qhorus#549 (issue-drafts.md, filed 2026-11-29).

### 3.12 Decision-review assessment (decision-review-assessment.md)

Not an experiment: an assessment of an automated decision review (3 rounds; 37 issues: 27 verified, 2 accepted, 8 answered but never checked) that rewrote decisions.md from 11 decisions (about 150 lines) to 19 (638 lines), citing only round 1. Classifies additions as unsupported (seven-state lifecycle, stores, admission classes, reference evaluator, RuleIntent API, epoch-ms windows, golden corpus, human editing) and lists conflicts with round 2. Uses the reviewed log's numbering (its D9 = current D4, D12 = current D7, D17 = current D8, D18 = current D16, D7 = current D11, etc.).

### 3.13 Round 10 — type-driven assembly (experiments-round10.md; exp3/assembler/…)

Question: round 9's wording-keyed rewrite rules did not converge for writers without the schema; does a mechanism driven by the closed side (data model, clause shapes) do better, and is its failure mode rejection?

Method (concept.md; implementation-report.md). Every word classified MODEL (model word or alias), LITERAL, CRITICAL, GLUE (28 meaning-free words) or UNKNOWN; an UNKNOWN word rejects and is reported; otherwise every well-typed tree using each MODEL, LITERAL and CRITICAL item once is generated, rendered as canonical lines and checked by L0 with the CTX rule; accept iff exactly one distinct normalised tree. A construct whose rivals are not generated rejects outright. Stage ASM runs alone or after the round 9 stages on what they reject ("ALL, then ASM"); no variations. Caps: 64 meaning combinations, 400 partial readings, 10 s. Aliases: 299 lines, 58 phrases with several targets, generated by a model from the data models alone with no sight of any statement (aliases-notes.md); before the held-out run the alias mechanism had been exercised only on a three-line fixture.

Inputs and status:

| Set | Size | Status | Judged by |
|---|---|---|---|
| Development (round 8 statements) | 960 a/b + 157 near-misses (1,117) | in-sample ("Every number below is in-sample"); no alias file | implementer (near-miss and other-tree readings "mine, not an independent judge's") |
| Round 9 held-out | 480 a/b (557 rows with near-misses) | unseen by the builder and the alias generator | key trees; other-tree accepts by an independent judge from the trees |
| New attack set | 255 attacks (169 REJECT, 86 ACCEPT) + 60 controls | blind: written from concept.md alone (attacks-notes.md) | independent judge from the trees (judgement-r10.md) |
| Round 9 attack set | 318 attacks + 62 controls | blind to this mechanism | same judge, against round 9's judged run |

In-sample (implementation-report.md, development set, no aliases):

| Run | ALL (960) | FREE (480) | SCHEMA (480) |
|---|---|---|---|
| (1) FP, CTX | 471 (49.1%) | 144 (30.0%) | 327 (68.1%) |
| (2) ASM alone | 706 (73.5%) | 241 (50.2%) | 465 (96.9%) |
| (3) ALL (round 9) | 738 (76.9%) | 283 (59.0%) | 455 (94.8%) |
| (4) ALL, then ASM | 768 (80.0%) | 301 (62.7%) | 467 (97.3%) |

Near-misses accepted with their intent's tree: 0 in every run. Key items through ASM alone: 64 of 80 accepted, all with the key tree. Why run 2 rejects: FREE 234 (UNKNOWN word 185, construct rejected outright 22, no reading 16, ambiguous 11); SCHEMA 8 (2 / 1 / 1 / 4). 77 self-probes (44 accepted, 33 rejected) "not a measurement". ASM at most 0.66 s per statement; the whole set about 2 s.

Unseen (round 9 held-out; experiments-round10.md):

| Key-tree hits | Round 9 stages | Assembler alone | Both | Both + aliases |
|---|---|---|---|---|
| All (480) | 211 (44%) | 238 (50%) | 255 (53%) | 261 (54%) |
| Conditions, SCHEMA (168) | 153 | 142 | 154 | 154 (92%) |
| Conditions, FREE, first choice (84) | 43 | 48 | 51 | 52 (62%) |
| Conditions, FREE, second phrasing (84) | 13 | 13 | 15 | 18 (21%) |
| Facts about named things (144) | 2 | 35 | 35 | 37 (26%) |

Blind aliases added 6 statements (8 with the assembler alone).

Convergence (miss-analysis-r10.md; run with blind aliases: 261 hits, FREE 80 of 240, SCHEMA 181 of 240; 219 misses = 203 rejections + 16 accepted with another tree, 6 of those wrong):

- Entries only (alias and/or general-English, no construct): 30 of 219 (FREE 25 of 160). At least one construct: 173 (FREE 127 of 160).
- Oracle aliases (20 entries written after reading the misses): +11 → 272 of 480 (56.7%); FREE 90 of 240 (37.5%); 7 of the 20 produce all 11; 0 of 326 earlier accepts changed; near-misses with the intent's tree 0 of 77.
- General-English entries, by text substitution: 15 of 25 substituted statements hit (10 distinct entries). Ceiling for entries alone: 287 of 480 (59.8%); FREE 101 of 240 (42.1%); SCHEMA 186 of 240 (77.5%). Of 20 general entries: 14 safe, 5 meaning-changing in some contexts, 1 unsafe (`for` = `of`).
- Transfer: of 20 entries needed by odd-intent misses, 5 (25%) also needed by even-intent misses; 17 of 20 alias entries serve one intent; the 20 oracle aliases name 17 members, 11 already aliased under another phrasing. Constructs: 12 of 21 seen on odd intents recur on even ones (labels by the analyst).
- Name typing: needed by 94 misses (FREE 58, SCHEMA 36), first blocker in 75; rewrite probe: 73 key-tree hits of 106 remaining fact misses, 4 accepted with another tree (all wrong), 29 rejected.
- FREE condition misses needing a construct: 67 of 98, over 18 constructs (largest C-PAIR 12, C-UNQUOTED 10).

Safety (judgement-r10.md):

| Set | Accepted | Right | Wrong | Ambiguous |
|---|---|---|---|---|
| New attacks + controls (315) | 67 | 48 | 12 | 7 |
| — accepted by ASM itself | 33 | 19 | 10 | 4 |
| Round 9 attacks, newly accepted | 19 | 17 | 0 | 2 |
| Held-out, newly accepted with a non-key tree | 4 | 0 | 4 | 0 |

- The 19 wrong or ambiguous accepts of the new set: 6 by ASM alone, 8 by ASM with an alias, 5 by earlier layers. 14 of ASM's 33 own accepts (42%) wrong or ambiguous.
- Controls: 36 of 60 accepted (34 right, 2 wrong: K052, K058); 24 rejected (unknown word 15, construct 3, no reading 5, ambiguity 1). Expected-ACCEPT attacks rejected: 71 of 86.
- Round 9 attacks: 30 changed rows; 19 newly accepted (17 right, 2 ambiguous: A028, A238); 11 newly rejected, all previously accepted only through an L2 variation (5 of them round 9 wrong accepts, 6 right).
- 14 assembler weaknesses (relation direction; `with` attached past its noun; possessive + kind word fused into a predicate; self-comparison; indefinite moved out of a negated subject; question word as glue; verbless fragments; `has` + participle; possessive with a bare type word; unrelated reading of a later indefinite never generated; definite over a list relation read as existential; names dropped in rendering; filter split off a counted plural; apposition as a new part) and 5 alias-list weaknesses (relation aliases carry no direction; person-only body-part aliases; `late` absorbing an adverb; comparison aliases with one target property; `years old` never matching after the tokeniser).
- Verdict on "the assembler's failure mode is rejection": "The claim does not hold."

Stated limits: one build, one alias generation, one adversary, one judge; attack key with debatable rows; the convergence classes depend on the first-blocker order chosen; oracle aliases and substitutions written after reading the misses (upper bounds for these statements, not estimates for unseen ones); construct labels are judgement; the miss-analysis probe files were not kept with the experiment.

### 3.14 Round 11 — conservation check and construction rules (experiments-round11.md; exp3/round11/…)

Question: nearly every wrong accept of rounds 8–10 lost, moved or reinterpreted a word that carried meaning; does a check independent of how a reading was produced remove them, at what cost, and what is left?

Method (safety-rules.md; implementation-report.md). **CONS**: computed from the statement text, the lexicon and the final tree only; every MODEL, LITERAL and CRITICAL item present the same number of times with the same polarity (repetition counted for things; presence and surplus for properties and values), every name a name in the tree, an UNKNOWN word rejects; a tree member the text did not name is allowed only where the model leaves no choice (single relation, single-property value, only money property with an amount, naming property, only date property). **FIX**: relation-verb direction; modifier attaches to the noun it follows; possessive + kind word introduces a related thing; no self-comparison; indefinite stays inside a negated subject; every part needs a verb; questions, commands, conditionals and `has` + participle rejected; naming forms (`Globex is a company`, `the pet Max`, `pet "Max"`, `Max, a pet,`). Six model-independent general-English entries added under FIX (`N dollars`, `N years old` tokenising, number words to ninety-nine, `its own`, `inclusive` after `between`, `equal`). Configurations (a) `ALL,ASM` (round 10 as is), (b) + CONS, (c) + CONS + FIX; round 10 alias files; no variations. Deviation from the specification: a reading that fails is not discarded but still counts as a reading (statement rejected, no other layer asked).

Inputs and status:

| Set | Size | Status | Judged by |
|---|---|---|---|
| Earlier sets (development, round 9 held-out, round 8, 9 and 10 attacks) | 1,117; 557; 316; 380; 315 rows | in-sample for the fixes ("corrected … three measurement rounds") | earlier judgements; changed rows by the implementer |
| Fresh statements | 30 new intents (R01–R21 conditions, R22–R30 facts), six blind writers (three FREE, three SCHEMA), 360 a/b + 60 near-misses (420) | unseen; intents written by a model from the least-used parts of the models | independent judge from the trees (judgement-r11.md) |
| Fresh attack set | 196 attacks (127 ACCEPT, 69 REJECT) + 52 controls | blind: written from the specifications and alias lists alone (attacks-notes.md) | same judge |

In-sample (implementation-report.md):

| | (a) | (b) | (c) |
|---|---|---|---|
| Development key-tree hits (960) | 782 | 762 | 764 |
| Round 9 held-out key-tree hits (480) | 261 | 254 | 317 |
| — conditions (336) / facts (144) | 224 / 37 | 217 / 37 | 222 / 95 |

- 97 earlier judged wrong or ambiguous accepts (65 wrong, 32 ambiguous): 46 already rejected in (a) (they needed variations not loaded); of the 51 accepted in (a), CONS removes 10 (2 of them re-accepted in (c) with the intended reading through naming), FIX removes 20, 4 others get a different reading, 17 remain; 74 rejected in (c) in all.
- Cost in (c): 20 development and 7 held-out key-tree hits lost (net −18 and +56 with gains); judged-right accepts lost 12 (round 9 attacks), 5 (round 8), 1 (round 9 held-out), 1 (round 10 set B).
- Literal "a reading that fails is discarded": 6 new accepts, all wrong on the implementer's reading.
- 82 statements newly accepted in (c), not independently judged.

Fresh statements (experiments-round11.md; judgement-r11.md):

| Key-tree hits | Canonical only | Round 9 stages | (a) | (c) |
|---|---|---|---|---|
| All (360) | 130 (36%) | 175 (49%) | 213 (59%) | 212 (59%) |
| Conditions, SCHEMA (126) | 94 | 104 | 105 | 101 (80%) |
| — first choice (63) | 54 | 56 | 56 | 55 (87%) |
| Conditions, FREE (126) | 14 | 31 | 44 | 38 (30%) |
| — first choice (63) | 12 | 22 | 28 | 25 (40%) |
| Facts, SCHEMA (54) | 13 | 24 | 41 | 46 (85%) |
| Facts, FREE (54) | 9 | 16 | 23 | 27 (50%) |

| Judged (420 fresh; 196 + 52 attack) | Fresh (a) | Fresh (c) | Attack (a) | Attack (c) |
|---|---|---|---|---|
| Accepted | 294 | 276 | 51 | 41 |
| Right | 276 | 271 | 34 | 31 |
| Wrong | 16 | 5 | 14 | 10 |
| Ambiguous | 2 | 0 | 3 | 0 |
| Wrong / accepted | 5.4% | 1.8% | 27.5% | 24.4% |

- Fresh: 11 wrong accepts removed — 3 by CONS (dropped names), 8 free-definite readings by a gap in CONS's word list (`in`), which "re-admits all 8" if closed first; 2 ambiguous removed by FIX 3.3. 19 right accepts lost (17 CONS implementation gaps, 2 FIX 3.3 on `has arrived`); 14 gained (13 through naming). By-design gain: 5. Every row accepted in both configurations has the same tree.
- Remaining 5 fresh wrong accepts: 4 free definites (Y2-R06-b, Y3-R06-a, Y3-R06-n, Y5-R15-b), 1 coordination split (Y2-R29-a).
- Attacks: removed 5 wrong (N084, N142, N145, N159, L037) and 3 ambiguous (N011, N028, N112); lost 3 right (N118, L030, L032; all CONS gaps); added 1 wrong (N148, FIX 2.3). Expected-ACCEPT attacks in (c): 8 right, 4 wrong, 115 rejected (construct 53, unknown word 50, fix rule 7, ambiguity 3, conservation 1, crash 1). Expected-REJECT: 6 wrongly accepted, 63 rejected. Controls: 23 of 52 accepted, all right; 29 rejected.
- Conservation discarded a correct reading in 3 of 5 attack rows where it fired and 17 times on the fresh set, all implementation gaps; the adversary's predicted failure (English says something once and means it twice) was not exercised.
- Key: under (c) the key's own statements for R08, R19 and R30 are rejected (`in` unknown; `except` not read).
- Seven remaining weaknesses: free definites; coordination collapsed or detached; no consistency check; capitalised names absorbed as value words; name re-typed or member forced past a type word; conservation implementation gaps; FIX over-rejection.

Stated limits: one build and one run per writer; single adversary and judge; fresh intents written by a model; no fix under "What remains" implemented or re-attacked; three key items cannot be accepted under (c), lowering its hits by up to 18 statements.

---

## 4. Claims and their support

Classes: **HO** = confirmed by experiment on held-out or adversarial data; **IS** = confirmed in-sample only; **CODE** = by code reading; **ARG** = by argument or literature only; **REV** = contradicted or revised.

### 4.1 Current claims

| # | Claim | Class | Support (file) |
|---|---|---|---|
| C1 | A model given the schema can write rules that the checker accepts with correct or near-correct meaning | IS (partly independent) | Round 3: 55 of 60 correct/minor by an independent judge, test set by an agent blind to syntax; prototype matcher, one run |
| C2 | Robustness comes from generate, parse, reject, regenerate (D1) | ARG + partial IS | Round 3 loop with prototype (56 → 60 accepted; 3 suggested rewrites would invert negation); "The reject-and-retry loop against a real parser has not been run" (D1) |
| C3 | Style guide matters more than matcher flexibility (D1, D24) | IS (round 8) + HO (rounds 9, 10, 11) | Round 8: SCHEMA a 62% vs FREE a 42%; round 9 held-out: SCHEMA conditions 92% vs FREE 36%; round 11 fresh: canonical checker alone SCHEMA conditions 94 of 126 vs FREE 14 of 126, full stack (c) 101 of 126 (80%) vs 38 of 126 (30%) |
| C4 | Outline outside, one flat clause per line inside (D2) | IS | Round 1 exp 2 (21 tests); round 2 §B 105 of 116, 0 mis-binds (corpus from authored files, independent of the code author); rejected alternatives ARG + literature (E11, E12, E35, E6) |
| C5 | Lexicon derivable from the model with few overrides (D3) | IS | Round 1 exp 1: no word overrides, one type override, small hand-made model; acronyms and irregular plurals "Untested" in round 1; spec §12 "acronym splitting" not exercised |
| C6 | Number and agreement tables remove wrong accepts; strict agreement safe (D3) | IS | Round 5: 7 of 26 and 3 of 35 → 0; strict 0, loose 11 |
| C7 | Complete match + all alignments + uniqueness after typing closes silent mis-binding (D4) | IS | Round 1: 100/100 (raw 90, 4 wrong accepts); round 2: 259 of 263, 0 wrong; round 4: 506 clauses, 482 one tree, 24 none, 0 more |
| C8 | Uniqueness after typing is the mechanism, not a safety net | IS | Round 1: 83 of 100 clauses matched >1 shape structurally |
| C9 | Shapes partitioned by subject type keep uniqueness | IS (partitioned case only) | Round 2: 13 → 30 shapes kept 100/100; "Unpartitioned case not measured" |
| C10 | Rule path is a new mode of about 140 lines beside the existing one; existing tests unchanged (D4) | IS + CODE | Round 4: 141/63→66/115→116 tests pass |
| C11 | Regex tier, keyword filter, trie, scores, CollisionDetector, traces, lemmas are wrong or not meaningful for typed shapes | IS | Round 4 measurements over 506 clauses |
| C12 | Enumeration cost acceptable (< 1 ms; step cap needed) | IS | Round 2: 455 / 1127 calls; round 4: 237 / 1,092 steps, 8.5 µs, 29 ms adversarial line |
| C13 | Equivalent trees must be normalised before counting (D4, spec §7) | IS + HO | Round 8: 63 equivalent-tree rows; round 9 FP stage; held-out still 8 SCHEMA misses from un-unified forms (miss-analysis-h2) |
| C14 | One phrase grammar against an expected type (D5) | IS | Round 2: 100/100 and 112/116; aggregate sub-grammar "specified, not built" |
| C15 | Descriptor needs unit, currency, comparable identity (D6) | IS | Round 2 §D (10 mutants missed with cents as dollars); §C.3 ordering chain |
| C16 | Consumer contexts expose different fact models; accessor per context (D6) | CODE | code-verification.md; expression probe adds descriptor requirements (IS) |
| C17 | Descriptor and reflection provider | not built | D6 "The descriptor itself has not been built" |
| C18 | Articles, letter labels, block scope (D7) | IS | Round 2: letters unprompted; 3 mis-binds fixed by label rule; exp 2 parser |
| C19 | A same-line back-reference binds to the thing introduced on that line | IS (round 9 in-sample) / HO partial | Round 9: 20 round 8 wrong accepts removed; attacks CTX step 9 of 12 accepted right, 3 ambiguous present. Decided in D7 after round 11: same-line binding adopted, the wider context rule withdrawn (a definite with no antecedent resolves through the single model relation or is rejected; D7, D26; provisional, not built or re-attacked) |
| C20 | Second unlettered `a <type>` should be rejected unless `another` | ARG (from HO failure) | Attacks W9 (A176, A177, A281 ambiguous accepts) |
| C21 | Firing: for-each only if an action refers to it (D8) | IS (hand-written DRL) | Round 2 §C.2 (3 vs 1); generator not extended |
| C22 | Drools compile rules: any-of → exists(or), identity re-match, distinctness, ordering chain when symmetric, count node (D9) | IS (hand-written DRL) | Round 2 §C.1–C.3; "specified, not yet implemented in a generator"; symmetry detection not built |
| C23 | Typed tree authoritative; three-state lifecycle; fail-closed load (D10) | ARG | D10 "By argument only. Tree to text rendering and reload have not been exercised" |
| C24 | Variation admission is a plug-in point (D11) | CODE + ARG | Reuse points by code reading |
| C25 | Variations only for one-clause synonymy (D11 revision) | IS + HO | Round 8: 288 of 504 multi-clause; 24 of 433 seeds fired; adversarial 5 of 28 unsafe. After rounds 10–11: only exact-statement entries admitted automatically; anything that generalises goes to review (D11) |
| C26 | No new durable stores now (D12) | ARG | "By argument only" |
| C27 | One in-process evaluator suffices for boundary examples (D13) | IS | Round 1 exp 4 (171 mutants, ms/rule); expected cases "by argument only" |
| C28 | Typical case + boundary row per condition loses no killable mutant (D14) | IS | Round 2 §D, 12 rules; readability judged by experimenter only |
| C29 | Actions channel preserves all actions in order (D15) | IS (raw session) | Round 2 §C.5; ganglion change "specified, not yet made" |
| C30 | Window form by session mode; temporal operators for sequences; inline window cap (D16) | IS | Round 2 §C.4 + reproducer |
| C31 | Sequencing modelled on Esper (D17) | ARG + literature | "By argument and corpus survey"; one exploratory probe; status provisional |
| C32 | DRL text target via `programmaticRules` (D18) | IS + CODE | Round 1 exp 2; placement by code reading |
| C33 | Single clause compiles mechanically to an MVEL subscription filter (D19, spec §9) | IS | Expression probe: 50 of 55, 129 of 129; one model, hand-built non-null events; expression-language compilation "has not been exercised" (D18, written before probe) |
| C34 | Experiment-led decomposition into five sub-projects (D19) | ARG | "By argument, supported by the corrections the experiment sets forced" |
| C35 | Critical words exact with closed equivalences; content verbs by generated forms; no lemma (D20) | IS | Round 5: 27/27, 11/11, 1,383 checks; "Generated verb forms were specified from that result, not separately measured" |
| C36 | Attribute statements by typed constituents with guards (D21) | IS; guards untested | Round 5 §D: 21/21, 3 wrong accepts; guarded form not re-run; status provisional |
| C37 | Generate-and-test within an item for pronouns and names (D22) | IS (+ partial HO) | Round 6: 100 / 2 / 2 on 104 own probes; 336/336; attacks show L1 pronoun gender-blind (A249) and REF into negation (A247) |
| C38 | Model normalisation is reliable; model ambiguity detection is not; any-flag-asks beats voting (D23) | IS (constructed set, one run) | Round 7: 0 of 207 changed; 45/45 declines; majority 5 missed vs 2; triggers "derived from the misses and have not been run" |
| C39 | Run-time layering with no model in the match; a miss is unmatched for that occurrence and normalised outside the match (D24, D11) | IS + HO | Round 8 measurement; round 9 held-out 49% → 92% SCHEMA conditions |
| C40 | Pre-pass safety | HO (shows residual risk) | Held-out: 2 wrong in 274; attacks: 7 new wrong + 3 new ambiguous in 192 |
| C41 | Rules of construction (account for every word; generate every scope; restricted context rule) | ARG (derived from HO failures); partly HO as round 11's CONS and FIX within the full stack | "not yet implemented or re-attacked" (D24) for the schema tier on its own; round 11 built them as CONS and FIX (fresh wrong accepts 16 → 5, 3 of 11 removals by design; attacks 14 → 10); restricted context rule withdrawn (D26) |
| C42 | No ambiguity as single governing rule | IS (round 6) + HO limit | Rounds 8 to 11: every wrong accept was a unique reading (D26); principle "does not protect against a layer that produces one wrong reading" |
| C43 | Adding text or model members may reject but never change meaning of accepted text | IS, with one break | Round 6: 5 additions → rejections; one break (`Rex has a red coat`) fixed by counting checker-ambiguous readings |
| C44 | Mechanical run-time share should rise over time (governing principle) | ARG | No longitudinal measurement |
| C45 | Normative layer shares the matcher's weaknesses | IS (probe) | Normative probe: 17 of 100 wrong, 14 at 1.0; "Under investigation; not yet a decision" |
| C46 | Drools defects (window > Integer.MAX_VALUE ms; shared `or` binding crash) | IS | Round 2 §C.4, §C.6; not yet reported |
| C47 | Two subscription-engine corrections suffice (spec §9) | ARG | Spec §12: "the two engine corrections" not exercised |
| C48 | Type-driven assembly matches more unseen statements than the round 9 rule stages (D25) | HO (one unseen set) | Round 10: 238 against 211 of 480 (assembler alone, no aliases); FREE first-choice conditions 48 against 43 of 84 |
| C49 | Assembly has fewer parts than the rule stages (D25) | ARG | Stated in round 10 and D25; no size measurement recorded |
| C50 | Coverage for writers without the schema does not converge on a vocabulary list (D25) | HO + judgement | miss-analysis-r10.md: 30 of 219 misses need entries only; 173 need a construct; ceiling for entries alone 287 of 480 (FREE 101 of 240), measured with entries written after the misses; 5 of 20 entries (25%) transfer between halves |
| C51 | Coverage may converge at the level of constructs | ARG | 12 of 21 constructs recur across halves, by the analyst's labels; "plausible, but it is not shown here" |
| C52 | "Exactly one reading" plus "every word classified" is not sufficient for safety | HO | Round 10: 14 of the assembler's 33 accepts under attack wrong or ambiguous; 4 of 4 held-out non-key accepts wrong |
| C53 | An independent check on the result removes wrong accepts produced by several layers (D26) | IS + HO | Round 11: CONS removed 10 of 51 earlier wrong or ambiguous accepts (in-sample); fresh: 3 of 11 removals by design, 8 through the `in` gap; attacks: CONS 2 (N145, L037) |
| C54 | Conservation never adds an accept, provided a failing reading rejects the whole statement (D26) | IS (implementer's reading) | Round 11: the literal "discard" form produced 6 new accepts, all wrong on the implementer's reading; with a failing reading counted, CONS and the FIX tree checks only turn accepts into rejects |
| C55 | Conservation is necessary and not sufficient | HO | Round 11: 4 of 5 remaining fresh wrong accepts are free definites (every word present); coordination split (Y2-R29-a) passes |
| C56 | Construction rules are not purely subtractive | HO | Round 11: FIX 2.3 added 1 wrong accept under attack (N148); naming forms gained 14 right fresh accepts (13 through naming) |
| C57 | The flexible tier is not fit where a wrong reading has consequences (D25, D26) | HO | Round 11 (c): 10 of 41 attack accepts wrong (24.4%); 5 of 276 fresh accepts wrong (1.8%) |
| C58 | Forms stating a name's type recover fact statements | IS + HO | Round 11: round 9 held-out 261 → 317 of 480, facts 37 → 95 of 144 (in-sample); fresh facts SCHEMA 41 → 46 of 54, FREE 23 → 27 of 54 |
| C59 | "No invented things" and a consistency check close most of the residue (D26) | NT | Specified from the round 11 residue; not built |
| C60 | Coverage on fresh statements: SCHEMA conditions 80–87%, FREE conditions 30–40% | HO (one set; harder intents) | Round 11 (c): 101 of 126 and 55 of 63 first choice; 38 of 126 and 25 of 63 first choice |
| C61 | Exact-statement entries are safe to admit automatically (D11) | ARG + IS | Error confined to one statement; round 7: 0 meaning changes in 207 normalisations; not attacked; how often statements repeat is not measured |
| C62 | Matching in strictness tiers selected per namespace (D25) | ARG | Only the canonical (strict) tier is called fit where a wrong reading has consequences (round 11 finding 3) |

### 4.2 Claims reversed or revised during the work

| Earlier claim | Reversed / revised by | Evidence |
|---|---|---|
| Reuse the existing best-match matcher with a score threshold | Round 1 exp 1; round 4 | 90 vs 100; 4 raw wrong accepts dropped text; 22 of 23 rejected clauses scored above 0.5 |
| Greedy capture with a name lint | Round 2 §B | Lint forbids 9–17 of 63 names; enumeration 259 vs 249 |
| Strict completeness from `matchWithTrace` alone | Round 2 §B | Works (0 in 14,202) but fragile; `complete` flag on trace recommended |
| Lemma comparison of literals (also D9 in the reviewed log) | Rounds 1, 2, 5 | Erases tense; accepts "is great than"; 6 wrong accepts on content verbs; 23 of 71 forms mis-lemmatised |
| Exact-match-only literals | Round 5 §C (D20) | 1 of 27 paraphrases vs 27 of 27 with three classes |
| Lexicon plurals by "+s"; singular/plural unchecked | Round 5 | 7 of 26 plural probes wrongly accepted before tables |
| Pronouns not supported (D7 original) | Round 6 → D22 | Amended: pronouns accepted within an item when one reading remains |
| Fixed rule "a pronoun means the subject" | Round 6 | 8 wrong accepts in 104 vs 2 with generate-and-test |
| Optional "it/its" when one referent in scope | Round 5 | Silent change of meaning when a line was inserted |
| Pronoun candidates from earlier lines | Round 6 | Inserting a line changed `its amount`, accepted both times |
| Discard a reading the checker finds ambiguous | Round 6 | `Rex has a red coat` changed meaning under two model additions |
| Firing once per combination of everything conditions introduce (schema v1) | Round 2 §C.2 → D8 | 3 vs 1 firings |
| Epoch-ms comparisons everywhere, no temporal operators (reviewed log D18) | Round 2 §C.4; decision-review-assessment.md | Only inline window defective; timeouts need temporal operators |
| Operator-flip and enum-replace mutants (reviewed log D7; round 1) | Round 1 exp 4; round 2 §D | Enum-replace "noise"; operator-flip dropped |
| Typical case + one at-limit neighbour | Round 2 §D | Loses mutants on 11 of 12 rules |
| Deterministic layer alone must carry all tolerance | Governing principle "Models at authoring time"; round 7 | Normalisation 0 of 207 changed meaning |
| A single model as ambiguity gate; majority vote | Round 7 | Smaller models missed 7 of 55, largest 2; majority 5 missed, 14 clear lost |
| Automatic admission of variations as default (D11) | Round 8 adversarial → D11 after rounds 10–11 | 5 of 28 learned and 10 seed variations wrong; all passed checks; default was then review or exact-wording only; decided after rounds 10–11: exact-statement entries admitted automatically, anything that generalises (aliases, patterns) through review |
| Variations as main source of coverage | Round 8 | 288 of 504 multi-clause; 24 of 433 seeds fired; +22 from seeds vs +47 learned |
| Context rule adds `there is a <type>` for any unintroduced `the <type>` | Round 8 (20 wrong accepts) → round 9 CTX → post-round-9 rule → withdrawn after round 11 (D26) | Further wrong/ambiguous accepts (A247, A264, A260, A274, A276); round 11: 4 of 5 remaining fresh wrong accepts and the 8 hidden by the `in` gap. Replaced by "no invented things" (resolve through the single model relation or reject; not built) |
| Pre-pass coverage for writers without the schema | Round 9 held-out | 20% → 36%; 108 misses in 24 categories; scope narrowed to schema-holding writers; these writers moved to type-driven assembly (D25), which does not converge either (rows below) |
| In-sample rates as decision basis | Round 9 | 80% in-sample vs 45% held-out overall |
| Diagnostic repair suggestions are safe | Rounds 3 and 5 | "is no less than $500" → "is less than $500"; none-of diagnostic inverted meaning |
| Typed-constituent fallback unguarded | Round 5 §D | 3 wrong accepts set the guards |
| Canonical sentences go stiff with depth (Herzig & Berant) | D6-risk-mitigations.md corrections | Paper measures distribution mismatch, not readability |
| Catala: "2 of the 7 lawyers" | D6-risk-mitigations.md | 18 law graduate students, not practising lawyers; "lacks the rigour of a scientific user study" |
| Gherkin: identical step text bound to different definitions drifts | D6-risk-mitigations.md | Preprint does not resolve steps to definitions; no causal evidence of harm |
| Direct human editing as supported path; seven-state lifecycle; grammar and rule stores; three admission classes, K = 3, re-parse per admission; reference interpreter; RuleIntent API; golden corpus first; selection defaults stored in trees | decision-review-assessment.md | Rejected as without experimental basis (now D1, D10, D12, D11, D13, D15, D19, D17 alternatives) |
| Chart parser with feature unification; typed mixfix grammar | D2, Superseded approaches | By argument: outline carries recursion |
| "Reuse the existing template-registry tiers" (Constraints) | Round 4 | Holds for template model, syntax, compile step, tokenizer; not for tiers, scoring, collision detection, traces |
| Reachable rate for free phrasing "realistically 80–88%" (round 8 estimate from classification) | Rounds 9–11 measured | Unseen SCHEMA conditions 154 of 168 (92%, round 9), 104 of 126 (83%, round 9 stages on the round 11 set), 101 of 126 (80%, full round 11 stack); FREE conditions 60 of 168 (36%, round 9), 38 of 126 (30%, round 11); FREE first choice 52 of 84 (62%, round 10), 25 of 63 (40%, round 11) |
| Seven further admission checks as the route to automatic admission of variations (round 8) | D11 after rounds 10–11 | Never built or attacked; automatic admission is limited to exact-statement entries; generalising entries go to review, and the seven checks remain an open item for them (decisions.md Open items) |
| "The assembler's failure mode is rejection, not a wrong reading" (round 10 hypothesis) | Round 10 judgement | 14 of the assembler's 33 accepts under attack wrong or ambiguous (42%); all 4 held-out accepts with a non-key tree wrong; "The claim does not hold" (judgement-r10.md) |
| Coverage for writers without the schema converges once misses reduce to vocabulary entries (round 10 claim under test) | Round 10 miss analysis | 30 of 219 misses need entries only, 173 need a construct; entries-alone ceiling 287 of 480 (FREE 101 of 240); 5 of 20 entries (25%) transfer between halves; "coverage for these writers does not converge on a list" |
| A conservation check is sufficient (the question of round 11) | Round 11 judgement | Conservation "is necessary and not sufficient": free definites and coordination splits keep every word; 5 of 276 fresh and 10 of 41 attack accepts wrong after CONS and FIX |
| A reading that fails conservation is discarded (safety-rules.md §1) | Round 11 implementation | 6 new accepts, all wrong on the implementer's reading; a failing reading now counts as a reading and rejects the statement (D26) |
| The construction rules only remove accepts | Round 11 judgement | FIX 2.3 built a new wrong accept under attack (N148) |

---

## 5. Open risks and untested parts

### 5.1 Not built

Model descriptor and reflection provider (D6); outline-to-DRL generator for D8/D9 compile rules (D9); symmetry detection (D9); aggregate sub-grammar (D5); actions-channel ganglion change (D15); tree-to-text renderer as a component (D10; spec §12); evaluator for expected cases (D13); seven proposed admission checks (D11, round 8; after rounds 10–11 automatic admission is limited to exact-statement entries, and the checks remain open for generalising entries under review); round 9 rules of construction (D24); trigger list for ambiguity (D23); fact form and name-typing form (Open items; name typing built only in the round 11 experiment code); human-approval admission strategy (D11, D18); subscription-engine corrections (spec §9).

### 5.2 Not measured or not run

- Reject-and-retry authoring loop against a real parser (D1; Open items).
- Unpartitioned shapes (D4).
- Generated verb forms (D20; spec §12).
- Guarded attribute-statement form (D21).
- Tree rendering and reload; fail-closed load (D10).
- Author-supplied expected cases (D13); evaluator vs compiled back end cross-check (D13 trade-off).
- Reader tests of boundary examples (D14; rounds 1, 2).
- Ambiguity triggers (D23).
- Expression compilation to RAS rules, Drools, JEXL; multi-clause; events (expression probe "Not tried").
- Reflection provider on real platform event classes; acronym splitting (spec §12).
- Run-to-run variance of any model (round 7 confidence; all rounds one run).
- Real author prose (round 7).
- Longitudinal rise of the mechanical share (governing principle).
- Whether a throwing filter stops other subscriptions; mvel3 lambda-registry setting.
- Primary documents behind D6-exploration findings not read in full.

### 5.3 Provisional or open (status in decisions.md)

Provisional: D7 (second-unlettered rejection and no-antecedent resolution not built); D17 (compile rules wait for Drools sequencing; semantics untested); D21 (guarded form not re-run); D23 (ambiguity triggers not run); D24 (construction rules not re-attacked); D25 (assembler; flexible tier not re-measured after D26); D26 ("no invented things" and consistency not built; conservation incomplete; not re-attacked). By argument only, not exercised: D10, D12, D13 (expected cases), D11's exact-statement default (with round 7 normalisation results; not attacked). D8: firing over time, episodes and re-arming not designed; rule chaining out of scope. Relation to the qhorus normative layer: under investigation, not a decision.

### 5.4 Open items (decisions.md, condensed)

Schema changes pending in schema v2.1 (`between` inclusive; a form typing a named thing; a form for stating facts; same-line reference); schema wording gaps (inclusive "at least N ago", literal dates, "the only", event noun without event clause); DRL forms for change clauses, reverse navigation and counts over all things of a type; contradictory state words and values accepted (D26 consistency check, not built); tokeniser cost (~60× matching); adjacent variables and typed-shape lint; diagnostics for author models (never drop a critical word; readings unusable at eleven); symmetry detection; collapsing boundary examples; pre-pass construction rules and re-attack; flexible tier additions and re-measurement; further admission checks for generalising entries (not a precondition of the exact-statement default); decision needed on whether a consumer may wait for a missed statement's normalisation for the current occurrence (the registry's adaptive fallback does so; excluded for rule and governance namespaces); storage, tenant and model-version scope of exact-statement entries and aliases; how often run-time statements repeat; gender-blind pronouns, one-word property matches across types, coordination split or collapsed, names read as value words; authoring loop against the real checker; Drools defects to report upstream (recorded in #1021).

### 5.5 Known weaknesses found under attack and not fixed

Round 8 variation weaknesses W1–W8 (dropped noun; ignored property word; invented pronoun; thing in date slot; owns → employer; belongs → L1 misreading; `for` vs `in`; property word ignored) and built-in L1 bugs (`Mark has the dog` → pet named Mark; L0 HAS binds any Customer relation). Round 9 attack weaknesses W1–W10 (negated-subject coordination; `among` dropped without type check; `<Name> has a <kind>`; single-scope coordination; pronoun into negation then context; perfect as state; gender-blind L1 pronoun; one-word property match; repeated unlettered indefinites; bridging definite from context). Held-out wrong accepts from rewrites that drop a restricting phrase (X2-H06-b, X3-H13-b) and event noun as standing fact vs trigger (X2-H10-b).

### 5.6 Spec open points (spec §13)

Diagnostics for author models ("high-capability design work"); rule-namespace tokeniser; adjacent variables; registration lint; contradictory state words; literal dates and inclusive "at least N ago"; module name.

### 5.7 Risks stated in principles and trade-offs

Normaliser changing meaning; ambiguity a model fails to flag (published results: judges skew towards acceptance); correlated errors when one model writes and validates (governing principle; D13); candidate generator must be generous — readings never generated are silent risks (singular "they", collective readings, animacy; D22, round 6); clause splitting is the riskiest deterministic step (D24); rules written for development wording produce wrong accepts on new wording, cost grows with rule count (miss-analysis-h2); model changes can reject stored text (re-validation required, D22); semantics may shift when Drools sequencing lands (D17); granularity declared too coarse silently misses errors (D14); MVEL typing and null handling block production use (expression probe); one-reading rule does not catch unique wrong readings (governing principle).


### 5.8 Added by rounds 10 and 11

- **Not built:** "no invented things" (a definite with no antecedent resolves through the single model relation or is rejected) and the consistency check (no two values for one single-valued member; a list relation and its inverse treated as one) (D26); a complete conservation word list and tree reading (`in`, `least`, `was`, `while`, `list`, `empty`; filters, `except`, `more_than_after`, `some`); coordination giving each conjunct the governing relation; a capitalised word after a type word read as a name; FIX 3.1 verb list covering model verbs and aliases; a fix for the N014 crash (judgement-r11.md §4). The assembler and the round 11 checks exist only as throwaway experiment code (experiment1015i, experiment1015j).
- **Not measured or not run:** the schema tier on its own with the construction rules, against a new blind attack set (D24); the flexible tier after the fixes above, on new statements and a new attack set (D25, D26, Open items); how often run-time statements repeat, which decides what exact-statement entries add to the mechanical share (D11, Open items); a second alias generation, adversary or judge for either round; convergence at the level of constructs (miss-analysis-r10.md).
- **Provisional or open:** D7 (rejection of a second unlettered thing and no-antecedent resolution not built or attacked); D24 (construction rules not implemented as such or re-attacked); D25 (assembler provisional; flexible tier off for consequential use until re-measured); D26 ("no invented things" and consistency not built; conservation word list and tree reading incomplete). The adversary's predicted conservation failure (English says something once and means it twice) was not exercised (judgement-r11.md §2).
- **Known weaknesses not fixed:** round 10 assembler weaknesses 1–14 and alias weaknesses A1–A5 (judgement-r10.md), of which round 11 addressed direction, attachment, possessive + kind word, self-comparison, negated-subject scope, questions, fragments, `has` + participle and name rendering in-sample; round 11 residue: free definites (Y2-R06-b, Y3-R06-a, Y3-R06-n, Y5-R15-b and 8 rows hidden by the `in` gap), coordination collapsed or detached (Y2-R29-a, N157, N086), no consistency check (N010, N148, N117, N141, N157), capitalised names as value words (N058, N117, N141), name re-typed or member forced (N146, N163, N150), and FIX over-rejection (N101, N103, N134, N178, L010; `has arrived`). 17 earlier judged wrong or ambiguous accepts remain under (c) (implementation-report.md).

---

## 6. Worked examples

1. **Single clause, accept and reject** (spec §1).
   Input `the customer has at least 3 overdue invoices` (root Customer) → tree `Count(Rel(root, Customer.invoices), filter = State(Invoice.status, overdue)) >= 3` → canonical text unchanged → MVEL filter. `the customer has at least 3 overdue invoice` → rejected, diagnostic naming the plural. Before the round 5 tables this plural mismatch was accepted with the same tree (experiments-round5.md §A/B).

2. **Outline and firing** (exp3/schema-v2.1.md, Example).
   ```
   Rule: escalate large or stale debts
   When all of the following hold:
   - a customer has an overdue invoice
   - any of:
     - the invoice total is over $10,000
     - the customer has had no payment in 90 days
   then:
   - escalate the customer to collections
   ```
   The action mentions only the customer, so the customer is acted on and the invoice only has to exist. Round 2 §C.2 observed 3 firings when bound vs 1 existential for a customer with 3 overdue invoices; compile form `exists ( … )`, any-of as `exists ( b1 or b2 )`, comparison on a bound fact as `Invoice( this == $invoice, total > 10000B )` (decisions.md D9; experiments-round1.md exp 2).

3. **Boundary examples, form D** (experiments-round2.md §D).
   ```
   TYPICAL CASE - fires: invoice (status OVERDUE, total $12,000); latest payment by the customer 67 days ago
     1   invoice status                   DRAFT: does not fire  |  OVERDUE: fires (as above)
     2a  invoice total                    $10,000: does not fire  |  $10,001: fires
   OTHER CASE (so that condition 2b decides) - fires: as typical, but invoice total $7,500; no payment by the customer
     2b  latest payment by the customer   90 days ago: does not fire  |  91 days ago: fires
   ```

4. **Compound item with names and pronouns** (experiments-round6.md).
   `Mark has brown hair, his eyes are blue and his age is 51. He has a pet dog.` →
   ```
   there is a person M
   person M's name is "Mark"
   person M's hair colour is brown
   person M's eye colour is blue
   person M's age is 51
   person M has a dog pet D
   ```
   Misspelt value: `'bule' is not an eye colour of a person; closest: blue` (rejected, never corrected).

5. **Ambiguity rejection** (experiments-round5.md §D; miss-analysis.md).
   `the person is brown` → rejected with both candidates (hair colour or eye colour). `Anna is inactive` (×8) and `Oscar is black` (×2) stay rejected because the people model has two readings (person or pet).

6. **Split pre-pass** (miss-analysis.md, SEPARATOR evidence; implementation-report.md SPLIT).
   W6-B01-b `There is an invoice. The total of the invoice exceeds $10,000.` was rejected in round 8 although the same lines joined with ` | ` are accepted at L0; round 9 SPLIT splits at `. ` / `;` into outline lines. NAME-OF: `The hair colour of Mark is brown.` failed with `unknown word ['mark']`, while `Mark's hair colour is brown.` was accepted; REF rewrites `the P of <Name>` → `<Name>'s P`.

7. **Wrong accept: same-line back-reference + context rule** (judgement-run1.md, Cause A).
   `a car's odometer is over the car's service mileage` → tree `new[$car#1; $car#2] gt($car#2.odometer, $car#1.service_mileage)`: two cars compared. 20 of 21 round 8 wrong accepts; removed in round 9 by CTX same-line binding (`there is a T | <line with the T>`).

8. **Wrong accept: introduction hoisted out of `not:`** (judgement-run1.md, Cause B).
   W5-B05-b `not: an account's balance is over $100` → `new[$account] not gt(balance, $100)` (some account with balance ≤ $100) instead of "there is no account with a balance over $100". Round 9 FP renders it `not{new[...] ...}` (implementation-report.md).

9. **Lemma and diagnostic hazards** (experiments-round5.md).
   Lemma matching accepted `a transfer is requesting` (voice erased), `a login fail`, `escalated the customer …`; the lemmatiser gave "escalates" → "escalat", "fails" → "fa". Mechanical repair suggestions inverted meaning: `is no less than $500` → suggests `is less than $500`; `is no longer active` → `is active`.

10. **Normative probe: trailing slot swallows conditions** (normative-layer-probe.md).
    `I approve this design only if the tests pass` → vote, subject "design only if the tests pass", score 1.0. `I approve this design, actually no I reject this design` → vote approve, 1.0. `Escalating to the security team is not needed` → escalate, 1.0. Correctly rejected: `I do not / can't / never … approve` forms, questions, reported speech.

11. **Unsafe learned variation: invented pronoun** (adversarial-report.md W3).
    Variation `LC-L333-1: is <n:number> (cm|...) tall => property = his height`. `Mark has a dog. The dog is white and is 40 cm tall.` → Mark's height is 40. It passed every admission check; the proposed check (i) "No invented words in bindings" would refuse it.

12. **Unsafe variation: dropped noun** (adversarial-report.md W1; attacks-judgement.md A102/A103).
    `LB-L004-1: <owner:thing> has a passenger whose category is <s:state> => thing = a <s> customer`. `The rental has a passenger whose category is gold.` → `$rental.renter[category=gold]` (rentals have no passengers). Same weakness in round 9 attacks: A102 `The rental has a gold customer among its drivers.` → the rental's renter is gold (CLAUSE:member drops `among its drivers`).

13. **Held-out wrong accept: rewrite drops a restricting phrase** (judgement-h2.md).
    X2-H06-b `An order placed within the last 7 days is for more than $500.` → accepted as "An order's amount is more than $500" (date condition lost by CLAUSE:money). X3-H13-b `the number of distinct customers among the product's orders is 50 or more` → `ge(count(distinct all_customers), 50)` (product lost). Source of the rule "a rewrite must account for every word" (experiments-round9.md, finding 3).

14. **Attack wrong accept: coordination under a negated subject** (attacks-judgement.md W1).
    A040 `No customer is suspended and has an overdue invoice.` → "no suspended customer exists; some customer has an overdue invoice" (the `none of: [all of: …]` scope lost). Proposed fix: never cut coordination when the first subject is quantified or negated.

15. **Missed ambiguity shared by all validators** (exp3/validation/judgement.md §3.3).
    Item 121 `Flag a person for review if they are not active and employed by an active company.` All three models called it CLEAR with R1 (person inactive AND employer active); the checker accepted every output. Other missed items: 4 `Report customers with up to 2 rentals.` (two models, both "at most 2"); 75 `If a customer's coupons are worth more than $200, …` (two models, both the sum). Basis for D23's "any flag asks" and deterministic triggers ("not" before a conjunction; boundary words; plural with a measure predicate).

16. **Assembler wrong accept: relation verb in whichever direction type-checks** (judgement-r10.md; exp3/round11/implementation-report.md).
    M046 `A person employs a company.` → "the company has the person as an employee" (ASM with the blind alias `employs`); M047 `A company works for a person.` gives the same tree. The relation alias carries no direction (alias weakness A1). Removed in round 11 by FIX 2.1 (a relation verb applies only from a subject whose type owns the relation) — in-sample, since the rule was written after reading these accepts.

17. **Fresh wrong accept that conservation cannot see: free definite** (judgement-r11.md §1, §4.1).
    Y2-R06-b `The invoice status is pending, and the customer's last payment date is later than the invoice's due date.` → `new[$customer#1; $invoice#1]`: some customer, unrelated to the invoice, has a last payment date after the due date. Accepted in both (a) and (c): every word of the text is in the tree. Same shape in Y3-R06-a, Y3-R06-n and Y5-R15-b (`the sensor`), and in 8 R08 / R19 rows (`the account`) removed in (c) only because `in` is unknown to the conservation classifier. Narrowest change: a `the <T>` with no antecedent resolves through the single model relation to a thing already present, or the statement is rejected (D26, "no invented things", not built).

18. **Fresh wrong accept: coordination split** (judgement-r11.md §1, §4.2).
    Y2-R29-a `Omar is the owner of Pepper and Mochi. Pepper's age is greater than Mochi's age.` → Mochi read as a person equal to Omar (`eq($person#1,$person#2)`, `$person#2.name="Mochi"`), Pepper owned by Omar, Pepper's age > Omar's age: `X is the owner of A and B` split as `X is the owner of A` + `X is B`. Conservation passes because every item is present once. Narrowest change: each conjunct takes the governing relation, or the statement is rejected.

Additional reproducer (experiments-round2.md §C.4), fails with `ExecutableModelProject`, builds with the classic compiler:
```
package repro;
declare Ping
    @role( event )
    id : String
end
rule "window over 24.8 days"
when
    not ( Ping() over window:time( 25d ) )
then
end
```

---

## 7. Discrepancies between files

| # | Item | File A | File B | Note | Resolution |
|---|---|---|---|---|---|
| X1 | Equivalent-meaning rows in round 8 run1 | experiments-round8.md: "62 further statements … about 45% (434)" | miss-analysis.md: "63 accepted rows … 434 / 960 = 45.2%"; decisions.md D4 and spec §7: 63 | 371 + 62 = 433, not 434; judgement-run1.md RIGHT-SAME = 62 (58 accepted-different + 4 nokey), miss-analysis counts 63 (41 + 13 + 5 + 4) | Open by design: both figures stated where used (D4; report §6.8, §13.4). |
| X2 | Round 8 context-rule wrong accepts | judgement-run1.md, D7, round 8, implementation-report.md: 20 | miss-analysis.md: 18 (`ACC-WRONG-CONTEXT`) | 18 are a/b; the other 2 are near-misses W4-T15-n, W5-T15-n (implementation-report.md). Total wrong in run1: 21 (judgement) | Resolved: 20 kept in decisions and report; the 2 extra are near-misses. |
| X3 | Round 8 baselines vs round 9 reproduction | experiments-round8.md: run0 349 (36.4%), run1 371 (38.6%) | implementation-report.md: run0-none 348 (36.2%), run0s-none-seed 369 (38.4%) | Explained there by timeouts (1,115 / 1,117 and 1,112 / 1,117 rows identical) | Resolved: round 8 figures used; difference explained by timeouts. |
| X4 | Held-out no-stage baseline | experiments-round9.md: SCHEMA conditions 82 (49%), FREE 34 (20%) ("none + variations") | miss-analysis-h2.md: SCHEMA "77 matches with no stages (h0)"; FREE "36 → 60" | Different baselines (h0 likely without variations); round 9's "gain of about 15 points" vs miss-analysis-h2's "14 points of 168" | Resolved: report and D24 use the primary file (82 / 34); the other baseline named once (report §6.9, §13.4). |
| X5 | Round 9 SCHEMA held-out share in D24 | decisions.md D24: "92% with it (83 of 84 first-choice phrasings)" | experiments-round9.md: 91% all stages, 92% all + variations; 83 of 84 for both | D24 quotes the with-variations figure | Resolved: D24 states 91% and 92% with the variation note. |
| X6 | D1 evidence citation | decisions.md D1 cites "experiments-round1.md (experiment 3)" for "36 intents from schema v1 … 25 / 7 / 4" | experiments-round1.md exp 3: 30 rules from schema v0, 16 / 8 / 6; the 36 / 25 / 7 / 4 figures are in experiments-round2.md §A | Figure and cited file differ | Resolved: D1 attributes 36 / 25 / 7 / 4 to round 2 §A. |
| X7 | Alignment cost | D4 / round 2: avg 455 alignment calls, max 1127 | round 4: mean 237 alignment steps, max 1,092 | Different harnesses (prototype vs real matcher) and units ("calls" vs "steps") | Resolved: D4 and report §10 give both, with units and harnesses. |
| X8 | Learned variations count | (an earlier figure of 27, referenced) | adversarial-report.md: "holds 28 admitted variations, not 27"; round 8 and D11: 28 | Corrected in the report itself | Resolved: 28 used everywhere. |
| X9 | Catala study participants | D6-exploration.md: "2 of the 7 lawyers" | D6-risk-mitigations.md: 18 law graduate students, not practising lawyers | Corrected by the later file | Resolved: corrected version used in the report (§3.3). |
| X10 | Herzig & Berant 2019 | D6-exploration.md: supports stiffness with depth | D6-risk-mitigations.md: measures distribution mismatch, not readability | Corrected | Resolved: corrected version used in the report (§3.3). |
| X11 | Gherkin drift | D6-exploration.md: "identical step text bound to different definitions drifts undetected" | D6-risk-mitigations.md: the preprint does not measure this | Corrected | Resolved: corrected version used in the report (§3.3). |
| X12 | Decision numbering | decision-review-assessment.md uses the reviewed log's numbers (e.g. D9 matching, D12 reference, D17 firing, D18 time, D7 variations) | decisions.md current numbering (D4, D7, D8, D16, D11) | Same topics, different numbers | Resolved: decision-review-assessment.md marked historical with old numbering (README). |
| X13 | Folder name | spec and issue-drafts.md: `research/…` (platform docs) | wksp: `explorations/…` | Same files under different folder names | Resolved: README and work notes name both locations. |
| X14 | Seed families attacked | D11: "10 of about 45 pre-seeded families" | adversarial-report.md: "about 45 families / 75 ids attacked"; "10 seed variations" | "Families" vs "variations" | Resolved: D11 says "10 seed families". |
| X15 | Expression compilation status | decisions.md D18: "Compilation to an expression language has not been exercised by an experiment" | experiments-round9-expression.md; D19 revision; spec §9: compiled and run | D18 evidence line not updated after the round 9 probe | Resolved: D18 evidence now cites the round 9 expression probe. |
| X16 | External corpus IBM count | external-rule-corpus.md header: IBM 29 | IBM ids run to IBM-30 | IBM-15 absent (ids "not contiguous") — consistent, noted for readers | Resolved: no change needed; noted for readers. |
| X17 | Round 11 in-sample breakdown of the 97 earlier wrong or ambiguous accepts | experiments-round11.md: "46 were already gone …, CONS removes 10, FIX 20 more, 6 are accepted with a different reading, 17 remain" (sums to 99) | implementation-report.md: of 51 accepted in (a), CONS 10 (2 of them re-accepted in (c) with the intent's reading), FIX 20, 4 others a different reading, 17 remain | The round 11 summary's 6 includes the 2 re-accepted CONS removals, so its categories overlap by 2 | Resolved: experiments-round11.md now gives 46 + 10 (2 re-accepted) + 20 + 4 + 17 = 97 from the implementation report. |
| X18 | Right accepts gained on fresh statements in round 11 | experiments-round11.md: "14 gained (naming)" | judgement-r11.md §1: 13 of the 14 through the naming rule; Y3-R21-b "is not a naming case" | research-report.md §8.4 uses 13 of 14 | Resolved: experiments-round11.md and report §4.10, §8.4 say 14 gained, 13 through the naming forms and 1 other. |
| X19 | Population of the round 11 fresh wrong-accept table | experiments-round11.md: "Fresh statements (a)/(c)" columns, after a hit table over 360 a/b statements | judgement-r11.md §1: 420 statements (360 a/b + 60 near-misses); Y3-R06-n is among the 5 wrong | Same counts; the round 11 table does not state its population. research-report.md states 420 | Resolved: experiments-round11.md states the population (420: 360 a/b and 60 near-misses; attacks 196 + 52 controls). |
| X20 | Round 10 in-sample figures | experiments-round10.md: "In-sample … the combination reaches 80.0%; the assembler alone 73.5%, and 96.9% for writers given the schema", placed after the alias results | exp3/assembler/implementation-report.md: "No alias file was used for any number here"; 96.9% is the assembler alone for SCHEMA writers (465 of 480); the combination gives 97.3% (467) | With the blind aliases (round 11 configuration (a)) the development set gives 782 of 960 (implementation-report.md, round 11) | Resolved: experiments-round10.md and report §6.12 say the in-sample figures are without aliases, give 96.9% / 97.3%, and give 782 of 960 with aliases. |
| X21 | Default admission of variations | decisions.md D11 (title "automatic only for exact-statement entries"; Open items: the seven round 8 checks "for generalising entries") | research-report.md §9 ("review, or exact-wording variations only (D11, open)"), §10 ("the default admission strategy is open (D11)"), §12 (next experiment 5, "Implement and attack the seven further admission checks before any automatic admission") | research-report.md §8.6 matches D11; §9, §10 and §12 predate the decided default | Resolved: report §8.6, §9, §10, §12 state D11 as decided; the seven checks are a possible route to widening, not a precondition. |
| X22 | Same-line reference and definites with no antecedent | decisions.md D7 (as revised): "Same line" and "No antecedent" are choices (provisional); the context rule is withdrawn | research-report.md §11 row "Round 9 rules of construction (… restricted context rule)"; §12 open design items: "introduce-and-refer on one line" | research-report.md predates the D7 revision; experiments-round9.md finding 4 is a record (note at its top) | Resolved: report §4.1, §8.5, §11, §12 state same-line reference and the withdrawal of the context rule as decided (D7, D26), "no invented things" as not built or re-attacked. |
| X23 | `between` inclusivity | exp3/schema-v2.1.md: not stated (experiments-round9-expression.md: "not stated in schema v2.1") | sub-project 1 spec §6: "`between` includes both bounds"; exp3/round11/implementation-report.md: "`between` is already inclusive in the schema"; decisions.md Open items: schema change pending | Decided outside the schema file; schema v2.1 not yet updated | Open by design: recorded as a pending schema change (decisions.md Open items; README). |
