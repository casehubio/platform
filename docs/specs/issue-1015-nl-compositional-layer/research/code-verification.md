# Code verification — assumptions checked against platform and ras

> **Later rounds.** Round 4 measured the reuse assumptions: the regex tier, scores and threshold, `CollisionDetector`, traces (`traceAll` agreed with the nearest-form diagnostic in 8–9 of 12) and `VariableConstraint` are bypassed on the rule path; what is reused is the template model, pattern syntax, compile step, index and tokeniser (`experiments-round4.md`).
> Automatic admission of learned variations was found unsafe in round 8; only exact-statement entries are admitted automatically (D11).

Status: subagent read of source files (IntelliJ index unavailable for slot clones; no exhaustive search). "Not found" results come from directory listings.

## Confirmed reusable

- Several patterns per template collapse to one template name (`TemplateDefinition.patterns`; `Matched.patternIndex`).
- Tier order in `NlpTemplateRegistry.matchInNamespace`: regex (first match wins, score 1.0), then structural candidates above `scoreThreshold` (default 0.5). `AdaptiveTemplateRegistry` adds embedding rescue (still structurally matched) and a model fallback.
- Variation learning exists: `AdaptiveTemplateRegistry.tryRegisterVariation` adds a model-suggested variation as a new pattern after variable-preservation and collision checks. `VariationSeedingService` / `LlmVariationSeeder` seed variations at authoring time.
- `matchWithTrace` gives per-element expected/actual (`CandidateTrace`, `ElementTrace`) — sufficient for rejection feedback.
- `CorpusQualityHarness` and `VariationFixture` give match-rate, field-mismatch, false-positive and collision reporting over fixtures.
- `VariableConstraint.metadata` (Map<String,String>) can carry slot-type or binding hints with no API change.
- `DefaultExpressionEngineRegistry` is keyed by type string; registering a new engine is open.

## Gaps and risks

- **Model fallback returns meaning directly.** `AdaptiveTemplateRegistry.adaptiveFallback` returns `Matched(patternIndex=-1, score=0.9)` using fields extracted by the model; only the template name is validated. Unsuitable for rules. Rule path must use the suggested variation only: register, then re-match structurally.
- **Collision detection is weak for a rule language.** `CollisionDetector` tests one synthetic instance per pattern, on demand; direct `register()` is unchecked; no template-against-template ambiguity check. Greedy capture plus first-match-wins can mis-bind overlapping clause shapes silently.
- **Match result is `Map<String,String>` throughout** (`MatchResult`, `Matched`, `ClassificationResult`, fixtures, `generate()`). `VariableConstraint` is sealed with String and Enum only. Cheapest route to typed nodes: a post-match binder keyed by (namespace, templateName) over the existing result, not a change to the registry's return type. Captures are raw text; value parsing (numbers, money, durations) is new code.
- **No domain-model descriptor.** `EventTypeDescriptor` / `EventFieldDescriptor` are flat with free-string type hints, no enum values, no entity references. No identifier-to-words splitter on the runtime path. The derived lexicon (D3) needs a new model descriptor.
- **Drools target is DRL text.** `DroolsGanglion` builds a KieBase from DRL strings (`DroolsGanglionConfig.programmaticRules`) via `ExecutableModelProject`, Drools 10.1.0, stream mode. No rule-builder entry point. No existing query usage or query-result plumbing; rule output goes through the `results` channel.
- **Two fact models.** Drools facts are CloudEvents plus extracted objects; `ExpressionRulesGanglion` and subscription filters evaluate over a Map.
- **Expression consumers are closed at the descriptor layer.** RAS YAML deserialisation and `GanglionDescriptor.Feature.fromYaml` switch on jq/mvel; `SubscriptionEngine.extractExpression` uses instanceof on the two evaluators. A new engine type needs small edits there.
- **Score threshold:** the 0.5 Matched/NearMiss threshold should be set explicitly (strict) for a closed clause language.

## Key locations

- platform/template-registry-api/src/main/java/io/casehub/template/registry/MatchingStrategy.java
- platform/template-registry/.../nlp/NlpTemplateRegistry.java (matchInNamespace 150-201)
- platform/template-registry-llm/.../AdaptiveTemplateRegistry.java (match 287-293, adaptiveFallback 516-533, tryRegisterVariation 552-563)
- platform/template-registry-llm/.../LlmAdaptiveFallback.java, VariationSeedingService.java
- platform/template-registry-api/.../CollisionDetector.java, CorpusQualityHarness.java
- ras/ras-drools/.../DroolsGanglion.java (168-199), DroolsGanglionConfig.java
- ras/runtime/.../ExpressionRulesGanglion.java, SituationDefinitionRegistry.java (432-457)
- platform/subscriptions/.../engine/SubscriptionEngine.java (151-177)
