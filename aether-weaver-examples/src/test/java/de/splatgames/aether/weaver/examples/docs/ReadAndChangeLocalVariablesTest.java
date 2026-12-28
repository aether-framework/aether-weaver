package de.splatgames.aether.weaver.examples.docs;

import com.example.locals.Checkout;
import com.example.locals.FreeShipping;
import com.example.locals.Main;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.WeaveSamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Read and change local variables": a handler reads one local and writes another back, and a local that
 * cannot be resolved is refused with the recorded code.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class ReadAndChangeLocalVariablesTest {

    private static final String PACKAGE = "com.example.locals";

    @Test
    @DisplayName("unwoven, both customers pay shipping")
    void unwoven() {
        WeaveSamples.assertData("locals/unwoven.txt", Samples.printedBy(() -> Main.main(new String[0])));
    }

    @Test
    @DisplayName("woven, the handler sees sum and shipping, and the shipping it writes is what total returns")
    void woven() {
        WeaveSamples.assertData("locals/woven.txt", WeaveSamples.runWoven(List.of(FreeShipping.class),
                List.of(Checkout.class), PACKAGE + ".Main").printed());
    }

    @Test
    @DisplayName("a local that is ambiguous, misspelled, or a carrier without mutable is refused")
    void unresolvable(@TempDir final Path work) {
        WeaveSamples.assertData("locals/refused.txt", WeaveSamples.diagnoseAll(work, Checkout.class, "locals",
                "ShippingByType", "ShippingMisspelled", "ShippingNotMutable"));
    }

    @Test
    @DisplayName("a target compiled without -g has no names of locals, and weaving it reports AW1052")
    void withoutDebugInformation(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        final WeaveSamples.Compiled compiled = WeaveSamples.compile(classes, false,
                Samples.sources(PACKAGE, "Cart", "Checkout"));
        assertThat(compiled.succeeded()).as(compiled.printed()).isTrue();
        try (URLClassLoader withoutNames = new URLClassLoader(new URL[] {classes.toUri().toURL()}, null)) {
            final Class<?> target = withoutNames.loadClass(PACKAGE + ".Checkout");
            WeaveSamples.assertData("locals/no-debug.txt",
                    WeaveSamples.weaveDiagnostics(target, Severity.WARNING, FreeShipping.class));
        }
    }

    @Test
    @DisplayName("the processor accepts the weaves of the page against the class files of their targets")
    void processorAcceptsTheWeaves(@TempDir final Path work) {
        WeaveSamples.assertCompilesAgainstClassFiles(work.resolve("again"),
                "com.example.locals", "FreeShipping");
    }
}
