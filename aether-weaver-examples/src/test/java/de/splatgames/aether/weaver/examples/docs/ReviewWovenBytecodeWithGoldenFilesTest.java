package de.splatgames.aether.weaver.examples.docs;

import com.example.testing.Checkout;
import de.splatgames.aether.weaver.examples.support.Diagnosing;
import de.splatgames.aether.weaver.examples.support.JUnitRuns;
import de.splatgames.aether.weaver.testkit.GoldenFiles;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Review woven bytecode with golden files": the golden test it shows, run by JUnit in a project directory
 * of its own, fails on its first run, passes on the second, explains a difference as a diff, and accepts a change
 * under {@code -Dgolden.update=true}.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class ReviewWovenBytecodeWithGoldenFilesTest {

    private static final String TEST = "com.example.testing.CheckoutBytecodeReview";

    private static final Path GOLDEN = Path.of("src", "test", "golden");

    @Test
    @DisplayName("the first run writes the golden file and fails, the second run passes")
    void firstRunFailsSecondPasses(@TempDir final Path project) throws IOException {
        Diagnosing.assertMatchesData("testing/golden-first-run.txt", JUnitRuns.runIn(project, List.of(), TEST));
        Diagnosing.assertMatchesData("testing/golden-files.txt", files(project));
        Diagnosing.assertMatchesData("testing/checkout-audited.txt",
                Files.readString(project.resolve(GOLDEN).resolve("checkout-audited.txt")).replace("\r\n", "\n")
                        + "\n");

        assertThat(JUnitRuns.runIn(project, List.of(), TEST)).isEqualTo("PASSED matchesTheReviewedBytecode(Weaving)\n");
    }

    @Test
    @DisplayName("a difference fails with a diff of the disassembly and writes the .actual pair")
    void aDifferenceFailsWithADiff(@TempDir final Path project) throws IOException {
        JUnitRuns.runIn(project, List.of(), TEST);
        // The committed fixture holds Checkout as it was before the weave applied to it.
        Files.write(project.resolve(GOLDEN).resolve("checkout-audited.class"), unwovenCheckout());

        Diagnosing.assertMatchesData("testing/golden-difference.txt", JUnitRuns.runIn(project, List.of(), TEST));
        Diagnosing.assertMatchesData("testing/golden-files-after-difference.txt", files(project));
    }

    @Test
    @DisplayName("with golden.update=true the run rewrites the fixture and passes; the .actual pair stays")
    void updateAcceptsTheChange(@TempDir final Path project) throws IOException {
        JUnitRuns.runIn(project, List.of(), TEST);
        Files.write(project.resolve(GOLDEN).resolve("checkout-audited.class"), unwovenCheckout());
        JUnitRuns.runIn(project, List.of(), TEST);

        assertThat(JUnitRuns.runIn(project, List.of("-D" + GoldenFiles.UPDATE_PROPERTY + "=true"), TEST))
                .isEqualTo("PASSED matchesTheReviewedBytecode(Weaving)\n");
        assertThat(JUnitRuns.runIn(project, List.of(), TEST)).isEqualTo("PASSED matchesTheReviewedBytecode(Weaving)\n");
        assertThat(files(project)).contains("checkout-audited.actual.class");
    }

    @Test
    @DisplayName("the .txt file is for the reader: a changed .txt does not fail the comparison")
    void theTextFileIsNotCompared(@TempDir final Path project) throws IOException {
        JUnitRuns.runIn(project, List.of(), TEST);
        Files.writeString(project.resolve(GOLDEN).resolve("checkout-audited.txt"), "edited by hand\n");

        assertThat(JUnitRuns.runIn(project, List.of(), TEST)).isEqualTo("PASSED matchesTheReviewedBytecode(Weaving)\n");
    }

    private static byte[] unwovenCheckout() throws IOException {
        try (InputStream in = Checkout.class.getResourceAsStream("Checkout.class")) {
            return in.readAllBytes();
        }
    }

    private static String files(final Path project) throws IOException {
        final StringBuilder listing = new StringBuilder();
        try (Stream<Path> walk = Files.walk(project)) {
            walk.filter(Files::isRegularFile).sorted()
                    .forEach(file -> listing.append(project.relativize(file).toString().replace('\\', '/'))
                            .append('\n'));
        }
        return listing.toString();
    }
}
