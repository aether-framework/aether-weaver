package de.splatgames.aether.weaver.examples.docs;

import com.example.problems.Checkout;
import com.example.problems.CheckoutLog;
import de.splatgames.aether.weaver.examples.support.Declarations;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The page "Problems in a weave declaration": every message it shows is what javac, the goal weave, or the testkit
 * prints for one of its broken samples, compiled against the shop library as a reader's build compiles it.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WeaveDeclarationProblemsTest {

    private static final String PACKAGE = "com.example.problems";

    @Test
    @DisplayName("the correct weave prints its line before the total")
    void theCorrectWeaveWorks() {
        assertThatWoven(Weaving.of(CheckoutLog.class).weave(Checkout.class))
                .wasWoven()
                .loadsAndRuns(type -> assertThat(Samples.printedBy(() -> type.getMethod("total", String.class)
                        .invoke(type.getConstructor().newInstance(), "tea")))
                        .isEqualTo("total of tea\n"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "MethodNotFound, CheckoutLog, method-not-found.txt",
            "Ambiguous, CheckoutLog, ambiguous.txt",
            "Wildcard, CheckoutLog, wildcard.txt",
            "WrongParameters, CheckoutLog, wrong-parameters.txt",
            "WrongReturn, CheckoutLog, wrong-return.txt",
            "Collision, CheckoutCounter, collision.txt"
    })
    @DisplayName("javac with the processor refuses the broken sample with the message of the page")
    void theProcessorRefuses(final String sample, final String className, final String printed,
                             @TempDir final Path work) {
        final Declarations.Compiled compiled = compileAgainstTheLibrary(work, sample, className);

        assertThat(compiled.succeeded()).isFalse();
        assertThat(compiled.printed()).isEqualTo(Samples.data("problems/" + printed));
    }

    @Test
    @DisplayName("an instance handler in a static weave fails javac with AW1005")
    void anInstanceHandlerInAStaticWeave(@TempDir final Path work) {
        final Declarations.Compiled compiled = compileAgainstTheLibrary(work, "StaticInstanceHandler",
                "CheckoutTrace");

        assertThat(compiled.succeeded()).isFalse();
        assertThat(compiled.printed()).startsWith(Samples.data("problems/static-instance-handler.txt"));
    }

    @Test
    @DisplayName("a point that matches nothing passes javac here and fails the goal weave with AW1043")
    void nothingMatchedFailsTheGoal(@TempDir final Path work) {
        final Path classes = work.resolve("classes");
        library(classes);
        final Path weave = Declarations.source(work.resolve("src"), "problems/NothingMatched.java.sample",
                PACKAGE + ".CheckoutLog");
        assertThat(Declarations.compileWithProcessor(classes, List.of(classes), List.of(weave)).succeeded())
                .isTrue();

        final Declarations.GoalRun run = Declarations.weave(classes, List.of(classes));

        assertThat(run.succeeded()).isFalse();
        assertThat(run.reported()).isEqualTo(Samples.data("problems/nothing-matched.txt"));
    }

    @Test
    @DisplayName("a wildcard with allow passes javac, and the goal weave refuses it with AW1021")
    void aWildcardWithAllowFailsTheGoal(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        library(classes);
        final Path weave = Declarations.source(work.resolve("src"), "problems/Wildcard.java.sample",
                PACKAGE + ".CheckoutLog");
        Files.writeString(weave, Files.readString(weave).replace("method = \"*\",", "method = \"*\", allow = 2,"));
        assertThat(Declarations.compileWithProcessor(classes, List.of(classes), List.of(weave)).succeeded())
                .isTrue();

        final Declarations.GoalRun run = Declarations.weave(classes, List.of(classes));

        assertThat(run.succeeded()).isFalse();
        assertThat(run.reported()).contains("AW1021 ");
    }

    @Test
    @DisplayName("a merged field with an initializer passes javac and the testkit refuses the weave with AW1081")
    void aFieldInitializerBecomesAConstructor(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        library(classes);
        final Path weave = Declarations.source(work.resolve("src"), "problems/Initializer.java.sample",
                PACKAGE + ".CheckoutLimit");
        final Declarations.Compiled compiled =
                Declarations.compileWithProcessor(classes, List.of(classes), List.of(weave));
        assertThat(compiled.succeeded()).isTrue();
        assertThat(compiled.printed()).isEmpty();

        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()}, null)) {
            final Class<?> limit = loader.loadClass(PACKAGE + ".CheckoutLimit");
            assertThatThrownBy(() -> Weaving.of(limit))
                    .isInstanceOf(IllegalArgumentException.class)
                    .satisfies(refused -> assertThat(Samples.asOnUnix(refused.getMessage()))
                            .isEqualTo(Samples.data("problems/initializer.txt").stripTrailing()));
        }
    }

    private static Declarations.Compiled compileAgainstTheLibrary(final Path work, final String sample,
                                                                  final String className) {
        final Path library = library(work.resolve("library"));
        final Path weave = Declarations.source(work.resolve("src"), "problems/" + sample + ".java.sample",
                PACKAGE + "." + className);
        return Declarations.compileWithProcessor(work.resolve("classes"), List.of(library), List.of(weave));
    }

    private static Path library(final Path output) {
        return Declarations.library(output, Samples.sources(PACKAGE, "Checkout", "PriceList"));
    }
}
