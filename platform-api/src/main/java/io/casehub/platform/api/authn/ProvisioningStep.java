package io.casehub.platform.api.authn;

import java.time.Duration;
import java.util.List;
import java.util.Map;

public sealed interface ProvisioningStep {

    record DisplayChallenge(String label, String uri, ChallengeFormat format)
            implements ProvisioningStep {}

    record CollectInput(String label, List<CredentialField> fields)
            implements ProvisioningStep {}

    record AwaitResponse(String label, Duration timeout, PollStrategy strategy)
            implements ProvisioningStep {}

    record Complete(Map<String, Object> connectionData)
            implements ProvisioningStep {}

    non-sealed class CustomStep implements ProvisioningStep {
        private final String type;
        private final Map<String, Object> schema;
        private final Map<String, Object> data;

        public CustomStep(String type, Map<String, Object> schema,
                          Map<String, Object> data) {
            this.type = type;
            this.schema = schema != null ? Map.copyOf(schema) : Map.of();
            this.data = data != null ? Map.copyOf(data) : Map.of();
        }

        public String type() { return type; }
        public Map<String, Object> schema() { return schema; }
        public Map<String, Object> data() { return data; }
    }
}
