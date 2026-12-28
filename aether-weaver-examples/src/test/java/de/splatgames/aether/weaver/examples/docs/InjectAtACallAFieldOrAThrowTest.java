package de.splatgames.aether.weaver.examples.docs;

import com.example.points.Checkout;
import com.example.points.Main;
import com.example.points.WatchCheaper;
import com.example.points.WatchTotal;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.WeaveSamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Inject at a call, a field, or a throw": each point attaches where the woven output shows, ordinal and
 * slice pick the second call, and a target that matches no instruction is refused while javac runs.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class InjectAtACallAFieldOrAThrowTest {

    @Test
    @DisplayName("unwoven, Main prints the receipt, the refusal, and the cheaper item")
    void unwoven() {
        WeaveSamples.assertData("points/unwoven.txt", Samples.printedBy(() -> Main.main(new String[0])));
    }

    @Test
    @DisplayName("woven, every handler runs at the instruction its point names")
    void woven() {
        WeaveSamples.assertData("points/woven.txt", WeaveSamples.runWoven(
                List.of(WatchTotal.class, WatchCheaper.class), List.of(Checkout.class),
                "com.example.points.Main").printed());
    }

    @Test
    @DisplayName("a misspelled call and a call through a method reference are refused with the recorded codes")
    void nothingMatches(@TempDir final Path work) {
        WeaveSamples.assertData("points/refused.txt", WeaveSamples.diagnoseAll(work, Checkout.class, "points",
                "WatchTotalMisspelled", "WatchQuickTotal"));
    }

    @Test
    @DisplayName("a call through a method reference is also named in the note AW1103")
    void invokedynamic(@TempDir final Path work) {
        final WeaveSamples.Compiled compiled = WeaveSamples.compileData(work.resolve("classes"), true,
                "points/WatchQuickTotal.java.sample");
        assertThat(compiled.succeeded()).isFalse();
        assertThat(compiled.printed()).contains("NOTE: AW1103 INVOKE target=PriceList.priceOf also names something "
                + "reached through an invokedynamic in quickTotal(");
    }

    @Test
    @DisplayName("the processor accepts the weaves of the page against the class files of their targets")
    void processorAcceptsTheWeaves(@TempDir final Path work) {
        WeaveSamples.assertCompilesAgainstClassFiles(work.resolve("again"),
                "com.example.points", "WatchTotal", "WatchCheaper");
    }
}
