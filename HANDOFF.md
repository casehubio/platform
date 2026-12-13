# HANDOFF — casehub-platform

## Last Session

Queue hygiene: closed 6 stale issues already landed on main (#547, #916, #847, #892, #931, #1003, #1033). Three implementations landed directly on main: Unix domain socket support for json-rpc step (#1073), restored InjectionResolver/StepRunner pipeline test coverage (#915), and `registerPromotedTemplate` on AdaptiveTemplateRegistry (#1093). Filed #1142 for Unix socket timeout gap found in review. #1109 is blocked on slot 236 landing reflex infrastructure.

## Immediate Next Step

#1072 PolitenessTextNormaliser — first real M/Med item in the queue. Fresh session recommended (topic change to NLP normalisation).

## Cross-Module

- #1109 blocked: depends on slot 236 landing ReflexEvaluator, ReflexDecision, AgentEvent.ReflexResolved, TraceRecord, AgentSession.inject()
- #1093 commit is on main (landed via earlier work-end) but wiring into CompositionStartupRecovery awaits slot 236

## References

- `.notes/.plan` — queue position 48/53, 5 open items remaining
- `yaml-step-runtime/src/main/java/.../JsonRpcPlugin.java` — socket support
- `template-registry-llm/src/main/java/.../AdaptiveTemplateRegistry.java` — registerPromotedTemplate
