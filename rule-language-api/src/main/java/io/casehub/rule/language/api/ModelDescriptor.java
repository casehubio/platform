package io.casehub.rule.language.api;

import java.util.Collection;
import java.util.List;

/**
 * A descriptor of a data model: its types, properties, enum values and relations.
 * <p>
 * The lexicon, the clause shapes and the tree all refer to this descriptor.
 * It is built once from Java classes (or another source) and is immutable.
 */
public interface ModelDescriptor {

    /** The model name (e.g. "billing"). */
    String name();

    /** Look up a type by its Java name (e.g. "Invoice"). Returns null if not found. */
    TypeDescriptor type(String name);

    /** Look up a type by its singular word (e.g. "invoice"). Returns null if not found. */
    TypeDescriptor typeByWord(String word);

    /** All properties declared on the given type name. Empty list if the type has none. */
    List<PropertyDescriptor> propertiesOf(String typeName);

    /** All relations originating from the given type name. Empty list if the type has none. */
    List<RelationDescriptor> relationsOf(String typeName);

    /** All types in this model. */
    Collection<TypeDescriptor> allTypes();
}
