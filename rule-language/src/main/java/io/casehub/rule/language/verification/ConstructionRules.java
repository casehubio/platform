package io.casehub.rule.language.verification;

import io.casehub.rule.language.api.MatchResult.VerificationFailure;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.RelationDescriptor;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.Thing;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ConstructionRules {

    private ConstructionRules() {}

    public static List<VerificationFailure> check(Clause tree, ModelDescriptor model) {
        return check(tree, model, null);
    }

    public static List<VerificationFailure> check(Clause tree, ModelDescriptor model, TypeId rootType) {
        List<VerificationFailure> failures = new ArrayList<>();
        checkClause(tree, model, rootType, failures);
        return failures;
    }

    public static List<VerificationFailure> checkNameConsistency(List<Clause> clauses) {
        List<VerificationFailure> failures  = new ArrayList<>();
        Map<String, TypeId>       nameTypes = new LinkedHashMap<>();

        for (Clause clause : clauses) {
            collectNameDeclarations(clause, nameTypes, failures);
        }
        return failures;
    }

    private static void collectNameDeclarations(Clause clause, Map<String, TypeId> nameTypes,
                                                List<VerificationFailure> failures) {
        switch (clause) {
            case Clause.NameType nt -> {
                TypeId existing = nameTypes.get(nt.name());
                if (existing != null && !existing.equals(nt.type())) {
                    failures.add(new VerificationFailure("construction",
                                                         "Conflicting name types: '" + nt.name() + "' declared as both " +
                                                         existing.name() + " and " + nt.type().name()));
                } else {
                    nameTypes.put(nt.name(), nt.type());
                }
            }
            case Clause.Not n -> collectNameDeclarations(n.clause(), nameTypes, failures);
            default -> {}
        }
    }


    private static void checkClause(Clause clause, ModelDescriptor model, TypeId rootType,
                                    List<VerificationFailure> failures) {
        switch (clause) {
            case Clause.Compare c -> checkCompare(c, failures);
            case Clause.SameThing st -> checkSameThing(st, failures);
            case Clause.Not n -> checkClause(n.clause(), model, rootType, failures);
            case Clause.Exists e -> checkExists(e, model, rootType, failures);
            case Clause.State s -> checkState(s, model, rootType, failures);
            case Clause.Between b -> {}
            case Clause.DateRelation d -> {}
            case Clause.Change ch -> {}
            case Clause.NameType nt -> {}
        }
    }

    private static void checkCompare(Clause.Compare c, List<VerificationFailure> failures) {
        if (c.left().equals(c.right())) {
            failures.add(new VerificationFailure("construction",
                                                 "Self-comparison: left and right sides are identical"));
        }
    }

    private static void checkSameThing(Clause.SameThing st, List<VerificationFailure> failures) {
        if (st.a().equals(st.b())) {
            failures.add(new VerificationFailure("construction",
                                                 "SameThing with identical things is always trivially true"));
        }
    }

    private static void checkExists(Clause.Exists e, ModelDescriptor model, TypeId rootType,
                                    List<VerificationFailure> failures) {
        if (rootType != null) {
            checkRelationDirection(e.owner(), e.relation(), model, rootType, failures);
        }
    }

    private static void checkState(Clause.State s, ModelDescriptor model, TypeId rootType,
                                   List<VerificationFailure> failures) {
        if (rootType != null) {
            TypeId thingType = resolveThingType(s.thing(), rootType, model);
            if (thingType != null && s.property() != null) {
                TypeId propertyOwner = s.property().owner();
                if (!propertyOwner.equals(thingType)) {
                    failures.add(new VerificationFailure("construction",
                                                         "Property '" + s.property().name() + "' belongs to " +
                                                         propertyOwner.name() + " but is used on " + thingType.name()));
                }
            }
        }
    }

    private static void checkRelationDirection(Thing owner, RelationId relation,
                                               ModelDescriptor model, TypeId rootType,
                                               List<VerificationFailure> failures) {
        TypeId ownerType = resolveThingType(owner, rootType, model);
        if (ownerType == null) {return;}

        TypeId relationOwner = relation.owner();
        if (relationOwner.equals(ownerType)) {return;}

        failures.add(new VerificationFailure("construction",
                                             "Relation '" + relation.name() + "' belongs to " +
                                             relationOwner.name() + " but is used on " + ownerType.name()));
    }

    static TypeId resolveThingType(Thing thing, TypeId rootType, ModelDescriptor model) {
        return switch (thing) {
            case Thing.Bound b -> rootType;
            case Thing.Nav nav -> {
                RelationDescriptor rel = findRelation(nav.relation(), model);
                if (rel != null) {yield new TypeId(rootType.namespace(), rel.targetType());}
                yield null;
            }
            case Thing.Named n -> n.type();
            case Thing.Select s -> {
                RelationDescriptor rel = findRelation(s.relation(), model);
                if (rel != null) {yield new TypeId(rootType.namespace(), rel.targetType());}
                yield null;
            }
        };
    }

    static RelationDescriptor findRelation(RelationId relId, ModelDescriptor model) {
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
}
