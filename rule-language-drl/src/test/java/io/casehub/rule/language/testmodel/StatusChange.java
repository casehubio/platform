package io.casehub.rule.language.testmodel;

import org.kie.api.definition.type.Role;
import org.kie.api.definition.type.Timestamp;

@Role(Role.Type.EVENT)
@Timestamp("timestamp")
public class StatusChange {
    private final String status;
    private final long timestamp;

    public StatusChange(String status, long timestamp) {
        this.status = status;
        this.timestamp = timestamp;
    }

    public String getStatus() { return status; }
    public long getTimestamp() { return timestamp; }
}
