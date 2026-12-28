package de.splatgames.aether.weaver.examples.docs;

import com.example.redirect.Checkout;
import com.example.redirect.FixedPrices;
import com.example.redirect.Main;
import com.example.redirect.ReceiptRules;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.WeaveSamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

/**
 * The page "Replace a call or a field access": a redirect replaces a call, a field read, a field write and a new,
 * the original never runs, and a handler that does not fit the call is refused.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class ReplaceACallOrAFieldAccessTest {

    private static final String PACKAGE = "com.example.redirect";

    @Test
    @DisplayName("unwoven, the price list is asked and the discount applies")
    void unwoven() {
        WeaveSamples.assertData("redirect/unwoven.txt", Samples.printedBy(() -> Main.main(new String[0])));
    }

    @Test
    @DisplayName("woven with FixedPrices, the price list is never asked")
    void call() {
        WeaveSamples.assertData("redirect/woven.txt", WeaveSamples.runWoven(List.of(FixedPrices.class),
                List.of(Checkout.class), PACKAGE + ".Main").printed());
    }

    @Test
    @DisplayName("woven with ReceiptRules, the field read, the field write and the new are replaced")
    void fieldsAndNew() {
        WeaveSamples.assertData("redirect/woven-others.txt", WeaveSamples.runWoven(List.of(ReceiptRules.class),
                List.of(Checkout.class), PACKAGE + ".Main").printed());
    }

    @Test
    @DisplayName("a handler without the receiver of the call is refused when the class is woven")
    void refused(@TempDir final Path work) {
        WeaveSamples.assertData("redirect/refused.txt", WeaveSamples.diagnoseAll(work, Checkout.class, "redirect",
                "FixedPricesWrongShape"));
    }

    @Test
    @DisplayName("the processor accepts the weaves of the page against the class files of their targets")
    void processorAcceptsTheWeaves(@TempDir final Path work) {
        WeaveSamples.assertCompilesAgainstClassFiles(work.resolve("again"),
                "com.example.redirect", "FixedPrices", "ReceiptRules");
    }
}
