package de.splatgames.aether.weaver.examples.docs;

import com.example.diagnose.Checkout;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.examples.support.Diagnosing;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The page "Read a diagnostic": one mistake as the annotation processor prints it and as the engine prints it, and
 * what each driver does with an error.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class ReadADiagnosticTest {

    private static final Path BROKEN = Samples.dataRoot().resolve("diagnose/broken/CheckoutTotalLog.java.sample");

    @Test
    @DisplayName("the processor refuses a selector that names no method with AW1020, and javac fails")
    void theProcessorReportsAw1020(@TempDir final Path work) {
        Diagnosing.assertMatchesData("diagnose/processor-aw1020.txt",
                Diagnosing.compile(work.resolve("classes"), true, List.of(BROKEN)));
    }

    @Test
    @DisplayName("an INFO diagnostic of the processor is a javac note, and the compilation succeeds")
    void anInfoDiagnosticIsANote(@TempDir final Path work) {
        Diagnosing.assertMatchesData("diagnose/processor-aw1200.txt",
                Diagnosing.compileAlone(work.resolve("classes"), true, Samples.sources("com.example.diagnose")));
    }

    @Test
    @DisplayName("the engine reports the same code for the same weave when no processor ran")
    void theEngineReportsAw1020(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        assertThat(Diagnosing.compile(classes, false, List.of(BROKEN))).isEqualTo("compiled: true\n");

        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()},
                ReadADiagnosticTest.class.getClassLoader())) {
            final WeaveResult result = Weaving.of(loader.loadClass("com.example.diagnose.CheckoutTotalLog"))
                    .weave(Checkout.class);

            assertThat(result.wasWoven()).isFalse();
            assertThat(result.codes(Severity.ERROR)).containsExactly("AW1020", "AW1043");
            assertThatThrownBy(() -> assertThatWoven(result).reportsNothing(Severity.WARNING))
                    .satisfies(failure -> Diagnosing.assertMatchesData("diagnose/testkit-aw1020.txt",
                            failure.getMessage() + "\n"));
        }
    }

    @Test
    @DisplayName("with failOnError=false the goal logs the errors, passes, and leaves Checkout unwoven")
    void failOnErrorFalseLeavesTheClassUnwoven(@TempDir final Path work) {
        final Path classes = FindOutWhyAWeaveDidNotApplyTest.compiledAfterTheUpgrade(work);

        final String log = Diagnosing.weaveAtBuildTime(classes, false, null, false);

        assertThat(log).contains("[ERROR] AW1043").doesNotContain("BUILD FAILURE");
        Diagnosing.assertMatchesData("diagnose/output-after-upgrade.txt",
                Samples.run(List.of(classes), List.of(), "com.example.diagnose.Main"));
    }
}
