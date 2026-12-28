package de.splatgames.aether.weaver.examples.docs;

import com.example.reference.handlers.Cart;
import com.example.reference.handlers.Checkout;
import com.example.reference.handlers.InjectHandlers;
import com.example.reference.handlers.RedirectCall;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.examples.support.ReferenceSamples;
import de.splatgames.aether.weaver.testkit.GoldenFiles;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.WeaverExtension;
import de.splatgames.aether.weaver.testkit.Weaves;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The page "Testkit assertions": what each assertion checks, what a failing one says, and how the extension, the
 * result, and the golden files behave.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
@ExtendWith(WeaverExtension.class)
@Weaves(InjectHandlers.class)
class TestkitAssertionsTest {

    @Test
    @DisplayName("the extension builds a Weaving from @Weaves and hands it to the test")
    void extensionResolvesWeaving(final Weaving weaving) {
        final WeaveResult result = weaving.weave(Checkout.class);
        assertThatWoven(result).wasWoven().satisfiesEveryInvariant().reportsNothing(Severity.WARNING)
                .preservesUntargetedMethods("total")
                .hasMethod("refuseEmpty", "(Lcom/example/reference/handlers/Cart;"
                        + "Lde/splatgames/aether/weaver/api/callback/ReturnableCallback;)V");
        assertThat(result.binaryName()).isEqualTo("com.example.reference.handlers.Checkout");
        assertThat(result.codes(Severity.DEBUG)).isEmpty();
    }

    @Test
    @Weaves(RedirectCall.class)
    @DisplayName("@Weaves on the method replaces the one on the class")
    void methodLevelWeaves(final Weaving weaving) {
        assertThatWoven(weaving.weave(Checkout.class)).wasWoven().hasMethod("fixedPrice",
                "(Lcom/example/reference/handlers/PriceList;Ljava/lang/String;)I");
    }

    @Test
    @DisplayName("a class no weave names is not woven, and the assertions say so")
    void untouchedClass(final Weaving weaving) {
        final WeaveResult result = weaving.weave(Cart.class);
        assertThat(result.wasWoven()).isFalse();
        assertThat(result.woven()).isNull();
        assertThat(result.effective()).isEqualTo(result.original());
        assertThatWoven(result).wasNotWoven().isDeterministic();
        assertThatThrownBy(() -> assertThatWoven(result).wasWoven())
                .isInstanceOf(AssertionError.class)
                .hasMessageStartingWith("[com.example.reference.handlers.Cart] nothing was woven into");
    }

    @Test
    @DisplayName("a failing assertion names the class and what was found instead")
    void failureMessages(final Weaving weaving) {
        final WeaveResult result = weaving.weave(Checkout.class);
        assertThatThrownBy(() -> assertThatWoven(result).wasNotWoven())
                .hasMessageStartingWith("[com.example.reference.handlers.Checkout] expected nothing to apply");
        assertThatThrownBy(() -> assertThatWoven(result).reports("AW1043"))
                .hasMessage("[com.example.reference.handlers.Checkout] expected AW1043, but "
                        + "com.example.reference.handlers.Checkout reported []");
        assertThatThrownBy(() -> assertThatWoven(result).hasField("audited", "Z"))
                .hasMessageContaining("has no field audited:Z; it has [prices:");
        assertThatThrownBy(() -> assertThatWoven(result).preservesUntargetedMethods())
                .hasMessageContaining("total(Lcom/example/reference/handlers/Cart;)I changed in")
                .hasMessageContaining("and no weave named it");
    }

    @Test
    @DisplayName("Weaving.of refuses no weave and a class that is no weave")
    void weavingRefusesBadInput() {
        assertThatThrownBy(Weaving::of).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("give at least one weave class");
        assertThatThrownBy(() -> Weaving.of(Cart.class)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("is not a usable weave class")
                .hasMessageContaining("probably missing @Weave");
    }

    @Test
    @DisplayName("a golden file is written and fails on the first run, then passes, and fails when the bytes change")
    void goldenFiles(final Weaving weaving, @TempDir final Path golden) {
        final GoldenFiles files = GoldenFiles.in(golden);
        final WeaveResult result = weaving.weave(Checkout.class);
        assertThat(GoldenFiles.updating()).isFalse();
        assertThatThrownBy(() -> files.verify("checkout", result))
                .hasMessageContaining("the golden file for 'checkout' did not exist and has been written to");
        assertThat(golden.resolve("checkout.class")).exists();
        assertThat(golden.resolve("checkout.txt")).exists();
        files.verify("checkout", result);
        assertThatThrownBy(() -> files.verify("checkout", result.original()))
                .hasMessageContaining("the woven bytes for 'checkout' differ from the golden file.")
                .hasMessageContaining("-D" + GoldenFiles.UPDATE_PROPERTY + "=true");
        assertThat(golden.resolve("checkout.actual.class")).exists();
    }

    @Test
    @DisplayName("the page quotes the failure messages of the testkit as they are printed")
    void thePageQuotesTheseMessages() {
        ReferenceSamples.assertPageShows("reference/testkit-assertions.topic",
                "nothing was woven into", "expected nothing to apply to", "expected AW1043, but",
                "has no field", "changed in", "give at least one weave class", "is not a usable weave class",
                "did not exist and has been written", "a Weaving parameter needs an @Weaves declaration",
                "names no weave class", "could not be planned:", "the woven class does not verify:",
                "the JVM refused the woven class:", "the woven class loaded but did not behave:",
                "twice produced different bytes", "the class file version changed from", "lost its",
                "expected nothing at");
    }

}
