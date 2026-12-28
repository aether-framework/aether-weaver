package de.splatgames.aether.weaver.examples.docs;

import com.example.extend.CheckoutExitLog;
import com.example.extend.ShopWeaving;
import com.example.extend.WovenCheckout;
import de.splatgames.aether.weaver.api.spi.ClassSource;
import de.splatgames.aether.weaver.engine.Weaver;
import de.splatgames.aether.weaver.examples.support.Diagnosing;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * The page "Add an injection point": a weave naming {@code shop:LAST_RETURN} runs its handler before the last return
 * of {@code total(Cart)} when the weaver has the plugin, and is refused with {@code AW1101} when it has not.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class AddAnInjectionPointTest {

    @Test
    @DisplayName("with the plugin the handler runs once, before the last return")
    void withThePlugin() {
        Diagnosing.assertMatchesData("extend/point-output.txt",
                Samples.printedBy(() -> WovenCheckout.totalWith(ShopWeaving.weaver(CheckoutExitLog.class))));
    }

    @Test
    @DisplayName("without the plugin the point is unknown: AW1101, then AW1043, and nothing is woven")
    void withoutThePlugin() {
        Diagnosing.assertMatchesData("extend/point-without-plugin.txt", Samples.printedBy(() -> {
            final byte[] bytes = ShopWeaving.classFile(CheckoutExitLog.class);
            WovenCheckout.totalWith(Weaver.builder()
                    .weaves(List.of(ShopWeaving.parse(CheckoutExitLog.class, bytes)))
                    .classSource(ClassSource.ofMap(Map.of(ShopWeaving.internalName(CheckoutExitLog.class), bytes)))
                    .diagnostics(diagnostic -> System.out.println(diagnostic.format()))
                    .build());
        }));
    }

    @Test
    @DisplayName("the processor knows only the built-in points: with the target's class file readable it says AW1101")
    void theProcessorRefusesAContributedPoint(@TempDir final Path work) throws Exception {
        final Path library = work.resolve("library");
        Diagnosing.compile(library, false, Samples.sources("com.example.extend", "Cart", "Checkout"));
        final Path source = Files.createDirectories(work.resolve("weave"));
        Files.copy(Samples.sources("com.example.extend", "CheckoutExitLog").getFirst(),
                source.resolve("CheckoutExitLog.java"));

        Diagnosing.assertMatchesData("extend/point-processor.txt",
                Diagnosing.compile(library, true, List.of(source.resolve("CheckoutExitLog.java"))));
    }
}
