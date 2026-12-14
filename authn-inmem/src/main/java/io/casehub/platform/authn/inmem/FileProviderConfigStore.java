package io.casehub.platform.authn.inmem;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.casehub.platform.api.authn.ProviderConfigStore;
import io.casehub.platform.api.authn.ProviderCredentials;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class FileProviderConfigStore implements ProviderConfigStore {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, ProviderCredentials>> MAP_TYPE = new TypeReference<>() {};

    private final Path filePath;
    private final Map<String, ProviderCredentials> cache;

    public FileProviderConfigStore(Path filePath) {
        this.filePath = filePath;
        this.cache = new LinkedHashMap<>(load());
    }

    @Override
    public synchronized Optional<ProviderCredentials> get(String provider) {
        return Optional.ofNullable(cache.get(provider));
    }

    @Override
    public synchronized void store(String provider, ProviderCredentials credentials) {
        cache.put(provider, credentials);
        persist();
    }

    @Override
    public synchronized void remove(String provider) {
        cache.remove(provider);
        persist();
    }

    @Override
    public synchronized Map<String, ProviderCredentials> all() {
        return Map.copyOf(cache);
    }

    @Override
    public synchronized boolean isConfigured(String provider) {
        return cache.containsKey(provider);
    }

    private Map<String, ProviderCredentials> load() {
        if (!Files.exists(filePath)) {
            return new LinkedHashMap<>();
        }
        try {
            return new LinkedHashMap<>(MAPPER.readValue(filePath.toFile(), MAP_TYPE));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read provider config: " + filePath, e);
        }
    }

    private void persist() {
        try {
            Files.createDirectories(filePath.getParent());
            Path tmp = filePath.resolveSibling(filePath.getFileName() + ".tmp");
            MAPPER.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), cache);
            Files.move(tmp, filePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new RuntimeException("Failed to persist provider config: " + filePath, e);
        }
    }
}
