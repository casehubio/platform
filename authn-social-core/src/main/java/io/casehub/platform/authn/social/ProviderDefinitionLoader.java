package io.casehub.platform.authn.social;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ProviderDefinitionLoader {

    private static final Logger LOG = Logger.getLogger(ProviderDefinitionLoader.class.getName());
    static final String MANIFEST_PATH = "META-INF/casehub/providers.list";
    static final String DEFINITION_PREFIX = "META-INF/casehub/providers/";
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private ProviderDefinitionLoader() {}

    public static List<ProviderDescriptor> discoverAll(ClassLoader classLoader) {
        var providerNames = new LinkedHashSet<String>();
        try {
            Enumeration<URL> manifests = classLoader.getResources(MANIFEST_PATH);
            while (manifests.hasMoreElements()) {
                URL url = manifests.nextElement();
                try (var is = url.openStream()) {
                    String content = new String(is.readAllBytes());
                    for (String line : content.split("\n")) {
                        String trimmed = line.trim();
                        if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                            providerNames.add(trimmed);
                        }
                    }
                } catch (IOException e) {
                    LOG.log(Level.WARNING, "Failed to read provider manifest: " + url, e);
                }
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Failed to discover provider manifests", e);
        }

        var descriptors = new ArrayList<ProviderDescriptor>();
        for (String name : providerNames) {
            String resourcePath = DEFINITION_PREFIX + name + ".json";
            try (var is = classLoader.getResourceAsStream(resourcePath)) {
                if (is != null) {
                    var descriptor = MAPPER.readValue(is, ProviderDescriptor.class);
                    if (descriptor.method() == null) {
                        descriptor = new ProviderDescriptor(name, descriptor.displayName(),
                                descriptor.type(), descriptor.consoleUrl(),
                                descriptor.consoleLabel(), descriptor.instructions(),
                                descriptor.category(), descriptor.iconUrl(),
                                descriptor.credentialSchema());
                    }
                    descriptors.add(descriptor);
                    LOG.fine(() -> "Discovered provider definition: " + name);
                } else {
                    LOG.warning("Provider listed in manifest but definition not found: " + resourcePath);
                }
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Failed to parse provider definition: " + resourcePath, e);
            }
        }
        return List.copyOf(descriptors);
    }

    public record ProviderDescriptor(
            String method,
            String displayName,
            String type,
            String consoleUrl,
            String consoleLabel,
            String instructions,
            String category,
            String iconUrl,
            List<CredentialFieldDescriptor> credentialSchema
    ) {}

    public record CredentialFieldDescriptor(
            String name,
            String label,
            String type,
            boolean required
    ) {}

}
