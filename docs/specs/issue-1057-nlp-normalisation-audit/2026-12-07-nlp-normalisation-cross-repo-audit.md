# NLP Normalisation Engine — Phase 0 Cross-Repo Audit

Parent: casehubio/platform#1052

## 1. Audit scope

Six repos audited: platform, neocortex, agency, engine, life, connectors. Every class that transforms, classifies, scores, or matches natural language text is catalogued below by repo, tier, and function.

## 2. Inventory by repo

### 2.1 platform (most mature)

**Template matching cascade** — three tiers, progressively more expensive:

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Mechanical | `RegexTemplateCompiler`, `CompiledTemplate` | template-registry-api | Regex patterns with `${variable}` capture groups |
| Mechanical | `InMemoryTemplateRegistry` | template-registry-api | Iterates compiled patterns per namespace |
| Statistical | `SvoMatchingStrategy`, `StructuralMatcher` | template-registry-nlp-svo | Structural NLP matching: tokenise, lemmatise, align elements |
| Statistical | `LemmatisedKeywordFilter` | template-registry-nlp-svo | Keyword affinity pre-filter (threshold 0.3) |
| Statistical | `DiscriminationTrie` | template-registry-nlp-svo | Fast candidate narrowing at ≥100 patterns |
| Statistical | `OpenNlpTokenizer` | template-registry-nlp-svo | Apache OpenNLP: tokenisation, POS tagging, lemmatisation |
| LLM | `AdaptiveTemplateRegistry` | template-registry-llm | Full cascade orchestrator: regex → structural → LLM fallback |
| LLM | `LlmAdaptiveFallback` | template-registry-llm | LangChain4j ChatModel classification |
| Statistical | Embedding rescue path | template-registry-llm | Cosine similarity bypass when keyword affinity fails |
| LLM | `LlmVariationSeeder` | template-registry-llm | LLM-generated paraphrase variations |

**Rule language** — separate NL-to-AST pipeline:

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Mechanical | `ClauseChecker` | rule-language | Entry point: shape matching → phrase resolution → type checking |
| Mechanical | `StatementMatcher` | rule-language | Tiered router: STRICT → SCHEMA → FLEXIBLE |
| Mechanical | `ClauseShapes` | rule-language | ~40 clause shape patterns from the schema spec |
| Mechanical | `PreTokeniser` | rule-language | Pre-tokenise schema-like English (quotes, money, dates) |
| Mechanical | `WordClasses` | rule-language | Equivalence normalisation (explicitly avoids lemmas) |
| Mechanical | `Plurals` | rule-language | Singular/plural English morphology |
| Mechanical | `WordClassifier` | rule-language | GLUE/CRITICAL/MODEL/LITERAL/UNKNOWN classification |
| Mechanical | `PhraseResolver` | rule-language | Resolve slots against data model (properties, values, things) |
| Mechanical | `Assembler` | rule-language | FLEXIBLE tier: classify all words, reject UNKNOWN |
| Mechanical | `PrePassPipeline` | rule-language | 7-stage text rewrite pipeline for SCHEMA tier |

**Verification gates** (tree and text checks):

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Mechanical | `ConstructionRules` | rule-language | Direction, ownership, self-comparison, name consistency, indefinite scope |
| Mechanical | `StatementFormCheck` | rule-language | Question/command/conditional rejection, verb requirement, past participle |
| Mechanical | `TreeConservationCheck` | rule-language | Every text word accounted for in tree |
| Mechanical | `ConsistencyCheck` | rule-language | Contradictory single-valued assertions |
| Mechanical | `NoInventedThingsCheck` | rule-language | Definite references must have antecedents |

**Supporting infrastructure:**

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Mechanical | `Lexicon`, `LexiconBuilder` | rule-language | Model vocabulary: type/property/enum lookups |
| Mechanical | `CorpusLoader` | template-registry-api | YAML corpus file parser |
| Mechanical | `CollisionDetector` | template-registry-api | Cross-template/namespace collision safety |
| Mechanical | `CriticalWordTable` | template-registry-api | Word equivalences, contractions, verb forms |
| Mechanical | `LiteralProtectingTokenizer` | template-registry-nlp-svo | Decorator protecting quotes, dates, money from splitting |
| Mechanical | `ClauseBoundaryFilter` | template-registry-nlp-svo | Rejects matches crossing clause boundaries |
| LLM | `ClassificationCache` | template-registry-llm | TTL cache preventing redundant LLM calls |
| LLM | `CorpusVariationGenerator` | template-registry-llm | End-to-end corpus quality pipeline |
| Mechanical | `AdmissionCheckPipeline` | rule-language | Safety checks for LLM-generated variations |

