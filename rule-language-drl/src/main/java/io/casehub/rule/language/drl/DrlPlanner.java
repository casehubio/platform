package io.casehub.rule.language.drl;

import io.casehub.rule.language.FiringAnalysis;
import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.tree.*;

import java.util.ArrayList;
import java.util.List;

public final class DrlPlanner {

    private DrlPlanner() {}

    public static DrlPlan plan(RuleTree rule, FiringAnalysis.FiringResult firingResult,
                                DroolsTarget target, ModelDescriptor descriptor) {
        var patterns = new ArrayList<DrlPattern>();

        collectPatterns(rule.conditions(), firingResult, descriptor, patterns);

        var consequences = new ArrayList<String>();
        for (var action : rule.actions()) {
            consequences.add("channels[\"actions\"].send(\"" + action.id().id() + "\");");
        }

        return new DrlPlan(rule.name(), target.packageName(), patterns, consequences);
    }

    private static void collectPatterns(ConditionGroup group, FiringAnalysis.FiringResult firingResult,
                                         ModelDescriptor descriptor, List<DrlPattern> patterns) {
        for (var item : group.items()) {
            switch (item) {
                case ConditionItem.Intro intro -> {
                    var id = intro.introduction().id();
                    var typeId = intro.introduction().type();
                    var typeDesc = descriptor.type(typeId.name());
                    String javaType = typeDesc != null && typeDesc.javaClass() != null
                            ? typeDesc.javaClass() : typeId.name();
                    String bindVar = "$b" + id.ordinal();
                    boolean existential = firingResult.isExistential(id);

                    var constraints = new ArrayList<String>();
                    var origin = intro.introduction().origin();
                    if (origin instanceof Introduction.Origin.Related rel) {
                        constraints.add(findJoinConstraint(rel, descriptor));
                        if (!rel.filter().isEmpty()) {
                            constraints.add(buildFilterConstraint(rel.filter(), typeId, descriptor));
                        }
                    }

                    patterns.add(new DrlPattern(id, typeId, javaType, bindVar,
                            existential, constraints));
                }
                case ConditionItem.Nested nested -> collectPatterns(nested.group(), firingResult, descriptor, patterns);
                case ConditionItem.Line ignored -> {}
            }
        }
    }

    private static String findJoinConstraint(Introduction.Origin.Related rel,
                                              ModelDescriptor descriptor) {
        String ownerVar = "$b" + rel.from().ordinal();
        for (var type : descriptor.allTypes()) {
            for (var rd : descriptor.relationsOf(type.name())) {
                if (rd.memberId().owner().equals(rel.relation().owner())
                        && rd.memberId().name().equals(rel.relation().name())) {
                    return "this memberOf " + ownerVar + "." + rd.javaName();
                }
            }
        }
        return "this memberOf " + ownerVar + "." + rel.relation().name();
    }

    private static String buildFilterConstraint(Filter filter, TypeId typeId,
                                                 ModelDescriptor descriptor) {
        if (filter.isEmpty()) return "";
        var sb = new StringBuilder();
        for (int i = 0; i < filter.values().size(); i++) {
            if (i > 0) sb.append(", ");
            var ev = filter.values().get(i);
            var prop = findProperty(ev.member(), typeId, descriptor);
            String javaName = prop != null ? prop.javaName() : ev.member().name();
            String javaType = prop != null ? prop.javaType() : "";
            sb.append(javaName).append(" == ").append(javaType).append(".").append(ev.constant());
        }
        return sb.toString();
    }

    private static PropertyDescriptor findProperty(MemberId memberId, TypeId typeId,
                                                    ModelDescriptor descriptor) {
        for (var pd : descriptor.propertiesOf(typeId.name())) {
            if (pd.memberId().equals(memberId)) return pd;
        }
        return null;
    }
}
