package de.splatgames.aether.weaver.examples.docs;

import com.example.config.LoaderSettings;
import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.SecuritySamples;
import de.splatgames.aether.weaver.runtime.config.WeaverConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Configuration keys": a misspelt agent argument is reported with AW2310 and changes nothing, an agent
 * argument beats the system property of the same key, and the layers of a weaving class loader merge as the page
 * says.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class ConfigurationKeysTest {

    private static final String PACKAGE = "com.example.trust";

    @Test
    @DisplayName("verificaton=report is reported with AW2310 and a suggestion, and verification stays strict")
    void aMisspeltKey(@TempDir final Path work) {
        SecuritySamples.assertPrints(runAgent(work, List.of(), "verificaton=report"), "config/unknown-key.txt");
    }

    @Test
    @DisplayName("an agent argument beats the system property of the same key")
    void agentArgumentsWin(@TempDir final Path work) {
        SecuritySamples.assertPrints(runAgent(work, List.of("-Daether.weaver.verification=off"),
                "verification=report"), "config/agent-beats-property.txt");
    }

    @Test
    @DisplayName("a system property beats the file, allowSigned=false does not switch off a true below it")
    void theLayersOfALoader() throws Exception {
        final Properties system = new Properties();
        system.setProperty("aether.weaver.verification", "strict");
        system.setProperty("aether.weaver.policy.allowSigned", "false");
        system.setProperty("aether.weaver.dump", "off");
        system.setProperty("java.home", "ignored, because it has no prefix");
        final List<Diagnostic> reported = new ArrayList<>();

        final WeaverConfig config = LoaderSettings.read(new ByteArrayInputStream(
                Samples.data("config/weaver.properties").getBytes(StandardCharsets.UTF_8)), system, reported::add);

        assertThat(reported).isEmpty();
        assertThat(Samples.asOnUnix(config.summary())).isEqualTo("enabled, verification=strict, onError=fail, "
                + "phase=default, tags=TagFilter[include=[], exclude=[audit]], dump=target/woven, "
                + "POLICY RELAXED: PolicyConfig[allowSigned=true, allowPackages=[]]");
    }

    @Test
    @DisplayName("a list in agent arguments holds one entry, because the comma separates arguments")
    void aCommaInAgentArguments() {
        final List<Diagnostic> reported = new ArrayList<>();
        final WeaverConfig config = de.splatgames.aether.weaver.runtime.config.ConfigParser
                .ofAgentArguments("tags.exclude=audit,legacy", reported::add).resolve();
        assertThat(config.tags().excluded()).containsExactly("audit");
        assertThat(reported).extracting(diagnostic -> diagnostic.code().code()).containsExactly("AW2310");
    }

    private static String runAgent(final Path work, final List<String> properties, final String arguments) {
        final Path application = work.resolve("app");
        Samples.compile(application, false, Samples.sources(PACKAGE, "Checkout", "Main"));
        final Path extras = work.resolve("extras");
        Samples.compile(extras, true, Samples.sources(PACKAGE, "ReceiptAudit"));
        final List<Path> classpath = new ArrayList<>(List.of(application,
                SecuritySamples.jar(extras, work.resolve("receipt-audit.jar"))));
        classpath.addAll(SecuritySamples.agentClasspath());
        final List<String> options = new ArrayList<>(properties);
        options.add("-javaagent:" + SecuritySamples.agentJar(work) + "=" + arguments);
        return Samples.run(classpath, options, PACKAGE + ".Main");
    }
}
