package io.casehub.rule.language.admission;

import io.casehub.rule.language.ClauseChecker;
import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.Variation;

import java.util.Optional;

public final class AdmissionCheckPipeline {

    private AdmissionCheckPipeline() {}

    public static AdmissionCheckResult check(
            Variation variation, ModelDescriptor model, Lexicon lexicon, ClauseChecker checker) {
        // Static checks (no tree needed)

        // g: literal preservation
        Optional<AdmissionCheckResult.Refused> g = LiteralPreservationCheck.check(variation, lexicon, model);
        if (g.isPresent()) return g.get();

        // i: no invented words
        Optional<AdmissionCheckResult.Refused> i = NoInventedWordsCheck.check(variation);
        if (i.isPresent()) return i.get();

        // Parse origin to get tree (needed for j, h, k)
        Clause originTree = parseOrigin(variation, model, checker);

        // j: thing count (needs tree)
        if (originTree != null) {
            Optional<AdmissionCheckResult.Refused> j = ThingCountCheck.check(variation, originTree);
            if (j.isPresent()) return j.get();
        }

        // d: date slot filler validation
        Optional<AdmissionCheckResult.Refused> d = DateSlotFillerCheck.check(variation, model);
        if (d.isPresent()) return d.get();

        // h: type substitution probe (dynamic, needs tree)
        if (originTree != null) {
            Optional<AdmissionCheckResult.Refused> h = TypeSubstitutionProbe.check(variation, originTree, checker, model);
            if (h.isPresent()) return h.get();
        }

        // k: extended mutation probe (dynamic, needs tree)
        if (originTree != null) {
            Optional<AdmissionCheckResult.Refused> k = ExtendedMutationProbe.check(variation, originTree, checker, model);
            if (k.isPresent()) return k.get();
        }

        return new AdmissionCheckResult.Admitted();
    }

    private static Clause parseOrigin(Variation variation, ModelDescriptor model, ClauseChecker checker) {
        if (variation.origin() == null) return null;

        TypeId rootTypeId = inferRootType(variation, model);
        if (rootTypeId == null) return null;

        var rootTd = model.type(rootTypeId.name());
        if (rootTd == null) return null;

        ClauseResult result = checker.check(variation.origin(), rootTd);
        if (result instanceof ClauseResult.Accepted accepted) {
            return accepted.tree();
        }
        return null;
    }

    private static TypeId inferRootType(Variation variation, ModelDescriptor model) {
        String[] tokens = variation.origin().split("\\s+");
        for (String token : tokens) {
            String word = token.toLowerCase().replaceAll("[.,;:!?'\"()]+$", "").replaceAll("^['\"]", "");
            for (var td : model.allTypes()) {
                if (word.equals(td.word()) || word.equals(td.pluralWord())) {
                    return new TypeId(model.name(), td.name());
                }
            }
        }
        return null;
    }
}
