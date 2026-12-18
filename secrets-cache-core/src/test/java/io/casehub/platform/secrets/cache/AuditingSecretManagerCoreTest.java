package io.casehub.platform.secrets.cache;

import io.casehub.platform.api.expression.SecretManager;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.*;

class AuditingSecretManagerCoreTest {

    @Test
    void logs_secret_name_on_access() {
        List<String> messages = captureLogMessages();
        SecretManager delegate = name -> Map.of("apiKey", "sk-test");
        var auditing = new AuditingSecretManagerCore(delegate);

        auditing.secret("openai");

        assertThat(messages).anyMatch(msg -> msg.contains("openai"));
    }

    @Test
    void never_logs_secret_values() {
        List<String> messages = captureLogMessages();
        SecretManager delegate = name -> Map.of("apiKey", "sk-super-secret-key-12345");
        var auditing = new AuditingSecretManagerCore(delegate);

        auditing.secret("openai");

        assertThat(messages).noneMatch(msg -> msg.contains("sk-super-secret-key-12345"));
    }

    @Test
    void delegates_to_underlying_secret_manager() {
        SecretManager delegate = name -> Map.of("apiKey", "sk-test");
        var auditing = new AuditingSecretManagerCore(delegate);

        Map<String, Object> result = auditing.secret("openai");

        assertThat(result).containsEntry("apiKey", "sk-test");
    }

    private List<String> captureLogMessages() {
        List<String> messages = new ArrayList<>();
        Logger logger = Logger.getLogger(AuditingSecretManagerCore.class.getName());
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override public void publish(LogRecord record) {
                messages.add(record.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return messages;
    }
}
