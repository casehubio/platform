package io.casehub.rule.language.verification;

import io.casehub.rule.language.api.MatchResult.VerificationFailure;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.RelationDescriptor;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    public static List<VerificationFailure> checkIndefiniteScope(List<Clause> clauses,
                                                                 ModelDescriptor model) {
        List<VerificationFailure> failures     = new ArrayList<>();
        Set<String>               negatedTypes = new LinkedHashSet<>();
        Set<String>               freeTypes    = new LinkedHashSet<>();

        for (Clause clause : clauses) {
            collectExistsTypes(clause, model, false, negatedTypes, freeTypes);
        }

        for (String type : negatedTypes) {
            if (freeTypes.contains(type)) {
                failures.add(new VerificationFailure("construction",
                                                     "Indefinite '" + type + "' introduced inside negation also declared outside it"));
            }
        }
        return failures;
    }

    // Only Exists introduces types; only Not changes negation scope.
// Other clause types (Compare, Between, State, Change) are leaf-level
// and do not contain nested Exists clauses in the current tree grammar.
// Double negation is treated as single negation (conservative) — the
// parser normalises double negation before this stage.
    private static void collectExistsTypes(Clause clause, ModelDescriptor model,
                                           boolean insideNegation,
                                           Set<String> negatedTypes, Set<String> freeTypes) {
        switch (clause) {
            case Clause.Exists e -> {
                RelationDescriptor rel = findRelation(e.relation(), model);
                if (rel != null) {
                    if (insideNegation) {
                        negatedTypes.add(rel.targetType());
                    } else {
                        freeTypes.add(rel.targetType());
                    }
                }
            }
            case Clause.Not n -> collectExistsTypes(n.clause(), model, true, negatedTypes, freeTypes);
            default -> {}
        }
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
            case Clause.Compare c -> {
                checkCompare(c, failures);
                checkValuesDirection(c.left(), c.right(), model, rootType, failures);
            }
            case Clause.SameThing st -> checkSameThing(st, failures);
            case Clause.Not n -> checkClause(n.clause(), model, rootType, failures);
            case Clause.Exists e -> checkExists(e, model, rootType, failures);
            case Clause.State s -> checkState(s, model, rootType, failures);
            case Clause.Between b -> {
                checkBetween(b, failures);
                checkValuesDirection(b.low(), b.high(), model, rootType, failures);
                checkValueDirection(b.value(), model, rootType, failures);
            }
            case Clause.DateRelation d -> {}
            case Clause.Change ch -> checkChange(ch, model, rootType, failures);
            case Clause.NameType nt -> {}
            case Clause.DefinitionRef dr -> {}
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

    private static void checkBetween(Clause.Between b, List<VerificationFailure> failures) {
        if (b.low().equals(b.high())) {
            failures.add(new VerificationFailure("construction",
                                                 "Self-comparison: between bounds are identical"));
        }
    }

    private static void checkChange(Clause.Change ch, ModelDescriptor model, TypeId rootType,
                                    List<VerificationFailure> failures) {
        if (rootType != null) {
            TypeId thingType = resolveThingType(ch.thing(), rootType, model);
            if (thingType != null && ch.property() != null) {
                TypeId propertyOwner = ch.property().owner();
                if (!propertyOwner.equals(thingType)) {
                    failures.add(new VerificationFailure("construction",
                                                         "Property '" + ch.property().name() + "' belongs to " +
                                                         propertyOwner.name() + " but is used on " + thingType.name()));
                }
            }
        }
    }

    private static void checkValueDirection(Value value, ModelDescriptor model, TypeId rootType,
                                            List<VerificationFailure> failures) {
        if (rootType == null) {return;}
        if (value instanceof Value.Aggregate agg) {
            checkRelationDirection(agg.owner(), agg.relation(), model, rootType, failures);
        }
    }

    private static void checkValuesDirection(Value left, Value right, ModelDescriptor model,
                                             TypeId rootType, List<VerificationFailure> failures) {
        checkValueDirection(left, model, rootType, failures);
        checkValueDirection(right, model, rootType, failures);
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
