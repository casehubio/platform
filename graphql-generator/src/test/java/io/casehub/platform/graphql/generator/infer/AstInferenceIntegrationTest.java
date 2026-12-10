package io.casehub.platform.graphql.generator.infer;

import com.google.testing.compile.Compilation;
import com.google.testing.compile.JavaFileObjects;
import io.casehub.platform.graphql.generator.GraphQLResolverProcessor;
import org.junit.jupiter.api.Test;

import javax.tools.JavaFileObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static com.google.testing.compile.Compiler.javac;
import static org.assertj.core.api.Assertions.assertThat;

class AstInferenceIntegrationTest {

    private static final String CONNECTOR_SOURCE = """
            package test.connector;

            import io.casehub.platform.api.mcp.McpDomain;
            import io.casehub.platform.api.mcp.PlatformQuery;
            import jakarta.inject.Inject;

            @McpDomain("connectors/test-bank")
            public class TestBankConnector {

                @Inject TestBankService bankService;

                @PlatformQuery("Get balance")
                public String balance(String platform, String accountId) {
                    TestSpi p = bankService.platform(platform);
                    requireCapability(p, TestCapability.class, "balance");
                    return p.testCapability(userId()).balance(accountId);
                }

                @PlatformQuery("List accounts")
                public String listAccounts(String platform) {
                    TestSpi p = bankService.platform(platform);
                    return p.listAll();
                }

                private String userId() { return "user"; }
                private static void requireCapability(Object p, Class<?> cap, String op) {}
            }
            """;

    private static final String SERVICE_SOURCE = """
            package test.connector;

            public class TestBankService {
                public TestSpi platform(String name) { return null; }
            }
            """;

    private static final String SPI_SOURCE = """
            package test.connector;

            public class TestSpi {
                public TestCapability testCapability(String userId) { return null; }
                public String listAll() { return null; }
            }
            """;

    private static final String CAPABILITY_SOURCE = """
            package test.connector;

            public class TestCapability {
                public String balance(String accountId) { return null; }
            }
            """;


