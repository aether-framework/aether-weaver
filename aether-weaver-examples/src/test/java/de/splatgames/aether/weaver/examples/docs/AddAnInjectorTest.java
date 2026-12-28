package de.splatgames.aether.weaver.examples.docs;

import com.example.extend.CheckoutTrace;
import com.example.extend.ShopWeaving;
import com.example.extend.TraceDeclarations;
import com.example.extend.TraceInjector;
import com.example.extend.WovenCheckout;
import de.splatgames.aether.weaver.engine.Weaver;
import de.splatgames.aether.weaver.examples.support.Diagnosing;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * The page "Add an injector": a declaration of the kind {@code shop:trace} prints the method name at the head of
 * {@code total(Cart)} when the weaver has the plugin, and is dropped with {@code AW4090} when it has not.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class AddAnInjectorTest {

    @Test
    @DisplayName("with the plugin the injector writes its own println before the body")
    void withThePlugin() {
        Diagnosing.assertMatchesData("extend/injector-output.txt",
                Samples.printedBy(() -> WovenCheckout.totalWith(ShopWeaving.traceWeaver())));
    }

    @Test
    @DisplayName("without the plugin the kind is unknown: AW4090, and nothing is woven")
    void withoutThePlugin() {
        Diagnosing.assertMatchesData("extend/injector-without-plugin.txt", Samples.printedBy(() ->
                WovenCheckout.totalWith(Weaver.builder()
                        .weaves(List.of(TraceDeclarations.withKind(
                                ShopWeaving.parse(CheckoutTrace.class, ShopWeaving.classFile(CheckoutTrace.class)),
                                TraceInjector.TRACE)))
                        .diagnostics(diagnostic -> System.out.println(diagnostic.format()))
                        .build())));
    }

    @Test
    @DisplayName("left as parsed, the declaration calls the empty handler and prints nothing")
    void asParsedItIsAnOrdinaryInject() {
        Diagnosing.assertMatchesData("extend/injector-as-parsed.txt", Samples.printedBy(() ->
                WovenCheckout.totalWith(Weaver.builder()
                        .weaves(List.of(ShopWeaving.parse(CheckoutTrace.class,
                                ShopWeaving.classFile(CheckoutTrace.class))))
                        .diagnostics(diagnostic -> System.out.println(diagnostic.format()))
                        .build())));
    }
}
