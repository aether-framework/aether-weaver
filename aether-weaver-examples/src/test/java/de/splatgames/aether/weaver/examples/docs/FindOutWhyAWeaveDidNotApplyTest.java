package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Diagnosing;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Find out why a weave did not apply": the explain report and the diagnostics of the goal after the library
 * changed, the dump of the class while the weave still applied, and what the agent prints in the same situation.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class FindOutWhyAWeaveDidNotApplyTest {

    private static final String PACKAGE = "com.example.diagnose";

    /** The library before the upgrade: Checkout calls priceOf, and both handlers apply. */
    static Path compiledBeforeTheUpgrade(final Path work) {
        final Path classes = work.resolve("classes");
        assertThat(Diagnosing.compile(classes, true, Samples.sources(PACKAGE))).endsWith("compiled: true\n");
        return classes;
    }

    /** The library after the upgrade: Checkout calls lookUp instead of priceOf. */
    static Path compiledAfterTheUpgrade(final Path work) {
        final Path classes = compiledBeforeTheUpgrade(work);
        final Path upgraded = Samples.dataRoot().resolve("diagnose/v2/Checkout.java.sample");
        assertThat(Diagnosing.compile(classes, false, List.of(upgraded))).isEqualTo("compiled: true\n");
        return classes;
    }

    @Test
    @DisplayName("before the upgrade both handlers apply and Main prints both lines")
    void beforeTheUpgrade(@TempDir final Path work) {
        final Path classes = compiledBeforeTheUpgrade(work);
        Diagnosing.weaveAtBuildTime(classes, false, null);

        Diagnosing.assertMatchesData("diagnose/output-before.txt",
                Samples.run(List.of(classes), List.of(), PACKAGE + ".Main"));
    }

    @Test
    @DisplayName("before the upgrade the explain report shows a site for both handlers and no error")
    void explainBeforeTheUpgrade(@TempDir final Path work) {
        final Path classes = compiledBeforeTheUpgrade(work);

        Diagnosing.assertMatchesData("diagnose/explain-before-upgrade.txt",
                Diagnosing.weaveAtBuildTime(classes, true, null).replace(Samples.variable("version"), "%version%"));
    }

    @Test
    @DisplayName("after the upgrade the explain report shows no site for the INVOKE point, and the build fails")
    void explainAfterTheUpgrade(@TempDir final Path work) {
        final Path classes = compiledAfterTheUpgrade(work);

        Diagnosing.assertMatchesData("diagnose/explain-after-upgrade.txt",
                Diagnosing.weaveAtBuildTime(classes, true, work.resolve("dump"))
                        .replace(Samples.variable("version"), "%version%"));
        assertThat(work.resolve("dump")).as("a class the weaver did not change is not dumped").doesNotExist();
    }

    @Test
    @DisplayName("the dump of the class before the upgrade shows where both handlers were called")
    void dumpBeforeTheUpgrade(@TempDir final Path work) throws IOException {
        final Path classes = compiledBeforeTheUpgrade(work);
        final Path dump = work.resolve("dump");
        Diagnosing.weaveAtBuildTime(classes, false, dump);

        final StringBuilder files = new StringBuilder();
        try (Stream<Path> walk = Files.walk(dump)) {
            walk.filter(Files::isRegularFile).sorted()
                    .forEach(file -> files.append(dump.relativize(file).toString().replace('\\', '/')).append('\n'));
        }
        Diagnosing.assertMatchesData("diagnose/dump-files.txt", files.toString());
        Diagnosing.assertMatchesData("diagnose/Checkout.diff.txt",
                Files.readString(dump.resolve("com/example/diagnose/Checkout.diff.txt")).replace("\r\n", "\n")
                        + "\n");
    }

    @Test
    @DisplayName("under the agent, the report printed at start says not woven yet, and the class loads unwoven")
    void underTheAgent(@TempDir final Path work) {
        final Path classes = compiledAfterTheUpgrade(work);

        final String printed = Diagnosing.runUnderAgent(work, classes, "explain=true", PACKAGE + ".Main")
                .replace(Samples.variable("version"), "%version%");
        Diagnosing.assertMatchesData("diagnose/agent-after-upgrade.txt", printed);
        assertThat(printed).as("the page shows the report up to the closing line of the agent")
                .startsWith(Samples.data("diagnose/agent-report.txt"));
    }
}
