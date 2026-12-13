package io.casehub.rule.language.evaluation;

import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.ConditionGroup;
import io.casehub.rule.language.api.tree.ConditionItem;
import io.casehub.rule.language.api.tree.GroupKind;
import io.casehub.rule.language.api.tree.Op;
import io.casehub.rule.language.api.tree.Quantity;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;

import java.math.BigDecimal;
import java.util.List;

public final class RuleEvaluator {

    public EvalOutcome evaluate(RuleTree rule, EvalWorld world) {
        return evaluateGroup(rule.conditions(), world);
    }

    public EvalOutcome evaluateGroup(ConditionGroup group, EvalWorld world) {
        return switch (group.kind()) {
            case GroupKind.All ignored -> evaluateAll(group.items(), world);
            case GroupKind.Any ignored -> evaluateAny(group.items(), world);
            case GroupKind.None ignored -> evaluateNone(group.items(), world);
            case GroupKind.ExactlyOne ignored -> evaluateExactlyOne(group.items(), world);
            case GroupKind.AtLeast al -> evaluateAtLeast(group.items(), al.n(), world);
        };
    }

    private EvalOutcome evaluateAll(List<ConditionItem> items, EvalWorld world) {
        for (var item : items) {
            var outcome = evaluateItem(item, world);
            if (outcome instanceof EvalOutcome.Unsupported u) return u;
            if (outcome.doesNotFire()) return EvalOutcome.DoesNotFire.INSTANCE;
        }
        return EvalOutcome.Fires.INSTANCE;
    }

    private EvalOutcome evaluateAny(List<ConditionItem> items, EvalWorld world) {
        EvalOutcome.Unsupported unsupported = null;
        for (var item : items) {
            var outcome = evaluateItem(item, world);
            if (outcome instanceof EvalOutcome.Unsupported u) { unsupported = u; continue; }
            if (outcome.fires()) return EvalOutcome.Fires.INSTANCE;
        }
        return unsupported != null ? unsupported : EvalOutcome.DoesNotFire.INSTANCE;
    }

    private EvalOutcome evaluateNone(List<ConditionItem> items, EvalWorld world) {
        for (var item : items) {
            var outcome = evaluateItem(item, world);
            if (outcome instanceof EvalOutcome.Unsupported u) return u;
            if (outcome.fires()) return EvalOutcome.DoesNotFire.INSTANCE;
        }
        return EvalOutcome.Fires.INSTANCE;
    }

    private EvalOutcome evaluateExactlyOne(List<ConditionItem> items, EvalWorld world) {
        int count = 0;
        for (var item : items) {
            var outcome = evaluateItem(item, world);
            if (outcome instanceof EvalOutcome.Unsupported u) return u;
            if (outcome.fires()) count++;
        }
        return count == 1 ? EvalOutcome.Fires.INSTANCE : EvalOutcome.DoesNotFire.INSTANCE;
    }

    private EvalOutcome evaluateAtLeast(List<ConditionItem> items, int n, EvalWorld world) {
        int count = 0;
        for (var item : items) {
            var outcome = evaluateItem(item, world);
            if (outcome instanceof EvalOutcome.Unsupported u) return u;
            if (outcome.fires()) count++;
        }
        return count >= n ? EvalOutcome.Fires.INSTANCE : EvalOutcome.DoesNotFire.INSTANCE;
    }

    private EvalOutcome evaluateItem(ConditionItem item, EvalWorld world) {
        return switch (item) {
            case ConditionItem.Intro ignored -> EvalOutcome.Fires.INSTANCE;
            case ConditionItem.Line l -> evaluateClause(l.clause(), world);
            case ConditionItem.Nested n -> evaluateGroup(n.group(), world);
            case ConditionItem.Sequence ignored -> new EvalOutcome.Unsupported("event sequences are runtime-only, not evaluable in-process");
        };
    }

    EvalOutcome evaluateClause(Clause clause, EvalWorld world) {
        return switch (clause) {
            case Clause.Compare c    -> evaluateCompare(c, world);
            case Clause.Between b    -> evaluateBetween(b, world);
            case Clause.State s      -> evaluateState(s, world);
            case Clause.Exists e     -> evaluateExists(e, world);
            case Clause.Not n        -> invert(evaluateClause(n.clause(), world));
            case Clause.SameThing st -> evaluateSameThing(st, world);
            default -> new EvalOutcome.Unsupported("clause type: " + clause.getClass().getSimpleName());
        };
    }

    private EvalOutcome evaluateCompare(Clause.Compare c, EvalWorld world) {
        var left = resolveValue(c.left(), world);
        var right = resolveValue(c.right(), world);
        if (left instanceof EvalOutcome u) return u;
        if (right instanceof EvalOutcome u) return u;
        boolean result = compare(left, c.op(), right);
        return result ? EvalOutcome.Fires.INSTANCE : EvalOutcome.DoesNotFire.INSTANCE;
    }

    private EvalOutcome evaluateBetween(Clause.Between b, EvalWorld world) {
        var val = resolveValue(b.value(), world);
        var low = resolveValue(b.low(), world);
        var high = resolveValue(b.high(), world);
        if (val instanceof EvalOutcome u) return u;
        if (low instanceof EvalOutcome u) return u;
        if (high instanceof EvalOutcome u) return u;
        boolean result = compare(low, Op.LE, val) && compare(val, Op.LE, high);
        return result ? EvalOutcome.Fires.INSTANCE : EvalOutcome.DoesNotFire.INSTANCE;
    }

