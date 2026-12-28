package io.casehub.platform.api.playbook;

import java.util.List;

public interface PlaybookMetadataProvider {
    List<PlaybookDescriptor> availablePlaybooks();
    List<ActiveInstance> activeInstances();
}
