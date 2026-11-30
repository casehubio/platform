package io.casehub.rule.language.api;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * An immutable implementation of {@link ModelDescriptor} backed by maps.
 */
public final class SimpleModelDescriptor implements ModelDescriptor {

    private final String name;
    private final Map<String, TypeDescriptor> typesByName;
    private final Map<String, TypeDescriptor> typesByWord;
    private final Map<String, List<PropertyDescriptor>> properties;
    private final Map<String, List<RelationDescriptor>> relations;

    public SimpleModelDescriptor(
            String name,
            Map<String, TypeDescriptor> typesByName,
            Map<String, List<PropertyDescriptor>> properties,
            Map<String, List<RelationDescriptor>> relations) {
        this.name = Objects.requireNonNull(name, "name");
        this.typesByName = Map.copyOf(typesByName);
        this.typesByWord = new LinkedHashMap<>();
        for (var td : typesByName.values()) {
            typesByWord.put(td.word(), td);
        }
        this.properties = Map.copyOf(properties);
        this.relations = Map.copyOf(relations);
    }

    @Override
    public String name() { return name; }

    @Override
    public TypeDescriptor type(String name) { return typesByName.get(name); }

    @Override
    public TypeDescriptor typeByWord(String word) { return typesByWord.get(word); }

    @Override
    public List<PropertyDescriptor> propertiesOf(String typeName) {
        return properties.getOrDefault(typeName, List.of());
    }

    @Override
    public List<RelationDescriptor> relationsOf(String typeName) {
        return relations.getOrDefault(typeName, List.of());
    }

    @Override
    public Collection<TypeDescriptor> allTypes() { return typesByName.values(); }
}