### 2.2 neocortex (building blocks)

**ONNX inference layer:**

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Statistical | `OnnxInferenceModel` | inference-runtime | ONNX Runtime + HuggingFace Tokenizers JNI |
| Statistical | `NliClassifier` | inference-tasks | Entailment/neutral/contradiction via softmax |
| Statistical | `TextClassifier` | inference-tasks | Multi-label text classification |
| Statistical | `CrossEncoderReranker` | inference-tasks | Query-candidate relevance scoring |
| Statistical | `ScalarRegressor` | inference-tasks | Single scalar output (epistemic confidence) |

**Embedding infrastructure:**

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Statistical | `BgeM3Embedder` | inference-bge-m3 | Three-head: dense + sparse (SPLADE) + ColBERT |
| Statistical | `SparseEmbedder` | inference-splade | SPLADE sparse vectors with ReLU + log-saturation |
| Mechanical | `MatryoshkaMultiModalEmbedder` | inference-api | Dimension truncation decorator |
| Mechanical | `EmbeddingCache`, `CachingMultiModalEmbedder` | rag-cache | SQLite embedding cache |

**RAG pipeline:**

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| LLM | `LlmQueryExpander` | rag-expansion | HyDE hypothetical document generation |
| LLM | `StepBackQueryExpander` | rag-expansion | Abstract/general query reformulation |
| Mechanical | `TemplateQueryExpander` | rag-expansion | Mechanical LLM bypass via string template |
| Statistical | `QueryExpandingCaseRetriever` | rag-expansion | Decorator: fan-out multi-query, merge via RRF, drift detection |
| Statistical | `CrossEncoderRelevanceEvaluator` | rag-crossencoder | CRAG grading via cross-encoder |
| Statistical | `ColBertRelevanceEvaluator` | rag-api | ColBERT fallback for relevance evaluation |
| Statistical | `CorrectiveCaseRetriever` | rag-crossencoder | CRAG decorator: filter INCORRECT chunks |

**Term normalisation:**

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Statistical | `WordNetTermNormalizer` | knowledge-pipeline | WordNet synset lookup, domain-aware |
| Statistical | `StemmingTermNormalizer` | knowledge-pipeline | WordNet morphological processor |
| Statistical | `PhoneticTermNormalizer` | knowledge-pipeline | DoubleMetaphone fuzzy name matching |
| Mechanical | `NormalizingTextCacheKeyGenerator` | knowledge-pipeline | NFKC + lowercase + whitespace normalisation |

**Confidence scoring:**

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Mechanical | `CompositeConfidenceScorer` | cognition | Weighted average of multiple scorers |
| Statistical | `RecurringThoughtScorer` | mindmap-intelligence | Multi-symptom scoring: fixation → obsession → rumination |
| Statistical | `DefaultGraduationScorer` | mindmap-intelligence | Memory graduation decisions |
| Mechanical | `TemporalDecayScorer`, `VersionScorer` | rag-scoring | Post-retrieval score adjustments |

**Text similarity:**

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Mechanical/Statistical | `TextSimilarity` | cognition | Jaccard w-shingling + optional semantic cosine |
| Statistical | `TextSimilarityCorroborator` | mindmap-intelligence | Embedding cosine with keyword Jaccard fallback |
| Statistical | `EmbeddingTextSimilarity` | memory-cbr-embedding | CBR case matching via embedding cosine |

**Corpus management:**

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Mechanical | `CorpusStore`, `CorpusCatalogue`, `CorpusEntryStore`, `CorpusManager` | corpus-management-api | Full corpus lifecycle SPIs |
| Mechanical | `SqliteCorpusCatalogue`, `SqliteCorpusEntryStore` | corpus-management | SQLite implementations |

### 2.3 agency

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Mechanical | `ThresholdClassifySummariser` | summarisation-yaml | Expression-predicate-based text classification |
| Mechanical | `TieredContentSummariser` | agency-core | Routes to small/medium/large strategies by batch size |
| LLM | `LlmContentSummariser` | agency-core | LLM-backed summarisation (EDIT/APPEND modes) |
| LLM | `LlmSelectedRouting` | agency-core | LLM-driven agent routing |
| Statistical | `CbrAgentRoutingStrategy` | agency-core | CBR + trust-score agent routing |
| Mechanical | `ConfidenceThreshold` | agency-core | Judgment trigger on confidence drop |
| Mechanical | `MoodMapper` | speech-ws | PAD vector → mood label (octant classification) |
| Mechanical | `UtteranceSegmenter` | speech-ws | Regex-based sentence segmentation |