    @Test
    void ast_inference_generates_plugin_delegating_to_api_class() throws IOException {
        Compilation compilation = javac()
                                          .withProcessors(new GraphQLResolverProcessor())
                                          .withOptions("-AgeneratePlugins=true", "-AgenerateGraphQL=false", "-AgenerateRest=false",
                                                       "-AdomainFilter=connectors/test-bank")
                                          .compile(
                                                  JavaFileObjects.forSourceString("test.connector.TestBankConnector", CONNECTOR_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestBankService", SERVICE_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestSpi", SPI_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestCapability", CAPABILITY_SOURCE));

        Optional<JavaFileObject> balancePlugin = compilation.generatedSourceFiles().stream()
                                                            .filter(f -> f.getName().contains("TestBankBalancePlugin"))
                                                            .findFirst();

        assertThat(balancePlugin).as("Balance plugin should be generated").isPresent();

        String source = new String(balancePlugin.get().openInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(source).contains("resolved via: AST inference");
        assertThat(source).contains("TestBankConnector api");
        assertThat(source).contains("api.balance(platform, accountId)");
        assertThat(source).contains("@Optional String platform");
        assertThat(source).doesNotContain("testCapability(");
    }


    @Test
    void direct_call_delegates_to_api_method() throws IOException {
        Compilation compilation = javac()
                                          .withProcessors(new GraphQLResolverProcessor())
                                          .withOptions("-AgeneratePlugins=true", "-AgenerateGraphQL=false", "-AgenerateRest=false",
                                                       "-AdomainFilter=connectors/test-bank")
                                          .compile(
                                                  JavaFileObjects.forSourceString("test.connector.TestBankConnector", CONNECTOR_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestBankService", SERVICE_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestSpi", SPI_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestCapability", CAPABILITY_SOURCE));

        Optional<JavaFileObject> listPlugin = compilation.generatedSourceFiles().stream()
                                                         .filter(f -> f.getName().contains("TestBankListAccountsPlugin"))
                                                         .findFirst();

        assertThat(listPlugin).as("ListAccounts plugin should be generated").isPresent();

        String source = new String(listPlugin.get().openInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(source).contains("resolved via: AST inference");
        assertThat(source).contains("TestBankConnector api");
        assertThat(source).contains("api.listAccounts(platform)");
    }


    private static final String HAND_WRITTEN_PLUGIN = """
                                                      package test.connector;
                                                      
                                                      import io.casehub.yaml.plugin.api.Plugin;
                                                      import io.casehub.yaml.plugin.api.Execute;
                                                      import io.casehub.yaml.plugin.api.Required;
                                                      import io.casehub.yaml.plugin.api.Result;
                                                      
                                                      @Plugin(value = "test-bank-balance", description = "Hand-written balance plugin")
                                                      public record HandWrittenBalancePlugin(@Required String accountId) {
                                                          @Execute
                                                          public Result execute(TestCapability api) {
                                                              return Result.of(java.util.Map.of("result", api.balance(accountId)));
                                                          }
                                                      }
                                                      """;


    private static final String SUBJECT_INTERFACE_SOURCE = """
                                                           package test.connector;
                                                           
                                                           import io.casehub.platform.api.mcp.McpDomain;
                                                           import io.casehub.platform.api.mcp.PlatformQuery;
                                                           import io.casehub.platform.api.mcp.GeneratePlugin;
                                                           
                                                           @McpDomain("test-voice")
                                                           public interface TestVoiceApi {
                                                           
                                                               @PlatformQuery("Speak text")
                                                               @GeneratePlugin(subject = "text", absorb = true)
                                                               String speak(String text, String voice);
                                                           }
                                                           """;


    @Test
    void subject_field_is_first_and_required() throws IOException {
        Compilation compilation = javac()
                                          .withProcessors(new GraphQLResolverProcessor())
                                          .withOptions("-AgeneratePlugins=true", "-AgenerateGraphQL=false", "-AgenerateRest=false",
                                                       "-AdomainFilter=test-voice")
                                          .compile(
                                                  JavaFileObjects.forSourceString("test.connector.TestVoiceApi", SUBJECT_INTERFACE_SOURCE));

        Optional<JavaFileObject> plugin = compilation.generatedSourceFiles().stream()
                                                     .filter(f -> f.getName().contains("VoiceSpeakPlugin"))
                                                     .findFirst();

        assertThat(plugin).as("Speak plugin should be generated").isPresent();

        String source = new String(plugin.get().openInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(source).contains("absorbSiblings = true");
        assertThat(source).contains("@Required String text");
        int textPos  = source.indexOf("@Required String text");
        int voicePos = source.indexOf("String voice");
        assertThat(textPos).as("text (subject) should appear before voice in record").isLessThan(voicePos);
    }


    @Test
    void hand_written_plugin_with_same_name_skips_generated() throws IOException {
        Compilation compilation = javac()
                                          .withProcessors(new GraphQLResolverProcessor())
                                          .withOptions("-AgeneratePlugins=true", "-AgenerateGraphQL=false", "-AgenerateRest=false",
                                                       "-AdomainFilter=connectors/test-bank")
                                          .compile(
                                                  JavaFileObjects.forSourceString("test.connector.TestBankConnector", CONNECTOR_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestBankService", SERVICE_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestSpi", SPI_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestCapability", CAPABILITY_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.HandWrittenBalancePlugin", HAND_WRITTEN_PLUGIN));

        Optional<JavaFileObject> balancePlugin = compilation.generatedSourceFiles().stream()
                                                            .filter(f -> f.getName().contains("TestBankBalancePlugin"))
                                                            .findFirst();

        assertThat(balancePlugin).as("Generated balance plugin should be skipped — hand-written exists").isEmpty();

        Optional<JavaFileObject> listPlugin = compilation.generatedSourceFiles().stream()
                                                         .filter(f -> f.getName().contains("TestBankListAccountsPlugin"))
                                                         .findFirst();

        assertThat(listPlugin).as("ListAccounts plugin should still be generated").isPresent();
    }

    private static final String EXCLUDE_CONNECTOR_SOURCE = """
                                                           package test.connector;
                                                           
                                                           import io.casehub.platform.api.mcp.McpDomain;
                                                           import io.casehub.platform.api.mcp.PlatformQuery;
                                                           import io.casehub.platform.api.mcp.GeneratePlugin;
                                                           import jakarta.inject.Inject;
                                                           
                                                           @McpDomain("connectors/test-messaging")
                                                           public class TestMessagingConnector {
                                                           
                                                               @Inject TestBankService connectorService;
                                                           
                                                               @PlatformQuery("Send message")
                                                               @GeneratePlugin(exclude = true)
                                                               public String send(String channel, String message) {
                                                                   return connectorService.platform(channel).listAll();
                                                               }
                                                           
                                                               @PlatformQuery("List channels")
                                                               public String listChannels() {
                                                                   return "channels";
                                                               }
                                                           }
                                                           """;

    @Test
    void exclude_annotation_skips_plugin_generation() throws IOException {
        Compilation compilation = javac()
                                          .withProcessors(new GraphQLResolverProcessor())
                                          .withOptions("-AgeneratePlugins=true", "-AgenerateGraphQL=false", "-AgenerateRest=false",
                                                       "-AdomainFilter=connectors/test-messaging")
                                          .compile(
                                                  JavaFileObjects.forSourceString("test.connector.TestMessagingConnector", EXCLUDE_CONNECTOR_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestBankService", SERVICE_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestSpi", SPI_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestCapability", CAPABILITY_SOURCE));

        Optional<JavaFileObject> sendPlugin = compilation.generatedSourceFiles().stream()
                                                         .filter(f -> f.getName().contains("SendPlugin") || f.getName().contains("TestMessagingSend"))
                                                         .findFirst();
        assertThat(sendPlugin).as("Send plugin should be excluded").isEmpty();

        Optional<JavaFileObject> listPlugin = compilation.generatedSourceFiles().stream()
                                                         .filter(f -> f.getName().contains("ListChannelsPlugin") || f.getName().contains("TestMessagingListChannels"))
                                                         .findFirst();
        assertThat(listPlugin).as("ListChannels plugin should still be generated").isPresent();
    }


    private static final String SPI_ANNOTATION_CONNECTOR_SOURCE = """
                                                                  package test.connector;
                                                                  
                                                                  import io.casehub.platform.api.mcp.McpDomain;
                                                                  import io.casehub.platform.api.mcp.PlatformQuery;
                                                                  import io.casehub.platform.api.mcp.GeneratePlugin;
                                                                  import jakarta.inject.Inject;
                                                                  
                                                                  @McpDomain("connectors/test-voice")
                                                                  public class TestVoiceConnector {
                                                                  
                                                                      @Inject TestRoutingService routingService;
                                                                  
                                                                      @PlatformQuery("Synthesise speech")
                                                                      @GeneratePlugin(spi = TestSpi.class)
                                                                      public String synthesise(String text, String voice, String language) {
                                                                          TestSpi resolved = routingService.resolve(voice, language);
                                                                          return resolved.listAll();
                                                                      }
                                                                  }
                                                                  """;

    private static final String ROUTING_SERVICE_SOURCE = """
                                                         package test.connector;
                                                         
                                                         public class TestRoutingService {
                                                             public TestSpi resolve(String voice, String language) { return null; }
                                                         }
                                                         """;

    private static final String SPEECH_SPI_SOURCE = """
                                                     package test.connector;
                                                     
                                                     public class SpeechSpi {
                                                         public String synthesise(String text) { return null; }
                                                     }
                                                     """;

    private static final String SPEECH_ROUTING_SERVICE_SOURCE = """
                                                                package test.connector;
                                                                
                                                                public class SpeechRoutingService {
                                                                    public SpeechSpi resolve(String voice, String language) { return null; }
                                                                }
                                                                """;

    private static final String SPEECH_CONNECTOR_SOURCE = """
                                                           package test.connector;
                                                           
                                                           import io.casehub.platform.api.mcp.McpDomain;
                                                           import io.casehub.platform.api.mcp.PlatformQuery;
                                                           import io.casehub.platform.api.mcp.GeneratePlugin;
                                                           import jakarta.inject.Inject;
                                                           
                                                           @McpDomain("connectors/test-speech")
                                                           public class TestSpeechConnector {
                                                           
                                                               @Inject SpeechRoutingService routingService;
                                                           
                                                               @PlatformQuery("Synthesise speech")
                                                               @GeneratePlugin(spi = SpeechSpi.class, spiMethod = "synthesise")
                                                               public String synthesise(String text, String voice, String language) {
                                                                   SpeechSpi resolved = routingService.resolve(voice, language);
                                                                   return resolved.synthesise(text);
                                                               }
                                                           }
                                                           """;

    private static final String SPEECH_CONNECTOR_NAME_MATCH_SOURCE = """
                                                                     package test.connector;

                                                                     import io.casehub.platform.api.mcp.McpDomain;
                                                                     import io.casehub.platform.api.mcp.PlatformQuery;
                                                                     import io.casehub.platform.api.mcp.GeneratePlugin;
                                                                     import jakarta.inject.Inject;

                                                                     @McpDomain("connectors/test-tts")
                                                                     public class TestTtsConnector {

                                                                         @Inject SpeechRoutingService routingService;

                                                                         @PlatformQuery("Synthesise speech")
                                                                         @GeneratePlugin(spi = SpeechSpi.class)
                                                                         public String synthesise(String text, String voice, String language) {
                                                                             SpeechSpi resolved = routingService.resolve(voice, language);
                                                                             return resolved.synthesise(text);
                                                                         }
                                                                     }
                                                                     """;

    @Test
    void spi_annotation_auto_detects_routing_params() throws IOException {
        Compilation compilation = javac()
                                          .withProcessors(new GraphQLResolverProcessor())
                                          .withOptions("-AgeneratePlugins=true", "-AgenerateGraphQL=false", "-AgenerateRest=false",
                                                       "-AdomainFilter=connectors/test-speech")
                                          .compile(
                                                  JavaFileObjects.forSourceString("test.connector.TestSpeechConnector", SPEECH_CONNECTOR_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.SpeechRoutingService", SPEECH_ROUTING_SERVICE_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.SpeechSpi", SPEECH_SPI_SOURCE));

        Optional<JavaFileObject> plugin = compilation.generatedSourceFiles().stream()
                                                     .filter(f -> f.getName().contains("TestSpeechSynthesise"))
                                                     .findFirst();

        assertThat(plugin).as("Synthesise plugin should be generated").isPresent();

        String source = new String(plugin.get().openInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(source).contains("resolved via: @GeneratePlugin(spi) annotation");
        assertThat(source).contains("@Optional String voice");
        assertThat(source).contains("@Optional String language");
        assertThat(source).doesNotContain("@Optional String text");
    }

    @Test
    void spi_annotation_name_match_without_spiMethod() throws IOException {
        Compilation compilation = javac()
                                          .withProcessors(new GraphQLResolverProcessor())
                                          .withOptions("-AgeneratePlugins=true", "-AgenerateGraphQL=false", "-AgenerateRest=false",
                                                       "-AdomainFilter=connectors/test-tts")
                                          .compile(
                                                  JavaFileObjects.forSourceString("test.connector.TestTtsConnector", SPEECH_CONNECTOR_NAME_MATCH_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.SpeechRoutingService", SPEECH_ROUTING_SERVICE_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.SpeechSpi", SPEECH_SPI_SOURCE));

        Optional<JavaFileObject> plugin = compilation.generatedSourceFiles().stream()
                                                     .filter(f -> f.getName().contains("TestTtsSynthesise"))
                                                     .findFirst();

        assertThat(plugin).as("Synthesise plugin should be generated via name match").isPresent();

        String source = new String(plugin.get().openInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(source).contains("@Optional String voice");
        assertThat(source).contains("@Optional String language");
        assertThat(source).doesNotContain("@Optional String text");
    }

    @Test
    void spi_annotation_bypasses_inference_and_counts_as_resolved() throws IOException {
        Compilation compilation = javac()
                                          .withProcessors(new GraphQLResolverProcessor())
                                          .withOptions("-AgeneratePlugins=true", "-AgenerateGraphQL=false", "-AgenerateRest=false",
                                                       "-AdomainFilter=connectors/test-voice")
                                          .compile(
                                                  JavaFileObjects.forSourceString("test.connector.TestVoiceConnector", SPI_ANNOTATION_CONNECTOR_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestRoutingService", ROUTING_SERVICE_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestSpi", SPI_SOURCE),
                                                  JavaFileObjects.forSourceString("test.connector.TestCapability", CAPABILITY_SOURCE));

        Optional<JavaFileObject> plugin = compilation.generatedSourceFiles().stream()
                                                     .filter(f -> f.getName().contains("TestVoiceSynthesise"))
                                                     .findFirst();

        assertThat(plugin).as("Synthesise plugin should be generated").isPresent();

        String source = new String(plugin.get().openInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(source).contains("resolved via: @GeneratePlugin(spi) annotation");
        assertThat(source).contains("TestVoiceConnector api");
        assertThat(source).contains("api.synthesise(text, voice, language)");
    }


}
