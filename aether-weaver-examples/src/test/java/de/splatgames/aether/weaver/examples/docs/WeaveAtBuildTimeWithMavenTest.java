package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Drivers;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.maven.WeaveMojo;
import de.splatgames.aether.weaver.maven.WeaveTestsMojo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Weave at build time with Maven": the goals {@code weave} and {@code weave-tests} log what the page shows,
 * and the woven class prints the line of the weave.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WeaveAtBuildTimeWithMavenTest {

    private static final String PACKAGE = "com.example.buildtime";

    @Test
    @DisplayName("the goal weave logs one weave and one rewritten class, and Main prints the line of the weave")
    void theGoalWeavesTheClasses(@TempDir final Path work) {
        final Path classes = compiled(work.resolve("target/classes"));

        final String log = Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", classes.toFile()));

        Drivers.assertPrints(log, "buildtime/weave.txt");
        assertThat(Samples.run(List.of(classes), List.of(), PACKAGE + ".Main"))
                .isEqualTo(Samples.data("buildtime/output.txt"));
    }

    @Test
    @DisplayName("a second run over woven classes rewrites nothing, so the line is printed once")
    void aSecondRunRewritesNothing(@TempDir final Path work) {
        final Path classes = compiled(work.resolve("target/classes"));
        Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", classes.toFile()));

        final String log = Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", classes.toFile()));

        Drivers.assertPrints(log, "buildtime/second-run.txt");
        assertThat(Samples.run(List.of(classes), List.of(), PACKAGE + ".Main"))
                .isEqualTo(Samples.data("buildtime/output.txt"));
    }

    @Test
    @DisplayName("the goal weave-tests weaves the test classes and says so with (test)")
    void theGoalWeaveTestsWeavesTestClasses(@TempDir final Path work) {
        final Path testClasses = compiled(work.resolve("target/test-classes"));

        final String log = Drivers.goal(new WeaveTestsMojo(),
                Drivers.parameters("testClassesDirectory", testClasses.toFile()));

        Drivers.assertPrints(log, "buildtime/weave-tests.txt");
    }

    @Test
    @DisplayName("dump writes the original, the woven class, and a diff for each rewritten class")
    void dumpWritesThreeFilesPerClass(@TempDir final Path work) throws IOException {
        final Path classes = compiled(work.resolve("target/classes"));
        final Path dump = work.resolve("target/woven");

        Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", classes.toFile(),
                "dumpDirectory", dump.toFile()));

        try (Stream<Path> files = Files.walk(dump)) {
            final String listed = files.filter(Files::isRegularFile)
                    .map(file -> "target/woven/" + dump.relativize(file).toString().replace('\\', '/'))
                    .sorted()
                    .collect(Collectors.joining("\n", "", "\n"));
            Drivers.assertPrints(listed, "buildtime/dump.txt");
        }
    }

    @Test
    @DisplayName("explain prints the report after weaving, at info level")
    void explainPrintsTheReport(@TempDir final Path work) {
        final Path classes = compiled(work.resolve("target/classes"));

        final String log = Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", classes.toFile(),
                "explain", true));

        Drivers.assertPrints(Drivers.withoutRunDetails(log, work), "buildtime/explain.txt");
    }

    @Test
    @DisplayName("skip logs one line and weaves nothing")
    void skipWeavesNothing(@TempDir final Path work) {
        final Path classes = compiled(work.resolve("target/classes"));

        final String log = Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", classes.toFile(),
                "skip", true));

        Drivers.assertPrints(log, "buildtime/skip.txt");
        assertThat(Samples.run(List.of(classes), List.of(), PACKAGE + ".Main")).isEqualTo("12.50 EUR\n");
    }

    @Test
    @DisplayName("the pom of the page names the release of docs/v.list and both goals")
    void thePomMatchesTheRelease() {
        assertThat(Samples.data("buildtime/pom.xml"))
                .contains("<aether.weaver.version>" + Samples.variable("version") + "</aether.weaver.version>")
                .contains("<goal>weave</goal>")
                .contains("<goal>weave-tests</goal>")
                .contains("<proc>full</proc>");
    }

    private static Path compiled(final Path classes) {
        Samples.compile(classes, true, Samples.sources(PACKAGE));
        return classes;
    }
}
