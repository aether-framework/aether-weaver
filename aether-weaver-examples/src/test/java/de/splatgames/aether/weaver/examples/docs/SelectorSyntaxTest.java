package de.splatgames.aether.weaver.examples.docs;

import com.example.reference.handlers.Cart;
import com.example.reference.handlers.Checkout;
import com.example.reference.handlers.PriceList;
import com.example.reference.selectors.DescriptorSelector;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.api.select.ConstantSelector;
import de.splatgames.aether.weaver.api.select.FieldSelector;
import de.splatgames.aether.weaver.api.select.MemberKind;
import de.splatgames.aether.weaver.api.select.MemberSelector;
import de.splatgames.aether.weaver.api.select.MethodSelector;
import de.splatgames.aether.weaver.api.select.SelectorSyntaxException;
import de.splatgames.aether.weaver.examples.support.ReferenceSamples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * The page "Selector syntax": every example it shows parses as the page says, every mistake it shows is refused with
 * the code it names, and the page shows exactly these examples.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class SelectorSyntaxTest {

    private static final String PAGE = "reference/selector-syntax.topic";

    /** Method selectors, as {@code method} and as the target of INVOKE: the text and its source rendering. */
    private static final Map<String, String> METHODS = new LinkedHashMap<>();

    /** Field selectors, as the target of FIELD: the text and its source rendering. */
    private static final Map<String, String> FIELDS = new LinkedHashMap<>();

    /** Constant selectors, as the target of CONSTANT: the text and its rendering. */
    private static final Map<String, String> CONSTANTS = new LinkedHashMap<>();

    /** Descriptor selectors: each is its own canonical form. */
    private static final List<String> DESCRIPTORS = List.of(
            "desc:com/example/shop/Checkout.total(Lcom/example/shop/Cart;)I",
            "desc:total(Lcom/example/shop/Cart;)I",
            "desc:com/example/shop/Checkout.discount:I");

    /** Texts that do not parse, and the code of each. */
    private static final Map<String, String> MISTAKES = new LinkedHashMap<>();

    static {
        METHODS.put("total", "total");
        METHODS.put("total()", "total()");
        METHODS.put("total(Cart)", "total(Cart)");
        METHODS.put("total(com.example.shop.Cart)", "total(com.example.shop.Cart)");
        METHODS.put("total(Cart):int", "total(Cart):int");
        METHODS.put("Checkout.total(Cart)", "Checkout.total(Cart)");
        METHODS.put("#total", "total");
        METHODS.put("src:total(Cart)", "total(Cart)");
        METHODS.put("*", "*");
        METHODS.put("total(*)", "total(*)");
        METHODS.put("addAll(java.util.List<String>)", "addAll(java.util.List)");
        METHODS.put("fill(String[], int)", "fill(String[], int)");
        METHODS.put("<init>(PriceList)", "<init>(PriceList)");
        METHODS.put("<clinit>()", "<clinit>()");

        FIELDS.put("discount", "discount");
        FIELDS.put("discount:int", "discount:int");
        FIELDS.put("Checkout.discount:int", "Checkout.discount:int");

        CONSTANTS.put("int:42", "int:42");
        CONSTANTS.put("long:42", "long:42");
        CONSTANTS.put("float:1.5", "float:1.5");
        CONSTANTS.put("double:1.5", "double:1.5");
        CONSTANTS.put("string:\"total\"", "string:\"total\"");
        CONSTANTS.put("class:com.example.shop.Cart", "class:com.example.shop.Cart");
        CONSTANTS.put("class:desc:Lcom/example/shop/Cart;", "class:com.example.shop.Cart");
        CONSTANTS.put("null", "null");

        MISTAKES.put("", "AW1015");
        MISTAKES.put("get*", "AW1015");
        MISTAKES.put("close( )", "AW1015");
        MISTAKES.put("com/example/shop/Checkout.total()", "AW1015");
        MISTAKES.put("total(int) : int", "AW1015");
        MISTAKES.put("int: 42", "AW1015");
        MISTAKES.put("total(Lcom/example/shop/Cart;)I", "AW1017");
        MISTAKES.put("desc:total(Lcom/example/shop/Cart;", "AW1018");
        MISTAKES.put("desc:discount", "AW1018");
        MISTAKES.put("desc:*(I)V", "AW1018");
        MISTAKES.put("desc:total(Lcom/example/shop/Cart;)", "AW1019");
    }

    @Test
    @DisplayName("each method selector parses to a method selector and renders as the page says")
    void methodSelectors() {
        METHODS.forEach((text, rendered) -> {
            final MemberSelector selector = MemberSelector.parse(text, MemberKind.METHOD);
            assertThat(selector).as(text).isInstanceOf(MethodSelector.class);
            assertThat(selector.render(MemberSelector.Form.SOURCE)).as(text).isEqualTo(rendered);
        });
    }

    @Test
    @DisplayName("an absent parameter list matches any signature, an empty one only the method without parameters")
    void absentAndEmptyParameterListsDiffer() {
        final MethodSelector any = (MethodSelector) MemberSelector.parse("total", MemberKind.METHOD);
        final MethodSelector none = (MethodSelector) MemberSelector.parse("total()", MemberKind.METHOD);
        assertThat(any.parameters()).isEmpty();
        assertThat(none.parameters()).hasValue(List.of());
        assertThat(((MethodSelector) MemberSelector.parse("<init>(PriceList)", MemberKind.METHOD)).isInitialiser())
                .isTrue();
    }

    @Test
    @DisplayName("each field selector parses to a field selector; a bare name is a field only where one is meant")
    void fieldSelectors() {
        FIELDS.forEach((text, rendered) -> {
            final MemberSelector selector = MemberSelector.parse(text, MemberKind.FIELD);
            assertThat(selector).as(text).isInstanceOf(FieldSelector.class);
            assertThat(selector.render(MemberSelector.Form.SOURCE)).as(text).isEqualTo(rendered);
        });
        assertThat(MemberSelector.parse("discount", MemberKind.METHOD)).isInstanceOf(MethodSelector.class);
        assertThat(MemberSelector.parse("discount:int", MemberKind.METHOD)).isInstanceOf(FieldSelector.class);
    }

    @Test
    @DisplayName("each constant selector parses to a constant, and string: needs quotes to be one")
    void constantSelectors() {
        CONSTANTS.forEach((text, rendered) -> {
            final MemberSelector selector = MemberSelector.parse(text, MemberKind.METHOD);
            assertThat(selector).as(text).isInstanceOf(ConstantSelector.class);
            assertThat(selector.render(MemberSelector.Form.SOURCE)).as(text).isEqualTo(rendered);
        });
        assertThat(MemberSelector.parse("string:total", MemberKind.FIELD)).isInstanceOf(FieldSelector.class);
        assertThat(MemberSelector.parse("src:null", MemberKind.METHOD)).isInstanceOf(MethodSelector.class);
    }

    @Test
    @DisplayName("each descriptor selector is its own canonical form")
    void descriptorSelectors() {
        for (final String text : List.of(DESCRIPTORS.get(0), DESCRIPTORS.get(2))) {
            final MemberKind kind = text.contains("(") ? MemberKind.METHOD : MemberKind.FIELD;
            assertThat(MemberSelector.parse(text, kind).canonical()).as(text).hasValue(text);
        }
        final MethodSelector ownerless = (MethodSelector) MemberSelector.parse(DESCRIPTORS.get(1), MemberKind.METHOD);
        assertThat(ownerless.owner()).isEmpty();
        assertThat(ownerless.canonical()).isEmpty();
        assertThat(ownerless.render(MemberSelector.Form.SOURCE)).isEqualTo("total(com.example.shop.Cart):int");
        assertThat(MemberSelector.parse("state:I", MemberKind.FIELD).render(MemberSelector.Form.SOURCE))
                .isEqualTo("state:I");
    }

    @Test
    @DisplayName("each mistake is refused with the code the page names")
    void mistakes() {
        MISTAKES.forEach((text, code) -> {
            final SelectorSyntaxException refused = catchThrowableOfType(SelectorSyntaxException.class,
                    () -> MemberSelector.parse(text, MemberKind.METHOD));
            assertThat(refused).as(text).isNotNull();
            assertThat(refused.code().code()).as(text).isEqualTo(code);
        });
        final SelectorSyntaxException missingPrefix = catchThrowableOfType(SelectorSyntaxException.class,
                () -> MemberSelector.parse("total(Lcom/example/shop/Cart;)I", MemberKind.METHOD));
        assertThat(missingPrefix.suggestion()).hasValue("desc:total(Lcom/example/shop/Cart;)I");
    }

    @Test
    @DisplayName("a descriptor selector names the method it says")
    void descriptorSelectorMatchesWhenWoven() throws Exception {
        assertCancelsEmptyCarts(DescriptorSelector.class);
    }

    @Test
    @DisplayName("the engine matches a parameter wildcard, and the annotation processor refuses it with AW1020")
    void parameterWildcard(@TempDir final Path work) throws Exception {
        final Path source = ReferenceSamples.fixture("reference/selectors/WildcardParameter.java.sample", work);
        final String printed = ReferenceSamples.compileAnyway(work.resolve("checked"), true, List.of(source));
        assertThat(ReferenceSamples.codes(printed, "ERROR")).as(printed).containsExactly("AW1020");

        ReferenceSamples.compileAnyway(work.resolve("classes"), false, List.of(source));
        try (URLClassLoader loader = ReferenceSamples.loader(work.resolve("classes"))) {
            assertCancelsEmptyCarts(loader.loadClass("com.example.reference.selectors.WildcardParameter"));
        }
    }

    @Test
    @DisplayName("the engine matches a call target with a parameter list; the annotation processor reports AW1043")
    void callTargetWithParameters(@TempDir final Path work) throws Exception {
        final ReferenceSamples.Compiled compiled =
                ReferenceSamples.compileFixture("reference/selectors/CallWithParameters.java.sample", work);
        assertThat(compiled.processorErrors()).as(compiled.processorOutput()).containsExactly("AW1043");
        try (URLClassLoader loader = ReferenceSamples.loader(compiled.classes())) {
            final Class<?> weave = loader.loadClass("com.example.reference.selectors.CallWithParameters");
            final WeaveResult result = Weaving.of(weave).weave(Checkout.class);
            assertThatWoven(result).wasWoven().reportsNothing(Severity.WARNING)
                    .loadsAndRuns(checkout -> assertThat(checkout.getMethod("total", Cart.class)
                            .invoke(checkout.getConstructor(PriceList.class).newInstance(new PriceList()),
                                    new Cart(List.of("ab")))).isEqualTo(-1));
        }
    }

    private static void assertCancelsEmptyCarts(final Class<?> weave) {
        assertThatWoven(Weaving.of(weave).weave(Checkout.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> assertThat(checkout.getMethod("total", Cart.class)
                        .invoke(checkout.getConstructor(PriceList.class).newInstance(new PriceList()),
                                new Cart(List.of()))).isEqualTo(-1));
    }

    @Test
    @DisplayName("the page shows every example and every mistake of this test")
    void thePageShowsTheseExamples() {
        METHODS.keySet().forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
        FIELDS.keySet().forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
        CONSTANTS.keySet().forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
        DESCRIPTORS.forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
        MISTAKES.keySet().stream().filter(text -> !text.isEmpty())
                .forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
    }
}
