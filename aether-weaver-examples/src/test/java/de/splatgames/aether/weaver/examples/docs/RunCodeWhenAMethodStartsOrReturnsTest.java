package de.splatgames.aether.weaver.examples.docs;

import com.example.inject.Checkout;
import com.example.inject.LogTotals;
import com.example.inject.Main;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.WeaveSamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Run code when a method starts or returns": handlers at HEAD, RETURN and TAIL, and what the processor
 * reports for a selector, a handler, and a point that do not fit.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class RunCodeWhenAMethodStartsOrReturnsTest {

    @Test
    @DisplayName("unwoven, Main prints the two totals")
    void unwoven() {
        WeaveSamples.assertData("inject/unwoven.txt", Samples.printedBy(() -> Main.main(new String[0])));
    }

    @Test
    @DisplayName("woven, HEAD runs once per call, RETURN at every return, TAIL at the last one")
    void woven() {
        WeaveSamples.assertData("inject/woven.txt", WeaveSamples.runWoven(List.of(LogTotals.class),
                List.of(Checkout.class), "com.example.inject.Main").printed());
    }

    @Test
    @DisplayName("a selector that names no method fails the compilation with AW1020")
    void misspelledMethod(@TempDir final Path work) {
        assertRefusedWhileCompiling(work, "inject/LogTotalsMisspelled.java.sample", "inject/misspelled.txt");
    }

    @Test
    @DisplayName("a handler parameter that is not the target's argument fails the compilation with AW1040")
    void wrongParameter(@TempDir final Path work) {
        assertRefusedWhileCompiling(work, "inject/LogTotalsWrongParameter.java.sample", "inject/wrong-parameter.txt");
    }

    @Test
    @DisplayName("RETURN in a method that only throws matches nothing: AW1043 when the class is woven")
    void nothingMatches(@TempDir final Path work) {
        final WeaveSamples.Diagnosis diagnosis = WeaveSamples.diagnose(work.resolve("classes"), Checkout.class,
                "inject/LogRefunds.java.sample");
        assertThat(diagnosis.time()).isEqualTo("weave");
        WeaveSamples.assertData("inject/no-return.txt", diagnosis.diagnostics());
    }

    @Test
    @DisplayName("with require = 0 the same declaration is woven without a diagnostic")
    void optional(@TempDir final Path work) {
        final WeaveSamples.Diagnosis diagnosis = WeaveSamples.diagnose(work.resolve("classes"), Checkout.class,
                "inject/LogRefundsOptional.java.sample");
        assertThat(diagnosis.time()).isEqualTo("weave");
        assertThat(diagnosis.diagnostics()).isEmpty();
    }

    private static void assertRefusedWhileCompiling(final Path work, final String sample, final String expected) {
        final WeaveSamples.Diagnosis diagnosis = WeaveSamples.diagnose(work.resolve("classes"), Checkout.class,
                sample);
        assertThat(diagnosis.time()).isEqualTo("compile");
        WeaveSamples.assertData(expected, diagnosis.diagnostics());
    }

    @Test
    @DisplayName("the processor accepts the weaves of the page against the class files of their targets")
    void processorAcceptsTheWeaves(@TempDir final Path work) {
        WeaveSamples.assertCompilesAgainstClassFiles(work.resolve("again"),
                "com.example.inject", "LogTotals");
    }
}
