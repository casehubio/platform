package io.casehub.rule.language.testmodel;

import org.kie.api.definition.type.Role;
import org.kie.api.definition.type.Timestamp;

@Role(Role.Type.EVENT)
@Timestamp("timestamp")
public class RfidReading {
    private final String assetId;
    private final long timestamp;

    public RfidReading(String assetId, long timestamp) {
        this.assetId = assetId;
        this.timestamp = timestamp;
    }

    public String getAssetId() { return assetId; }
    public long getTimestamp() { return timestamp; }
}
