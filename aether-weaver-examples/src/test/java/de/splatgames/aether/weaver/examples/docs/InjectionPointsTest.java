package de.splatgames.aether.weaver.examples.docs;

import com.example.reference.points.Cart;
import com.example.reference.points.Checkout;
import com.example.reference.points.ConstantOrdinal;
import com.example.reference.points.ConstantPoint;
import com.example.reference.points.FieldPoint;
import com.example.reference.points.HeadPoint;
import com.example.reference.points.InvokeAfterPoint;
import com.example.reference.points.InvokePoint;
import com.example.reference.points.NewPoint;
import com.example.reference.points.PointTrace;
import com.example.reference.points.PriceList;
import com.example.reference.points.ReturnPoint;
import com.example.reference.points.SlicedReturn;
import com.example.reference.points.TailPoint;
import com.example.reference.points.ThrowPoint;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.examples.support.ReferenceSamples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.InvocationTargetException;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * The page "Injection points": each built-in point lands where the page says, which the order of the lines the woven
 * {@code Checkout} and its point handlers print shows, and each misuse is reported with the code the page names.
 *
 * <p>{@code total} prints {@code price ITEM} for each item and {@code receipt AMOUNT} when it builds the receipt, and
 * returns 100 early when the sum is above 100.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class InjectionPointsTest {

    private static final List<String> SMALL = List.of("ab", "cde");

    private static final List<String> LARGE = List.of("a".repeat(101));

    private static final String LARGE_PRICE = "price " + "a".repeat(101);

    @AfterEach
    void forgetTheTrace() {
        PointTrace.drain();
    }

    @Test
    @DisplayName("HEAD runs once before the first instruction")
    void head() {
        assertThat(run(HeadPoint.class, SMALL)).containsExactly("HEAD", "price ab", "price cde", "receipt 5");
    }

    @Test
    @DisplayName("RETURN runs before every return instruction, TAIL only before the last one in the body")
    void returnAndTail() {
        assertThat(run(ReturnPoint.class, SMALL)).containsExactly("price ab", "price cde", "receipt 5", "RETURN");
        assertThat(run(ReturnPoint.class, LARGE)).containsExactly(LARGE_PRICE, "RETURN");
        assertThat(run(TailPoint.class, SMALL)).containsExactly("price ab", "price cde", "receipt 5", "TAIL");
        assertThat(run(TailPoint.class, LARGE)).containsExactly(LARGE_PRICE);
    }

    @Test
    @DisplayName("INVOKE runs before the matched call, INVOKE_AFTER after it")
    void invokeAndInvokeAfter() {
        assertThat(run(InvokePoint.class, SMALL))
                .containsExactly("INVOKE", "price ab", "INVOKE", "price cde", "receipt 5");
        assertThat(run(InvokeAfterPoint.class, SMALL))
                .containsExactly("price ab", "INVOKE_AFTER", "price cde", "INVOKE_AFTER", "receipt 5");
    }

    @Test
    @DisplayName("INVOKE shifted AFTER lands where INVOKE_AFTER lands, so @Result works there")
    void shiftedInvoke(@TempDir final Path work) throws Exception {
        final ReferenceSamples.Compiled compiled =
                ReferenceSamples.compileFixture("reference/points/ShiftedInvoke.java.sample", work);
        try (URLClassLoader loader = ReferenceSamples.loader(compiled.classes())) {
            assertThat(run(loader.loadClass("com.example.reference.points.ShiftedInvoke"), SMALL))
                    .containsExactly("price ab", "shifted 2", "price cde", "shifted 3", "receipt 5");
        }
    }

    @Test
    @DisplayName("NEW runs before the allocation, FIELD before the access, both before the constructor runs")
    void newAndField() {
        assertThat(run(NewPoint.class, SMALL)).containsExactly("price ab", "price cde", "NEW", "receipt 5");
        assertThat(run(FieldPoint.class, SMALL)).containsExactly("price ab", "price cde", "FIELD", "receipt 5");
    }

    @Test
    @DisplayName("CONSTANT matches every load of the constant, and an ordinal keeps one of them")
    void constant() {
        assertThat(run(ConstantPoint.class, SMALL)).containsExactly("price ab", "price cde", "CONSTANT", "receipt 5");
        assertThat(run(ConstantPoint.class, LARGE)).containsExactly(LARGE_PRICE, "CONSTANT", "CONSTANT");
        assertThat(run(ConstantOrdinal.class, SMALL)).containsExactly("price ab", "price cde", "receipt 5");
        assertThat(run(ConstantOrdinal.class, LARGE)).containsExactly(LARGE_PRICE, "CONSTANT 1");
    }

    @Test
    @DisplayName("THROW runs before the exception is thrown")
    void throwPoint() {
        assertThat(run(ThrowPoint.class, null)).containsExactly("THROW");
    }

    @Test
    @DisplayName("an empty @Slice runs from HEAD up to, and not including, the last return")
    void emptySliceExcludesTheLastReturn() {
        assertThat(run(SlicedReturn.class, SMALL)).containsExactly("price ab", "price cde", "receipt 5");
        assertThat(run(SlicedReturn.class, LARGE)).containsExactly(LARGE_PRICE, "SLICED RETURN");
    }

    @Test
    @DisplayName("each misuse of a point is reported with its code when the engine weaves")
    void mistakes(@TempDir final Path work) throws Exception {
        final Path source = ReferenceSamples.fixture("reference/points/PointMistakes.java.sample", work);
        ReferenceSamples.compileAnyway(work.resolve("classes"), false, List.of(source));
        final Map<String, List<String>> expected = new LinkedHashMap<>();
        expected.put("HeadShifted", List.of("AW1043", "AW1102"));
        expected.put("HeadWithTarget", List.of("AW1043"));
        expected.put("InvokeWithoutTarget", List.of("AW1043"));
        expected.put("OrdinalTooFar", List.of("AW1043", "AW1110"));
        expected.put("FieldOtherAccess", List.of("AW1043"));
        expected.put("RedirectAtHead", List.of("AW1061"));
        expected.put("RedirectAfterCall", List.of("AW1043", "AW1061"));
        expected.put("RedirectShifted", List.of("AW1102"));
        expected.put("UnknownCustomPoint", List.of("AW1043", "AW1101"));
        expected.put("OptionalNothing", List.of("AW1043"));
        expected.put("ThrowIgnoresTarget", List.of());
        final Map<String, List<String>> found = new LinkedHashMap<>();
        try (URLClassLoader loader = ReferenceSamples.loader(work.resolve("classes"))) {
            for (final String weave : expected.keySet()) {
                final List<String> codes = new ArrayList<>(ReferenceSamples.engineCodes(
                        loader.loadClass("com.example.reference.points." + weave), Checkout.class));
                codes.removeIf(code -> code.equals("AW1008") || code.equals("AW1131"));
                codes.sort(String::compareTo);
                found.put(weave, codes);
            }
        }
        assertThat(found).isEqualTo(expected);
    }

    @Test
    @DisplayName("the annotation processor checks the points against the target's class file while javac runs")
    void mistakesAtCompileTime(@TempDir final Path work) {
        final Path source = ReferenceSamples.fixture("reference/points/PointMistakes.java.sample", work);
        final String printed = ReferenceSamples.compileAnyway(work.resolve("checked"), true, List.of(source));
        assertThat(ReferenceSamples.codes(printed, "ERROR")).as(printed)
                .containsExactlyInAnyOrder("AW1043", "AW1102", "AW1110", "AW1061", "AW1101");
    }

    @Test
    @DisplayName("HEAD of a constructor lands after its super() call")
    void constructorHead(@TempDir final Path work) throws Exception {
        final ReferenceSamples.Compiled compiled =
                ReferenceSamples.compileFixture("reference/points/ConstructorHead.java.sample", work);
        try (URLClassLoader loader = ReferenceSamples.loader(compiled.classes())) {
            final WeaveResult result = Weaving.of(loader.loadClass("com.example.reference.points.ConstructorHead"))
                    .weave(Checkout.class);
            assertThatWoven(result).wasWoven().reportsNothing(Severity.WARNING)
                    .loadsAndRuns(checkout -> checkout.getConstructor(PriceList.class).newInstance(new PriceList()));
        }
        assertThat(PointTrace.drain()).containsExactly("constructed");
    }

    private static List<String> run(final Class<?> weave, final List<String> items) {
        final WeaveResult result = Weaving.of(weave).weave(Checkout.class);
        PointTrace.drain();
        assertThat(result.codes(Severity.WARNING)).as("%s", result.diagnostics()).isEmpty();
        assertThatWoven(result).wasWoven().reportsNothing(Severity.WARNING).loadsAndRuns(checkout -> {
            final Object instance = checkout.getConstructor(PriceList.class).newInstance(new PriceList());
            final Throwable thrown = catchThrowable(() -> checkout.getMethod("total", Cart.class)
                    .invoke(instance, items == null ? null : new Cart(items)));
            if (items == null) {
                assertThat(thrown).isInstanceOf(InvocationTargetException.class)
                        .hasCauseInstanceOf(IllegalArgumentException.class);
            } else {
                assertThat(thrown).isNull();
            }
        });
        return PointTrace.drain();
    }

    @Test
    @DisplayName("the page shows the @At elements of the tested point weaves")
    void thePageShowsTheseElements() {
        ReferenceSamples.assertPageShows("reference/injection-points.topic",
                "@At(Point.HEAD)", "@At(Point.RETURN)", "@At(Point.TAIL)", "@At(Point.THROW)",
                "target = \"PriceList.price\"", "target = \"discount\", access = At.Access.GET",
                "target = \"Receipt\"", "target = \"int:100\"", "slice = @Slice()");
    }

}
