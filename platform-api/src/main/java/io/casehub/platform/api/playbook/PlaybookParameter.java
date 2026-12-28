package io.casehub.platform.api.playbook;

public record PlaybookParameter(
    String name,
    String type,
    String defaultValue,
    boolean required
) {}
