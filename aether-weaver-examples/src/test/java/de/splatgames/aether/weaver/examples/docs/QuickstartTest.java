package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.api.manifest.WeaveManifest;
import de.splatgames.aether.weaver.examples.support.GetStarted;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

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

        // The log of the test prints debug lines and the level in lower case. A Maven build hides debug lines by
        // default and prints the level as [INFO].
        final String logged = Samples.weaveAtBuildTime(classes).lines()
                .filter(line -> !line.startsWith("[debug]"))
                .map(line -> line.replace("[info] ", "[INFO] ") + "\n")
                .collect(Collectors.joining());
        assertThat(logged).isEqualTo(Samples.data("quickstart/build-log.txt"));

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

        assertThat(Samples.weaveAtBuildTime(classes))
                .as("the goal prints nothing at the levels a Maven build shows by default")
                .doesNotContain("[info]")
                .doesNotContain("[warn")
                .doesNotContain("[error]");

        assertThat(Samples.run(List.of(classes), List.of(), PACKAGE + ".Main"))
                .isEqualTo(Samples.data("quickstart/output-without-processor.txt"));
    }

    @Test
    @DisplayName("compiled as in a fresh project, the processor notes that it cannot check the point yet")
    void theCompilerPrintsANote(@TempDir final Path work) {
        assertThat(GetStarted.compileAlone(work.resolve("classes"), Samples.sources(PACKAGE)))
                .contains("NOTE: AW1200 the class file for com.example.quickstart.Checkout was not readable");
    }

    @Test
    @DisplayName("without proc=full, javac 25 runs no processor that it finds on the class path")
    void withoutProcFullTheProcessorDoesNotRun(@TempDir final Path work) {
        final Path classes = work.resolve("classes");
        final String printed = GetStarted.compileWithoutProcOption(classes, Samples.sources(PACKAGE));
        assertThat(classes.resolve(WeaveManifest.RESOURCE)).as("javac printed: %s", printed).doesNotExist();
        assertThat(printed).as("javac says nothing about it").isEmpty();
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
