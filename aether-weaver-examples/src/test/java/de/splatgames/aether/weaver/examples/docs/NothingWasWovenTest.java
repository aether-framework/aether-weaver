package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Drivers;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.maven.WeaveMojo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Problems when applying weaves": the symptoms it lists that no other page's test produces. A build
 * without the processor logs no line of Aether Weaver, and a class woven at build time and again by the weaving
 * class loader with another set of weaves runs the shared weave twice.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class NothingWasWovenTest {

    @Test
    @DisplayName("without the processor the goal weave logs nothing at all, and the class stays unwoven")
    void withoutTheProcessorTheGoalIsSilent(@TempDir final Path work) {
        final Path classes = work.resolve("target/classes");
        Samples.compile(classes, false, Samples.sources("com.example.buildtime"));

        final String log = Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", classes.toFile()));

        assertThat(log).as("Maven prints the only message of the goal at debug level, which needs -X").isEmpty();
        assertThat(Samples.run(List.of(classes), List.of(), "com.example.buildtime.Main")).isEqualTo("12.50 EUR\n");
    }

    @Test
    @DisplayName("a class woven at build time and again by the loader with another plan gets AW2202 and both weaves")
    void aClassWovenTwiceGetsAw2202(@TempDir final Path work) {
        final Path plugin = work.resolve("plugins/checkout");
        Samples.compile(plugin, true,
                Samples.sources("com.example.loader.plugin", "Checkout", "CheckoutTrace", "CheckoutPlugin"));
        Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", plugin.toFile()));
        // A later build adds a second weave, and its manifest names both; Checkout.class is the woven one.
        Samples.compile(plugin, true,
                Samples.sources("com.example.loader.plugin", "CheckoutTrace", "CheckoutAudit"));
        final Path host = work.resolve("host");
        Samples.compile(host, false, Samples.sources("com.example.loader", "PluginHost"));

        final Drivers.Exit exit = Drivers.java(Drivers.classpath(Drivers.aetherWeaver(), host), List.of(),
                "com.example.loader.PluginHost", plugin.toString());

        Drivers.assertPrints(Drivers.withoutRunDetails(exit.printed(), work), "loader/woven-twice.txt");
    }
}
