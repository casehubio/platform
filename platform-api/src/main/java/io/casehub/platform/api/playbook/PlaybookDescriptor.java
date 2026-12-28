package io.casehub.platform.api.playbook;

import java.util.List;

public record PlaybookDescriptor(
    String name,
    String namespace,
    String displayName,
    String description,
    TriggerType triggerType,
    List<PlaybookParameter> parameters,
    List<String> voiceCommands,
    String playbookPath
) {
    public PlaybookDescriptor {
        parameters = parameters != null ? List.copyOf(parameters) : List.of();
        voiceCommands = voiceCommands != null ? List.copyOf(voiceCommands) : List.of();
    }
}
