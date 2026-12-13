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
            case Clause.State s -> s.property().owner();
            case Clause.Exists e -> e.relation().owner();
            case Clause.Not n -> subjectTypeOf(n.clause());
            default -> null;
        };
    }

    private TypeId propMemberOwner(Value value) {
        if (!(value instanceof Value.Prop p)) return null;
        return p.property().owner();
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
                                     Map<BindingId, TypeId> types) {
        for (var item : group.items()) {
            switch (item) {
                case ConditionItem.Intro ignored -> {}
                case ConditionItem.Line l -> assignClauseValues(l.clause(), builders, types, true);
                case ConditionItem.Nested n -> assignTypicalValues(n.group(), builders, types);
                case ConditionItem.Sequence ignored -> {}
            }
        }
    }

    private void assignClauseValues(Clause clause, Map<BindingId, FactObject.Builder> builders,
                                     Map<BindingId, TypeId> types, boolean mustFire) {
        switch (clause) {
            case Clause.Compare c -> {
                if (c.left() instanceof Value.Prop p && c.right() instanceof Value.Literal lit) {
                    var binding = resolveBinding(p.thing());
                    if (binding != null && builders.containsKey(binding)) {
                        var ownerType = types.get(binding);
                        var val = firingValue(lit.value(), c.op(), stepFor(p.property(), ownerType));
                        builders.get(binding).prop(p.property(), val);
                    }
                }
            }
            case Clause.State s -> {
                var binding = resolveBinding(s.thing());
                if (binding != null && builders.containsKey(binding)) {
                    Object target = mustFire != s.negated() ? s.value()
                            : alternateEnum(s.value(), types.get(binding));
                    builders.get(binding).prop(s.property(), target);
                }
            }
            case Clause.Exists e -> {
                var ownerBinding = resolveBinding(e.owner());
                if (ownerBinding != null && builders.containsKey(ownerBinding)) {
                    var ownerType = types.get(ownerBinding);
                    var relatedType = relatedTypeOf(ownerType, e.relation());
                    if (relatedType != null) {
                        var relFact = FactObject.builder(relatedType);
                        if (!e.filter().isEmpty()) {
                            var propId = firstEnumPropOf(relatedType);
                            if (propId != null) relFact.prop(propId, e.filter().values().get(0));
                        }
                        builders.get(ownerBinding).relation(e.relation(), relFact.build());
                    }
                }
            }
            case Clause.Not n -> assignClauseValues(n.clause(), builders, types, !mustFire);
            default -> {} // unsupported clause types — leave properties unset
        }
    }

    private BoundaryRow buildBoundaryRow(LeafClause leaf, EvalWorld typicalWorld, RuleTree rule,
                                          Map<BindingId, TypeId> types) {
        if (!(leaf.clause() instanceof Clause.Compare c)) return null;
        if (!(c.left() instanceof Value.Prop p) || !(c.right() instanceof Value.Literal lit)) return null;
        if (!(lit.value() instanceof BigDecimal threshold)) return null;

        var binding = resolveBinding(p.thing());
        if (binding == null) return null;

        var ownerType = types.get(binding);
        var step = stepFor(p.property(), ownerType);

        var boundaryVal = boundaryNonFiring(threshold, c.op(), step);
        var firingVal = boundaryFiring(threshold, c.op(), step);

        // Build non-firing world
        var nonFiringBindings = rebuildWith(typicalWorld, binding, p.property(), boundaryVal);
        // Build firing world
        var firingBindings = rebuildWith(typicalWorld, binding, p.property(), firingVal);

        var nonFiringWorld = new EvalWorld(nonFiringBindings);
        var firingWorld = new EvalWorld(firingBindings);

        // Keep row only if this condition decides the outcome at both cells
        if (evaluator.evaluate(rule, nonFiringWorld).fires() ||
                !evaluator.evaluate(rule, firingWorld).fires()) return null;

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
