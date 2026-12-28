package de.splatgames.aether.weaver.examples.docs;

import com.example.api.CheckoutPatcher;
import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.engine.Weaver;
import de.splatgames.aether.weaver.examples.support.Drivers;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Weave bytes from your own code": a weaver built from the bytes of one weave returns woven bytes for
 * {@code Checkout}, {@code null} for a class no weave names, and the woven class prints the line of the weave.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WeaveBytesFromYourOwnCodeTest {

    private static final String PACKAGE = "com.example.api";

    @Test
    @DisplayName("the weaver returns woven bytes for Checkout, and the woven class prints the line first")
    void checkoutIsWoven(@TempDir final Path work) throws Exception {
        final Path classes = compiled(work);
        final List<Diagnostic> diagnostics = new ArrayList<>();
        final Weaver weaver = CheckoutPatcher.weaverFor(read(classes, "CheckoutLog"), diagnostics);
        final byte[] original = read(classes, "Checkout");

        final byte[] woven = weaver.weave("com/example/api/Checkout", original);

        assertThat(woven).isNotNull().isNotEqualTo(original);
        assertThat(diagnostics).isEmpty();
        final Object checkout = new Isolated().define("com.example.api.Checkout", woven)
                .getDeclaredConstructor().newInstance();
        final String printed = Samples.printedBy(() ->
                System.out.println(checkout.getClass().getMethod("total").invoke(checkout)));
        Drivers.assertPrints(printed, "api/output.txt");
    }

    @Test
    @DisplayName("a class no weave names comes back as null, and patch keeps its original bytes")
    void aClassNoWeaveNamesIsNull(@TempDir final Path work) throws Exception {
        final Path classes = compiled(work);
        final Weaver weaver = CheckoutPatcher.weaverFor(read(classes, "CheckoutLog"), new ArrayList<>());
        final byte[] original = read(classes, "CheckoutPatcher");

        assertThat(weaver.weave("com/example/api/CheckoutPatcher", original)).isNull();
        assertThat(CheckoutPatcher.patch(weaver, "com/example/api/CheckoutPatcher", original)).isSameAs(original);
    }

    @Test
    @DisplayName("bytes that carry no @Weave are refused before a weaver is built")
    void aClassWithoutWeaveIsRefused(@TempDir final Path work) throws Exception {
        final Path classes = compiled(work);
        final byte[] checkout = read(classes, "Checkout");

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> CheckoutPatcher.weaverFor(checkout, new ArrayList<>()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("not a weave: []");
    }

    @Test
    @DisplayName("the weaver stamps what it did, so a second pass over its own output changes nothing")
    void aSecondPassChangesNothing(@TempDir final Path work) throws Exception {
        final Path classes = compiled(work);
        final Weaver weaver = CheckoutPatcher.weaverFor(read(classes, "CheckoutLog"), new ArrayList<>());
        final byte[] woven = weaver.weave("com/example/api/Checkout", read(classes, "Checkout"));

        assertThat(weaver.weave("com/example/api/Checkout", woven)).isNull();
    }

    private static Path compiled(final Path work) {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE));
        return classes;
    }

    private static byte[] read(final Path classes, final String name) throws Exception {
        return Files.readAllBytes(classes.resolve("com/example/api/" + name + ".class"));
    }

    /** Defines one class from bytes, with no parent that could know the unwoven one. */
    private static final class Isolated extends ClassLoader {

        Isolated() {
            super(ClassLoader.getPlatformClassLoader());
        }

        Class<?> define(final String name, final byte[] bytes) {
            return defineClass(name, bytes, 0, bytes.length);
        }
    }
}
