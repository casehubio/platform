package io.casehub.rule.language.matching;

import io.casehub.rule.language.ClauseChecker;
import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.api.AdmissionStore;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.MatchDiagnostic;
import io.casehub.rule.language.api.MatchResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.StatementKind;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.assembler.Assembler;
import io.casehub.rule.language.prepass.PrePassPipeline;
import io.casehub.rule.language.verification.VerificationPipeline;

import java.util.ArrayList;
import java.util.List;

public final class StatementMatcher {

    private final ClauseChecker   clauseChecker;
    private final ItemChecker     itemChecker;
    private final PrePassPipeline prePassPipeline;
    private final Assembler       assembler;
    private final Lexicon         lexicon;
    private final ModelDescriptor model;
    private final TierConfig      tierConfig;
    private final AdmissionStore  admissionStore;

    public StatementMatcher(ClauseChecker clauseChecker, Lexicon lexicon,
                            ModelDescriptor model, TierConfig tierConfig,
                            AdmissionStore admissionStore) {
        this.clauseChecker   = clauseChecker;
        this.itemChecker     = new ItemChecker(clauseChecker);
        this.prePassPipeline = PrePassPipeline.defaultPipeline();
        this.assembler       = new Assembler(clauseChecker);
        this.lexicon         = lexicon;
        this.model           = model;
        this.tierConfig      = tierConfig;
        this.admissionStore  = admissionStore;
    }

    public MatchResult match(String text, TypeId rootType, String namespace) {
        // 1. Admission lookup
        if (admissionStore != null) {
            var entry = admissionStore.lookup(text.toLowerCase(), "default", namespace);
            if (entry.isPresent()) {
                var e = entry.get();
                var verResult = VerificationPipeline.verify(
                        e.tree(), e.canonicalKey(), lexicon, model, List.of(), rootType);
                if (verResult.passed()) {
                    return new MatchResult.Accepted(e.tree(), e.canonicalKey(),
                                                    e.kind(), MatchResult.TierSource.ADMITTED, verResult);
                }
                admissionStore.invalidate(text.toLowerCase(), "default", namespace);
            }
        }

        // 2. Run tiers with short-circuit
        TierConfig.Tier maxTier      = tierConfig.tierFor(namespace);
        TypeDescriptor  rootTypeDesc = model.type(rootType.name());
        if (rootTypeDesc == null) {
            return new MatchResult.Unmatched(new MatchDiagnostic(List.of()));
        }

        MatchResult bestResult = null;

        // Strict tier — delegate to ItemChecker
        ItemResult  strict       = itemChecker.check(List.of(text), rootType, lexicon, model);
        MatchResult strictResult = toMatchResult(strict, MatchResult.TierSource.STRICT);
        if (strictResult instanceof MatchResult.Accepted) {
            return verify(strictResult, rootType, strict.trees());
        }
        bestResult = betterResult(bestResult, strictResult);

        // Schema tier (if configured)
        if (maxTier == TierConfig.Tier.SCHEMA || maxTier == TierConfig.Tier.FLEXIBLE) {
            var          prePassResult = prePassPipeline.run(text, lexicon, model);
            List<String> candidates    = prePassResult.candidates();

            if (candidates.size() > 1) {
                // Multi-line from SPLIT or multiple alternatives — check as a multi-line item
                ItemResult  schemaItem   = itemChecker.check(candidates, rootType, lexicon, model);
                MatchResult schemaResult = toMatchResult(schemaItem, MatchResult.TierSource.SCHEMA);
                if (schemaResult instanceof MatchResult.Accepted) {
                    return verify(schemaResult, rootType, schemaItem.trees());
                }
                bestResult = betterResult(bestResult, schemaResult);
            } else {
                for (String candidate : candidates) {
                    ItemResult  schemaItem   = itemChecker.check(List.of(candidate), rootType, lexicon, model);
                    MatchResult schemaResult = toMatchResult(schemaItem, MatchResult.TierSource.SCHEMA);
                    if (schemaResult instanceof MatchResult.Accepted) {
                        return verify(schemaResult, rootType, schemaItem.trees());
                    }
                    bestResult = betterResult(bestResult, schemaResult);
                }
            }
        }

        // Flexible tier (if configured)
        if (maxTier == TierConfig.Tier.FLEXIBLE) {
            ClauseResult flexible   = assembler.assemble(text, rootTypeDesc, lexicon, model);
            MatchResult  flexResult = toMatchResult(flexible, MatchResult.TierSource.FLEXIBLE);
            if (flexResult instanceof MatchResult.Accepted) {
                return verify(flexResult, rootType, List.of());
            }
            bestResult = betterResult(bestResult, flexResult);
        }

        // No tier matched
        if (bestResult != null) {return bestResult;}
        return new MatchResult.Unmatched(new MatchDiagnostic(List.of()));
    }

    private MatchResult verify(MatchResult result, TypeId rootType, List<Clause> itemContext) {
        if (result instanceof MatchResult.Accepted a) {
            List<Clause> context = new ArrayList<>(itemContext);
            context.remove(a.tree());
            var verResult = VerificationPipeline.verify(
                    a.tree(), a.canonicalText(), lexicon, model, context, rootType);
            if (verResult.passed()) {return a;}
            return new MatchResult.Rejected(a.tree(), verResult.failures(), a.source());
        }
        return result;
    }

    private static MatchResult toMatchResult(ItemResult ir, MatchResult.TierSource source) {
        if (!ir.accepted() || ir.trees().isEmpty()) {
            return new MatchResult.Unmatched(new MatchDiagnostic(List.of()));
        }
        Clause tree = ir.trees().get(ir.trees().size() - 1);
        String canonical = ir.canonicalTexts().isEmpty() ? "" :
                           ir.canonicalTexts().get(ir.canonicalTexts().size() - 1);
        StatementKind kind = ir.kinds().isEmpty() ? StatementKind.CONDITION :
                             ir.kinds().get(ir.kinds().size() - 1);
        return new MatchResult.Accepted(tree, canonical, kind, source, null);
    }

    private static MatchResult toMatchResult(ClauseResult cr, MatchResult.TierSource source) {
        return switch (cr) {
            case ClauseResult.Accepted a -> new MatchResult.Accepted(
                    a.tree(), a.canonicalText(), a.kind(), source, null);
            case ClauseResult.Ambiguous a -> new MatchResult.Ambiguous(
                    a.readings(), a.readingTexts(), source);
            case ClauseResult.Rejected r -> new MatchResult.Unmatched(
                    new MatchDiagnostic(List.of()));
        };
    }

    private static MatchResult betterResult(MatchResult current, MatchResult candidate) {
        if (current == null) {return candidate;}
        if (candidate instanceof MatchResult.Ambiguous) {return candidate;}
        return current;
    }
}
