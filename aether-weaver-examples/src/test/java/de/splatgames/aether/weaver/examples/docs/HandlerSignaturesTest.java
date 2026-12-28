package de.splatgames.aether.weaver.examples.docs;

import com.example.reference.handlers.Cart;
import com.example.reference.handlers.Checkout;
import com.example.reference.handlers.HandlerTrace;
import com.example.reference.handlers.InjectHandlers;
import com.example.reference.handlers.LocalHandlers;
import com.example.reference.handlers.PriceList;
import com.example.reference.handlers.RedirectCall;
import com.example.reference.handlers.RedirectCallWithArguments;
import com.example.reference.handlers.RedirectFieldRead;
import com.example.reference.handlers.RedirectFieldWrite;
import com.example.reference.handlers.RedirectNew;
import com.example.reference.handlers.RedirectStaticCall;
import com.example.reference.handlers.StaticHandlers;
import com.example.reference.handlers.StaticReceiverHandlers;
import com.example.reference.handlers.WrapCall;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.examples.support.ReferenceSamples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Handler signatures": each handler shape it lists weaves and behaves as the page says, and each mistake it
 * lists is reported with its code, by the annotation processor, the engine, or both.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class HandlerSignaturesTest {

    private static final String PAGE = "reference/handler-signatures.topic";

    @AfterEach
    void forgetTheTrace() {
        HandlerTrace.drain();
    }

    @Test
    @DisplayName("an @Inject handler takes a prefix of the arguments and a ReturnableCallback, and can cancel")
    void injectTakesArgumentsAndCallback() {
        assertThatWoven(weave(InjectHandlers.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> {
                    assertThat(total(checkout, List.of())).isEqualTo(-1);
                    assertThat(total(checkout, List.of("ab"))).isEqualTo(2);
                });
    }

    @Test
    @DisplayName("a mutable @Local after the arguments is written back into the target's variable")
    void localIsWrittenBack() {
        assertThatWoven(weave(LocalHandlers.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> assertThat(total(checkout, List.of("ab", "cde"))).isEqualTo(105));
    }

    @Test
    @DisplayName("@Result on the first parameter receives the call's value; the processor refuses it as AW1040")
    void resultReceivesTheCallsValue(@TempDir final Path work) throws Exception {
        final ReferenceSamples.Compiled compiled =
                ReferenceSamples.compileFixture("reference/handlers/ResultHandlers.java.sample", work);
        assertThat(compiled.processorErrors()).as(compiled.processorOutput()).containsExactly("AW1040");
        try (URLClassLoader loader = ReferenceSamples.loader(compiled.classes())) {
            assertThatWoven(weave(loader.loadClass("com.example.reference.handlers.ResultHandlers")))
                    .wasWoven().reportsNothing(Severity.WARNING)
                    .loadsAndRuns(checkout -> assertThat(total(checkout, List.of("ab", "cde"))).isEqualTo(5));
        }
        assertThat(HandlerTrace.drain()).containsExactly("price 2", "price 3");
    }

    @Test
    @DisplayName("a static weave's public static handler is called across the class boundary")
    void staticWeaveHandler() {
        assertThatWoven(weave(StaticHandlers.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> assertThat(total(checkout, List.of("ab", "cde"))).isEqualTo(5));
        assertThat(HandlerTrace.drain()).containsExactly("items 2");
    }

    @Test
    @DisplayName("the engine passes no receiver to a static handler: a first parameter of the target's type is refused")
    void staticWeaveGetsNoReceiver() {
        final WeaveResult result = weave(StaticReceiverHandlers.class);
        assertThatWoven(result).wasNotWoven().reports("AW1040");
    }

    @Test
    @DisplayName("a @Redirect of an instance call takes the receiver and the arguments, and returns the result")
    void redirectInstanceCall() {
        assertThatWoven(weave(RedirectCall.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> assertThat(total(checkout, List.of("ab", "cde"))).isEqualTo(20));
    }

    @Test
    @DisplayName("a @Redirect handler can append a prefix of the enclosing method's arguments")
    void redirectWithEnclosingArguments() {
        assertThatWoven(weave(RedirectCallWithArguments.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> {
                    assertThat(total(checkout, List.of("ab", "cde", "f"))).isEqualTo(3);
                    assertThat(total(checkout, List.of("ab", "cde"))).isEqualTo(5);
                });
    }

    @Test
    @DisplayName("a @Redirect of a static call takes the call's arguments only")
    void redirectStaticCall() {
        assertThatWoven(weave(RedirectStaticCall.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> assertThat(checkout.getMethod("label", Cart.class)
                        .invoke(create(checkout), new Cart(List.of("ab")))).isEqualTo("USD 2"));
    }

    @Test
    @DisplayName("a @Redirect of a field read takes the owner and returns the field's type")
    void redirectFieldRead() {
        assertThatWoven(weave(RedirectFieldRead.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> {
                    final Object instance = create(checkout);
                    checkout.getMethod("grant", int.class).invoke(instance, 3);
                    assertThat(checkout.getMethod("total", Cart.class)
                            .invoke(instance, new Cart(List.of("ab", "cde")))).isEqualTo(5);
                });
    }

    @Test
    @DisplayName("a @Redirect of a field write takes the owner and the value, and returns void")
    void redirectFieldWrite() {
        assertThatWoven(weave(RedirectFieldWrite.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> {
                    final Object instance = create(checkout);
                    checkout.getMethod("grant", int.class).invoke(instance, 3);
                    assertThat(checkout.getMethod("total", Cart.class)
                            .invoke(instance, new Cart(List.of("ab", "cde")))).isEqualTo(5);
                });
        assertThat(HandlerTrace.drain()).containsExactly("refused 3");
    }

    @Test
    @DisplayName("a @Redirect of NEW takes the constructor's arguments and returns the object")
    void redirectInstantiation() {
        assertThatWoven(weave(RedirectNew.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> assertThat(total(checkout, List.of("abcdefghijkl", "abc"))).isEqualTo(10));
    }

    @Test
    @DisplayName("a @Wrap handler takes the operation's inputs and the Operation, and returns the result")
    void wrapCall() {
        assertThatWoven(weave(WrapCall.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> assertThat(total(checkout, List.of("ab", "cde"))).isEqualTo(10));
    }

    @Test
    @DisplayName("the annotation processor and the engine both refuse the mistakes that javac can see")
    void compileTimeMistakes(@TempDir final Path work) throws Exception {
        final Path source = ReferenceSamples.fixture("reference/handlers/CompileTimeMistakes.java.sample", work);
        final String printed = ReferenceSamples.compileAnyway(work.resolve("checked"), true, List.of(source));
        assertThat(ReferenceSamples.codes(printed, "ERROR")).as(printed).containsExactlyInAnyOrder(
                "AW1041", "AW1040", "AW1071", "AW1005", "AW1063", "AW1062", "AW1053", "AW1054", "AW1042");

        ReferenceSamples.compileAnyway(work.resolve("classes"), false, List.of(source));
        final Map<String, List<String>> expected = new LinkedHashMap<>();
        expected.put("ReturnsValue", List.of("AW1041"));
        expected.put("NotAPrefix", List.of("AW1040"));
        expected.put("WrongCallbackType", List.of());
        expected.put("WrapNotStatic", List.of("AW1005"));
        expected.put("WrapWithoutOperation", List.of("AW1062", "AW1063"));
        expected.put("WrapTrailing", List.of("AW1062"));
        expected.put("MutableWithoutCarrier", List.of("AW1053"));
        expected.put("CarrierWithoutMutable", List.of("AW1054"));
        expected.put("InstanceHandlerInStaticWeave", List.of("AW1005"));
        expected.put("PrivateStaticHandler", List.of());
        assertThat(engineCodes(work.resolve("classes"), expected.keySet())).isEqualTo(expected);
    }

    @Test
    @DisplayName("some mistakes pass the annotation processor and are refused by the engine when it weaves")
    void engineOnlyMistakes(@TempDir final Path work) throws Exception {
        final Path source = ReferenceSamples.fixture("reference/handlers/EngineOnlyMistakes.java.sample", work);
        final String printed = ReferenceSamples.compileAnyway(work.resolve("checked"), true, List.of(source));
        assertThat(ReferenceSamples.codes(printed, "ERROR")).as(printed).isEmpty();

        ReferenceSamples.compileAnyway(work.resolve("classes"), false, List.of(source));
        final Map<String, List<String>> expected = new LinkedHashMap<>();
        expected.put("RedirectWrongShape", List.of("AW1040"));
        expected.put("PlainCallbackOnValue", List.of("AW1070"));
        expected.put("ResultAtHead", List.of("AW1104"));
        expected.put("CaptureBeforeArgument", List.of("AW1040"));
        expected.put("StaticReceiver", List.of("AW1040"));
        expected.put("InstanceHandlerOnStaticMethod", List.of("AW1005"));
        assertThat(engineCodes(work.resolve("classes"), expected.keySet())).isEqualTo(expected);
    }

    private static Map<String, List<String>> engineCodes(final Path classes, final Iterable<String> weaves)
            throws Exception {
        final Map<String, List<String>> found = new LinkedHashMap<>();
        try (URLClassLoader loader = ReferenceSamples.loader(classes)) {
            for (final String weave : weaves) {
                final List<String> codes = new ArrayList<>(ReferenceSamples.engineCodes(
                        loader.loadClass("com.example.reference.handlers." + weave), Checkout.class));
                codes.removeIf(code -> code.equals("AW1008") || code.equals("AW1131"));
                codes.sort(String::compareTo);
                found.put(weave, codes);
            }
        }
        return found;
    }

    private static WeaveResult weave(final Class<?> weave) {
        return Weaving.of(weave).weave(Checkout.class);
    }

    private static Object create(final Class<?> checkout) throws Exception {
        return checkout.getConstructor(PriceList.class).newInstance(new PriceList());
    }

    private static Object total(final Class<?> checkout, final List<String> items) throws Exception {
        return checkout.getMethod("total", Cart.class).invoke(create(checkout), new Cart(items));
    }

    @Test
    @DisplayName("the page shows the signatures of the tested handlers")
    void thePageShowsTheseSignatures() {
        ReferenceSamples.assertPageShows(PAGE,
                "seen(@Result int price, Cart cart)",
                "count(Cart cart)",
                "refuseEmpty(Cart cart, ReturnableCallback<Integer> callback)",
                "addFee(Cart cart, @Local(name = \"sum\", mutable = true) LocalIntRef sum)",
                "int returnsValue(Cart cart)",
                "notAPrefix(String text)",
                "captureBeforeArgument(@Local(name = \"sum\") int sum, Cart cart)",
                "plainCallbackOnValue(Cart cart, Callback callback)",
                "wrongCallbackType(Cart cart, ReturnableCallback<String> callback)",
                "resultAtHead(@Result Cart cart)",
                "public static void count(Cart cart)",
                "count(Checkout checkout, Cart cart)",
                "int fixedPrice(PriceList prices, String item)",
                "String dollars()",
                "int noDiscount(Checkout checkout)",
                "void refuseDiscount(Checkout checkout, int amount)",
                "Receipt rounded(int amount)",
                "bulkPrice(PriceList prices, String item, Cart cart)",
                "redirectWrongShape(String item)",
                "static int doubled(PriceList prices, String item, Operation<Integer> operation)",
                "int wrapNotStatic(PriceList prices, String item, Operation<Integer> operation)",
                "static int wrapWithoutOperation(PriceList prices, String item)");
    }

}
