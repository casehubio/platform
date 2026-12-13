package io.casehub.rule.language.evaluation;

import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record FactObject(TypeId type, Map<MemberId, Object> props,
                         Map<RelationId, List<FactObject>> relations) {

    public FactObject {
        props = Map.copyOf(props);
        relations = relations.entrySet().stream().collect(
                Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> List.copyOf(e.getValue())));
    }

    public static Builder builder(TypeId type) { return new Builder(type); }

    public static final class Builder {
        private final TypeId type;
        private final Map<MemberId, Object> props = new LinkedHashMap<>();
        private final Map<RelationId, List<FactObject>> relations = new LinkedHashMap<>();

        private Builder(TypeId type) { this.type = type; }

        public Builder prop(MemberId id, Object value) { props.put(id, value); return this; }

        public Builder relation(RelationId id, FactObject... objects) {
            relations.put(id, List.of(objects)); return this;
        }

        public Builder relation(RelationId id, List<FactObject> objects) {
            relations.put(id, List.copyOf(objects)); return this;
        }

        public FactObject build() { return new FactObject(type, props, relations); }
    }
}
