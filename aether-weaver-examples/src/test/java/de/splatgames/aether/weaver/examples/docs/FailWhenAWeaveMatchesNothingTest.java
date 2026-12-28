package de.splatgames.aether.weaver.examples.docs;

import com.example.require.Checkout;
import com.example.require.PriceLookups;
import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.examples.support.Declarations;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Fail when a weave matches nothing": the weave with {@code require} and {@code allow} applies to both
 * price lookups, and the declarations that match too few or too many positions print what the page shows.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class FailWhenAWeaveMatchesNothingTest {

    private static final String PACKAGE = "com.example.require";

    @Test
    @DisplayName("the handler runs before both price lookups")
    void bothLookupsMatch() {
        assertThatWoven(Weaving.of(PriceLookups.class).weave(Checkout.class)).wasWoven().loadsAndRuns(type -> {
            final Object checkout = type.getConstructor().newInstance();
            assertThat(Samples.printedBy(() -> System.out.println(type.getMethod("total", String.class,
                    String.class).invoke(checkout, "tea", "cake")))).isEqualTo(Samples.data("require/output.txt"));
        });
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"TooFew, too-few.txt", "TooMany, too-many.txt"})
    @DisplayName("javac with the processor counts the positions against require and allow")
    void theProcessorCounts(final String sample, final String printed, @TempDir final Path work) {
        final Path library = Declarations.library(work.resolve("library"),
                Samples.sources(PACKAGE, "Checkout", "PriceList"));
        final Path weave = Declarations.source(work.resolve("src"), "require/" + sample + ".java.sample",
                PACKAGE + ".PriceLookups");

        final Declarations.Compiled compiled =
                Declarations.compileWithProcessor(work.resolve("classes"), List.of(library), List.of(weave));

        assertThat(compiled.succeeded()).isFalse();
        assertThat(compiled.printed()).isEqualTo(Samples.data("require/" + printed));
    }

    @Test
    @DisplayName("require = 0 does not silence the point: a target that matches nothing is still AW1043")
    void requireZeroStillReportsTheMissingCall(@TempDir final Path work) throws Exception {
        final Path library = Declarations.library(work.resolve("library"),
                Samples.sources(PACKAGE, "Checkout", "PriceList"));
        final Path weave = Declarations.source(work.resolve("src"), "require/Optional.java.sample",
                PACKAGE + ".PriceLookups");
        final Declarations.Compiled compiled =
                Declarations.compileWithProcessor(work.resolve("classes"), List.of(library), List.of(weave));
        assertThat(compiled.succeeded()).isFalse();
        assertThat(compiled.printed()).startsWith("error: AW1043 ");

        final WeaveResult result = weaveCompiledWithoutProcessor(work.resolve("engine"), "Optional");
        assertThat(result.diagnostics()).anySatisfy(diagnostic -> {
            assertThat(diagnostic.code().code()).isEqualTo("AW1043");
            assertThat(diagnostic.severity()).isEqualTo(Severity.ERROR);
        });
    }

    @Test
    @DisplayName("a group is counted when the class is woven, and a total outside its bounds is AW1043")
    void aGroupIsCountedWhenWeaving(@TempDir final Path work) throws Exception {
        final Path library = Declarations.library(work.resolve("library"),
                Samples.sources(PACKAGE, "Checkout", "PriceList"));
        final Path weave = Declarations.source(work.resolve("src"), "require/Group.java.sample",
                PACKAGE + ".PriceLookups");
        assertThat(Declarations.compileWithProcessor(work.resolve("classes"), List.of(library), List.of(weave))
                .succeeded()).as("the processor does not count groups").isTrue();

        final WeaveResult result = weaveCompiledWithoutProcessor(work.resolve("engine"), "Group");

        assertThat(result.wasWoven()).isFalse();
        assertThat(Samples.asOnUnix(result.diagnostics().stream().map(Diagnostic::format)
                .collect(Collectors.joining("\n")) + "\n")).isEqualTo(Samples.data("require/group.txt"));
    }

    private static WeaveResult weaveCompiledWithoutProcessor(final Path work, final String sample)
            throws Exception {
        final Path weave = Declarations.source(work.resolve("src"), "require/" + sample + ".java.sample",
                PACKAGE + ".PriceLookups");
        final Path classes = Declarations.library(work.resolve("classes"), List.of(weave));
        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()}, null) {
            @Override
            protected Class<?> loadClass(final String name, final boolean resolve) throws ClassNotFoundException {
                if (name.equals(PACKAGE + ".PriceLookups")) {
                    return super.loadClass(name, resolve);
                }
                return FailWhenAWeaveMatchesNothingTest.class.getClassLoader().loadClass(name);
            }
        }) {
            return Weaving.of(loader.loadClass(PACKAGE + ".PriceLookups")).weave(Checkout.class);
        }
    }
}
