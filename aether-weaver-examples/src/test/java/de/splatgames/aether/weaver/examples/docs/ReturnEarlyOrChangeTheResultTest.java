package de.splatgames.aether.weaver.examples.docs;

import com.example.callback.CartRules;
import com.example.callback.Checkout;
import com.example.callback.Main;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.WeaveSamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

/**
 * The page "Return early or change the result": a Callback ends a void method, a ReturnableCallback ends a method
 * with a value or replaces the value it computed, and a callback that does not fit the method is refused.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class ReturnEarlyOrChangeTheResultTest {

    @Test
    @DisplayName("unwoven, Main charges every cart")
    void unwoven() {
        WeaveSamples.assertData("callback/unwoven.txt", Samples.printedBy(() -> Main.main(new String[0])));
    }

    @Test
    @DisplayName("woven, the empty cart is refused, the large cart is discounted, the empty total is 0")
    void woven() {
        WeaveSamples.assertData("callback/woven.txt", WeaveSamples.runWoven(List.of(CartRules.class),
                List.of(Checkout.class), "com.example.callback.Main").printed());
    }

    @Test
    @DisplayName("each callback that does not fit the method is refused, at the time the data file records")
    void callbacksThatDoNotFit(@TempDir final Path work) {
        final String all = WeaveSamples.diagnoseAll(work, Checkout.class, "callback",
                "CartRulesWrongType", "CartRulesVoidReturnable", "CartRulesPlainCallback", "CartRulesValueAtHead");
        // The headline of each diagnostic: the code, and what does not fit.
        final StringBuilder headlines = new StringBuilder();
        for (final String line : all.split("\n")) {
            if (line.startsWith("== ") || line.startsWith("AW")) {
                headlines.append(line).append('\n');
            }
        }
        WeaveSamples.assertData("callback/refused.txt", headlines.toString());
    }

    @Test
    @DisplayName("the processor accepts the weaves of the page against the class files of their targets")
    void processorAcceptsTheWeaves(@TempDir final Path work) {
        WeaveSamples.assertCompilesAgainstClassFiles(work.resolve("again"),
                "com.example.callback", "CartRules");
    }
}
