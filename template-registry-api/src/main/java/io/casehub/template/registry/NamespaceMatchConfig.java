package io.casehub.template.registry;

public record NamespaceMatchConfig(
    boolean completeMatchMode,
    boolean governance,
    LiteralMode literalMode
) {
    public enum LiteralMode { LEMMA, SURFACE }

    public NamespaceMatchConfig() {
        this(false, false, LiteralMode.LEMMA);
    }
}
