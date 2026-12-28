package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Drivers;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Weave in a class loader of your own": a plugin host loads a plugin through a weaving class loader, which
 * weaves the classes it defines itself, and only those.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WeaveInAClassLoaderOfYourOwnTest {

    private static final String HOST = "com.example.loader.PluginHost";

    @Test
    @DisplayName("the host loads the plugin through the weaving class loader, and Checkout prints the line first")
    void thePluginIsWoven(@TempDir final Path work) {
        final Path plugin = plugin(work);

        final Drivers.Exit exit = Drivers.java(host(work), List.of(), HOST, plugin.toString());

        assertThat(exit.status()).isZero();
        Drivers.assertPrints(exit.printed(), "loader/output.txt");
    }

    @Test
    @DisplayName("a target the parent can see is defined by the parent, unwoven, without a diagnostic")
    void aClassTheParentSeesStaysUnwoven(@TempDir final Path work) {
        final Path plugin = plugin(work);

        final Drivers.Exit exit = Drivers.java(Drivers.classpath(host(work), plugin), List.of(), HOST,
                plugin.toString());

        Drivers.assertPrints(exit.printed(), "loader/parent-sees-it.txt");
    }

    @Test
    @DisplayName("a JVM started with an AOT cache gets AW2401 when the loader is created")
    void anAotCacheIsReported(@TempDir final Path work) {
        final Path plugin = plugin(work);

        final Drivers.Exit exit = Drivers.java(host(work),
                List.of("-XX:AOTCache=" + work.resolve("app.aot")), HOST, plugin.toString());

        Drivers.assertPrints(Drivers.withoutRunDetails(Drivers.linesOf(exit.printed(), "AW2401"), work),
                "loader/aot.txt");
    }

    @Test
    @DisplayName("an unknown system property of Aether Weaver is reported as AW2310 and changes nothing")
    void anUnknownPropertyIsReported(@TempDir final Path work) {
        final Path plugin = plugin(work);

        final Drivers.Exit exit = Drivers.java(host(work), List.of("-Daether.weaver.explian=true"), HOST,
                plugin.toString());

        Drivers.assertPrints(exit.printed(), "loader/unknown-key.txt");
    }

    private static Path plugin(final Path work) {
        final Path classes = work.resolve("plugins/checkout");
        Samples.compile(classes, true,
                Samples.sources("com.example.loader.plugin", "Checkout", "CheckoutLog", "CheckoutPlugin"));
        return classes;
    }

    private static List<Path> host(final Path work) {
        final Path classes = work.resolve("host");
        Samples.compile(classes, false, Samples.sources("com.example.loader", "PluginHost"));
        return Drivers.classpath(Drivers.aetherWeaver(), classes);
    }
}
