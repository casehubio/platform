package io.casehub.rule.language.testmodel;

import org.kie.api.definition.type.Role;
import org.kie.api.definition.type.Timestamp;

@Role(Role.Type.EVENT)
@Timestamp("timestamp")
public class LoginFails {
    private final String accountId;
    private final long timestamp;

    public LoginFails(String accountId, long timestamp) {
        this.accountId = accountId;
        this.timestamp = timestamp;
    }

    public String getAccountId() { return accountId; }
    public long getTimestamp() { return timestamp; }
}