    private EvalOutcome evaluateState(Clause.State s, EvalWorld world) {
        var thing = resolveThing(s.thing(), world);
        if (thing == null) return new EvalOutcome.Unsupported("unresolvable thing");
        var actual = thing.props().get(s.property());
        boolean match = s.value().equals(actual);
        boolean fires = s.negated() ? !match : match;
        return fires ? EvalOutcome.Fires.INSTANCE : EvalOutcome.DoesNotFire.INSTANCE;
    }

    private EvalOutcome evaluateExists(Clause.Exists e, EvalWorld world) {
        if (e.window() != null) {
            return new EvalOutcome.Unsupported("windowed Exists not supported in evaluator");
        }
        var owner = resolveThing(e.owner(), world);
        if (owner == null) return new EvalOutcome.Unsupported("unresolvable owner");
        var related = owner.relations().getOrDefault(e.relation(), List.of());
        var filtered = e.filter().isEmpty() ? related : related.stream()
                .filter(f -> f.props().values().stream()
                        .anyMatch(v -> e.filter().values().contains(v)))
                .toList();
        int count = filtered.size();
        boolean fires = switch (e.quantity()) {
            case Quantity.Some ignored -> count > 0;
            case Quantity.None ignored -> count == 0;
            case Quantity.AtLeast al   -> count >= al.n();
            case Quantity.AtMost am    -> count <= am.n();
            case Quantity.Exactly ex   -> count == ex.n();
        };
        return fires ? EvalOutcome.Fires.INSTANCE : EvalOutcome.DoesNotFire.INSTANCE;
    }

    private EvalOutcome evaluateSameThing(Clause.SameThing st, EvalWorld world) {
        var a = resolveThing(st.a(), world);
        var b = resolveThing(st.b(), world);
        boolean same = a != null && a == b;
        boolean fires = st.negated() ? !same : same;
        return fires ? EvalOutcome.Fires.INSTANCE : EvalOutcome.DoesNotFire.INSTANCE;
    }

    private EvalOutcome invert(EvalOutcome outcome) {
        return switch (outcome) {
            case EvalOutcome.Fires f       -> EvalOutcome.DoesNotFire.INSTANCE;
            case EvalOutcome.DoesNotFire d -> EvalOutcome.Fires.INSTANCE;
            case EvalOutcome.Unsupported u -> u;
        };
    }

    private Object resolveValue(Value value, EvalWorld world) {
        return switch (value) {
            case Value.Literal l -> l.value();
            case Value.Prop p -> {
                var thing = resolveThing(p.thing(), world);
                if (thing == null) yield new EvalOutcome.Unsupported("prop thing null");
                var val = thing.props().get(p.property());
                yield val != null ? val : new EvalOutcome.Unsupported("property not set: " + p.property());
            }
            case Value.Times t -> {
                var operand = resolveValue(t.operand(), world);
                if (operand instanceof EvalOutcome u) yield u;
                yield multiplyByN(t.n(), operand);
            }
            case Value.Aggregate a -> new EvalOutcome.Unsupported("Aggregate values not supported");
        };
    }

    private FactObject resolveThing(Thing thing, EvalWorld world) {
        return switch (thing) {
            case Thing.Bound b -> world.bindings().get(b.binding());
            case Thing.Nav n -> {
                var from = resolveThing(n.from(), world);
                yield from == null ? null : from.relations().getOrDefault(n.relation(), List.of())
                        .stream().findFirst().orElse(null);
            }
            case Thing.Select s -> {
                var owner = resolveThing(s.owner(), world);
                if (owner == null) yield null;
                var candidates = owner.relations().getOrDefault(s.relation(), List.of());
                yield s.filter().isEmpty() ? candidates.stream().findFirst().orElse(null)
                        : candidates.stream()
                            .filter(f -> f.props().values().stream()
                                    .anyMatch(v -> s.filter().values().contains(v)))
                            .findFirst().orElse(null);
            }
            case Thing.Named ignored -> null;
        };
    }

    @SuppressWarnings("unchecked")
    private boolean compare(Object left, Op op, Object right) {
        if (left instanceof BigDecimal l && right instanceof BigDecimal r) {
            int cmp = l.compareTo(r);
            return switch (op) { case EQ -> cmp == 0; case NE -> cmp != 0;
                case GT -> cmp > 0; case LT -> cmp < 0; case GE -> cmp >= 0; case LE -> cmp <= 0; };
        }
        if (left instanceof Comparable lc) {
            int cmp = lc.compareTo(right);
            return switch (op) { case EQ -> cmp == 0; case NE -> cmp != 0;
                case GT -> cmp > 0; case LT -> cmp < 0; case GE -> cmp >= 0; case LE -> cmp <= 0; };
        }
        return op == Op.EQ ? left.equals(right) : !left.equals(right);
    }

    private Object multiplyByN(int n, Object operand) {
        if (operand instanceof BigDecimal bd) return bd.multiply(BigDecimal.valueOf(n));
        if (operand instanceof Long l) return l * n;
        return new EvalOutcome.Unsupported("Times operand not numeric: " + operand.getClass().getSimpleName());
    }
}
