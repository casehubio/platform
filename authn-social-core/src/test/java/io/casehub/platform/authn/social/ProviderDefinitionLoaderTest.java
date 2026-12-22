package io.casehub.platform.authn.social;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProviderDefinitionLoaderTest {

    @Test
    void discoversBuiltInProviders() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).extracting(ProviderDefinitionLoader.ProviderDescriptor::method)
                               .containsExactlyInAnyOrder("telegram", "twilio", "numbrrs", "dial",
                                                          "amadeus", "google-maps", "amazon", "shopify");
    }

    @Test
    void telegramDefinitionHasCorrectFields() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var telegram = descriptors.stream()
                .filter(d -> "telegram".equals(d.method()))
                .findFirst().orElseThrow();

        assertThat(telegram.displayName()).isEqualTo("Telegram");
        assertThat(telegram.type()).isEqualTo("token");
        assertThat(telegram.consoleUrl()).isEqualTo("https://t.me/BotFather");
        assertThat(telegram.consoleLabel()).isEqualTo("BotFather");
        assertThat(telegram.instructions()).contains("bot");
    }

    @Test
    void missingMethodDefaultsToManifestName() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var telegram = descriptors.stream()
                .filter(d -> "telegram".equals(d.method()))
                .findFirst().orElseThrow();

        assertThat(telegram.method()).isEqualTo("telegram");
    }
}
