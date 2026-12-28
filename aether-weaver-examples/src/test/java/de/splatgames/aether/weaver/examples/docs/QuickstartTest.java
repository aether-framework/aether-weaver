package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.api.manifest.WeaveManifest;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Weave your first class": its three classes, built as its pom builds them, print what the page shows.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class QuickstartTest {

    private static final String PACKAGE = "com.example.quickstart";

    @Test
    @DisplayName("built with the processor and the goal weave, Main prints the line of the weave first")
    void wovenAtBuildTime(@TempDir final Path work) {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE));
        assertThat(classes.resolve(WeaveManifest.RESOURCE)).as("the processor writes the manifest").exists();

        Samples.weaveAtBuildTime(classes);

        // Only the class files of the build: nothing of Aether Weaver is on the class path at run time.
        assertThat(Samples.run(List.of(classes), List.of(), PACKAGE + ".Main"))
                .isEqualTo(Samples.data("quickstart/output.txt"));
    }

    @Test
    @DisplayName("without the processor there is no manifest, and the goal leaves the class as it is")
    void withoutTheProcessorNothingIsWoven(@TempDir final Path work) {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, false, Samples.sources(PACKAGE));
        assertThat(classes.resolve(WeaveManifest.RESOURCE)).doesNotExist();

        Samples.weaveAtBuildTime(classes);

        assertThat(Samples.run(List.of(classes), List.of(), PACKAGE + ".Main"))
                .isEqualTo(Samples.data("quickstart/output-without-processor.txt"));
    }

    @Test
    @DisplayName("the pom of the page names the release of docs/v.list, the processor and proc=full")
    void thePomMatchesTheRelease() throws Exception {
        final String pom = Samples.data("quickstart/pom.xml");
        assertThat(pom)
                .contains("<aether.weaver.version>" + Samples.variable("version") + "</aether.weaver.version>")
                .contains("<artifactId>" + Samples.variable("processor") + "</artifactId>")
                .contains("<artifactId>" + Samples.variable("maven-plugin") + "</artifactId>")
                .contains("<version>" + Samples.variable("compiler-plugin") + "</version>")
                .contains("<proc>full</proc>")
                .contains("<goal>weave</goal>");
        assertThat(Files.readString(Samples.moduleRoot().resolve("pom.xml")))
                .as("the samples are compiled with the processor, as the pom of the page asks")
                .contains("<proc>full</proc>");
    }
}
