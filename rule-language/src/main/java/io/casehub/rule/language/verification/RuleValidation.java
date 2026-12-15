package io.casehub.rule.language.verification;

import io.casehub.rule.language.api.EnumValueDescriptor;
import io.casehub.rule.language.api.MatchResult.VerificationFailure;
import io.casehub.rule.language.api.MatchResult.VerificationResult;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.PropertyDescriptor;
import io.casehub.rule.language.api.RelationDescriptor;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.ConditionGroup;
import io.casehub.rule.language.api.tree.ConditionItem;
import io.casehub.rule.language.api.tree.GroupKind;
import io.casehub.rule.language.api.tree.Op;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RuleValidation {

    private RuleValidation() {}

    public static VerificationResult validate(ConditionGroup group, ModelDescriptor model) {
        var result = analyseGroup(group, model);
        return VerificationResult.of(result.errors, result.warnings);
    }

    // ── Group analysis ──────────────────────────────────────────

    record GroupResult(List<VerificationFailure> errors, List<VerificationFailure> warnings,
                       Map<ConstraintKey, PropertyConstraint> combined) {}

    static GroupResult analyseGroup(ConditionGroup group, ModelDescriptor model) {
        return switch (group.kind()) {
            case GroupKind.All a -> analyseAll(group.items(), model);
            case GroupKind.Any a -> analyseAny(group.items(), model);
            case GroupKind.None n -> analyseNone(group.items(), model);
            case GroupKind.ExactlyOne e -> analyseExactlyOne(group.items(), model);
            case GroupKind.AtLeast al -> analyseAtLeast(al.n(), group.items(), model);
        };
    }

    static GroupResult analyseAll(List<ConditionItem> items, ModelDescriptor model) {
        List<VerificationFailure>              errors         = new ArrayList<>();
        List<VerificationFailure>              warnings       = new ArrayList<>();
        Map<ConstraintKey, PropertyConstraint> accumulated    = new LinkedHashMap<>();
        Map<String, Set<String>>               relationOwners = new LinkedHashMap<>();

        for (ConditionItem item : items) {
            Map<ConstraintKey, PropertyConstraint> itemConstraints;
            switch (item) {
                case ConditionItem.Line(Clause clause) -> {
                    itemConstraints = extractConstraints(clause, model, false);
                    collectRelationAssertions(clause, model, false, relationOwners);
                }
                case ConditionItem.Nested(ConditionGroup nested) -> {
                    var nestedResult = analyseGroup(nested, model);
                    errors.addAll(nestedResult.errors);
                    warnings.addAll(nestedResult.warnings);
                    itemConstraints = nestedResult.combined;
                }
                case ConditionItem.Intro i -> {itemConstraints = Map.of();}
                case ConditionItem.Sequence s -> {itemConstraints = Map.of();}
            }

            for (var entry : itemConstraints.entrySet()) {
                var key           = entry.getKey();
                var newConstraint = entry.getValue();
                var existing      = accumulated.get(key);
                if (existing == null) {
                    accumulated.put(key, newConstraint);
                } else {
                    var merged = intersectConstraints(existing, newConstraint);
                    if (merged == null) {
                        errors.add(new VerificationFailure("rule-validation",
                                                           "Range contradiction on " + key.thingKey() + "." + key.member().name()
                                                           + ": constraints are mutually exclusive"));
                    } else {
                        if (constraintEquals(existing, merged)) {
                            warnings.add(new VerificationFailure("rule-validation",
                                                                 "Redundant constraint on " + key.thingKey() + "." + key.member().name()
                                                                 + ": does not narrow the existing range"));
                        }
                        accumulated.put(key, merged);
                    }
                }
            }
        }

        checkRelationConflicts(relationOwners, errors);
        return new GroupResult(errors, warnings, accumulated);
    }

    static GroupResult analyseAny(List<ConditionItem> items, ModelDescriptor model) {
        List<VerificationFailure> errors = new ArrayList<>();
        List<VerificationFailure> warnings = new ArrayList<>();
        List<Map<ConstraintKey, PropertyConstraint>> branchConstraints = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            var branchResult = analyseBranch(items.get(i), model);
            errors.addAll(branchResult.errors);
            warnings.addAll(branchResult.warnings);
            if (branchResult.errors.isEmpty()) {
                branchConstraints.add(branchResult.combined);
            } else {
                warnings.add(new VerificationFailure("rule-validation",
                        "Branch " + (i + 1) + " of Any group is unreachable: internally contradictory"));
                errors.clear();
            }
        }

        checkSubsumption(branchConstraints, warnings);
        return new GroupResult(List.of(), warnings, unionBranches(branchConstraints));
    }

    static GroupResult analyseNone(List<ConditionItem> items, ModelDescriptor model) {
        List<VerificationFailure> errors = new ArrayList<>();
        List<VerificationFailure> warnings = new ArrayList<>();
        List<Map<ConstraintKey, PropertyConstraint>> branchConstraints = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            var branchResult = analyseBranch(items.get(i), model);
            warnings.addAll(branchResult.warnings);
            if (branchResult.errors.isEmpty()) {
                branchConstraints.add(branchResult.combined);
            }
        }

        var union = unionBranches(branchConstraints);
        for (var entry : union.entrySet()) {
            if (coversDomain(entry.getValue(), entry.getKey(), model)) {
                errors.add(new VerificationFailure("rule-validation",
                        "None group contradiction on " + entry.getKey().thingKey() + "."
                        + entry.getKey().member().name()
                        + ": branches cover the entire domain"));
            }
        }

        return new GroupResult(errors, warnings, complementConstraints(union, model));
    }

    static GroupResult analyseExactlyOne(List<ConditionItem> items, ModelDescriptor model) {
        List<VerificationFailure> errors = new ArrayList<>();
        List<VerificationFailure> warnings = new ArrayList<>();
        List<Map<ConstraintKey, PropertyConstraint>> branchConstraints = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            var branchResult = analyseBranch(items.get(i), model);
            errors.addAll(branchResult.errors);
            warnings.addAll(branchResult.warnings);
            if (branchResult.errors.isEmpty()) {
                branchConstraints.add(branchResult.combined);
            } else {
                warnings.add(new VerificationFailure("rule-validation",
                        "Branch " + (i + 1) + " of ExactlyOne group is unreachable"));
                errors.clear();
            }
        }

        for (int i = 0; i < branchConstraints.size(); i++) {
            for (int j = i + 1; j < branchConstraints.size(); j++) {
                if (branchesOverlap(branchConstraints.get(i), branchConstraints.get(j))) {
                    warnings.add(new VerificationFailure("rule-validation",
                            "ExactlyOne overlap: branches " + (i + 1) + " and " + (j + 1)
                            + " can both be true simultaneously"));
                }
            }
        }

        return new GroupResult(List.of(), warnings, unionBranches(branchConstraints));
    }

    static GroupResult analyseAtLeast(int n, List<ConditionItem> items, ModelDescriptor model) {
        List<VerificationFailure> errors = new ArrayList<>();
        List<VerificationFailure> warnings = new ArrayList<>();
        List<Map<ConstraintKey, PropertyConstraint>> branchConstraints = new ArrayList<>();
        int satisfiable = 0;

        for (int i = 0; i < items.size(); i++) {
            var branchResult = analyseBranch(items.get(i), model);
            warnings.addAll(branchResult.warnings);
            if (branchResult.errors.isEmpty()) {
                satisfiable++;
                branchConstraints.add(branchResult.combined);
            }
        }

        if (satisfiable < n) {
            errors.add(new VerificationFailure("rule-validation",
                    "AtLeast(" + n + ") structurally unsatisfiable: only " + satisfiable
                    + " of " + items.size() + " branches are satisfiable"));
        }

        return new GroupResult(errors, warnings, unionBranches(branchConstraints));
    }

    private static GroupResult analyseBranch(ConditionItem item, ModelDescriptor model) {
        return switch (item) {
            case ConditionItem.Line(Clause clause) -> {
                var constraints = extractConstraints(clause, model, false);
                yield new GroupResult(List.of(), List.of(), constraints);
            }
            case ConditionItem.Nested(ConditionGroup nested) -> analyseGroup(nested, model);
            case ConditionItem.Intro i -> new GroupResult(List.of(), List.of(), Map.of());
            case ConditionItem.Sequence s -> new GroupResult(List.of(), List.of(), Map.of());
        };
    }

    // ── Constraint extraction ───────────────────────────────────

    static Map<ConstraintKey, PropertyConstraint> extractConstraints(Clause clause, ModelDescriptor model, boolean negated) {
        return switch (clause) {
            case Clause.Compare c -> extractCompare(c, model, negated);
            case Clause.Between b -> extractBetween(b, model, negated);
            case Clause.State s -> extractState(s, model, negated);
            case Clause.Not(Clause inner) -> extractConstraints(inner, model, !negated);
            default -> Map.of();
        };
    }

    private static Map<ConstraintKey, PropertyConstraint> extractCompare(Clause.Compare c, ModelDescriptor model, boolean negated) {
        Value propSide; Value litSide; Op op;
        if (c.left() instanceof Value.Prop && c.right() instanceof Value.Literal) {
            propSide = c.left(); litSide = c.right(); op = c.op();
        } else if (c.right() instanceof Value.Prop && c.left() instanceof Value.Literal) {
            propSide = c.right(); litSide = c.left(); op = c.op().converse();
        } else {
            return Map.of();
        }

        var prop = (Value.Prop) propSide;
        var lit = (Value.Literal) litSide;
        var key = new ConstraintKey(thingKey(prop.thing()), prop.property());
        var pd = findProperty(prop.property(), model);
        if (pd == null) return Map.of();

        Comparable<?> value = normalise(lit.value());
        if (value == null) return Map.of();

        IntervalSet interval = switch (op) {
            case GT -> IntervalSet.of(Interval.atLeast(value, true));
            case GE -> IntervalSet.of(Interval.atLeast(value, false));
            case LT -> IntervalSet.of(Interval.atMost(value, true));
            case LE -> IntervalSet.of(Interval.atMost(value, false));
            case EQ -> IntervalSet.of(Interval.point(value));
            case NE -> IntervalSet.of(Interval.atMost(value, true))
                    .union(IntervalSet.of(Interval.atLeast(value, true)));
        };

        if (negated) interval = interval.complement();
        return Map.of(key, new PropertyConstraint.Range(interval, pd.valueKind()));
    }

    private static Map<ConstraintKey, PropertyConstraint> extractBetween(Clause.Between b, ModelDescriptor model, boolean negated) {
        if (!(b.value() instanceof Value.Prop prop)) return Map.of();
        if (!(b.low() instanceof Value.Literal lowLit)) return Map.of();
        if (!(b.high() instanceof Value.Literal highLit)) return Map.of();

        var key = new ConstraintKey(thingKey(prop.thing()), prop.property());
        var pd = findProperty(prop.property(), model);
        if (pd == null) return Map.of();

        Comparable<?> low = normalise(lowLit.value());
        Comparable<?> high = normalise(highLit.value());
        if (low == null || high == null) return Map.of();

        IntervalSet interval = IntervalSet.of(Interval.closed(low, high));
        if (negated) interval = interval.complement();
        return Map.of(key, new PropertyConstraint.Range(interval, pd.valueKind()));
    }

    private static Map<ConstraintKey, PropertyConstraint> extractState(Clause.State s, ModelDescriptor model, boolean negated) {
        var key = new ConstraintKey(thingKey(s.thing()), s.property());
        var pd = findProperty(s.property(), model);
        if (pd == null) return Map.of();

        boolean effectivelyNegated = s.negated() ^ negated;
        if (effectivelyNegated) {
            Set<String> domain = enumDomain(s.property(), model);
            var remaining = new LinkedHashSet<>(domain);
            remaining.remove(s.value().constant());
            return Map.of(key, new PropertyConstraint.Enum(new Discrete(remaining), pd.valueKind()));
        } else {
            return Map.of(key, new PropertyConstraint.Enum(new Discrete(Set.of(s.value().constant())), pd.valueKind()));
        }
    }

    // ── Relation assertion checking ─────────────────────────────

    static void collectRelationAssertions(Clause clause, ModelDescriptor model,
                                           boolean negated, Map<String, Set<String>> assertions) {
        switch (clause) {
            case Clause.Exists e -> {
                if (!negated) {
                    RelationDescriptor rel = findRelationDescriptor(e.relation(), model);
                    if (rel != null) {
                        RelationDescriptor inverse = findInverse(rel, model);
                        if (inverse != null && inverse.singleValued()) {
                            String relKey = e.relation().owner().name() + "." + e.relation().name();
                            assertions.computeIfAbsent(relKey, k -> new LinkedHashSet<>())
                                    .add(thingKey(e.owner()));
                        }
                    }
                }
            }
            case Clause.Not(Clause inner) -> {}
            default -> {}
        }
    }

    static void checkRelationConflicts(Map<String, Set<String>> assertions,
                                        List<VerificationFailure> errors) {
        for (var entry : assertions.entrySet()) {
            if (entry.getValue().size() > 1) {
                errors.add(new VerificationFailure("rule-validation",
                        "Conflicting owners for single-valued relation '" + entry.getKey()
                        + "': " + entry.getValue()));
            }
        }
    }

    // ── Helpers ─────────────────────────────────────────────────

    private static PropertyConstraint intersectConstraints(PropertyConstraint a, PropertyConstraint b) {
        return switch (a) {
            case PropertyConstraint.Range ra -> {
                if (!(b instanceof PropertyConstraint.Range rb)) yield null;
                var result = ra.intervals().intersect(rb.intervals());
                yield result.isEmpty() ? null : new PropertyConstraint.Range(result, ra.kind());
            }
            case PropertyConstraint.Enum ea -> {
                if (!(b instanceof PropertyConstraint.Enum eb)) yield null;
                var result = ea.values().intersect(eb.values());
                yield result.isEmpty() ? null : new PropertyConstraint.Enum(result, ea.kind());
            }
        };
    }

    private static boolean constraintEquals(PropertyConstraint a, PropertyConstraint b) {
        return switch (a) {
            case PropertyConstraint.Range ra ->
                    b instanceof PropertyConstraint.Range rb && ra.intervals().equals(rb.intervals());
            case PropertyConstraint.Enum ea ->
                    b instanceof PropertyConstraint.Enum eb && ea.values().equals(eb.values());
        };
    }

    private static boolean coversDomain(PropertyConstraint constraint, ConstraintKey key, ModelDescriptor model) {
        return switch (constraint) {
            case PropertyConstraint.Range r -> r.intervals().isUnbounded();
            case PropertyConstraint.Enum e -> {
                Set<String> domain = enumDomain(key.member(), model);
                yield !domain.isEmpty() && e.values().values().containsAll(domain);
            }
        };
    }

    private static Map<ConstraintKey, PropertyConstraint> complementConstraints(
            Map<ConstraintKey, PropertyConstraint> constraints, ModelDescriptor model) {
        Map<ConstraintKey, PropertyConstraint> result = new LinkedHashMap<>();
        for (var entry : constraints.entrySet()) {
            var complemented = switch (entry.getValue()) {
                case PropertyConstraint.Range r ->
                        new PropertyConstraint.Range(r.intervals().complement(), r.kind());
                case PropertyConstraint.Enum e -> {
                    Set<String> domain = enumDomain(entry.getKey().member(), model);
                    yield new PropertyConstraint.Enum(e.values().complement(domain), e.kind());
                }
            };
            result.put(entry.getKey(), complemented);
        }
        return result;
    }

    private static Map<ConstraintKey, PropertyConstraint> unionBranches(
            List<Map<ConstraintKey, PropertyConstraint>> branches) {
        if (branches.isEmpty()) return Map.of();
        Map<ConstraintKey, PropertyConstraint> result = new LinkedHashMap<>();
        for (var branch : branches) {
            for (var entry : branch.entrySet()) {
                result.merge(entry.getKey(), entry.getValue(), RuleValidation::unionConstraints);
            }
        }
        return result;
    }

    private static PropertyConstraint unionConstraints(PropertyConstraint a, PropertyConstraint b) {
        return switch (a) {
            case PropertyConstraint.Range ra -> {
                if (!(b instanceof PropertyConstraint.Range rb)) yield a;
                yield new PropertyConstraint.Range(ra.intervals().union(rb.intervals()), ra.kind());
            }
            case PropertyConstraint.Enum ea -> {
                if (!(b instanceof PropertyConstraint.Enum eb)) yield a;
                yield new PropertyConstraint.Enum(ea.values().union(eb.values()), ea.kind());
            }
        };
    }

    private static boolean branchesOverlap(Map<ConstraintKey, PropertyConstraint> a,
                                            Map<ConstraintKey, PropertyConstraint> b) {
        for (var key : a.keySet()) {
            var ca = a.get(key);
            var cb = b.get(key);
            if (cb == null) continue;
            var intersection = intersectConstraints(ca, cb);
            if (intersection == null) return false;
        }
        return true;
    }

    private static void checkSubsumption(List<Map<ConstraintKey, PropertyConstraint>> branches,
                                          List<VerificationFailure> warnings) {
        for (int i = 0; i < branches.size(); i++) {
            for (int j = i + 1; j < branches.size(); j++) {
                if (branchSubsumed(branches.get(i), branches.get(j))) {
                    warnings.add(new VerificationFailure("rule-validation",
                            "Branch " + (i + 1) + " is subsumed by branch " + (j + 1)));
                } else if (branchSubsumed(branches.get(j), branches.get(i))) {
                    warnings.add(new VerificationFailure("rule-validation",
                            "Branch " + (j + 1) + " is subsumed by branch " + (i + 1)));
                }
            }
        }
    }

    private static boolean branchSubsumed(Map<ConstraintKey, PropertyConstraint> sub,
                                           Map<ConstraintKey, PropertyConstraint> sup) {
        if (sub.isEmpty()) return false;
        if (!sub.keySet().containsAll(sup.keySet())) return false;
        for (var entry : sub.entrySet()) {
            var supConstraint = sup.get(entry.getKey());
            if (supConstraint == null) return false;
            boolean contains = switch (entry.getValue()) {
                case PropertyConstraint.Range sr ->
                        supConstraint instanceof PropertyConstraint.Range spr
                        && spr.intervals().contains(sr.intervals());
                case PropertyConstraint.Enum se ->
                        supConstraint instanceof PropertyConstraint.Enum spe
                        && spe.values().contains(se.values());
            };
            if (!contains) return false;
        }
        return true;
    }

    static String thingKey(Thing thing) {
        return switch (thing) {
            case Thing.Bound b -> "bound:" + b.binding().ordinal();
            case Thing.Nav n -> thingKey(n.from()) + "." + n.relation().name();
            case Thing.Select s -> thingKey(s.owner()) + "[" + s.relation().name() + "]";
            case Thing.Named n -> "named:" + n.name();
        };
    }

    static PropertyDescriptor findProperty(MemberId memberId, ModelDescriptor model) {
        for (var type : model.allTypes()) {
            for (var prop : model.propertiesOf(type.name())) {
                if (prop.memberId().equals(memberId)) return prop;
            }
        }
        return null;
    }

    private static Set<String> enumDomain(MemberId memberId, ModelDescriptor model) {
        var pd = findProperty(memberId, model);
        if (pd == null) return Set.of();
        Set<String> domain = new LinkedHashSet<>();
        for (EnumValueDescriptor evd : pd.enumValues()) {
            domain.add(evd.javaConstant());
        }
        return domain;
    }

    @SuppressWarnings("unchecked")
    private static Comparable<?> normalise(Object value) {
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Integer i) return BigDecimal.valueOf(i);
        if (value instanceof Long l) return BigDecimal.valueOf(l);
        if (value instanceof Double d) return BigDecimal.valueOf(d);
        if (value instanceof Comparable<?> c) return c;
        return null;
    }

    private static RelationDescriptor findRelationDescriptor(RelationId relId, ModelDescriptor model) {
        for (var type : model.allTypes()) {
            for (var rel : model.relationsOf(type.name())) {
                if (rel.memberId().owner().equals(relId.owner())
                    && rel.memberId().name().equals(relId.name())) {
                    return rel;
                }
            }
        }
        return null;
    }

    private static RelationDescriptor findInverse(RelationDescriptor forward, ModelDescriptor model) {
        RelationDescriptor.Direction inverseDir =
                forward.direction() == RelationDescriptor.Direction.FORWARD
                        ? RelationDescriptor.Direction.INVERSE
                        : RelationDescriptor.Direction.FORWARD;
        for (var rel : model.relationsOf(forward.targetType())) {
            if (rel.direction() == inverseDir && rel.javaName().equals(forward.javaName())) {
                return rel;
            }
        }
        return null;
    }
}
