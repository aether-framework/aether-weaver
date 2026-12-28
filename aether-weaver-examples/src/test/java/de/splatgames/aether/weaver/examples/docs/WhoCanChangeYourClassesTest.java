package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.api.manifest.WeaveManifest;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.SecuritySamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Who can change your classes": a jar on the class path changes a class under the agent, and a woven class
 * records which weaves changed it and nothing about the machine.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WhoCanChangeYourClassesTest {

    private static final String PACKAGE = "com.example.trust";

    @Test
    @DisplayName("under the agent, a weave in a jar that only sits on the class path changes Checkout")
    void aJarOnTheClassPathWeaves(@TempDir final Path work) {
        final Path application = work.resolve("app");
        Samples.compile(application, false, Samples.sources(PACKAGE, "Checkout", "Main"));
        final Path extras = work.resolve("extras");
        Samples.compile(extras, true, Samples.sources(PACKAGE, "ReceiptAudit"));
        assertThat(extras.resolve(WeaveManifest.RESOURCE)).exists();
        final Path jar = SecuritySamples.jar(extras, work.resolve("receipt-audit.jar"));

        final List<Path> classpath = new ArrayList<>(List.of(application, jar));
        classpath.addAll(SecuritySamples.agentClasspath());

        assertThat(Samples.run(List.of(application), List.of(), PACKAGE + ".Main"))
                .as("without the agent the jar changes nothing")
                .isEqualTo("12.50 EUR\n");
        SecuritySamples.assertPrints(Samples.run(classpath,
                List.of("-javaagent:" + SecuritySamples.agentJar(work)), PACKAGE + ".Main"),
                "trust/agent-output.txt");
    }

    @Test
    @DisplayName("a class woven at build time carries @Woven with version, fingerprint, and weave names")
    void theWovenMark(@TempDir final Path work) {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE, "Checkout", "ReceiptAudit", "Inspect"));
        Samples.weaveAtBuildTime(classes);

        final List<Path> classpath = List.of(classes,
                SecuritySamples.locationOf(de.splatgames.aether.weaver.api.Woven.class));
        final String printed = Samples.run(classpath, List.of(), PACKAGE + ".Inspect");
        SecuritySamples.assertPrints(printed, "trust/woven.txt");
        assertThat(printed).as("the record names no path of the build machine")
                .doesNotContain(work.toString()).doesNotContain(System.getProperty("user.name"));
    }
}
