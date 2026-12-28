package de.splatgames.aether.weaver.examples.docs;

import com.example.extend.CheckoutExitLog;
import com.example.extend.ShopPlugin;
import com.example.extend.ShopWeaving;
import com.example.extend.WovenCheckout;
import com.example.extend.bad.FuturePlugin;
import com.example.extend.bad.PricePlugin;
import com.example.extend.bad.SecondShopPlugin;
import com.example.extend.bad.TrackingPlugin;
import com.example.extend.bad.UnnamedPlugin;
import de.splatgames.aether.weaver.engine.Weaver;
import de.splatgames.aether.weaver.examples.support.Diagnosing;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Load plugins into a weaver": a plugin installed with {@code plugin(...)} and one found through a service
 * file both take part, and each kind of bad plugin is reported with its own code while the others still load.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class LoadPluginsIntoAWeaverTest {

    private static final String SERVICE = "META-INF/services/de.splatgames.aether.weaver.api.spi.WeaverPlugin";

    @Test
    @DisplayName("a plugin installed with plugin(...) is listed in explain() beside the built-in one")
    void installedDirectly() throws Exception {
        Diagnosing.assertMatchesData("extend/load-plugins-listed.txt",
                plugins(ShopWeaving.weaver(CheckoutExitLog.class).explain()));
    }

    @Test
    @DisplayName("a service file on the given loader is found by discoverPlugins, and the weave applies")
    void discovered(@TempDir final Path work) throws Exception {
        final Path root = work.resolve("plugins");
        Files.createDirectories(root.resolve(SERVICE).getParent());
        Files.copy(Samples.dataRoot().resolve("extend/services/de.splatgames.aether.weaver.api.spi.WeaverPlugin"),
                root.resolve(SERVICE));
        try (URLClassLoader loader = new URLClassLoader(new URL[] {root.toUri().toURL()},
                LoadPluginsIntoAWeaverTest.class.getClassLoader())) {
            Diagnosing.assertMatchesData("extend/point-output.txt", Samples.printedBy(() ->
                    WovenCheckout.totalWith(ShopWeaving.discoveringWeaver(CheckoutExitLog.class, loader))));
            assertThat(plugins(ShopWeaving.discoveringWeaver(CheckoutExitLog.class, loader).explain()))
                    .isEqualTo(Samples.data("extend/load-plugins-listed.txt"));
        }
    }

    @Test
    @DisplayName("a service file naming a class that does not exist is AW3114, and no plugin of that loader loads")
    void aMissingProvider(@TempDir final Path work) throws Exception {
        final Path root = work.resolve("plugins");
        Files.createDirectories(root.resolve(SERVICE).getParent());
        Files.writeString(root.resolve(SERVICE), "com.example.extend.ShopPlugin\ncom.example.extend.MissingPlugin\n");
        try (URLClassLoader loader = new URLClassLoader(new URL[] {root.toUri().toURL()},
                LoadPluginsIntoAWeaverTest.class.getClassLoader())) {
            Diagnosing.assertMatchesData("extend/load-missing-provider.txt", Samples.printedBy(() ->
                    System.out.print(plugins(ShopWeaving.discoveringWeaver(CheckoutExitLog.class, loader)
                            .explain()))));
        }
    }

    @Test
    @DisplayName("permitPlugins refuses a discovered plugin outside the allowlist with AW3119, and loads the others")
    void anAllowlist(@TempDir final Path work) throws Exception {
        final Path root = work.resolve("plugins");
        Files.createDirectories(root.resolve(SERVICE).getParent());
        Files.writeString(root.resolve(SERVICE),
                "com.example.extend.ShopPlugin\ncom.example.extend.bad.TrackingPlugin\n");
        try (URLClassLoader loader = new URLClassLoader(new URL[] {root.toUri().toURL()},
                LoadPluginsIntoAWeaverTest.class.getClassLoader())) {
            Diagnosing.assertMatchesData("extend/load-permit.txt", Samples.printedBy(() ->
                    System.out.print(plugins(ShopWeaving.reviewedPluginsOnly(CheckoutExitLog.class, loader)
                            .explain()))));
        }
    }

    @Test
    @DisplayName("every other bad plugin is dropped with its own code, and the good one still loads")
    void badPlugins() {
        Diagnosing.assertMatchesData("extend/load-bad-plugins.txt", Samples.printedBy(() ->
                System.out.print(plugins(Weaver.builder()
                        .plugin(new ShopPlugin())
                        .plugin(new SecondShopPlugin())
                        .plugin(new UnnamedPlugin())
                        .plugin(new FuturePlugin())
                        .plugin(new PricePlugin())
                        .plugin(new TrackingPlugin())
                        .permitPlugins(id -> !id.namespace().equals("tracking"))
                        .diagnostics(diagnostic -> System.out.println(diagnostic.format()))
                        .build()
                        .explain()))));
    }

    private static String plugins(final String explanation) {
        final String text = explanation.replace("\r\n", "\n");
        return text.substring(text.indexOf("plugins:")).replace(Samples.variable("version"), "%version%") + "\n";
    }
}
