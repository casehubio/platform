package io.casehub.platform.api.authn;

public class ProvisioningFlowException extends RuntimeException {
    private final String provider;
    private final String flowId;

    public ProvisioningFlowException(String provider, String flowId, String message) {
        super(message);
        this.provider = provider;
        this.flowId = flowId;
    }

    public ProvisioningFlowException(String provider, String flowId,
                                     String message, Throwable cause) {
        super(message, cause);
        this.provider = provider;
        this.flowId = flowId;
    }

    public String provider() { return provider; }
    public String flowId() { return flowId; }
}