### 2.4 engine

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Statistical | `TrustCandidateClassifier` | ledger-core | 5-phase trust classification (BOOTSTRAP → EXCLUDED) |
| Statistical | `TrustWeightedImplementationRoutingStrategy` | ledger-core | Trust + workload blended scoring |
| Mechanical | `ExactMatchStrategy` | runtime-core | String equality capability matching |
| Mechanical | `SubsumptionMatchStrategy` | runtime-core | Vocabulary graph traversal for capability subsumption |
| Statistical | `CbrRetrievalService` | runtime-core | Full CBR: feature extraction, similarity, ensemble analysis |
| LLM | `LlmGoalFormationStrategy` | runtime-core | LLM-driven goal discovery |

### 2.5 life

| Tier | Class | Module | What it does |
|------|-------|--------|-------------|
| Mechanical | `LifeRoutingPolicy` | api | Trust routing threshold/margin config |
| Mechanical | `LifeTrustDimensions` | api | Trust quality floor constants |
| Statistical | `LifeCbrFeatureExtractor` | app | JQ-driven CBR feature vectors |
| Statistical | `LifeCbrSuggestionService` | app | CBR retrieval for life domain |
| Mechanical | `Urgency` | api | Deadline-based urgency classification |

### 2.6 connectors

**Voice SPI layer** (13 SPIs in `voice-spi`):

| Tier | SPI | What it does |
|------|-----|-------------|
| Statistical | `SpeechToText`, `StreamingSpeechToText` | Audio → text |
| Statistical | `TextToSpeech`, `StreamingTextToSpeech` | Text → audio |
| Statistical | `TextFilter` | Post-transcription text correction |
| Statistical | `VoiceActivityFilter`, `SpeechDenoiser` | Audio preprocessing |
| Statistical | `SpeakerEmbeddingExtractor`, `SpeakerDiarizationService` | Speaker identification |
| Mechanical | `EndpointDetectionPolicy`, `CorrectionStrategy` | Utterance boundary + correction |

**Sherpa ONNX implementations** (11 classes in `voice-sherpa`):

| Tier | Class | What it does |
|------|-------|-------------|
| Statistical | `SherpaOnnxSpeechToText` | Whisper-based batch STT |
| Statistical | `SherpaOnnxStreamingSpeechToText` | Zipformer streaming STT |
| Statistical | `KokoroTextToSpeech` | Kokoro multi-language TTS |
| Statistical | `GectorFilter` | DeBERTa grammar correction |
| Statistical | `PunctuationFilter` | Neural punctuation restoration |
| Mechanical | `FillerRemovalFilter` | Regex filler/stutter removal |
| Statistical | `CosineDistanceSpeakerRegistry` | Speaker ID via embedding cosine |
| Statistical | `CampplusSpeakerEmbeddingExtractor` | Speaker embedding extraction |
| Statistical | `SherpaOnnxDiarizationService` | Speaker diarization |
| Mechanical | `TranscriptNormaliser` | Regex transcript normalisation |

## 3. Duplication analysis

### 3.1 Text normalisation (highest duplication)

Five independent normalisation stacks exist:

| Stack | Repo | Techniques | Notes |
|-------|------|-----------|-------|
| `PreTokeniser` + `WordClasses` + `Plurals` | platform/rule-language | Rule-based: lowercase, contraction expansion, plural handling, equivalence tables. Explicitly avoids lemmas. | Tightly coupled to schema-like English |
| `OpenNlpTokenizer` + `LiteralProtectingTokenizer` | platform/template-registry-nlp-svo | OpenNLP lemmatisation + POS tagging. Protects literals. | General NLP tokenisation |
| `WordNetTermNormalizer` + `StemmingTermNormalizer` + `PhoneticTermNormalizer` | neocortex/knowledge-pipeline | WordNet synsets, morphological processor, DoubleMetaphone | Domain-aware term expansion |
| `TextSimilarity` | neocortex/cognition | Lowercase, strip non-alphanum, suffix stemming (-ing/-es/-s/-ed) | Crude but fast |
| `FillerRemovalFilter` + `TranscriptNormaliser` | connectors | Regex filler removal, digit-grouping normalisation | Speech-specific |

