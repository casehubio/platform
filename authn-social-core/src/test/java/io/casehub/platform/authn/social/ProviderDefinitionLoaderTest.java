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
                                                          "amadeus", "google-maps", "amazon", "shopify", "irc");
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

    @Test
    void telegramDefinitionHasMessagingCategory() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var telegram = descriptors.stream()
                                  .filter(d -> "telegram".equals(d.method()))
                                  .findFirst().orElseThrow();

        assertThat(telegram.category()).isEqualTo("messaging");
    }

    @Test
    void shopifyDefinitionHasCommerceCategory() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var shopify = descriptors.stream()
                                 .filter(d -> "shopify".equals(d.method()))
                                 .findFirst().orElseThrow();

        assertThat(shopify.category()).isEqualTo("commerce");
    }

    @Test
    void allProvidersHaveRequiredFields() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.method()).as("method for %s", d.displayName()).isNotBlank();
            assertThat(d.displayName()).as("displayName for %s", d.method()).isNotBlank();
            assertThat(d.type()).as("type for %s", d.method()).isNotBlank();
        });
    }

    @Test
    void allProvidersHaveConsoleMetadata() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.consoleUrl()).as("consoleUrl for %s", d.method()).isNotBlank();
            assertThat(d.consoleLabel()).as("consoleLabel for %s", d.method()).isNotBlank();
            assertThat(d.instructions()).as("instructions for %s", d.method()).isNotBlank();
        });
    }

    @Test
    void allProvidersHaveCategory() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.category()).as("category for %s", d.method()).isNotBlank();
        });
    }

    @Test
    void allProviderConsoleUrlsAreValidUrls() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.consoleUrl()).as("consoleUrl for %s", d.method())
                                      .startsWith("https://");
        });
    }

    @Test
    void allProvidersHaveCredentialSchema() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.credentialSchema()).as("credentialSchema for %s", d.method())
                                            .isNotNull().isNotEmpty();
            d.credentialSchema().forEach(f -> {
                assertThat(f.name()).as("field name for %s", d.method()).isNotBlank();
                assertThat(f.label()).as("field label for %s", d.method()).isNotBlank();
                assertThat(f.type()).as("field type for %s", d.method()).isIn("text", "secret");
            });
        });
    }

    @Test
    void twilioHasTwoCredentialFields() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var twilio = descriptors.stream()
                                .filter(d -> "twilio".equals(d.method()))
                                .findFirst().orElseThrow();

        assertThat(twilio.credentialSchema()).hasSize(2);
        assertThat(twilio.credentialSchema().get(0).name()).isEqualTo("account-sid");
        assertThat(twilio.credentialSchema().get(0).type()).isEqualTo("text");
        assertThat(twilio.credentialSchema().get(1).name()).isEqualTo("auth-token");
        assertThat(twilio.credentialSchema().get(1).type()).isEqualTo("secret");
    }

    @Test
    void ircHasFiveCredentialFields() {
        var descriptors = ProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var irc = descriptors.stream()
                             .filter(d -> "irc".equals(d.method()))
                             .findFirst().orElseThrow();

        assertThat(irc.displayName()).isEqualTo("IRC");
        assertThat(irc.type()).isEqualTo("server-credential");
        assertThat(irc.category()).isEqualTo("messaging");
        assertThat(irc.credentialSchema()).hasSize(5);
        assertThat(irc.credentialSchema()).extracting(
                                                  ProviderDefinitionLoader.CredentialFieldDescriptor::name)
                                          .containsExactly("server", "port", "nick", "password", "channels");
        assertThat(irc.credentialSchema().get(0).required()).isTrue();
        assertThat(irc.credentialSchema().get(3).required()).isFalse();
        assertThat(irc.credentialSchema().get(3).type()).isEqualTo("secret");
    }

}
