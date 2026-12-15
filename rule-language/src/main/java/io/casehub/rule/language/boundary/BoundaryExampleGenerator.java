package io.casehub.rule.language.boundary;

import io.casehub.rule.language.api.EnumValueId;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.ValueKind;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.ConditionGroup;
import io.casehub.rule.language.api.tree.ConditionItem;
import io.casehub.rule.language.api.tree.Op;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;
import io.casehub.rule.language.evaluation.EvalWorld;
import io.casehub.rule.language.evaluation.FactObject;
import io.casehub.rule.language.evaluation.RuleEvaluator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BoundaryExampleGenerator {

    private final ModelDescriptor descriptor;
    private final RuleEvaluator evaluator;

    public BoundaryExampleGenerator(ModelDescriptor descriptor, RuleEvaluator evaluator) {
        this.descriptor = descriptor;
        this.evaluator = evaluator;
    }

    public BoundaryExampleSet generate(RuleTree rule) {
        // Step 1: collect the implicit subject — BindingId(0) is always the root
        var bindings = new LinkedHashMap<BindingId, FactObject.Builder>();
        var bindingTypes = new LinkedHashMap<BindingId, TypeId>();
        collectRootBinding(rule.conditions(), bindings, bindingTypes);

        // Step 2: assign typical values to satisfy all conditions
        assignTypicalValues(rule.conditions(), bindings, bindingTypes);

        // Step 3: build typical world and verify it fires
        EvalWorld typical = build(bindings);
        boolean fires = evaluator.evaluate(rule, typical).fires();
        var typicalCase = new BoundaryCase(typical,
                fires ? "TYPICAL CASE — fires" : "TYPICAL CASE — could not construct firing world");

        // Step 4: generate boundary rows from leaf Compare clauses
        var rows = new ArrayList<BoundaryRow>();
        var leafCollector = new ArrayList<LeafClause>();
        collectLeaves(rule.conditions(), leafCollector, "");
        for (var leaf : leafCollector) {
            var row = buildBoundaryRow(leaf, typical, rule, bindingTypes);
            if (row != null) rows.add(row);
        }

        return new BoundaryExampleSet(rule.name(), typicalCase, List.of(), rows, List.of());
    }

    private record LeafClause(String label, Clause clause) {}

    private void collectRootBinding(ConditionGroup group,
                                    Map<BindingId, FactObject.Builder> builders,
                                    Map<BindingId, TypeId> types) {
        for (var item : group.items()) {
            switch (item) {
                case ConditionItem.Line l -> {
                    var typeId = subjectTypeOf(l.clause());
                    if (typeId != null && !builders.containsKey(new BindingId(0))) {
                        builders.put(new BindingId(0), FactObject.builder(typeId));
                        types.put(new BindingId(0), typeId);
                    }
                }
                case ConditionItem.Nested n -> collectRootBinding(n.group(), builders, types);
                case ConditionItem.Intro ignored -> {}
                case ConditionItem.Sequence ignored -> {}
            }
        }
    }

    private TypeId subjectTypeOf(Clause clause) {
        return switch (clause) {
            case Clause.Compare c -> propMemberOwner(c.left());
            case Clause.State s -> rootThingType(s.thing(), s.property().owner());
            case Clause.Exists e -> rootThingType(e.owner(), e.relation().owner());
            case Clause.Not n -> subjectTypeOf(n.clause());
            default -> null;
        };
    }

    private TypeId propMemberOwner(Value value) {
        if (!(value instanceof Value.Prop p)) {return null;}
        return rootThingType(p.thing(), p.property().owner());
    }

    private TypeId rootThingType(Thing thing, TypeId directOwner) {
        return switch (thing) {
            case Thing.Bound b -> directOwner;
            case Thing.Nav n -> rootThingType(n.from(), n.relation().owner());
            case Thing.Select s -> rootThingType(s.owner(), directOwner);
            case Thing.Named nm -> directOwner;
        };
    }


    private void collectLeaves(ConditionGroup group, List<LeafClause> out, String prefix) {
        int idx = 0;
        for (var item : group.items()) {
            switch (item) {
                case ConditionItem.Intro ignored -> {}
                case ConditionItem.Line l -> {
                    idx++;
                    out.add(new LeafClause(prefix.isEmpty() ? String.valueOf(idx) : prefix + "." + idx, l.clause()));
                }
                case ConditionItem.Nested n -> {
                    idx++;
                    collectLeaves(n.group(), out, prefix.isEmpty() ? String.valueOf(idx) : prefix + "." + idx);
                }
                case ConditionItem.Sequence ignored -> {}
            }
        }
    }

    private void assignTypicalValues(ConditionGroup group,
                                     Map<BindingId, FactObject.Builder> builders,
                                     Map<BindingId, TypeId> types) {        // navAccum accumulates properties for Nav-accessed related objects so that
        // multiple clauses targeting the same (root, relation) don't overwrite each other.
        Map<NavKey, java.util.AbstractMap.SimpleEntry<TypeId, Map<MemberId, Object>>> navAccum =
                new java.util.LinkedHashMap<>();
        accumulateGroup(group, builders, types, navAccum, true);
        // Wire all accumulated nav objects into root builders
        navAccum.forEach((key, typeAndProps) -> {
            var rootBuilder = builders.get(key.root());
            if (rootBuilder != null) {
                var relFact = FactObject.builder(typeAndProps.getKey());
                typeAndProps.getValue().forEach(relFact::prop);
                rootBuilder.relation(key.rel(), relFact.build());
            }
        });
    }

    private record NavKey(BindingId root, RelationId rel) {}

    private void accumulateGroup(ConditionGroup group,
                                 Map<BindingId, FactObject.Builder> builders,
                                 Map<BindingId, TypeId> types,
                                 Map<NavKey, java.util.AbstractMap.SimpleEntry<TypeId, Map<MemberId, Object>>> navAccum,
                                 boolean mustFire) {
        for (var item : group.items()) {
            switch (item) {
                case ConditionItem.Intro ignored -> {}
                case ConditionItem.Line l -> accumulateClause(l.clause(), builders, types, navAccum, mustFire);
                case ConditionItem.Nested n -> accumulateGroup(n.group(), builders, types, navAccum, mustFire);
                case ConditionItem.Sequence ignored -> {}
            }
        }
    }


    private void accumulateClause(Clause clause,
                                  Map<BindingId, FactObject.Builder> builders,
                                  Map<BindingId, TypeId> types,
                                  Map<NavKey, java.util.AbstractMap.SimpleEntry<TypeId, Map<MemberId, Object>>> navAccum,
                                  boolean mustFire) {
        switch (clause) {
            case Clause.Compare c -> {
                if (c.left() instanceof Value.Prop p && c.right() instanceof Value.Literal lit) {
                    if (p.thing() instanceof Thing.Nav n) {
                        var rootBinding = resolveBinding(n.from());
                        if (rootBinding != null && builders.containsKey(rootBinding)) {
                            var rootType   = types.get(rootBinding);
                            var targetType = relatedTypeOf(rootType, n.relation());
                            if (targetType != null) {
                                var step = stepFor(p.property(), targetType);
                                var val  = firingValue(lit.value(), c.op(), step);
                                navAccum.computeIfAbsent(new NavKey(rootBinding, n.relation()),
                                                         k -> new java.util.AbstractMap.SimpleEntry<>(targetType, new java.util.LinkedHashMap<>()))
                                        .getValue().put(p.property(), val);
                            }
                        }
                    } else {
                        var binding = resolveBinding(p.thing());
                        if (binding != null && builders.containsKey(binding)) {
                            var ownerType = types.get(binding);
                            var val       = firingValue(lit.value(), c.op(), stepFor(p.property(), ownerType));
                            builders.get(binding).prop(p.property(), val);
                        }
                    }
                }
            }
            case Clause.State s -> {
                if (s.thing() instanceof Thing.Nav n) {
                    var rootBinding = resolveBinding(n.from());
                    if (rootBinding != null && builders.containsKey(rootBinding)) {
                        var rootType   = types.get(rootBinding);
                        var targetType = relatedTypeOf(rootType, n.relation());
                        if (targetType != null) {
                            Object target = mustFire != s.negated() ? s.value()
                                                                    : alternateEnum(s.value(), targetType);
                            navAccum.computeIfAbsent(new NavKey(rootBinding, n.relation()),
                                                     k -> new java.util.AbstractMap.SimpleEntry<>(targetType, new java.util.LinkedHashMap<>()))
                                    .getValue().put(s.property(), target);
                        }
                    }
                } else {
                    var binding = resolveBinding(s.thing());
                    if (binding != null && builders.containsKey(binding)) {
                        Object target = mustFire != s.negated() ? s.value()
                                                                : alternateEnum(s.value(), types.get(binding));
                        builders.get(binding).prop(s.property(), target);
                    }
                }
            }
            case Clause.Exists e -> {
                var ownerBinding = resolveBinding(e.owner());
                if (ownerBinding != null && builders.containsKey(ownerBinding)) {
                    var ownerType   = types.get(ownerBinding);
                    var relatedType = relatedTypeOf(ownerType, e.relation());
                    if (relatedType != null) {
                        var key = new NavKey(ownerBinding, e.relation());
                        var entry = navAccum.computeIfAbsent(key,
                                                             k -> new java.util.AbstractMap.SimpleEntry<>(relatedType, new java.util.LinkedHashMap<>()));
                        if (!e.filter().isEmpty()) {
                            var propId = firstEnumPropOf(relatedType);
                            if (propId != null) {entry.getValue().put(propId, e.filter().values().get(0));}
                        }
                    }
                }
            }
            case Clause.Not n -> accumulateClause(n.clause(), builders, types, navAccum, !mustFire);
            default -> {}
        }
    }


    private BoundaryRow buildBoundaryRow(LeafClause leaf, EvalWorld typicalWorld, RuleTree rule,
                                         Map<BindingId, TypeId> types) {
        if (!(leaf.clause() instanceof Clause.Compare c)) {return null;}
        if (!(c.left() instanceof Value.Prop p) || !(c.right() instanceof Value.Literal lit)) {return null;}
        if (!(lit.value() instanceof BigDecimal threshold)) {return null;}

        Map<BindingId, FactObject> nonFiringBindings;
        Map<BindingId, FactObject> firingBindings;
        Object                     boundaryVal;
        Object                     firingVal;

        if (p.thing() instanceof Thing.Nav) {
            // Nav path of any depth: extract the full relation chain and use path-based rebuild
            var rootBinding = rootBindingOf(p.thing());
            if (rootBinding == null) {return null;}
            var path       = navPathFrom(p.thing());
            var targetType = resolveNavTargetType(rootBinding, path, types);
            if (targetType == null) {return null;}
            var step = stepFor(p.property(), targetType);
            boundaryVal       = boundaryNonFiring(threshold, c.op(), step);
            firingVal         = boundaryFiring(threshold, c.op(), step);
            nonFiringBindings = rebuildAlongPath(typicalWorld, rootBinding, path, p.property(), boundaryVal);
            firingBindings    = rebuildAlongPath(typicalWorld, rootBinding, path, p.property(), firingVal);
        } else {
            // Direct: property on the directly bound object
            var binding = resolveBinding(p.thing());
            if (binding == null) {return null;}
            var ownerType = types.get(binding);
            var step      = stepFor(p.property(), ownerType);
            boundaryVal       = boundaryNonFiring(threshold, c.op(), step);
            firingVal         = boundaryFiring(threshold, c.op(), step);
            nonFiringBindings = rebuildWith(typicalWorld, binding, p.property(), boundaryVal);
            firingBindings    = rebuildWith(typicalWorld, binding, p.property(), firingVal);
        }

        var nonFiringWorld = new EvalWorld(nonFiringBindings);
        var firingWorld    = new EvalWorld(firingBindings);

        if (evaluator.evaluate(rule, nonFiringWorld).fires() ||
            !evaluator.evaluate(rule, firingWorld).fires()) {return null;}

        return new BoundaryRow(
                leaf.label(),
                nonFiringWorld, formatValue(boundaryVal) + ": does not fire",
                firingWorld, formatValue(firingVal) + ": fires"
        );
    }

    private Map<BindingId, FactObject> rebuildWith(EvalWorld base, BindingId targetBinding,
                                                     MemberId targetProp, Object newValue) {
        var result = new LinkedHashMap<BindingId, FactObject>();
        base.bindings().forEach((id, fact) -> {
            if (id.equals(targetBinding)) {
                var propMap = new LinkedHashMap<>(fact.props());
                propMap.put(targetProp, newValue);
                result.put(id, new FactObject(fact.type(), propMap, fact.relations()));
            } else {
                result.put(id, fact);
            }
        });
        return result;
    }

    private Map<BindingId, FactObject> rebuildNavWith(EvalWorld base, BindingId rootBinding,
                                                      RelationId relation, MemberId targetProp,
                                                      Object newValue) {
        return rebuildAlongPath(base, rootBinding, List.of(relation), targetProp, newValue);
    }

    Map<BindingId, FactObject> rebuildAlongPath(EvalWorld base, BindingId rootBinding,
                                                List<RelationId> path, MemberId targetProp,
                                                Object newValue) {
        var result = new LinkedHashMap<BindingId, FactObject>();
        base.bindings().forEach((id, fact) ->
                                        result.put(id, id.equals(rootBinding)
                                                       ? rebuildFactAlongPath(fact, path, 0, targetProp, newValue)
                                                       : fact));
        return result;
    }

    private FactObject rebuildFactAlongPath(FactObject fact, List<RelationId> path, int depth,
                                            MemberId targetProp, Object newValue) {
        if (depth == path.size()) {
            var newProps = new java.util.LinkedHashMap<>(fact.props());
            newProps.put(targetProp, newValue);
            return new FactObject(fact.type(), newProps, fact.relations());
        }
        var rel     = path.get(depth);
        var related = fact.relations().getOrDefault(rel, List.of());
        if (related.isEmpty()) {return fact;}
        var updated = rebuildFactAlongPath(related.get(0), path, depth + 1, targetProp, newValue);
        var newRels = new java.util.LinkedHashMap<>(fact.relations());
        newRels.put(rel, List.of(updated));
        return new FactObject(fact.type(), fact.props(), newRels);
    }

    /**
     * Extracts the full relation path from a Nav chain in root-first order.
     */
    private static List<RelationId> navPathFrom(Thing thing) {
        var path = new java.util.ArrayList<RelationId>();
        while (thing instanceof Thing.Nav n) {
            path.add(0, n.relation());
            thing = n.from();
        }
        return path;
    }

    /**
     * Returns the innermost Bound's BindingId from any depth of Nav chain.
     */
    private static BindingId rootBindingOf(Thing thing) {
        return switch (thing) {
            case Thing.Bound b -> b.binding();
            case Thing.Nav n -> rootBindingOf(n.from());
            case Thing.Select s -> rootBindingOf(s.owner());
            case Thing.Named nm -> null;
        };
    }

    /**
     * Follows a path of RelationIds from a root type, returning the terminal type.
     */
    private TypeId resolveNavTargetType(BindingId rootBinding, List<RelationId> path,
                                        Map<BindingId, TypeId> types) {
        var current = types.get(rootBinding);
        for (var rel : path) {
            current = relatedTypeOf(current, rel);
            if (current == null) {return null;}
        }
        return current;
    }


    private Object firingValue(Object threshold, Op op, BigDecimal step) {
        if (!(threshold instanceof BigDecimal bd)) return threshold;
        return switch (op) {
            case GT, GE -> bd.add(step.multiply(BigDecimal.valueOf(125)).divide(BigDecimal.valueOf(100)));
            case LT, LE -> bd.subtract(step.multiply(BigDecimal.valueOf(125)).divide(BigDecimal.valueOf(100)));
            case EQ, NE -> bd;
        };
    }

    private Object boundaryNonFiring(BigDecimal threshold, Op op, BigDecimal step) {
        return switch (op) {
            case GT -> threshold;                       // at exact threshold: doesn't fire for GT
            case GE -> threshold.subtract(step);
            case LT -> threshold;
            case LE -> threshold.add(step);
            case EQ -> threshold.add(step);
            case NE -> threshold;
        };
    }

    private Object boundaryFiring(BigDecimal threshold, Op op, BigDecimal step) {
        return switch (op) {
            case GT -> threshold.add(step);             // just over: fires
            case GE -> threshold;
            case LT -> threshold.subtract(step);
            case LE -> threshold;
            case EQ -> threshold;
            case NE -> threshold.add(step);
        };
    }

    private BigDecimal stepFor(MemberId prop, TypeId ownerType) {
        if (ownerType != null) {
            for (var pd : descriptor.propertiesOf(ownerType.name())) {
                if (pd.memberId().equals(prop)) return defaultStep(pd.valueKind());
            }
        }
        return BigDecimal.ONE;
    }

    private BigDecimal defaultStep(ValueKind kind) {
        return switch (kind) {
            case MONEY -> new BigDecimal("0.01");
            case NUMBER -> BigDecimal.ONE;
            case DATE, DURATION -> BigDecimal.ONE;
            default -> BigDecimal.ONE;
        };
    }

    private BindingId resolveBinding(Thing thing) {
        return switch (thing) {
            case Thing.Bound b -> b.binding();
            default -> null;
        };
    }

    private TypeId relatedTypeOf(TypeId ownerType, RelationId rel) {
        if (ownerType == null) return null;
        for (var rd : descriptor.relationsOf(ownerType.name())) {
            if (rd.memberId().name().equals(rel.name())) {
                return new TypeId(ownerType.namespace(), rd.targetType());
            }
        }
        return null;
    }

    private MemberId firstEnumPropOf(TypeId type) {
        for (var pd : descriptor.propertiesOf(type.name())) {
            if (pd.valueKind() == ValueKind.ENUM) return pd.memberId();
        }
        return null;
    }

    private Object alternateEnum(EnumValueId target, TypeId type) {
        if (type == null) return null;
        for (var pd : descriptor.propertiesOf(type.name())) {
            if (pd.memberId().equals(target.member())) {
                return pd.enumValues().stream()
                        .map(ev -> new EnumValueId(target.member(), ev.javaConstant()))
                        .filter(id -> !id.equals(target))
                        .findFirst().orElse(target);
            }
        }
        return target;
    }

    private EvalWorld build(Map<BindingId, FactObject.Builder> builders) {
        var map = new LinkedHashMap<BindingId, FactObject>();
        builders.forEach((id, b) -> map.put(id, b.build()));
        return new EvalWorld(map);
    }

    private String formatValue(Object value) {
        if (value instanceof BigDecimal bd) return bd.stripTrailingZeros().toPlainString();
        return String.valueOf(value);
    }
}