**Consolidation opportunity:** Stacks 2, 3, and 4 share the same goal (normalise text for matching) but use different techniques. A shared `TextNormaliser` SPI with pluggable strategies (lemma, WordNet, phonetic, regex) would eliminate this. Stack 1 (rule-language) is intentionally different — it avoids lemmas because they caused wrong accepts — and should stay separate. Stack 5 (connectors) is speech-specific and should stay separate but could consume the shared SPI for the parts that overlap.

### 3.2 Confidence scoring

Three independent scoring patterns:

| Pattern | Repo | Technique |
|---------|------|-----------|
| `MatchResult.score` + keyword affinity + LLM confidence | platform | Structural match ratio, keyword overlap, LLM-reported confidence |
| `ConfidenceScorer` + `CompositeConfidenceScorer` | neocortex | Weighted-average CBR confidence |
| `ConfidenceThreshold` | agency | Generic threshold trigger on a double |

**Consolidation opportunity:** The scoring SPIs are genuinely different concerns (template matching score vs CBR memory confidence vs agent judgment threshold). No duplication — each addresses a different domain. The `CompositeConfidenceScorer` pattern (weighted-average composition) is reusable infrastructure worth extracting to platform-api.

### 3.3 Embedding / similarity

| Pattern | Repo | Technique |
|---------|------|-----------|
| Embedding rescue + synonym learning | platform/template-registry-llm | LangChain4j EmbeddingModel, cosine similarity |
| `DenseEmbedder` + `MultiModalEmbedder` + `BgeM3Embedder` | neocortex | ONNX inference, dense/sparse/ColBERT |
| `EmbeddingTextSimilarity` | neocortex/memory-cbr-embedding | Cosine similarity for CBR |
| `CosineDistanceSpeakerRegistry` | connectors | Speaker embedding cosine |

**Consolidation opportunity:** Platform's embedding rescue uses LangChain4j's `EmbeddingModel`; neocortex has its own `DenseEmbedder`/`MultiModalEmbedder` with ONNX backing. These should converge: neocortex's embedding infrastructure is more capable (multi-modal, caching, fusion). Platform should consume neocortex's `DenseEmbedder` SPI rather than depending directly on LangChain4j.

### 3.4 CBR (Case-Based Reasoning)

| Pattern | Repo | Technique |
|---------|------|-----------|
| `CbrRetrievalService` + `FeatureExtractor` | engine | Full CBR: feature extraction, weighted similarity, plan adaptation, ensemble |
| `CbrAgentRoutingStrategy` | agency | CBR-based agent selection |
| `LifeCbrFeatureExtractor` + `LifeCbrSuggestionService` | life | Life-domain CBR feature extraction and suggestions |
| `EmbeddingTextSimilarity` | neocortex | CBR local similarity via embeddings |

**Consolidation opportunity:** Engine owns the core CBR engine. Agency and life are domain-specific consumers. Neocortex contributes the embedding-based similarity function. No duplication — this is a well-factored producer/consumer relationship.

### 3.5 Query expansion / variation generation

| Pattern | Repo | Technique |
|---------|------|-----------|
| `VariationSeeder` + `LlmVariationSeeder` | platform | LLM paraphrase generation with collision detection |
| `QueryExpander` + `LlmQueryExpander` + `StepBackQueryExpander` | neocortex | HyDE / step-back query reformulation |

**Consolidation opportunity:** Different concerns. Variation seeding produces training data for template matching. Query expansion reformulates retrieval queries. The LLM invocation pattern is similar (send prompt, parse response) but the prompts and validation are domain-specific. No consolidation needed.

## 4. Consolidation targets

### 4.1 Shared SPIs to create in platform-api

| SPI | Current locations | What it unifies |
|-----|------------------|----------------|
| `TextNormaliser` | platform (3 stacks), neocortex (3 normalizers), connectors (2 filters) | Pluggable text normalisation strategies: lemma, WordNet synset, phonetic, regex, rule-based. Each consumer picks strategies appropriate to its domain. |
| `SimilarityFunction` | neocortex (`TextSimilarity`, `EmbeddingTextSimilarity`), platform (embedding rescue cosine) | Unified similarity contract: `score(String, String) → double`. Implementations: Jaccard, cosine, edit-distance, composite. |

### 4.2 Consumers of shared SPIs (migration targets)

