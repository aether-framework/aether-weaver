package de.splatgames.aether.weaver.examples.docs;

import com.example.limits.CallCount;
import com.example.limits.Checkout;
import com.example.limits.CheckoutCalls;
import de.splatgames.aether.weaver.examples.support.SecuritySamples;
import de.splatgames.aether.weaver.testkit.Weaving;
import de.splatgames.aether.weaver.testkit.WovenAssert;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * The page "Limits of weaving": a weave with a static initializer compiles, and the engine refuses it with AW1082
 * when it reads the weave; a counter in a class of its own works.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class LimitsOfWeavingTest {

    @Test
    @DisplayName("a static field with an initializer passes javac and the processor, and the engine refuses AW1082")
    void aStaticInitializerIsRefused(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        final String compiled = SecuritySamples.compileSamples(classes, true,
                "limits/CheckoutCounter.java.sample");
        assertThat(compiled).as("the processor reports nothing").doesNotContain("AW");

        try (URLClassLoader loader = new URLClassLoader(new URL[]{classes.toUri().toURL()},
                getClass().getClassLoader())) {
            final Class<?> weave = loader.loadClass("com.example.limits.CheckoutCounter");
            final Throwable refused = catchThrowable(() -> Weaving.of(weave));

            assertThat(refused).isInstanceOf(IllegalArgumentException.class);
            SecuritySamples.assertPrints(refused.getMessage() + "\n", "limits/static-initializer.txt");
        }
    }

    @Test
    @DisplayName("the counter in a class of its own works: two calls of total() count two")
    void aCounterInAClassOfItsOwn() {
        final int before = CallCount.totals();
        WovenAssert.assertThatWoven(Weaving.of(CheckoutCalls.class).weave(Checkout.class))
                .wasWoven()
                .loadsAndRuns(type -> {
                    final Object checkout = type.getDeclaredConstructor().newInstance();
                    type.getMethod("total").invoke(checkout);
                    type.getMethod("total").invoke(checkout);
                });
        assertThat(CallCount.totals() - before).isEqualTo(2);
    }
}
