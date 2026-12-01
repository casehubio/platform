package io.casehub.yaml.step.eval;

import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.UnifiedTemplateRegistry;
import io.casehub.yaml.core.condition.ConditionEvaluator;
import io.casehub.yaml.core.orchestration.ExecutionScope;
import io.casehub.yaml.core.orchestration.OrcChannel;
import io.casehub.yaml.core.orchestration.OrcSignal;
import io.casehub.yaml.core.resolver.VariableResolver;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.ResolvedMatchCase;
import io.casehub.yaml.step.catalog.ResolvedStep;
import io.casehub.yaml.step.catalog.TemplateMatchSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class StructuralStepEvaluator {

    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger(StructuralStepEvaluator.class.getName());

    private final ConditionEvaluator conditionEvaluator;
    private final ExecutionScope     scope;
    private final DecoratorChain     decoratorChain;
    private final io.casehub.yaml.core.runtime.SpeedMultiplier speedMultiplier;
    private final io.casehub.yaml.core.resolver.ObjectVariableSource resultSource;
    private final java.util.concurrent.ConcurrentHashMap<String, java.util.List<io.casehub.yaml.core.orchestration.OrcLatch>> stepLatches = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<String, QuorumTracker> quorumTrackers                                            = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Object>                                           injectedBindings;
    private final StepExecutionListener                                        listener;
    private final CaptureCollector                                             captureCollector;
    private final UnifiedTemplateRegistry                                      templateRegistry;
    private final io.casehub.yaml.step.runner.WaitProvider                     waitProvider;


    public StructuralStepEvaluator(ConditionEvaluator conditionEvaluator) {
        this(conditionEvaluator, null);
    }

    public StructuralStepEvaluator(ConditionEvaluator conditionEvaluator, ExecutionScope scope) {
        this(conditionEvaluator, scope, Map.of(), null, null, null, null);
    }

    public StructuralStepEvaluator(ConditionEvaluator conditionEvaluator, ExecutionScope scope, UnifiedTemplateRegistry templateRegistry) {
        this(conditionEvaluator, scope, Map.of(), null, null, templateRegistry, null);
    }

    private StructuralStepEvaluator(ConditionEvaluator conditionEvaluator, ExecutionScope scope, Map<String, Object> injectedBindings, StepExecutionListener listener, CaptureCollector captureCollector, UnifiedTemplateRegistry templateRegistry, io.casehub.yaml.step.runner.WaitProvider waitProvider) {
        this.conditionEvaluator = conditionEvaluator;
        this.scope              = scope;
        this.speedMultiplier    = io.casehub.yaml.core.runtime.SpeedMultiplier.identity();
        java.util.function.BiConsumer<String, io.casehub.yaml.plugin.api.Result> bgHandler = (name, result) -> {
            String msg = result instanceof io.casehub.yaml.plugin.api.Result.Failure f ? f.message() : "unknown error";
            LOG.warning("Background step '" + name + "' failed: " + msg);
            if (listener != null) {
                listener.onBackgroundFailure(name, result);
            }
        };
        this.decoratorChain     = new DecoratorChain(new DecoratorConfig(conditionEvaluator, speedMultiplier, scope, null, null, null, null, bgHandler));
        this.resultSource       = (scope != null) ? buildResultSource(scope.resultStore()) : null;
        this.injectedBindings   = Map.copyOf(injectedBindings);
        this.listener           = listener;
        this.captureCollector   = captureCollector;
        this.templateRegistry   = templateRegistry;
        this.waitProvider       = waitProvider;
    }

    public StructuralStepEvaluator withListener(StepExecutionListener listener) {return new StructuralStepEvaluator(this.conditionEvaluator, this.scope, this.injectedBindings, listener, this.captureCollector, this.templateRegistry, this.waitProvider);}

    public StructuralStepEvaluator withCaptureCollector(CaptureCollector captureCollector) {
        return new StructuralStepEvaluator(this.conditionEvaluator, this.scope, this.injectedBindings, this.listener, captureCollector, this.templateRegistry, this.waitProvider);
    }

    public StructuralStepEvaluator withWaitProvider(io.casehub.yaml.step.runner.WaitProvider waitProvider) {
        return new StructuralStepEvaluator(this.conditionEvaluator, this.scope, this.injectedBindings, this.listener, this.captureCollector, this.templateRegistry, waitProvider);
    }


    @SuppressWarnings("unchecked")
    public StructuralStepEvaluator withInjections(
            java.util.List<io.casehub.yaml.core.annotation.InjectionBinding> bindings,
            io.casehub.yaml.core.annotation.InjectionResolver resolver) {
        Map<String, Object> injected = new java.util.LinkedHashMap<>();
        for (var binding : bindings) {
            Object resolved = resolver.resolve(binding.typeName(), binding.qualifiers());
            if (resolved == null) {
                throw new IllegalStateException(
                        binding.typeName() + " not available — @Inject binding '"
                        + binding.variableName() + "' could not be resolved");
            }
            injected.put(binding.variableName(), resolved);
        }
        return new StructuralStepEvaluator(this.conditionEvaluator, this.scope, injected, this.listener, this.captureCollector, this.templateRegistry, this.waitProvider);
    }


    public Result evaluate(ResolvedStep step, VariableResolver resolver, StepRunner runner) {
        return evaluateInternal(step, prepareContext(resolver), runner);
    }

    public Result evaluateQuietly(ResolvedStep step, VariableResolver resolver, StepRunner runner) {
        return evaluateInternal(step, prepareContext(resolver), runner, false);
    }

    @SuppressWarnings("unchecked")
    private StepContext prepareContext(VariableResolver resolver) {
        VariableResolver enriched = withResultScope(resolver);
        for (var entry : injectedBindings.entrySet()) {
            final Object val = entry.getValue();
            enriched = enriched.withObjectScope(entry.getKey(), name -> {
                if (val instanceof Map<?, ?> m) {return ((Map<String, Object>) m).get(name);}
                return null;
            });
        }
        return new StepContext(enriched);
    }


    private Result evaluateInternal(ResolvedStep step, StepContext ctx, StepRunner runner) {
        return evaluateInternal(step, ctx, runner, true);
    }

    private Result evaluateInternal(ResolvedStep step, StepContext ctx, StepRunner runner, boolean trace) {
        if (trace && listener != null) {
            listener.beforeStep(step);
        }
        StepContext         namedCtx   = ctx.withStepName(step.name());
        Map<String, Object> decorators = step.decorators();
        Result              result;
        if (decorators.isEmpty()) {
            result = dispatchStep(step, namedCtx, runner);
        } else {
            result = decoratorChain.apply(decorators, c -> dispatchStep(step, c, runner))
                                   .execute(namedCtx);
        }
        if (trace && listener != null) {
            listener.afterStep(step, result, Map.of());
        }
        Object auditLabel = result.executionMetadata().get(CatalogStepRunner.AUDIT_METADATA_KEY);
        if (auditLabel != null) {
            LOG.info(() -> "Step '" + step.name() + "' audit: " + auditLabel);
        }
        if (result.isSuccess() && result.output() != null && captureCollector != null) {
            Object captureVal = step.decorators().get("capture");
            if (captureVal != null) {
                captureCollector.capture(String.valueOf(captureVal), result.output());
            }
        }
        boolean isPolicyParallel = step instanceof ResolvedStep.ParallelStep p
                                   && p.advanceAfter() < p.steps().size();
        if (!isPolicyParallel) {
            recordResult(step.name(), result);
        }
        return result;
    }


    public void preRegisterLatches(java.util.List<ResolvedStep> steps) {
        if (scope == null) {return;}
        for (ResolvedStep step : steps) {
            switch (step) {
                case ResolvedStep.BarrierStep b -> {
                    io.casehub.yaml.core.orchestration.OrcLatch latch =
                            scope.latch("barrier:" + b.name(), b.awaitSteps().size());
                    for (String name : b.awaitSteps()) {
                        stepLatches.computeIfAbsent(name, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(latch);
                    }
                }
                case ResolvedStep.QuorumStep q -> {
                    io.casehub.yaml.core.orchestration.OrcLatch latch =
                            scope.latch("quorum:" + q.name(), q.required());
                    var tracker = new QuorumTracker(latch, q.required(), q.ofSteps().size(),
                                                    new AtomicInteger(), new AtomicInteger(), new java.util.concurrent.atomic.AtomicBoolean(false));
                    for (String name : q.ofSteps()) {
                        quorumTrackers.put(name, tracker);
                    }
                }
                case ResolvedStep.BlockStep b -> preRegisterLatches(b.steps());
                case ResolvedStep.ParallelStep p -> {
                    preRegisterLatches(p.steps());
                }
                case ResolvedStep.RaceStep r -> preRegisterLatches(r.branches());
                case ResolvedStep.TryCatchFinallyStep t -> {
                    preRegisterLatches(t.trySteps());
                    preRegisterLatches(t.catchSteps());
                    preRegisterLatches(t.finallySteps());
                }
                case ResolvedStep.MatchStep m -> {
                    if (m.isTemplateMode()) {
                        for (var handler : m.templateSpec().handlers().values()) {
                            preRegisterLatches(handler);
                        }
                        preRegisterLatches(m.templateSpec().unmatchedHandler());
                    } else {
                        for (var mc : m.cases()) {
                            preRegisterLatches(mc.steps());
                        }
                    }
                }
                default -> {}
            }
        }
    }


    private Result dispatchStep(ResolvedStep step, StepContext ctx, StepRunner runner) {
        return switch (step) {
            case ResolvedStep.BlockStep b -> evaluateBlock(b, ctx, runner);
            case ResolvedStep.IfElseStep i -> evaluateIfElse(i, ctx, runner);
            case ResolvedStep.MatchStep m -> evaluateMatch(m, ctx, runner);
            case ResolvedStep.ParallelStep p -> evaluateParallel(p, ctx, runner);
            case ResolvedStep.TryCatchFinallyStep t -> evaluateTryCatchFinally(t, ctx, runner);
            case ResolvedStep.SelectStep s -> evaluateSelect(s, ctx, runner);
            case ResolvedStep.BarrierStep b -> evaluateBarrier(b);
            case ResolvedStep.QuorumStep q -> evaluateQuorum(q);
            case ResolvedStep.ControlStep c -> evaluateControl(c);
            case ResolvedStep.RaceStep r -> evaluateRace(r, ctx, runner);
            case ResolvedStep.PluginStep ps -> runner.run(ps, ctx.resolver());
            case ResolvedStep.InvokeStep is -> runner.run(is, ctx.resolver());
            case ResolvedStep.AwaitStep a -> evaluateAwait(a, ctx);
            case ResolvedStep.FusedPipelineStep fps -> evaluateFusedPipeline(fps, ctx, runner);
            case ResolvedStep.ErrorStep es -> new Result.Failure("Unresolvable step: " + es.error().summary());
        };
    }

    private Result evaluateFusedPipeline(ResolvedStep.FusedPipelineStep fps, StepContext ctx, StepRunner runner) {
        var stages = fps.stages();
        if (stages.isEmpty()) {
            return Result.of(Map.of());
        }

        try {
            var resolvedSteps  = new java.util.ArrayList<io.casehub.yaml.plugin.api.StreamingStep<?, ?>>();
            var resolvedParams = new java.util.ArrayList<Map<String, Object>>();
            var services       = new io.casehub.yaml.plugin.api.MapServiceRegistry();

            for (var stage : stages) {
                Map<String, Object> params = stage.params();
                if (ctx.resolver() != null) {
                    Map<String, Object> resolved = new java.util.LinkedHashMap<>();
                    for (var entry : params.entrySet()) {
                        if (entry.getValue() instanceof String s) {
                            resolved.put(entry.getKey(), ctx.resolver().resolveString(s, stage.stepName()));
                        } else {
                            resolved.put(entry.getKey(), entry.getValue());
                        }
                    }
                    params = resolved;
                }
                resolvedParams.add(params);
                resolvedSteps.add(stage.factory().create(params, services));
            }

            // Extract first step's input using inputKey
            String inputKey = stages.get(0).inputKey();
            Object input    = resolvedParams.get(0).get(inputKey);

            // Build composed function with inline decorators
            var sm = this.speedMultiplier;

            Object lastIntermediate = null;
            Object current          = input;
            for (int i = 0; i < resolvedSteps.size(); i++) {
                @SuppressWarnings("unchecked")
                var step = (io.casehub.yaml.plugin.api.StreamingStep<Object, Object>) resolvedSteps.get(i);

                java.util.function.Function<Object, Object> fn = step::apply;

                // Apply per-step fusible decorators
                Map<String, Object> decs = stages.get(i).decorators();
                if (!decs.isEmpty()) {
                    if (decs.containsKey("timeout")) {
                        java.time.Duration timeout = io.casehub.yaml.core.orchestration.DurationParser.parse(
                                String.valueOf(decs.get("timeout")));
                        fn = InlineDecoratorWrappers.withTimeout(fn, timeout, sm);
                    }
                    if (decs.containsKey("retry")) {
                        Object             retryVal = decs.get("retry");
                        int                max      = 3;
                        String             backoff  = "fixed";
                        java.time.Duration delay    = java.time.Duration.ofSeconds(1);
                        if (retryVal instanceof Map<?, ?> rm) {
                            if (rm.containsKey("max")) {max = ((Number) rm.get("max")).intValue();}
                            if (rm.containsKey("backoff")) {backoff = String.valueOf(rm.get("backoff"));}
                            if (rm.containsKey("delay")) {
                                delay = io.casehub.yaml.core.orchestration.DurationParser.parse(String.valueOf(rm.get("delay")));
                            }
                        }
                        fn = InlineDecoratorWrappers.withRetry(fn, max, delay, backoff, sm);
                    }
                    if (decs.containsKey("delay")) {
                        java.time.Duration d = io.casehub.yaml.core.orchestration.DurationParser.parse(
                                String.valueOf(decs.get("delay")));
                        fn = InlineDecoratorWrappers.withDelay(fn, d, sm);
                    }
                }

                try {
                    current          = fn.apply(current);
                    lastIntermediate = current;
                } catch (Exception e) {
                    if (lastIntermediate instanceof AutoCloseable ac) {
                        try {ac.close();} catch (Exception suppressed) {e.addSuppressed(suppressed);}
                    } else if (i == 0 && input instanceof AutoCloseable ac) {
                        try {ac.close();} catch (Exception suppressed) {e.addSuppressed(suppressed);}
                    }
                    var chainEx = new FusedChainException(
                            stages.get(i).stepName(), stages.get(i).actionName(),
                            i, fps.name(), e);
                    return Result.failed(chainEx.getMessage(), e.getClass().getSimpleName());
                }
            }

            return Result.of(Map.of(io.casehub.yaml.plugin.api.StreamingStep.OUTPUT_KEY, current));

        } catch (Exception e) {
            return Result.failed("Fused chain assembly failed: " + e.getMessage());
        }
    }


    private Result evaluateBlock(ResolvedStep.BlockStep block,
                                 StepContext ctx, StepRunner runner) {
        if (block.steps().isEmpty()) {
            return Result.of(Map.of());
        }
        Result      last       = Result.of(Map.of());
        StepContext currentCtx = ctx;
        for (ResolvedStep sub : block.steps()) {
            last = evaluateInternal(sub, currentCtx, runner);
            if (!last.isSuccess()) {
                return last;
            }
            if (last.output() != null) {
                Object captureVal = sub.decorators().get("capture");
                if (captureVal != null) {
                    String              captureName = String.valueOf(captureVal);
                    Map<String, Object> output      = last.output();
                    currentCtx = currentCtx.withResolver(
                            currentCtx.resolver().withObjectScope(captureName, output::get));
                }
            }
        }
        return last;
    }

    private Result evaluateIfElse(ResolvedStep.IfElseStep ifElse,
                                  StepContext ctx, StepRunner runner) {
        boolean condition;
        try {
            condition = conditionEvaluator.evaluate(ifElse.condition(), ctx.resolver(), "if-condition");
        } catch (Exception e) {
            return Result.failed("Condition evaluation failed: " + e.getMessage());
        }

        List<ResolvedStep> branch = condition ? ifElse.thenSteps() : ifElse.elseSteps();
        if (branch.isEmpty()) {
            return Result.of(Map.of());
        }
        return evaluateBlock(new ResolvedStep.BlockStep(null, branch, Map.of()), ctx, runner);
    }

    private Result evaluateMatch(ResolvedStep.MatchStep match,
                                 StepContext ctx, StepRunner runner) {
        if (match.isTemplateMode()) {
            return evaluateTemplateMatch(match.templateSpec(), ctx, runner);
        }
        Object scrutineeValue = ctx.resolver().resolve(match.scrutinee());

        for (ResolvedMatchCase mc : match.cases()) {
            if (!mc.pattern().matches(scrutineeValue)) {
                continue;
            }
            if (mc.guard() != null) {
                try {
                    if (!conditionEvaluator.evaluate(mc.guard(), ctx.resolver(), "match-guard")) {
                        continue;
                    }
                } catch (Exception e) {
                    return Result.failed("Guard evaluation failed: " + e.getMessage());
                }
            }
            StepContext matchCtx = ctx.withResolver(pushMatchContext(ctx.resolver(), scrutineeValue));
            if (mc.steps().isEmpty()) {
                return Result.of(Map.of());
            }
            return evaluateBlock(
                    new ResolvedStep.BlockStep(null, mc.steps(), Map.of()), matchCtx, runner);
        }
        return Result.of(Map.of());
    }

    private Result evaluateTemplateMatch(TemplateMatchSpec spec,
                                         StepContext ctx, StepRunner runner) {
        Object inputValue = ctx.resolver().resolve(spec.inputExpression());
        String input = String.valueOf(inputValue);

        if (templateRegistry == null) {
            return Result.failed("Template matching requires a UnifiedTemplateRegistry but none is configured");
        }

        TemplateMatch result = templateRegistry.match(spec.namespace(), input);

        if (result instanceof TemplateMatch.Matched matched) {
            List<ResolvedStep> handler = spec.handlers().get(matched.templateName());
            if (handler == null) {
                return evaluateUnmatchedTemplate(spec, input, null, ctx, runner);
            }

            VariableResolver enriched = ctx.resolver()
                .withObjectScope(matched.templateName(),
                    name -> matched.fields().get(name));

            enriched = enriched.withObjectScope("_tmatch", name ->
                switch (name) {
                    case "namespace" -> matched.namespace();
                    case "template" -> matched.templateName();
                    case "score" -> String.valueOf(matched.score());
                    case "version" -> String.valueOf(matched.version());
                    default -> null;
                });

            StepContext handlerCtx = ctx.withResolver(enriched);
            return evaluateBlock(
                new ResolvedStep.BlockStep(null, handler, Map.of()),
                handlerCtx, runner);
        }

        if (result instanceof TemplateMatch.NearMiss nearMiss) {
            LOG.info("Template near-miss in namespace '" + spec.namespace()
                + "': input near '" + nearMiss.suggestedTemplate()
                + "', suggested format: " + nearMiss.suggestedFormat());
            return evaluateUnmatchedTemplate(spec, input, nearMiss, ctx, runner);
        }

        return evaluateUnmatchedTemplate(spec, input, null, ctx, runner);
    }

    private Result evaluateUnmatchedTemplate(TemplateMatchSpec spec, String input,
                                              TemplateMatch.NearMiss nearMiss,
                                              StepContext ctx, StepRunner runner) {
        if (spec.unmatchedHandler().isEmpty()) {
            return Result.of(Map.of());
        }
        VariableResolver enriched = ctx.resolver()
            .withObjectScope("_tmatch", name ->
                switch (name) {
                    case "input" -> input;
                    case "namespace" -> spec.namespace();
                    case "nearMiss" -> nearMiss != null ? nearMiss.suggestedTemplate() : null;
                    case "suggestedFormat" -> nearMiss != null ? nearMiss.suggestedFormat() : null;
                    default -> null;
                });
        StepContext unmatchedCtx = ctx.withResolver(enriched);
        return evaluateBlock(
            new ResolvedStep.BlockStep(null, spec.unmatchedHandler(), Map.of()),
            unmatchedCtx, runner);
    }

    private Result evaluateTryCatchFinally(ResolvedStep.TryCatchFinallyStep tcf,
                                           StepContext ctx, StepRunner runner) {
        Result tryResult;
        io.casehub.yaml.core.error.YamlError caughtError = null;
        try {
            tryResult = evaluateBlock(
                    new ResolvedStep.BlockStep(null, tcf.trySteps(), Map.of()), ctx, runner);
        } catch (Exception e) {
            caughtError = io.casehub.yaml.step.error.YamlErrorMapper.from(e, "try-block", null);
            tryResult = Result.failed(caughtError.summary(), caughtError.category().yamlKey());
        }

        Result result = tryResult;
        if (!tryResult.isSuccess() && !tcf.catchSteps().isEmpty()) {
            io.casehub.yaml.core.error.YamlError yamlError = caughtError != null
                    ? caughtError
                    : (tryResult instanceof Result.Failure f
                        ? io.casehub.yaml.step.error.YamlErrorMapper.fromFailure(f, "try-block")
                        : new io.casehub.yaml.core.error.RuntimeStepError.StepActionError(
                                "try-block", null, "unknown error", null, null));

            String              errorType    = yamlError.category().yamlKey();
            String              errorMessage = yamlError.summary();
            String              errorStep    = yamlError.stepName();
            Map<String, Object> errorDetail  = yamlError.toDetailMap();

            Map<String, Object> errorMap = new java.util.LinkedHashMap<>();
            errorMap.put("type", errorType);
            errorMap.put("message", errorMessage);
            errorMap.put("step", errorStep);
            errorMap.put("detail", errorDetail);

            VariableResolver errorResolver = ctx.resolver()
                    .withObjectScope("error", name -> switch (name) {
                        case "type"    -> errorType;
                        case "message" -> errorMessage;
                        case "step"    -> errorStep;
                        case "detail"  -> errorDetail;
                        default        -> null;
                    })
                    .withExpressionContext("error", errorMap);
            try {
                result = evaluateBlock(
                        new ResolvedStep.BlockStep(null, tcf.catchSteps(), Map.of()),
                        ctx.withResolver(errorResolver), runner);
            } catch (Exception e) {
                result = Result.failed("catch failed: " + e.getMessage());
            }
        }

        if (!tcf.finallySteps().isEmpty()) {
            Result finallyResult;
            try {
                finallyResult = evaluateBlock(
                        new ResolvedStep.BlockStep(null, tcf.finallySteps(), Map.of()), ctx, runner);
            } catch (Exception e) {
                finallyResult = Result.failed("finally failed: " + e.getMessage());
            }
            if (!finallyResult.isSuccess()) {
                return finallyResult;
            }
        }

        return result;
    }

    private Result evaluateSelect(ResolvedStep.SelectStep select,
                                  StepContext ctx, StepRunner runner) {
        if (select.branches().isEmpty()) {
            return Result.of(Map.of());
        }
        if (scope == null) {
            return Result.failed("'select' requires an ExecutionScope");
        }

        var winnerIndex   = new AtomicInteger(-1);
        var winnerPayload = new AtomicReference<Object>();
        int branchCount   = select.branches().size();
        @SuppressWarnings("unchecked")
        Future<Object>[] futureSlots = new Future[branchCount];

        var allSubmitted = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < branchCount; i++) {
                int                       branchIdx = i;
                ResolvedStep.SelectBranch branch    = select.branches().get(i);
                futureSlots[i] = executor.submit(() -> {
                    try {
                        allSubmitted.await();
                        Object payload;
                        if (branch.type() == ResolvedStep.SelectBranchType.WAIT) {
                            OrcSignal signal = scope.signal(branch.name());
                            signal.await();
                            payload = signal.payload();
                        } else {
                            OrcChannel<Object> channel = scope.channel(branch.name());
                            payload = channel.receive();
                        }
                        if (winnerIndex.compareAndSet(-1, branchIdx)) {
                            winnerPayload.set(payload);
                            for (int j = 0; j < branchCount; j++) {
                                if (j != branchIdx) {
                                    futureSlots[j].cancel(true);
                                }
                            }
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    return null;
                });
            }
            allSubmitted.countDown();

            try {
                for (Future<Object> f : futureSlots) {
                    try {
                        f.get();
                    } catch (ExecutionException | java.util.concurrent.CancellationException e) {
                        // expected for cancelled branches
                    }
                }
            } finally {
                for (Future<Object> f : futureSlots) {
                    if (f != null) {
                        f.cancel(true);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.failed("Select interrupted");
        }

        int winner = winnerIndex.get();
        if (winner < 0) {
            return Result.failed("No select branch completed");
        }

        ResolvedStep.SelectBranch winningBranch = select.branches().get(winner);
        if (winningBranch.steps().isEmpty()) {
            return Result.of(Map.of());
        }

        StepContext scoped  = ctx;
        Object      payload = winnerPayload.get();
        if (payload != null) {
            String prefix = winningBranch.type() == ResolvedStep.SelectBranchType.WAIT ? "signal" : "channel";
            scoped = ctx.withResolver(ScopeUtils.pushScope(ctx.resolver(), prefix, payload));
        }

        return evaluateBlock(
                new ResolvedStep.BlockStep(null, winningBranch.steps(), Map.of()), scoped, runner);
    }


    private VariableResolver pushMatchContext(VariableResolver resolver, Object value) {
        return ScopeUtils.pushScope(resolver, "match", value);
    }

    private Result evaluateParallel(ResolvedStep.ParallelStep parallel,
                                    StepContext ctx, StepRunner runner) {
        if (parallel.steps().isEmpty()) {
            return Result.of(Map.of());
        }

        if (parallel.advanceAfter() < parallel.steps().size()) {
            return evaluateParallelWithPolicy(parallel, ctx, runner);
        }

        int stepCount = parallel.steps().size();
        @SuppressWarnings("unchecked")
        Future<Result>[] futures = new Future[stepCount];
        var failed = new java.util.concurrent.atomic.AtomicReference<Result>();
        java.util.concurrent.Semaphore gate = parallel.concurrency() > 0
                                              ? new java.util.concurrent.Semaphore(parallel.concurrency()) : null;
        var executor = Executors.newVirtualThreadPerTaskExecutor();

        try {
            for (int i = 0; i < stepCount; i++) {
                ResolvedStep sub = parallel.steps().get(i);
                futures[i] = executor.submit(() -> {
                    if (failed.get() != null) {return Result.failed("cancelled");}
                    if (gate != null) {gate.acquire();}
                    try {
                        if (failed.get() != null) {return Result.failed("cancelled");}
                        Result r = evaluateInternal(sub, ctx, runner);
                        if (!r.isSuccess()) {failed.compareAndSet(null, r);}
                        return r;
                    } finally {
                        if (gate != null) {gate.release();}
                    }
                });
            }

            var results = new ArrayList<Result>(stepCount);
            for (Future<Result> f : futures) {
                try {
                    Result r = f.get();
                    results.add(r);
                    if (!r.isSuccess() && failed.get() != null) {
                        for (Future<Result> remaining : futures) {remaining.cancel(true);}
                    }
                } catch (ExecutionException e) {
                    Result r = Result.failed(e.getCause().getMessage());
                    results.add(r);
                    failed.compareAndSet(null, r);
                    for (Future<Result> remaining : futures) {remaining.cancel(true);}
                } catch (java.util.concurrent.CancellationException e) {
                    results.add(Result.failed("cancelled"));
                }
            }

            Result firstFailure = failed.get();
            if (firstFailure != null) {return firstFailure;}
            return results.get(results.size() - 1);
        } catch (InterruptedException e) {
            for (Future<Result> f : futures) {f.cancel(true);}
            Thread.currentThread().interrupt();
            return Result.failed("Parallel execution interrupted");
        } finally {
            executor.shutdownNow();
        }
    }

    private Result evaluateParallelWithPolicy(ResolvedStep.ParallelStep parallel,
                                              StepContext ctx, StepRunner runner) {
        if (scope == null) {
            return Result.failed("parallel with advance-after requires an ExecutionScope");
        }
        int    totalSteps  = parallel.steps().size();
        int    required    = parallel.advanceAfter();
        String latchPrefix = "parallel:" + (parallel.name() != null ? parallel.name() : "anon-" + System.identityHashCode(parallel));

        io.casehub.yaml.core.orchestration.OrcLatch advancementLatch = scope.latch(latchPrefix + ":advance", required);
        io.casehub.yaml.core.orchestration.OrcLatch completionLatch  = scope.latch(latchPrefix + ":complete", totalSteps);

        var tracker = new ParallelCompletionTracker(
                advancementLatch, completionLatch, required, totalSteps,
                new AtomicInteger(), new AtomicInteger(),
                new java.util.concurrent.atomic.AtomicBoolean(), new AtomicReference<>());

        ExecutionScope branchScope = parallel.cancelRemaining() ? scope.childScope(latchPrefix + ":branches") : scope;

        for (ResolvedStep sub : parallel.steps()) {
            branchScope.spawn(
                    sub.name() != null ? sub.name() : "branch",
                    () -> {
                        Result result = evaluateInternal(sub, ctx, runner);
                        tracker.onStepComplete(result.isSuccess(), result);
                    });
        }

        try {
            advancementLatch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.failed("Parallel advancement interrupted");
        }

        if (tracker.isUnreachable()) {
            if (parallel.cancelRemaining()) {
                branchScope.close();
            }
            return Result.failed("Advance threshold unreachable: required "
                                 + required + " successes from " + totalSteps + " steps, but "
                                 + tracker.failureCount().get() + " failed");
        }

        if (parallel.cancelRemaining()) {
            branchScope.close();
        }

        Result advancingResult = tracker.advancingResult().get();

        if (!parallel.cancelRemaining() && parallel.collectionTimeout() != null) {
            scope.spawn(latchPrefix + ":collection-deadline", () -> {
                try {
                    long millis = parallel.collectionTimeout().toMillis();
                    completionLatch.await(millis, java.util.concurrent.TimeUnit.MILLISECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        if (!parallel.cancelRemaining()) {
            scope.spawn(latchPrefix + ":completion-watcher", () -> {
                try {
                    completionLatch.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                recordResult(parallel.name(), advancingResult != null ? advancingResult : Result.of(Map.of()));
            });
        }

        return advancingResult != null ? advancingResult : Result.of(Map.of());
    }


    private Result evaluateBarrier(ResolvedStep.BarrierStep barrier) {
        if (scope == null) {
            return Result.failed("'barrier' requires an ExecutionScope");
        }
        io.casehub.yaml.core.orchestration.OrcLatch latch =
                scope.latch("barrier:" + barrier.name(), barrier.awaitSteps().size());
        try {
            if (barrier.timeout() != null) {
                boolean completed = latch.await(
                        barrier.timeout().toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
                if (!completed) {
                    return Result.failed("Barrier timed out after " + barrier.timeout());
                }
            } else {
                latch.await();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.failed("Barrier interrupted");
        }
        return Result.of(Map.of());
    }

    private Result evaluateQuorum(ResolvedStep.QuorumStep quorum) {
        if (scope == null) {
            return Result.failed("'quorum' requires an ExecutionScope");
        }
        io.casehub.yaml.core.orchestration.OrcLatch latch =
                scope.latch("quorum:" + quorum.name(), quorum.required());
        try {
            if (quorum.timeout() != null) {
                boolean completed = latch.await(
                        quorum.timeout().toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
                if (!completed) {
                    return Result.failed("Quorum timed out — "
                                         + latch.getCount() + " of " + quorum.required() + " still needed");
                }
            } else {
                latch.await();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.failed("Quorum interrupted");
        }
        QuorumTracker tracker = quorumTrackers.get(quorum.ofSteps().get(0));
        if (tracker != null && tracker.isUnreachable()) {
            return Result.failed("Quorum unreachable — "
                                 + tracker.failureCount().get() + " of " + quorum.ofSteps().size()
                                 + " steps failed, " + quorum.required() + " successes required");
        }
        return Result.of(Map.of());
    }

    private Result evaluateControl(ResolvedStep.ControlStep control) {
        if (scope == null) {
            return Result.failed("'pause'/'resume' requires an ExecutionScope");
        }
        io.casehub.yaml.core.orchestration.ConsumerHandle handle =
                scope.primitive(control.target(), io.casehub.yaml.core.orchestration.ConsumerHandle.class);
        if (handle == null) {
            return Result.failed("Consumer '" + control.target() + "' not found");
        }
        if (control.activate()) {
            handle.resume();
        } else {
            handle.pause();
        }
        return Result.of(Map.of());
    }

    private Result evaluateAwait(ResolvedStep.AwaitStep await, StepContext ctx) {
        if (waitProvider == null) {
            return Result.failed("Intervention '" + await.interventionName() + "' requires a WaitProvider but none is configured", "no-provider");
        }
        String resolvedDescription = await.description();
        if (resolvedDescription != null && ctx.resolver() != null) {
            resolvedDescription = ctx.resolver().resolveString(resolvedDescription, await.name() + ".description");
        }
        java.util.LinkedHashMap<String, Object> resolvedContext = new java.util.LinkedHashMap<>();
        for (var entry : await.context().entrySet()) {
            if (entry.getValue() instanceof String s && ctx.resolver() != null) {
                resolvedContext.put(entry.getKey(), ctx.resolver().resolveString(s, await.name() + ".context." + entry.getKey()));
            } else {
                resolvedContext.put(entry.getKey(), entry.getValue());
            }
        }
        java.time.Duration timeout = null;
        Object timeoutVal = await.decorators().get("timeout");
        if (timeoutVal != null) {
            timeout = io.casehub.yaml.core.orchestration.DurationParser.parse(String.valueOf(timeoutVal));
        }
        var request = new io.casehub.yaml.step.runner.WaitRequest(await.interventionName(), resolvedDescription, resolvedContext, timeout);
        io.casehub.yaml.step.runner.WaitResult result;
        try {
            result = waitProvider.await(request);
        } catch (RuntimeException e) {
            return Result.failed("Intervention '" + await.interventionName() + "' provider failed: " + e.getMessage(), "provider-error");
        }
        return switch (result) {
            case io.casehub.yaml.step.runner.WaitResult.Completed c -> Result.of(c.payload());
            case io.casehub.yaml.step.runner.WaitResult.TimedOut t -> Result.failed("Intervention '" + t.name() + "' timed out", "timeout");
            case io.casehub.yaml.step.runner.WaitResult.Cancelled c -> Result.failed("Intervention '" + c.name() + "' cancelled: " + c.reason(), "cancelled");
        };
    }


    @SuppressWarnings("unchecked")
    private Result evaluateRace(ResolvedStep.RaceStep race, StepContext ctx, StepRunner runner) {
        int         branchCount    = race.branches().size();
        var         winnerResult   = new AtomicReference<Result>();
        var         winnerIndex    = new AtomicInteger(-1);
        var         branchFailures = new AtomicReference[branchCount];
        Future<?>[] futures        = new Future<?>[branchCount];

        // Publish every Future before a winner can cancel the other branches.
        var allSubmitted = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < branchCount; i++) {
                int idx = i;
                branchFailures[idx] = new AtomicReference<String>();
                ResolvedStep branch = race.branches().get(i);
                futures[i] = executor.submit(() -> {
                    try { allSubmitted.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
                    Result result = evaluateInternal(branch, ctx, runner);
                    if (result.isSuccess() && winnerIndex.compareAndSet(-1, idx)) {
                        winnerResult.set(result);
                        for (int j = 0; j < branchCount; j++) {
                            if (j != idx) {
                                futures[j].cancel(true);
                            }
                        }
                    } else if (!result.isSuccess()) {
                        String msg = result instanceof Result.Failure f ? f.message() : "unknown";
                        branchFailures[idx].set("branch " + idx + ": " + msg);
                    }
                });
            }
            allSubmitted.countDown();
            try {
                for (Future<?> f : futures) {
                    try {
                        f.get();
                    } catch (ExecutionException | java.util.concurrent.CancellationException e) {
                        // expected for cancelled branches
                    }
                }
            } finally {
                for (Future<?> f : futures) {
                    if (f != null) {
                        f.cancel(true);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.failed("Race interrupted");
        }

        Result result = winnerResult.get();
        if (result != null) {
            return result;
        }

        var failures = new java.util.ArrayList<String>();
        for (var ref : branchFailures) {
            Object msg = ref.get();
            if (msg != null) {
                failures.add((String) msg);
            }
        }
        return Result.failed("All race branches failed: " + String.join("; ", failures));
    }


    private VariableResolver withResultScope(VariableResolver resolver) {
        if (resultSource == null) return resolver;
        resolver = resolver.withObjectScope("result", resultSource);
        if (scope != null) {
            resolver = resolver.withExpressionContext("result", scope.resultStore().liveResults());
        }
        return resolver;
    }

    private void recordResult(String stepName, Result result) {
        if (stepName == null || scope == null) {return;}
        io.casehub.yaml.core.orchestration.StepResultStore store = scope.resultStore();
        if (result.isSuccess()) {
            store.recordSuccess(stepName, result.output());
        } else {
            String message = result instanceof Result.Failure f ? f.message() : "unknown error";
            store.recordFailure(stepName,
                                new io.casehub.yaml.core.error.RuntimeStepError.StepActionError(
                                        stepName, null, message,
                                        io.casehub.yaml.core.error.SourceLocation.UNKNOWN, null));
        }

        java.util.List<io.casehub.yaml.core.orchestration.OrcLatch> latches = stepLatches.get(stepName);
        if (latches != null) {
            for (io.casehub.yaml.core.orchestration.OrcLatch l : latches) {
                l.countDown();
            }
        }

        QuorumTracker tracker = quorumTrackers.get(stepName);
        if (tracker != null) {
            tracker.onStepComplete(result.isSuccess());
        }
    }

    private static io.casehub.yaml.core.resolver.ObjectVariableSource buildResultSource(
            io.casehub.yaml.core.orchestration.StepResultStore store) {
        return name -> {
            if (!store.hasCompleted(name)) {return null;}
            Map<String, Object>                          output = store.result(name);
            io.casehub.yaml.core.error.YamlError err = store.error(name);
            if (output == null && err == null) {return null;}
            if (output == null) {
                return Map.of("error", Map.of(
                        "message", err.summary(),
                        "category", err.category().yamlKey(),
                        "step", err.stepName() != null ? err.stepName() : ""));
            }
            if (err == null) {return output;}
            var composite = new java.util.HashMap<>(output);
            composite.put("error", Map.of(
                    "message", err.summary(),
                    "category", err.category().yamlKey(),
                    "step", err.stepName() != null ? err.stepName() : ""));
            return composite;
        };
    }

}