| Consumer | Current code | Migration |
|----------|-------------|-----------|
| platform/template-registry-nlp-svo | `OpenNlpTokenizer`, `LemmatisedKeywordFilter` | Consume `TextNormaliser` for lemmatisation; keep `StructuralMatcher` as-is |
| neocortex/knowledge-pipeline | `WordNetTermNormalizer`, `StemmingTermNormalizer`, `PhoneticTermNormalizer` | Become `TextNormaliser` implementations in a neocortex module |
| neocortex/cognition | `TextSimilarity` | Consume `SimilarityFunction`; contribute Jaccard/w-shingle as an implementation |
| connectors/voice-sherpa | `FillerRemovalFilter`, `TranscriptNormaliser` | Stay separate but optionally consume `TextNormaliser` for shared normalisation steps |

### 4.3 Code that stays (no migration needed)

| Code | Why it stays |
|------|-------------|
| platform/rule-language (`PreTokeniser`, `WordClasses`, `Plurals`, `Assembler`, `PhraseResolver`) | Intentionally avoids lemmas (empirically caused wrong accepts). Tightly coupled to schema-like English. Different design constraints. |
| platform verification gates (`ConstructionRules`, `StatementFormCheck`, etc.) | Tree and text safety checks specific to the rule-language pipeline. No other consumer. |
| neocortex ONNX inference layer (`OnnxInferenceModel`, task adapters) | Standalone inference infrastructure. No duplication. |
| neocortex RAG pipeline | Distinct concern (retrieval), well-factored SPIs. |
| neocortex corpus management | Document lifecycle, not text normalisation. |
| connectors voice SPI layer | Speech-specific. No overlap with text NLP. |
| engine CBR and trust routing | Well-factored. Agency and life are consumers, not duplicators. |

## 5. Migration plan

### Phase 1: Shared SPIs (platform-api, 0 dependencies added)

1. Define `TextNormaliser` SPI in platform-api: `normalise(String text) → NormalisedText` with `NormalisedText(String canonical, Set<String> variants)`
2. Define `SimilarityFunction` SPI in platform-api: `score(String a, String b) → double`
3. File issues for each

### Phase 2: Implementations (neocortex and platform, additive)

4. Move `WordNetTermNormalizer`, `StemmingTermNormalizer`, `PhoneticTermNormalizer` to implement `TextNormaliser`
5. Create a `LemmaTextNormaliser` wrapping OpenNLP lemmatisation (from platform/template-registry-nlp-svo)
6. Create `JaccardSimilarity`, `CosineSimilarity`, `EditDistanceSimilarity` implementations
7. File issues for each

### Phase 3: Consumer migration (platform and neocortex, breaking changes)

8. Platform template-registry-nlp-svo: replace direct OpenNLP calls with `TextNormaliser` injection
9. Neocortex cognition: replace `TextSimilarity` with `SimilarityFunction` consumption
10. Platform template-registry-llm: replace LangChain4j `EmbeddingModel` with neocortex `DenseEmbedder`
11. File issues for each

**Dependency ordering:** Phase 1 → Phase 2 → Phase 3 (strictly sequential within each phase; phases 2 items are independent of each other).

## 6. Phase 1 issues to file

| # | Issue | Title | Repo | Scale | Scope |
|---|-------|-------|------|-------|-------|
| 1 | platform#1058 | Define TextNormaliser SPI in platform-api | platform | S | Add interface + NormalisedText record to platform-api. Zero deps. |
| 2 | platform#1059 | Define SimilarityFunction SPI in platform-api | platform | XS | Add functional interface to platform-api. Zero deps. |
| 3 | neocortex#1306 | Implement WordNet TextNormaliser | neocortex | S | Adapt existing WordNetTermNormalizer to implement new SPI |
| 4 | neocortex#1307 | Implement Stemming TextNormaliser | neocortex | XS | Adapt existing StemmingTermNormalizer |
| 5 | neocortex#1308 | Implement Phonetic TextNormaliser | neocortex | XS | Adapt existing PhoneticTermNormalizer |
| 6 | platform#1060 | Implement Lemma TextNormaliser from OpenNLP | platform | S | Extract from template-registry-nlp-svo |
| 7 | neocortex#1309 | Implement Jaccard SimilarityFunction | neocortex | XS | Extract from TextSimilarity |
| 8 | neocortex#1310 | Implement Cosine SimilarityFunction | neocortex | XS | Extract from EmbeddingTextSimilarity |
| 9 | platform#1061 | Migrate template-registry-nlp-svo to TextNormaliser SPI | platform | M | Replace direct OpenNLP; keep StructuralMatcher |
| 10 | platform#1062 | Migrate template-registry-llm to DenseEmbedder | platform | M | Replace LangChain4j EmbeddingModel dependency |
| 11 | neocortex#1311 | Migrate cognition TextSimilarity to SimilarityFunction | neocortex | S | Replace inline implementation |
