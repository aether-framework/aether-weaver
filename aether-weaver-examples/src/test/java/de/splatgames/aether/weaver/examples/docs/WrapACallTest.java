package de.splatgames.aether.weaver.examples.docs;

import com.example.wrap.Checkout;
import com.example.wrap.Main;
import com.example.wrap.RetryPrices;
import de.splatgames.aether.weaver.examples.support.WeaveSamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The page "Wrap a call with code before and after": the handler calls the original zero, one or two times, and a
 * handler that is not static or does not end with the Operation is refused.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WrapACallTest {

    @Test
    @DisplayName("unwoven, the first lookup fails and total throws")
    void unwoven() {
        assertThatThrownBy(() -> Main.main(new String[0])).isInstanceOf(IllegalStateException.class)
                .hasMessage("price list busy");
    }

    @Test
    @DisplayName("woven, the busy lookup is retried, the free item is never looked up")
    void woven() {
        WeaveSamples.assertData("wrap/woven.txt", WeaveSamples.runWoven(List.of(RetryPrices.class),
                List.of(Checkout.class), "com.example.wrap.Main").printed());
    }

    @Test
    @DisplayName("a handler that is not static, or whose Operation is not last, is refused")
    void refused(@TempDir final Path work) {
        WeaveSamples.assertData("wrap/refused.txt", WeaveSamples.diagnoseAll(work, Checkout.class, "wrap",
                "RetryPricesNotStatic", "RetryPricesOperationFirst"));
    }

    @Test
    @DisplayName("the processor accepts the weaves of the page against the class files of their targets")
    void processorAcceptsTheWeaves(@TempDir final Path work) {
        WeaveSamples.assertCompilesAgainstClassFiles(work.resolve("again"),
                "com.example.wrap", "RetryPrices");
    }
}
