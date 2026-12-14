package io.casehub.template.registry;

public record NamespaceMatchConfig(
    boolean completeMatchMode,
    boolean governance,
    LiteralMode literalMode,
    boolean approvalRequired
) {
    public enum LiteralMode { LEMMA, SURFACE }

    public NamespaceMatchConfig() {
        this(false, false, LiteralMode.LEMMA, false);
    }

    public NamespaceMatchConfig(boolean completeMatchMode, boolean governance,
                                 LiteralMode literalMode) {
        this(completeMatchMode, governance, literalMode, false);
    }
}
