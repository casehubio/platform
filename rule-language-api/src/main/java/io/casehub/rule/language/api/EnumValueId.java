package io.casehub.rule.language.api;

import java.util.Objects;

public record EnumValueId(MemberId member, String constant) {
    public EnumValueId {
        Objects.requireNonNull(member, "member");
        Objects.requireNonNull(constant, "constant");
    }
}
