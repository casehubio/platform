package io.casehub.platform.callback.client;

import com.fasterxml.jackson.databind.JsonNode;

public record CallbackInvocation(String spiHeader, JsonNode argsNode) {}
