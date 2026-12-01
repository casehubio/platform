package io.casehub.rule.language.drl;

public record DroolsTarget(String packageName, boolean ephemeral) {

    public static DroolsTarget ephemeral(String packageName) {
        return new DroolsTarget(packageName, true);
    }
}
