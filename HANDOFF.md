# HANDOFF — casehub-platform

## Last Session

Built `PolitenessTextNormaliser` (#1072) — strips deferential hedging (please/could you/would you mind/excessive) to canonical direct form, classifies degree as `PolitenesDegree` (DIRECT/POLITE/DEFERENTIAL/EXCESSIVE). Key design: degree is pure data, no confidence math on the enum. Dual-path: `normalise()` for chain use, `analyse()` for callers needing the degree. 32 tests green. Filed #1143 for the degree→confidence wiring in `TemplateBackedIntentNormaliser`.

## Immediate Next Step

`work end` — #1072 is done on branch, ready to land.

## Cross-Module

- #1109 blocked: depends on slot 236 landing ReflexEvaluator, ReflexDecision, AgentEvent.ReflexResolved, TraceRecord, AgentSession.inject()
- #1093 wiring into CompositionStartupRecovery awaits slot 236

## References

- `.notes/.plan` — queue position 49/54, #1003 is next after landing
- `platform-api/src/main/java/io/casehub/platform/api/nlp/PolitenessTextNormaliser.java`
- `docs/specs/issue-1072-politeness-text-normaliser/2026-12-13-politeness-text-normaliser-design.md`
