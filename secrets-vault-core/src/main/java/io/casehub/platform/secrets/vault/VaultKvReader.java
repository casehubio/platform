package io.casehub.platform.secrets.vault;

import java.util.Map;

public interface VaultKvReader {
    Map<String, String> readSecret(String path);
}
